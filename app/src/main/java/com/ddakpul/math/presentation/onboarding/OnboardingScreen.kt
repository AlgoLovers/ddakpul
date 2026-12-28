package com.ddakpul.math.presentation.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ddakpul.math.R
import com.ddakpul.math.core.designsystem.component.BlockRow
import com.ddakpul.math.core.designsystem.component.BlockTower
import com.ddakpul.math.core.designsystem.component.ButtonShape
import com.ddakpul.math.core.designsystem.component.ChoiceChip
import com.ddakpul.math.core.designsystem.component.TitledText
import com.ddakpul.math.core.designsystem.component.WordText
import com.ddakpul.math.domain.model.Difficulty
import com.ddakpul.math.domain.model.SessionGoals

private const val STEP_COUNT = 3

/** 소개 화면에 쌓아 두는 나무 수. */
private const val INTRO_BLOCKS = 3

// 온보딩 학년 선택지 → 시작 난이도. 학년은 '시작점'을 고르는 데만 쓴다 — 문제·추천은 학년 축이 없다.
// "처음이에요/자신 있어요"처럼 막연한 자기평가보다 부모가 바로 답할 수 있고, 저학년이 난2에서 시작해
// 첫날부터 연속으로 막히는 일을 줄인다. 첫 몇 문제는 여기서 한 칸 더 쉽게 낸다(추천 규칙0 워밍업).
private data class GradeOption(
    val difficulty: Int,
    val titleRes: Int,
    val bodyRes: Int,
)

private val GRADE_OPTIONS =
    listOf(
        GradeOption(Difficulty.MIN, R.string.onboarding_grade_1_2_title, R.string.onboarding_grade_1_2_body),
        GradeOption(Difficulty.DEFAULT, R.string.onboarding_grade_3_4_title, R.string.onboarding_grade_3_4_body),
        GradeOption(Difficulty.DEFAULT + 1, R.string.onboarding_grade_5_6_title, R.string.onboarding_grade_5_6_body),
        GradeOption(Difficulty.DEFAULT_OPEN_MAX, R.string.onboarding_grade_teen_title, R.string.onboarding_grade_teen_body),
    )

/**
 * 첫 실행 온보딩 — 앱 소개 → 하루 목표 → 학년(시작 난이도)의 3단계.
 * [onComplete]에 (시작 난이도, 하루 목표)를 넘기면 본화면으로 넘어간다.
 */
@Composable
fun OnboardingScreen(
    onComplete: (startingDifficulty: Int, dailyGoal: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    // 시스템 뒤로가기가 앱을 종료해 온보딩이 통째로 날아가던 문제 — 단계만 되돌린다.
    var step by rememberSaveable { mutableIntStateOf(0) }
    // 시스템 뒤로가기가 앱을 끝내 온보딩이 통째로 날아가던 문제 — 첫 단계가 아니면 단계만 되돌린다.
    BackHandler(enabled = step > 0) { step -= 1 }
    var dailyGoal by rememberSaveable { mutableIntStateOf(SessionGoals.DAILY_GOAL_PROBLEMS) }
    var startingDifficulty by rememberSaveable { mutableIntStateOf(Difficulty.DEFAULT) }

    Column(
        // edge-to-edge라 시스템 바(상태/네비게이션) 영역을 피해야 하단 '다음' 버튼이 네비게이션 바에 가리지 않는다.
        modifier = modifier.fillMaxSize().systemBarsPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BlockRow(
            filled = step + 1,
            total = STEP_COUNT,
            label = stringResource(R.string.onboarding_step_a11y, STEP_COUNT, step + 1),
            modifier = Modifier.widthIn(max = CONTENT_MAX_WIDTH),
        )
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .widthIn(max = CONTENT_MAX_WIDTH)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (step) {
                0 -> IntroStep()
                1 -> GoalStep(selected = dailyGoal, onSelect = { dailyGoal = it })
                else -> LevelStep(selected = startingDifficulty, onSelect = { startingDifficulty = it })
            }
        }
        Row(
            modifier = Modifier.widthIn(max = CONTENT_MAX_WIDTH).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (step > 0) {
                OutlinedButton(shape = ButtonShape, onClick = { step -= 1 }) {
                    WordText(stringResource(R.string.onboarding_back))
                }
            }
            Button(
                shape = ButtonShape,
                onClick = {
                    if (step < STEP_COUNT - 1) {
                        step += 1
                    } else {
                        onComplete(startingDifficulty, dailyGoal)
                    }
                },
                modifier = Modifier.weight(1f),
            ) {
                WordText(
                    text = stringResource(if (step < STEP_COUNT - 1) R.string.onboarding_next else R.string.onboarding_start),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun IntroStep() {
    // 홈과 같은 자리 - 탑을 글 옆에 두어 작은 폰에서도 소개 세 가지가 버튼에 가리지 않는다.
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            WordText(
                text = stringResource(R.string.onboarding_welcome_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            WordText(
                text = stringResource(R.string.onboarding_welcome_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        BlockTower(
            solved = INTRO_BLOCKS,
            total = INTRO_BLOCKS,
            label = "",
            blockSize = 40.dp,
        )
    }
    TitledText(stringResource(R.string.onboarding_value1_title), stringResource(R.string.onboarding_value1_body))
    TitledText(stringResource(R.string.onboarding_value2_title), stringResource(R.string.onboarding_value2_body))
    TitledText(stringResource(R.string.onboarding_value3_title), stringResource(R.string.onboarding_value3_body))
}

@Composable
private fun GoalStep(
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    StepHeader(R.string.onboarding_goal_title, R.string.onboarding_goal_subtitle)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SessionGoals.GOAL_OPTIONS.forEach { goal ->
            ChoiceChip(
                selected = selected == goal,
                onClick = { onSelect(goal) },
                label = { WordText(stringResource(R.string.onboarding_goal_chip, goal)) },
            )
        }
    }
}

@Composable
private fun LevelStep(
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    StepHeader(R.string.onboarding_level_title, R.string.onboarding_level_subtitle)
    GRADE_OPTIONS.forEach { option ->
        SelectableOption(
            selected = selected == option.difficulty,
            onClick = { onSelect(option.difficulty) },
            titleRes = option.titleRes,
            bodyRes = option.bodyRes,
        )
    }
}

@Composable
private fun StepHeader(
    titleRes: Int,
    subtitleRes: Int,
) {
    WordText(
        text = stringResource(titleRes),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
    )
    WordText(
        text = stringResource(subtitleRes),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun SelectableOption(
    selected: Boolean,
    onClick: () -> Unit,
    titleRes: Int,
    bodyRes: Int,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        selected = selected,
        onClick = onClick,
        shape = ButtonShape,
        color = if (selected) colors.primary else colors.surface,
        contentColor = if (selected) colors.onPrimary else colors.onSurface,
        border = BorderStroke(1.5.dp, if (selected) colors.primary else colors.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            WordText(text = stringResource(titleRes), style = MaterialTheme.typography.titleMedium)
            WordText(text = stringResource(bodyRes), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private val CONTENT_MAX_WIDTH = 480.dp
