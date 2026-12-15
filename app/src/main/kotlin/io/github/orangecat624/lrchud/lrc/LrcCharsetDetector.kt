// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.lrc

import org.mozilla.universalchardet.UniversalDetector
import java.nio.charset.Charset
import java.util.Locale

/**
 * Legacy charset detection backed by juniversalchardet.
 *
 * It is only consulted after the UTF-8 checks fail.
 */
object LrcCharsetDetector {
    fun detect(bytes: ByteArray): Charset? {
        val detectedName = try {
            val detector = UniversalDetector()
            detector.handleData(bytes, 0, bytes.size)
            detector.dataEnd()
            detector.detectedCharset
        } catch (_: RuntimeException) {
            null
        } ?: return null

        return resolveCharset(detectedName)
    }

    private fun resolveCharset(name: String): Charset? {
        val normalized = when (name.lowercase(Locale.ROOT)) {
            "gb2312", "gbk" -> "GB18030"
            "shift-jis", "sjis", "windows-31j" -> "Shift_JIS"
            else -> name
        }
        return try {
            Charset.forName(normalized)
        } catch (_: Exception) {
            null
        }
    }
}
