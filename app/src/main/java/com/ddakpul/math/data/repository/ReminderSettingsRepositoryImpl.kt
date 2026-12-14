package com.ddakpul.math.data.repository

import android.content.Context
import com.ddakpul.math.domain.model.ReminderSettings
import com.ddakpul.math.domain.model.StudyReminders
import com.ddakpul.math.domain.repository.ReminderSettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 학습 알림 설정 — 기기 로컬 설정이라 Room(학습 기록) 대신 SharedPreferences에 둔다.
 * 스키마 마이그레이션이 필요 없고, 알림 수신기처럼 화면 없이 깨어나는 곳에서도 가볍게 읽힌다.
 */
@Singleton
class ReminderSettingsRepositoryImpl
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : ReminderSettingsRepository {
        private val prefs by lazy { context.getSharedPreferences(PREF, Context.MODE_PRIVATE) }

        private val state by lazy {
            MutableStateFlow(
                ReminderSettings(
                    enabled = prefs.getBoolean(KEY_ENABLED, false),
                    minuteOfDay = prefs.getInt(KEY_MINUTE, StudyReminders.DEFAULT_MINUTE_OF_DAY),
                    promptAnswered = prefs.getBoolean(KEY_PROMPT_ANSWERED, false),
                ),
            )
        }

        override fun observe(): Flow<ReminderSettings> = state.asStateFlow()

        override suspend fun get(): ReminderSettings = state.value

        override suspend fun save(settings: ReminderSettings) {
            prefs
                .edit()
                .putBoolean(KEY_ENABLED, settings.enabled)
                .putInt(KEY_MINUTE, settings.minuteOfDay)
                .putBoolean(KEY_PROMPT_ANSWERED, settings.promptAnswered)
                .apply()
            state.value = settings
        }

        private companion object {
            const val PREF = "ddakpul_reminder"
            const val KEY_ENABLED = "enabled"
            const val KEY_MINUTE = "minute_of_day"
            const val KEY_PROMPT_ANSWERED = "prompt_answered"
        }
    }
