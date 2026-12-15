// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.overlay

import android.content.Context
import io.github.orangecat624.lrchud.lrc.LrcDocument
import io.github.orangecat624.lrchud.lrc.LrcParser
import io.github.orangecat624.lrchud.lrc.LoadedLrcFile
import java.io.File

/**
 * Keeps a private UTF-8 copy of the currently loaded LRC for the overlay service.
 *
 * The file is app-private storage; no external storage permission is required.
 */
object OverlayLrcStore {
    private const val FILE_NAME = "overlay.lrc"

    fun save(context: Context, file: LoadedLrcFile) {
        context.openFileOutput(FILE_NAME, Context.MODE_PRIVATE)
            .bufferedWriter(Charsets.UTF_8)
            .use { writer -> writer.write(file.sourceText) }
    }

    fun load(context: Context): LrcDocument? {
        val text = loadText(context) ?: return null
        return LrcParser.parse(text)
    }

    fun loadText(context: Context): String? {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.isFile) return null
        return runCatching { file.readText(Charsets.UTF_8) }.getOrNull()
    }
}
