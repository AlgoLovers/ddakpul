package com.ddakpul.math.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ddakpul.math.domain.model.LearningStats
import com.ddakpul.math.domain.model.SessionGoals
import com.ddakpul.math.domain.model.StudyReminders
import com.ddakpul.math.domain.time.Clock
import com.ddakpul.math.domain.usecase.CountDueReviewsUseCase
import com.ddakpul.math.domain.usecase.DismissReminderPromptUseCase
import com.ddakpul.math.domain.usecase.ObserveDailyGoalUseCase
import com.ddakpul.math.domain.usecase.ObserveLearningStatsUseCase
import com.ddakpul.math.domain.usecase.ObserveReminderPromptUseCase
import com.ddakpul.math.domain.usecase.RescheduleStudyReminderUseCase
import com.ddakpul.math.domain.usecase.SetStudyReminderUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val stats: LearningStats? = null,
    val dailyGoal: Int = SessionGoals.DAILY_GOAL_PROBLEMS,
    /** 오늘 복습이 만기된 그룹 수 — 0이면 복습 카드를 숨긴다. */
    val reviewDueCount: Int = 0,
    /** 워밍업을 마친 뒤 한 번만 보이는 "매일 알림 받을까요?" 안내. */
    val showReminderPrompt: Boolean = false,
)

@HiltViewModel
class HomeViewModel
    @Inject
    constructor(
        observeStats: ObserveLearningStatsUseCase,
        observeDailyGoal: ObserveDailyGoalUseCase,
        countDueReviews: CountDueReviewsUseCase,
        observeReminderPrompt: ObserveReminderPromptUseCase,
        private val setStudyReminder: SetStudyReminderUseCase,
        private val dismissReminderPrompt: DismissReminderPromptUseCase,
        rescheduleStudyReminder: RescheduleStudyReminderUseCase,
        clock: Clock,
    ) : ViewModel() {
        init {
            // 강제 종료·앱 업데이트로 알람 예약이 지워졌을 수 있다 — 홈을 열 때마다 설정대로 다시 맞춘다.
            viewModelScope.launch { rescheduleStudyReminder() }
        }

        val uiState: StateFlow<HomeUiState> =
            combine(
                observeStats(
                    zoneOffsetMillis = clock.zoneOffsetMillis(),
                    nowMillis = clock::nowMillis,
                ),
                observeDailyGoal(),
                observeReminderPrompt(),
            ) { stats, goal, showReminderPrompt ->
                // 시도 기록이 바뀔 때마다 stats가 다시 흐르므로, 복습 만기 수도 같은 타이밍에 재계산된다.
                val now = clock.nowMillis()
                HomeUiState(
                    stats = stats,
                    dailyGoal = goal,
                    reviewDueCount =
                        countDueReviews(
                            zoneOffsetMillis = clock.zoneOffsetMillis(),
                            nowMillis = now,
                        ),
                    showReminderPrompt = showReminderPrompt,
                )
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = HomeUiState(),
            )

        /** 안내에서 알림을 받기로 했다(권한까지 허용) — 기본 시각으로 켠다. */
        fun acceptReminderPrompt() {
            viewModelScope.launch { setStudyReminder(enabled = true, minuteOfDay = StudyReminders.DEFAULT_MINUTE_OF_DAY) }
        }

        /** "괜찮아요" 또는 권한 거절 — 다시 묻지 않는다. */
        fun dismissReminderPrompt() {
            viewModelScope.launch { dismissReminderPrompt.invoke() }
        }

        private companion object {
            const val STOP_TIMEOUT_MILLIS = 5_000L
        }
    }
