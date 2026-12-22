// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.works

import android.content.Context
import android.content.Intent
import io.github.orangecat624.lrchud.overlay.OverlayService

/**
 * Decides whether a MainActivity lifecycle event ends the current follow session.
 *
 * Following belongs to one foreground app session. A fresh task launch (for
 * example after force-stop) starts without a follow, while recreation for a
 * configuration change, background process death, or a collected task keeps it.
 */
internal object ActiveFollowSessionPolicy {
    fun shouldClearOnCreate(hasSavedInstanceState: Boolean): Boolean = !hasSavedInstanceState

    fun shouldClearOnDestroy(isFinishing: Boolean): Boolean = isFinishing
}

/** Ends both halves of following: the persisted target and its optional overlay service. */
internal object ActiveFollowSession {
    fun clear(context: Context) {
        val application = context.applicationContext
        val hadActiveWork = WorkLibraryStore.activeWorkId(application) != null
        WorkLibraryStore.clearActiveWork(application)
        if (hadActiveWork) {
            application.stopService(Intent(application, OverlayService::class.java))
        }
    }
}
