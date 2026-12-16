// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.media

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler

/**
 * Snapshot of the latest PlaybackState reported by DLsite Sound.
 * Timestamps use SystemClock.elapsedRealtime().
 */
data class DlsitePlaybackSnapshot(
    val state: Int,
    val positionMs: Long,
    val lastPositionUpdateElapsedMs: Long,
    val speed: Float,
    val durationMs: Long?,
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
)

/**
 * Tracks DLsite Sound through active-session and MediaController callbacks.
 *
 * Call [refresh] periodically as a safety net for devices that drop or delay
 * session callbacks. All callbacks are delivered on the supplied [Handler].
 */
class DlsiteSessionTracker(
    context: Context,
    private val handler: Handler,
    private val onSnapshot: (DlsitePlaybackSnapshot?) -> Unit,
) {
    private val appContext = context.applicationContext
    private val listenerComponent = ComponentName(appContext, LrcNotificationListener::class.java)
    private var mediaSessionManager: MediaSessionManager? = null
    private var currentController: MediaController? = null
    private var wanted = false
    private var activeSessionsListenerRegistered = false

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            publish()
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            publish()
        }

        override fun onSessionDestroyed() {
            refresh()
        }
    }

    private val activeSessionsListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            if (wanted) {
                attachBestController(controllers.orEmpty())
            }
        }

    fun start() {
        if (wanted) return
        wanted = true
        refresh()
    }

    /**
     * Re-reads the active sessions and current PlaybackState. This corrects any
     * position drift and picks up sessions that appeared between callbacks.
     */
    fun refresh() {
        if (!wanted) return

        if (!hasNotificationAccess(appContext)) {
            removeActiveSessionsListener()
            detachController()
            onSnapshot(null)
            return
        }

        val manager = appContext.getSystemService(MediaSessionManager::class.java)
        if (manager == null) {
            detachController()
            onSnapshot(null)
            return
        }
        mediaSessionManager = manager

        if (!activeSessionsListenerRegistered) {
            try {
                manager.addOnActiveSessionsChangedListener(
                    activeSessionsListener,
                    listenerComponent,
                    handler,
                )
                activeSessionsListenerRegistered = true
            } catch (_: SecurityException) {
                detachController()
                onSnapshot(null)
                return
            } catch (_: RuntimeException) {
                detachController()
                onSnapshot(null)
                return
            }
        }

        val controllers = try {
            manager.getActiveSessions(listenerComponent)
        } catch (_: SecurityException) {
            removeActiveSessionsListener()
            detachController()
            onSnapshot(null)
            return
        } catch (_: RuntimeException) {
            return
        }
        attachBestController(controllers)
    }

    fun stop() {
        wanted = false
        removeActiveSessionsListener()
        detachController()
        mediaSessionManager = null
        onSnapshot(null)
    }

    private fun removeActiveSessionsListener() {
        if (!activeSessionsListenerRegistered) return
        runCatching {
            mediaSessionManager?.removeOnActiveSessionsChangedListener(activeSessionsListener)
        }
        activeSessionsListenerRegistered = false
    }

    private fun attachBestController(controllers: List<MediaController>) {
        val selected = controllers
            .filter { it.packageName == DLSITE_SOUND_PACKAGE }
            .maxByOrNull { dlsiteSessionPriority(it.playbackState?.state) }

        if (selected == null) {
            detachController()
            onSnapshot(null)
            return
        }

        val old = currentController
        if (old == null || old.sessionToken != selected.sessionToken) {
            old?.unregisterCallback(controllerCallback)
            currentController = selected
            selected.registerCallback(controllerCallback, handler)
        }
        publish()
    }

    private fun detachController() {
        currentController?.unregisterCallback(controllerCallback)
        currentController = null
    }

    private fun publish() {
        val controller = currentController
        if (controller == null) {
            onSnapshot(null)
            return
        }

        val state = controller.playbackState
        if (state == null) {
            onSnapshot(null)
            return
        }

        val metadata = controller.metadata
        val duration = metadata
            ?.getLong(MediaMetadata.METADATA_KEY_DURATION)
            ?.takeIf { it > 0L }
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
        val album = metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
        onSnapshot(
            DlsitePlaybackSnapshot(
                state = state.state,
                positionMs = state.position,
                lastPositionUpdateElapsedMs = state.lastPositionUpdateTime,
                speed = state.playbackSpeed,
                durationMs = duration,
                title = title,
                artist = artist,
                album = album,
            ),
        )
    }
}
