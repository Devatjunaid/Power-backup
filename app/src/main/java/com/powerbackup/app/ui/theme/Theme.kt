package com.powerbackup.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object PB {
    val Navy = Color(0xFF14233A)
    val NavyDark = Color(0xFF0B1524)
    val NavySoft = Color(0xFF22365A)
    val NavyLine = Color(0xFF2B4066)
    val OnNavyMuted = Color(0xFFC9D3E0)
    val Amber = Color(0xFFF5B301)
    val AmberSoft = Color(0xFFFFF6DB)
    val AmberLine = Color(0xFFF0D68A)
    val AmberInk = Color(0xFF4A3300)
    val Ground = Color(0xFFF4F5F2)
    val Card = Color(0xFFFFFFFF)
    val Line = Color(0xFFE2E4DF)
    val LineSoft = Color(0xFFEEF0EB)
    val Ink = Color(0xFF12161C)
    val Muted = Color(0xFF5A616B)
    val Outage = Color(0xFFB93A0B)
    val OutageSoft = Color(0xFFFDE7DC)
    val OutageInk = Color(0xFF8E2C08)
    val Good = Color(0xFF15803D)
    val GoodSoft = Color(0xFFE3F3E8)
    val GoodInk = Color(0xFF116330)
    val Info = Color(0xFFE8EEF8)
    val InfoInk = Color(0xFF1E3A5F)
    val Panel = Color(0xFF2F5C9E)
}

private val Mono = FontFamily.Monospace

val NumberStyle = TextStyle(fontFamily = Mono, fontWeight = FontWeight.SemiBold)

private val AppTypography = Typography(
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, letterSpacing = (-0.2).sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 20.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 17.sp),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
)

@Composable
fun PowerBackupTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = PB.Navy,
            onPrimary = Color.White,
            secondary = PB.Amber,
            onSecondary = PB.Ink,
            background = PB.Ground,
            surface = PB.Card,
            onSurface = PB.Ink,
            onSurfaceVariant = PB.Muted,
            outline = PB.Line,
            error = PB.Outage,
        ),
        typography = AppTypography,
        content = content,
    )
}
