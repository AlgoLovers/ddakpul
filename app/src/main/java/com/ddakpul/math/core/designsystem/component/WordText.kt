package com.ddakpul.math.core.designsystem.component

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow

/** 두 글자를 붙여 두는 폭 없는 글자(word joiner). */
private const val WORD_JOINER = '\u2060'

/** 뒤에 조사가 붙는 닫는 기호 — "평면(종이)을". */
private const val CLOSING = ")]'\"’”%"

/**
 * 줄을 띄어쓰기에서만 바꾸는 글. 안드로이드는 한글을 글자마다 끊어 "격자/가"처럼 낱말이 갈라진다 —
 * 막 읽기를 익힌 아이에게는 뜻이 끊긴다. 화면 읽기에는 원래 글을 그대로 넘긴다.
 */
@Composable
fun WordText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    Text(
        text = remember(text) { keepWordsTogether(text) },
        modifier = modifier.clearAndSetSemantics { this.text = AnnotatedString(text) },
        style = style,
        color = color,
        fontWeight = fontWeight,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = overflow,
    )
}

/** 한글이 낀 낱말 안에서는 줄이 바뀌지 않게 글자 사이를 붙인다. 띄어쓰기와 기호 앞뒤는 그대로 둔다. */
internal fun keepWordsTogether(text: String): String =
    buildString(text.length * 2) {
        text.forEachIndexed { index, char ->
            if (index > 0 && isInsideWord(text[index - 1], char)) append(WORD_JOINER)
            append(char)
        }
    }

private fun isInsideWord(
    previous: Char,
    next: Char,
): Boolean =
    when {
        next.isHangul() -> previous.isLetterOrDigit() || previous in CLOSING
        previous.isHangul() -> next.isLetterOrDigit()
        else -> false
    }

private fun Char.isHangul(): Boolean = this in '가'..'힣'
