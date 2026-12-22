// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.works

import java.util.Locale

const val RECENT_LISTENING_LIMIT = 5
const val UNCATEGORIZED_COLLECTION_KEY = "__uncategorized__"

enum class WorksViewMode(val key: String) {
    LIST("list"),
    GRID("grid");

    companion object {
        fun fromKey(value: String?): WorksViewMode = entries.firstOrNull { it.key == value } ?: LIST
    }
}

enum class WorksSortMode(val key: String, val label: String) {
    RECENT_ADDED("added", "最近添加"),
    LAST_LISTENED("listened", "最近听过"),
    TITLE("title", "名称 A–Z");

    companion object {
        fun fromKey(value: String?): WorksSortMode = entries.firstOrNull { it.key == value } ?: RECENT_ADDED
    }
}

/** Only the UI mode is remembered in SharedPreferences; no user content leaves works.json. */
data class WorksUiPreferences(
    val sortMode: String? = null,
    val viewMode: String? = null,
    val selectedCollectionId: String? = null,
)

/** Most recently followed five works. Zero means never recorded and is not shown as a recent item. */
internal fun recentWorks(works: List<Work>, limit: Int = RECENT_LISTENING_LIMIT): List<Work> =
    works.asSequence()
        .filter { it.lastListenedAtMs > 0L }
        .sortedWith(compareByDescending<Work> { it.lastListenedAtMs }.thenBy { it.name.lowercase(Locale.ROOT) }.thenBy { it.id })
        .take(limit)
        .toList()

/** True when [work] belongs to at least one known collection. */
internal fun isUncategorized(work: Work, collections: List<WorkCollection>): Boolean =
    collections.none { work.id in it.workIds }

internal fun worksInCollection(works: List<Work>, collections: List<WorkCollection>, collectionId: String?): List<Work> {
    if (collectionId == null) return works
    if (collectionId == UNCATEGORIZED_COLLECTION_KEY) return works.filter { isUncategorized(it, collections) }
    val collection = collections.firstOrNull { it.id == collectionId } ?: return emptyList()
    return works.filter { it.id in collection.workIds }
}

internal fun workCollectionNames(work: Work, collections: List<WorkCollection>): List<String> =
    collections.filter { work.id in it.workIds }.map { it.name }

/**
 * The full-library query. Pinned works stay first; the chosen sort only orders everyone else.
 * Search is case-insensitive and ignores surrounding whitespace.
 */
internal fun filterAndSortWorks(
    works: List<Work>,
    collections: List<WorkCollection>,
    selectedCollectionId: String?,
    query: String,
    sortMode: WorksSortMode,
): List<Work> {
    val needle = query.trim().lowercase(Locale.ROOT)
    val scoped = worksInCollection(works, collections, selectedCollectionId)
        .filter { needle.isEmpty() || it.name.lowercase(Locale.ROOT).contains(needle) }
    val pinOrder = compareByDescending<Work> { it.pinnedAtMs > 0L }.thenByDescending { it.pinnedAtMs }
    val primary = when (sortMode) {
        WorksSortMode.RECENT_ADDED -> compareByDescending<Work> { it.createdAtMs }
        WorksSortMode.LAST_LISTENED -> compareByDescending<Work> { it.lastListenedAtMs }.thenByDescending { it.createdAtMs }
        WorksSortMode.TITLE -> compareBy<Work> { it.name.lowercase(Locale.ROOT) }.thenByDescending { it.createdAtMs }
    }
    return scoped.sortedWith(pinOrder.then(primary).thenBy { it.id })
}
