// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.orangecat624.lrchud.ui.navigation.LrcHudApp
import io.github.orangecat624.lrchud.ui.theme.LrcHudTheme
import io.github.orangecat624.lrchud.works.ActiveFollowSession
import io.github.orangecat624.lrchud.works.ActiveFollowSessionPolicy

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    // savedInstanceState == null means a fresh task launch, not a rotation or
    // a system recreation of the existing task. A force-stop never gets a
    // lifecycle callback, so this is also the fallback that clears a stale
    // follow before the first screen is composed.
    if (ActiveFollowSessionPolicy.shouldClearOnCreate(savedInstanceState != null)) {
      ActiveFollowSession.clear(this)
    }

    enableEdgeToEdge()
    setContent {
      LrcHudTheme {
        LrcHudApp()
      }
    }
  }

  override fun onDestroy() {
    // Back/finish ends the foreground session. Do not clear for rotation or a
    // configuration-change recreation, where isFinishing is false.
    if (ActiveFollowSessionPolicy.shouldClearOnDestroy(isFinishing)) {
      ActiveFollowSession.clear(this)
    }
    super.onDestroy()
  }
}
