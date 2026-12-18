// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.theme

import android.app.Activity
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import kotlinx.coroutines.delay
import java.time.LocalTime

/**
 * Colors that are specific to LrcHud's editorial visual language rather than
 * generic Material roles. The main screen uses these directly; other screens
 * continue to consume the Material scheme below.
 */
@Immutable
data class LrcHudPalette(
    val isDark: Boolean,
    val background: Color,
    val text: Color,
    val headline: Color,
    val muted: Color,
    val faint: Color,
    val line: Color,
    val accent: Color,
    val accentStrong: Color,
    val buttonBackground: Color,
    val buttonContent: Color,
    val navBackground: Color,
    val active: Color,
    val switchOn: Color,
    val switchKnob: Color,
    val themeButtonBackground: Color,
    val themeBorder: Color,
    val surface: Color,
    val error: Color,
    /** The colour-only backdrop used by the automatic, time-of-day theme. */
    val timeBackdrop: TimeBackdrop? = null,
)

private val DarkPalette = LrcHudPalette(
    isDark = true,
    background = Color(0xFF120E1A),
    text = Color(0xFFF4EEF8),
    headline = Color(0xFFFDF8FF),
    muted = Color(0xFFB9A8C6),
    faint = Color(0xFF8E7D9B),
    line = Color(0x29DAC1F3),
    accent = Color(0xFFE9AD79),
    accentStrong = Color(0xFFF0B17C),
    buttonBackground = Color(0xFFEFB17D),
    buttonContent = Color(0xFF211524),
    navBackground = Color(0xFF100C17),
    active = Color(0xFFF0B17C),
    switchOn = Color(0xFFEAB07D),
    switchKnob = Color(0xFF1B1122),
    themeButtonBackground = Color(0x0CFFFFFF),
    themeBorder = Color(0x1AFFFFFF),
    surface = Color(0xFF1A1323),
    error = Color(0xFFFFB4AB),
)

private val LightPalette = LrcHudPalette(
    isDark = false,
    background = Color(0xFFF3EDE3),
    text = Color(0xFF2B1C33),
    headline = Color(0xFF2A1932),
    muted = Color(0xFF74647C),
    faint = Color(0xFF9886A0),
    line = Color(0x293A2342),
    accent = Color(0xFFAA5B32),
    accentStrong = Color(0xFF9D5331),
    buttonBackground = Color(0xFF352342),
    buttonContent = Color(0xFFFBF5EB),
    navBackground = Color(0xFFF7F2E8),
    active = Color(0xFF9D5331),
    switchOn = Color(0xFF352342),
    switchKnob = Color(0xFFFBF4EA),
    themeButtonBackground = Color(0x0A392342),
    themeBorder = Color(0x29392342),
    surface = Color(0xFFFBF7EF),
    error = Color(0xFFBA1A1A),
)

val LocalLrcHudPalette = staticCompositionLocalOf { DarkPalette }

private fun autoPalette(band: TimeBand): LrcHudPalette {
    val base = if (band.isDark) DarkPalette else LightPalette
    return base.copy(
        isDark = band.isDark,
        background = band.middle,
        accent = band.accent,
        accentStrong = band.accentStrong,
        active = band.accentStrong,
        muted = if (band.isDark) Color(0xFFD3C5E5) else Color(0xFF5B485F),
        faint = if (band.isDark) Color(0xFFB6A4C8) else Color(0xFF705C79),
        timeBackdrop = TimeBackdrop(band.top, band.middle, band.bottom, band.glow),
    )
}

private fun autoColorScheme(band: TimeBand) =
    (if (band.isDark) DarkColorScheme else LightColorScheme).copy(
        background = band.middle,
        surface = band.middle,
    )

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF352342),
    onPrimary = Color(0xFFFBF5EB),
    primaryContainer = Color(0xFFE6DDEA),
    onPrimaryContainer = Color(0xFF2A1932),
    secondary = Color(0xFFAA5B32),
    onSecondary = Color(0xFFFFF8EF),
    secondaryContainer = Color(0xFFF6DDC7),
    onSecondaryContainer = Color(0xFF40210E),
    tertiary = Color(0xFF7C5989),
    onTertiary = Color(0xFFFFF8FF),
    tertiaryContainer = Color(0xFFF3DDF8),
    onTertiaryContainer = Color(0xFF2E1637),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF3EDE3),
    onBackground = Color(0xFF2B1C33),
    surface = Color(0xFFF3EDE3),
    onSurface = Color(0xFF2B1C33),
    surfaceVariant = Color(0xFFE7DDE0),
    onSurfaceVariant = Color(0xFF6B5B74),
    outline = Color(0xFF8B7A91),
    outlineVariant = Color(0xFFD3C5CA),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFF332D3B),
    inverseOnSurface = Color(0xFFF7F0E8),
    inversePrimary = Color(0xFFD4B7FF),
    surfaceDim = Color(0xFFE3D9CC),
    surfaceBright = Color(0xFFFDF8F0),
    surfaceContainerLowest = Color(0xFFFFFCF6),
    surfaceContainerLow = Color(0xFFF8F2E9),
    surfaceContainer = Color(0xFFF2EBE0),
    surfaceContainerHigh = Color(0xFFECE2D6),
    surfaceContainerHighest = Color(0xFFE6DACD),
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFE9AD79),
    onPrimary = Color(0xFF221525),
    primaryContainer = Color(0xFF4A365B),
    onPrimaryContainer = Color(0xFFF2E4FF),
    secondary = Color(0xFFD1B4E7),
    onSecondary = Color(0xFF2A1839),
    secondaryContainer = Color(0xFF3E2F50),
    onSecondaryContainer = Color(0xFFEAD9F7),
    tertiary = Color(0xFFD9B6C8),
    onTertiary = Color(0xFF3F2433),
    tertiaryContainer = Color(0xFF5B3D4D),
    onTertiaryContainer = Color(0xFFFFD8E7),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF120E1A),
    onBackground = Color(0xFFF4EEF8),
    surface = Color(0xFF120E1A),
    onSurface = Color(0xFFF4EEF8),
    surfaceVariant = Color(0xFF2A2034),
    onSurfaceVariant = Color(0xFFC6B6D2),
    outline = Color(0xFF9683A3),
    outlineVariant = Color(0xFF493B57),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFFF4EEF8),
    inverseOnSurface = Color(0xFF2D2336),
    inversePrimary = Color(0xFFD9B4FF),
    surfaceDim = Color(0xFF120E1A),
    surfaceBright = Color(0xFF3B3046),
    surfaceContainerLowest = Color(0xFF0D0913),
    surfaceContainerLow = Color(0xFF1A1323),
    surfaceContainer = Color(0xFF201829),
    surfaceContainerHigh = Color(0xFF291F33),
    surfaceContainerHighest = Color(0xFF34283F),
)

private val LrcHudShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun LrcHudTheme(
    darkThemeOverride: Boolean? = null,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val settings = remember(context) { ThemeSettings.get(context) }
    val followTime = darkThemeOverride == null && settings.mode == ThemeMode.AUTO
    val minuteOfDay = rememberMinuteOfDay(followTime)
    val band = TimeOfDayTheme.bandAt(minuteOfDay)
    val darkTheme = darkThemeOverride ?: settings.mode.resolvesDark(minuteOfDay)
    val palette = when {
        followTime -> autoPalette(band)
        darkTheme -> DarkPalette
        else -> LightPalette
    }
    val colorScheme = when {
        followTime -> autoColorScheme(band)
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }
    SystemBarIcons(darkTheme)

    CompositionLocalProvider(LocalLrcHudPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = LrcHudShapes,
            content = content,
        )
    }
}

@Composable
private fun rememberMinuteOfDay(running: Boolean): Int {
    var minuteOfDay by remember {
        mutableIntStateOf(TimeOfDayTheme.minuteOfDay(LocalTime.now()))
    }
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        while (true) {
            val now = LocalTime.now()
            minuteOfDay = TimeOfDayTheme.minuteOfDay(now)
            val millisToNextMinute = 60_000L - (now.second * 1_000L + now.nano / 1_000_000L)
            delay(millisToNextMinute.coerceAtLeast(1L))
        }
    }
    return minuteOfDay
}

@Composable
private fun SystemBarIcons(darkTheme: Boolean) {
    val view = LocalView.current
    val context = LocalContext.current
    if (view.isInEditMode) return
    val activity = context.findActivity()
    if (activity is ComponentActivity) {
        DisposableEffect(activity, darkTheme) {
            val transparent = android.graphics.Color.TRANSPARENT
            val style = if (darkTheme) {
                SystemBarStyle.dark(transparent)
            } else {
                SystemBarStyle.light(transparent, transparent)
            }
            activity.enableEdgeToEdge(
                statusBarStyle = style,
                navigationBarStyle = style,
            )
            onDispose {}
        }
    }
    SideEffect {
        if (activity == null) return@SideEffect
        val controller = WindowCompat.getInsetsController(activity.window, view)
        controller.isAppearanceLightStatusBars = !darkTheme
        controller.isAppearanceLightNavigationBars = !darkTheme
    }
}

private tailrec fun android.content.Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
