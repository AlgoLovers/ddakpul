package com.ddakpul.math.presentation.onboarding

import com.ddakpul.math.data.FakeProblemRepository
import com.ddakpul.math.domain.repository.OnboardingRepository
import com.ddakpul.math.domain.usecase.CompleteOnboardingUseCase
import com.ddakpul.math.domain.usecase.ObserveOnboardingCompleteUseCase
import com.ddakpul.math.domain.usecase.PrepareProblemBankUseCase
import com.ddakpul.math.domain.usecase.TestFixtures
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {
    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `소개를 마치기 전에 문제은행을 미리 준비한다`() {
        val problems = FakeProblemRepository(TestFixtures.standardGroups())

        OnboardingViewModel(
            observeOnboardingComplete = ObserveOnboardingCompleteUseCase(FirstRun),
            completeOnboarding = CompleteOnboardingUseCase(FirstRun),
            prepareProblemBank = PrepareProblemBankUseCase(problems),
        )

        assertThat(problems.loadCount).isEqualTo(1)
    }

    /** 소개를 아직 마치지 않은 첫 실행. */
    private object FirstRun : OnboardingRepository {
        override fun observeOnboardingComplete(): Flow<Boolean> = flowOf(false)

        override suspend fun completeOnboarding(
            startingDifficulty: Int,
            dailyGoal: Int,
        ) = Unit
    }
}
