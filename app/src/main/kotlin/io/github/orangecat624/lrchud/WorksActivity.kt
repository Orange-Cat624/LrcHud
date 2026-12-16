// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import io.github.orangecat624.lrchud.ui.theme.LrcHudTheme
import io.github.orangecat624.lrchud.ui.works.WorksScreen
import io.github.orangecat624.lrchud.overlay.OverlayService

class WorksActivity : ComponentActivity() {
    private val handler = Handler(Looper.getMainLooper())
    private val suppressionPump = object : Runnable {
        override fun run() {
            if (!isFinishing && !isDestroyed) {
                OverlayService.setUiTouchSuppressed(this@WorksActivity, "works", true)
                handler.postDelayed(this, 500)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LrcHudTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    WorksScreen(onBack = { finish() })
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        handler.removeCallbacks(suppressionPump)
        handler.post(suppressionPump)
    }

    override fun onPause() {
        handler.removeCallbacks(suppressionPump)
        OverlayService.setUiTouchSuppressed(this, "works", false)
        super.onPause()
    }
}
