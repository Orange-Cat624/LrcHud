// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import io.github.orangecat624.lrchud.overlay.OverlayService
import io.github.orangecat624.lrchud.ui.overlay.OverlaySettingsScreen
import io.github.orangecat624.lrchud.ui.theme.LrcHudTheme

class OverlaySettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContent {
            LrcHudTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    OverlaySettingsScreen(onBack = { finish() })
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // The subtitle window sits above everything, so it must not consume the
        // touches that are meant for the settings screen underneath it.
        OverlayService.setUiTouchSuppressed(this, "settings", true)
    }

    override fun onPause() {
        OverlayService.setUiTouchSuppressed(this, "settings", false)
        super.onPause()
    }
}
