// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.compat

import android.content.Context
import android.content.pm.PackageManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.core.content.pm.PackageInfoCompat
import io.github.orangecat624.lrchud.media.DLSITE_SOUND_PACKAGE
import io.github.orangecat624.lrchud.media.hasNotificationAccess
import io.github.orangecat624.lrchud.media.readMediaSessionProbe
import io.github.orangecat624.lrchud.overlay.OverlayService
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * A redacted compatibility snapshot. It deliberately contains no current work,
 * subtitle filename, lyric, playback position, notification title or account.
 */
data class CompatibilityReport(
    val generatedAtMs: Long,
    val appVersionName: String,
    val appVersionCode: Long,
    val androidRelease: String,
    val sdkInt: Int,
    val securityPatch: String,
    val manufacturer: String,
    val brand: String,
    val model: String,
    val device: String,
    val buildDisplay: String,
    val abis: String,
    val screenWidthDp: Int,
    val screenHeightDp: Int,
    val smallestWidthDp: Int,
    val densityDpi: Int,
    val fontScale: Float,
    val landscape: Boolean,
    val overlayAllowed: Boolean,
    val notificationAccess: Boolean,
    val notificationPermission: Boolean?,
    val batteryUnrestricted: Boolean,
    val dlsiteVersion: String?,
    val dlsiteVersionCode: Long?,
    val activeSessionCount: Int,
    val dlsiteSessionCount: Int,
    val playbackState: Int?,
    val mediaError: String?,
    val overlayServiceRunning: Boolean,
)

fun formatCompatibilityReport(report: CompatibilityReport): String {
    val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).apply {
        timeZone = TimeZone.getDefault()
    }.format(Date(report.generatedAtMs))
    val dlsite = if (report.dlsiteVersion != null) {
        "已安装 ${report.dlsiteVersion} (${report.dlsiteVersionCode})"
    } else {
        "未检测到（可能未安装，或系统未向幕读开放包信息）"
    }
    val notifications = when (report.notificationPermission) {
        null -> "系统无需单独授权（Android 12 及以下）"
        true -> "已允许"
        false -> "未允许（悬浮服务仍可能运行，但通知抽屉不显示常驻通知）"
    }
    val playback = when (report.playbackState) {
        PlaybackState.STATE_PLAYING -> "播放中"
        PlaybackState.STATE_PAUSED -> "已暂停"
        PlaybackState.STATE_STOPPED -> "已停止"
        PlaybackState.STATE_BUFFERING -> "缓冲中"
        PlaybackState.STATE_CONNECTING -> "连接中"
        PlaybackState.STATE_FAST_FORWARDING -> "快进中"
        PlaybackState.STATE_REWINDING -> "快退中"
        PlaybackState.STATE_NONE -> "无会话状态"
        null -> "未知"
        else -> "其他状态 (${report.playbackState})"
    }
    val mediaStatus = when {
        !report.notificationAccess -> "无法读取（缺少通知使用权）"
        report.mediaError != null -> "读取异常：${report.mediaError}"
        report.dlsiteSessionCount == 0 -> "未发现 DLsite Sound 媒体会话"
        else -> "可读取 DLsite Sound 媒体会话"
    }
    val tier = when {
        report.sdkInt >= 33 -> "Android 13+（主适配范围）"
        report.sdkInt >= 30 -> "Android 11–12（兼容路径，待更多真机验证）"
        report.sdkInt >= 26 -> "Android 8–10（旧版兼容路径，未实机验证）"
        else -> "低于最低支持版本"
    }
    return buildString {
        appendLine("幕读兼容性诊断")
        appendLine("生成时间：$time")
        appendLine("适用档位：$tier")
        appendLine()
        appendLine("[应用]")
        appendLine("版本：${report.appVersionName} (${report.appVersionCode})")
        appendLine()
        appendLine("[设备]")
        appendLine("厂商：${report.manufacturer}")
        appendLine("品牌：${report.brand}")
        appendLine("型号：${report.model}")
        appendLine("设备代号：${report.device}")
        appendLine("Android：${report.androidRelease} (API ${report.sdkInt})")
        appendLine("安全补丁：${report.securityPatch}")
        appendLine("系统构建：${report.buildDisplay}")
        appendLine("CPU 架构：${report.abis}")
        appendLine()
        appendLine("[屏幕]")
        appendLine("可用窗口：${report.screenWidthDp} × ${report.screenHeightDp} dp（${if (report.landscape) "横屏" else "竖屏"}）")
        appendLine("最小宽度：${report.smallestWidthDp} dp")
        appendLine("密度：${report.densityDpi} dpi")
        appendLine("字体缩放：${String.format(Locale.US, "%.2f", report.fontScale)}×")
        appendLine()
        appendLine("[权限与后台]")
        appendLine("显示在其他应用上层（悬浮窗）：${if (report.overlayAllowed) "已开启" else "未开启"}")
        appendLine("通知使用权：${if (report.notificationAccess) "已开启" else "未开启"}")
        appendLine("通知权限：$notifications")
        appendLine("电池优化：${if (report.batteryUnrestricted) "已允许后台运行" else "仍受限制，建议允许"}")
        appendLine()
        appendLine("[媒体会话]")
        appendLine("DLsite Sound：$dlsite")
        appendLine("系统活动会话：${report.activeSessionCount} 个，其中 DLsite Sound ${report.dlsiteSessionCount} 个")
        appendLine("播放状态：$playback")
        appendLine("读取结果：$mediaStatus")
        appendLine()
        appendLine("[悬浮服务]")
        appendLine("服务进程内状态：${if (report.overlayServiceRunning) "运行中" else "未运行"}")
        append("隐私：本报告不包含作品名、歌词、字幕文件名、播放进度或账号信息。")
    }
}

fun collectCompatibilityReport(context: Context): CompatibilityReport {
    val appContext = context.applicationContext
    val pm = appContext.packageManager
    val self = pm.getPackageInfo(appContext.packageName, 0)
    val dlsite = runCatching { pm.getPackageInfo(DLSITE_SOUND_PACKAGE, 0) }.getOrNull()
    val config = appContext.resources.configuration
    val metrics = appContext.resources.displayMetrics
    val power = appContext.getSystemService(PowerManager::class.java)
    val probe = runCatching { readMediaSessionProbe(appContext) }.getOrNull()
    val notificationPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            appContext,
            android.Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        null
    }
    return CompatibilityReport(
        generatedAtMs = System.currentTimeMillis(),
        appVersionName = self.versionName ?: "未知",
        appVersionCode = PackageInfoCompat.getLongVersionCode(self),
        androidRelease = Build.VERSION.RELEASE ?: "未知",
        sdkInt = Build.VERSION.SDK_INT,
        securityPatch = Build.VERSION.SECURITY_PATCH.ifBlank { "未知" },
        manufacturer = Build.MANUFACTURER.ifBlank { "未知" },
        brand = Build.BRAND.ifBlank { "未知" },
        model = Build.MODEL.ifBlank { "未知" },
        device = Build.DEVICE.ifBlank { "未知" },
        buildDisplay = Build.DISPLAY.ifBlank { "未知" },
        abis = Build.SUPPORTED_ABIS.joinToString(", ").ifBlank { "未知" },
        screenWidthDp = config.screenWidthDp,
        screenHeightDp = config.screenHeightDp,
        smallestWidthDp = config.smallestScreenWidthDp,
        densityDpi = metrics.densityDpi,
        fontScale = config.fontScale,
        landscape = config.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE,
        overlayAllowed = Settings.canDrawOverlays(appContext),
        notificationAccess = hasNotificationAccess(appContext),
        notificationPermission = notificationPermission,
        batteryUnrestricted = power?.isIgnoringBatteryOptimizations(appContext.packageName) == true,
        dlsiteVersion = dlsite?.versionName,
        dlsiteVersionCode = dlsite?.let { PackageInfoCompat.getLongVersionCode(it) },
        activeSessionCount = probe?.activeSessionCount ?: 0,
        dlsiteSessionCount = probe?.dlsiteSessionCount ?: 0,
        playbackState = probe?.playbackState,
        mediaError = probe?.error,
        overlayServiceRunning = OverlayService.isRunning,
    )
}
