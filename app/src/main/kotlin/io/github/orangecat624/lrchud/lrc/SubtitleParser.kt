// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.lrc

import java.util.Locale

/** The timed-text formats accepted by LrcHud. */
enum class SubtitleFormat(val displayName: String) {
    LRC("LRC"),
    WEBVTT("WebVTT"),
}

data class ParsedSubtitle(
    val format: SubtitleFormat,
    val document: LrcDocument,
)

/**
 * Identifies timed subtitles by their content and returns the common document
 * model used by the preview, synchronizer and overlay.
 *
 * LRC and WebVTT are deliberately keyed off the text rather than the file
 * suffix: some distribute text scripts named `.txt` whose contents are
 * actually WebVTT, while ordinary README text files must not become subtitles.
 */
object SubtitleParser {
    fun parse(text: String): ParsedSubtitle? {
        val withoutBom = text.removePrefix("\uFEFF")
        val leading = withoutBom.trimStart()
        if (hasWebVttHeader(leading)) {
            val document = WebVttParser.parse(leading)
            if (document.lines.isNotEmpty()) {
                return ParsedSubtitle(SubtitleFormat.WEBVTT, document)
            }
            return null
        }
        val document = LrcParser.parse(withoutBom)
        if (document.lines.isEmpty()) return null
        return ParsedSubtitle(SubtitleFormat.LRC, document)
    }

    fun parseDocument(text: String): LrcDocument? = parse(text)?.document

    /**
     * File-aware entry point. A `.txt` is accepted only when it is WebVTT:
     * distribution READMEs can contain LRC-like bracket time notes, but those
     * are not subtitles. `.lrc` and `.vtt` keep content-based detection so a
     * mislabeled file still works.
     */
    fun parseForFile(fileName: String, text: String): ParsedSubtitle? {
        val parsed = parse(text) ?: return null
        if (fileName.endsWith(".txt", ignoreCase = true) && parsed.format != SubtitleFormat.WEBVTT) {
            return null
        }
        return parsed
    }

    private fun hasWebVttHeader(text: String): Boolean {
        if (!text.startsWith("WEBVTT")) return false
        return text.length == 6 || text[6].isWhitespace()
    }
}

/**
 * Parses the timed cues of a WebVTT document into the same [LrcDocument] used
 * for LRC. Only start times are needed by the synchronizer, matching how LRC
 * timestamps are already handled. Cue markup is removed but line breaks inside
 * a cue are kept, so multi-speaker cues remain readable.
 */
object WebVttParser {
    private val timestampRegex = Regex("""^(?:(\d{1,3}):)?(\d{1,2}):(\d{2})[.,](\d{1,3})$""")
    private val tagRegex = Regex("""<[^>]*>""")
    private val entityRegex = Regex("""&(#x[0-9a-fA-F]+|#[0-9]+|[A-Za-z]+);""")
    private val whitespaceRegex = Regex("""\s+""")

    fun parse(text: String): LrcDocument {
        val normalized = text.removePrefix("\uFEFF").replace("\r\n", "\n").replace('\r', '\n')
        val lines = normalized.split('\n')
        if (lines.isEmpty() || !lines[0].startsWith("WEBVTT")) return emptyDocument()

        var index = 1
        while (index < lines.size && lines[index].isNotBlank()) index++

        val cues = mutableListOf<LrcLine>()
        while (index < lines.size) {
            while (index < lines.size && lines[index].isBlank()) index++
            if (index >= lines.size) break
            val blockStart = index
            while (index < lines.size && lines[index].isNotBlank()) index++
            val block = lines.subList(blockStart, index)
            if (block.isEmpty()) continue

            val first = block.first().trim()
            val keyword = first.substringBefore(' ').substringBefore('\t')
            if (keyword == "NOTE" || keyword == "STYLE" || keyword == "REGION") continue

            val timingIndex = block.indexOfFirst { it.contains("-->") }
            if (timingIndex < 0) continue
            val timing = parseTiming(block[timingIndex]) ?: continue
            if (timing.second < timing.first) continue

            val cueText = cleanText(
                block.drop(timingIndex + 1).joinToString("\n"),
            ).trim()
            if (cueText.isNotEmpty()) {
                cues += LrcLine(timeMs = timing.first, text = cueText)
            }
        }

        return LrcDocument(
            metadata = emptyMap(),
            offsetMs = 0L,
            lines = cues.sortedBy { it.timeMs },
        )
    }

    private fun parseTiming(line: String): Pair<Long, Long>? {
        val arrow = line.indexOf("-->")
        if (arrow < 0) return null
        val start = parseTimestamp(line.substring(0, arrow).trim()) ?: return null
        val right = line.substring(arrow + 3).trim()
        if (right.isEmpty()) return null
        val endToken = right.split(whitespaceRegex, limit = 2).first()
        val end = parseTimestamp(endToken) ?: return null
        return start to end
    }

    private fun parseTimestamp(token: String): Long? {
        val match = timestampRegex.matchEntire(token) ?: return null
        val hours = match.groupValues[1].toLongOrNull() ?: 0L
        val minutes = match.groupValues[2].toLongOrNull() ?: return null
        val seconds = match.groupValues[3].toLongOrNull() ?: return null
        if (minutes > 59 || seconds > 59) return null
        val fraction = match.groupValues[4]
        val millis = when (fraction.length) {
            1 -> fraction.toLong() * 100L
            2 -> fraction.toLong() * 10L
            3 -> fraction.toLong()
            else -> return null
        }
        return ((hours * 60L + minutes) * 60L + seconds) * 1_000L + millis
    }

    private fun cleanText(raw: String): String {
        val withoutTags = tagRegex.replace(raw, "")
        val decoded = entityRegex.replace(withoutTags) { match ->
            decodeEntity(match.groupValues[1], match.value)
        }
        return decoded.replace('\u00A0', ' ')
    }

    private fun decodeEntity(name: String, original: String): String {
        return when (name.lowercase(Locale.ROOT)) {
            "amp" -> "&"
            "lt" -> "<"
            "gt" -> ">"
            "quot" -> "\""
            "apos" -> "'"
            "nbsp" -> "\u00A0"
            else -> if (name.startsWith("#x", ignoreCase = true)) {
                name.substring(2).toIntOrNull(16)?.let(::codePointToString) ?: original
            } else if (name.startsWith("#")) {
                name.substring(1).toIntOrNull()?.let(::codePointToString) ?: original
            } else {
                original
            }
        }
    }

    private fun codePointToString(codePoint: Int): String? {
        return if (Character.isValidCodePoint(codePoint)) String(Character.toChars(codePoint)) else null
    }

    private fun emptyDocument() = LrcDocument(metadata = emptyMap(), offsetMs = 0L, lines = emptyList())
}
