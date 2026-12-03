package com.powerbackup.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Colour tokens for one theme. Names are kept from the first design so every screen keeps compiling:
 * "Navy" is the brand primary (buttons, selected states, links), "Hero*" are the dark gradient cards,
 * "Amber" is the energy accent.
 */
data class Palette(
    val isDark: Boolean,
    val Navy: Color,
    val NavyDark: Color,
    val NavySoft: Color,
    val NavyLine: Color,
    val OnNavyMuted: Color,
    val HeroStart: Color,
    val HeroEnd: Color,
    val BandStart: Color,
    val BandEnd: Color,
    val Amber: Color,
    val AmberSoft: Color,
    val AmberLine: Color,
    val AmberInk: Color,
    val Ground: Color,
    val Card: Color,
    val CardBorder: Color,
    val Line: Color,
    val LineSoft: Color,
    val Track: Color,
    val Ink: Color,
    val Muted: Color,
    val Faint: Color,
    val Outage: Color,
    val OutageEnd: Color,
    val OutageSoft: Color,
    val OutageInk: Color,
    val Good: Color,
    val GoodSoft: Color,
    val GoodInk: Color,
    val Info: Color,
    val InfoInk: Color,
    val Panel: Color,
    val Chart: Color,
    val ChartHot: Color,
)

val LightPalette = Palette(
    isDark = false,
    Navy = Color(0xFF1F3A8A),
    NavyDark = Color(0xFF0B1530),
    NavySoft = Color(0x33FFFFFF),
    NavyLine = Color(0x40FFFFFF),
    OnNavyMuted = Color(0xFFC7D2EA),
    HeroStart = Color(0xFF2F4CDB),
    HeroEnd = Color(0xFF6B3FD8),
    BandStart = Color(0xFF0A1433),
    BandEnd = Color(0xFF1B2D6E),
    Amber = Color(0xFFFFB31A),
    AmberSoft = Color(0xFFFFF3D6),
    AmberLine = Color(0xFFF3D489),
    AmberInk = Color(0xFF5A3D00),
    Ground = Color(0xFFF2F4F8),
    Card = Color(0xFFFFFFFF),
    CardBorder = Color(0xFFE6EAF0),
    Line = Color(0xFFDDE2EA),
    LineSoft = Color(0xFFEDF0F5),
    Track = Color(0xFFE6E9F0),
    Ink = Color(0xFF0F172A),
    Muted = Color(0xFF586274),
    Faint = Color(0xFF8A93A3),
    Outage = Color(0xFFD1410C),
    OutageEnd = Color(0xFFEF6A2E),
    OutageSoft = Color(0xFFFDE9DF),
    OutageInk = Color(0xFF8E2C08),
    Good = Color(0xFF0E8A5F),
    GoodSoft = Color(0xFFDDF4EA),
    GoodInk = Color(0xFF0B6446),
    Info = Color(0xFFE6EEFC),
    InfoInk = Color(0xFF1C3972),
    Panel = Color(0xFF2F5C9E),
    Chart = Color(0xFF2B4FB3),
    ChartHot = Color(0xFFEF6A2E),
)

val DarkPalette = Palette(
    isDark = true,
    Navy = Color(0xFF4F7BEA),
    NavyDark = Color(0xFF060A12),
    NavySoft = Color(0x26FFFFFF),
    NavyLine = Color(0x33FFFFFF),
    OnNavyMuted = Color(0xFFB4C1DC),
    HeroStart = Color(0xFF2A41B8),
    HeroEnd = Color(0xFF5634B3),
    BandStart = Color(0xFF0B1430),
    BandEnd = Color(0xFF17265A),
    Amber = Color(0xFFFFBE3B),
    AmberSoft = Color(0xFF2F2611),
    AmberLine = Color(0xFF5C4817),
    AmberInk = Color(0xFFFFDB94),
    Ground = Color(0xFF0B1017),
    Card = Color(0xFF151C27),
    CardBorder = Color(0xFF222C3A),
    Line = Color(0xFF2A3546),
    LineSoft = Color(0xFF1C2532),
    Track = Color(0xFF1E2734),
    Ink = Color(0xFFE8ECF3),
    Muted = Color(0xFFA0AABB),
    Faint = Color(0xFF6E7889),
    Outage = Color(0xFFE0531F),
    OutageEnd = Color(0xFFF07B42),
    OutageSoft = Color(0xFF3A1D13),
    OutageInk = Color(0xFFFFB79C),
    Good = Color(0xFF38C793),
    GoodSoft = Color(0xFF0F2A20),
    GoodInk = Color(0xFF93E6C4),
    Info = Color(0xFF16223A),
    InfoInk = Color(0xFFAFC6F5),
    Panel = Color(0xFF5B8CDB),
    Chart = Color(0xFF6D95F2),
    ChartHot = Color(0xFFF07B42),
)

/**
 * Global token access. Backed by snapshot state, so it can be read from composables, Canvas draw
 * lambdas and plain functions alike, and every reader recomposes when the theme switches.
 */
object PB {
    var palette by mutableStateOf(LightPalette)
        internal set

    val isDark get() = palette.isDark
    val Navy get() = palette.Navy
    val NavyDark get() = palette.NavyDark
    val NavySoft get() = palette.NavySoft
    val NavyLine get() = palette.NavyLine
    val OnNavyMuted get() = palette.OnNavyMuted
    val Amber get() = palette.Amber
    val AmberSoft get() = palette.AmberSoft
    val AmberLine get() = palette.AmberLine
    val AmberInk get() = palette.AmberInk
    val Ground get() = palette.Ground
    val Card get() = palette.Card
    val CardBorder get() = palette.CardBorder
    val Line get() = palette.Line
    val LineSoft get() = palette.LineSoft
    val Track get() = palette.Track
    val Ink get() = palette.Ink
    val Muted get() = palette.Muted
    val Faint get() = palette.Faint
    val Outage get() = palette.Outage
    val OutageSoft get() = palette.OutageSoft
    val OutageInk get() = palette.OutageInk
    val Good get() = palette.Good
    val GoodSoft get() = palette.GoodSoft
    val GoodInk get() = palette.GoodInk
    val Info get() = palette.Info
    val InfoInk get() = palette.InfoInk
    val Panel get() = palette.Panel
    val Chart get() = palette.Chart
    val ChartHot get() = palette.ChartHot

    val HeroBrush: Brush get() = Brush.linearGradient(listOf(palette.HeroStart, palette.HeroEnd))
    val BandBrush: Brush get() = Brush.verticalGradient(listOf(palette.BandStart, palette.BandEnd))
    val BandStart get() = palette.BandStart
    val PrimaryBrush: Brush get() = Brush.horizontalGradient(listOf(palette.HeroStart, palette.HeroEnd))
    val GoodBrush: Brush get() = Brush.linearGradient(listOf(Color(0xFF0E9F6E), Color(0xFF16B6A0)))
    val OutageBrush: Brush get() = Brush.linearGradient(listOf(palette.Outage, palette.OutageEnd))
    val AmberBrush: Brush get() = Brush.horizontalGradient(listOf(Color(0xFFFFC94D), palette.Amber))
}

/** Numbers use the system font with tabular (fixed-width) digits so timers and tables don't jitter. */
val NumberStyle = TextStyle(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum")

private val AppTypography = Typography(
    displaySmall = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 34.sp, letterSpacing = (-0.6).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, letterSpacing = (-0.4).sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 20.sp, letterSpacing = (-0.2).sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 18.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.3.sp),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp),
)

object ThemeMode {
    const val SYSTEM = 0
    const val LIGHT = 1
    const val DARK = 2
    val labels = listOf("System", "Light", "Dark")
}

@Composable
fun resolveDark(mode: Int): Boolean = when (mode) {
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
    else -> isSystemInDarkTheme()
}

@Composable
fun PowerBackupTheme(mode: Int = ThemeMode.SYSTEM, content: @Composable () -> Unit) {
    val dark = resolveDark(mode)
    val p = if (dark) DarkPalette else LightPalette
    SideEffect { if (PB.palette != p) PB.palette = p }
    // Set synchronously too, so the very first frame already uses the right tokens.
    if (PB.palette.isDark != dark) PB.palette = p
    val scheme = if (dark) {
        darkColorScheme(
            primary = p.Navy, onPrimary = Color.White,
            secondary = p.Amber, onSecondary = Color(0xFF1A1200),
            background = p.Ground, onBackground = p.Ink,
            surface = p.Card, onSurface = p.Ink,
            surfaceVariant = p.LineSoft, onSurfaceVariant = p.Muted,
            surfaceContainerHigh = p.Card, surfaceContainerHighest = p.LineSoft, surfaceContainer = p.Card,
            outline = p.Line, outlineVariant = p.LineSoft, error = p.Outage,
        )
    } else {
        lightColorScheme(
            primary = p.Navy, onPrimary = Color.White,
            secondary = p.Amber, onSecondary = Color(0xFF1A1200),
            background = p.Ground, onBackground = p.Ink,
            surface = p.Card, onSurface = p.Ink,
            surfaceVariant = p.LineSoft, onSurfaceVariant = p.Muted,
            surfaceContainerHigh = p.Card, surfaceContainerHighest = p.LineSoft, surfaceContainer = p.Card,
            outline = p.Line, outlineVariant = p.LineSoft, error = p.Outage,
        )
    }
    MaterialTheme(colorScheme = scheme, typography = AppTypography, content = content)
}
