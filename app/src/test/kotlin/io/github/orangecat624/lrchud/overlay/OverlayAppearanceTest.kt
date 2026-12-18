// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.overlay

import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OverlayAppearanceTest {
    @Test
    fun paletteOffersSixteenUniqueOpaqueColorsInBalancedGroups() {
        assertEquals(8, SubtitleColors.warm.size)
        assertEquals(8, SubtitleColors.cool.size)
        assertEquals(16, SubtitleColors.all.size)
        assertEquals(16, SubtitleColors.all.map { it.argb }.toSet().size)
        assertEquals(16, SubtitleColors.all.map { it.name }.toSet().size)
        SubtitleColors.all.forEach { choice ->
            assertEquals("${choice.name} must be fully opaque", 0xFF, (choice.argb ushr 24) and 0xFF)
        }
    }

    @Test
    fun originalSavedColorsStillMatchANamedSwatch() {
        val originalSavedValues = listOf(
            0xFFFFFFFF.toInt(),
            0xFFFFF3DD.toInt(),
            0xFFD9C2FF.toInt(),
            0xFFBFA0F0.toInt(),
            0xFFFFB173.toInt(),
            0xFFFFD166.toInt(),
            0xFFFF9FB8.toInt(),
            0xFFA9D7FF.toInt(),
        )
        originalSavedValues.forEach { color ->
            assertNotNull(SubtitleColors.all.firstOrNull { it.argb == color })
        }
        assertEquals(SubtitleColors.default.argb, OverlaySettings.DEFAULT_TEXT_COLOR)
        assertEquals("暖白", SubtitleColors.default.name)
    }

    @Test
    fun allGlassStylesAreCompleteAndDistinct() {
        assertEquals(4, OverlayGlassStyles.all.size)
        assertEquals(
            OverlayGlassStyles.all.size,
            OverlayGlassStyles.all.map { it.id }.toSet().size,
        )
        assertEquals(OverlayGlassStyles.all.size, OverlayGlassStyles.all.map { it.label }.toSet().size)
        assertTrue(OverlayGlassStyles.isValid(OverlayGlassStyles.DEFAULT_ID))
        OverlayGlassStyles.all.forEach { style ->
            listOf(style.top, style.middle, style.bottom).forEach { color ->
                assertEquals("glass ground must be opaque before alpha is applied", 0xFF, (color ushr 24) and 0xFF)
            }
            assertTrue("ground should be darker than subtitle colors", luminance(style.middle) < 0.08)
            assertFalse(style.note.isBlank())
        }
    }

    @Test
    fun unknownSavedGlassStyleFallsBackToTwilight() {
        assertEquals(
            OverlayGlassStyles.DEFAULT_ID,
            OverlayGlassStyles.byId("not-a-real-style").id,
        )
    }

    @Test
    fun fontsIncludeOldSavedIdsPlusNewChoicesAndWenKai() {
        assertEquals(7, OverlayFonts.all.size)
        assertEquals(7, OverlayFonts.all.map { it.id }.toSet().size)
        assertEquals(OverlayFonts.all.map { it.id }, OverlaySettings.FONT_FAMILIES)
        listOf("sans-serif", "serif", "monospace", "sans-serif-light").forEach { oldId ->
            assertTrue("$oldId must stay readable from existing preferences", oldId in OverlaySettings.FONT_FAMILIES)
        }
        assertTrue(OverlayFonts.WENKAI_ID in OverlaySettings.FONT_FAMILIES)
        assertEquals(OverlaySettings.DEFAULT_FONT_FAMILY, OverlayFonts.byId("not-a-real-font").id)
    }

    @Test
    fun glassOpacityRangeKeepsTextLegibleButStillLetsSomeBackgroundThrough() {
        assertTrue(OverlaySettings.DEFAULT_BACKGROUND_ALPHA in
            OverlaySettings.MIN_BACKGROUND_ALPHA..OverlaySettings.MAX_BACKGROUND_ALPHA)
        assertTrue("the lowest frost should keep a real dark veil", OverlaySettings.MIN_BACKGROUND_ALPHA >= 0.88f)
        assertTrue("even the densest frost should stay a little translucent", OverlaySettings.MAX_BACKGROUND_ALPHA < 1f)
    }

    private fun luminance(color: Int): Double {
        fun channel(shift: Int): Double {
            val c = ((color ushr shift) and 0xFF) / 255.0
            return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }
}
