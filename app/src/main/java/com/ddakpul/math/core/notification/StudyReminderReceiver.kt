package com.ddakpul.math.core.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ddakpul.math.domain.model.ReminderDecision
import com.ddakpul.math.domain.usecase.DecideStudyReminderUseCase
import com.ddakpul.math.domain.usecase.RescheduleStudyReminderUseCase
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * 학습 알림 시각에 깨어나 보낼지 정하고(오늘 목표를 채웠으면 건너뜀), 다음 날 알림을 다시 예약한다.
 * 재부팅·앱 업데이트·시각/시간대 변경 때도 깨어나 예약을 복구한다(알람은 재부팅으로 지워진다).
 *
 * 의존성은 [ReceiverEntryPoint]로 꺼낸다 — 리시버의 onReceive는 추상 메서드라 Kotlin에서
 * `@AndroidEntryPoint`가 요구하는 super.onReceive 호출을 할 수 없기 때문.
 */
class StudyReminderReceiver : BroadcastReceiver() {
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface ReceiverEntryPoint {
        fun decideReminder(): DecideStudyReminderUseCase

        fun rescheduleReminder(): RescheduleStudyReminderUseCase

        fun notifier(): StudyReminderNotifier
    }

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val action = intent.action ?: return
        if (action !in HANDLED_ACTIONS) return
        val deps = EntryPointAccessors.fromApplication(context.applicationContext, ReceiverEntryPoint::class.java)
        val notifier = deps.notifier()
        val pending = goAsync()
        scope.launch {
            try {
                if (action == ACTION_FIRE) {
                    val decision =
                        deps.decideReminder()(
                            startVariants = notifier.startVariantCount(),
                            continueVariants = notifier.continueVariantCount(),
                        )
                    if (decision != ReminderDecision.Skip) notifier.show(decision)
                }
                deps.rescheduleReminder()()
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_FIRE = "com.ddakpul.math.action.STUDY_REMINDER"

        private val HANDLED_ACTIONS =
            setOf(
                ACTION_FIRE,
                Intent.ACTION_BOOT_COMPLETED,
                Intent.ACTION_MY_PACKAGE_REPLACED,
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED,
            )

        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}
