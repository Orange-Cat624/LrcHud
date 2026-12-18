// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.preview

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PreviewSourceRulesTest {
    @Test
    fun restoredManualSelectionDoesNotClearAnActiveWork() {
        assertFalse(shouldManualFileTakeOver(false, "work-a", "work-a"))
        assertFalse(shouldManualFileTakeOver(false, null, null))
    }

    @Test
    fun freshPickerCanReplaceTheSameWorkThatWasActiveWhenLoadingStarted() {
        assertTrue(shouldManualFileTakeOver(true, "work-a", "work-a"))
        assertTrue(shouldManualFileTakeOver(true, null, null))
    }

    @Test
    fun slowerManualLoadCannotReplaceAWorkChosenMeanwhile() {
        assertFalse(shouldManualFileTakeOver(true, "work-a", "work-b"))
        assertFalse(shouldManualFileTakeOver(true, "work-a", null))
        assertFalse(shouldManualFileTakeOver(true, null, "work-a"))
    }
}
