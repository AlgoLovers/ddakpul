package com.ddakpul.math.domain.usecase

import com.ddakpul.math.domain.repository.ReminderSettingsRepository
import javax.inject.Inject

/** 홈 안내에서 "괜찮아요"를 골랐다 — 다시 묻지 않는다. 알림은 켜지 않는다. */
class DismissReminderPromptUseCase
    @Inject
    constructor(
        private val repository: ReminderSettingsRepository,
    ) {
        suspend operator fun invoke() {
            repository.save(repository.get().copy(promptAnswered = true))
        }
    }
