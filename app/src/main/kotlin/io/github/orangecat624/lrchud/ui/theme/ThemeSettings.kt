// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.theme

import android.content.Context
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit

enum class ThemeMode(val label: String) {
    AUTO("自动"),
    LIGHT("白昼"),
    DARK("夜间");

    /** `minuteOfDay` is only consulted by [AUTO]; the manual choices always win. */
    fun resolvesDark(minuteOfDay: Int): Boolean = when (this) {
        AUTO -> TimeOfDayTheme.bandAt(minuteOfDay).isDark
        LIGHT -> false
        DARK -> true
    }
}

/**
 * App-wide appearance preference. The same instance is shared by all activities
 * in the process so the theme button and the appearance picker always agree.
 */
@Stable
class ThemeSettings private constructor(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )

    var mode by mutableStateOf(readMode())
        private set

    fun select(newMode: ThemeMode) {
        if (mode == newMode) return
        mode = newMode
        preferences.edit { putString(KEY_MODE, newMode.name) }
    }

    private fun readMode(): ThemeMode = when (preferences.getString(KEY_MODE, null)) {
        ThemeMode.LIGHT.name -> ThemeMode.LIGHT
        ThemeMode.DARK.name -> ThemeMode.DARK
        else -> ThemeMode.AUTO
    }

    companion object {
        private const val PREFERENCES_NAME = "appearance"
        private const val KEY_MODE = "theme_mode"

        @Volatile
        private var instance: ThemeSettings? = null

        fun get(context: Context): ThemeSettings {
            return instance ?: synchronized(this) {
                instance ?: ThemeSettings(context.applicationContext).also { instance = it }
            }
        }
    }
}
