// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.orangecat624.lrchud.ui.navigation.LrcHudApp
import io.github.orangecat624.lrchud.ui.navigation.LrcMainTab
import io.github.orangecat624.lrchud.ui.theme.LrcHudTheme

class OverlaySettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContent {
            LrcHudTheme {
                LrcHudApp(startTab = LrcMainTab.SETTINGS)
            }
        }
    }
}
