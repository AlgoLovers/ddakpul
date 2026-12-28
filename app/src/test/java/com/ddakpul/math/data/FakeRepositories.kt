package com.ddakpul.math.data

import com.ddakpul.math.domain.model.Attempt
import com.ddakpul.math.domain.model.Difficulty
import com.ddakpul.math.domain.model.ExcludedProblem
import com.ddakpul.math.domain.model.LearnerState
import com.ddakpul.math.domain.model.MathArea
import com.ddakpul.math.domain.model.Problem
import com.ddakpul.math.domain.model.ProblemGroup
import com.ddakpul.math.domain.model.ReminderSettings
import com.ddakpul.math.domain.model.SessionGoals
import com.ddakpul.math.domain.model.SolutionVideo
import com.ddakpul.math.domain.repository.LearnerPreferencesRepository
import com.ddakpul.math.domain.repository.LearnerRepository
import com.ddakpul.math.domain.repository.ProblemFeedbackRepository
import com.ddakpul.math.domain.repository.ProblemRepository
import com.ddakpul.math.domain.repository.ReminderScheduler
import com.ddakpul.math.domain.repository.ReminderSettingsRepository
import com.ddakpul.math.domain.repository.SolutionVideoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

class FakeProblemRepository(
    private val groups: List<ProblemGroup>,
) : ProblemRepository {
    /** 문제은행을 읽은 횟수 — 미리 준비가 실제로 도는지 확인하는 용도. */
    var loadCount = 0
        private set

    override suspend fun getAllGroups(): List<ProblemGroup> {
        loadCount++
        return groups
    }

    override suspend fun getProblem(id: String): Problem? = groups.flatMap { it.problems }.firstOrNull { it.id == id }

    override suspend fun areaByProblemId(): Map<String, MathArea> = groups.flatMap { it.problems }.associate { it.id to it.area }
}

class FakeProblemFeedbackRepository : ProblemFeedbackRepository {
    private val exclusions = MutableStateFlow<List<ExcludedProblem>>(emptyList())

    override suspend fun exclude(
        problemId: String,
        reason: String?,
        timestampMillis: Long,
    ) {
        exclusions.value =
            exclusions.value.filterNot { it.problemId == problemId } +
            ExcludedProblem(problemId = problemId, reason = reason, excludedAtMillis = timestampMillis)
    }

    override suspend fun restore(problemId: String) {
        exclusions.value = exclusions.value.filterNot { it.problemId == problemId }
    }

    override suspend fun restoreAll() {
        exclusions.value = emptyList()
    }

    override suspend fun getExcludedIds(): Set<String> = exclusions.value.mapTo(mutableSetOf()) { it.problemId }

    override suspend fun getAllExclusions(): List<ExcludedProblem> = exclusions.value.sortedBy { it.excludedAtMillis }

    override fun observeExcludedCount(): Flow<Int> = exclusions.map { it.size }
}

class FakeLearnerRepository(
    initialDifficulty: Int = Difficulty.DEFAULT,
) : LearnerRepository {
    private val attempts = MutableStateFlow<List<Attempt>>(emptyList())

    var currentDifficulty: Int = initialDifficulty
        private set
    var setDifficultyCallCount: Int = 0
        private set

    val recordedAttempts: List<Attempt> get() = attempts.value

    override suspend fun getLearnerState(): LearnerState =
        LearnerState(
            currentDifficulty = currentDifficulty,
            areaMastery = emptyMap(),
            recentAttempts = attempts.value.filter { it.affectsDifficulty }.takeLast(RECENT_WINDOW),
        )

    override suspend fun getCurrentDifficulty(): Int = currentDifficulty

    override suspend fun recordAttempt(attempt: Attempt) {
        attempts.value = attempts.value + attempt
    }

    override suspend fun setCurrentDifficulty(difficulty: Int) {
        currentDifficulty = difficulty
        setDifficultyCallCount++
    }

    override fun observeAttempts(): Flow<List<Attempt>> = attempts.asStateFlow()

    override suspend fun getAllAttempts(): List<Attempt> = attempts.value

    override suspend fun resetProgress() {
        attempts.value = emptyList()
        currentDifficulty = Difficulty.DEFAULT
    }

    private companion object {
        const val RECENT_WINDOW = 10
    }
}

/** 해설 영상이 하나도 준비되지 않은 상태 — 풀이 흐름 테스트의 기본값. */
class FakeSolutionVideoRepository : SolutionVideoRepository {
    override suspend fun videoForMethod(methodCode: String?): SolutionVideo? = null

    override fun isCached(video: SolutionVideo): Boolean = false

    override suspend fun ensureLocal(
        video: SolutionVideo,
        onProgress: (received: Long, total: Long) -> Unit,
    ): String? = null
}

class FakeLearnerPreferencesRepository(
    dailyGoal: Int = SessionGoals.DAILY_GOAL_PROBLEMS,
    unlockAllLevels: Boolean = false,
) : LearnerPreferencesRepository {
    private val dailyGoalFlow = MutableStateFlow(dailyGoal)
    private val unlockAll = MutableStateFlow(unlockAllLevels)

    override fun observeDailyGoal(): Flow<Int> = dailyGoalFlow.asStateFlow()

    override suspend fun setDailyGoal(goal: Int) {
        dailyGoalFlow.value = goal
    }

    override fun observeUnlockAllLevels(): Flow<Boolean> = unlockAll.asStateFlow()

    override suspend fun getUnlockAllLevels(): Boolean = unlockAll.value

    override suspend fun setUnlockAllLevels(enabled: Boolean) {
        unlockAll.value = enabled
    }
}

class FakeReminderSettingsRepository(
    initial: ReminderSettings = ReminderSettings(),
) : ReminderSettingsRepository {
    private val settings = MutableStateFlow(initial)

    val current: ReminderSettings get() = settings.value

    override fun observe(): Flow<ReminderSettings> = settings.asStateFlow()

    override suspend fun get(): ReminderSettings = settings.value

    override suspend fun save(settings: ReminderSettings) {
        this.settings.value = settings
    }
}

/** 예약 시각만 기록하는 가짜 스케줄러 — null이면 예약 없음(취소됨). */
class FakeReminderScheduler : ReminderScheduler {
    var scheduledAt: Long? = null
        private set

    override fun scheduleAt(triggerAtMillis: Long) {
        scheduledAt = triggerAtMillis
    }

    override fun cancel() {
        scheduledAt = null
    }
}
