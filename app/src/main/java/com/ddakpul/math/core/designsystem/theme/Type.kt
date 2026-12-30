package com.ddakpul.math.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

// 글꼴은 폰의 기본 글꼴을 그대로 쓴다. 예전에는 쓰는 글자만 추린 Pretendard를 넣었는데, 새 문구를
// 쓸 때마다 빠진 글자(뼘·끊·릭 등 147자)만 다른 글꼴로 섞여 나왔다(#70).
// 줄은 낱말 단위로 바꾼다 — "달/려요"처럼 낱말 가운데가 끊기지 않게(지원하는 안드로이드에서).
private val PhraseBreak =
    LineBreak(
        strategy = LineBreak.Strategy.HighQuality,
        strictness = LineBreak.Strictness.Normal,
        wordBreak = LineBreak.WordBreak.Phrase,
    )

private fun style(
    size: TextUnit,
    line: TextUnit,
    weight: FontWeight,
) = TextStyle(fontSize = size, lineHeight = line, fontWeight = weight, lineBreak = PhraseBreak)

// 크기는 네 단계로만 쓴다: 화면 제목 27 · 문제와 묶음 제목 20 · 본문 17 · 보조 15.
val Typography =
    Typography(
        headlineMedium = style(27.sp, 37.sp, FontWeight.Bold),
        headlineSmall = style(27.sp, 37.sp, FontWeight.Bold),
        titleLarge = style(20.sp, 31.sp, FontWeight.Bold),
        titleMedium = style(17.sp, 24.sp, FontWeight.Bold),
        titleSmall = style(15.sp, 22.sp, FontWeight.Bold),
        bodyLarge = style(17.sp, 27.sp, FontWeight.Normal),
        bodyMedium = style(15.sp, 23.sp, FontWeight.Normal),
        bodySmall = style(15.sp, 23.sp, FontWeight.Normal),
        labelLarge = style(15.sp, 20.sp, FontWeight.Medium),
        labelMedium = style(13.sp, 18.sp, FontWeight.Medium),
        labelSmall = style(12.sp, 16.sp, FontWeight.Medium),
    )
