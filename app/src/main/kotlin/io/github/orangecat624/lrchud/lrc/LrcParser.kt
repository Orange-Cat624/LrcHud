// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.lrc

import java.util.Locale

/**
 * One subtitle line at a point in the recording.
 *
 * [timeMs] is the timestamp as written in the LRC file. The document-level
 * offset is intentionally not applied here; the sync engine can apply both
 * the file offset and any user adjustment in one place.
 */
data class LrcLine(
    val timeMs: Long,
    val text: String,
)

/**
 * Parsed contents of an LRC file.
 *
 * [metadata] keys are lower-case and contain values taken from tags such as
 * `[ti:...]`, `[ar:...]` and `[offset:...]`. [offsetMs] is parsed from the
 * `offset` metadata tag, or zero when the tag is absent or malformed.
 *
 * [lines] are sorted by timestamp. Lines with identical timestamps keep their
 * original relative order.
 */
data class LrcDocument(
    val metadata: Map<String, String>,
    val offsetMs: Long,
    val lines: List<LrcLine>,
)

object LrcParser {
    private val metadataLineRegex = Regex("""^\[([A-Za-z][A-Za-z0-9_-]*):(.*)\]$""")
    private val timestampRegex = Regex("""^([0-9]{1,3}):([0-5][0-9])(?:[.:]([0-9]{1,3}))?$""")

    fun parse(text: String): LrcDocument {
        val metadata = linkedMapOf<String, String>()
        val lines = mutableListOf<LrcLine>()

        text.removePrefix("\uFEFF").lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty()) return@forEach

            metadataLineRegex.matchEntire(line)?.let { match ->
                val key = match.groupValues[1].lowercase(Locale.ROOT)
                metadata[key] = match.groupValues[2].trim()
                return@forEach
            }

            var cursor = 0
            val timestamps = mutableListOf<Long>()
            while (cursor < line.length && line[cursor] == '[') {
                val closingBracket = line.indexOf(']', cursor + 1)
                if (closingBracket < 0) break

                val timestamp = parseTimestamp(line.substring(cursor + 1, closingBracket))
                    ?: break
                timestamps += timestamp
                cursor = closingBracket + 1
                while (cursor < line.length && line[cursor].isWhitespace()) cursor++
            }
            if (timestamps.isEmpty()) return@forEach

            val lyric = line.substring(cursor).trim()
            timestamps.forEach { timestamp ->
                lines += LrcLine(timeMs = timestamp, text = lyric)
            }
        }

        return LrcDocument(
            metadata = metadata.toMap(),
            offsetMs = metadata["offset"]?.toLongOrNull() ?: 0L,
            lines = lines.sortedBy { it.timeMs },
        )
    }

    private fun parseTimestamp(token: String): Long? {
        val match = timestampRegex.matchEntire(token.trim()) ?: return null
        val minutes = match.groupValues[1].toLong()
        val seconds = match.groupValues[2].toLong()
        val fraction = match.groupValues[3]
        val millis = when (fraction.length) {
            0 -> 0L
            1 -> fraction.toLong() * 100L
            2 -> fraction.toLong() * 10L
            3 -> fraction.toLong()
            else -> return null
        }
        return (minutes * 60L + seconds) * 1_000L + millis
    }
}
