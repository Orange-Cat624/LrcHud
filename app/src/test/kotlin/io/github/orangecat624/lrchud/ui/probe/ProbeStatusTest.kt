// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.probe

import android.media.session.PlaybackState
import io.github.orangecat624.lrchud.media.MediaSessionProbeState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProbeStatusTest {
    private fun readableSession(state: Int? = PlaybackState.STATE_PAUSED) = MediaSessionProbeState(
        notificationAccessGranted = true,
        hasDlsiteSession = true,
        playbackState = state,
        rawPositionMs = 15_575L,
        sampledElapsedMs = 9_000_000L,
        lastPositionUpdateElapsedMs = 1_000L,
    )

    @Test
    fun bothPlayingAndPausedSessionsPassWhenStateAndPositionAreReadable() {
        assertTrue(isProbeSuccessful(readableSession(PlaybackState.STATE_PLAYING)))
        assertTrue(isProbeSuccessful(readableSession(PlaybackState.STATE_PAUSED)))
    }

    @Test
    fun missingAccessSessionOrPlaybackStateDoesNotPass() {
        assertFalse(isProbeSuccessful(MediaSessionProbeState()))
        assertFalse(isProbeSuccessful(readableSession().copy(notificationAccessGranted = false)))
        assertFalse(isProbeSuccessful(readableSession().copy(hasDlsiteSession = false)))
        assertFalse(isProbeSuccessful(readableSession().copy(playbackState = null)))
        assertFalse(isProbeSuccessful(readableSession(PlaybackState.STATE_NONE)))
        assertFalse(isProbeSuccessful(readableSession().copy(error = "读取失败")))
    }

    @Test
    fun updateAgeUsesReadableUnitsForTheLivePositionOnly() {
        // The UI uses a stable paused label for STATE_PAUSED; formatUpdateAge is
        // only for a live update age.
        assertEquals("0 ms", formatUpdateAge(0L))
        assertEquals("950 ms", formatUpdateAge(950L))
        assertEquals("1 秒", formatUpdateAge(1_000L))
        assertEquals("1 分 5 秒", formatUpdateAge(65_000L))
        assertEquals("2 小时 1 分", formatUpdateAge(7_290_000L))
    }
}
