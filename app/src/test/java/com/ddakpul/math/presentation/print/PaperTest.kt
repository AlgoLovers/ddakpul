package com.ddakpul.math.presentation.print

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaperTest {
    @Test
    fun `A4를 고르면 A4 크기 그대로 쓴다`() {
        assertEquals(Paper.A4, Paper.ofMils(8268, 11693))
        assertEquals(1f, Paper.A4.scale, 0f)
    }

    @Test
    fun `가로 방향이면 폭이 높이보다 넓다`() {
        val paper = Paper.ofMils(11693, 8268)
        assertEquals(842, paper.widthPt)
        assertEquals(595, paper.heightPt)
    }

    @Test
    fun `아주 작은 종이는 통째로 줄여 실제 크기에 맞춘다`() {
        val paper = Paper.ofMils(3000, 5000)
        assertTrue(paper.scale < 1f)
        assertEquals(216f, paper.width * paper.scale, 0.1f)
        assertEquals(360f, paper.height * paper.scale, 0.1f)
        assertTrue(paper.bottom > paper.margin)
    }

    @Test
    fun `모르는 용지는 A4로 본다`() {
        assertEquals(Paper.A4, Paper.ofMils(null, null))
        assertEquals(Paper.A4, Paper.ofMils(1, Int.MAX_VALUE))
    }
}
