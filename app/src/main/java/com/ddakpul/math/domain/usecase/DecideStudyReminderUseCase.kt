package com.ddakpul.math.domain.usecase

import com.ddakpul.math.domain.model.ReminderDecision
import com.ddakpul.math.domain.repository.LearnerPreferencesRepository
import com.ddakpul.math.domain.repository.LearnerRepository
import com.ddakpul.math.domain.repository.ReminderSettingsRepository
import com.ddakpul.math.domain.time.Clock
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * 알림이 울릴 시각에 보낼지, 무엇을 보낼지 정한다. 오늘 푼 수는 홈의 목표 카드와 같은 기준(복습 제외).
 * 문구 개수는 화면 계층이 가진 문구 목록 크기로 받는다 — 도메인은 몇 번째 문구인지만 고른다.
 */
class DecideStudyReminderUseCase
    @Inject
    constructor(
        private val reminderRepository: ReminderSettingsRepository,
        private val learnerRepository: LearnerRepository,
        private val preferencesRepository: LearnerPreferencesRepository,
        private val clock: Clock,
    ) {
        suspend operator fun invoke(
            startVariants: Int,
            continueVariants: Int,
        ): ReminderDecision {
            if (!reminderRepository.get().enabled) return ReminderDecision.Skip
            val offset = clock.zoneOffsetMillis()
            val today = epochDay(clock.nowMillis(), offset)
            val solvedToday =
                learnerRepository.getAllAttempts().count { !it.reviewMode && epochDay(it.timestamp, offset) == today }
            val goal = preferencesRepository.observeDailyGoal().first()
            return when {
                solvedToday >= goal -> {
                    ReminderDecision.Skip
                }

                solvedToday == 0 -> {
                    ReminderDecision.Start(goal = goal, variant = rotatingVariant(today, startVariants))
                }

                else -> {
                    ReminderDecision.Continue(
                        remaining = goal - solvedToday,
                        variant = rotatingVariant(today, continueVariants),
                    )
                }
            }
        }
    }
