package com.ddakpul.math.presentation.print

import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 인쇄할 종이 — 학습지와 리포트가 함께 쓴다. [widthPt]·[heightPt]는 실제 크기(1/72인치)다.
 *
 * 글을 놓는 좌표([width]·[height])는 실제 크기와 같지만, 폭이 [MIN_WIDTH]보다 좁은 종이에서는
 * 그 폭으로 놓은 뒤 [scale]만큼 통째로 줄인다. 그래야 작은 종이에서도 글이 서로 겹치지 않는다.
 */
internal data class Paper(
    val widthPt: Int,
    val heightPt: Int,
) {
    val scale: Float = min(1f, widthPt / MIN_WIDTH)
    val width: Float = widthPt / scale
    val height: Float = heightPt / scale
    val margin: Float = if (width >= A4_WIDTH) WIDE_MARGIN else NARROW_MARGIN
    val right: Float = width - margin
    val contentWidth: Float = width - margin * 2

    /** 본문이 넘지 말아야 할 아래 끝. 그 밑은 꼬리말 자리다. */
    val bottom: Float = height - margin - FOOTER_SPACE

    companion object {
        private const val A4_WIDTH = 595
        private const val A4_HEIGHT = 842
        private const val MIN_WIDTH = 419f
        private const val WIDE_MARGIN = 40f
        private const val NARROW_MARGIN = 28f
        private const val FOOTER_SPACE = 30f
        private const val MILS_PER_INCH = 1000f
        private const val POINTS_PER_INCH = 72

        /** 믿을 수 있는 종이 크기(1/1000인치). 벗어나면 '모르는 용지'로 보고 A4를 쓴다. */
        private val KNOWN_MILS = 2_000..60_000

        val A4 = Paper(A4_WIDTH, A4_HEIGHT)

        /** 인쇄 창에서 고른 용지. 가로 방향이면 [widthMils]가 [heightMils]보다 크게 들어온다. */
        fun ofMils(
            widthMils: Int?,
            heightMils: Int?,
        ): Paper {
            val width = widthMils?.takeIf { it in KNOWN_MILS }
            val height = heightMils?.takeIf { it in KNOWN_MILS }
            return if (width != null && height != null) Paper(milsToPoints(width), milsToPoints(height)) else A4
        }

        private fun milsToPoints(mils: Int): Int = (mils / MILS_PER_INCH * POINTS_PER_INCH).roundToInt()
    }
}
