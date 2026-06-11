package com.yiyoubi.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = Primary,
    onPrimary = CardLight,
    primaryContainer = PrimaryBg,
    surface = SurfaceLight,
    onSurface = TextPrimary,
    secondary = TextSecondary,
    outline = Border,
    background = SurfaceLight,
    error = Expense,
)

private val DarkColorScheme = darkColorScheme(
    primary = Primary,
    onPrimary = CardLight,
    primaryContainer = PrimaryVariant,
    surface = SurfaceDark,
    onSurface = CardLight,
    secondary = TextTertiary,
    outline = CardDark,
    background = SurfaceDark,
    error = Expense,
)

@Composable
fun YiyoubiTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content,
    )
}
