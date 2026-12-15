// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.lrc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LrcParserTest {

    @Test
    fun emptyInputProducesEmptyDocument() {
        val document = LrcParser.parse("")

        assertTrue(document.metadata.isEmpty())
        assertEquals(0L, document.offsetMs)
        assertTrue(document.lines.isEmpty())
    }

    @Test
    fun parsesLinesAndSortsThemByTimestamp() {
        val document = LrcParser.parse(
            """
            [00:12.34]Second
            [00:01.00]First
            [01:02.50]Third
            """.trimIndent(),
        )

        assertEquals(
            listOf(
                LrcLine(1_000L, "First"),
                LrcLine(12_340L, "Second"),
                LrcLine(62_500L, "Third"),
            ),
            document.lines,
        )
    }

    @Test
    fun supportsMultipleTimestampsAndDifferentFractionWidths() {
        val document = LrcParser.parse(
            """
            [00:10][00:20.5][00:30.05][00:40.005][01:00:50]Shared text
            [1:02.5]Another
            """.trimIndent(),
        )

        assertEquals(
            listOf(
                LrcLine(10_000L, "Shared text"),
                LrcLine(20_500L, "Shared text"),
                LrcLine(30_050L, "Shared text"),
                LrcLine(40_005L, "Shared text"),
                LrcLine(60_500L, "Shared text"),
                LrcLine(62_500L, "Another"),
            ),
            document.lines,
        )
    }

    @Test
    fun parsesMetadataAndOffset() {
        val document = LrcParser.parse(
            """
            [ti:Test Song]
            [AR:Some Artist]
            [offset:+250]
            [re:\[00:01\.00\]]
            """.trimIndent(),
        )

        assertEquals("Test Song", document.metadata["ti"])
        assertEquals("Some Artist", document.metadata["ar"])
        assertEquals("+250", document.metadata["offset"])
        assertEquals(250L, document.offsetMs)
        assertTrue(document.lines.isEmpty())
    }

    @Test
    fun malformedOrMissingOffsetBecomesZero() {
        assertEquals(0L, LrcParser.parse("[offset:abc]").offsetMs)
        assertEquals(0L, LrcParser.parse("[00:01.00]No offset").offsetMs)
        assertEquals(-300L, LrcParser.parse("[offset:-300]").offsetMs)
    }

    @Test
    fun duplicateMetadataUsesTheLastValue() {
        val document = LrcParser.parse(
            """
            [ti:First]
            [Ti:Second]
            """.trimIndent(),
        )

        assertEquals("Second", document.metadata["ti"])
    }

    @Test
    fun handlesBomAndDifferentLineEndings() {
        val input = "\uFEFF[al:Album]\r\n" +
            "[00:01.00]One\r" +
            "[00:02.00]Two\n" +
            "[00:03.00]Three"

        val document = LrcParser.parse(input)

        assertEquals("Album", document.metadata["al"])
        assertEquals(
            listOf(
                LrcLine(1_000L, "One"),
                LrcLine(2_000L, "Two"),
                LrcLine(3_000L, "Three"),
            ),
            document.lines,
        )
    }

    @Test
    fun preservesLiteralBracketsAndTrimsText() {
        val document = LrcParser.parse("  [00:01.00]  Hello [laughs]  ")

        assertEquals(listOf(LrcLine(1_000L, "Hello [laughs]")), document.lines)
    }

    @Test
    fun supportsTimestampsWithSpacesBetweenTagsAndInsideTags() {
        val document = LrcParser.parse("[ 00:01.00 ] [00:02.00] Text")

        assertEquals(
            listOf(
                LrcLine(1_000L, "Text"),
                LrcLine(2_000L, "Text"),
            ),
            document.lines,
        )
    }

    @Test
    fun preservesEmptySubtitleEntries() {
        val document = LrcParser.parse(
            """
            [00:01.00]
            [00:02.00]Text
            """.trimIndent(),
        )

        assertEquals(
            listOf(
                LrcLine(1_000L, ""),
                LrcLine(2_000L, "Text"),
            ),
            document.lines,
        )
    }

    @Test
    fun ignoresInvalidTimestampsAndPlainTextLines() {
        val document = LrcParser.parse(
            """
            [00:60.00]Invalid seconds
            [00:01.0000]Too many fraction digits
            [foo:bar]
            A line without a timestamp
            [00:02.00]Valid line
            """.trimIndent(),
        )

        assertEquals("bar", document.metadata["foo"])
        assertEquals(listOf(LrcLine(2_000L, "Valid line")), document.lines)
    }

    @Test
    fun supportsLongMinutesAndKeepsStableOrderForEqualTimestamps() {
        val document = LrcParser.parse(
            """
            [00:05.00]A
            [00:01.00]B
            [00:05.00]C
            [123:45.67]D
            """.trimIndent(),
        )

        assertEquals(
            listOf(
                LrcLine(1_000L, "B"),
                LrcLine(5_000L, "A"),
                LrcLine(5_000L, "C"),
                LrcLine(7_425_670L, "D"),
            ),
            document.lines,
        )
    }
}
