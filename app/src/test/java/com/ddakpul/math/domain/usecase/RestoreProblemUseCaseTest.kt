package com.ddakpul.math.domain.usecase

import com.ddakpul.math.data.FakeProblemFeedbackRepository
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test

class RestoreProblemUseCaseTest {
    private val feedback = FakeProblemFeedbackRepository()
    private val exclude = ExcludeProblemUseCase(feedback)
    private val restore = RestoreProblemUseCase(feedback)

    @Test
    fun restore_removesOnlyThatProblem() =
        runTest {
            exclude("d3-1", timestampMillis = 0L)
            exclude("d4-2", timestampMillis = 1L)

            restore("d3-1")

            assertThat(feedback.getExcludedIds()).containsExactly("d4-2")
            assertThat(feedback.observeExcludedCount().first()).isEqualTo(1)
        }

    @Test
    fun restore_notExcludedProblem_keepsList() =
        runTest {
            exclude("d3-1", timestampMillis = 0L)

            restore("unknown")

            assertThat(feedback.getExcludedIds()).containsExactly("d3-1")
        }
}
