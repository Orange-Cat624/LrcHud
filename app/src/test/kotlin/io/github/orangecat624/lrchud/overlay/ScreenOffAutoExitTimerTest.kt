// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.overlay

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenOffAutoExitTimerTest {
    private val timeoutMs = 25 * 60 * 1000L

    @Test
    fun exitsAfterTwentyFiveMinutesOfContinuousScreenOff() {
        val timer = ScreenOffAutoExitTimer(timeoutMs)
        timer.onScreenOff(1_000L)

        assertFalse(timer.shouldExitWhileScreenOff(1_000L + timeoutMs - 1))
        assertTrue(timer.shouldExitWhileScreenOff(1_000L + timeoutMs))
    }

    @Test
    fun screenOnReportsExpiryWhenTimeoutElapsed() {
        val timer = ScreenOffAutoExitTimer(timeoutMs)
        timer.onScreenOff(5_000L)

        assertTrue(timer.onScreenOn(5_000L + timeoutMs + 1))
    }

    @Test
    fun turningScreenOnBeforeTimeoutResetsTheInterval() {
        val timer = ScreenOffAutoExitTimer(timeoutMs)
        timer.onScreenOff(0L)

        assertFalse(timer.onScreenOn(timeoutMs - 1))
        assertFalse(timer.shouldExitWhileScreenOff(timeoutMs))

        timer.onScreenOff(1_000_000L)
        assertFalse(timer.shouldExitWhileScreenOff(1_000_000L + timeoutMs - 1))
        assertTrue(timer.shouldExitWhileScreenOff(1_000_000L + timeoutMs))
    }

    @Test
    fun repeatedScreenOffBroadcastsKeepTheFirstStartTime() {
        val timer = ScreenOffAutoExitTimer(timeoutMs)
        timer.onScreenOff(1_000L)
        timer.onScreenOff(10_000L)

        assertTrue(timer.shouldExitWhileScreenOff(1_000L + timeoutMs))
    }

    @Test
    fun timerDoesNothingBeforeScreenGoesOff() {
        val timer = ScreenOffAutoExitTimer(timeoutMs)

        assertFalse(timer.shouldExitWhileScreenOff(999_999_999L))
        assertFalse(timer.onScreenOn(999_999_999L))
    }

    @Test
    fun resetClearsTheCurrentInterval() {
        val timer = ScreenOffAutoExitTimer(timeoutMs)
        timer.onScreenOff(0L)
        timer.reset()

        assertFalse(timer.shouldExitWhileScreenOff(Long.MAX_VALUE))
    }
}
