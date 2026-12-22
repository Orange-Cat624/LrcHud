// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.works

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/** A user-named, user-managed set of works. Membership never copies or owns the work itself. */
data class WorkCollection(
    val id: String,
    val name: String,
    val workIds: List<String> = emptyList(),
    val createdAtMs: Long = 0L,
)

internal const val MAX_COLLECTION_NAME_CHARS = 32

/** Same trimming rule is used before save and when reading a possibly hand-edited backup. */
internal fun cleanCollectionName(raw: String): String =
    raw.trim().replace(Regex("\\s+"), " ").take(MAX_COLLECTION_NAME_CHARS)

internal fun normalizeCollections(
    collections: List<WorkCollection>,
    validWorkIds: Set<String>,
): List<WorkCollection> {
    val ids = mutableSetOf<String>()
    return collections.mapNotNull { collection ->
        val name = cleanCollectionName(collection.name)
        if (name.isEmpty()) return@mapNotNull null
        val id = collection.id.takeIf { it.isNotBlank() && it !in ids } ?: UUID.randomUUID().toString()
        ids += id
        collection.copy(
            id = id,
            name = name,
            workIds = collection.workIds.filter { it in validWorkIds }.distinct(),
            createdAtMs = collection.createdAtMs.coerceAtLeast(0L),
        )
    }
}

/**
 * Collections are deliberately separate from works.json. A work can belong to any number of
 * collections; removing a label or a whole collection only edits this file. Deleting a work is
 * the only operation that also prunes its id from every collection.
 */
object WorkCollectionStore {
    private const val FILE_NAME = "collections.json"
    private const val BACKUP_FILE_NAME = "collections.json.bak"
    private const val VERSION = 1

    @Synchronized
    fun loadAll(context: Context): List<WorkCollection> {
        val directory = context.filesDir
        val parsed = parseFile(File(directory, FILE_NAME)) ?: parseFile(File(directory, BACKUP_FILE_NAME))
            ?: return emptyList()
        val valid = WorkLibraryStore.loadAll(context).mapTo(mutableSetOf()) { it.id }
        return normalizeCollections(parsed, valid)
    }

    private fun parseFile(file: File): List<WorkCollection>? {
        if (!file.isFile) return null
        return runCatching {
            val root = JSONObject(file.readText(Charsets.UTF_8))
            if (root.optInt("version", -1) != VERSION) return@runCatching null
            val array = root.optJSONArray("collections") ?: return@runCatching null
            buildList<WorkCollection> {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val works = mutableListOf<String>()
                    item.optJSONArray("workIds")?.let { ids ->
                        for (j in 0 until ids.length()) {
                            ids.optString(j).takeIf { it.isNotBlank() }?.let(works::add)
                        }
                    }
                    add(
                        WorkCollection(
                            id = item.optString("id"),
                            name = item.optString("name"),
                            workIds = works,
                            createdAtMs = item.optLong("createdAtMs").coerceAtLeast(0L),
                        ),
                    )
                }
            }
        }.getOrNull()
    }

    @Synchronized
    private fun loadRaw(context: Context): List<WorkCollection> {
        val directory = context.filesDir
        val parsed = parseFile(File(directory, FILE_NAME)) ?: parseFile(File(directory, BACKUP_FILE_NAME))
            ?: return emptyList()
        val valid = WorkLibraryStore.loadAll(context).mapTo(mutableSetOf()) { it.id }
        return normalizeCollections(parsed, valid)
    }

    @Synchronized
    private fun saveAll(context: Context, collections: List<WorkCollection>) {
        val safe = normalizeCollections(collections, WorkLibraryStore.loadAll(context).mapTo(mutableSetOf()) { it.id })
        val array = JSONArray()
        safe.forEach { collection ->
            array.put(
                JSONObject()
                    .put("id", collection.id)
                    .put("name", collection.name)
                    .put("workIds", JSONArray(collection.workIds))
                    .put("createdAtMs", collection.createdAtMs),
            )
        }
        val text = JSONObject().put("version", VERSION).put("collections", array).toString()
        val directory = context.filesDir
        writeTextAtomically(File(directory, FILE_NAME), text)
        runCatching { writeTextAtomically(File(directory, BACKUP_FILE_NAME), text) }
    }

    @Synchronized
    fun create(context: Context, rawName: String, nowMs: Long = System.currentTimeMillis()): WorkCollection {
        val name = cleanCollectionName(rawName)
        require(name.isNotEmpty()) { "请输入收藏夹名称" }
        val existing = loadRaw(context).filter { it.name.equals(name, ignoreCase = true) }
        require(existing.isEmpty()) { "已经有一个同名的收藏夹" }
        val item = WorkCollection(UUID.randomUUID().toString(), name, createdAtMs = nowMs)
        saveAll(context, loadRaw(context) + item)
        return item
    }

    @Synchronized
    fun rename(context: Context, id: String, rawName: String): WorkCollection {
        val name = cleanCollectionName(rawName)
        require(name.isNotEmpty()) { "请输入收藏夹名称" }
        val all = loadRaw(context)
        require(all.any { it.id == id }) { "这个收藏夹已不存在" }
        require(all.none { it.id != id && it.name.equals(name, ignoreCase = true) }) { "已经有一个同名的收藏夹" }
        val updated = all.first { it.id == id }.copy(name = name)
        saveAll(context, all.map { if (it.id == id) updated else it })
        return updated
    }

    /** Removes only the named collection. Works, subtitles and pictures stay untouched. */
    @Synchronized
    fun delete(context: Context, id: String) {
        saveAll(context, loadRaw(context).filterNot { it.id == id })
    }

    /** Makes [selectedIds] exactly the set of collection labels attached to one work. */
    @Synchronized
    fun setMemberships(context: Context, workId: String, selectedIds: Set<String>) {
        val all = loadRaw(context)
        val knownIds = all.mapTo(mutableSetOf()) { it.id }
        val selected = selectedIds.filterTo(mutableSetOf()) { it in knownIds }
        val updated = all.map { collection ->
            val has = workId in collection.workIds
            val shouldHave = collection.id in selected
            when {
                shouldHave && !has -> collection.copy(workIds = collection.workIds + workId)
                !shouldHave && has -> collection.copy(workIds = collection.workIds - workId)
                else -> collection
            }
        }
        saveAll(context, updated)
    }

    @Synchronized
    fun addWorks(context: Context, collectionId: String, workIds: Set<String>) {
        val all = loadRaw(context)
        val existingIds = WorkLibraryStore.loadAll(context).mapTo(mutableSetOf()) { it.id }
        val additions = workIds.filterTo(mutableSetOf()) { it in existingIds }
        val updated = all.map { collection ->
            if (collection.id == collectionId) collection.copy(workIds = (collection.workIds + additions).distinct()) else collection
        }
        if (updated != all) saveAll(context, updated)
    }

    @Synchronized
    fun removeWorks(context: Context, collectionId: String, workIds: Set<String>) {
        val all = loadRaw(context)
        val updated = all.map { collection ->
            if (collection.id == collectionId) collection.copy(workIds = collection.workIds.filterNot { it in workIds }) else collection
        }
        if (updated != all) saveAll(context, updated)
    }

    @Synchronized
    fun removeWorkFromAll(context: Context, workId: String) {
        val all = loadRaw(context)
        if (all.none { workId in it.workIds }) return
        saveAll(context, all.map { collection -> collection.copy(workIds = collection.workIds.filterNot { it == workId }) })
    }
}
