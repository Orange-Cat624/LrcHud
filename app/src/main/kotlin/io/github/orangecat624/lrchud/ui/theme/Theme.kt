// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF6B4CA4),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEADDFF),
    onPrimaryContainer = Color(0xFF28163F),
    secondary = Color(0xFFB46124),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFE0C7),
    onSecondaryContainer = Color(0xFF3F1E06),
    tertiary = Color(0xFF7C5989),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF3DDF8),
    onTertiaryContainer = Color(0xFF2E1637),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFFCF8FF),
    onBackground = Color(0xFF1D1824),
    surface = Color(0xFFFCF8FF),
    onSurface = Color(0xFF1D1824),
    surfaceVariant = Color(0xFFEAE0F1),
    onSurfaceVariant = Color(0xFF4C4356),
    outline = Color(0xFF7E7289),
    outlineVariant = Color(0xFFD0C3DC),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFF332D3B),
    inverseOnSurface = Color(0xFFF6EDF7),
    inversePrimary = Color(0xFFD9B9FF),
    surfaceDim = Color(0xFFDDD6E4),
    surfaceBright = Color(0xFFFCF8FF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF6F0FA),
    surfaceContainer = Color(0xFFF1EAF6),
    surfaceContainerHigh = Color(0xFFEBE4F1),
    surfaceContainerHighest = Color(0xFFE5DEEB),
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFD4B7FF),
    onPrimary = Color(0xFF3B1E64),
    primaryContainer = Color(0xFF54367D),
    onPrimaryContainer = Color(0xFFEDDDFF),
    secondary = Color(0xFFF0B27D),
    onSecondary = Color(0xFF4A2A10),
    secondaryContainer = Color(0xFF613F23),
    onSecondaryContainer = Color(0xFFFFDCC2),
    tertiary = Color(0xFFE9B3CF),
    onTertiary = Color(0xFF452633),
    tertiaryContainer = Color(0xFF5E3C4A),
    onTertiaryContainer = Color(0xFFFFD8E7),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF161219),
    onBackground = Color(0xFFEAE1F0),
    surface = Color(0xFF161219),
    onSurface = Color(0xFFEAE1F0),
    surfaceVariant = Color(0xFF4C4356),
    onSurfaceVariant = Color(0xFFD0C3DC),
    outline = Color(0xFF998CA5),
    outlineVariant = Color(0xFF4C4356),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFFEAE1F0),
    inverseOnSurface = Color(0xFF332D3B),
    inversePrimary = Color(0xFF6B4CA4),
    surfaceDim = Color(0xFF161219),
    surfaceBright = Color(0xFF3C3644),
    surfaceContainerLowest = Color(0xFF110D14),
    surfaceContainerLow = Color(0xFF1F1A26),
    surfaceContainer = Color(0xFF231E2A),
    surfaceContainerHigh = Color(0xFF2D2735),
    surfaceContainerHighest = Color(0xFF383140),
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
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        shapes = LrcHudShapes,
        content = content,
    )
}
