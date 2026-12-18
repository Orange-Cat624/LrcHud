// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.probe

import android.media.session.PlaybackState
import io.github.orangecat624.lrchud.media.MediaSessionProbeState

/**
 * The connection test is complete once both permissions and a readable
 * DLsite Sound playback state are available. Paused playback is a valid
 * result: the point is to prove that state and position can be read, not that
 * audio is currently running.
 */
internal fun isProbeSuccessful(state: MediaSessionProbeState): Boolean =
    state.notificationAccessGranted &&
        state.error == null &&
        state.hasDlsiteSession &&
        state.playbackState != null &&
        state.playbackState != PlaybackState.STATE_NONE
