// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.works

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.util.Locale

internal const val MAX_GALLERY_IMAGES = 200
internal const val MAX_GALLERY_IMAGE_BYTES = 20 * 1024 * 1024
internal const val MAX_GALLERY_TOTAL_BYTES = 96L * 1024 * 1024

private val GALLERY_EXTENSIONS = setOf(
    "jpg", "jpeg", "png", "webp", "gif", "bmp", "avif", "heic", "heif",
)

/**
 * Images shown in a work's private gallery. Only the basename is persisted;
 * the bytes live beside existing covers in the app's private files directory.
 */
internal fun isGalleryImageCandidate(name: String, mimeType: String?): Boolean {
    if (name.startsWith(".")) return false
    val extension = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
    if (extension in GALLERY_EXTENSIONS) return true
    val normalizedMime = mimeType?.substringBefore(';')?.trim()?.lowercase(Locale.ROOT)
    return normalizedMime != null &&
        normalizedMime.startsWith("image/") &&
        normalizedMime != "image/svg+xml"
}

internal fun isSafeGalleryFileName(name: String): Boolean =
    name.isNotBlank() &&
        name == name.trim() &&
        name != "." &&
        name != ".." &&
        '/' !in name &&
        '\\' !in name &&
        '\u0000' !in name

/**
 * The chosen cover is always part of the ordered gallery. Older installations
 * only have coverFile, so opening their data transparently adds it as the
 * first gallery item without touching the file on disk.
 */
internal fun normalizedGalleryFiles(coverFile: String?, galleryFiles: List<String>): List<String> {
    val gallery = galleryFiles.filter(::isSafeGalleryFileName).distinct()
    val cover = coverFile?.takeIf(::isSafeGalleryFileName)
    return if (cover != null && cover !in gallery) listOf(cover) + gallery else gallery
}

/** Natural order keeps bonus pages such as 1, 2, …, 10 in reading order. */
internal fun compareGalleryPaths(left: String, right: String): Int {
    val leftParts = Regex("\\d+|\\D+").findAll(left).map { it.value }.toList()
    val rightParts = Regex("\\d+|\\D+").findAll(right).map { it.value }.toList()
    val count = minOf(leftParts.size, rightParts.size)
    for (index in 0 until count) {
        val a = leftParts[index]
        val b = rightParts[index]
        val aNumeric = a[0].isDigit()
        val bNumeric = b[0].isDigit()
        val compared = if (aNumeric && bNumeric) {
            val aNumber = a.trimStart('0').ifEmpty { "0" }
            val bNumber = b.trimStart('0').ifEmpty { "0" }
            if (aNumber.length != bNumber.length) {
                aNumber.length.compareTo(bNumber.length)
            } else if (aNumber != bNumber) {
                aNumber.compareTo(bNumber)
            } else {
                a.length.compareTo(b.length)
            }
        } else {
            a.compareTo(b, ignoreCase = true)
        }
        if (compared != 0) return compared
    }
    if (leftParts.size != rightParts.size) return leftParts.size.compareTo(rightParts.size)
    return left.compareTo(right)
}

internal fun moveGalleryItem(items: List<String>, item: String, delta: Int): List<String> {
    val from = items.indexOf(item)
    if (from < 0) return items
    val to = (from + delta).coerceIn(items.indices)
    if (to == from) return items
    return items.toMutableList().apply {
        removeAt(from)
        add(to, item)
    }
}

/**
 * Removing the cover promotes the following image, or the previous one when
 * the removed cover was last. Non-cover removals leave the chosen cover alone.
 */
internal fun coverAfterGalleryRemoval(
    coverFile: String?,
    galleryFiles: List<String>,
    removedIndex: Int,
): String? {
    if (coverFile == null) return null
    val removed = galleryFiles[removedIndex]
    val remaining = galleryFiles.filterIndexed { index, _ -> index != removedIndex }
    if (removed != coverFile) return coverFile.takeIf { it in remaining } ?: remaining.firstOrNull()
    return remaining.getOrNull(removedIndex.coerceAtMost(remaining.lastIndex)) ?: remaining.lastOrNull()
}

internal fun readGalleryImageBytes(
    context: Context,
    uri: Uri,
    limit: Int = MAX_GALLERY_IMAGE_BYTES,
): ByteArray {
    val input = context.contentResolver.openInputStream(uri)
        ?: throw IllegalArgumentException("无法打开所选图片")
    return input.use {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        var total = 0
        while (true) {
            val read = it.read(buffer)
            if (read < 0) break
            total += read
            if (total > limit) {
                throw IllegalArgumentException("单张图片不能超过 ${limit / (1024 * 1024)} MB")
            }
            output.write(buffer, 0, read)
        }
        output.toByteArray()
    }
}

internal fun isDecodableGalleryImage(bytes: ByteArray): Boolean {
    if (bytes.isEmpty()) return false
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    return bounds.outWidth > 0 && bounds.outHeight > 0
}
