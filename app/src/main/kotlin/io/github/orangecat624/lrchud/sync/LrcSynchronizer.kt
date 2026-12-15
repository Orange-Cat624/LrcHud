// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.sync

import io.github.orangecat624.lrchud.lrc.LrcDocument
import io.github.orangecat624.lrchud.lrc.LrcLine

data class SyncedLrcLine(
    val lineIndex: Int,
    val line: LrcLine,
)

/**
 * Maps a playback position to the subtitle line that should be visible.
 *
 * Per common LRC behavior, a positive document offset makes lyrics appear
 * earlier. [advanceMs] applies an additional user-requested advance; positive
 * values also make lyrics appear earlier.
 */
object LrcSynchronizer {
    fun currentLine(
        document: LrcDocument,
        positionMs: Long,
        advanceMs: Long = 0L,
    ): SyncedLrcLine? {
        if (document.lines.isEmpty()) return null

        val thresholdMs = positionMs + document.offsetMs + advanceMs
        var low = 0
        var high = document.lines.lastIndex
        var result = -1

        while (low <= high) {
            val middle = (low + high) ushr 1
            if (document.lines[middle].timeMs <= thresholdMs) {
                result = middle
                low = middle + 1
            } else {
                high = middle - 1
            }
        }

        return if (result >= 0) {
            SyncedLrcLine(lineIndex = result, line = document.lines[result])
        } else {
            null
        }
    }
}
