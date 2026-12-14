package com.ddakpul.math.domain.usecase

import com.ddakpul.math.data.FakeLearnerPreferencesRepository
import com.ddakpul.math.data.FakeLearnerRepository
import com.ddakpul.math.data.FakeReminderScheduler
import com.ddakpul.math.data.FakeReminderSettingsRepository
import com.ddakpul.math.domain.common.MILLIS_PER_DAY
import com.ddakpul.math.domain.model.Attempt
import com.ddakpul.math.domain.model.ReminderDecision
import com.ddakpul.math.domain.model.ReminderSettings
import com.ddakpul.math.domain.model.StudyReminders
import com.ddakpul.math.domain.time.FakeClock
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test

class StudyReminderTest {
    // 한국 시간(UTC+9) 기준 어느 날 자정. 날짜 수가 정확히 떨어지도록 epoch 일수로 잡는다.
    private val kst = 9 * HOUR
    private val day = 20_000L
    private val localMidnight = day * MILLIS_PER_DAY - kst

    private fun at(
        hour: Int,
        minute: Int = 0,
    ): Long = localMidnight + hour * HOUR + minute * MINUTE

    // --- 다음 알림 시각 ---

    @Test
    fun nextReminder_laterToday_whenTimeNotYetPassed() {
        val next = nextReminderMillis(nowMillis = at(8), zoneOffsetMillis = kst, minuteOfDay = 19 * 60)

        assertThat(next).isEqualTo(at(19))
    }

    @Test
    fun nextReminder_tomorrow_whenTimeAlreadyPassed() {
        val next = nextReminderMillis(nowMillis = at(20), zoneOffsetMillis = kst, minuteOfDay = 19 * 60)

        assertThat(next).isEqualTo(at(19) + MILLIS_PER_DAY)
    }

    @Test
    fun nextReminder_exactlyNow_movesToTomorrow() {
        // 알림이 울린 바로 그 순간 다시 예약할 때 같은 시각으로 또 울리면 안 된다.
        val next = nextReminderMillis(nowMillis = at(19), zoneOffsetMillis = kst, minuteOfDay = 19 * 60)

        assertThat(next).isEqualTo(at(19) + MILLIS_PER_DAY)
    }

    @Test
    fun nextReminder_usesLocalTime_notUtc() {
        // 한국 새벽 1시(UTC로는 전날 16시)에 저녁 7시를 고르면 같은 로컬 날의 19시다.
        val next = nextReminderMillis(nowMillis = at(1), zoneOffsetMillis = kst, minuteOfDay = 19 * 60)

        assertThat(next).isEqualTo(at(19))
    }

    @Test
    fun nextReminder_outOfRangeMinute_isNormalized() {
        val next = nextReminderMillis(nowMillis = at(8), zoneOffsetMillis = kst, minuteOfDay = StudyReminders.MINUTES_PER_DAY + 30)

        assertThat(next).isEqualTo(at(0, 30) + MILLIS_PER_DAY)
    }

    // --- 문구 순환 ---

    @Test
    fun rotatingVariant_consecutiveDays_neverRepeat() {
        val variants = (0L until 10L).map { rotatingVariant(day + it, 5) }

        variants.zipWithNext().forEach { (a, b) -> assertThat(a).isNotEqualTo(b) }
        assertThat(variants.toSet()).containsExactly(0, 1, 2, 3, 4)
    }

    @Test
    fun rotatingVariant_noVariants_isZero() {
        assertThat(rotatingVariant(day, 0)).isEqualTo(0)
    }

    // --- 켜기·끄기·재예약 ---

    @Test
    fun enable_savesAndSchedulesNextTime() =
        runTest {
            val repo = FakeReminderSettingsRepository()
            val scheduler = FakeReminderScheduler()
            val clock = FakeClock(now = at(8), offsetMillis = kst)

            SetStudyReminderUseCase(repo, scheduler, clock)(enabled = true, minuteOfDay = 20 * 60)

            assertThat(repo.current).isEqualTo(ReminderSettings(enabled = true, minuteOfDay = 20 * 60, promptAnswered = true))
            assertThat(scheduler.scheduledAt).isEqualTo(at(20))
        }

    @Test
    fun disable_cancelsSchedule() =
        runTest {
            val repo = FakeReminderSettingsRepository()
            val scheduler = FakeReminderScheduler()
            val clock = FakeClock(now = at(8), offsetMillis = kst)
            val setReminder = SetStudyReminderUseCase(repo, scheduler, clock)

            setReminder(enabled = true, minuteOfDay = 20 * 60)
            setReminder(enabled = false, minuteOfDay = 20 * 60)

            assertThat(repo.current.enabled).isFalse()
            assertThat(scheduler.scheduledAt).isNull()
        }

    @Test
    fun reschedule_afterFiring_setsTomorrow() =
        runTest {
            val repo = FakeReminderSettingsRepository(ReminderSettings(enabled = true, minuteOfDay = 19 * 60))
            val scheduler = FakeReminderScheduler()
            val clock = FakeClock(now = at(19, 1), offsetMillis = kst)

            RescheduleStudyReminderUseCase(repo, scheduler, clock)()

            assertThat(scheduler.scheduledAt).isEqualTo(at(19) + MILLIS_PER_DAY)
        }

    @Test
    fun reschedule_whenDisabled_cancels() =
        runTest {
            val repo = FakeReminderSettingsRepository(ReminderSettings(enabled = false))
            val scheduler = FakeReminderScheduler().apply { scheduleAt(123L) }

            RescheduleStudyReminderUseCase(repo, scheduler, FakeClock(now = at(8), offsetMillis = kst))()

            assertThat(scheduler.scheduledAt).isNull()
        }

    // --- 보낼지·무엇을 보낼지 ---

    private suspend fun decide(
        enabled: Boolean = true,
        goal: Int = 10,
        attempts: List<Attempt> = emptyList(),
        now: Long = at(19),
    ): ReminderDecision {
        val learner = FakeLearnerRepository()
        attempts.forEach { learner.recordAttempt(it) }
        return DecideStudyReminderUseCase(
            reminderRepository = FakeReminderSettingsRepository(ReminderSettings(enabled = enabled)),
            learnerRepository = learner,
            preferencesRepository = FakeLearnerPreferencesRepository(dailyGoal = goal),
            clock = FakeClock(now = now, offsetMillis = kst),
        )(startVariants = 5, continueVariants = 3)
    }

    private fun solvedAt(
        time: Long,
        review: Boolean = false,
    ) = Attempt(problemId = "p", isCorrect = true, timeSpentSec = 10, timestamp = time, reviewMode = review)

    @Test
    fun decide_nothingSolvedToday_sendsStartWithGoal() =
        runTest {
            val decision = decide(goal = 10)

            assertThat(decision).isEqualTo(ReminderDecision.Start(goal = 10, variant = rotatingVariant(day, 5)))
        }

    @Test
    fun decide_someSolvedToday_sendsRemainingCount() =
        runTest {
            val decision = decide(goal = 10, attempts = List(4) { solvedAt(at(9)) })

            assertThat(decision).isEqualTo(ReminderDecision.Continue(remaining = 6, variant = rotatingVariant(day, 3)))
        }

    @Test
    fun decide_goalMetToday_skips() =
        runTest {
            assertThat(decide(goal = 5, attempts = List(5) { solvedAt(at(9)) })).isEqualTo(ReminderDecision.Skip)
        }

    @Test
    fun decide_yesterdaysAttempts_doNotCountForToday() =
        runTest {
            val decision = decide(goal = 5, attempts = List(5) { solvedAt(at(22) - MILLIS_PER_DAY) })

            assertThat(decision).isInstanceOf(ReminderDecision.Start::class.java)
        }

    @Test
    fun decide_reviewAttempts_doNotCountTowardGoal() =
        runTest {
            val decision = decide(goal = 5, attempts = List(5) { solvedAt(at(9), review = true) })

            assertThat(decision).isInstanceOf(ReminderDecision.Start::class.java)
        }

    @Test
    fun decide_disabled_skips() =
        runTest {
            assertThat(decide(enabled = false)).isEqualTo(ReminderDecision.Skip)
        }

    // --- 홈 안내 ---

    @Test
    fun prompt_hiddenUntilWarmupDone_thenShownOnce() =
        runTest {
            val repo = FakeReminderSettingsRepository()
            val learner = FakeLearnerRepository()
            val prompt = ObserveReminderPromptUseCase(repo, learner)

            repeat(RecommendationRules.WARMUP_PROBLEMS - 1) { learner.recordAttempt(solvedAt(at(9))) }
            assertThat(prompt().first()).isFalse()

            learner.recordAttempt(solvedAt(at(9)))
            assertThat(prompt().first()).isTrue()

            DismissReminderPromptUseCase(repo)()
            assertThat(prompt().first()).isFalse()
            assertThat(repo.current.enabled).isFalse()
        }

    @Test
    fun prompt_hiddenOnceEnabledFromSettings() =
        runTest {
            val repo = FakeReminderSettingsRepository()
            val learner = FakeLearnerRepository()
            repeat(RecommendationRules.WARMUP_PROBLEMS) { learner.recordAttempt(solvedAt(at(9))) }

            SetStudyReminderUseCase(repo, FakeReminderScheduler(), FakeClock(now = at(8), offsetMillis = kst))(true, 19 * 60)

            assertThat(ObserveReminderPromptUseCase(repo, learner)().first()).isFalse()
        }

    private companion object {
        const val MINUTE = 60_000L
        const val HOUR = 60 * MINUTE
    }
}
