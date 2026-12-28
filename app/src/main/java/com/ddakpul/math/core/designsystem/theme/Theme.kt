package com.ddakpul.math.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme =
    lightColorScheme(
        primary = Blue,
        onPrimary = Color.White,
        primaryContainer = BlueSoft,
        onPrimaryContainer = BlueDark,
        secondary = Green,
        onSecondary = OnVividInk,
        secondaryContainer = GreenSoft,
        onSecondaryContainer = GreenDark,
        tertiary = Yellow,
        onTertiary = OnVividInk,
        tertiaryContainer = YellowSoft,
        onTertiaryContainer = YellowDark,
        background = PaperLight,
        onBackground = InkLight,
        surface = PaperLight,
        onSurface = InkLight,
        surfaceVariant = FillLight,
        onSurfaceVariant = BodyLight,
        error = Red,
        onError = Color.White,
        errorContainer = RedSoft,
        onErrorContainer = RedDark,
        outline = OutlineLight,
        outlineVariant = LineLight,
        surfaceContainerLow = PaperLight,
        surfaceContainer = PaperLight,
        surfaceContainerHigh = FillLight,
        surfaceContainerHighest = LineLight,
    )

private val DarkColorScheme =
    darkColorScheme(
        primary = BlueLight,
        onPrimary = Color(0xFF0E2C4A),
        primaryContainer = Color(0xFF1F4469),
        onPrimaryContainer = BlueSoft,
        secondary = GreenLight,
        onSecondary = Color(0xFF0B3319),
        secondaryContainer = Color(0xFF1F4A2E),
        onSecondaryContainer = GreenSoft,
        tertiary = YellowLight,
        onTertiary = Color(0xFF3A2B00),
        tertiaryContainer = Color(0xFF4D3B08),
        onTertiaryContainer = YellowSoft,
        background = PaperDark,
        onBackground = InkDark,
        surface = PaperDark,
        onSurface = InkDark,
        surfaceVariant = FillDark,
        onSurfaceVariant = BodyDark,
        error = RedLight,
        onError = Color(0xFF4A140B),
        errorContainer = Color(0xFF5E2116),
        onErrorContainer = RedSoft,
        outline = OutlineDark,
        outlineVariant = LineDark,
        surfaceContainerLow = SheetDark,
        surfaceContainer = SheetDark,
        surfaceContainerHigh = FillDark,
        surfaceContainerHighest = LineDark,
    )

@Composable
fun DdakPulTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content,
    )
}
