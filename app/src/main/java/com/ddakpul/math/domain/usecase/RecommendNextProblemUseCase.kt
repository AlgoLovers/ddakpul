package com.ddakpul.math.domain.usecase

import com.ddakpul.math.domain.model.Attempt
import com.ddakpul.math.domain.model.Difficulty
import com.ddakpul.math.domain.model.LearnerState
import com.ddakpul.math.domain.model.MathArea
import com.ddakpul.math.domain.model.Problem
import com.ddakpul.math.domain.model.ProblemGroup
import com.ddakpul.math.domain.model.Recommendation
import com.ddakpul.math.domain.model.RecommendationReason
import com.ddakpul.math.domain.model.problemsById
import javax.inject.Inject
import kotlin.math.abs
import kotlin.random.Random

/** 추천 알고리즘 상수 — CLAUDE.md 추천 규칙과 1:1 대응. 매직값 금지. */
object RecommendationRules {
    /** 규칙1: 이만큼 연속으로 맞히면 난이도 +1. */
    const val PROMOTE_STREAK = 2

    /** 규칙2: 이만큼 연속으로 틀리면 난이도 −1. */
    const val DEMOTE_STREAK = 2

    /** 규칙4: 같은 난이도에서 누적 오답이 이 값 이상이면 "정체"로 보고 해설 + 선수 개념 복귀. */
    const val STAGNATION_WRONG = 3

    /**
     * 규칙8: 오늘 몇 문제마다 하나를 복습 슬롯으로 쓸지. 3이면 세션의 ~1/3이 복습 —
     * 신규 60~70% + 복습 30~40% 배합 권고(간격 반복·인터리빙 연구)와 일치.
     */
    const val REVIEW_SLOT_EVERY = 3

    /**
     * 규칙0(워밍업): 평생 첫 몇 문제는 고른 시작 난이도보다 한 칸 쉽게 낸다.
     * 정답률을 높게 맞춘 조건의 아이가 더 많이 풀고 더 많이 늘었고(Jansen et al. 2013, 초3~6 207명),
     * 쉬울수록 오래 머물지만 계속 쉬우면 학습이 느려진다(Lomas et al. 2013) — 그래서 첫 세션 초반에만 쓴다.
     */
    const val WARMUP_PROBLEMS = 3
}

/**
 * 다음에 낼 문제를 순수 규칙으로 결정한다(런타임 AI 호출 0원, 온디바이스 완결).
 *
 * 규칙(우선순위 순):
 * 0. 규칙0(워밍업): 평생 푼 문제가 [RecommendationRules.WARMUP_PROBLEMS]개 미만이면 시작 난이도 −1에서 낸다
 *    ([RecommendationReason.WARMUP]). 이 추천은 저장된 현재 난이도를 바꾸지 않고, 워밍업 시도는
 *    이후 승급·강등·정체 판정에 세지 않는다 — 워밍업이 끝나면 고른 시작 난이도에서 정상 규칙이 돈다.
 * 1. 기록 없음 → 현재 난이도에서 시작([RecommendationReason.START]).
 * 2. 규칙4(정체): 현재 난이도에서 누적 오답 ≥ [RecommendationRules.STAGNATION_WRONG]이고
 *    **직전 시도가 오답**일 때 → 난이도 −1 + 대표문제 해설 제공([RecommendationReason.REMEDIATION]).
 *    안전망이라 가장 먼저 본다. 직전을 맞혔다면 회복 중이므로 발동하지 않는다(승급을 막지 않는다).
 * 3. 규칙8(복습): 정체가 아니고 만기 복습 그룹이 있으며 복습 슬롯 차례면
 *    ([todaySolved] % [RecommendationRules.REVIEW_SLOT_EVERY] == 마지막 슬롯) 복습 출제.
 *    난이도는 바꾸지 않는다([RecommendationReason.REVIEW]).
 * 4. 규칙1(상승): 최근 연속 정답 ≥ [RecommendationRules.PROMOTE_STREAK] → 난이도 +1.
 * 5. 규칙2(하강): 최근 연속 오답 ≥ [RecommendationRules.DEMOTE_STREAK] → 난이도 −1.
 * 6. 규칙3(혼조): 그 외 → 같은 난이도 유지. 단, 규칙7: 직전 한 문제만 틀렸으면 같은
 *    그룹의 다른 문제를 재도전으로 낸다([RecommendationReason.RETRY]) — 교정 직후 성공 경험.
 *
 * 결정된 난이도의 그룹을 고르고(규칙6: 없으면 가장 가까운 난이도로 폴백), 그 안에서 문제를 낸다(규칙5).
 * 규칙5는 두 가지를 지킨다: (a) **같은 문제 하루 중복 금지**([todayProblemIds]에 있는 문제와, id가 달라도 내용이 같은 문제([contentKey]) 제외, 하드),
 * (b) **영역 균형** — 그날 가장 적게 낸 영역을 우선해 4영역을 고르게(소프트). 문제은행이 그 난이도·영역에서
 * 바닥나면 어쩔 수 없이 재출제한다(best-effort). [random]을 주입해 테스트에서 결정적으로 만든다.
 */
class RecommendNextProblemUseCase
    @Inject
    constructor() {
        operator fun invoke(
            state: LearnerState,
            groups: List<ProblemGroup>,
            random: Random = Random.Default,
            reviewDueGroupIds: List<String> = emptyList(),
            todaySolved: Int = 0,
            todayProblemIds: List<String> = emptyList(),
            lifetimeAttemptCount: Int = Int.MAX_VALUE,
        ): Recommendation? {
            if (groups.isEmpty()) return null
            val problemsById = groups.problemsById()
            // 같은 문제 하루 중복 금지(하드): 오늘 이미 낸 문제는 후보에서 뺀다.
            // id가 달라도 내용이 똑같은 문항(생성 뱅크의 쌍둥이)까지 함께 뺀다 — 아이에게는 같은 문제다.
            val solvedToday = groups.withSameContentIds(todayProblemIds.toSet())
            // 영역 균형(소프트): 오늘 영역별 출제 횟수 — 가장 적게 낸 영역을 우선한다.
            val areaLoadToday =
                todayProblemIds
                    .mapNotNull { problemsById[it]?.area }
                    .groupingBy { it }
                    .eachCount()
            // 워밍업 시도는 판정에서 뺀다(최근 창의 앞쪽 = 평생 첫 시도들).
            val scoredState =
                state.copy(recentAttempts = state.recentAttempts.takeLast(scoredAttemptCount(lifetimeAttemptCount)))
            val decision =
                if (lifetimeAttemptCount < RecommendationRules.WARMUP_PROBLEMS) {
                    Decision(Difficulty.clamp(state.currentDifficulty - 1), RecommendationReason.WARMUP)
                } else {
                    decideDifficulty(scoredState, problemsById)
                }

            if (decision.reason != RecommendationReason.REMEDIATION && decision.reason != RecommendationReason.WARMUP) {
                recommendReview(state, groups, reviewDueGroupIds, todaySolved, solvedToday, random)
                    ?.let { return it }
            }

            if (decision.reason == RecommendationReason.STAY) {
                recommendRetry(scoredState, groups, decision.difficulty, solvedToday, random)
                    ?.let { return it }
            }

            // 직전 문제의 그룹(유형)을 알아내 연속 반복을 피한다(변별력 있는 다양성).
            val lastGroupId =
                state.recentAttempts.lastOrNull()?.let { last ->
                    groups.firstOrNull { group -> group.problems.any { it.id == last.problemId } }?.id
                }
            val group =
                selectGroup(groups, decision.difficulty, random, lastGroupId, solvedToday, areaLoadToday)
                    ?: return null
            val problem = selectProblem(group, state.recentAttempts, solvedToday, random) ?: return null
            return Recommendation(
                problem = problem,
                group = group,
                targetDifficulty = decision.difficulty,
                reason = decision.reason,
                showExplanation = decision.reason == RecommendationReason.REMEDIATION,
            )
        }

        // 규칙8: 복습 슬롯 차례이고 만기 그룹이 있으면 가장 밀린 그룹에서 출제. 난이도는 유지.
        private fun recommendReview(
            state: LearnerState,
            groups: List<ProblemGroup>,
            reviewDueGroupIds: List<String>,
            todaySolved: Int,
            solvedToday: Set<String>,
            random: Random,
        ): Recommendation? {
            val slotEvery = RecommendationRules.REVIEW_SLOT_EVERY
            val isReviewSlot = todaySolved % slotEvery == slotEvery - 1
            if (!isReviewSlot || reviewDueGroupIds.isEmpty()) return null

            val groupsById = groups.associateBy { it.id }
            val reviewGroup =
                reviewDueGroupIds.firstNotNullOfOrNull { id ->
                    groupsById[id]?.takeIf { it.problems.isNotEmpty() }
                } ?: return null
            val problem = selectProblem(reviewGroup, state.recentAttempts, solvedToday, random) ?: return null
            return Recommendation(
                problem = problem,
                group = reviewGroup,
                targetDifficulty = Difficulty.clamp(state.currentDifficulty),
                reason = RecommendationReason.REVIEW,
                showExplanation = false,
            )
        }

        // 규칙7: 직전 한 문제만 틀렸으면(혼조 유지 상황) 같은 그룹의 다른 문제로 재도전.
        private fun recommendRetry(
            state: LearnerState,
            groups: List<ProblemGroup>,
            targetDifficulty: Int,
            solvedToday: Set<String>,
            random: Random,
        ): Recommendation? {
            val last = state.recentAttempts.lastOrNull() ?: return null
            if (last.isCorrect) return null
            val lastGroup =
                groups.firstOrNull { group -> group.problems.any { it.id == last.problemId } }
                    ?: return null
            if (lastGroup.difficulty != targetDifficulty || lastGroup.problems.size < 2) return null

            val problem = selectProblem(lastGroup, state.recentAttempts, solvedToday, random) ?: return null
            // 방금 틀린 바로 그 문제(또는 내용이 똑같은 쌍둥이)를 다시 내는 건 재도전이 아니라 반복이다
            // — 그 경우 일반 흐름으로.
            val lastProblem = lastGroup.problems.firstOrNull { it.id == last.problemId }
            if (problem.id == last.problemId || problem.contentKey() == lastProblem?.contentKey()) return null
            return Recommendation(
                problem = problem,
                group = lastGroup,
                targetDifficulty = targetDifficulty,
                reason = RecommendationReason.RETRY,
                showExplanation = false,
            )
        }

        // 판정에 쓸 시도 수 — 평생 시도 중 워밍업을 뺀 만큼(최근 창보다 크면 창 전체).
        private fun scoredAttemptCount(lifetimeAttemptCount: Int): Int = (lifetimeAttemptCount - RecommendationRules.WARMUP_PROBLEMS).coerceAtLeast(0)

        private data class Decision(
            val difficulty: Int,
            val reason: RecommendationReason,
        )

        private fun decideDifficulty(
            state: LearnerState,
            problemsById: Map<String, Problem>,
        ): Decision {
            val attempts = state.recentAttempts
            val current = Difficulty.clamp(state.currentDifficulty)
            if (attempts.isEmpty()) return Decision(current, RecommendationReason.START)

            // 규칙4(정체): 현재 난이도에서 누적 오답이 임계 이상이고 **직전 시도도 오답**이면
            // 해설 + 선수 개념(난이도 −1)으로. 직전을 맞힌 아이는 막힌 상태가 아니므로 발동하지 않는다 —
            // 옛 오답이 최근 창에 남아 "연속으로 맞히는데도 강등"되는 사고(사용자 피드백 2026-08)를 막는다.
            val wrongAtCurrent =
                attempts.count { attempt ->
                    !attempt.isCorrect && problemsById[attempt.problemId]?.difficulty == current
                }
            val lastWasWrong = attempts.last().isCorrect.not()
            if (lastWasWrong && wrongAtCurrent >= RecommendationRules.STAGNATION_WRONG) {
                return Decision(Difficulty.clamp(current - 1), RecommendationReason.REMEDIATION)
            }

            // 규칙1(상승): 최근 연속 정답.
            val trailingCorrect = attempts.takeLastWhile { it.isCorrect }.size
            if (trailingCorrect >= RecommendationRules.PROMOTE_STREAK) {
                return Decision(Difficulty.clamp(current + 1), RecommendationReason.ADVANCED)
            }

            // 규칙2(하강): 최근 연속 오답.
            val trailingWrong = attempts.takeLastWhile { !it.isCorrect }.size
            if (trailingWrong >= RecommendationRules.DEMOTE_STREAK) {
                return Decision(Difficulty.clamp(current - 1), RecommendationReason.RETREATED)
            }

            // 규칙3(혼조): 같은 난이도 유지.
            return Decision(current, RecommendationReason.STAY)
        }

        // 규칙6: 목표 난이도 그룹을 고르되, 해당 난이도가 비어 있으면 난이도 차가 가장 작은 그룹으로 폴백.
        // 규칙5(영역 균형): 후보 중 '오늘 아직 안 푼 문제가 남은' 그룹을 우선(하루 중복 방지)하고,
        // 그 안에서 '오늘 가장 적게 낸 영역'을 골라 4영역이 고르게 돌게 한다.
        // [lastGroupId]와 같은 그룹은 다른 후보가 있으면 제외해 같은 유형이 연달아 나오지 않게 한다.
        private fun selectGroup(
            groups: List<ProblemGroup>,
            difficulty: Int,
            random: Random,
            lastGroupId: String?,
            solvedToday: Set<String>,
            areaLoadToday: Map<MathArea, Int>,
        ): ProblemGroup? {
            val nonEmpty = groups.filter { it.problems.isNotEmpty() }
            if (nonEmpty.isEmpty()) return null
            val exact = nonEmpty.filter { it.difficulty == difficulty }
            val atDifficulty =
                exact.ifEmpty {
                    val nearestDelta = nonEmpty.minOf { abs(it.difficulty - difficulty) }
                    nonEmpty.filter { abs(it.difficulty - difficulty) == nearestDelta }
                }
            // 하루 중복 방지: 오늘 안 낸 문제가 남은 그룹만. 다 소진됐으면(best-effort) 전체에서.
            val fresh = atDifficulty.filter { group -> group.problems.any { it.id !in solvedToday } }
            val eligible = fresh.ifEmpty { atDifficulty }
            // 영역 균형: 오늘 가장 적게 낸 영역의 그룹을 우선한다.
            val minLoad = eligible.minOf { areaLoadToday[it.area] ?: 0 }
            val balanced = eligible.filter { (areaLoadToday[it.area] ?: 0) == minLoad }
            val varied = balanced.filterNot { it.id == lastGroupId }
            return varied.ifEmpty { balanced }.random(random)
        }

        // 규칙5: 오늘 이미 낸 문제는 빼고(하루 중복 금지), 그중 최근에 풀지 않은 문제를 우선해 랜덤.
        // 오늘 그 그룹을 다 냈으면(best-effort) 그룹 전체에서 낸다.
        private fun selectProblem(
            group: ProblemGroup,
            recentAttempts: List<Attempt>,
            solvedToday: Set<String>,
            random: Random,
        ): Problem? {
            if (group.problems.isEmpty()) return null
            val notToday = group.problems.filterNot { it.id in solvedToday }
            val dayPool = notToday.ifEmpty { group.problems }
            val solvedRecently = recentAttempts.mapTo(mutableSetOf()) { it.problemId }
            val fresh = dayPool.filterNot { it.id in solvedRecently }
            val pool = fresh.ifEmpty { dayPool }
            return pool.random(random)
        }
    }
