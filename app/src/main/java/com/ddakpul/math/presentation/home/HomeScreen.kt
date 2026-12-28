package com.ddakpul.math.presentation.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ddakpul.math.R
import com.ddakpul.math.core.designsystem.component.Block
import com.ddakpul.math.core.designsystem.component.BlockColumn
import com.ddakpul.math.core.designsystem.component.BlockTower
import com.ddakpul.math.core.designsystem.component.ButtonShape
import com.ddakpul.math.core.designsystem.component.PrimaryButton
import com.ddakpul.math.core.designsystem.component.Section
import com.ddakpul.math.core.designsystem.component.labelRes
import com.ddakpul.math.core.designsystem.component.masteryStageOf
import com.ddakpul.math.domain.model.AreaStat
import com.ddakpul.math.domain.model.LearningStats
import com.ddakpul.math.domain.model.MathArea
import com.ddakpul.math.presentation.common.labelRes
import com.ddakpul.math.presentation.common.rememberNotificationPermissionRequest
import com.ddakpul.math.presentation.common.woodTone

@Composable
fun HomeScreen(
    onStartLearning: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // 알림을 받겠다고 해도 안드로이드 13+에서 권한을 거절하면 켜지 않고 안내만 닫는다(다시 조르지 않는다).
    val requestPermission =
        rememberNotificationPermissionRequest { granted ->
            if (granted) viewModel.acceptReminderPrompt() else viewModel.dismissReminderPrompt()
        }
    HomeContent(
        stats = uiState.stats,
        dailyGoal = uiState.dailyGoal,
        reviewDueCount = uiState.reviewDueCount,
        weekSolved = uiState.weekSolved,
        onStartLearning = onStartLearning,
        modifier = modifier,
        showReminderPrompt = uiState.showReminderPrompt,
        onAcceptReminder = { requestPermission(context) },
        onDismissReminder = viewModel::dismissReminderPrompt,
    )
}

/**
 * 홈(#70) — 주인공은 오늘 쌓은 탑 하나, 누를 것도 '이어서 풀기' 하나. 나머지는 선으로 나눈 묶음이다.
 */
@Composable
private fun HomeContent(
    stats: LearningStats?,
    dailyGoal: Int,
    reviewDueCount: Int,
    weekSolved: List<Int>,
    onStartLearning: () -> Unit,
    modifier: Modifier = Modifier,
    showReminderPrompt: Boolean = false,
    onAcceptReminder: () -> Unit = {},
    onDismissReminder: () -> Unit = {},
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier =
                Modifier
                    .widthIn(max = CONTENT_MAX_WIDTH)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            TodayTower(solved = stats?.todaySolved ?: 0, goal = dailyGoal)
            PrimaryButton(onClick = onStartLearning, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(if (stats?.isEmpty == false) R.string.home_cta_continue else R.string.home_start),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            if (reviewDueCount > 0) {
                Text(
                    text = pluralStringResource(R.plurals.home_review_ready, reviewDueCount, reviewDueCount),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            if (weekSolved.any { it > 0 }) {
                WeekTowers(weekSolved = weekSolved, streakDays = stats?.streakDays ?: 0)
            }
            if (showReminderPrompt) {
                ReminderPrompt(onAccept = onAcceptReminder, onDismiss = onDismissReminder)
            }
            SkillMap(stats = stats)
        }
    }
}

/** 오늘의 탑 — 몇 개 쌓았고 몇 개 남았는지를 말과 나무로 함께 보여 준다. */
@Composable
private fun TodayTower(
    solved: Int,
    goal: Int,
) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text =
                when {
                    solved == 0 -> stringResource(R.string.home_tower_start)
                    solved < goal -> pluralStringResource(R.plurals.home_tower_progress, solved, solved)
                    else -> stringResource(R.string.home_tower_done)
                },
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            text =
                when {
                    solved == 0 -> stringResource(R.string.home_tower_start_body)
                    solved < goal -> pluralStringResource(R.plurals.home_tower_remaining, goal - solved, goal - solved)
                    else -> pluralStringResource(R.plurals.home_tower_done_body, solved, solved)
                },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        BlockTower(
            solved = solved,
            total = goal,
            label = stringResource(R.string.home_tower_a11y, goal, solved),
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 20.dp),
        )
    }
}

/**
 * "매일 같은 시간에 알려 드릴까요?" — 첫 성공(워밍업) 뒤 한 번만 묻는다. 부모가 함께 읽을 수 있게
 * 하루 한 번·목표 채우면 안 울림·설정에서 시각 변경을 함께 적는다.
 */
@Composable
private fun ReminderPrompt(
    onAccept: () -> Unit,
    onDismiss: () -> Unit,
) {
    Section(title = stringResource(R.string.home_reminder_prompt_title)) {
        Text(
            text = stringResource(R.string.home_reminder_prompt_body),
            style = MaterialTheme.typography.bodyLarge,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onAccept, shape = ButtonShape) {
                Text(stringResource(R.string.home_reminder_prompt_accept))
            }
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.home_reminder_prompt_dismiss)) }
        }
    }
}

/** 일주일 동안 쌓은 나무 — 맨 오른쪽이 오늘. 쉰 날은 점으로만 둔다(끊겼다고 다그치지 않는다). */
@Composable
private fun WeekTowers(
    weekSolved: List<Int>,
    streakDays: Int,
) {
    Section(title = stringResource(R.string.home_week_title)) {
        if (streakDays > 1) {
            Text(
                text = stringResource(R.string.home_streak, streakDays),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val tallest = weekSolved.max().coerceAtMost(MAX_WEEK_BLOCKS)
        val label = stringResource(R.string.home_week_a11y, weekSolved.joinToString(", "))
        Row(modifier = Modifier.fillMaxWidth().semantics { contentDescription = label }) {
            weekSolved.forEach { solved ->
                val blocks = solved.coerceAtMost(MAX_WEEK_BLOCKS)
                BlockColumn(
                    filled = blocks,
                    total = blocks,
                    maxTotal = tallest,
                    blockSize = 12.dp,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/**
 * 내 실력 지도 — 네 영역의 지금 단계. 아이 홈에는 정답률을 두지 않는다 — 수행 지향 지표가
 * 성장 마인드셋과 충돌한다(docs/CONTENT_ENGINE_STRATEGY 학습자 대시보드 원칙).
 */
@Composable
private fun SkillMap(stats: LearningStats?) {
    val byArea = stats?.areaStats.orEmpty().associateBy { it.area }
    Section(title = stringResource(R.string.home_skill_title)) {
        MathArea.entries.forEach { area ->
            val stat = byArea[area] ?: AreaStat(area = area, solved = 0, correct = 0)
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Block(tone = area.woodTone())
                Text(
                    text = stringResource(area.labelRes()),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(masteryStageOf(solved = stat.solved, accuracy = stat.accuracy).labelRes()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private val CONTENT_MAX_WIDTH = 560.dp

/** 하루에 아주 많이 푼 날이 화면을 다 차지하지 않게 하는 상한. */
private const val MAX_WEEK_BLOCKS = 10
