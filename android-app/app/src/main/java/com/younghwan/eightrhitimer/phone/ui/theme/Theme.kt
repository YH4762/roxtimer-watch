package com.younghwan.eightrhitimer.phone.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object TimerPalette {
    val Background = Color(0xFF0B0B0D)
    val Surface = Color(0xFF141418)
    val SurfaceElevated = Color(0xFF1D1D22)
    val Outline = Color(0xFF2E2E36)
    val Orange = Color(0xFFFF6B00)
    val OrangeSoft = Color(0x33FF6B00)
    val GoYellow = Color(0xFFFFD600)
    val RestCyan = Color(0xFF26C6DA)
    val RestSoft = Color(0x3326C6DA)
    val SuccessGreen = Color(0xFF4CAF50)
    val DangerRed = Color(0xFFFF453A)
    val DangerSoft = Color(0x33FF453A)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFB5B5BE)
    val TextMuted = Color(0xFF82828C)
}

private val EightRDarkColorScheme = darkColorScheme(
    primary = TimerPalette.Orange,
    onPrimary = Color(0xFF0B0B0D),
    primaryContainer = TimerPalette.OrangeSoft,
    onPrimaryContainer = TimerPalette.TextPrimary,
    secondary = TimerPalette.RestCyan,
    onSecondary = Color(0xFF0B0B0D),
    secondaryContainer = TimerPalette.RestSoft,
    onSecondaryContainer = TimerPalette.TextPrimary,
    tertiary = TimerPalette.GoYellow,
    onTertiary = Color(0xFF0B0B0D),
    background = TimerPalette.Background,
    onBackground = TimerPalette.TextPrimary,
    surface = TimerPalette.Surface,
    onSurface = TimerPalette.TextPrimary,
    surfaceVariant = TimerPalette.SurfaceElevated,
    onSurfaceVariant = TimerPalette.TextSecondary,
    outline = TimerPalette.Outline,
    error = TimerPalette.DangerRed,
    onError = TimerPalette.TextPrimary
)

private val EightRTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 56.sp,
        lineHeight = 60.sp,
        letterSpacing = (-1.5).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 30.sp,
        lineHeight = 36.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.8.sp
    )
)

@Composable
fun EightRHiTimerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EightRDarkColorScheme,
        typography = EightRTypography,
        content = content
    )
}
