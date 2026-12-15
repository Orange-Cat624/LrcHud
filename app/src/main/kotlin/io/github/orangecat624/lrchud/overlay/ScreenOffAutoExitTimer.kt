// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.overlay

/**
 * Tracks how long the screen has been continuously off.
 *
 * The timer is deliberately free of Android dependencies so the 25-minute
 * auto-exit decision can be unit-tested without waiting for real time.
 */
class ScreenOffAutoExitTimer(private val timeoutMs: Long) {
    private var screenOffSinceMs: Long? = null

    /** Starts a screen-off interval; repeated calls keep the original start time. */
    fun onScreenOff(nowMs: Long) {
        if (screenOffSinceMs == null) {
            screenOffSinceMs = nowMs
        }
    }

    /**
     * Ends the screen-off interval.
     *
     * @return true when the interval reached [timeoutMs] and the service should
     * stop instead of resuming the overlay on the lock screen.
     */
    fun onScreenOn(nowMs: Long): Boolean {
        val startedAt = screenOffSinceMs ?: return false
        screenOffSinceMs = null
        return nowMs - startedAt >= timeoutMs
    }

    /** Used by a periodic wakeup check while the screen is still off. */
    fun shouldExitWhileScreenOff(nowMs: Long): Boolean {
        val startedAt = screenOffSinceMs ?: return false
        return nowMs - startedAt >= timeoutMs
    }

    fun reset() {
        screenOffSinceMs = null
    }
}
