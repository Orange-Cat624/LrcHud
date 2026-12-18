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
    private const val KEY_FONT_FAMILY = "font_family"
    private const val KEY_TEXT_COLOR = "text_color"
    private const val KEY_TEXT_ALPHA = "text_alpha"
    private const val KEY_BACKGROUND_ALPHA = "background_alpha"
    private const val KEY_BACKDROP_STYLE = "backdrop_style"
    private const val KEY_BORDER_WIDTH_DP = "border_width_dp"
    private const val KEY_PANEL_WIDTH_FRACTION = "panel_width_fraction"
    private const val KEY_PANEL_HEIGHT_FRACTION = "panel_height_fraction"
    private const val KEY_CLICK_THROUGH = "click_through"
    private const val KEY_POSITION_X = "position_x"
    private const val KEY_POSITION_Y = "position_y"

    const val DEFAULT_FONT_SIZE_SP = 18f
    const val MIN_FONT_SIZE_SP = 14f
    const val MAX_FONT_SIZE_SP = 30f
    const val MIN_AUTO_FONT_SIZE_SP = 8f

    const val DEFAULT_FONT_FAMILY = "sans-serif"
    val FONT_FAMILIES: List<String> = OverlayFonts.all.map { it.id }

    val DEFAULT_TEXT_COLOR: Int = SubtitleColors.default.argb
    const val DEFAULT_TEXT_ALPHA = 1f
    const val MIN_TEXT_ALPHA = 0.35f
    const val MAX_TEXT_ALPHA = 1f

    const val DEFAULT_BACKGROUND_ALPHA = 0.90f
    const val MIN_BACKGROUND_ALPHA = 0.88f
    const val MAX_BACKGROUND_ALPHA = 0.97f

    const val DEFAULT_BORDER_WIDTH_DP = 1f
    const val MIN_BORDER_WIDTH_DP = 0f
    const val MAX_BORDER_WIDTH_DP = 4f

    const val DEFAULT_PANEL_WIDTH_FRACTION = 0.92f
    const val DEFAULT_PANEL_HEIGHT_FRACTION = 0.30f
    const val MIN_PANEL_WIDTH_FRACTION = 0.50f
    const val MAX_PANEL_WIDTH_FRACTION = 0.98f
    const val MIN_PANEL_HEIGHT_FRACTION = 0.16f
    const val MAX_PANEL_HEIGHT_FRACTION = 0.70f

    fun fontSizeSp(context: Context): Float =
        preferences(context)
            .getFloat(KEY_FONT_SIZE_SP, DEFAULT_FONT_SIZE_SP)
            .coerceIn(MIN_FONT_SIZE_SP, MAX_FONT_SIZE_SP)

    fun setFontSizeSp(context: Context, value: Float) {
        preferences(context).edit()
            .putFloat(KEY_FONT_SIZE_SP, value.coerceIn(MIN_FONT_SIZE_SP, MAX_FONT_SIZE_SP))
            .apply()
    }

    fun fontFamily(context: Context): String {
        val family = preferences(context).getString(KEY_FONT_FAMILY, DEFAULT_FONT_FAMILY)
        return if (family in FONT_FAMILIES) family ?: DEFAULT_FONT_FAMILY else DEFAULT_FONT_FAMILY
    }

    fun setFontFamily(context: Context, family: String) {
        val safeFamily = if (family in FONT_FAMILIES) family else DEFAULT_FONT_FAMILY
        preferences(context).edit().putString(KEY_FONT_FAMILY, safeFamily).apply()
    }

    fun textColor(context: Context): Int =
        preferences(context).getInt(KEY_TEXT_COLOR, DEFAULT_TEXT_COLOR)

    fun setTextColor(context: Context, color: Int) {
        preferences(context).edit().putInt(KEY_TEXT_COLOR, color).apply()
    }

    fun backdropStyle(context: Context): String {
        val id = preferences(context).getString(KEY_BACKDROP_STYLE, OverlayGlassStyles.DEFAULT_ID)
        return if (OverlayGlassStyles.isValid(id)) id ?: OverlayGlassStyles.DEFAULT_ID
        else OverlayGlassStyles.DEFAULT_ID
    }

    fun setBackdropStyle(context: Context, id: String) {
        val safeId = if (OverlayGlassStyles.isValid(id)) id else OverlayGlassStyles.DEFAULT_ID
        preferences(context).edit().putString(KEY_BACKDROP_STYLE, safeId).apply()
    }

    fun textAlpha(context: Context): Float =
        preferences(context)
            .getFloat(KEY_TEXT_ALPHA, DEFAULT_TEXT_ALPHA)
            .coerceIn(MIN_TEXT_ALPHA, MAX_TEXT_ALPHA)

    fun setTextAlpha(context: Context, value: Float) {
        preferences(context).edit()
            .putFloat(KEY_TEXT_ALPHA, value.coerceIn(MIN_TEXT_ALPHA, MAX_TEXT_ALPHA))
            .apply()
    }

    fun backgroundAlpha(context: Context): Float =
        preferences(context)
            .getFloat(KEY_BACKGROUND_ALPHA, DEFAULT_BACKGROUND_ALPHA)
            .coerceIn(MIN_BACKGROUND_ALPHA, MAX_BACKGROUND_ALPHA)

    fun setBackgroundAlpha(context: Context, value: Float) {
        preferences(context).edit()
            .putFloat(KEY_BACKGROUND_ALPHA, value.coerceIn(MIN_BACKGROUND_ALPHA, MAX_BACKGROUND_ALPHA))
            .apply()
    }

    fun borderWidthDp(context: Context): Float =
        preferences(context)
            .getFloat(KEY_BORDER_WIDTH_DP, DEFAULT_BORDER_WIDTH_DP)
            .coerceIn(MIN_BORDER_WIDTH_DP, MAX_BORDER_WIDTH_DP)

    fun setBorderWidthDp(context: Context, value: Float) {
        preferences(context).edit()
            .putFloat(KEY_BORDER_WIDTH_DP, value.coerceIn(MIN_BORDER_WIDTH_DP, MAX_BORDER_WIDTH_DP))
            .apply()
    }

    fun panelWidthFraction(context: Context): Float =
        preferences(context)
            .getFloat(KEY_PANEL_WIDTH_FRACTION, DEFAULT_PANEL_WIDTH_FRACTION)
            .coerceIn(MIN_PANEL_WIDTH_FRACTION, MAX_PANEL_WIDTH_FRACTION)

    fun setPanelWidthFraction(context: Context, value: Float) {
        preferences(context).edit()
            .putFloat(KEY_PANEL_WIDTH_FRACTION, value.coerceIn(MIN_PANEL_WIDTH_FRACTION, MAX_PANEL_WIDTH_FRACTION))
            .apply()
    }

    fun panelHeightFraction(context: Context): Float =
        preferences(context)
            .getFloat(KEY_PANEL_HEIGHT_FRACTION, DEFAULT_PANEL_HEIGHT_FRACTION)
            .coerceIn(MIN_PANEL_HEIGHT_FRACTION, MAX_PANEL_HEIGHT_FRACTION)

    fun setPanelHeightFraction(context: Context, value: Float) {
        preferences(context).edit()
            .putFloat(KEY_PANEL_HEIGHT_FRACTION, value.coerceIn(MIN_PANEL_HEIGHT_FRACTION, MAX_PANEL_HEIGHT_FRACTION))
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

    fun clearPosition(context: Context) {
        preferences(context).edit()
            .remove(KEY_POSITION_X)
            .remove(KEY_POSITION_Y)
            .apply()
    }

    fun clearPanelSize(context: Context) {
        preferences(context).edit()
            .remove(KEY_PANEL_WIDTH_FRACTION)
            .remove(KEY_PANEL_HEIGHT_FRACTION)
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
