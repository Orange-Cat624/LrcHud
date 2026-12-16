// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.media

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import androidx.core.app.NotificationManagerCompat

const val DLSITE_SOUND_PACKAGE: String = "jp.co.eisys.dlsitesound"

/**
 * A snapshot of the DLsite Sound media session, taken through the public
 * MediaSessionManager API. This is intentionally read-only.
 */
data class MediaSessionProbeState(
    val notificationAccessGranted: Boolean = false,
    val activeSessionCount: Int = 0,
    val dlsiteSessionCount: Int = 0,
    val hasDlsiteSession: Boolean = false,
    val playbackState: Int? = null,
    val rawPositionMs: Long? = null,
    val estimatedPositionMs: Long? = null,
    val durationMs: Long? = null,
    val speed: Float? = null,
    val actions: Long = 0L,
    val lastPositionUpdateElapsedMs: Long? = null,
    val sampledElapsedMs: Long = 0L,
    val error: String? = null,
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
)

fun hasNotificationAccess(context: Context): Boolean =
    NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

fun readMediaSessionProbe(context: Context): MediaSessionProbeState {
    val now = SystemClock.elapsedRealtime()
    if (!hasNotificationAccess(context)) {
        return MediaSessionProbeState(notificationAccessGranted = false, sampledElapsedMs = now)
    }

    val manager = context.getSystemService(MediaSessionManager::class.java)
        ?: return MediaSessionProbeState(
            notificationAccessGranted = true,
            sampledElapsedMs = now,
            error = "系统没有提供 MediaSessionManager",
        )
    val listener = ComponentName(context, LrcNotificationListener::class.java)

    val sessions: List<MediaController> = try {
        manager.getActiveSessions(listener)
    } catch (e: SecurityException) {
        return MediaSessionProbeState(
            notificationAccessGranted = true,
            sampledElapsedMs = now,
            error = "系统拒绝了媒体会话读取权限",
        )
    } catch (e: RuntimeException) {
        return MediaSessionProbeState(
            notificationAccessGranted = true,
            sampledElapsedMs = now,
            error = "读取媒体会话失败：${e.javaClass.simpleName}",
        )
    }

    val dlsiteSessions = sessions.filter { it.packageName == DLSITE_SOUND_PACKAGE }
    val controller = dlsiteSessions.maxByOrNull { dlsiteSessionPriority(it.playbackState?.state) }
    val state = controller?.playbackState
    val rawPosition = state?.position?.takeIf { it >= 0L }
    val metadata = controller?.metadata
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
    val speed = state?.playbackSpeed

    val estimatedPosition = if (rawPosition != null) {
        val elapsedSinceUpdate = (now - state.lastPositionUpdateTime).coerceAtLeast(0L)
        val elapsedWhilePlaying =
            if (state.state == PlaybackState.STATE_PLAYING && speed != null && speed > 0f) {
                (elapsedSinceUpdate * speed).toLong()
            } else {
                0L
            }
        (rawPosition + elapsedWhilePlaying).let { position ->
            if (duration != null) position.coerceIn(0L, duration) else position.coerceAtLeast(0L)
        }
    } else {
        null
    }

    return MediaSessionProbeState(
        notificationAccessGranted = true,
        activeSessionCount = sessions.size,
        dlsiteSessionCount = dlsiteSessions.size,
        hasDlsiteSession = dlsiteSessions.isNotEmpty(),
        playbackState = state?.state,
        rawPositionMs = rawPosition,
        estimatedPositionMs = estimatedPosition,
        durationMs = duration,
        speed = speed,
        actions = state?.actions ?: 0L,
        lastPositionUpdateElapsedMs = if (rawPosition != null) state.lastPositionUpdateTime else null,
        sampledElapsedMs = now,
        title = title,
        artist = artist,
        album = album,
    )
}

internal fun dlsiteSessionPriority(state: Int?): Int = when (state) {
    PlaybackState.STATE_PLAYING -> 5
    PlaybackState.STATE_BUFFERING, PlaybackState.STATE_CONNECTING -> 4
    PlaybackState.STATE_PAUSED -> 3
    PlaybackState.STATE_FAST_FORWARDING, PlaybackState.STATE_REWINDING -> 2
    PlaybackState.STATE_STOPPED -> 1
    else -> 0
}
