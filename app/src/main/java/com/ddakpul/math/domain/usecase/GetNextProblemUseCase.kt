package com.ddakpul.math.domain.usecase

import com.ddakpul.math.domain.common.AppError
import com.ddakpul.math.domain.common.AppResult
import com.ddakpul.math.domain.model.Difficulty
import com.ddakpul.math.domain.model.Recommendation
import com.ddakpul.math.domain.model.RecommendationReason
import com.ddakpul.math.domain.repository.LearnerPreferencesRepository
import com.ddakpul.math.domain.repository.LearnerRepository
import javax.inject.Inject

/**
 * 저장소에서 문제은행·학습자 상태·복습 만기 목록을 모아 [RecommendNextProblemUseCase]로
 * 다음 문제를 정하고, 난이도가 바뀌었으면 진행 상태에 반영한다. ViewModel은 이 UseCase만 호출한다.
 * 문제은행은 [GetActiveProblemGroupsUseCase]를 거치므로 "별로예요"로 제외한 문제는 나오지 않는다.
 *
 * 시간([nowMillis]·[zoneOffsetMillis])과 오늘 푼 수([todaySolved])는 호출부가 주입해
 * domain을 순수하게 유지한다.
 */
class GetNextProblemUseCase
    @Inject
    constructor(
        private val getActiveGroups: GetActiveProblemGroupsUseCase,
        private val learnerRepository: LearnerRepository,
        private val preferencesRepository: LearnerPreferencesRepository,
        private val recommend: RecommendNextProblemUseCase,
        private val computeReviewQueue: ComputeReviewQueueUseCase,
    ) {
        suspend operator fun invoke(
            todaySolved: Int,
            zoneOffsetMillis: Long,
            nowMillis: Long,
        ): AppResult<Recommendation> {
            val allGroups = getActiveGroups()
            if (allGroups.isEmpty()) return AppResult.Failure(AppError.EmptyProblemBank)

            // '상위 난이도 열기'가 꺼져 있으면 기본 상한까지만 — 문제은행 자체를 걸러 상한 위 문제는 안 나오게.
            val unlockAll = preferencesRepository.getUnlockAllLevels()
            val groups =
                if (unlockAll) {
                    allGroups
                } else {
                    allGroups.filter { it.difficulty <= Difficulty.DEFAULT_OPEN_MAX }
                }
            if (groups.isEmpty()) return AppResult.Failure(AppError.EmptyProblemBank)

            val state = learnerRepository.getLearnerState()
            val allAttempts = learnerRepository.getAllAttempts()
            val reviewQueue =
                computeReviewQueue(
                    attempts = allAttempts,
                    groups = groups,
                    zoneOffsetMillis = zoneOffsetMillis,
                    nowMillis = nowMillis,
                )
            // 오늘(로컬 자정 기준) 이미 낸 문제들 — 같은 문제 하루 중복 방지 + 영역 균형의 입력.
            val today = epochDay(nowMillis, zoneOffsetMillis)
            val todayProblemIds =
                allAttempts
                    .filter { epochDay(it.timestamp, zoneOffsetMillis) == today }
                    .map { it.problemId }
            val recommendation =
                recommend(
                    state = state,
                    groups = groups,
                    reviewDueGroupIds = reviewQueue,
                    todaySolved = todaySolved,
                    todayProblemIds = todayProblemIds,
                    lifetimeAttemptCount = allAttempts.count { it.affectsDifficulty },
                ) ?: return AppResult.Failure(AppError.NoProblemAvailable)

            // '상위 난이도 열기'가 꺼져 있으면 추천 난이도를 기본 상한으로 고정한다(그 위 문제는 애초에 걸러졌다).
            val effectiveDifficulty =
                if (unlockAll) {
                    recommendation.targetDifficulty
                } else {
                    minOf(recommendation.targetDifficulty, Difficulty.DEFAULT_OPEN_MAX)
                }

            // 워밍업은 한 칸 쉽게 '빌려' 낼 뿐 — 고른 시작 난이도를 덮어쓰지 않는다.
            val isWarmup = recommendation.reason == RecommendationReason.WARMUP
            if (!isWarmup && effectiveDifficulty != state.currentDifficulty) {
                learnerRepository.setCurrentDifficulty(effectiveDifficulty)
            }
            return AppResult.Success(
                recommendation.copy(targetDifficulty = effectiveDifficulty),
            )
        }
    }
