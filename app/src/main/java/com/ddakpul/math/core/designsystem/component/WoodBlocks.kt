package com.ddakpul.math.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ddakpul.math.core.designsystem.theme.WoodCycle
import com.ddakpul.math.core.designsystem.theme.WoodEmptyDark
import com.ddakpul.math.core.designsystem.theme.WoodEmptyLight
import com.ddakpul.math.core.designsystem.theme.WoodTone
import kotlin.math.min

/** 탑 한 줄의 높이 — 하루 목표 5·10·15문제가 1·2·3줄이 된다. */
private const val BLOCKS_PER_COLUMN = 5

/** 나무 한 개의 폭·윗면 반높이(모서리 길이에 대한 비율, 등각 투영). */
private const val HALF_WIDTH_RATIO = 0.866f
private const val HALF_TOP_RATIO = 0.5f
private const val COLUMN_GAP_RATIO = 0.5f
private val EDGE = Color.White.copy(alpha = 0.45f)
private val EMPTY_LIGHT_EDGE = Color.Black.copy(alpha = 0.16f)
private val EMPTY_DARK_EDGE = Color.White.copy(alpha = 0.14f)

/**
 * 오늘의 탑 — [total]문제 가운데 [solved]개를 쌓았다. 근접 목표는 "셀 수 있어야" 힘이 생긴다
 * (docs/PEDAGOGY.md) — 비율 막대 대신 낱개 나무로 보여 준다. 남은 자리는 옅은 나무로 둔다.
 */
@Composable
fun BlockTower(
    solved: Int,
    total: Int,
    label: String,
    modifier: Modifier = Modifier,
    blockSize: Dp = 44.dp,
) {
    val columns = ((total + BLOCKS_PER_COLUMN - 1) / BLOCKS_PER_COLUMN).coerceAtLeast(1)
    val rows = min(total, BLOCKS_PER_COLUMN).coerceAtLeast(1)
    val empty = emptyTone()
    val width = blockSize * (2 * HALF_WIDTH_RATIO * columns + COLUMN_GAP_RATIO * (columns - 1))
    Canvas(
        modifier =
            modifier
                .size(width = width, height = blockSize * (rows + 1))
                .semantics { contentDescription = label },
    ) {
        val s = blockSize.toPx()
        val step = s * (2 * HALF_WIDTH_RATIO + COLUMN_GAP_RATIO)
        repeat(total) { index ->
            val column = index / BLOCKS_PER_COLUMN
            val level = index % BLOCKS_PER_COLUMN
            drawBlock(
                centerX = s * HALF_WIDTH_RATIO + column * step,
                bottomY = size.height - level * s,
                edge = s,
                tone = if (index < solved) WoodCycle[index % WoodCycle.size] else empty,
            )
        }
    }
}

/** 옆으로 놓은 나무 — 풀이 화면의 진행과 난이도 단계처럼 자리가 좁은 곳에 쓴다. */
@Composable
fun BlockRow(
    filled: Int,
    total: Int,
    label: String,
    modifier: Modifier = Modifier,
    blockSize: Dp = 12.dp,
    tone: WoodTone? = null,
) {
    val empty = emptyTone()
    Canvas(modifier = modifier.fillMaxWidth().height(blockSize * 2).semantics { contentDescription = label }) {
        // 15문제 목표도 좁은 폰에서 한 줄에 들어가게 필요하면 줄인다.
        val unit = 2 * HALF_WIDTH_RATIO + COLUMN_GAP_RATIO
        val s = min(blockSize.toPx(), size.width / (unit * total.coerceAtLeast(1)))
        repeat(total) { index ->
            drawBlock(
                centerX = s * HALF_WIDTH_RATIO + index * s * unit,
                bottomY = size.height / 2f + s,
                edge = s,
                tone = if (index < filled) tone ?: WoodCycle[index % WoodCycle.size] else empty,
            )
        }
    }
}

/** 한 줄로 쌓은 나무 — [filled]개는 색, 그 위 [total]까지는 옅은 나무. 0이면 바닥에 점만 둔다. */
@Composable
fun BlockColumn(
    filled: Int,
    total: Int,
    maxTotal: Int,
    modifier: Modifier = Modifier,
    blockSize: Dp = 14.dp,
    tone: WoodTone? = null,
) {
    val empty = emptyTone()
    Canvas(modifier = modifier.fillMaxWidth().height(blockSize * (maxTotal.coerceAtLeast(1) + 1))) {
        val s = blockSize.toPx()
        if (total == 0) {
            drawCircle(color = empty.right, radius = 3.dp.toPx(), center = Offset(size.width / 2f, size.height - s / 2f))
        }
        repeat(total) { level ->
            drawBlock(
                centerX = size.width / 2f,
                bottomY = size.height - level * s,
                edge = s,
                tone = if (level < filled) tone ?: WoodCycle[level % WoodCycle.size] else empty,
            )
        }
    }
}

/** 나무 한 개 — 영역 이름 앞의 표지. */
@Composable
fun Block(
    tone: WoodTone,
    modifier: Modifier = Modifier,
    blockSize: Dp = 14.dp,
) {
    Canvas(modifier = modifier.size(width = blockSize * (2 * HALF_WIDTH_RATIO), height = blockSize * 2)) {
        drawBlock(centerX = size.width / 2f, bottomY = size.height, edge = blockSize.toPx(), tone = tone)
    }
}

@Composable
private fun emptyTone(): WoodTone = if (isSystemInDarkTheme()) WoodEmptyDark else WoodEmptyLight

/** 아래 꼭짓점이 ([centerX], [bottomY])인 정육면체 하나. 위에 쌓을 때는 [edge]만큼 올려 그린다. */
private fun DrawScope.drawBlock(
    centerX: Float,
    bottomY: Float,
    edge: Float,
    tone: WoodTone,
) {
    val w = edge * HALF_WIDTH_RATIO
    val h = edge * HALF_TOP_RATIO
    val center = Offset(centerX, bottomY - edge)
    val left = Offset(centerX - w, center.y - h)
    val right = Offset(centerX + w, center.y - h)
    val back = Offset(centerX, center.y - 2 * h)
    val bottom = Offset(centerX, bottomY)
    val down = Offset(0f, edge)
    drawFace(tone.top, listOf(back, right, center, left))
    drawFace(tone.left, listOf(left, center, bottom, left + down))
    drawFace(tone.right, listOf(right, center, bottom, right + down))
    // 빈 자리도 몇 개 남았는지 셀 수 있게 모서리를 남기되, 쌓은 나무보다 도드라지지 않게 한다.
    val seam =
        when (tone) {
            WoodEmptyLight -> EMPTY_LIGHT_EDGE
            WoodEmptyDark -> EMPTY_DARK_EDGE
            else -> EDGE
        }
    listOf(left, right, bottom).forEach { drawLine(seam, center, it, strokeWidth = 1.dp.toPx()) }
}

private fun DrawScope.drawFace(
    color: Color,
    points: List<Offset>,
) {
    val path =
        Path().apply {
            moveTo(points[0].x, points[0].y)
            points.drop(1).forEach { lineTo(it.x, it.y) }
            close()
        }
    drawPath(path, color)
    // 맞닿은 면 사이로 배경이 실금처럼 비치지 않게 같은 색으로 살짝 덧그린다.
    drawPath(path, color, style = Stroke(width = 1f))
}
