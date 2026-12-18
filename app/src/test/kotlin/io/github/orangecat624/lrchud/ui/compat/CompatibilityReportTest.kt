// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.compat

import android.media.session.PlaybackState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CompatibilityReportTest {
    private fun report(
        sdk: Int = 36,
        overlay: Boolean = true,
        access: Boolean = true,
        notifications: Boolean? = true,
        battery: Boolean = true,
        sessions: Int = 2,
        dlsiteSessions: Int = 1,
        mediaError: String? = null,
        dlsiteVersion: String? = "2.26.1",
    ) = CompatibilityReport(
        generatedAtMs = 1_800_000_000_000L,
        appVersionName = "1.20.0",
        appVersionCode = 36,
        androidRelease = "16",
        sdkInt = sdk,
        securityPatch = "2026-11-01",
        manufacturer = "vivo",
        brand = "iQOO",
        model = "V2425A",
        device = "V2425A",
        buildDisplay = "PD2425E_A_16.1",
        abis = "arm64-v8a",
        screenWidthDp = 360,
        screenHeightDp = 800,
        smallestWidthDp = 360,
        densityDpi = 560,
        fontScale = 1f,
        landscape = false,
        overlayAllowed = overlay,
        notificationAccess = access,
        notificationPermission = notifications,
        batteryUnrestricted = battery,
        dlsiteVersion = dlsiteVersion,
        dlsiteVersionCode = 22601L,
        activeSessionCount = sessions,
        dlsiteSessionCount = dlsiteSessions,
        playbackState = PlaybackState.STATE_PAUSED,
        mediaError = mediaError,
        overlayServiceRunning = true,
    )

    @Test
    fun reportContainsActionableSystemAndMediaFactsOnly() {
        val text = formatCompatibilityReport(report())

        assertTrue(text.contains("版本：1.20.0 (36)"))
        assertTrue(text.contains("Android：16 (API 36)"))
        assertTrue(text.contains("iQOO"))
        assertTrue(text.contains("360 × 800 dp"))
        assertTrue(text.contains("字体缩放：1.00×"))
        assertTrue(text.contains("DLsite Sound：已安装 2.26.1 (22601)"))
        assertTrue(text.contains("播放状态：已暂停"))
        assertTrue(text.contains("可读取 DLsite Sound 媒体会话"))
        assertTrue(text.contains("不包含作品名、歌词、字幕文件名"))
        assertFalse(text.contains("RAW_POSITION"))
    }

    @Test
    fun missingAccessAndOlderAndroidAreExplained() {
        val text = formatCompatibilityReport(
            report(sdk = 30, overlay = false, access = false, notifications = null, battery = false),
        )

        assertTrue(text.contains("Android 11–12"))
        assertTrue(text.contains("悬浮窗）：未开启"))
        assertTrue(text.contains("无法读取（缺少通知使用权）"))
        assertTrue(text.contains("系统无需单独授权"))
        assertTrue(text.contains("仍受限制"))
    }

    @Test
    fun absentSessionAndMediaErrorDoNotLookHealthy() {
        val noSession = formatCompatibilityReport(report(sessions = 0, dlsiteSessions = 0, dlsiteVersion = null))
        val error = formatCompatibilityReport(report(mediaError = "SecurityException"))

        assertTrue(noSession.contains("未检测到"))
        assertTrue(noSession.contains("未发现 DLsite Sound 媒体会话"))
        assertTrue(error.contains("读取异常：SecurityException"))
    }
}
