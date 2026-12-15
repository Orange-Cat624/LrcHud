// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.lrc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.Charset

class LrcTextDecoderTest {

    @Test
    fun emptyInputDecodesToEmptyText() {
        assertEquals(
            DecodedLrcText(text = "", charsetName = "UTF-8"),
            LrcTextDecoder.decodeOrNull(ByteArray(0)),
        )
    }

    @Test
    fun validUtf8DoesNotInvokeFallback() {
        val text = "[00:01.00]你好，世界"
        var fallbackCalled = false

        val decoded = LrcTextDecoder.decodeOrNull(text.toByteArray(Charsets.UTF_8)) {
            fallbackCalled = true
            null
        }

        assertEquals(DecodedLrcText(text, "UTF-8"), decoded)
        assertFalse(fallbackCalled)
    }

    @Test
    fun stripsUtf8Bom() {
        val text = "[00:01.00]你好"
        val bytes = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) +
            text.toByteArray(Charsets.UTF_8)

        assertEquals(
            DecodedLrcText(text, "UTF-8"),
            LrcTextDecoder.decodeOrNull(bytes),
        )
    }

    @Test
    fun decodesUtf16WithByteOrderMarks() {
        val text = "[00:01.00]你好，世界"
        val littleEndian = byteArrayOf(0xFF.toByte(), 0xFE.toByte()) +
            text.toByteArray(Charsets.UTF_16LE)
        val bigEndian = byteArrayOf(0xFE.toByte(), 0xFF.toByte()) +
            text.toByteArray(Charsets.UTF_16BE)

        assertEquals(
            DecodedLrcText(text, "UTF-16LE"),
            LrcTextDecoder.decodeOrNull(littleEndian),
        )
        assertEquals(
            DecodedLrcText(text, "UTF-16BE"),
            LrcTextDecoder.decodeOrNull(bigEndian),
        )
    }

    @Test
    fun usesFallbackForGb18030() {
        val charset = Charset.forName("GB18030")
        val text = "[00:01.00]你好，世界"
        val bytes = text.toByteArray(charset)

        val decoded = LrcTextDecoder.decodeOrNull(bytes) { charset }

        assertEquals(DecodedLrcText(text, charset.name()), decoded)
    }

    @Test
    fun usesFallbackForShiftJis() {
        val charset = Charset.forName("Shift_JIS")
        val text = "[00:01.00]こんにちは世界"
        val bytes = text.toByteArray(charset)

        val decoded = LrcTextDecoder.decodeOrNull(bytes) { charset }

        assertEquals(DecodedLrcText(text, charset.name()), decoded)
    }

    @Test
    fun invalidUtf8WithoutFallbackReturnsNull() {
        val gb18030Bytes = "你好".toByteArray(Charset.forName("GB18030"))

        assertNull(LrcTextDecoder.decodeOrNull(gb18030Bytes))
    }

    @Test
    fun fallbackIsNotUsedForValidUtf8() {
        val text = "plain ascii and 日本語"
        var fallbackCalled = false

        val decoded = LrcTextDecoder.decodeOrNull(text.toByteArray(Charsets.UTF_8)) {
            fallbackCalled = true
            Charset.forName("GB18030")
        }

        assertTrue(decoded != null)
        assertEquals(text, decoded?.text)
        assertFalse(fallbackCalled)
    }

    @Test
    fun detectorRecognizesGb18030Text() {
        val text = buildString {
            repeat(12) { index ->
                append("[00:")
                append(index.toString().padStart(2, '0'))
                append(".00]你好，世界。这是一段简体中文字幕。\n")
            }
        }
        val bytes = text.toByteArray(Charset.forName("GB18030"))

        val decoded = LrcTextDecoder.decodeOrNull(bytes) { LrcCharsetDetector.detect(it) }

        assertEquals(text, decoded?.text)
    }

    @Test
    fun detectorRecognizesShiftJisText() {
        val text = buildString {
            repeat(12) { index ->
                append("[00:")
                append(index.toString().padStart(2, '0'))
                append(".00]こんにちは、世界。これは日本語の字幕です。\n")
            }
        }
        val bytes = text.toByteArray(Charset.forName("Shift_JIS"))

        val decoded = LrcTextDecoder.decodeOrNull(bytes) { LrcCharsetDetector.detect(it) }

        assertEquals(text, decoded?.text)
    }
}
