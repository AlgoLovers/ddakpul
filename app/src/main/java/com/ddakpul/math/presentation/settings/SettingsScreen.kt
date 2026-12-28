package com.ddakpul.math.presentation.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ddakpul.math.BuildConfig
import com.ddakpul.math.R
import com.ddakpul.math.core.common.LocaleManagerCompat
import com.ddakpul.math.domain.model.SessionGoals
import com.ddakpul.math.presentation.common.ParentGateDialog

/** 제외 문제 피드백 수신 주소 — "제외한 문제 보내기"가 이 주소로 메일을 미리 채워 띄운다. */
private const val FEEDBACK_EMAIL = "jayden12282125@gmail.com"

@Composable
fun SettingsScreen(
    onOpenPrivacy: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    var showResetDialog by rememberSaveable { mutableStateOf(false) }
    var showResetGate by rememberSaveable { mutableStateOf(false) }
    var showExcludedList by rememberSaveable { mutableStateOf(false) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pendingShareText by viewModel.pendingShareText.collectAsStateWithLifecycle()

    // 내보내기 텍스트가 준비되면 개발자 메일로 미리 채운 메일 작성 화면을 띄운다(수신처 고정 → 한 번에 도착).
    // 메일 앱이 없는 기기면 일반 공유 시트로 폴백해 어떤 경우에도 전달 경로가 있게 한다. 무서버·사용자 자발 전송.
    val context = LocalContext.current
    LaunchedEffect(pendingShareText) {
        val text = pendingShareText ?: return@LaunchedEffect
        val subject = context.getString(R.string.feedback_email_subject)
        val mailIntent =
            Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:$FEEDBACK_EMAIL")
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, text)
            }
        val started =
            runCatching { context.startActivity(mailIntent) }.isSuccess
        if (!started) {
            val shareIntent =
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, subject)
                    putExtra(Intent.EXTRA_TEXT, text)
                }
            context.startActivity(Intent.createChooser(shareIntent, null))
        }
        viewModel.consumeShareText()
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )

        // 언어 — 앱 안에서 바로 한국어 ⇄ English. 문제 콘텐츠까지 바꾸려 앱을 재시작한다.
        LanguageCard()

        // 상위 난이도 열기 — 기본은 난이도 4단계까지, 켜면 5단계 이상 상위 문제도 추천에 나온다.
        UnlockLevelsCard(unlocked = uiState.unlockAllLevels, onToggle = viewModel::setUnlockAllLevels)

        // 하루 목표 — 아이가 스스로 정한다(자율성, SDT).
        DailyGoalCard(dailyGoal = uiState.dailyGoal, onSelect = viewModel::setDailyGoal)

        // 학습 알림 — 기본 꺼짐. 하루 한 번, 목표를 채운 날은 울리지 않는다.
        ReminderCard(settings = uiState.reminder, onChange = viewModel::setReminder)

        // 별로였던 문제 내보내기 — 부모가 개발 채널로 보내면 다음 업데이트에 반영된다.
        FeedbackExportCard(
            excludedCount = uiState.excludedCount,
            onShare = viewModel::requestExclusionShare,
            onOpenList = { showExcludedList = true },
        )

        ResetCard(onResetRequest = { showResetDialog = true })

        // 개인정보·데이터 안전 — 스토어 요건이자 신뢰 메시지.
        PrivacyCard(onOpenPrivacy = onOpenPrivacy)

        Text(
            // 버전 표기 — 어떤 빌드가 설치됐는지 확인용(업데이트 반영 여부 진단).
            text = stringResource(R.string.settings_about) + "  ·  v" + BuildConfig.VERSION_NAME + " (" + BuildConfig.VERSION_CODE + ")",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    if (showExcludedList) {
        val excludedProblems by viewModel.excludedProblems.collectAsStateWithLifecycle()
        ExcludedProblemsDialog(
            entries = excludedProblems,
            onRestore = viewModel::restoreExcluded,
            onDismiss = { showExcludedList = false },
        )
    }
    if (showResetDialog) {
        ResetConfirmDialog(
            // 초기화는 되돌릴 수 없는 파괴적 동작 — 설명 후 부모 확인 게이트를 거친다.
            onConfirm = {
                showResetDialog = false
                showResetGate = true
            },
            onDismiss = { showResetDialog = false },
        )
    }
    if (showResetGate) {
        ParentGateDialog(
            onVerified = {
                viewModel.resetProgress()
                showResetGate = false
            },
            onDismiss = { showResetGate = false },
        )
    }
}

/** 상위 난이도(기본 상한 위, 5~) 열기 스위치 — 기본은 꺼짐(4단계까지). */
@Composable
private fun UnlockLevelsCard(
    unlocked: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    SettingsCard(title = stringResource(R.string.settings_unlock_levels_title)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.settings_unlock_levels_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f).padding(end = 12.dp),
            )
            Switch(checked = unlocked, onCheckedChange = onToggle)
        }
    }
}

/**
 * 언어 토글 — 앱 안에서 한국어 ⇄ English 즉시 전환(시스템 언어 안 건드려도 됨).
 * 고르면 [LocaleManagerCompat.apply]가 선택을 저장하고 앱을 재시작해 UI 문자열은 물론
 * 문제 콘텐츠까지 새 언어로 다시 시딩되게 한다.
 */
@Composable
private fun LanguageCard() {
    val context = LocalContext.current
    val current = LocaleManagerCompat.currentLang(context)
    SettingsCard(title = stringResource(R.string.settings_language_title)) {
        Text(
            text = stringResource(R.string.settings_language_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = current == LocaleManagerCompat.KOREAN,
                onClick = { LocaleManagerCompat.apply(context, LocaleManagerCompat.KOREAN) },
                label = { Text(stringResource(R.string.settings_language_ko)) },
            )
            FilterChip(
                selected = current == LocaleManagerCompat.ENGLISH,
                onClick = { LocaleManagerCompat.apply(context, LocaleManagerCompat.ENGLISH) },
                label = { Text(stringResource(R.string.settings_language_en)) },
            )
        }
    }
}

@Composable
private fun PrivacyCard(onOpenPrivacy: () -> Unit) {
    SettingsCard(title = stringResource(R.string.settings_privacy_title)) {
        Text(
            text = stringResource(R.string.settings_privacy_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(onClick = onOpenPrivacy) {
            Text(stringResource(R.string.settings_privacy_open))
        }
    }
}

@Composable
private fun DailyGoalCard(
    dailyGoal: Int,
    onSelect: (Int) -> Unit,
) {
    SettingsCard(title = stringResource(R.string.settings_goal_title)) {
        Text(
            text = stringResource(R.string.settings_goal_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SessionGoals.GOAL_OPTIONS.forEach { option ->
                FilterChip(
                    selected = dailyGoal == option,
                    onClick = { onSelect(option) },
                    label = { Text(stringResource(R.string.settings_goal_option, option)) },
                )
            }
        }
    }
}

@Composable
private fun ResetCard(onResetRequest: () -> Unit) {
    SettingsCard(title = stringResource(R.string.settings_reset)) {
        Text(
            text = stringResource(R.string.settings_reset_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(onClick = onResetRequest) {
            Text(stringResource(R.string.settings_reset_confirm))
        }
    }
}

/** 설정 화면 공통 카드 틀 — 제목·설명·액션을 세로로 담는다. */
@Composable
internal fun SettingsCard(
    title: String,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun ResetConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_reset_dialog_title)) },
        text = { Text(stringResource(R.string.settings_reset_dialog_body)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.settings_reset_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.settings_reset_cancel))
            }
        },
    )
}
