package com.ddakpul.math.domain.usecase

import com.ddakpul.math.domain.model.Attempt
import com.ddakpul.math.domain.model.Difficulty
import com.ddakpul.math.domain.model.MathArea
import com.ddakpul.math.domain.model.Problem
import com.ddakpul.math.domain.model.ProblemGroup
import com.ddakpul.math.domain.repository.LearnerPreferencesRepository
import com.ddakpul.math.domain.repository.LearnerRepository
import javax.inject.Inject
import kotlin.math.abs
import kotlin.random.Random

/** 학습지 출제 방식. */
enum class WorksheetSource {
    /** 딱풀 추천 — 현재 난이도 주변에서 최근에 안 푼 문제. */
    RECOMMENDED,

    /** 오답 위주 — 최근에 틀린 문제를 먼저 담고 나머지를 추천으로 채움(오답노트 인쇄). */
    WRONG_FIRST,
}

/** 학습지 구성 옵션. [area]가 null이면 전체 영역. */
data class WorksheetSpec(
    val count: Int,
    val source: WorksheetSource,
    val area: MathArea? = null,
)

/**
 * 인쇄용 학습지에 담을 문제를 고른다. 선택 자체는 순수 함수
 * [selectWorksheetProblems]가 하고, 여기서는 저장소에서 입력만 모은다.
 * "별로예요"로 제외한 문제는 학습지에도 실리지 않는다([GetActiveProblemGroupsUseCase]).
 */
class BuildWorksheetUseCase
    @Inject
    constructor(
        private val getActiveGroups: GetActiveProblemGroupsUseCase,
        private val learnerRepository: LearnerRepository,
        private val preferencesRepository: LearnerPreferencesRepository,
    ) {
        suspend operator fun invoke(
            spec: WorksheetSpec,
            random: Random = Random.Default,
        ): List<Problem> {
            // 앱에서 안 나오는 난이도가 종이로 나가면 안 된다 — 상위 난이도 잠금을 학습지도 따른다.
            val unlockAll = preferencesRepository.getUnlockAllLevels()
            val groups =
                getActiveGroups().let { all ->
                    if (unlockAll) all else all.filter { it.difficulty <= Difficulty.DEFAULT_OPEN_MAX }
                }
            val state = learnerRepository.getLearnerState()
            return selectWorksheetProblems(
                spec = spec,
                groups = groups,
                recentAttempts = state.recentAttempts,
                currentDifficulty = state.currentDifficulty,
                random = random,
            )
        }
    }

/** 학습지 선택에서 "현재 난이도 주변"으로 인정할 난이도 차. */
private const val DIFFICULTY_BAND = 1

/**
 * 순수 선택 로직 — 단위 테스트로 검증한다.
 *
 * 1. [WorksheetSource.WRONG_FIRST]면 최근 오답 문제(최신 우선, 중복 제거)를 먼저 담는다.
 * 2. 나머지는 현재 난이도 ±[DIFFICULTY_BAND] 범위에서 고른다. 고르는 순서(앞 단계가 모자랄 때만 다음 단계):
 *    (a) 최근에 안 푼 문제 · 아직 안 쓴 유형(그룹) — 한 유형에서 하나씩
 *    (b) 최근에 안 푼 문제 · 이미 쓴 유형
 *    (c) 최근에 푼 문제 · 아직 안 쓴 유형
 *    (d) 최근에 푼 문제 · 이미 쓴 유형
 *    생성 문항은 한 그룹이 "같은 틀에 숫자·이름만 바꾼" 형제라서, 한 장에 같은 그룹이 여러 개 실리면
 *    아이에게는 같은 문제가 반복된 것으로 보인다(2026-12 제보). 그래서 유형이 남아 있는 한 그룹당 하나만 싣는다.
 * 3. 어느 단계에서든 내용이 같은 문제([contentKey])는 한 장에 두 번 싣지 않는다 — id가 달라도 마찬가지.
 * 4. 쉬움→어려움 순으로 놓되, 같은 난이도 안에서는 같은 그룹이 연속하지 않도록 섞는다 — 블록 연습 대신
 *    인터리빙이 장기 기억에 유리하다(Rohrer 2020).
 */
internal fun selectWorksheetProblems(
    spec: WorksheetSpec,
    groups: List<ProblemGroup>,
    recentAttempts: List<Attempt>,
    currentDifficulty: Int,
    random: Random,
): List<Problem> {
    val all =
        groups
            .flatMap { it.problems }
            // 구성형(등분 퍼즐)은 종이에 옮길 수 없다 — 격자를 그리지 못하고 보기·정답도 없어
            // 인쇄하면 풀 수 없는 문항이 되고, 정답지 생성은 인덱스 −1로 크래시한다(2026-08 QA).
            .filterNot { it.isDissection }
            .filter { spec.area == null || it.area == spec.area }
            .distinctBy { it.id }
    if (all.isEmpty() || spec.count <= 0) return emptyList()
    val byId = all.associateBy { it.id }

    val picker = WorksheetPicker(spec.count)
    if (spec.source == WorksheetSource.WRONG_FIRST) {
        recentAttempts
            .filter { !it.isCorrect }
            .map { it.problemId }
            .reversed()
            .distinct()
            .mapNotNull { byId[it] }
            .forEach { picker.add(it, allowUsedGroup = true) }
    }

    val solvedRecently = recentAttempts.mapTo(mutableSetOf()) { it.problemId }
    val remaining = all.filter { !picker.contains(it) }
    val band = remaining.filter { abs(it.difficulty - currentDifficulty) <= DIFFICULTY_BAND }
    val pool = band.ifEmpty { remaining }
    val (fresh, seen) = pool.partition { it.id !in solvedRecently }
    val freshShuffled = fresh.shuffled(random)
    val seenShuffled = seen.shuffled(random)
    // (a)~(d) 순서 — 2번 KDoc 참고. 앞 단계에서 다 채우면 뒤 단계는 아무것도 더하지 않는다.
    val passes =
        listOf(
            freshShuffled to false,
            freshShuffled to true,
            seenShuffled to false,
            seenShuffled to true,
        )
    passes.forEach { (candidates, allowUsedGroup) ->
        candidates.forEach { picker.add(it, allowUsedGroup) }
    }

    return orderForWorksheet(picker.selected, random)
}

/** 학습지에 담을 문제를 모은다. 개수 상한·내용 중복·유형(그룹) 사용 여부를 한곳에서 지킨다. */
private class WorksheetPicker(
    private val capacity: Int,
) {
    val selected = mutableListOf<Problem>()
    private val ids = mutableSetOf<String>()
    private val contentKeys = mutableSetOf<ProblemContentKey>()
    private val groupIds = mutableSetOf<String>()

    fun contains(problem: Problem): Boolean = problem.id in ids || problem.contentKey() in contentKeys

    fun add(
        problem: Problem,
        allowUsedGroup: Boolean,
    ) {
        if (selected.size >= capacity || contains(problem)) return
        if (!allowUsedGroup && problem.groupId in groupIds) return
        selected += problem
        ids += problem.id
        contentKeys += problem.contentKey()
        groupIds += problem.groupId
    }
}

/**
 * 인쇄 순서: 쉬움→어려움. 같은 난이도 안에서는 같은 그룹이 연속하지 않게 섞는다.
 * (예전에는 화면에서 난이도로 다시 정렬해 인터리빙이 깨지고, 같은 그룹 형제 문항이 나란히 붙었다.)
 */
private fun orderForWorksheet(
    problems: List<Problem>,
    random: Random,
): List<Problem> =
    problems
        .groupBy { it.difficulty }
        .toSortedMap()
        .values
        .flatMap { interleaveByGroup(it, random) }

/** 같은 그룹이 연속하지 않도록 그리디하게 배치한다(불가능하면 그대로 잇는다). */
private fun interleaveByGroup(
    problems: List<Problem>,
    random: Random,
): List<Problem> {
    val remaining = problems.shuffled(random).toMutableList()
    val result = mutableListOf<Problem>()
    while (remaining.isNotEmpty()) {
        val lastGroup = result.lastOrNull()?.groupId
        val next =
            remaining.firstOrNull { it.groupId != lastGroup }
                ?: remaining.first()
        remaining.remove(next)
        result.add(next)
    }
    return result
}
