// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.lrc

import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

data class DecodedLrcText(
    val text: String,
    val charsetName: String,
)

/**
 * Turns LRC file bytes into text.
 *
 * BOM-marked UTF-8 and UTF-16 files are handled directly. Without a BOM,
 * strict UTF-8 is tried first; if that fails, [fallbackCharset] is asked to
 * identify a legacy encoding. The fallback is an injected function so the
 * decoding rules can be unit-tested on the JVM and backed by Android's ICU
 * charset detector at runtime.
 */
object LrcTextDecoder {
    private val utf8Bom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
    private val utf16LeBom = byteArrayOf(0xFF.toByte(), 0xFE.toByte())
    private val utf16BeBom = byteArrayOf(0xFE.toByte(), 0xFF.toByte())

    fun decodeOrNull(
        bytes: ByteArray,
        fallbackCharset: (ByteArray) -> Charset? = { null },
    ): DecodedLrcText? {
        if (bytes.isEmpty()) return DecodedLrcText("", "UTF-8")

        detectBom(bytes)?.let { (charset, bomSize) ->
            return DecodedLrcText(
                text = decodeWithReplacement(bytes, bomSize, charset),
                charsetName = charset.name(),
            )
        }

        decodeStrictly(bytes, Charsets.UTF_8)?.let { text ->
            return DecodedLrcText(text, "UTF-8")
        }

        val fallback = fallbackCharset(bytes) ?: return null
        return DecodedLrcText(
            text = decodeWithReplacement(bytes, 0, fallback),
            charsetName = fallback.name(),
        )
    }

    internal fun decodeStrictly(bytes: ByteArray, charset: Charset): String? {
        return try {
            charset.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes))
                .toString()
        } catch (_: CharacterCodingException) {
            null
        }
    }

    private fun decodeWithReplacement(bytes: ByteArray, offset: Int, charset: Charset): String =
        String(bytes, offset, bytes.size - offset, charset)

    private fun detectBom(bytes: ByteArray): Pair<Charset, Int>? = when {
        bytes.hasPrefix(utf8Bom) -> Charsets.UTF_8 to utf8Bom.size
        bytes.hasPrefix(utf16LeBom) -> Charsets.UTF_16LE to utf16LeBom.size
        bytes.hasPrefix(utf16BeBom) -> Charsets.UTF_16BE to utf16BeBom.size
        else -> null
    }

    private fun ByteArray.hasPrefix(prefix: ByteArray): Boolean {
        if (size < prefix.size) return false
        for (index in prefix.indices) {
            if (this[index] != prefix[index]) return false
        }
        return true
    }
}
