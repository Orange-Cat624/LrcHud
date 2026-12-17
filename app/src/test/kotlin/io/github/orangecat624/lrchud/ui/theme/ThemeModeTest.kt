// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.theme

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeModeTest {

    @Test
    fun autoFollowsSystemLightAndDark() {
        assertFalse(ThemeMode.AUTO.resolvesDark(systemDark = false))
        assertTrue(ThemeMode.AUTO.resolvesDark(systemDark = true))
    }

    @Test
    fun lightOverridesASystemDarkTheme() {
        assertFalse(ThemeMode.LIGHT.resolvesDark(systemDark = true))
    }

    @Test
    fun darkOverridesASystemLightTheme() {
        assertTrue(ThemeMode.DARK.resolvesDark(systemDark = false))
    }
}
