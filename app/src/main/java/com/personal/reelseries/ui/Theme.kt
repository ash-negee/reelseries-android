package com.personal.reelseries.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object ReelColors {
    val Background = Color(0xFF0B0B10)
    val Surface = Color(0xFF14141D)
    val SurfaceElevated = Color(0xFF1D1D2A)
    val Border = Color(0xFF2B2B3D)
    val Primary = Color(0xFFE1306C)
    val Secondary = Color(0xFF7C5CFF)
    val TextPrimary = Color(0xFFF5F5FA)
    val TextSecondary = Color(0xFFA0A0B8)
    val Success = Color(0xFF22C55E)
    val Warning = Color(0xFFF59E0B)
    val Danger = Color(0xFFEF4444)
}

private val DarkColors = darkColorScheme(
    primary = ReelColors.Primary,
    onPrimary = Color.White,
    secondary = ReelColors.Secondary,
    onSecondary = Color.White,
    background = ReelColors.Background,
    onBackground = ReelColors.TextPrimary,
    surface = ReelColors.Surface,
    onSurface = ReelColors.TextPrimary,
    surfaceVariant = ReelColors.SurfaceElevated,
    onSurfaceVariant = ReelColors.TextSecondary,
    outline = ReelColors.Border,
    error = ReelColors.Danger
)

@Composable
fun ReelSeriesTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        content = content
    )
}
