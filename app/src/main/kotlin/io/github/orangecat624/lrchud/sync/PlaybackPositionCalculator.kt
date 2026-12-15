// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.sync

/**
 * Extrapolates the current playback position from a PlaybackState snapshot.
 *
 * All timestamps use SystemClock.elapsedRealtime(). The service calls this on
 * every overlay tick, so the displayed subtitle can change between the media
 * session's own state updates without polling the session itself.
 */
object PlaybackPositionCalculator {
    fun extrapolatedPositionMs(
        isPlaying: Boolean,
        basePositionMs: Long,
        lastPositionUpdateElapsedMs: Long,
        speed: Float,
        nowElapsedMs: Long,
        durationMs: Long? = null,
    ): Long {
        val base = basePositionMs.coerceAtLeast(0L)
        val elapsed = (nowElapsedMs - lastPositionUpdateElapsedMs).coerceAtLeast(0L)
        val advanced = if (isPlaying && speed > 0f) {
            base + (elapsed * speed).toLong()
        } else {
            base
        }
        return if (durationMs != null) {
            advanced.coerceIn(0L, durationMs.coerceAtLeast(0L))
        } else {
            advanced
        }
    }
}
