package com.ddakpul.math.core.di

import com.ddakpul.math.domain.common.ComputationDispatcher
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

/** 집계용 디스패처 바인딩. */
@Module
@InstallIn(SingletonComponent::class)
object DispatcherModule {
    @Provides
    @ComputationDispatcher
    fun provideComputationDispatcher(): CoroutineDispatcher = Dispatchers.Default
}
