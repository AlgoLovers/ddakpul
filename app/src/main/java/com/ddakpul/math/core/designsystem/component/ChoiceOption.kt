package com.ddakpul.math.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ddakpul.math.R

/** 채점 결과를 색이 아니라 말로도 전달한다 — 스크린리더·색각 이상 사용자를 위해. */
@Composable
private fun ChoiceState.stateLabel(): String? =
    when (this) {
        ChoiceState.CORRECT -> stringResource(R.string.choice_state_correct)
        ChoiceState.WRONG_SELECTED -> stringResource(R.string.choice_state_wrong)
        ChoiceState.SELECTED -> stringResource(R.string.choice_state_selected)
        ChoiceState.DEFAULT, ChoiceState.DIMMED -> null
    }

/**
 * 4지선다 보기 하나. 고르면 버튼과 같은 파랑으로 채운다.
 * 채점 뒤에는 색에 더해 표시(맞음·틀림)를 함께 붙인다 — 색만으로 알리지 않는다.
 */
@Composable
fun ChoiceOption(
    text: String,
    state: ChoiceState,
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    centered: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val (container, content, border) =
        when (state) {
            ChoiceState.DEFAULT -> Triple(colors.surface, colors.onSurface, colors.outline)
            ChoiceState.SELECTED -> Triple(colors.primary, colors.onPrimary, colors.primary)
            ChoiceState.CORRECT -> Triple(colors.secondaryContainer, colors.onSecondaryContainer, colors.secondary)
            ChoiceState.WRONG_SELECTED -> Triple(colors.errorContainer, colors.onErrorContainer, colors.error)
            ChoiceState.DIMMED -> Triple(colors.surface, colors.onSurfaceVariant, colors.outlineVariant)
        }
    val stateLabel = state.stateLabel()
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = ButtonShape,
        color = container,
        contentColor = content,
        border = BorderStroke(1.5.dp, border),
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .semantics {
                    selected = state == ChoiceState.SELECTED
                    stateLabel?.let { stateDescription = it }
                },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = text,
                style = if (centered) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge,
                fontWeight = if (state == ChoiceState.SELECTED) FontWeight.Bold else null,
                textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                modifier = Modifier.weight(1f),
            )
            when (state) {
                ChoiceState.CORRECT -> Icon(imageVector = Icons.Filled.Check, contentDescription = null)
                ChoiceState.WRONG_SELECTED -> Icon(imageVector = Icons.Filled.Close, contentDescription = null)
                else -> Unit
            }
        }
    }
}
