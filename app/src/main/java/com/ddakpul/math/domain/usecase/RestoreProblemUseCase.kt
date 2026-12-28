package com.ddakpul.math.domain.usecase

import com.ddakpul.math.domain.repository.ProblemFeedbackRepository
import javax.inject.Inject

/** "별로예요"로 뺀 문제를 되돌린다. 되돌린 문제는 추천·학습지에 다시 나올 수 있다. */
class RestoreProblemUseCase
    @Inject
    constructor(
        private val feedbackRepository: ProblemFeedbackRepository,
    ) {
        suspend operator fun invoke(problemId: String) {
            feedbackRepository.restore(problemId)
        }
    }
