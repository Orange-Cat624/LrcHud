// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.tutorial

import android.content.Context
import android.content.SharedPreferences

object TutorialPreferences {
    private const val PREFERENCES_NAME = "app_preferences"
    private const val KEY_TUTORIAL_SEEN = "tutorial_seen_v1"

    fun hasSeenTutorial(context: Context): Boolean =
        preferences(context).getBoolean(KEY_TUTORIAL_SEEN, false)

    fun markTutorialSeen(context: Context) {
        preferences(context).edit().putBoolean(KEY_TUTORIAL_SEEN, true).apply()
    }

    private fun preferences(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
}
