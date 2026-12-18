// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.preview

/**
 * A manual subtitle may replace the followed work only when this picker result
 * belongs to the current composition and no newer work was chosen while the
 * file was loading. A URI restored after Activity recreation is display-only.
 */
internal fun shouldManualFileTakeOver(
    fromUserPick: Boolean,
    activeWorkAtStart: String?,
    activeWorkNow: String?,
): Boolean = fromUserPick && activeWorkAtStart == activeWorkNow
