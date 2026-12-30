package com.ddakpul.math.core.designsystem.component

import org.junit.Assert.assertEquals
import org.junit.Test

class WordTextTest {
    private fun visible(text: String) = keepWordsTogether(text).replace('\u2060', '|')

    @Test
    fun `한글 낱말 안은 붙이고 띄어쓰기는 그대로 둔다`() {
        assertEquals("격|자|가 있|어|요.", visible("격자가 있어요."))
        assertEquals("3|개|를 골|라|요", visible("3개를 골라요"))
        assertEquals("평|면(종|이)|을", visible("평면(종이)을"))
    }

    @Test
    fun `식과 영어는 건드리지 않는다`() {
        assertEquals("10×3=30", visible("10×3=30"))
        assertEquals("Pick 3 blocks", visible("Pick 3 blocks"))
    }
}
