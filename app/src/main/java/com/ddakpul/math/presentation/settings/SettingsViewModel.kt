package com.ddakpul.math.presentation.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ddakpul.math.domain.model.ExclusionReport
import com.ddakpul.math.domain.model.ReminderSettings
import com.ddakpul.math.domain.model.SessionGoals
import com.ddakpul.math.domain.usecase.BuildExclusionReportUseCase
import com.ddakpul.math.domain.usecase.ObserveDailyGoalUseCase
import com.ddakpul.math.domain.usecase.ObserveExcludedCountUseCase
import com.ddakpul.math.domain.usecase.ObserveReminderSettingsUseCase
import com.ddakpul.math.domain.usecase.ObserveUnlockAllLevelsUseCase
import com.ddakpul.math.domain.usecase.ResetProgressUseCase
import com.ddakpul.math.domain.usecase.RestoreProblemUseCase
import com.ddakpul.math.domain.usecase.SetDailyGoalUseCase
import com.ddakpul.math.domain.usecase.SetStudyReminderUseCase
import com.ddakpul.math.domain.usecase.SetUnlockAllLevelsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val dailyGoal: Int = SessionGoals.DAILY_GOAL_PROBLEMS,
    /** "별로예요"로 제외한 문제 수 — 내보내기 버튼의 라벨·활성화에 쓴다. */
    val excludedCount: Int = 0,
    /** 상위 난이도(기본 상한 위) 열기 스위치 상태. */
    val unlockAllLevels: Boolean = false,
    /** 학습 알림 켜짐 여부와 시각. */
    val reminder: ReminderSettings = ReminderSettings(),
)

@HiltViewModel
class SettingsViewModel
    @Inject
    constructor(
        observeDailyGoal: ObserveDailyGoalUseCase,
        observeExcludedCount: ObserveExcludedCountUseCase,
        observeUnlockAllLevels: ObserveUnlockAllLevelsUseCase,
        observeReminderSettings: ObserveReminderSettingsUseCase,
        private val setStudyReminder: SetStudyReminderUseCase,
        private val setDailyGoal: SetDailyGoalUseCase,
        private val setUnlockAllLevels: SetUnlockAllLevelsUseCase,
        private val resetProgress: ResetProgressUseCase,
        private val buildExclusionReport: BuildExclusionReportUseCase,
        private val restoreProblem: RestoreProblemUseCase,
        @ApplicationContext private val context: Context,
    ) : ViewModel() {
        val uiState: StateFlow<SettingsUiState> =
            combine(
                observeDailyGoal(),
                observeExcludedCount(),
                observeUnlockAllLevels(),
                observeReminderSettings(),
            ) { goal, excluded, unlockAll, reminder ->
                SettingsUiState(
                    dailyGoal = goal,
                    excludedCount = excluded,
                    unlockAllLevels = unlockAll,
                    reminder = reminder,
                )
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = SettingsUiState(),
            )

        /** 뺀 문제 목록(되돌리기 창). 수가 바뀔 때마다 다시 읽는다. */
        val excludedProblems: StateFlow<List<ExclusionReport.Entry>> =
            observeExcludedCount()
                .map { buildExclusionReport()?.entries.orEmpty() }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    initialValue = emptyList(),
                )

        fun restoreExcluded(problemId: String) {
            viewModelScope.launch { restoreProblem(problemId) }
        }

        // 내보내기 텍스트가 준비되면 UI가 공유 시트를 띄우고 소비(consume)하는 일회성 이벤트.
        private val _pendingShareText = MutableStateFlow<String?>(null)
        val pendingShareText: StateFlow<String?> = _pendingShareText.asStateFlow()

        fun setDailyGoal(goal: Int) {
            viewModelScope.launch { setDailyGoal.invoke(goal) }
        }

        fun setUnlockAllLevels(enabled: Boolean) {
            viewModelScope.launch { setUnlockAllLevels.invoke(enabled) }
        }

        fun setReminder(
            enabled: Boolean,
            minuteOfDay: Int,
        ) {
            viewModelScope.launch { setStudyReminder(enabled = enabled, minuteOfDay = minuteOfDay) }
        }

        fun resetProgress() {
            viewModelScope.launch { resetProgress.invoke() }
        }

        fun requestExclusionShare() {
            viewModelScope.launch { _pendingShareText.value = buildExclusionReport()?.toShareText(context) }
        }

        fun consumeShareText() {
            _pendingShareText.value = null
        }

        private companion object {
            const val STOP_TIMEOUT_MILLIS = 5_000L
        }
    }
