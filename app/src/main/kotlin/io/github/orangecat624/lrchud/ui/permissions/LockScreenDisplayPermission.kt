// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.permissions

import android.content.Context
import android.net.Uri
import android.os.Build

/**
 * vivo/iQOO OriginOS keeps a separate "show on lock screen" switch for each
 * app. It is independent from the normal overlay permission, so a normal
 * FLAG_SHOW_WHEN_LOCKED window stays hidden until the user enables this switch.
 */
enum class LockScreenDisplayState {
    ENABLED,
    DISABLED,
    UNKNOWN,
    UNSUPPORTED,
}

fun readLockScreenDisplayState(context: Context): LockScreenDisplayState {
    if (!isVivoDevice()) return LockScreenDisplayState.UNSUPPORTED

    val uri = Uri.parse(
        "content://com.vivo.permissionmanager.provider.permission/control_locked_screen_action",
    )
    return try {
        context.contentResolver.query(
            uri,
            null,
            "pkgname = ?",
            arrayOf(context.packageName),
            null,
        )?.use { cursor ->
            if (!cursor.moveToFirst()) {
                // vivo's own settings page returns "disabled" when no row exists.
                return@use LockScreenDisplayState.DISABLED
            }
            val stateIndex = cursor.getColumnIndex("currentstate")
            if (stateIndex < 0) return@use LockScreenDisplayState.UNKNOWN
            when (cursor.getInt(stateIndex)) {
                0 -> LockScreenDisplayState.ENABLED
                else -> LockScreenDisplayState.DISABLED
            }
        } ?: LockScreenDisplayState.UNKNOWN
    } catch (_: Throwable) {
        LockScreenDisplayState.UNKNOWN
    }
}

private fun isVivoDevice(): Boolean =
    Build.MANUFACTURER.equals("vivo", ignoreCase = true) ||
        Build.BRAND.equals("vivo", ignoreCase = true) ||
        Build.BRAND.contains("iqoo", ignoreCase = true)
