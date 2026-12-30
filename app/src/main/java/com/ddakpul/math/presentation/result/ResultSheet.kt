package com.ddakpul.math.presentation.result

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ddakpul.math.R
import com.ddakpul.math.core.designsystem.component.BlockTower
import com.ddakpul.math.core.designsystem.component.ButtonShape
import com.ddakpul.math.core.designsystem.component.PrimaryButton
import com.ddakpul.math.core.designsystem.component.WordText
import com.ddakpul.math.domain.model.GradingResult
import com.ddakpul.math.domain.model.SolutionVideo

/** 이만큼 연속 정답이면 "연속 정답" 필과 칭찬 풀을 쓴다. */
private const val STREAK_PRAISE_THRESHOLD = 3

/**
 * 채점 결과 시트(2026-07 시안 03/04) — 화면을 갈아끼우지 않고 문제 위에 바텀시트로 올린다.
 * 방금 푼 문제가 뒤에 남아 맥락이 끊기지 않는다.
 * 정답: 축하 + 정답 행 + 연속 정답 필. 오답: 실패 배너 대신 중립 성장 프레이밍
 * (성장 마인드셋 원칙, docs/PEDAGOGY.md) + 내 답/정답 비교 + 오개념 카드.
 * 풀이/심화/영상은 세그먼트 탭 하나로 접는다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultSheet(
    result: GradingResult,
    showExplanation: Boolean,
    sessionStreak: Int,
    softCutSuggested: Boolean,
    solutionVideo: SolutionVideo?,
    retryLikely: Boolean,
    goalJustReached: Boolean,
    dailyGoal: Int,
    onDismiss: () -> Unit,
    onNext: () -> Unit,
    onFinishToday: () -> Unit,
    onWatchVideo: (SolutionVideo) -> Unit,
    modifier: Modifier = Modifier,
    reviewMode: Boolean = false,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ResultHeader(
                isCorrect = result.isCorrect,
                praise = praiseFor(result, sessionStreak, showExplanation),
            )

            val choices = result.problem.choices
            val selected = result.selectedIndex
            when {
                result.isCorrect -> {
                    CorrectAnswerRow(
                        answer = choices[result.correctIndex],
                        sessionStreak = sessionStreak,
                    )
                }

                // "모르겠어요"(무응답) — 고른 답이 없으니 비교 대신 정답만 보여준다.
                selected == null -> {
                    CorrectAnswerRow(
                        answer = choices[result.correctIndex],
                        sessionStreak = 0,
                    )
                }

                else -> {
                    AnswerCompare(
                        myAnswer = choices[selected],
                        correctAnswer = choices[result.correctIndex],
                    )
                }
            }

            // 오개념 피드백(고른 오답에 맞는 설명이 있을 때)
            result.mistake?.let { mistake ->
                MistakeNote(body = mistake.misconception)
            }

            ExplanationTabs(result = result, solutionVideo = solutionVideo, onWatchVideo = onWatchVideo)

            if (showExplanation) {
                WordText(
                    text = stringResource(R.string.result_remediation_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
            }

            // 하루 목표를 채운 순간은 아이에게 가장 큰 사건인데 아무 표시가 없었다.
            // 연출은 희소할수록 정보가 된다 — 목표를 막 채운 그 한 번만, 과장 없이 한 줄로.
            if (goalJustReached && !reviewMode) {
                GoalReached(goal = dailyGoal)
            }
            // 세션 소프트 컷 — 목표 달성/집중 한계 도달 시 부드러운 종료 제안(강제 아님). 복습 모드엔 무의미해 감춘다.
            if (softCutSuggested && !reviewMode) {
                SoftCutNote()
            }

            ResultActions(
                result = result,
                retryLikely = retryLikely,
                reviewMode = reviewMode,
                onNext = onNext,
                onFinishToday = onFinishToday,
            )
        }
    }
}

/** 응원 메시지 — 과정(전략·시도)을 짚는 문구 풀에서 상황에 맞게 뽑는다. */
@Composable
private fun praiseFor(
    result: GradingResult,
    sessionStreak: Int,
    showExplanation: Boolean,
): String {
    val praisePool =
        when {
            result.isCorrect && sessionStreak >= STREAK_PRAISE_THRESHOLD -> {
                stringArrayResource(R.array.praise_streak)
            }

            result.isCorrect -> {
                stringArrayResource(R.array.praise_correct)
            }

            // "모르겠어요"로 풀이를 본 경우 — 틀림이 아니라 '막혔구나, 같이 보자' 격려 풀을 쓴다.
            result.selectedIndex == null -> {
                stringArrayResource(R.array.praise_stuck)
            }

            showExplanation -> {
                stringArrayResource(R.array.praise_stuck)
            }

            else -> {
                stringArrayResource(R.array.praise_wrong)
            }
        }
    return remember(result) { praisePool.random() }
}

/** 하단 행동 — 마치기(자율 종료)와 다음 문제. 복습 모드는 오답 노트 복귀 하나. */
@Composable
private fun ResultActions(
    result: GradingResult,
    retryLikely: Boolean,
    reviewMode: Boolean,
    onNext: () -> Unit,
    onFinishToday: () -> Unit,
) {
    if (reviewMode) {
        PrimaryButton(onClick = onNext, modifier = Modifier.fillMaxWidth()) {
            WordText(
                text = stringResource(R.string.review_back),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
        return
    }
    val finish: @Composable (Modifier) -> Unit = { buttonModifier ->
        OutlinedButton(
            onClick = onFinishToday,
            shape = ButtonShape,
            // 고정 height는 글자 배율 2.0에서 라벨을 세로로 잘라먹는다.
            modifier = buttonModifier.heightIn(min = 56.dp),
        ) {
            WordText(
                text = stringResource(R.string.result_finish),
                style = MaterialTheme.typography.titleSmall,
            )
        }
    }
    val next: @Composable (Modifier) -> Unit = { buttonModifier ->
        PrimaryButton(onClick = onNext, modifier = buttonModifier) {
            // 규칙 7(오답 직후 재도전)이 이어질 상황이면 버튼이 스스로 무슨 일이 일어날지 말한다.
            if (!result.isCorrect && retryLikely) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    WordText(
                        text = stringResource(R.string.result_retry_cta),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    WordText(
                        text = stringResource(R.string.result_retry_sub),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            } else {
                WordText(
                    text = stringResource(R.string.result_next),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
    if (LocalDensity.current.fontScale > SIDE_BY_SIDE_MAX_FONT_SCALE) {
        // 큰 글씨에서는 나란히 두면 이름이 갈라진다 — 위아래로 쌓는다.
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            next(Modifier.fillMaxWidth())
            finish(Modifier.fillMaxWidth())
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            finish(Modifier)
            next(Modifier.weight(1f))
        }
    }
}

private const val SIDE_BY_SIDE_MAX_FONT_SCALE = 1.3f

/** 결과 제목 — 정답은 축하, 오답은 "여기서 한 뼘 자라요". 실패를 알리는 색이나 그림은 쓰지 않는다. */
@Composable
private fun ResultHeader(
    isCorrect: Boolean,
    praise: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        WordText(
            text = stringResource(if (isCorrect) R.string.result_correct else R.string.result_grow_title),
            style = MaterialTheme.typography.headlineMedium,
        )
        WordText(
            text = praise,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** 정답 — 크게. (있으면) 몇 문제째 이어서 맞혔는지 함께. */
@Composable
private fun CorrectAnswerRow(
    answer: String,
    sessionStreak: Int,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        AnswerValue(label = stringResource(R.string.result_answer_label), value = answer, isCorrect = true)
        if (sessionStreak >= STREAK_PRAISE_THRESHOLD) {
            WordText(text = stringResource(R.string.result_streak_pill, sessionStreak), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** 오답 비교 — 짧은 답은 나란히, 긴 답은 위아래로. 판정이 아니라 차이를 보여주는 게 목적. */
@Composable
private fun AnswerCompare(
    myAnswer: String,
    correctAnswer: String,
) {
    val sideBySide = maxOf(myAnswer.length, correctAnswer.length) <= SHORT_ANSWER_LENGTH && LocalDensity.current.fontScale <= 1.3f
    val correct: @Composable (Modifier) -> Unit = {
        AnswerValue(stringResource(R.string.result_answer_label), correctAnswer, isCorrect = true, modifier = it)
    }
    val mine: @Composable (Modifier) -> Unit = {
        AnswerValue(stringResource(R.string.result_my_answer_label), myAnswer, isCorrect = false, modifier = it)
    }
    if (sideBySide) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            correct(Modifier.weight(1f))
            mine(Modifier.weight(1f))
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            correct(Modifier)
            mine(Modifier)
        }
    }
}

@Composable
private fun AnswerValue(
    label: String,
    value: String,
    isCorrect: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = modifier.semantics(mergeDescendants = true) {}) {
        WordText(text = label, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        WordText(
            text = value,
            style = if (value.length <= SHORT_ANSWER_LENGTH) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
            color = if (isCorrect) colors.onSecondaryContainer else colors.onSurface,
        )
    }
}

/** 크게 나란히 보여 줄 수 있는 답의 글자 수. */
private const val SHORT_ANSWER_LENGTH = 7

/** 오개념 — 고른 오답에 맞는 "이런 실수를 한 건 아닐까요?" 피드백. */
@Composable
private fun MistakeNote(body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        WordText(text = stringResource(R.string.result_mistake_label), style = MaterialTheme.typography.titleMedium)
        WordText(text = body, style = MaterialTheme.typography.bodyLarge)
    }
}

private enum class ResultTab { EXPLANATION, DETAILED, VIDEO }

/**
 * 풀이/심화/영상 세그먼트 탭 — 세로로 쌓이던 버튼 3개를 탭 하나로 접는다.
 * 영상 탭은 내용이 아니라 행동(플레이어 이동)이라 선택 상태를 바꾸지 않는다.
 */
@Composable
private fun ExplanationTabs(
    result: GradingResult,
    solutionVideo: SolutionVideo?,
    onWatchVideo: (SolutionVideo) -> Unit,
) {
    val tabs =
        buildList {
            if (result.explanation != null) add(ResultTab.EXPLANATION)
            if (result.detailedExplanation != null) add(ResultTab.DETAILED)
            if (solutionVideo != null) add(ResultTab.VIDEO)
        }
    if (tabs.isEmpty()) return
    // 영상만 있는 경우엔 '선택된 탭'이 없다 — VIDEO는 본문이 없는 행동 탭이라
    // 선택 표시만 남고 아무것도 안 보이는 상태가 된다(2026-08 QA).
    var selected by remember(result) { mutableStateOf(tabs.firstOrNull { it != ResultTab.VIDEO }) }
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            tabs.forEach { tab ->
                ResultTabPill(
                    tab = tab,
                    isSelected = tab == selected,
                    onClick = {
                        if (tab == ResultTab.VIDEO) {
                            solutionVideo?.let(onWatchVideo)
                        } else {
                            selected = tab
                        }
                    },
                )
            }
        }
        val body =
            when (selected) {
                ResultTab.EXPLANATION -> result.explanation
                ResultTab.DETAILED -> result.detailedExplanation
                ResultTab.VIDEO, null -> null
            }
        body?.let {
            WordText(text = it, style = MaterialTheme.typography.bodyLarge, color = colors.onSurface)
        }
    }
}

@Composable
private fun ResultTabPill(
    tab: ResultTab,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier =
            modifier
                .clickable(onClick = onClick, role = Role.Tab)
                .semantics { selected = isSelected }
                .width(IntrinsicSize.Max)
                .heightIn(min = 48.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        WordText(
            text = stringResource(tab.labelRes()),
            style = MaterialTheme.typography.titleMedium,
            color = if (isSelected) colors.onSurface else colors.onSurfaceVariant,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
        )
        if (isSelected) {
            Box(
                modifier =
                    Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(colors.primary),
            )
        }
    }
}

private fun ResultTab.labelRes(): Int =
    when (this) {
        ResultTab.EXPLANATION -> R.string.result_tab_explanation
        ResultTab.DETAILED -> R.string.result_tab_detailed
        ResultTab.VIDEO -> R.string.result_tab_video
    }

/** 오늘 목표를 방금 채웠을 때 한 번만 — 다 쌓은 탑을 보여 준다. 수집물·점수 없이 사실만 알린다. */
@Composable
private fun GoalReached(goal: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        BlockTower(
            solved = goal,
            total = goal,
            label = stringResource(R.string.home_tower_a11y, goal, goal),
            blockSize = 16.dp,
        )
        WordText(text = stringResource(R.string.result_goal_reached), style = MaterialTheme.typography.titleMedium)
    }
}

/** 쉬어 가기 안내 — 끝내기는 아래 버튼이 맡으므로 말만 건넨다. */
@Composable
private fun SoftCutNote() {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        WordText(text = stringResource(R.string.result_softcut_title), style = MaterialTheme.typography.titleMedium)
        WordText(
            text = stringResource(R.string.result_softcut_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
