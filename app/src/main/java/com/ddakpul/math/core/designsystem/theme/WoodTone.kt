package com.ddakpul.math.core.designsystem.theme

import androidx.compose.ui.graphics.Color

/** 쌓기나무 한 개의 세 면(윗면·왼면·오른면). 같은 색을 밝기로만 나눠 입체로 보인다. */
data class WoodTone(
    val top: Color,
    val left: Color,
    val right: Color,
)
