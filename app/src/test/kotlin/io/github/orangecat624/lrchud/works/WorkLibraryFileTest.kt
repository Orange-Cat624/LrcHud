// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.works

import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class WorkLibraryFileTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun writesNewFileAndLeavesNoTemporaryFile() {
        val target = File(temporaryFolder.root, "works.json")
        val content = """{"version":1,"works":[]}"""

        writeTextAtomically(target, content)

        assertEquals(content, target.readText(Charsets.UTF_8))
        assertEquals(setOf("works.json"), temporaryFolder.root.list()?.toSet())
    }

    @Test
    fun replacesExistingFileAndPreservesUnicode() {
        val target = File(temporaryFolder.root, "works.json")
        target.writeText("old content", Charsets.UTF_8)
        val content = """{"version":1,"works":[{"name":"作品・字幕\n02"}]}"""

        writeTextAtomically(target, content)

        assertEquals(content, target.readText(Charsets.UTF_8))
        assertEquals(setOf("works.json"), temporaryFolder.root.list()?.toSet())
    }

    @Test
    fun createsMissingDirectoryBeforeWriting() {
        val directory = File(temporaryFolder.root, "nested")
        val target = File(directory, "works.json")

        writeTextAtomically(target, "new content")

        assertEquals("new content", target.readText(Charsets.UTF_8))
        assertEquals(true, directory.isDirectory)
    }

    @Test
    fun binaryReplacementUsesTheSameAtomicPathAndLeavesNoTemporaryFile() {
        val target = File(temporaryFolder.root, "overlay.lrc")
        target.writeText("old subtitle", Charsets.UTF_8)
        val bytes = byteArrayOf(0, 1, 2, 3, 127, -1, -2)

        writeBytesAtomically(target, bytes)

        assertEquals(bytes.toList(), target.readBytes().toList())
        assertEquals(setOf("overlay.lrc"), temporaryFolder.root.list()?.toSet())
    }
}
