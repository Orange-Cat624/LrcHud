// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import java.time.LocalTime

/**
 * The automatic appearance is a colour-only, seven-band take on the day.
 *
 * Each band owns a ready-to-use gradient, glow, and accent. The band is
 * chosen on every minute from the device's local wall clock. There is no
 * illustration or mascot involved: the colour wash is the whole theme.
 *
 * Times use the half-open ranges [startMinute, nextBand.startMinute). Band
 * boundaries (05:00, 08:00, ...) belong to the incoming band.
 */
enum class TimeBand(
    val label: String,
    val startMinute: Int,
    val isDark: Boolean,
    val top: Color,
    val middle: Color,
    val bottom: Color,
    val glow: Color,
    val accent: Color,
    val accentStrong: Color,
) {
    NIGHT(
        label = "凌晨",
        startMinute = 0,
        isDark = true,
        top = Color(0xFF10142F),
        middle = Color(0xFF1A1D3F),
        bottom = Color(0xFF242046),
        glow = Color(0xFF8D78CD),
        accent = Color(0xFFE9AD79),
        accentStrong = Color(0xFFF0B17C),
    ),
    DAWN(
        label = "清晨",
        startMinute = 5 * 60,
        isDark = false,
        top = Color(0xFFB8C4F0),
        middle = Color(0xFFE7D2E8),
        bottom = Color(0xFFFFE4C5),
        glow = Color(0xFFFFF2D8),
        accent = Color(0xFF80394F),
        accentStrong = Color(0xFF6E2C42),
    ),
    MORNING(
        label = "上午",
        startMinute = 8 * 60,
        isDark = false,
        top = Color(0xFFFFF3D4),
        middle = Color(0xFFFCE5BE),
        bottom = Color(0xFFDDEDE3),
        glow = Color(0xFFFFF9E4),
        accent = Color(0xFF995127),
        accentStrong = Color(0xFF884620),
    ),
    NOON(
        label = "正午",
        startMinute = 12 * 60,
        isDark = false,
        top = Color(0xFFFFEDCC),
        middle = Color(0xFFFAD8BE),
        bottom = Color(0xFFDBE8DD),
        glow = Color(0xFFFFF3D0),
        accent = Color(0xFF9A3F25),
        accentStrong = Color(0xFF83321E),
    ),
    AFTERNOON(
        label = "午后",
        startMinute = 13 * 60,
        isDark = false,
        top = Color(0xFFFCEBCB),
        middle = Color(0xFFF3D7C6),
        bottom = Color(0xFFDCD1EB),
        glow = Color(0xFFFFE5C5),
        accent = Color(0xFF8C3F5A),
        accentStrong = Color(0xFF79344D),
    ),
    DUSK(
        label = "傍晚",
        startMinute = 18 * 60,
        isDark = false,
        top = Color(0xFFF5C79F),
        middle = Color(0xFFEDB6A5),
        bottom = Color(0xFFD9BFDF),
        glow = Color(0xFFFFD6AC),
        accent = Color(0xFF82333E),
        accentStrong = Color(0xFF712935),
    ),
    NIGHTFALL(
        label = "夜晚",
        startMinute = 20 * 60,
        isDark = true,
        top = Color(0xFF3C2E65),
        middle = Color(0xFF29214B),
        bottom = Color(0xFF17152F),
        glow = Color(0xFFA38CD6),
        accent = Color(0xFFF0B17C),
        accentStrong = Color(0xFFFFD09A),
    ),
}

@Immutable
data class TimeBackdrop(
    val top: Color,
    val middle: Color,
    val bottom: Color,
    val glow: Color,
)

object TimeOfDayTheme {
    const val MINUTES_PER_DAY = 24 * 60

    /** Returns the band for a local minute of day; out-of-range inputs wrap around midnight. */
    fun bandAt(minuteOfDay: Int): TimeBand {
        val normalized = Math.floorMod(minuteOfDay, MINUTES_PER_DAY)
        return TimeBand.entries.last { normalized >= it.startMinute }
    }

    fun minuteOfDay(time: LocalTime): Int = time.hour * 60 + time.minute
}
