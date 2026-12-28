package com.ddakpul.math.domain.usecase

import com.ddakpul.math.domain.repository.LearnerRepository
import com.ddakpul.math.domain.repository.ProblemFeedbackRepository
import javax.inject.Inject

/** 모든 학습 기록과 난이도, "별로예요" 표시를 처음 상태로 되돌린다(설정 화면의 안내와 같은 범위). */
class ResetProgressUseCase
    @Inject
    constructor(
        private val learnerRepository: LearnerRepository,
        private val feedbackRepository: ProblemFeedbackRepository,
    ) {
        suspend operator fun invoke() {
            learnerRepository.resetProgress()
            feedbackRepository.restoreAll()
        }
    }
