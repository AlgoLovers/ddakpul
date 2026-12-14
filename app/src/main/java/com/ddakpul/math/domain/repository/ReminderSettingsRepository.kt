package com.ddakpul.math.domain.repository

import com.ddakpul.math.domain.model.ReminderSettings
import kotlinx.coroutines.flow.Flow

/** 학습 알림 설정 저장소 — 기기 로컬. 학습 기록과 수명이 달라 진도 초기화가 지우지 않는다. */
interface ReminderSettingsRepository {
    fun observe(): Flow<ReminderSettings>

    suspend fun get(): ReminderSettings

    suspend fun save(settings: ReminderSettings)
}
