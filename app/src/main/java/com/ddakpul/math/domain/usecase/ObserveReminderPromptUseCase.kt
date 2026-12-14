package com.ddakpul.math.domain.usecase

import com.ddakpul.math.domain.repository.LearnerRepository
import com.ddakpul.math.domain.repository.ReminderSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * 홈에 "매일 알림 받을까요?" 안내를 띄울지. 워밍업을 마친 뒤(첫 성공을 맛본 뒤)에 한 번만 묻는다 —
 * 아무것도 안 해 본 상태에서 권한부터 묻지 않는다. 답했거나 이미 켰으면 숨긴다.
 */
class ObserveReminderPromptUseCase
    @Inject
    constructor(
        private val reminderRepository: ReminderSettingsRepository,
        private val learnerRepository: LearnerRepository,
    ) {
        operator fun invoke(): Flow<Boolean> =
            combine(
                reminderRepository.observe(),
                learnerRepository.observeAttempts().map { it.size },
            ) { settings, attemptCount ->
                !settings.promptAnswered && !settings.enabled && attemptCount >= RecommendationRules.WARMUP_PROBLEMS
            }
    }
