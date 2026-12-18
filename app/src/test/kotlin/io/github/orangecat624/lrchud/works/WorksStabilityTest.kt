// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.works

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorksStabilityTest {
    @Test
    fun invalidAndDuplicateWorkIdsAreRepairedWithoutRenamingValidOnes() {
        val works = listOf(
            Work(id = "", name = "missing id"),
            Work(id = "kept", name = "first"),
            Work(id = "kept", name = "duplicate"),
        )

        val normalized = normalizeWorks(works)

        assertEquals("kept", normalized[1].id)
        assertTrue(normalized.all { it.id.isNotBlank() })
        assertEquals(3, normalized.map { it.id }.toSet().size)
        assertNotEquals(normalized[0].id, normalized[2].id)
        assertEquals(listOf("missing id", "first", "duplicate"), normalized.map { it.name })
    }

    @Test
    fun duplicateSubtitlePathsAndDanglingManualBindingsAreRemoved() {
        val works = listOf(
            Work(
                id = "w",
                name = "work",
                subtitles = listOf(
                    WorkSubtitle("a.lrc", "chapter/a.lrc", "first"),
                    WorkSubtitle("a copy.lrc", "chapter/a.lrc", "duplicate"),
                    WorkSubtitle("b.vtt", "chapter/b.vtt", "second"),
                ),
                manualBindings = mapOf(
                    "track-a" to "chapter/a.lrc",
                    "track-b" to "chapter/missing.lrc",
                ),
            ),
        )

        val work = normalizeWorks(works).single()

        assertEquals(listOf("chapter/a.lrc", "chapter/b.vtt"), work.subtitles.map { it.relativePath })
        assertEquals("first", work.subtitles.first().text)
        assertEquals(mapOf("track-a" to "chapter/a.lrc"), work.manualBindings)
    }

    @Test
    fun duplicateSafDisplayNamesBecomeStableUniquePaths() {
        val used = mutableSetOf<String>()

        assertEquals("chapter/a.lrc", uniqueRelativePath("chapter/a.lrc", used))
        assertEquals("chapter/a (2).lrc", uniqueRelativePath("chapter/a.lrc", used))
        assertEquals("chapter/a (3).lrc", uniqueRelativePath("chapter/a.lrc", used))
        assertEquals(
            "chapter/no-extension (2)",
            uniqueRelativePath("chapter/no-extension", mutableSetOf("chapter/no-extension")),
        )
    }

    @Test
    fun scannedNamesCannotInjectExtraPathSeparators() {
        assertEquals("a／b＼c.lrc", sanitizeScannedName("a/b\\c.lrc"))
    }
}
