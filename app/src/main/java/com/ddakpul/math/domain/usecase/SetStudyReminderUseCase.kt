package com.ddakpul.math.domain.usecase

import com.ddakpul.math.domain.model.ReminderSettings
import com.ddakpul.math.domain.repository.ReminderScheduler
import com.ddakpul.math.domain.repository.ReminderSettingsRepository
import com.ddakpul.math.domain.time.Clock
import javax.inject.Inject

/** 알림을 켜고/끄고 시각을 바꾼다. 저장과 함께 OS 예약도 맞추고, 홈 안내에 답한 것으로 기록한다. */
class SetStudyReminderUseCase
    @Inject
    constructor(
        private val repository: ReminderSettingsRepository,
        private val scheduler: ReminderScheduler,
        private val clock: Clock,
    ) {
        suspend operator fun invoke(
            enabled: Boolean,
            minuteOfDay: Int,
        ) {
            val settings =
                ReminderSettings(
                    enabled = enabled,
                    minuteOfDay = normalizeMinuteOfDay(minuteOfDay),
                    promptAnswered = true,
                )
            repository.save(settings)
            applyReminderSchedule(settings, scheduler, clock)
        }
    }
