// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.works

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ActiveFollowSessionPolicyTest {
    @Test
    fun freshTaskLaunchClearsPreviousFollow() {
        assertTrue(ActiveFollowSessionPolicy.shouldClearOnCreate(hasSavedInstanceState = false))
    }

    @Test
    fun activityRecreatedByTheSystemKeepsFollow() {
        assertFalse(ActiveFollowSessionPolicy.shouldClearOnCreate(hasSavedInstanceState = true))
    }

    @Test
    fun finishingTheActivityEndsFollow() {
        assertTrue(ActiveFollowSessionPolicy.shouldClearOnDestroy(isFinishing = true))
    }

    @Test
    fun configurationChangeKeepsFollow() {
        assertFalse(ActiveFollowSessionPolicy.shouldClearOnDestroy(isFinishing = false))
    }
}
