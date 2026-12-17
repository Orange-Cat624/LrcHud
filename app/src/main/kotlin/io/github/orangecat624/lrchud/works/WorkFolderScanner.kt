// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.works

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import io.github.orangecat624.lrchud.lrc.loadLrcFile
import java.util.Locale

data class ScannedWorkFolder(
    val name: String,
    val folderUri: String,
    val subtitles: List<WorkSubtitle>,
    val skippedSubtitleCount: Int,
)

class WorkScanException(message: String) : Exception(message)

/**
 * Scans a user-granted SAF document tree for readable LRC or WebVTT subtitles.
 * A `.txt` file is accepted only when its decoded content is actually WebVTT;
 * ordinary README and text-script files are ignored.
 *
 * This performs blocking ContentResolver queries and should run on an IO
 * dispatcher. Audio files and unrelated documents are never opened.
 */
fun scanWorkFolder(context: Context, treeUri: Uri): ScannedWorkFolder {
    val resolver = context.contentResolver
    val rootId = try {
        DocumentsContract.getTreeDocumentId(treeUri)
    } catch (e: Exception) {
        throw WorkScanException("无法读取这个文件夹：${e.message ?: "URI 无效"}")
    }
    val rootName = queryDisplayName(context, treeUri, rootId)?.takeIf { it.isNotBlank() } ?: "未命名作品"
    val subtitles = mutableListOf<WorkSubtitle>()
    var skipped = 0
    val pending = ArrayDeque<Pair<String, String>>()
    pending.add(rootId to "")

    while (pending.isNotEmpty()) {
        val (documentId, relativeDir) = pending.removeFirst()
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, documentId)
        val cursor = try {
            resolver.query(
                childrenUri,
                arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE,
                ),
                null,
                null,
                null,
            )
        } catch (e: Exception) {
            if (relativeDir.isEmpty()) {
                throw WorkScanException("无法读取这个文件夹：${e.message ?: "没有访问权限"}")
            }
            skipped++
            null
        } ?: continue

        cursor.use {
            while (it.moveToNext()) {
                val childId = it.getString(0) ?: continue
                val name = it.getString(1) ?: continue
                val mimeType = it.getString(2)
                val relativePath = if (relativeDir.isEmpty()) name else "$relativeDir/$name"
                if (mimeType == DocumentsContract.Document.MIME_TYPE_DIR) {
                    if (!name.startsWith(".")) pending.add(childId to relativePath)
                } else if (SubtitleFileNames.isCandidate(name)) {
                    val documentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                    try {
                        val loaded = loadLrcFile(context, documentUri)
                        subtitles += WorkSubtitle(
                            fileName = name,
                            relativePath = relativePath,
                            text = loaded.sourceText,
                        )
                    } catch (_: Exception) {
                        if (!SubtitleFileNames.isPlainText(name)) skipped++
                    }
                }
            }
        }
    }

    if (subtitles.isEmpty()) {
        val detail = if (skipped > 0) "（跳过 $skipped 个无法解析的字幕文件）" else ""
        throw WorkScanException(
            "这个文件夹里没有找到可读取的字幕（支持 .lrc、.vtt 和内容为 WebVTT 的 .txt）$detail",
        )
    }
    val sorted = subtitles.sortedWith(
        compareBy<WorkSubtitle> { it.relativePath.lowercase(Locale.ROOT) }
            .thenBy { it.relativePath },
    )
    return ScannedWorkFolder(
        name = rootName,
        folderUri = treeUri.toString(),
        subtitles = sorted,
        skippedSubtitleCount = skipped,
    )
}

private fun queryDisplayName(context: Context, treeUri: Uri, documentId: String): String? {
    val documentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId)
    return try {
        context.contentResolver.query(
            documentUri,
            arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            if (!cursor.moveToFirst()) return null
            cursor.getString(0)
        }
    } catch (_: Exception) {
        null
    }
}
