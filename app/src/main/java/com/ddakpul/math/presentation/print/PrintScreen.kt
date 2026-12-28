package com.ddakpul.math.presentation.print

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ddakpul.math.R
import com.ddakpul.math.core.designsystem.component.ButtonShape
import com.ddakpul.math.core.designsystem.component.ChoiceChip
import com.ddakpul.math.core.designsystem.component.Section
import com.ddakpul.math.core.designsystem.component.WordText
import com.ddakpul.math.domain.model.MathArea
import com.ddakpul.math.domain.model.Problem
import com.ddakpul.math.domain.usecase.WorksheetSource
import com.ddakpul.math.presentation.common.labelRes
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrintScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PrintViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val areaLabels = MathArea.entries.associateWith { stringResource(it.labelRes()) }
    val texts = worksheetTexts(areaLabels)
    val emptyMessage = stringResource(R.string.print_empty)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { WordText(stringResource(R.string.print_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.print_back),
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            PrintOptionsBody(
                uiState = uiState,
                areaLabels = areaLabels,
                onCountChange = viewModel::setCount,
                onSourceChange = viewModel::setSource,
                onAreaChange = viewModel::setArea,
                onToggleAnswers = viewModel::toggleIncludeAnswers,
                onPrint = {
                    scope.launch {
                        val problems = viewModel.buildProblems()
                        if (problems.isEmpty()) {
                            snackbarHostState.showSnackbar(emptyMessage)
                        } else {
                            printWorksheet(context, problems, uiState.includeAnswers, texts)
                        }
                    }
                },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PrintOptionsBody(
    uiState: PrintUiState,
    areaLabels: Map<MathArea, String>,
    onCountChange: (Int) -> Unit,
    onSourceChange: (WorksheetSource) -> Unit,
    onAreaChange: (MathArea?) -> Unit,
    onToggleAnswers: () -> Unit,
    onPrint: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        WordText(
            text = stringResource(R.string.print_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Section(title = stringResource(R.string.print_count_label)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrintUiState.COUNT_OPTIONS.forEach { option ->
                    ChoiceChip(
                        selected = uiState.count == option,
                        onClick = { onCountChange(option) },
                        label = { WordText(stringResource(R.string.print_count_option, option)) },
                    )
                }
            }
        }

        Section(title = stringResource(R.string.print_source_label)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip(
                    selected = uiState.source == WorksheetSource.RECOMMENDED,
                    onClick = { onSourceChange(WorksheetSource.RECOMMENDED) },
                    label = { WordText(stringResource(R.string.print_source_recommended)) },
                )
                ChoiceChip(
                    selected = uiState.source == WorksheetSource.WRONG_FIRST,
                    onClick = { onSourceChange(WorksheetSource.WRONG_FIRST) },
                    label = { WordText(stringResource(R.string.print_source_wrong)) },
                )
            }
        }

        Section(title = stringResource(R.string.print_area_label)) {
            // 칩 개수(전체 + 4영역)와 라벨 길이가 로케일마다 달라 한 줄에 안 들어가므로,
            // 가로 스크롤 대신 FlowRow로 자연스럽게 줄바꿈해 어떤 폭에서도 모두 보이게 한다.
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ChoiceChip(
                    selected = uiState.area == null,
                    onClick = { onAreaChange(null) },
                    label = { WordText(stringResource(R.string.print_area_all)) },
                )
                MathArea.entries.forEach { area ->
                    ChoiceChip(
                        selected = uiState.area == area,
                        onClick = { onAreaChange(area) },
                        label = { WordText(areaLabels.getValue(area)) },
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WordText(
                text = stringResource(R.string.print_include_answers),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f).padding(end = 12.dp),
            )
            Switch(
                checked = uiState.includeAnswers,
                onCheckedChange = { onToggleAnswers() },
            )
        }

        Button(
            shape = ButtonShape,
            onClick = onPrint,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(imageVector = Icons.Filled.Print, contentDescription = null)
            WordText(
                text = stringResource(R.string.print_action),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(vertical = 6.dp, horizontal = 8.dp),
            )
        }
    }
}

@Composable
private fun worksheetTexts(areaLabels: Map<MathArea, String>): WorksheetTexts =
    WorksheetTexts(
        title = stringResource(R.string.worksheet_title),
        nameLine = stringResource(R.string.worksheet_name_line),
        dateLine = stringResource(R.string.worksheet_date_line),
        answerTitle = stringResource(R.string.worksheet_answer_title),
        footer = stringResource(R.string.worksheet_footer),
        solutionSpaceLabel = stringResource(R.string.worksheet_solution_space),
        areaLabels = areaLabels,
        barLabels = stringArrayResource(R.array.bar_chart_labels).toList(),
    )

/** 안드로이드 인쇄 프레임워크로 학습지 인쇄 잡을 시작한다. */
private fun printWorksheet(
    context: Context,
    problems: List<Problem>,
    includeAnswers: Boolean,
    texts: WorksheetTexts,
) {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
    val jobName = context.getString(R.string.print_job_name)
    val adapter =
        PdfPrintAdapter(fileName = "ddakpul-worksheet.pdf") { paper ->
            WorksheetPdfGenerator(paper, problems, includeAnswers, texts).generate()
        }
    val attributes =
        PrintAttributes
            .Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .build()
    printManager.print(jobName, adapter, attributes)
}
