// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.works

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkGalleryRulesTest {
    @Test
    fun legacyCoverBecomesFirstGalleryImageWithoutDuplication() {
        assertEquals(listOf("legacy.img"), normalizedGalleryFiles("legacy.img", emptyList()))
        assertEquals(
            listOf("b.img", "legacy.img", "c.img"),
            normalizedGalleryFiles("legacy.img", listOf("b.img", "legacy.img", "c.img", "b.img")),
        )
        assertEquals(
            listOf("a.img", "cover.img"),
            normalizedGalleryFiles("cover.img", listOf("a.img", "cover.img")),
        )
    }

    @Test
    fun normalizationKeepsOnlyAValidCoverInsideTheGallery() {
        val normalized = normalizeWorks(
            listOf(
                Work(
                    id = "w",
                    name = "work",
                    coverFile = "old.img",
                    galleryFiles = listOf("../other.img", "old.img", "new.img", "new.img", ""),
                ),
            ),
        ).single()

        assertEquals("old.img", normalized.coverFile)
        assertEquals(listOf("old.img", "new.img"), normalized.galleryFiles)
    }

    @Test
    fun bonusPagesSortNaturally() {
        val sorted = listOf(
            "特典10.jpg",
            "特典2.jpg",
            "特典1.jpg",
            "sample/02.png",
            "sample/1.png",
        ).sortedWith(::compareGalleryPaths)

        assertEquals(
            listOf("sample/1.png", "sample/02.png", "特典1.jpg", "特典2.jpg", "特典10.jpg"),
            sorted,
        )
    }

    @Test
    fun movementStopsAtGalleryEdgesAndPreservesAllItems() {
        val items = listOf("a", "b", "c")
        assertEquals(listOf("b", "a", "c"), moveGalleryItem(items, "a", 1))
        assertEquals(items, moveGalleryItem(items, "a", -1))
        assertEquals(items, moveGalleryItem(items, "c", 1))
        assertEquals(items, moveGalleryItem(items, "missing", 1))
        assertEquals(setOf("a", "b", "c"), moveGalleryItem(items, "a", 1).toSet())
    }

    @Test
    fun removingTheCoverPromotesItsNeighbourAndLastImageClearsCover() {
        val items = listOf("a", "b", "c")
        assertEquals("b", coverAfterGalleryRemoval("a", items, 0))
        assertEquals("c", coverAfterGalleryRemoval("b", items, 1))
        assertEquals("b", coverAfterGalleryRemoval("c", items, 2))
        assertEquals("b", coverAfterGalleryRemoval("a", listOf("a", "b"), 0))
        assertEquals("a", coverAfterGalleryRemoval("b", listOf("a", "b"), 1))
        assertNull(coverAfterGalleryRemoval("a", listOf("a"), 0))
        assertNull(coverAfterGalleryRemoval(null, items, 0))
        assertEquals("c", coverAfterGalleryRemoval("c", items, 0))
    }

    @Test
    fun galleryCandidateRulesDistinguishImagesFromSubtitlesAndHiddenFiles() {
        assertTrue(isGalleryImageCandidate("特典1.JPG", null))
        assertTrue(isGalleryImageCandidate("bonus.webp", "application/octet-stream"))
        assertTrue(isGalleryImageCandidate("bonus.heic", null))
        assertTrue(isGalleryImageCandidate("picture-without-extension", "image/png"))
        assertFalse(isGalleryImageCandidate("chapter.lrc", "text/plain"))
        assertFalse(isGalleryImageCandidate("cover.svg", "image/svg+xml"))
        assertFalse(isGalleryImageCandidate(".hidden.jpg", "image/jpeg"))
    }

    @Test
    fun galleryFileNamesCannotEscapeThePrivateDirectory() {
        assertTrue(isSafeGalleryFileName("abc-123.img"))
        assertFalse(isSafeGalleryFileName("../secret"))
        assertFalse(isSafeGalleryFileName("folder/image"))
        assertFalse(isSafeGalleryFileName("folder\\image"))
        assertFalse(isSafeGalleryFileName(""))
        assertFalse(isSafeGalleryFileName(" padded.img "))
    }
}
