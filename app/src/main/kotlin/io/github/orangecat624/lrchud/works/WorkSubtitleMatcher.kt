// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.works

import java.text.Normalizer
import java.util.Locale

/**
 * Matches the DLsite Sound current-track title to one subtitle file of a work.
 *
 * A manual binding always wins. Otherwise punctuation, spacing and full-width
 * differences are ignored. If no normalized name matches exactly, a unique
 * leading chapter number is accepted as a conservative fallback. Ambiguous
 * matches deliberately return null so the user can bind one manually.
 */
object WorkSubtitleMatcher {
    private val leadingNumberRegex = Regex(
        """^\s*(?:第\s*|[#＃]\s*)?(\d{1,4})(?:\s*(?:章|話|话|話目|回|目))?(?![\p{L}\p{N}])""",
    )

    fun normalize(value: String): String {
        val folded = Normalizer.normalize(value, Normalizer.Form.NFKC).lowercase(Locale.ROOT)
        return buildString(folded.length) {
            folded.forEach { character ->
                if (character.isLetterOrDigit()) append(character)
            }
        }
    }

    fun bindingKey(title: String): String = normalize(title)

    fun match(title: String?, work: Work): WorkSubtitle? {
        val cleanTitle = title?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val normalizedTitle = normalize(cleanTitle)
        if (normalizedTitle.isEmpty()) return null

        val manualTarget = work.manualBindings[bindingKey(cleanTitle)]
        if (manualTarget != null) {
            val manual = work.subtitles.firstOrNull { it.relativePath == manualTarget }
            if (manual != null) return manual
        }

        val exact = work.subtitles.filter { normalizedBaseName(it.fileName) == normalizedTitle }
        if (exact.size == 1) return exact.first()
        val exactPreferred = preferFormat(exact)
        if (exactPreferred.size == 1) return exactPreferred.single()
        if (exact.isNotEmpty()) return null

        val number = leadingNumber(cleanTitle)
        if (number != null) {
            val numeric = work.subtitles.filter { leadingNumber(it.fileName) == number }
            if (numeric.size == 1) return numeric.single()
            val numericPreferred = preferFormat(numeric)
            if (numericPreferred.size == 1) return numericPreferred.single()
            if (numeric.isNotEmpty()) return null
        }
        val fuzzy = work.subtitles.filter { subtitle ->
            val candidate = normalizedBaseName(subtitle.fileName)
            normalizedTitle.length >= 4 &&
                candidate.length >= 4 &&
                (candidate.contains(normalizedTitle) || normalizedTitle.contains(candidate))
        }
        return preferFormat(fuzzy).singleOrNull()
    }

    fun leadingNumber(value: String): String? {
        val base = Normalizer.normalize(value, Normalizer.Form.NFKC)
            .trim()
            .let(SubtitleFileNames::baseName)
        val match = leadingNumberRegex.find(base) ?: return null
        return match.groupValues[1].trimStart('0').ifEmpty { "0" }
    }

    private fun normalizedBaseName(value: String): String = normalize(SubtitleFileNames.baseName(value))

    private fun preferFormat(candidates: List<WorkSubtitle>): List<WorkSubtitle> {
        if (candidates.size <= 1) return candidates
        val best = candidates.minOf { SubtitleFileNames.formatPriority(it.fileName) }
        return candidates.filter { SubtitleFileNames.formatPriority(it.fileName) == best }
    }
}
