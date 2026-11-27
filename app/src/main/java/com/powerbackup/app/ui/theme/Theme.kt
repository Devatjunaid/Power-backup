package com.powerbackup.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

/** Fixed brand colours. Used by the splash animation, widgets and anything drawn outside the theme. */
object Brand {
    val Navy = Color(0xFF14233A)
    val NavyDark = Color(0xFF0B1524)
    val NavySoft = Color(0xFF22365A)
    val NavyLine = Color(0xFF2B4066)
    val OnNavyMuted = Color(0xFFC9D3E0)
    val Amber = Color(0xFFF5B301)
    val Panel = Color(0xFF2F5C9E)
}

/** Colours Material 3 has no role for: the navy hero cards, success/warning tones and outage red. */
@Immutable
data class ExtendedColors(
    val hero: Color,
    val onHero: Color,
    val onHeroMuted: Color,
    val heroTrack: Color,
    val heroAccent: Color,
    val heroSoft: Color,
    val accent: Color,
    val onAccent: Color,
    val good: Color,
    val goodContainer: Color,
    val onGoodContainer: Color,
    val warn: Color,
    val warnContainer: Color,
    val onWarnContainer: Color,
    val outage: Color,
    val onOutage: Color,
    val onOutageMuted: Color,
    val chartHighlight: Color,
    val panel: Color,
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF1E3A5F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD5E3FF),
    onPrimaryContainer = Color(0xFF0B1D36),
    inversePrimary = Color(0xFFA8C8FF),
    secondary = Color(0xFF795900),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFDF9E),
    onSecondaryContainer = Color(0xFF261A00),
    tertiary = Color(0xFF2F6A45),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFB2F1C1),
    onTertiaryContainer = Color(0xFF00210E),
    error = Color(0xFFB93A0B),
    onError = Color.White,
    errorContainer = Color(0xFFFFDBCF),
    onErrorContainer = Color(0xFF3A0B00),
    background = Color(0xFFF8F9FC),
    onBackground = Color(0xFF181C22),
    surface = Color(0xFFF8F9FC),
    onSurface = Color(0xFF181C22),
    surfaceVariant = Color(0xFFDFE2EB),
    onSurfaceVariant = Color(0xFF43474E),
    surfaceTint = Color(0xFF1E3A5F),
    inverseSurface = Color(0xFF2D3137),
    inverseOnSurface = Color(0xFFEFF0F7),
    outline = Color(0xFF73777F),
    outlineVariant = Color(0xFFC3C6CF),
    surfaceBright = Color(0xFFF8F9FC),
    surfaceDim = Color(0xFFD8DAE0),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF2F3F8),
    surfaceContainer = Color(0xFFECEEF3),
    surfaceContainerHigh = Color(0xFFE6E8ED),
    surfaceContainerHighest = Color(0xFFE0E2E8),
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFFA8C8FF),
    onPrimary = Color(0xFF06305F),
    primaryContainer = Color(0xFF234876),
    onPrimaryContainer = Color(0xFFD5E3FF),
    inversePrimary = Color(0xFF1E3A5F),
    secondary = Color(0xFFF5BF48),
    onSecondary = Color(0xFF412D00),
    secondaryContainer = Color(0xFF5D4200),
    onSecondaryContainer = Color(0xFFFFDF9E),
    tertiary = Color(0xFF96D5A6),
    onTertiary = Color(0xFF00391B),
    tertiaryContainer = Color(0xFF14512F),
    onTertiaryContainer = Color(0xFFB2F1C1),
    error = Color(0xFFFFB59C),
    onError = Color(0xFF5C1900),
    errorContainer = Color(0xFF832700),
    onErrorContainer = Color(0xFFFFDBCF),
    background = Color(0xFF111318),
    onBackground = Color(0xFFE2E2E9),
    surface = Color(0xFF111318),
    onSurface = Color(0xFFE2E2E9),
    surfaceVariant = Color(0xFF43474E),
    onSurfaceVariant = Color(0xFFC3C6CF),
    surfaceTint = Color(0xFFA8C8FF),
    inverseSurface = Color(0xFFE2E2E9),
    inverseOnSurface = Color(0xFF2E3036),
    outline = Color(0xFF8D9199),
    outlineVariant = Color(0xFF43474E),
    surfaceBright = Color(0xFF37393E),
    surfaceDim = Color(0xFF111318),
    surfaceContainerLowest = Color(0xFF0C0E13),
    surfaceContainerLow = Color(0xFF191C20),
    surfaceContainer = Color(0xFF1D2024),
    surfaceContainerHigh = Color(0xFF282A2F),
    surfaceContainerHighest = Color(0xFF33353A),
)

private fun brandExtended(dark: Boolean) = ExtendedColors(
    hero = if (dark) Color(0xFF1A2A44) else Brand.Navy,
    onHero = Color.White,
    onHeroMuted = Brand.OnNavyMuted,
    heroTrack = Brand.NavyLine,
    heroAccent = Brand.Amber,
    heroSoft = Brand.NavySoft,
    accent = Brand.Amber,
    onAccent = Color(0xFF261A00),
    good = if (dark) Color(0xFF7DD99A) else Color(0xFF15803D),
    goodContainer = if (dark) Color(0xFF173B25) else Color(0xFFE3F3E8),
    onGoodContainer = if (dark) Color(0xFFB2F1C1) else Color(0xFF0E4F27),
    warn = if (dark) Color(0xFFF5BF48) else Color(0xFF8A5A00),
    warnContainer = if (dark) Color(0xFF3F2E00) else Color(0xFFFFF1C9),
    onWarnContainer = if (dark) Color(0xFFFFDF9E) else Color(0xFF4A3300),
    outage = if (dark) Color(0xFFA8370E) else Color(0xFFB93A0B),
    onOutage = Color.White,
    onOutageMuted = Color(0xFFFFE4D6),
    chartHighlight = Color(0xFFE46A2E),
    panel = Brand.Panel,
)

/** With wallpaper colours on, the hero cards follow the dynamic primary colour instead of brand navy. */
private fun dynamicExtended(scheme: ColorScheme, dark: Boolean): ExtendedColors {
    val base = brandExtended(dark)
    val hero = if (dark) scheme.primaryContainer else scheme.primary
    val onHero = if (dark) scheme.onPrimaryContainer else scheme.onPrimary
    return base.copy(
        hero = hero,
        onHero = onHero,
        onHeroMuted = onHero.copy(alpha = 0.78f),
        heroTrack = onHero.copy(alpha = 0.22f),
        heroAccent = if (dark) scheme.primary else scheme.inversePrimary,
        heroSoft = onHero.copy(alpha = 0.14f),
    )
}

private val LocalExtended = staticCompositionLocalOf { brandExtended(false) }

/** Shortcut for the app's extra colour roles: `AppTheme.colors.hero`. */
object AppTheme {
    val colors: ExtendedColors
        @Composable @ReadOnlyComposable get() = LocalExtended.current
}

/** Tabular figures so numbers don't jump while timers tick. */
val NumberStyle = TextStyle(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum")

private val AppTypography = Typography().run {
    copy(
        displaySmall = displaySmall.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
        headlineLarge = headlineLarge.copy(fontWeight = FontWeight.Bold),
        headlineMedium = headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp),
        headlineSmall = headlineSmall.copy(fontWeight = FontWeight.SemiBold),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.SemiBold),
        titleSmall = titleSmall.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = labelLarge.copy(fontWeight = FontWeight.SemiBold),
    )
}

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

object ThemeMode {
    const val SYSTEM = 0
    const val LIGHT = 1
    const val DARK = 2
}

@Composable
fun PowerBackupTheme(
    themeMode: Int = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        else -> isSystemInDarkTheme()
    }
    val context = LocalContext.current
    val useDynamic = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val scheme = when {
        useDynamic && dark -> dynamicDarkColorScheme(context)
        useDynamic -> dynamicLightColorScheme(context)
        dark -> DarkScheme
        else -> LightScheme
    }
    val extended = if (useDynamic) dynamicExtended(scheme, dark) else brandExtended(dark)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }

    CompositionLocalProvider(LocalExtended provides extended) {
        MaterialTheme(colorScheme = scheme, typography = AppTypography, shapes = AppShapes, content = content)
    }
}
