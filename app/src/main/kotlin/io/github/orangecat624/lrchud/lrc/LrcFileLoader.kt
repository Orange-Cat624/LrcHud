// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.lrc

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

data class LoadedLrcFile(
    val fileName: String,
    val charsetName: String,
    val sourceText: String,
    val format: SubtitleFormat,
    val document: LrcDocument,
)

class LrcLoadException(message: String) : Exception(message)

private const val MAX_SUBTITLE_BYTES = 2 * 1024 * 1024

/**
 * Reads a user-selected subtitle document through the Storage Access Framework.
 * Both LRC and WebVTT (including WebVTT stored with a .txt suffix) are accepted.
 *
 * This performs blocking I/O and should be called from an IO dispatcher.
 */
fun loadLrcFile(context: Context, uri: Uri): LoadedLrcFile {
    val resolver = context.contentResolver
    val fileName = queryDisplayName(resolver, uri) ?: uri.lastPathSegment ?: "字幕文件"

    val bytes = try {
        resolver.openInputStream(uri)?.use(::readLimited)
            ?: throw LrcLoadException("无法打开这个文件")
    } catch (e: LrcLoadException) {
        throw e
    } catch (_: SecurityException) {
        throw LrcLoadException("没有读取这个文件的权限，请重新选择文件")
    } catch (e: IOException) {
        throw LrcLoadException("读取文件失败：${e.message ?: "未知错误"}")
    }

    val decoded = LrcTextDecoder.decodeOrNull(bytes) { LrcCharsetDetector.detect(it) }
        ?: throw LrcLoadException("无法识别文件编码")
    val parsed = SubtitleParser.parseForFile(fileName, decoded.text)
        ?: throw LrcLoadException("文件里没有找到有效的时间轴（支持 LRC 和 WebVTT）")

    return LoadedLrcFile(
        fileName = fileName,
        charsetName = decoded.charsetName,
        sourceText = decoded.text,
        format = parsed.format,
        document = parsed.document,
    )
}

private fun readLimited(input: InputStream): ByteArray {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(16 * 1024)
    var total = 0
    while (true) {
        val read = input.read(buffer)
        if (read < 0) break
        total += read
        if (total > MAX_SUBTITLE_BYTES) {
            throw LrcLoadException("字幕文件过大（超过 2 MB）")
        }
        output.write(buffer, 0, read)
    }
    return output.toByteArray()
}

private fun queryDisplayName(resolver: ContentResolver, uri: Uri): String? {
    return try {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (!cursor.moveToFirst()) return null
            val column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (column < 0) null else cursor.getString(column)
        }
    } catch (_: RuntimeException) {
        null
    }
}
