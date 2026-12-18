// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.theme

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeModeTest {

    @Test
    fun autoUsesTimeOfDayBands() {
        assertTrue(ThemeMode.AUTO.resolvesDark(minuteOfDay = 2 * 60))
        assertFalse(ThemeMode.AUTO.resolvesDark(minuteOfDay = 7 * 60))
        assertTrue(ThemeMode.AUTO.resolvesDark(minuteOfDay = 21 * 60))
    }

    @Test
    fun lightOverridesTheAutomaticNightBand() {
        assertFalse(ThemeMode.LIGHT.resolvesDark(minuteOfDay = 2 * 60))
    }

    @Test
    fun darkOverridesTheAutomaticDayBand() {
        assertTrue(ThemeMode.DARK.resolvesDark(minuteOfDay = 12 * 60))
    }
}
