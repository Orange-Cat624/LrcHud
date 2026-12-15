// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.sync

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackPositionCalculatorTest {

    @Test
    fun playingAdvancesByElapsedTime() {
        val position = PlaybackPositionCalculator.extrapolatedPositionMs(
            isPlaying = true,
            basePositionMs = 10_000L,
            lastPositionUpdateElapsedMs = 1_000L,
            speed = 1f,
            nowElapsedMs = 2_500L,
        )

        assertEquals(11_500L, position)
    }

    @Test
    fun pausedPositionDoesNotAdvance() {
        val position = PlaybackPositionCalculator.extrapolatedPositionMs(
            isPlaying = false,
            basePositionMs = 10_000L,
            lastPositionUpdateElapsedMs = 1_000L,
            speed = 1f,
            nowElapsedMs = 99_000L,
        )

        assertEquals(10_000L, position)
    }

    @Test
    fun playbackSpeedIsApplied() {
        val position = PlaybackPositionCalculator.extrapolatedPositionMs(
            isPlaying = true,
            basePositionMs = 10_000L,
            lastPositionUpdateElapsedMs = 1_000L,
            speed = 2f,
            nowElapsedMs = 2_500L,
        )

        assertEquals(13_000L, position)
    }

    @Test
    fun negativeElapsedTimeDoesNotRewind() {
        val position = PlaybackPositionCalculator.extrapolatedPositionMs(
            isPlaying = true,
            basePositionMs = 10_000L,
            lastPositionUpdateElapsedMs = 5_000L,
            speed = 1f,
            nowElapsedMs = 4_000L,
        )

        assertEquals(10_000L, position)
    }

    @Test
    fun positionIsClampedToDuration() {
        val position = PlaybackPositionCalculator.extrapolatedPositionMs(
            isPlaying = true,
            basePositionMs = 10_000L,
            lastPositionUpdateElapsedMs = 1_000L,
            speed = 1f,
            nowElapsedMs = 99_000L,
            durationMs = 12_000L,
        )

        assertEquals(12_000L, position)
    }

    @Test
    fun negativeBasePositionBecomesZero() {
        val position = PlaybackPositionCalculator.extrapolatedPositionMs(
            isPlaying = false,
            basePositionMs = -1L,
            lastPositionUpdateElapsedMs = 1_000L,
            speed = 0f,
            nowElapsedMs = 2_000L,
        )

        assertEquals(0L, position)
    }
}
