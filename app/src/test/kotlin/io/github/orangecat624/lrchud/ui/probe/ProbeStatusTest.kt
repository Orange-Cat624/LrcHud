// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.probe

import android.media.session.PlaybackState
import io.github.orangecat624.lrchud.media.MediaSessionProbeState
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

}
