// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.lrc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SubtitleParserTest {
    @Test
    fun parsesWebVttCuesIntoTheSharedDocument() {
        val text = """
            WEBVTT

            1
            00:00:02.610 --> 00:00:04.410
            要进去了哦

            2
            00:00:08.950 --> 00:00:11.850
            呀吼，久等了
        """.trimIndent()

        val parsed = SubtitleParser.parse(text)!!

        assertEquals(SubtitleFormat.WEBVTT, parsed.format)
        assertEquals(listOf(2610L, 8950L), parsed.document.lines.map { it.timeMs })
        assertEquals(listOf("要进去了哦", "呀吼，久等了"), parsed.document.lines.map { it.text })
        assertEquals(0L, parsed.document.offsetMs)
    }

    @Test
    fun acceptsShortTimestampsCommaMillisSettingsAndSortsByStart() {
        val text = "WEBVTT\n\nintro\n00:02.500 --> 00:04.000 align:start position:10%\n第一句\n\n" +
            "00:01:02,750 --> 00:01:03,000\n第二句\n"

        val parsed = SubtitleParser.parse(text)!!

        assertEquals(listOf(2500L, 62750L), parsed.document.lines.map { it.timeMs })
        assertEquals(listOf("第一句", "第二句"), parsed.document.lines.map { it.text })
    }

    @Test
    fun removesCueMarkupAndDecodesEntitiesWhileKeepingLineBreaks() {
        val text = "WEBVTT\r\n\r\nid\r\n00:00:01.000 --> 00:00:02.000\r\n" +
            "<v 甲>你好 &amp; 再见</v>\r\n<v 乙>第二条</v>\r\n<00:00:01.500>后文 &#x1F642;\r\n"

        val parsed = SubtitleParser.parse("\uFEFF$text")!!

        assertEquals("你好 & 再见\n第二条\n后文 \uD83D\uDE42", parsed.document.lines.single().text)
    }

    @Test
    fun ignoresWebVttCommentsStyleRegionAndMalformedCues() {
        val text = """
            WEBVTT

            NOTE this is a comment

            STYLE
            ::cue { color: white; }

            REGION
            id:r1

            1
            not a timing line
            skipped

            2
            00:00:03.000 --> 00:00:04.000
            kept
        """.trimIndent()

        val parsed = SubtitleParser.parse(text)!!

        assertEquals(listOf("kept"), parsed.document.lines.map { it.text })
        assertEquals(3000L, parsed.document.lines.single().timeMs)
    }

    @Test
    fun stillParsesLrcThroughTheSameEntryPoint() {
        val parsed = SubtitleParser.parse("[ti:Song]\n[offset:120]\n[00:01.20]你好\n[00:02.345]世界")!!

        assertEquals(SubtitleFormat.LRC, parsed.format)
        assertEquals(120L, parsed.document.offsetMs)
        assertEquals(listOf(1200L, 2345L), parsed.document.lines.map { it.timeMs })
    }

    @Test
    fun ordinaryTextAndMalformedVttAreNotSubtitles() {
        assertNull(SubtitleParser.parse("readme\n这里只有普通说明文字。"))
        assertNull(SubtitleParser.parse("WEBVTT\n\n00:00:01.000 --> 00:00:02.000\n"))
        assertNull(SubtitleParser.parse("WEBVTTX\n\n00:00:01.000 --> 00:00:02.000\n不是 WebVTT"))
    }

    @Test
    fun txtWithLrcLikeNotesIsNotAcceptedAsASubtitle() {
        val notes = "[00:12.00]制作人员：示例"
        assertEquals(SubtitleFormat.LRC, SubtitleParser.parse(notes)?.format)
        assertNull(SubtitleParser.parseForFile("read me.txt", notes))
    }
}
