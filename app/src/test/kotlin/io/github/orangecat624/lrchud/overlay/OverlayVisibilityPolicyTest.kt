// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.overlay

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OverlayVisibilityPolicyTest {
    @Test
    fun loadedDocumentShowsWindowBeforeFirstLyric() {
        assertTrue(
            shouldShowOverlayWindow(
                hasDisplayablePlayback = true,
                hasDocument = true,
                awaitingSubtitle = false,
            ),
        )
    }

    @Test
    fun loadedDocumentShowsWindowDuringAmbientOnlyPassage() {
        // A timed blank clearing line still leaves a loaded document. It may
        // clear the text, but must not hide the overlay window.
        assertTrue(
            shouldShowOverlayWindow(
                hasDisplayablePlayback = true,
                hasDocument = true,
                awaitingSubtitle = false,
            ),
        )
    }

    @Test
    fun chapterSwitchKeepsWindowWhileNextSubtitleIsParsed() {
        assertTrue(
            shouldShowOverlayWindow(
                hasDisplayablePlayback = true,
                hasDocument = false,
                awaitingSubtitle = true,
            ),
        )
    }

    @Test
    fun noPlaybackHidesWindowEvenIfDocumentExists() {
        assertFalse(
            shouldShowOverlayWindow(
                hasDisplayablePlayback = false,
                hasDocument = true,
                awaitingSubtitle = false,
            ),
        )
    }

    @Test
    fun withoutDocumentOrPendingSubtitleWindowHides() {
        assertFalse(
            shouldShowOverlayWindow(
                hasDisplayablePlayback = true,
                hasDocument = false,
                awaitingSubtitle = false,
            ),
        )
    }
}
