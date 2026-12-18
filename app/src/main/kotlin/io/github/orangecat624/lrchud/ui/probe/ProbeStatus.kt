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

/** Short, readable age for a live playback position update. */
internal fun formatUpdateAge(elapsedMs: Long): String {
    val ms = elapsedMs.coerceAtLeast(0L)
    val totalSeconds = ms / 1_000L
    return when {
        ms < 1_000L -> "$ms ms"
        totalSeconds < 60L -> "$totalSeconds 秒"
        totalSeconds < 3_600L -> "${totalSeconds / 60L} 分 ${totalSeconds % 60L} 秒"
        else -> "${totalSeconds / 3_600L} 小时 ${(totalSeconds % 3_600L) / 60L} 分"
    }
}
