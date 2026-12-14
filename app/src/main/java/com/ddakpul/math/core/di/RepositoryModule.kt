package com.ddakpul.math.core.di

import com.ddakpul.math.core.notification.AlarmReminderScheduler
import com.ddakpul.math.data.repository.LearnerPreferencesRepositoryImpl
import com.ddakpul.math.data.repository.LearnerRepositoryImpl
import com.ddakpul.math.data.repository.OnboardingRepositoryImpl
import com.ddakpul.math.data.repository.ProblemFeedbackRepositoryImpl
import com.ddakpul.math.data.repository.ProblemRepositoryImpl
import com.ddakpul.math.data.repository.ReminderSettingsRepositoryImpl
import com.ddakpul.math.data.repository.SolutionVideoRepositoryImpl
import com.ddakpul.math.domain.repository.LearnerPreferencesRepository
import com.ddakpul.math.domain.repository.LearnerRepository
import com.ddakpul.math.domain.repository.OnboardingRepository
import com.ddakpul.math.domain.repository.ProblemFeedbackRepository
import com.ddakpul.math.domain.repository.ProblemRepository
import com.ddakpul.math.domain.repository.ReminderScheduler
import com.ddakpul.math.domain.repository.ReminderSettingsRepository
import com.ddakpul.math.domain.repository.SolutionVideoRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    abstract fun bindProblemRepository(impl: ProblemRepositoryImpl): ProblemRepository

    @Binds
    abstract fun bindLearnerRepository(impl: LearnerRepositoryImpl): LearnerRepository

    @Binds
    abstract fun bindLearnerPreferencesRepository(impl: LearnerPreferencesRepositoryImpl): LearnerPreferencesRepository

    @Binds
    abstract fun bindOnboardingRepository(impl: OnboardingRepositoryImpl): OnboardingRepository

    @Binds
    abstract fun bindProblemFeedbackRepository(impl: ProblemFeedbackRepositoryImpl): ProblemFeedbackRepository

    @Binds
    abstract fun bindSolutionVideoRepository(impl: SolutionVideoRepositoryImpl): SolutionVideoRepository

    @Binds
    abstract fun bindReminderSettingsRepository(impl: ReminderSettingsRepositoryImpl): ReminderSettingsRepository

    @Binds
    abstract fun bindReminderScheduler(impl: AlarmReminderScheduler): ReminderScheduler
}
