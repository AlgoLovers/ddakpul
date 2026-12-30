package com.ddakpul.math.presentation.solve

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ddakpul.math.R
import com.ddakpul.math.core.common.requestInAppReview
import com.ddakpul.math.core.designsystem.component.BlockRow
import com.ddakpul.math.core.designsystem.component.ButtonShape
import com.ddakpul.math.core.designsystem.component.ChoiceOption
import com.ddakpul.math.core.designsystem.component.ChoiceState
import com.ddakpul.math.core.designsystem.component.PrimaryButton
import com.ddakpul.math.core.designsystem.component.ProblemFigureView
import com.ddakpul.math.core.designsystem.component.WordText
import com.ddakpul.math.domain.model.GradingResult
import com.ddakpul.math.domain.model.Problem
import com.ddakpul.math.domain.model.SolutionVideo
import com.ddakpul.math.presentation.common.labelRes
import com.ddakpul.math.presentation.result.ResultSheet

@Composable
fun SolveScreen(
    onGoHome: () -> Unit,
    onWatchVideo: (SolutionVideo) -> Unit,
    modifier: Modifier = Modifier,
    onExitReview: (() -> Unit)? = null,
    viewModel: SolveViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    // 후기 창은 시트를 떠나는 순간에 부탁한다 — 풀이를 읽는 중에 가리지 않게.
    val leaving: (() -> Unit) -> Unit = { go ->
        if (uiState.canAskForReview && activity != null) activity.requestInAppReview(go) else go()
    }
    SolveContent(
        uiState = uiState,
        onSelect = viewModel::selectChoice,
        onSubmit = viewModel::submit,
        onGiveUp = viewModel::giveUp,
        onNext = { leaving(viewModel::loadNext) },
        onExclude = viewModel::excludeCurrent,
        dissection =
            DissectionCallbacks(
                onTap = viewModel::tapDissectionCell,
                onSelectPiece = viewModel::selectDissectionPiece,
                onClear = viewModel::clearDissection,
                onSubmit = viewModel::submitDissection,
            ),
        onGoHome = { leaving(onGoHome) },
        onWatchVideo = onWatchVideo,
        onExitReview = onExitReview,
        modifier = modifier,
    )
}

@Composable
private fun SolveContent(
    uiState: SolveUiState,
    onSelect: (Int) -> Unit,
    onSubmit: () -> Unit,
    onGiveUp: () -> Unit,
    onNext: () -> Unit,
    onExclude: () -> Unit,
    dissection: DissectionCallbacks,
    onGoHome: () -> Unit,
    onWatchVideo: (SolutionVideo) -> Unit,
    onExitReview: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    // 복습 모드에선 '다음 문제'(추천 흐름) 대신 오답 노트로 되돌아간다.
    val onPrimaryAdvance: () -> Unit = if (uiState.reviewMode) onExitReview ?: onNext else onNext
    var showExcludeDialog by rememberSaveable { mutableStateOf(false) }
    // 연습장은 본문 폭 제한과 무관하게 콘텐츠 영역 전체를 덮어야 해, 상태를 여기(fillMaxSize Box)로 올려 오버레이로 띄운다.
    var showScratchpad by rememberSaveable { mutableStateOf(false) }
    // 채점 시트 — 새 결과가 올 때마다 다시 연다. 내려도 하단 '결과 보기'로 다시 열 수 있다.
    var showResultSheet by rememberSaveable(uiState.result) { mutableStateOf(true) }

    GradingHaptics(problemId = uiState.problem?.id, graded = uiState.result != null)

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        when (uiState.phase) {
            SolvePhase.LOADING -> {
                CenterMessage { CircularProgressIndicator() }
            }

            SolvePhase.EMPTY -> {
                CenterMessage {
                    WordText(stringResource(R.string.solve_empty), style = MaterialTheme.typography.bodyLarge)
                }
            }

            // 풀이 중과 채점 후는 같은 화면 — 채점 후엔 보기 상태만 칠하고 위에 결과 시트를 올린다.
            SolvePhase.SOLVING, SolvePhase.GRADED -> {
                // 태블릿에서 한 줄이 지나치게 길어지지 않도록 콘텐츠 폭을 제한한다.
                if (uiState.isDissection) {
                    DissectionSolveBody(
                        uiState = uiState,
                        callbacks = dissection,
                        onNext = onPrimaryAdvance,
                        reviewMode = uiState.reviewMode,
                        onExcludeRequest = { showExcludeDialog = true },
                        modifier = Modifier.widthIn(max = CONTENT_MAX_WIDTH),
                    )
                } else {
                    SolvingBody(
                        uiState = uiState,
                        onSelect = onSelect,
                        onSubmit = onSubmit,
                        onGiveUp = onGiveUp,
                        onExcludeRequest = { showExcludeDialog = true },
                        onScratchpad = { showScratchpad = true },
                        reviewMode = uiState.reviewMode,
                        onShowResult = { showResultSheet = true },
                        onAdvance = onPrimaryAdvance,
                        modifier = Modifier.widthIn(max = if (isShortAndWide()) WIDE_MAX_WIDTH else CONTENT_MAX_WIDTH),
                    )
                    uiState.result?.let { result ->
                        if (uiState.phase == SolvePhase.GRADED && showResultSheet) {
                            ResultSheet(
                                result = result,
                                showExplanation = uiState.showExplanation,
                                sessionStreak = uiState.sessionStreak,
                                softCutSuggested = uiState.softCutSuggested,
                                solutionVideo = uiState.solutionVideo,
                                retryLikely = uiState.retryLikely,
                                goalJustReached = uiState.goalJustReached,
                                dailyGoal = uiState.dailyGoal,
                                onDismiss = { showResultSheet = false },
                                onNext = onPrimaryAdvance,
                                onFinishToday = onGoHome,
                                onWatchVideo = onWatchVideo,
                                reviewMode = uiState.reviewMode,
                            )
                        }
                    }
                }
            }
        }

        // 연습장 오버레이 — 문제 풀이 위에 전체 폭으로 덮는다(도형 문제면 그림도 함께).
        // 획 목록은 오버레이 밖에서 기억한다 — if 블록 안에서 remember하면 닫는 순간
        // 컴포지션 그룹째 버려져 필기가 사라진다(2026-08 QA).
        uiState.problem?.let { problem ->
            val strokes = rememberScratchStrokes(problem.id)
            if (showScratchpad) {
                ScratchpadOverlay(
                    statement = problem.statement,
                    figure = problem.figure,
                    strokes = strokes,
                    onDismiss = { showScratchpad = false },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    if (showExcludeDialog) {
        ExcludeConfirmDialog(
            onConfirm = {
                showExcludeDialog = false
                onExclude()
            },
            onDismiss = { showExcludeDialog = false },
        )
    }
}

/**
 * 채점 순간 미세 촉각 피드백 — 답이 처리됐다는 확인일 뿐, 정오답에 따른 보상이 아니다
 * (과정 칭찬·물질 보상 금지 원칙, docs/PEDAGOGY.md).
 *
 * 컴포지션이 다시 만들어질 때(영상 보고 복귀·회전)도 LaunchedEffect는 재실행되므로,
 * 이미 울린 문제를 기억해 두 번 울리지 않게 한다(2026-08 QA).
 */
@Composable
private fun GradingHaptics(
    problemId: String?,
    graded: Boolean,
) {
    val haptics = LocalHapticFeedback.current
    var lastHapticProblemId by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(graded, problemId) {
        if (graded && problemId != null && problemId != lastHapticProblemId) {
            lastHapticProblemId = problemId
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
}

/** 제외 확인 다이얼로그 — 어렵다고 피하는 게 아니라 정말 별로인 문제만 표시하도록 한 번 확인한다. */
@Composable
private fun ExcludeConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { WordText(stringResource(R.string.solve_exclude_dialog_title)) },
        text = { WordText(stringResource(R.string.solve_exclude_dialog_body)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                WordText(stringResource(R.string.solve_exclude_dialog_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                WordText(stringResource(R.string.solve_exclude_dialog_cancel))
            }
        },
    )
}

/**
 * 문제풀기 리디자인(2026-07 시안) — 한 줄에 몰려 있던 6가지 정보를 3층으로 분리한다:
 * ① 진행 점 + ⋯ 메뉴 / ② 영역·난이도 칩 / ③ 하단 툴바(연습장·채점).
 * 채점하기는 스크롤과 무관하게 항상 손 닿는 곳(하단 고정)에 둔다.
 */
@Composable
private fun SolvingBody(
    uiState: SolveUiState,
    onSelect: (Int) -> Unit,
    onSubmit: () -> Unit,
    onGiveUp: () -> Unit,
    onExcludeRequest: () -> Unit,
    onScratchpad: () -> Unit,
    reviewMode: Boolean,
    modifier: Modifier = Modifier,
    onShowResult: (() -> Unit)? = null,
    onAdvance: (() -> Unit)? = null,
) {
    val problem = uiState.problem ?: return
    val result = uiState.result
    val answers: @Composable ColumnScope.() -> Unit = {
        ChoiceList(
            choices = problem.choices,
            stateOf = { choiceStateFor(result = result, selectedIndex = uiState.selectedIndex, index = it) },
            onSelect = onSelect,
            enabled = result == null,
        )
        // "모르겠어요 · 풀이 보기" — 낮은 강조 탈출구(보기 아래, 스크롤 끝). 스스로 푸는 힘을 먼저 쓰게
        // 눈에 덜 띄게 두되, 막힌 아이가 좌절하지 않고 풀이로 배우게 한다(오답 기록 → 오답 노트 → 재학습).
        if (result == null) {
            TextButton(
                onClick = onGiveUp,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                WordText(
                    text = stringResource(R.string.solve_giveup),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    val bottomBar: @Composable () -> Unit = {
        if (result == null) {
            SolveBottomBar(
                canSubmit = uiState.canSubmit,
                onScratchpad = onScratchpad,
                onSubmit = onSubmit,
            )
        } else {
            GradedBottomBar(
                advanceLabel =
                    stringResource(if (reviewMode) R.string.review_back else R.string.result_next),
                onShowResult = onShowResult ?: {},
                onAdvance = onAdvance ?: {},
            )
        }
    }
    Column(modifier = modifier.fillMaxWidth().fillMaxHeight()) {
        SolveProgressRow(
            uiState = uiState,
            reviewMode = reviewMode,
            onExcludeRequest = onExcludeRequest,
        )
        SolveMetaRow(uiState = uiState, reviewMode = reviewMode)

        if (isShortAndWide()) {
            // 누인 폰은 위아래가 좁아 보기가 하단 바에 가린다 — 문제는 왼쪽, 보기와 버튼은 오른쪽에 둔다.
            Row(modifier = Modifier.weight(1f)) {
                ScrollingColumn(modifier = Modifier.weight(1f)) { ProblemStatement(problem = problem) }
                Column(modifier = Modifier.weight(1f)) {
                    ScrollingColumn(modifier = Modifier.weight(1f), content = answers)
                    bottomBar()
                }
            }
        } else {
            // 본문(문제 + 보기)만 스크롤 — 툴바는 아래 고정.
            ScrollingColumn(modifier = Modifier.weight(1f)) {
                ProblemStatement(problem = problem)
                answers()
            }
            bottomBar()
        }
    }
}

@Composable
private fun ScrollingColumn(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
private fun isShortAndWide(): Boolean {
    val screen = LocalConfiguration.current
    return screen.screenHeightDp < SHORT_SCREEN_HEIGHT && screen.screenWidthDp > screen.screenHeightDp
}

/** 이보다 낮은 화면(dp)은 누인 폰으로 본다. */
private const val SHORT_SCREEN_HEIGHT = 480

/** ① 진행 점 줄 — 복습(오답 노트)엔 오늘 목표가 무의미해 점을 감춘다. */
@Composable
internal fun SolveProgressRow(
    uiState: SolveUiState,
    reviewMode: Boolean,
    onExcludeRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!reviewMode) {
            BlockRow(
                filled = uiState.problemOrdinal - 1,
                total = uiState.dailyGoal,
                label = stringResource(R.string.home_tower_a11y, uiState.dailyGoal, uiState.problemOrdinal - 1),
                modifier = Modifier.weight(1f),
            )
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }
        // 복습에선 메뉴에 넣을 항목이 없어 버튼 자체를 감춘다.
        if (!reviewMode) SolveMoreMenu(onExcludeRequest = onExcludeRequest)
    }
}

/** ② 메타 칩 줄 — 영역·난이도는 칩으로, 오른쪽엔 오늘 몇 번째 문제인지(복습이면 배지). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SolveMetaRow(
    uiState: SolveUiState,
    reviewMode: Boolean,
    modifier: Modifier = Modifier,
) {
    val isReviewLabel = uiState.isReview || reviewMode
    // 글자를 크게 써서 한 줄에 다 못 들어가면 뒤쪽을 다음 줄로 넘긴다.
    FlowRow(
        modifier = modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        uiState.area?.let { area ->
            WordText(
                text = stringResource(R.string.solve_area_label, stringResource(area.labelRes()), uiState.difficulty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 8.dp),
            )
        } ?: Spacer(modifier = Modifier)
        WordText(
            text =
                if (isReviewLabel) {
                    stringResource(R.string.solve_review_badge)
                } else {
                    stringResource(R.string.solve_nth_problem, uiState.problemOrdinal)
                },
            style = MaterialTheme.typography.bodyMedium,
            color =
                if (isReviewLabel) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            fontWeight = if (isReviewLabel) FontWeight.Bold else null,
        )
    }
}

/** 문제 — 문장과 (있으면) 도형 그림. 그림이 문제의 절반이다. */
@Composable
private fun ProblemStatement(
    problem: Problem,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().padding(bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        WordText(text = problem.statement, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        problem.figure?.let { figure -> ProblemFigureView(figure = figure) }
    }
}

/** 보기 묶음 — 네 보기가 모두 짧으면 두 칸씩, 길거나 글자를 크게 쓰면 한 줄에 하나씩. */
@Composable
private fun ChoiceList(
    choices: List<String>,
    stateOf: (Int) -> ChoiceState,
    onSelect: (Int) -> Unit,
    enabled: Boolean,
) {
    val short = choices.all { it.displayWidth() <= SHORT_CHOICE_WIDTH } && LocalDensity.current.fontScale <= MAX_GRID_FONT_SCALE
    val perRow = if (short) 2 else 1
    choices.withIndex().chunked(perRow).forEach { row ->
        Row(modifier = Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            row.forEach { (index, choice) ->
                ChoiceOption(
                    text = choice,
                    state = stateOf(index),
                    onClick = { onSelect(index) },
                    enabled = enabled,
                    centered = short,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        }
    }
}

/** 보기 상태 — 채점 전엔 선택 여부, 채점 후엔 정답·오답·나머지 흐림. */
private fun choiceStateFor(
    result: GradingResult?,
    selectedIndex: Int?,
    index: Int,
): ChoiceState =
    when {
        result == null -> if (selectedIndex == index) ChoiceState.SELECTED else ChoiceState.DEFAULT
        index == result.correctIndex -> ChoiceState.CORRECT
        index == result.selectedIndex -> ChoiceState.WRONG_SELECTED
        else -> ChoiceState.DIMMED
    }

/** 채점 후 하단 바 — 시트를 내렸을 때도 결과 다시 보기와 다음 행동이 손에 남는다. */
@Composable
private fun GradedBottomBar(
    advanceLabel: String,
    onShowResult: () -> Unit,
    onAdvance: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Surface(color = MaterialTheme.colorScheme.background) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onShowResult,
                    shape = ButtonShape,
                    modifier = Modifier.heightIn(min = 56.dp),
                ) {
                    WordText(
                        text = stringResource(R.string.solve_show_result),
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
                PrimaryButton(onClick = onAdvance, modifier = Modifier.weight(1f)) {
                    WordText(
                        text = advanceLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

/** ⋯ 메뉴 — '이 문제 별로예요'를 접어 둔다(본문 초점 유지). */
@Composable
private fun SolveMoreMenu(
    onExcludeRequest: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Filled.MoreHoriz,
                contentDescription = stringResource(R.string.solve_more_cd),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { WordText(stringResource(R.string.solve_exclude_button)) },
                onClick = {
                    expanded = false
                    onExcludeRequest()
                },
            )
        }
    }
}

/** 하단 툴바 — 56dp 연습장 버튼 + 채점하기. 텍스트 버튼 말줄임 문제를 구조로 없앤다. */
@Composable
private fun SolveBottomBar(
    canSubmit: Boolean,
    onScratchpad: () -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Surface(color = MaterialTheme.colorScheme.background) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onScratchpad,
                    shape = ButtonShape,
                    modifier = Modifier.heightIn(min = 56.dp),
                ) {
                    WordText(text = stringResource(R.string.solve_tool_scratchpad), style = MaterialTheme.typography.titleSmall)
                }
                PrimaryButton(
                    onClick = onSubmit,
                    enabled = canSubmit,
                    modifier = Modifier.weight(1f),
                ) {
                    WordText(
                        text = stringResource(R.string.solve_submit),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun CenterMessage(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
}

private val CONTENT_MAX_WIDTH = 640.dp
private val WIDE_MAX_WIDTH = 960.dp

/** 글자가 차지하는 폭 — 한글은 영어·숫자 두 글자만큼. */
private fun String.displayWidth(): Int = length + count { it in '가'..'힣' }

/** 보기를 두 칸씩 놓는 폭([displayWidth])·글자 배율 상한. */
private const val SHORT_CHOICE_WIDTH = 12
private const val MAX_GRID_FONT_SCALE = 1.3f
