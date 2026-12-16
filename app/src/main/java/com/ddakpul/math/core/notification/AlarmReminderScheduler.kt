package com.ddakpul.math.core.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.ddakpul.math.domain.repository.ReminderScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 알람 매니저로 다음 학습 알림을 예약한다. 정확한 알람 권한(SCHEDULE_EXACT_ALARM)은 쓰지 않는다 —
 * 공부 알림은 몇 분 늦어도 괜찮고, 그 권한은 시계·캘린더 앱용이라 스토어 심사 대상이다.
 * 대신 [AlarmManager.setWindow]로 고른 시각부터 [WINDOW_MILLIS] 안에 울리게 한다.
 */
@Singleton
class AlarmReminderScheduler
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : ReminderScheduler {
        private val alarmManager: AlarmManager? get() = context.getSystemService(AlarmManager::class.java)

        override fun scheduleAt(triggerAtMillis: Long) {
            alarmManager?.setWindow(AlarmManager.RTC_WAKEUP, triggerAtMillis, WINDOW_MILLIS, pendingIntent())
        }

        override fun cancel() {
            alarmManager?.cancel(pendingIntent())
        }

        private fun pendingIntent(): PendingIntent =
            PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                Intent(context, StudyReminderReceiver::class.java).setAction(StudyReminderReceiver.ACTION_FIRE),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

        private companion object {
            const val REQUEST_CODE = 7001
            const val WINDOW_MILLIS = 10 * 60 * 1000L
        }
    }
