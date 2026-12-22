// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.works

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import io.github.orangecat624.lrchud.lrc.loadLrcFile
import kotlinx.coroutines.CancellationException
import java.util.Locale

private const val MAX_SCAN_DIRECTORIES = 128
private const val MAX_SCAN_DEPTH = 8
private const val MAX_SUBTITLES_PER_WORK = 500
private const val MAX_TOTAL_SUBTITLE_CHARS = 16 * 1024 * 1024

data class ScannedWorkFolder(
    val name: String,
    val folderUri: String,
    val subtitles: List<WorkSubtitle>,
    val skippedSubtitleCount: Int,
    val images: List<ScannedWorkImage> = emptyList(),
    val skippedImageCount: Int = 0,
)

/** A decodable image read from the work folder, ready for private gallery storage. */
class ScannedWorkImage(
    val fileName: String,
    val relativePath: String,
    val bytes: ByteArray,
)

class WorkScanException(message: String) : Exception(message)

/**
 * Scans a user-granted SAF document tree for readable LRC or WebVTT subtitles
 * and supported image files. Images are bounded in size and must decode; a
 * bad image is skipped without rejecting readable subtitles or other images.
 * A `.txt` file is accepted only when its decoded content is actually WebVTT;
 * ordinary README and text-script files are ignored.
 *
 * This performs blocking ContentResolver queries and should run on an IO
 * dispatcher. Audio files and unrelated documents are never opened.
 */
fun scanWorkFolder(
    context: Context,
    treeUri: Uri,
    isCancelled: () -> Boolean = { false },
): ScannedWorkFolder {
    val resolver = context.contentResolver
    val rootId = try {
        DocumentsContract.getTreeDocumentId(treeUri)
    } catch (e: Exception) {
        throw WorkScanException("无法读取这个文件夹：${e.message ?: "URI 无效"}")
    }
    val rootName = queryDisplayName(context, treeUri, rootId)?.takeIf { it.isNotBlank() } ?: "未命名作品"
    val subtitles = mutableListOf<WorkSubtitle>()
    val usedPaths = mutableSetOf<String>()
    val images = mutableListOf<ScannedWorkImage>()
    val usedImagePaths = mutableSetOf<String>()
    val visitedDirectories = mutableSetOf(rootId)
    var totalSubtitleChars = 0L
    var totalImageBytes = 0L
    var skipped = 0
    var skippedImages = 0
    val pending = ArrayDeque<Triple<String, String, Int>>()
    pending.add(Triple(rootId, "", 0))

    while (pending.isNotEmpty()) {
        if (isCancelled()) throw CancellationException("扫描已取消")
        val (documentId, relativeDir, depth) = pending.removeFirst()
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
                val safeName = sanitizeScannedName(name)
                val relativePath = if (relativeDir.isEmpty()) safeName else "$relativeDir/$safeName"
                if (mimeType == DocumentsContract.Document.MIME_TYPE_DIR) {
                    if (!safeName.startsWith(".")) {
                        if (depth >= MAX_SCAN_DEPTH) {
                            throw WorkScanException("文件夹层级过深，请把字幕放在更浅的文件夹里")
                        }
                        if (!visitedDirectories.add(childId)) continue
                        if (visitedDirectories.size > MAX_SCAN_DIRECTORIES) {
                            throw WorkScanException("文件夹里的子文件夹太多，请选择只包含字幕的文件夹")
                        }
                        pending.add(Triple(childId, relativePath, depth + 1))
                    }
                } else if (SubtitleFileNames.isCandidate(name)) {
                    if (subtitles.size >= MAX_SUBTITLES_PER_WORK) {
                        throw WorkScanException("字幕文件超过 $MAX_SUBTITLES_PER_WORK 个，请拆分作品文件夹后再添加")
                    }
                    if (isCancelled()) throw CancellationException("扫描已取消")
                    val documentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                    try {
                        val loaded = loadLrcFile(context, documentUri)
                        totalSubtitleChars += loaded.sourceText.length
                        if (totalSubtitleChars > MAX_TOTAL_SUBTITLE_CHARS) {
                            throw WorkScanException("文件夹里的字幕总量过大，请拆分作品文件夹后再添加")
                        }
                        subtitles += WorkSubtitle(
                            fileName = name,
                            relativePath = uniqueRelativePath(relativePath, usedPaths),
                            text = loaded.sourceText,
                        )
                    } catch (e: WorkScanException) {
                        throw e
                    } catch (_: Exception) {
                        if (!SubtitleFileNames.isPlainText(name)) skipped++
                    }
                } else if (isGalleryImageCandidate(name, mimeType)) {
                    if (isCancelled()) throw CancellationException("扫描已取消")
                    if (images.size >= MAX_GALLERY_IMAGES) {
                        skippedImages++
                        continue
                    }
                    val documentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                    try {
                        val bytes = readGalleryImageBytes(context, documentUri)
                        if (!isDecodableGalleryImage(bytes)) {
                            skippedImages++
                            continue
                        }
                        if (totalImageBytes + bytes.size > MAX_GALLERY_TOTAL_BYTES) {
                            skippedImages++
                            continue
                        }
                        totalImageBytes += bytes.size
                        images += ScannedWorkImage(
                            fileName = name,
                            relativePath = uniqueRelativePath(relativePath, usedImagePaths),
                            bytes = bytes,
                        )
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        skippedImages++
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
    val sortedImages = images.sortedWith { left, right ->
        compareGalleryPaths(left.relativePath, right.relativePath)
    }
    return ScannedWorkFolder(
        name = rootName,
        folderUri = treeUri.toString(),
        subtitles = sorted,
        skippedSubtitleCount = skipped,
        images = sortedImages,
        skippedImageCount = skippedImages,
    )
}

internal fun sanitizeScannedName(name: String): String =
    name.replace('/', '／').replace('\\', '＼')

/**
 * SAF display names are not guaranteed to be unique inside a directory.
 * Keep a readable relative path while making collisions deterministic so they
 * cannot become duplicate Compose keys or ambiguous manual bindings.
 */
internal fun uniqueRelativePath(candidate: String, used: MutableSet<String>): String {
    if (used.add(candidate)) return candidate
    val slash = candidate.lastIndexOf('/')
    val dot = candidate.lastIndexOf('.')
    val hasExtension = dot > slash + 1
    val base = if (hasExtension) candidate.substring(0, dot) else candidate
    val extension = if (hasExtension) candidate.substring(dot) else ""
    var index = 2
    while (true) {
        val path = "$base ($index)$extension"
        if (used.add(path)) return path
        index++
    }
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
