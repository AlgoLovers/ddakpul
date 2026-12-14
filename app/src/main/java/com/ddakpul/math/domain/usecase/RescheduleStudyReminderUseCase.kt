package com.ddakpul.math.domain.usecase

import com.ddakpul.math.domain.repository.ReminderScheduler
import com.ddakpul.math.domain.repository.ReminderSettingsRepository
import com.ddakpul.math.domain.time.Clock
import javax.inject.Inject

/**
 * 저장된 설정대로 다음 알림을 다시 예약한다. 알림이 울린 직후(다음 날 것), 재부팅·시간대 변경 뒤,
 * 앱을 열 때(강제 종료로 예약이 지워진 경우 복구) 부른다. 같은 예약을 덮어쓰므로 여러 번 불러도 안전하다.
 */
class RescheduleStudyReminderUseCase
    @Inject
    constructor(
        private val repository: ReminderSettingsRepository,
        private val scheduler: ReminderScheduler,
        private val clock: Clock,
    ) {
        suspend operator fun invoke() {
            applyReminderSchedule(repository.get(), scheduler, clock)
        }
    }
