// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.overlay

/**
 * Whether the floating window should stay attached and visible.
 *
 * Having no current lyric is a content state, not a reason to hide the
 * window. Once a subtitle document is available (or a new track is being
 * parsed for the active work), the window remains visible with an empty text
 * area. This avoids having to re-show a background overlay after every
 * intro/instrumental gap or chapter switch.
 */
internal fun shouldShowOverlayWindow(
    hasDisplayablePlayback: Boolean,
    hasDocument: Boolean,
    awaitingSubtitle: Boolean,
): Boolean = hasDisplayablePlayback && (hasDocument || awaitingSubtitle)
