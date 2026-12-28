package com.ddakpul.math.domain.usecase

import com.ddakpul.math.data.FakeLearnerRepository
import com.ddakpul.math.data.FakeProblemFeedbackRepository
import com.ddakpul.math.domain.model.Difficulty
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test

class ResetProgressUseCaseTest {
    @Test
    fun reset_clearsDifficultyAndExcludedProblems() =
        runTest {
            val learner = FakeLearnerRepository(initialDifficulty = Difficulty.MAX)
            val feedback = FakeProblemFeedbackRepository()
            feedback.exclude("d3-1", reason = null, timestampMillis = 0L)

            ResetProgressUseCase(learner, feedback)()

            assertThat(learner.currentDifficulty).isEqualTo(Difficulty.DEFAULT)
            assertThat(feedback.getExcludedIds()).isEmpty()
        }
}
