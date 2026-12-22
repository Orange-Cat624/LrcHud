// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.works

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkLibraryViewsTest {
    private fun work(
        id: String,
        name: String = id,
        added: Long = 0L,
        listened: Long = 0L,
        pinned: Long = 0L,
    ) = Work(id = id, name = name, createdAtMs = added, lastListenedAtMs = listened, pinnedAtMs = pinned)

    @Test
    fun recentShelfOnlyContainsTheFiveLastListenedWorks() {
        val works = listOf(
            work("never", listened = 0L),
            work("old", listened = 10L),
            work("tie-b", name = "Beta", listened = 20L),
            work("tie-a", name = "Alpha", listened = 20L),
            work("latest", listened = 50L),
            work("middle", listened = 30L),
            work("early", listened = 15L),
        )
        assertEquals(listOf("latest", "middle", "tie-a", "tie-b", "early"), recentWorks(works).map { it.id })
        assertEquals(listOf("latest", "middle"), recentWorks(works, limit = 2).map { it.id })
        assertTrue(recentWorks(works).none { it.id == "never" })
    }

    @Test
    fun scopedBrowsingSupportsMultipleMembershipAndUncategorized() {
        val a = work("a")
        val b = work("b")
        val c = work("c")
        val collections = listOf(
            WorkCollection("calm", "助眠", listOf("a", "b")),
            WorkCollection("story", "剧情", listOf("b")),
        )
        assertEquals(listOf("a", "b"), worksInCollection(listOf(a, b, c), collections, "calm").map { it.id })
        assertEquals(listOf("b"), worksInCollection(listOf(a, b, c), collections, "story").map { it.id })
        assertEquals(listOf("c"), worksInCollection(listOf(a, b, c), collections, UNCATEGORIZED_COLLECTION_KEY).map { it.id })
        assertEquals(listOf("a", "b", "c"), worksInCollection(listOf(a, b, c), collections, null).map { it.id })
        assertEquals(listOf("助眠", "剧情"), workCollectionNames(b, collections))
        assertTrue(isUncategorized(c, collections))
        assertFalse(isUncategorized(a, collections))
        assertTrue(worksInCollection(listOf(a, b, c), collections, "deleted").isEmpty())
    }

    @Test
    fun searchAndScopeFeedEachSortModeAndPinnedWorksStayFirst() {
        val works = listOf(
            work("z-old", "Zeta", added = 10L, listened = 0L),
            work("alpha-new", "alpha", added = 30L, listened = 10L),
            work("beta-listened", "Beta", added = 20L, listened = 40L),
            work("pinned", "Gamma", added = 1L, listened = 2L, pinned = 99L),
        )
        val all = listOf(WorkCollection("groups", "收藏", listOf("z-old", "alpha-new")))

        assertEquals(
            listOf("pinned", "alpha-new", "beta-listened", "z-old"),
            filterAndSortWorks(works, all, null, "", WorksSortMode.RECENT_ADDED).map { it.id },
        )
        assertEquals(
            listOf("pinned", "beta-listened", "alpha-new", "z-old"),
            filterAndSortWorks(works, all, null, "", WorksSortMode.LAST_LISTENED).map { it.id },
        )
        assertEquals(
            listOf("pinned", "alpha-new", "beta-listened", "z-old"),
            filterAndSortWorks(works, all, null, "", WorksSortMode.TITLE).map { it.id },
        )
        assertEquals(
            listOf("alpha-new"),
            filterAndSortWorks(works, all, "groups", " ALPHA ", WorksSortMode.TITLE).map { it.id },
        )
        assertEquals(
            listOf("beta-listened", "z-old"),
            filterAndSortWorks(works, all, null, " ET ", WorksSortMode.RECENT_ADDED).map { it.id },
        )
    }

    @Test
    fun collectionNamesAreSanitizedAndUnknownWorkIdsAreDropped() {
        val normalized = normalizeCollections(
            listOf(
                WorkCollection("calm", "  助眠   循环  ", listOf("a", "gone", "a")),
                WorkCollection("blank", "   ", listOf("a")),
                WorkCollection("story", "剧情", listOf("b")),
            ),
            validWorkIds = setOf("a", "b"),
        )
        assertEquals(listOf("助眠 循环", "剧情"), normalized.map { it.name })
        assertEquals(listOf("a"), normalized.first().workIds)
        assertEquals(listOf("b"), normalized.last().workIds)
        assertEquals(setOf("calm", "story"), normalized.map { it.id }.toSet())
        assertTrue(normalizeCollections(emptyList(), setOf("a")).isEmpty())
    }

    @Test
    fun viewPreferencesRoundTripAndUnknownValuesFallBackSafely() {
        assertEquals(WorksSortMode.RECENT_ADDED, WorksSortMode.fromKey(WorksUiPreferences().sortMode))
        assertEquals(WorksSortMode.RECENT_ADDED, WorksSortMode.fromKey("unknown"))
        assertEquals(WorksSortMode.LAST_LISTENED, WorksSortMode.fromKey(WorksSortMode.LAST_LISTENED.key))
        assertEquals(WorksSortMode.TITLE, WorksSortMode.fromKey(WorksSortMode.TITLE.key))
        assertEquals(WorksViewMode.LIST, WorksViewMode.fromKey(null))
        assertEquals(WorksViewMode.LIST, WorksViewMode.fromKey("other"))
        assertEquals(WorksViewMode.GRID, WorksViewMode.fromKey(WorksViewMode.GRID.key))
    }
}
