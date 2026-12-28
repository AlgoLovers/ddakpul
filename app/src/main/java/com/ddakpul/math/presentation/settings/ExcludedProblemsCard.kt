package com.ddakpul.math.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ddakpul.math.R
import com.ddakpul.math.core.designsystem.component.ButtonShape
import com.ddakpul.math.core.designsystem.component.Section
import com.ddakpul.math.core.designsystem.component.WordText
import com.ddakpul.math.domain.model.ExclusionReport

/** 목록에서 한 문제의 지문을 보여 주는 최대 줄 수. */
private const val STATEMENT_MAX_LINES = 3

/** "별로예요"로 뺀 문제 — 되돌리거나, 목록을 개발자에게 보낸다. */
@Composable
internal fun FeedbackExportCard(
    excludedCount: Int,
    onShare: () -> Unit,
    onOpenList: () -> Unit,
) {
    Section(title = stringResource(R.string.settings_feedback_title)) {
        WordText(
            text = stringResource(R.string.settings_feedback_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (excludedCount > 0) {
            OutlinedButton(shape = ButtonShape, onClick = onOpenList) {
                WordText(stringResource(R.string.settings_excluded_open, excludedCount))
            }
            OutlinedButton(shape = ButtonShape, onClick = onShare) {
                WordText(stringResource(R.string.settings_feedback_share, excludedCount))
            }
        } else {
            WordText(
                text = stringResource(R.string.settings_feedback_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** 뺀 문제 목록 창 — 한 문제씩 다시 넣는다. 다 넣으면 빈 안내가 남아 끝났음을 알린다. */
@Composable
internal fun ExcludedProblemsDialog(
    entries: List<ExclusionReport.Entry>,
    onRestore: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { WordText(stringResource(R.string.settings_excluded_title)) },
        text = {
            if (entries.isEmpty()) {
                WordText(stringResource(R.string.settings_feedback_empty))
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    WordText(stringResource(R.string.settings_excluded_desc))
                    LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                        items(entries, key = { it.problemId }) { entry ->
                            ExcludedProblemRow(entry = entry, onRestore = { onRestore(entry.problemId) })
                            HorizontalDivider()
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { WordText(stringResource(R.string.settings_excluded_close)) }
        },
    )
}

@Composable
private fun ExcludedProblemRow(
    entry: ExclusionReport.Entry,
    onRestore: () -> Unit,
) {
    // 언어를 바꾸거나 업데이트로 사라진 문제는 지문이 없다 — 빈 줄 대신 까닭을 적는다.
    val statement = entry.statementPreview.ifBlank { stringResource(R.string.settings_excluded_missing) }
    val restoreLabel = stringResource(R.string.settings_excluded_restore_a11y, statement)
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WordText(
            text = statement,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = STATEMENT_MAX_LINES,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        TextButton(
            onClick = onRestore,
            modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = restoreLabel },
        ) {
            WordText(stringResource(R.string.settings_excluded_restore))
        }
    }
}
