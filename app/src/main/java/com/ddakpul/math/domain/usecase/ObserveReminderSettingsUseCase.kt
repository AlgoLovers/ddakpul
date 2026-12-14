package com.ddakpul.math.domain.usecase

import com.ddakpul.math.domain.model.ReminderSettings
import com.ddakpul.math.domain.repository.ReminderSettingsRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** 학습 알림 설정 스트림(켜짐 여부·시각). */
class ObserveReminderSettingsUseCase
    @Inject
    constructor(
        private val repository: ReminderSettingsRepository,
    ) {
        operator fun invoke(): Flow<ReminderSettings> = repository.observe()
    }
