// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.overlay

import android.content.Context
import android.content.SharedPreferences

/**
 * Preferences shared by the preview screen and [OverlayService].
 */
object OverlaySettings {
    private const val PREFERENCES_NAME = "overlay_settings"
    private const val KEY_FONT_SIZE_SP = "font_size_sp"
    private const val KEY_CLICK_THROUGH = "click_through"
    private const val KEY_POSITION_X = "position_x"
    private const val KEY_POSITION_Y = "position_y"

    const val DEFAULT_FONT_SIZE_SP = 18f
    const val MIN_FONT_SIZE_SP = 14f
    const val MAX_FONT_SIZE_SP = 30f

    fun fontSizeSp(context: Context): Float =
        preferences(context)
            .getFloat(KEY_FONT_SIZE_SP, DEFAULT_FONT_SIZE_SP)
            .coerceIn(MIN_FONT_SIZE_SP, MAX_FONT_SIZE_SP)

    fun setFontSizeSp(context: Context, value: Float) {
        preferences(context).edit()
            .putFloat(KEY_FONT_SIZE_SP, value.coerceIn(MIN_FONT_SIZE_SP, MAX_FONT_SIZE_SP))
            .apply()
    }

    fun isClickThrough(context: Context): Boolean =
        preferences(context).getBoolean(KEY_CLICK_THROUGH, false)

    fun setClickThrough(context: Context, enabled: Boolean) {
        preferences(context).edit().putBoolean(KEY_CLICK_THROUGH, enabled).apply()
    }

    /** Returns the last dragged position as (x, y), or null if it has never been saved. */
    fun savedPosition(context: Context): Pair<Int, Int>? {
        val prefs = preferences(context)
        if (!prefs.contains(KEY_POSITION_X) || !prefs.contains(KEY_POSITION_Y)) return null
        return prefs.getInt(KEY_POSITION_X, 0) to prefs.getInt(KEY_POSITION_Y, 0)
    }

    fun savePosition(context: Context, x: Int, y: Int) {
        preferences(context).edit()
            .putInt(KEY_POSITION_X, x)
            .putInt(KEY_POSITION_Y, y)
            .apply()
    }

    fun registerListener(
        context: Context,
        listener: SharedPreferences.OnSharedPreferenceChangeListener,
    ) {
        preferences(context).registerOnSharedPreferenceChangeListener(listener)
    }

    fun unregisterListener(
        context: Context,
        listener: SharedPreferences.OnSharedPreferenceChangeListener,
    ) {
        preferences(context).unregisterOnSharedPreferenceChangeListener(listener)
    }

    private fun preferences(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
}
