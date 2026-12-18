// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.overlay

import android.content.Context
import io.github.orangecat624.lrchud.lrc.LrcDocument
import io.github.orangecat624.lrchud.lrc.LoadedLrcFile
import io.github.orangecat624.lrchud.lrc.SubtitleParser
import io.github.orangecat624.lrchud.works.writeTextAtomically
import java.io.File

/**
 * Keeps a private UTF-8 copy of the currently loaded LRC/WebVTT source for the overlay service.
 *
 * The file is app-private storage; no external storage permission is required.
 */
object OverlayLrcStore {
    private const val FILE_NAME = "overlay.lrc"

    @Synchronized
    fun save(context: Context, file: LoadedLrcFile) {
        // Never truncate the last good copy in place: a process death or a
        // second writer must not leave a half-written subtitle for START_STICKY.
        writeTextAtomically(File(context.filesDir, FILE_NAME), file.sourceText)
    }

    @Synchronized
    fun load(context: Context): LrcDocument? {
        val text = loadText(context) ?: return null
        return SubtitleParser.parseDocument(text)
    }

    @Synchronized
    fun loadText(context: Context): String? {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.isFile) return null
        return runCatching { file.readText(Charsets.UTF_8) }.getOrNull()
    }
}
