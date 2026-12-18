// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.debug

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import io.github.orangecat624.lrchud.lrc.LrcLine
import io.github.orangecat624.lrchud.overlay.LyricOverlayView
import io.github.orangecat624.lrchud.overlay.OverlayGlassStyles
import io.github.orangecat624.lrchud.overlay.OverlaySettings
import kotlin.math.roundToInt

/**
 * Debug-only preview for tuning the lyric auto-scroller without needing a
 * running DLsite playback session. The regular service remains the only
 * production caller of [LyricOverlayView.setCurrentLine].
 */
class SmoothScrollPreviewActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var overlay: LyricOverlayView
    private var startedAtElapsedMs = 0L
    private var running = false

    private val lines = listOf(
        LrcLine(0L, "夜风把灯光吹成一圈圈涟漪"),
        LrcLine(1_900L, "橘猫戴上耳机，蜷在月光里"),
        LrcLine(3_700L, "第一句还未唱完，下一句已经在路上"),
        LrcLine(5_300L, "雨声很小，心跳刚好"),
        LrcLine(6_250L, "跟着节拍，轻轻呼吸"),
        LrcLine(6_900L, "让这一行慢慢滑到中央，然后安静地停留一会儿"),
        LrcLine(8_300L, "旋律转了一个弯，歌词继续向前"),
        LrcLine(10_000L, "有一点点困意，有一点点安心"),
        LrcLine(11_600L, "在很长的句子里，我们把字号缩小后也能完整看见"),
        LrcLine(13_400L, "远处的星星落在屏幕上"),
        LrcLine(15_100L, "橘色耳机里传来低低的哼唱"),
        LrcLine(16_700L, "就这样，让歌词自然地跟着声音走"),
        LrcLine(18_300L, "慢一点，再慢一点"),
        LrcLine(19_700L, "最后一句，也要稳稳地落在中间"),
    )

    private val ticker = object : Runnable {
        override fun run() {
            if (!running) return
            val positionMs = SystemClock.elapsedRealtime() - startedAtElapsedMs
            var current = -1
            for (index in lines.indices) {
                if (lines[index].timeMs <= positionMs) current = index else break
            }
            val next = lines.getOrNull(current + 1)
            overlay.setCurrentLine(
                index = current,
                isPlaying = true,
                nextLineInMs = next?.let { (it.timeMs - positionMs).coerceAtLeast(0L) },
            )
            handler.postDelayed(this, 50L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.rgb(43, 27, 61))
        }
        overlay = LyricOverlayView(
            this,
            object : LyricOverlayView.GestureListener {
                override fun onMoveStart() = Unit
                override fun onMoveBy(dx: Int, dy: Int) = Unit
                override fun onMoveEnd() = Unit
                override fun onResizeStart() = Unit
                override fun onResizeBy(dx: Int, dy: Int) = Unit
                override fun onResizeEnd() = Unit
            },
        )
        overlay.applyStyle(
            maxFontSizeSp = OverlaySettings.DEFAULT_FONT_SIZE_SP,
            fontFamily = OverlaySettings.DEFAULT_FONT_FAMILY,
            textColor = OverlaySettings.DEFAULT_TEXT_COLOR,
            textAlpha = OverlaySettings.DEFAULT_TEXT_ALPHA,
            backgroundAlpha = OverlaySettings.DEFAULT_BACKGROUND_ALPHA,
            borderWidthDp = OverlaySettings.DEFAULT_BORDER_WIDTH_DP,
            backdropId = OverlayGlassStyles.DEFAULT_ID,
            showHandles = true,
        )
        val height = (480f * resources.displayMetrics.density).roundToInt()
        root.addView(
            overlay,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height, Gravity.BOTTOM),
        )
        setContentView(root)
    }

    override fun onStart() {
        super.onStart()
        startedAtElapsedMs = SystemClock.elapsedRealtime()
        running = true
        overlay.setLines(lines)
        handler.removeCallbacks(ticker)
        handler.post(ticker)
    }

    override fun onStop() {
        running = false
        handler.removeCallbacks(ticker)
        super.onStop()
    }
}
