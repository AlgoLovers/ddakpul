package com.ddakpul.math.core.di

import android.content.Context
import androidx.room.Room
import com.ddakpul.math.data.local.DdakPulDatabase
import com.ddakpul.math.data.local.MIGRATION_10_11
import com.ddakpul.math.data.local.MIGRATION_11_12
import com.ddakpul.math.data.local.MIGRATION_12_13
import com.ddakpul.math.data.local.MIGRATION_13_14
import com.ddakpul.math.data.local.MIGRATION_1_2
import com.ddakpul.math.data.local.MIGRATION_2_3
import com.ddakpul.math.data.local.MIGRATION_3_4
import com.ddakpul.math.data.local.MIGRATION_4_5
import com.ddakpul.math.data.local.MIGRATION_5_6
import com.ddakpul.math.data.local.MIGRATION_6_7
import com.ddakpul.math.data.local.MIGRATION_7_8
import com.ddakpul.math.data.local.MIGRATION_8_9
import com.ddakpul.math.data.local.MIGRATION_9_10
import com.ddakpul.math.data.local.dao.AttemptDao
import com.ddakpul.math.data.local.dao.ExcludedProblemDao
import com.ddakpul.math.data.local.dao.LearnerProgressDao
import com.ddakpul.math.data.local.dao.ProblemDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    private const val DATABASE_NAME = "ddakpul.db"

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
    ): DdakPulDatabase =
        Room
            .databaseBuilder(context, DdakPulDatabase::class.java, DATABASE_NAME)
            .fallbackToDestructiveMigrationOnDowngrade()
            .addMigrations(
                MIGRATION_1_2,
                MIGRATION_2_3,
                MIGRATION_3_4,
                MIGRATION_4_5,
                MIGRATION_5_6,
                MIGRATION_6_7,
                MIGRATION_7_8,
                MIGRATION_8_9,
                MIGRATION_9_10,
                MIGRATION_10_11,
                MIGRATION_11_12,
                MIGRATION_12_13,
                MIGRATION_13_14,
            ).build()

    @Provides
    fun provideProblemDao(database: DdakPulDatabase): ProblemDao = database.problemDao()

    @Provides
    fun provideAttemptDao(database: DdakPulDatabase): AttemptDao = database.attemptDao()

    @Provides
    fun provideLearnerProgressDao(database: DdakPulDatabase): LearnerProgressDao = database.learnerProgressDao()

    @Provides
    fun provideExcludedProblemDao(database: DdakPulDatabase): ExcludedProblemDao = database.excludedProblemDao()
}
