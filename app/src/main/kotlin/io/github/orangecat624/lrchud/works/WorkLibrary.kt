// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.works

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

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
    val folderUri: String? = null,
    val subtitles: List<WorkSubtitle> = emptyList(),
    val manualBindings: Map<String, String> = emptyMap(),
    val createdAtMs: Long = 0L,
)

object WorkLibraryStore {
    private const val FILE_NAME = "works.json"
    private const val PREFS_NAME = "work_library"
    private const val KEY_ACTIVE_WORK_ID = "active_work_id"
    private const val COVERS_DIR = "work-covers"

    @Synchronized
    fun loadAll(context: Context): List<Work> {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.isFile) return emptyList()
        return runCatching {
            val root = JSONObject(file.readText(Charsets.UTF_8))
            val array = root.optJSONArray("works") ?: return emptyList()
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    add(item.toWork())
                }
            }
        }.getOrDefault(emptyList())
    }

    @Synchronized
    fun saveAll(context: Context, works: List<Work>) {
        val array = JSONArray()
        works.forEach { array.put(it.toJson()) }
        val root = JSONObject().put("version", 1).put("works", array)
        File(context.filesDir, FILE_NAME).writeText(root.toString(), Charsets.UTF_8)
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
        removed?.coverFile?.let { deleteCoverFile(context, it) }
        if (activeWorkId(context) == workId) {
            setActiveWorkId(context, null)
        }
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

    @Synchronized
    fun saveCover(context: Context, workId: String, bytes: ByteArray): String {
        val dir = File(context.filesDir, COVERS_DIR).apply { mkdirs() }
        val name = "${workId}-${System.currentTimeMillis()}.img"
        File(dir, name).writeBytes(bytes)
        return name
    }

    fun coverFile(context: Context, coverName: String): File? {
        val safeName = File(coverName).name
        if (safeName != coverName) return null
        return File(File(context.filesDir, COVERS_DIR), safeName).takeIf { it.isFile }
    }

    @Synchronized
    fun deleteCover(context: Context, coverName: String) {
        deleteCoverFile(context, coverName)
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
        setActiveWorkId(context, null)
    }

    fun activeWork(context: Context): Work? {
        val id = activeWorkId(context) ?: return null
        return loadAll(context).firstOrNull { it.id == id }
    }

    private fun preferences(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun Work.toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("coverFile", coverFile ?: JSONObject.NULL)
        put("folderUri", folderUri ?: JSONObject.NULL)
        put("createdAtMs", createdAtMs)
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
            folderUri = optString("folderUri").takeIf { it.isNotBlank() && !isNull("folderUri") },
            subtitles = subtitles.filter { it.relativePath.isNotBlank() },
            manualBindings = bindings,
            createdAtMs = optLong("createdAtMs"),
        )
    }
}
