package com.ddakpul.math.presentation.settings

import android.app.TimePickerDialog
import android.content.Context
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ddakpul.math.R
import com.ddakpul.math.core.designsystem.component.ButtonShape
import com.ddakpul.math.core.designsystem.component.Section
import com.ddakpul.math.core.designsystem.component.WordText
import com.ddakpul.math.domain.model.ReminderSettings
import com.ddakpul.math.presentation.common.notificationsAllowed
import com.ddakpul.math.presentation.common.openAppNotificationSettings
import com.ddakpul.math.presentation.common.rememberNotificationPermissionRequest
import java.util.Calendar

private const val MINUTES_PER_HOUR = 60

/**
 * 학습 알림 카드 — 켜기/끄기와 시각. 켤 때 안드로이드 13+면 알림 권한을 묻고, 거절되면 켜지 않는다.
 * 켜 두었는데 시스템 설정에서 알림이 막혀 있으면 그 사실과 설정 바로가기를 보여 준다(조용히 안 울리는 일 방지).
 */
@Composable
internal fun ReminderCard(
    settings: ReminderSettings,
    onChange: (enabled: Boolean, minuteOfDay: Int) -> Unit,
) {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(notificationsAllowed(context)) }
    // 시스템 설정에서 돌아오면 다시 확인한다.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) allowed = notificationsAllowed(context)
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val requestPermission =
        rememberNotificationPermissionRequest { granted ->
            allowed = notificationsAllowed(context)
            if (granted) onChange(true, settings.minuteOfDay)
        }

    Section(title = stringResource(R.string.settings_reminder_title)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WordText(
                text = stringResource(R.string.settings_reminder_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f).padding(end = 12.dp),
            )
            Switch(
                checked = settings.enabled,
                onCheckedChange = { on ->
                    if (on) requestPermission(context) else onChange(false, settings.minuteOfDay)
                },
            )
        }
        if (settings.enabled) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WordText(text = stringResource(R.string.settings_reminder_time), style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(
                    shape = ButtonShape,
                    onClick = {
                        TimePickerDialog(
                            context,
                            { _, hour, minute -> onChange(true, hour * MINUTES_PER_HOUR + minute) },
                            settings.minuteOfDay / MINUTES_PER_HOUR,
                            settings.minuteOfDay % MINUTES_PER_HOUR,
                            DateFormat.is24HourFormat(context),
                        ).show()
                    },
                ) { WordText(formatMinuteOfDay(context, settings.minuteOfDay)) }
            }
            if (!allowed) {
                WordText(
                    text = stringResource(R.string.settings_reminder_blocked),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
                TextButton(onClick = { openAppNotificationSettings(context) }) {
                    WordText(stringResource(R.string.settings_reminder_open_system))
                }
            }
        }
    }
}

/** 기기의 12/24시간 설정과 언어에 맞춰 "오후 7:00" / "19:00"처럼 보여 준다. */
private fun formatMinuteOfDay(
    context: Context,
    minuteOfDay: Int,
): String {
    val calendar =
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, minuteOfDay / MINUTES_PER_HOUR)
            set(Calendar.MINUTE, minuteOfDay % MINUTES_PER_HOUR)
        }
    return DateFormat.getTimeFormat(context).format(calendar.time)
}
