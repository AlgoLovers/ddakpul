package com.ddakpul.math.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** 제목이 있는 묶음. 카드로 감싸지 않고 화면 끝까지 닿는 옅은 띠로 나눈다. */
@Composable
fun Section(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Spacer(
            modifier =
                Modifier
                    .padding(bottom = 14.dp)
                    .bleed(SCREEN_PADDING)
                    .height(8.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
        )
        WordText(text = title, style = MaterialTheme.typography.titleLarge)
        content()
    }
}

/** 이름과 값 한 줄. [note]는 이름 아래 작은 설명. */
@Composable
fun ValueRow(
    name: String,
    value: String,
    modifier: Modifier = Modifier,
    note: String? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(modifier = Modifier.weight(1f).alignByBaseline()) {
            WordText(text = name, style = MaterialTheme.typography.bodyLarge)
            if (note != null) {
                WordText(
                    text = note,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        WordText(text = value, style = MaterialTheme.typography.titleLarge, modifier = Modifier.alignByBaseline())
    }
}

/** 짧은 제목과 설명 한 쌍(소개·개인정보 안내 공용). */
@Composable
fun TitledText(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        WordText(text = title, style = MaterialTheme.typography.titleMedium)
        WordText(
            text = body,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** 화면 양옆 여백 — [Section]의 띠가 이만큼 바깥으로 나가 화면 끝에 닿는다. */
val SCREEN_PADDING = 24.dp

private fun Modifier.bleed(side: Dp): Modifier =
    layout { measurable, constraints ->
        val extra = side.roundToPx()
        val width = constraints.maxWidth + 2 * extra
        val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
        layout(constraints.maxWidth, placeable.height) { placeable.place(-extra, 0) }
    }
