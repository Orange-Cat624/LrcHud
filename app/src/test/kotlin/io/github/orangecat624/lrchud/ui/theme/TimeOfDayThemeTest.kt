// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.theme

import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeOfDayThemeTest {

    @Test
    fun everyBandStartsAtItsDocumentedBoundary() {
        assertEquals(TimeBand.NIGHT, TimeOfDayTheme.bandAt(0))
        assertEquals(TimeBand.DAWN, TimeOfDayTheme.bandAt(5 * 60))
        assertEquals(TimeBand.MORNING, TimeOfDayTheme.bandAt(8 * 60))
        assertEquals(TimeBand.NOON, TimeOfDayTheme.bandAt(12 * 60))
        assertEquals(TimeBand.AFTERNOON, TimeOfDayTheme.bandAt(13 * 60))
        assertEquals(TimeBand.DUSK, TimeOfDayTheme.bandAt(18 * 60))
        assertEquals(TimeBand.NIGHTFALL, TimeOfDayTheme.bandAt(20 * 60))
    }

    @Test
    fun minutesJustBeforeABoundaryStayInThePreviousBand() {
        assertEquals(TimeBand.NIGHT, TimeOfDayTheme.bandAt(4 * 60 + 59))
        assertEquals(TimeBand.DAWN, TimeOfDayTheme.bandAt(7 * 60 + 59))
        assertEquals(TimeBand.MORNING, TimeOfDayTheme.bandAt(11 * 60 + 59))
        assertEquals(TimeBand.NOON, TimeOfDayTheme.bandAt(12 * 60 + 59))
        assertEquals(TimeBand.AFTERNOON, TimeOfDayTheme.bandAt(17 * 60 + 59))
        assertEquals(TimeBand.DUSK, TimeOfDayTheme.bandAt(19 * 60 + 59))
        assertEquals(TimeBand.NIGHTFALL, TimeOfDayTheme.bandAt(23 * 60 + 59))
    }

    @Test
    fun nightBandsAreDarkAndDaytimeBandsAreLight() {
        assertTrue(TimeBand.NIGHT.isDark)
        assertTrue(TimeBand.NIGHTFALL.isDark)
        listOf(
            TimeBand.DAWN,
            TimeBand.MORNING,
            TimeBand.NOON,
            TimeBand.AFTERNOON,
            TimeBand.DUSK,
        ).forEach { assertFalse(it.isDark) }
    }

    @Test
    fun bandLookupWrapsAroundMidnight() {
        assertEquals(TimeBand.NIGHTFALL, TimeOfDayTheme.bandAt(-1))
        assertEquals(TimeBand.NIGHT, TimeOfDayTheme.bandAt(24 * 60))
        assertEquals(TimeBand.NIGHTFALL, TimeOfDayTheme.bandAt(24 * 60 - 1))
    }

    @Test
    fun localTimeBecomesAMinuteOfDay() {
        assertEquals(0, TimeOfDayTheme.minuteOfDay(LocalTime.MIDNIGHT))
        assertEquals(12 * 60 + 34, TimeOfDayTheme.minuteOfDay(LocalTime.of(12, 34)))
        assertEquals(23 * 60 + 59, TimeOfDayTheme.minuteOfDay(LocalTime.of(23, 59)))
    }
}
