// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.works

/**
 * File-name conventions used while scanning and matching subtitles.
 *
 * A VTT may be named after the audio file, for example `Track 01.wav.vtt`, so
 * both the VTT suffix and the audio suffix are removed when comparing names.
 * TXT files are only accepted when their contents are WebVTT; the suffix rule
 * here just decides which files are worth reading.
 */
internal object SubtitleFileNames {
    private val subtitleSuffix = Regex("""\.(?:lrc|vtt|txt)$""", RegexOption.IGNORE_CASE)
    private val audioSuffix = Regex(
        """\.(?:wav|mp3|flac|m4a|m4b|ogg|opus|aac|wma)$""",
        RegexOption.IGNORE_CASE,
    )

    fun isCandidate(name: String): Boolean = subtitleSuffix.containsMatchIn(name)

    fun isPlainText(name: String): Boolean = name.endsWith(".txt", ignoreCase = true)

    fun baseName(name: String): String {
        val withoutSubtitleSuffix = subtitleSuffix.replace(name, "")
        return audioSuffix.replace(withoutSubtitleSuffix, "")
    }

    /**
     * Prefer a curated LRC over the original VTT and a VTT over a TXT copy
     * when the same chapter is present in more than one format.
     */
    fun formatPriority(name: String): Int = when {
        name.endsWith(".lrc", ignoreCase = true) -> 0
        name.endsWith(".vtt", ignoreCase = true) -> 1
        name.endsWith(".txt", ignoreCase = true) -> 2
        else -> 3
    }

}
