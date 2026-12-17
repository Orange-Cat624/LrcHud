// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.works

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WorkSubtitleMatcherTest {
    private fun work(
        vararg names: String,
        manualBindings: Map<String, String> = emptyMap(),
    ): Work {
        val subtitles = names.map { name ->
            WorkSubtitle(
                fileName = name,
                relativePath = "RJ000001/MP3/$name",
                text = "[00:00.00]test",
            )
        }
        return Work(
            id = "work",
            name = "test work",
            subtitles = subtitles,
            manualBindings = manualBindings,
        )
    }

    @Test
    fun matchesTitleAfterRemovingPunctuationAndCase() {
        val target = work("07_春の記録.lrc")
        assertEquals("07_春の記録.lrc", WorkSubtitleMatcher.match("07_春の記録", target)?.fileName)
        assertEquals("07_春の記録.lrc", WorkSubtitleMatcher.match("０７．春の記録！", target)?.fileName)
        assertEquals("07_春の記録.lrc", WorkSubtitleMatcher.match("07 - 春の記録", target)?.fileName)
    }

    @Test
    fun uniqueLeadingChapterNumberIsAConstrainedFallback() {
        val target = work("07_続きの話.lrc")
        assertEquals("07_続きの話.lrc", WorkSubtitleMatcher.match("07_春の記録", target)?.fileName)
    }

    @Test
    fun uniqueContainedFileNameMatchesWhenNumberAffixesDiffer() {
        val target = work("#1.静かな図書館.lrc")
        assertEquals("1", WorkSubtitleMatcher.leadingNumber("#1.静かな図書館"))
        assertEquals(
            "#1.静かな図書館.lrc",
            WorkSubtitleMatcher.match("静かな図書館", target)?.fileName,
        )
    }

    @Test
    fun trackSuffixMayBeAbsentFromTheMetadataTitle() {
        val target = work("作品名_はるか_track01.lrc")
        assertEquals(
            "作品名_はるか_track01.lrc",
            WorkSubtitleMatcher.match("作品名_はるか", target)?.fileName,
        )
    }

    @Test
    fun exactMatchStillSelectsTheRightVoiceVariant() {
        val target = work(
            "作品_DAY01_trk01.lrc",
            "作品_DAY01_trk01_nonSE.lrc",
            "作品_DAY01_trk01_voice.lrc",
        )
        assertEquals(
            "作品_DAY01_trk01.lrc",
            WorkSubtitleMatcher.match("作品 DAY01 trk01", target)?.fileName,
        )
        assertEquals(
            "作品_DAY01_trk01_voice.lrc",
            WorkSubtitleMatcher.match("作品_DAY01_trk01_voice", target)?.fileName,
        )
    }

    @Test
    fun titleChangeSelectsAnotherSubtitleOfTheSameWork() {
        val target = work("01_朝の記録.lrc", "02_夜の記録.lrc")
        assertEquals("01_朝の記録.lrc", WorkSubtitleMatcher.match("01_朝の記録", target)?.fileName)
        assertEquals("02_夜の記録.lrc", WorkSubtitleMatcher.match("02_夜の記録", target)?.fileName)
    }

    @Test
    fun leadingLettersAfterDigitsDoNotBecomeAChapterNumber() {
        val target = work("20_別の話.lrc")
        assertNull(WorkSubtitleMatcher.leadingNumber("20xx年8月の記録_お知らせ"))
        assertNull(WorkSubtitleMatcher.match("20xx年8月の記録_お知らせ", target))
    }

    @Test
    fun duplicateExactNamesAreAmbiguousInsteadOfGuessing() {
        val target = work("07_春の記録.lrc").let { original ->
            original.copy(
                subtitles = original.subtitles + original.subtitles.first().copy(
                    relativePath = "RJ000001/FLAC/07_春の記録.lrc",
                ),
            )
        }
        assertNull(WorkSubtitleMatcher.match("07_春の記録", target))
    }

    @Test
    fun manualBindingWinsOverAutomaticMatch() {
        val target = work(
            "07_春の記録.lrc",
            "おまけ.lrc",
            manualBindings = mapOf(
                WorkSubtitleMatcher.bindingKey("07_春の記録") to "RJ000001/MP3/おまけ.lrc",
            ),
        )
        assertEquals("おまけ.lrc", WorkSubtitleMatcher.match("07_春の記録", target)?.fileName)
    }

    @Test
    fun missingManualTargetFallsBackToAutomaticMatch() {
        val target = work(
            "07_春の記録.lrc",
            manualBindings = mapOf(
                WorkSubtitleMatcher.bindingKey("07_春の記録") to "removed.lrc",
            ),
        )
        assertEquals("07_春の記録.lrc", WorkSubtitleMatcher.match("07_春の記録", target)?.fileName)
    }

    @Test
    fun matchesVttNamedAfterTheWavFile() {
        val target = work("07_春の記録.wav.vtt")

        assertEquals(
            "07_春の記録.wav.vtt",
            WorkSubtitleMatcher.match("07_春の記録", target)?.fileName,
        )
        assertEquals("7", WorkSubtitleMatcher.leadingNumber("07_春の記録.wav.vtt"))
    }

    @Test
    fun txtWebVttCanMatchByItsUniqueLeadingChapterNumber() {
        val target = work("01_训练文本.txt", "02_另一份.txt")

        assertEquals(
            "01_训练文本.txt",
            WorkSubtitleMatcher.match("01_音频标题", target)?.fileName,
        )
    }

    @Test
    fun lrcWinsWhenTheSameChapterAlsoHasAnOriginalVtt() {
        val target = work("07_春の記録.wav.vtt", "07_春の記録.lrc")

        assertEquals("07_春の記録.lrc", WorkSubtitleMatcher.match("07_春の記録", target)?.fileName)
    }

    @Test
    fun vttWinsOverATxtCopyWhenBothExist() {
        val target = work("07_春の記録.txt", "07_春の記録.wav.vtt")

        assertEquals("07_春の記録.wav.vtt", WorkSubtitleMatcher.match("07_春の記録", target)?.fileName)
    }
}
