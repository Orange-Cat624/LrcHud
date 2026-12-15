// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF00658B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC4E7FF),
    onPrimaryContainer = Color(0xFF001E2D),
    secondary = Color(0xFF4F616C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD2E5F1),
    onSecondaryContainer = Color(0xFF0B1D27),
    tertiary = Color(0xFF63597A),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE9DDFF),
    onTertiaryContainer = Color(0xFF1F1634),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF7F9FC),
    onBackground = Color(0xFF181C1F),
    surface = Color(0xFFF7F9FC),
    onSurface = Color(0xFF181C1F),
    surfaceVariant = Color(0xFFDCE3E8),
    onSurfaceVariant = Color(0xFF40484D),
    outline = Color(0xFF70787D),
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF84CFF7),
    onPrimary = Color(0xFF003549),
    primaryContainer = Color(0xFF004D6A),
    onPrimaryContainer = Color(0xFFC4E7FF),
    secondary = Color(0xFFB6CAD6),
    onSecondary = Color(0xFF1F323C),
    secondaryContainer = Color(0xFF364954),
    onSecondaryContainer = Color(0xFFD2E5F1),
    tertiary = Color(0xFFCEC0E5),
    onTertiary = Color(0xFF352B49),
    tertiaryContainer = Color(0xFF4B4261),
    onTertiaryContainer = Color(0xFFE9DDFF),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF101416),
    onBackground = Color(0xFFE0E3E6),
    surface = Color(0xFF101416),
    onSurface = Color(0xFFE0E3E6),
    surfaceVariant = Color(0xFF40484D),
    onSurfaceVariant = Color(0xFFBFC8CE),
    outline = Color(0xFF899298),
)

@Composable
fun LrcHudTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        content = content
    )
}
