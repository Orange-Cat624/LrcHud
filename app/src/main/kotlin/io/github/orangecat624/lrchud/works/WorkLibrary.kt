// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.works

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID

/**
 * One subtitle file of a work.
 *
 * [relativePath] is the stable identity inside the work (it is also used by
 * manual bindings). [text] is the decoded, UTF-8 source text copied from SAF.
 */
data class WorkSubtitle(
    val fileName: String,
    val relativePath: String,
    val text: String,
)

/**
 * A user-visible work in the subtitle library.
 *
 * [folderUri] is kept so the work can be rescanned. [manualBindings] maps a
 * normalized DLsite Sound track title to [WorkSubtitle.relativePath].
 */
data class Work(
    val id: String,
    val name: String,
    val coverFile: String? = null,
    /** Ordered images in the work's private gallery; [coverFile] is chosen from this list. */
    val galleryFiles: List<String> = emptyList(),
    val folderUri: String? = null,
    val subtitles: List<WorkSubtitle> = emptyList(),
    val manualBindings: Map<String, String> = emptyMap(),
    val createdAtMs: Long = 0L,
    /** Last time the user started following this work; zero means never recorded. */
    val lastListenedAtMs: Long = 0L,
    /** Non-zero means the work is pinned to the front of the library. */
    val pinnedAtMs: Long = 0L,
)

object WorkLibraryStore {
    private const val FILE_NAME = "works.json"
    private const val BACKUP_FILE_NAME = "works.json.bak"
    private const val PREFS_NAME = "work_library"
    private const val KEY_ACTIVE_WORK_ID = "active_work_id"
    private const val KEY_WORKS_SORT = "ui_works_sort_v1"
    private const val KEY_WORKS_VIEW = "ui_works_view_v1"
    private const val KEY_WORKS_COLLECTION = "ui_works_collection_v1"
    private const val COVERS_DIR = "work-covers"

    @Synchronized
    fun loadAll(context: Context): List<Work> {
        val directory = context.filesDir
        return parseWorksFile(File(directory, FILE_NAME))
            ?: parseWorksFile(File(directory, BACKUP_FILE_NAME))
            ?: emptyList()
    }

    private fun parseWorksFile(file: File): List<Work>? {
        if (!file.isFile) return null
        return runCatching {
            val root = JSONObject(file.readText(Charsets.UTF_8))
            if (root.optInt("version", -1) != 1) return@runCatching null
            val array = root.optJSONArray("works")
            if (array == null) return@runCatching null
            normalizeWorks(
                buildList {
                    for (index in 0 until array.length()) {
                        val item = array.optJSONObject(index) ?: continue
                        add(item.toWork())
                    }
                }
            )
        }.getOrNull()
    }

    @Synchronized
    fun saveAll(context: Context, works: List<Work>) {
        val safeWorks = normalizeWorks(works)
        val array = JSONArray()
        safeWorks.forEach { array.put(it.toJson()) }
        val root = JSONObject().put("version", 1).put("works", array)
        val content = root.toString()
        val directory = context.filesDir
        writeTextAtomically(File(directory, FILE_NAME), content)
        runCatching { writeTextAtomically(File(directory, BACKUP_FILE_NAME), content) }
    }

    @Synchronized
    fun upsert(context: Context, work: Work) {
        val works = loadAll(context).filterNot { it.id == work.id } + work
        saveAll(context, works)
    }

    @Synchronized
    fun delete(context: Context, workId: String) {
        val works = loadAll(context)
        val removed = works.firstOrNull { it.id == workId }
        saveAll(context, works.filterNot { it.id == workId })
        removed?.let { work ->
            (work.galleryFiles + listOfNotNull(work.coverFile)).distinct().forEach {
                deleteCoverFile(context, it)
            }
        }
        if (activeWorkId(context) == workId) {
            setActiveWorkId(context, null)
        }
        WorkCollectionStore.removeWorkFromAll(context, workId)
    }

    @Synchronized
    fun updateSubtitles(context: Context, workId: String, subtitles: List<WorkSubtitle>) {
        val works = loadAll(context)
        val old = works.firstOrNull { it.id == workId } ?: return
        val validPaths = subtitles.mapTo(mutableSetOf()) { it.relativePath }
        val updated = old.copy(
            subtitles = subtitles,
            manualBindings = old.manualBindings.filterValues { it in validPaths },
        )
        saveAll(context, works.map { if (it.id == workId) updated else it })
    }

    @Synchronized
    fun addManualBinding(context: Context, workId: String, trackKey: String, relativePath: String): Work? {
        val works = loadAll(context)
        val old = works.firstOrNull { it.id == workId } ?: return null
        if (old.subtitles.none { it.relativePath == relativePath }) return null
        val updated = old.copy(manualBindings = old.manualBindings + (trackKey to relativePath))
        saveAll(context, works.map { if (it.id == workId) updated else it })
        return updated
    }

    @Synchronized
    fun clearManualBinding(context: Context, workId: String, trackKey: String): Work? {
        val works = loadAll(context)
        val old = works.firstOrNull { it.id == workId } ?: return null
        val updated = old.copy(manualBindings = old.manualBindings - trackKey)
        saveAll(context, works.map { if (it.id == workId) updated else it })
        return updated
    }

    /** Renames a work without replacing other concurrently changed fields. */
    @Synchronized
    fun rename(context: Context, workId: String, name: String): Boolean {
        val works = loadAll(context)
        if (works.none { it.id == workId }) return false
        saveAll(context, works.map { if (it.id == workId) it.copy(name = name) else it })
        return true
    }

    /** Records the ordinary daily action "start following this work" for the recent shelf. */
    @Synchronized
    fun recordListened(context: Context, workId: String, nowMs: Long = System.currentTimeMillis()): Work? {
        val works = loadAll(context)
        val old = works.firstOrNull { it.id == workId } ?: return null
        val updated = old.copy(lastListenedAtMs = maxOf(old.lastListenedAtMs, nowMs))
        if (updated == old) return old
        saveAll(context, works.map { if (it.id == workId) updated else it })
        return updated
    }

    /** Toggles a user-chosen pin, allowing frequently used works to stay at the front. */
    @Synchronized
    fun togglePinned(context: Context, workId: String, nowMs: Long = System.currentTimeMillis()): Work? {
        val works = loadAll(context)
        val old = works.firstOrNull { it.id == workId } ?: return null
        val updated = old.copy(pinnedAtMs = if (old.pinnedAtMs > 0L) 0L else nowMs.coerceAtLeast(1L))
        saveAll(context, works.map { if (it.id == workId) updated else it })
        return updated
    }

    fun worksUiPreferences(context: Context): WorksUiPreferences {
        val prefs = preferences(context)
        return WorksUiPreferences(
            sortMode = prefs.getString(KEY_WORKS_SORT, null),
            viewMode = prefs.getString(KEY_WORKS_VIEW, null),
            selectedCollectionId = prefs.getString(KEY_WORKS_COLLECTION, null),
        )
    }

    fun saveWorksUiPreferences(context: Context, value: WorksUiPreferences) {
        preferences(context).edit()
            .putString(KEY_WORKS_SORT, value.sortMode)
            .putString(KEY_WORKS_VIEW, value.viewMode)
            .apply { if (value.selectedCollectionId == null) remove(KEY_WORKS_COLLECTION) else putString(KEY_WORKS_COLLECTION, value.selectedCollectionId) }
            .apply()
    }

    @Synchronized
    fun createWithGallery(context: Context, work: Work, images: List<ByteArray>): Work {
        val created = persistGalleryBytes(context, images)
        val prepared = normalizeWorks(listOf(work)).single().copy(galleryFiles = created)
        try {
            val works = loadAll(context)
            saveAll(context, works.filterNot { it.id == prepared.id } + prepared)
        } catch (e: Exception) {
            created.forEach { deleteCoverFile(context, it) }
            throw e
        }
        return prepared
    }

    /** Appends images to the gallery while leaving the current cover unchanged. */
    @Synchronized
    fun addGalleryImages(context: Context, workId: String, images: List<ByteArray>): Work? {
        val works = loadAll(context)
        val old = works.firstOrNull { it.id == workId } ?: return null
        if (images.isEmpty()) return old
        require(old.galleryFiles.size + images.size <= MAX_GALLERY_IMAGES) {
            "一个作品最多保留 $MAX_GALLERY_IMAGES 张图片"
        }
        val existingBytes = old.galleryFiles.sumOf { coverFile(context, it)?.length() ?: 0L }
        val addedBytes = images.sumOf { it.size.toLong() }
        require(existingBytes + addedBytes <= MAX_GALLERY_TOTAL_BYTES) {
            "一个作品的图库总大小不能超过 ${MAX_GALLERY_TOTAL_BYTES / (1024 * 1024)} MB"
        }
        val created = persistGalleryBytes(context, images)
        val updated = old.copy(galleryFiles = old.galleryFiles + created)
        try {
            saveAll(context, works.map { if (it.id == workId) updated else it })
        } catch (e: Exception) {
            created.forEach { deleteCoverFile(context, it) }
            throw e
        }
        return updated
    }

    /** Selects one existing gallery image as the work's cover. */
    @Synchronized
    fun setGalleryCover(context: Context, workId: String, imageName: String): Work? {
        val works = loadAll(context)
        val old = works.firstOrNull { it.id == workId } ?: return null
        if (imageName !in old.galleryFiles) return null
        if (old.coverFile == imageName) return old
        val updated = old.copy(coverFile = imageName)
        saveAll(context, works.map { if (it.id == workId) updated else it })
        return updated
    }

    /** Moves one image by one or more positions without changing the chosen cover. */
    @Synchronized
    fun moveGalleryImage(context: Context, workId: String, imageName: String, delta: Int): Work? {
        val works = loadAll(context)
        val old = works.firstOrNull { it.id == workId } ?: return null
        if (imageName !in old.galleryFiles) return null
        val reordered = moveGalleryItem(old.galleryFiles, imageName, delta)
        if (reordered == old.galleryFiles) return old
        val updated = old.copy(galleryFiles = reordered)
        saveAll(context, works.map { if (it.id == workId) updated else it })
        return updated
    }

    /**
     * Removes an image from this app's private gallery only. Removing the
     * current cover promotes its next (or previous) neighbour automatically.
     */
    @Synchronized
    fun removeGalleryImage(context: Context, workId: String, imageName: String): Work? {
        val works = loadAll(context)
        val old = works.firstOrNull { it.id == workId } ?: return null
        val index = old.galleryFiles.indexOf(imageName)
        if (index < 0) return null
        val remaining = old.galleryFiles.filterIndexed { at, _ -> at != index }
        val updated = old.copy(
            galleryFiles = remaining,
            coverFile = coverAfterGalleryRemoval(old.coverFile, old.galleryFiles, index),
        )
        saveAll(context, works.map { if (it.id == workId) updated else it })
        deleteCoverFile(context, imageName)
        return updated
    }

    private fun persistGalleryBytes(context: Context, images: List<ByteArray>): List<String> {
        require(images.size <= MAX_GALLERY_IMAGES) { "一个作品最多保留 $MAX_GALLERY_IMAGES 张图片" }
        require(images.sumOf { it.size.toLong() } <= MAX_GALLERY_TOTAL_BYTES) { "图库图片总大小过大" }
        require(images.all { it.isNotEmpty() && it.size <= MAX_GALLERY_IMAGE_BYTES }) { "图片为空或超过大小限制" }
        val dir = File(context.filesDir, COVERS_DIR).apply { mkdirs() }
        val created = mutableListOf<String>()
        try {
            images.forEach { bytes ->
                val name = "${UUID.randomUUID()}.img"
                writeBytesAtomically(File(dir, name), bytes)
                created += name
            }
        } catch (e: Exception) {
            created.forEach { deleteCoverFile(context, it) }
            throw e
        }
        return created
    }

    fun coverFile(context: Context, coverName: String): File? {
        val safeName = File(coverName).name
        if (safeName != coverName) return null
        return File(File(context.filesDir, COVERS_DIR), safeName).takeIf { it.isFile }
    }

    private fun deleteCoverFile(context: Context, coverName: String) {
        coverFile(context, coverName)?.delete()
    }

    fun activeWorkId(context: Context): String? {
        val value = preferences(context).getString(KEY_ACTIVE_WORK_ID, null)
        return value?.takeIf { it.isNotBlank() }
    }

    fun setActiveWorkId(context: Context, workId: String?) {
        preferences(context).edit().apply {
            if (workId == null) remove(KEY_ACTIVE_WORK_ID) else putString(KEY_ACTIVE_WORK_ID, workId)
        }.apply()
    }

    fun clearActiveWork(context: Context) {
        // Ending a follow can happen in onDestroy/onTaskRemoved, right before
        // Android reclaims the process. Commit synchronously so a queued
        // SharedPreferences write cannot be lost with that process.
        preferences(context).edit().remove(KEY_ACTIVE_WORK_ID).commit()
    }

    fun activeWork(context: Context): Work? {
        val id = activeWorkId(context) ?: return null
        return loadAll(context).firstOrNull { it.id == id }
    }

    fun activeWorkRevision(context: Context): Long =
        File(context.filesDir, FILE_NAME).lastModified()

    private fun preferences(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun Work.toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("coverFile", coverFile ?: JSONObject.NULL)
        put("galleryFiles", JSONArray(galleryFiles))
        put("folderUri", folderUri ?: JSONObject.NULL)
        put("createdAtMs", createdAtMs)
        put("lastListenedAtMs", lastListenedAtMs)
        put("pinnedAtMs", pinnedAtMs)
        put(
            "subtitles",
            JSONArray().apply {
                subtitles.forEach { subtitle ->
                    put(
                        JSONObject().apply {
                            put("fileName", subtitle.fileName)
                            put("relativePath", subtitle.relativePath)
                            put("text", subtitle.text)
                        },
                    )
                }
            },
        )
        put(
            "manualBindings",
            JSONObject().apply {
                manualBindings.forEach { (key, value) -> put(key, value) }
            },
        )
    }

    private fun JSONObject.toWork(): Work {
        val subtitles = mutableListOf<WorkSubtitle>()
        optJSONArray("subtitles")?.let { array ->
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                subtitles += WorkSubtitle(
                    fileName = item.optString("fileName"),
                    relativePath = item.optString("relativePath"),
                    text = item.optString("text"),
                )
            }
        }
        val bindings = mutableMapOf<String, String>()
        optJSONObject("manualBindings")?.let { objectValue ->
            objectValue.keys().forEach { key ->
                val target = objectValue.optString(key)
                if (target.isNotEmpty()) bindings[key] = target
            }
        }
        return Work(
            id = optString("id"),
            name = optString("name").takeIf { it.isNotBlank() } ?: "未命名作品",
            coverFile = optString("coverFile").takeIf { it.isNotBlank() && !isNull("coverFile") },
            galleryFiles = buildList {
                optJSONArray("galleryFiles")?.let { array ->
                    for (index in 0 until array.length()) {
                        array.optString(index).takeIf { it.isNotBlank() }?.let(::add)
                    }
                }
            },
            folderUri = optString("folderUri").takeIf { it.isNotBlank() && !isNull("folderUri") },
            subtitles = subtitles.filter { it.relativePath.isNotBlank() }.distinctBy { it.relativePath },
            manualBindings = bindings.filterValues { target -> subtitles.any { it.relativePath == target } },
            createdAtMs = optLong("createdAtMs"),
            lastListenedAtMs = optLong("lastListenedAtMs").coerceAtLeast(0L),
            pinnedAtMs = optLong("pinnedAtMs").coerceAtLeast(0L),
        )
    }
}

/**
 * Repairs persisted data that a provider or a hand-edited backup may have
 * left with ambiguous identifiers. Valid entries keep their identity.
 */
internal fun normalizeWorks(works: List<Work>): List<Work> {
    val ids = mutableSetOf<String>()
    return works.map { work ->
        val subtitles = work.subtitles
            .filter { it.relativePath.isNotBlank() }
            .distinctBy { it.relativePath }
        val validPaths = subtitles.mapTo(mutableSetOf()) { it.relativePath }
        val id = work.id.takeIf { it.isNotBlank() && it !in ids } ?: UUID.randomUUID().toString()
        ids += id
        val gallery = normalizedGalleryFiles(work.coverFile, work.galleryFiles)
        val cover = work.coverFile?.takeIf { it in gallery }
        work.copy(
            id = id,
            coverFile = cover,
            galleryFiles = gallery,
            subtitles = subtitles,
            manualBindings = work.manualBindings.filterValues { it in validPaths },
            lastListenedAtMs = work.lastListenedAtMs.coerceAtLeast(0L),
            pinnedAtMs = work.pinnedAtMs.coerceAtLeast(0L),
        )
    }
}

/**
 * Writes a private library file through a same-directory temporary file and
 * atomic rename, so a process death cannot leave a half-written works.json.
 */
internal fun writeTextAtomically(target: File, content: String) {
    writeBytesAtomically(target, content.toByteArray(Charsets.UTF_8))
}

internal fun writeBytesAtomically(target: File, bytes: ByteArray) {
    val directory = target.parentFile ?: throw IOException("文件没有父目录：${target.absolutePath}")
    if (!directory.isDirectory && !directory.mkdirs()) {
        throw IOException("无法创建文件夹：${directory.absolutePath}")
    }
    val temporary = File.createTempFile(".${target.name}.", ".tmp", directory)
    try {
        FileOutputStream(temporary).use { output ->
            output.write(bytes)
            output.flush()
            output.fd.sync()
        }
        try {
            Files.move(
                temporary.toPath(),
                target.toPath(),
                StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING,
            )
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(
                temporary.toPath(),
                target.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
            )
        }
    } finally {
        if (temporary.exists()) temporary.delete()
    }
}
