package com.personal.reelseries.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Restrained obsidian dark palette inspired by native utility apps (Linear / Threads / Material You).
 * Avoids heavy neon fills and stacked bordered cards in favor of neutral surfaces, crisp white
 * primary actions, hairline dividers, and a single subtle accent for active playback state.
 */
object ReelColors {
    val Background = Color(0xFF09090B)      // Zinc 950
    val Surface = Color(0xFF111113)         // Subtle elevated list/bar surface
    val SurfaceElevated = Color(0xFF1B1B1F) // Input wells, segmented tracks, placeholders
    val Hairline = Color(0xFF26262B)        // Thin structural divider
    val Border = Color(0xFF2F2F36)          // Input focus / subtle outline

    // Primary monochrome CTA + subtle semantic accents
    val ActionBg = Color(0xFFF4F4F5)
    val ActionFg = Color(0xFF09090B)
    val PlayingAccent = Color(0xFFE1306C)   // Used sparingly: active bar / live indicator

    val TextPrimary = Color(0xFFF4F4F5)
    val TextSecondary = Color(0xFF9C9CA6)
    val TextTertiary = Color(0xFF686872)

    val Success = Color(0xFF22C55E)
    val Warning = Color(0xFFF59E0B)
    val Danger = Color(0xFFEF4444)

    // Backwards-compatible aliases
    val Primary = PlayingAccent
    val Secondary = Color(0xFF71717A)
}

private val AppTypography = Typography(
    headlineSmall = TextStyle(
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp,
        color = ReelColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp,
        color = ReelColors.TextPrimary
    ),
    titleSmall = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.sp,
        color = ReelColors.TextSecondary
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal,
        color = ReelColors.TextPrimary
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Normal,
        color = ReelColors.TextSecondary
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.SemiBold,
        color = ReelColors.TextPrimary
    )
)

private val DarkColors = darkColorScheme(
    primary = ReelColors.ActionBg,
    onPrimary = ReelColors.ActionFg,
    secondary = ReelColors.PlayingAccent,
    onSecondary = Color.White,
    background = ReelColors.Background,
    onBackground = ReelColors.TextPrimary,
    surface = ReelColors.Surface,
    onSurface = ReelColors.TextPrimary,
    surfaceVariant = ReelColors.SurfaceElevated,
    onSurfaceVariant = ReelColors.TextSecondary,
    outline = ReelColors.Border,
    outlineVariant = ReelColors.Hairline,
    error = ReelColors.Danger
)

@Composable
fun ReelSeriesTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        typography = AppTypography,
        content = content
    )
}
