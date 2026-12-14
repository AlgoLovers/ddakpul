package com.ddakpul.math.core.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.ddakpul.math.MainActivity
import com.ddakpul.math.R
import com.ddakpul.math.domain.model.ReminderDecision
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 학습 알림을 실제로 띄운다. 무엇을 보낼지는 도메인([ReminderDecision])이 정하고, 여기서는 문구로 옮긴다.
 * 문구는 리소스 배열에서 도메인이 고른 순번으로 꺼낸다 — 날마다 다른 문구가 나온다.
 */
@Singleton
class StudyReminderNotifier
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        fun startVariantCount(): Int = context.resources.getStringArray(R.array.reminder_start_titles).size

        fun continueVariantCount(): Int = context.resources.getStringArray(R.array.reminder_continue_bodies).size

        /** 알림 권한이 없거나(안드로이드 13+에서 거절) 사용자가 알림을 꺼 두었으면 조용히 건너뛴다. */
        fun show(decision: ReminderDecision) {
            val (title, body) = texts(decision) ?: return
            if (!canNotify()) return
            ensureChannel()
            val notification =
                NotificationCompat
                    .Builder(context, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_launcher_monochrome)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setContentIntent(openAppIntent())
                    .setAutoCancel(true)
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .setCategory(NotificationCompat.CATEGORY_REMINDER)
                    .build()
            try {
                NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            } catch (_: SecurityException) {
                // 확인 직후 권한이 회수된 경우 — 알림 한 번을 건너뛸 뿐 앱 흐름에는 영향 없다.
            }
        }

        private fun texts(decision: ReminderDecision): Pair<String, String>? {
            val res = context.resources
            return when (decision) {
                is ReminderDecision.Start -> {
                    val titles = res.getStringArray(R.array.reminder_start_titles)
                    titles[decision.variant.coerceIn(0, titles.lastIndex)] to
                        context.getString(R.string.reminder_start_body, decision.goal)
                }

                is ReminderDecision.Continue -> {
                    val bodies = res.getStringArray(R.array.reminder_continue_bodies)
                    context.getString(R.string.reminder_continue_title, decision.remaining) to
                        bodies[decision.variant.coerceIn(0, bodies.lastIndex)]
                }

                ReminderDecision.Skip -> {
                    null
                }
            }
        }

        private fun canNotify(): Boolean {
            val permitted =
                Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
            return permitted && NotificationManagerCompat.from(context).areNotificationsEnabled()
        }

        private fun ensureChannel() {
            val channel =
                NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.reminder_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply { description = context.getString(R.string.reminder_channel_desc) }
            context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }

        private fun openAppIntent(): PendingIntent =
            PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

        private companion object {
            const val CHANNEL_ID = "study_reminder"
            const val NOTIFICATION_ID = 7001
        }
    }
