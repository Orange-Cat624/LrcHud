// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.sync

import io.github.orangecat624.lrchud.lrc.LrcParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LrcSynchronizerTest {
    private val document = LrcParser.parse(
        """
        [00:01.00]First
        [00:02.00]Second
        [00:04.00]Fourth
        """.trimIndent(),
    )

    @Test
    fun emptyDocumentReturnsNull() {
        assertNull(LrcSynchronizer.currentLine(LrcParser.parse(""), 5_000L))
    }

    @Test
    fun beforeFirstLineReturnsNull() {
        assertNull(LrcSynchronizer.currentLine(document, 999L))
    }

    @Test
    fun exactTimestampSelectsThatLine() {
        val result = LrcSynchronizer.currentLine(document, 1_000L)

        assertEquals(0, result?.lineIndex)
        assertEquals("First", result?.line?.text)
    }

    @Test
    fun betweenLinesKeepsPreviousLine() {
        val result = LrcSynchronizer.currentLine(document, 2_500L)

        assertEquals(1, result?.lineIndex)
        assertEquals("Second", result?.line?.text)
    }

    @Test
    fun afterLastLineKeepsLastLine() {
        val result = LrcSynchronizer.currentLine(document, 99_000L)

        assertEquals(2, result?.lineIndex)
        assertEquals("Fourth", result?.line?.text)
    }

    @Test
    fun emptySubtitleLineIsReturned() {
        val documentWithEmptyLine = LrcParser.parse(
            """
            [00:01.00]First
            [00:02.00]
            [00:03.00]Third
            """.trimIndent(),
        )

        val result = LrcSynchronizer.currentLine(documentWithEmptyLine, 2_500L)

        assertEquals(1, result?.lineIndex)
        assertEquals("", result?.line?.text)
    }

    @Test
    fun sameTimestampUsesLastLine() {
        val duplicateTimestampDocument = LrcParser.parse(
            """
            [00:01.00]A
            [00:01.00]B
            [00:02.00]C
            """.trimIndent(),
        )

        val result = LrcSynchronizer.currentLine(duplicateTimestampDocument, 1_000L)

        assertEquals(1, result?.lineIndex)
        assertEquals("B", result?.line?.text)
    }

    @Test
    fun positiveDocumentOffsetMakesLyricsAppearEarlier() {
        val documentWithOffset = LrcParser.parse(
            """
            [offset:500]
            [00:01.00]A
            [00:02.00]B
            """.trimIndent(),
        )

        assertNull(LrcSynchronizer.currentLine(documentWithOffset, 499L))
        assertEquals(
            0,
            LrcSynchronizer.currentLine(documentWithOffset, 500L)?.lineIndex,
        )
        assertEquals(
            0,
            LrcSynchronizer.currentLine(documentWithOffset, 1_499L)?.lineIndex,
        )
        assertEquals(
            1,
            LrcSynchronizer.currentLine(documentWithOffset, 1_500L)?.lineIndex,
        )
    }

    @Test
    fun negativeDocumentOffsetDelaysLyrics() {
        val documentWithOffset = LrcParser.parse(
            """
            [offset:-500]
            [00:01.00]A
            [00:02.00]B
            """.trimIndent(),
        )

        assertNull(LrcSynchronizer.currentLine(documentWithOffset, 1_499L))
        assertEquals(
            0,
            LrcSynchronizer.currentLine(documentWithOffset, 1_500L)?.lineIndex,
        )
        assertEquals(
            1,
            LrcSynchronizer.currentLine(documentWithOffset, 2_500L)?.lineIndex,
        )
    }

    @Test
    fun positiveAdvanceMovesLyricsEarlier() {
        assertNull(LrcSynchronizer.currentLine(document, 700L))
        assertEquals(
            0,
            LrcSynchronizer.currentLine(document, 700L, advanceMs = 300L)?.lineIndex,
        )
        assertEquals(
            1,
            LrcSynchronizer.currentLine(document, 1_700L, advanceMs = 300L)?.lineIndex,
        )
    }

    @Test
    fun negativeAdvanceDelaysLyrics() {
        assertNull(
            LrcSynchronizer.currentLine(document, 999L, advanceMs = -300L),
        )
        assertEquals(
            0,
            LrcSynchronizer.currentLine(document, 1_300L, advanceMs = -300L)?.lineIndex,
        )
    }

    @Test
    fun documentOffsetAndAdvanceCombine() {
        val documentWithOffset = LrcParser.parse(
            """
            [offset:500]
            [00:01.00]A
            """.trimIndent(),
        )

        assertNull(LrcSynchronizer.currentLine(documentWithOffset, 300L))
        assertEquals(
            0,
            LrcSynchronizer.currentLine(documentWithOffset, 300L, advanceMs = 200L)?.lineIndex,
        )
    }
}
