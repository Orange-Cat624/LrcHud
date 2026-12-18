// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.permissions

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.orangecat624.lrchud.media.hasNotificationAccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

private data class PermissionStatus(
    val overlay: Boolean,
    val notificationAccess: Boolean,
    val notifications: Boolean,
    val batteryUnrestricted: Boolean,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var status by remember { mutableStateOf(readPermissionStatus(context)) }
    var notificationRequestAttempted by remember { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        notificationRequestAttempted = true
        status = readPermissionStatus(context)
    }

    LaunchedEffect(Unit) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (isActive) {
                delay(1_000)
                status = withContext(Dispatchers.IO) { readPermissionStatus(context) }
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("权限与后台运行") },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("返回")
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "前两项是使用悬浮字幕所需的权限；通知权限用于显示悬浮字幕的运行状态和停止入口，电池优化建议允许。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            PermissionCard(
                title = "显示在其他应用上层",
                description = "用于把悬浮字幕窗口画在 DLsite Sound 和其他应用上方。部分系统（例如 OriginOS）把这项权限显示为“悬浮窗”。",
                enabled = status.overlay,
                enabledLabel = "已开启",
                disabledLabel = "未开启",
                actionLabel = "去开启",
                onAction = { openOverlayPermissionSettings(context) },
            )

            PermissionCard(
                title = "通知使用权",
                description = "用于通过 MediaSessionManager 读取 DLsite Sound 的播放状态和播放进度。部分系统里需要先进入“幕读”，再打开“授予通知使用权”。",
                enabled = status.notificationAccess,
                enabledLabel = "已开启",
                disabledLabel = "未开启",
                actionLabel = "去开启",
                onAction = { openNotificationAccessSettings(context) },
            )

            PermissionCard(
                title = "通知",
                description = "用于显示悬浮字幕的运行状态以及“设置”“停止”操作。请在系统通知设置中允许幕读发送通知。",
                enabled = status.notifications,
                enabledLabel = "已开启",
                disabledLabel = "未开启",
                actionLabel = when {
                    status.notifications -> "通知设置"
                    notificationRequestAttempted -> "打开通知设置"
                    else -> "去允许"
                },
                showAction = true,
                onAction = {
                    if (status.notifications || notificationRequestAttempted) {
                        openAppNotificationSettings(context)
                    } else {
                        notificationRequestAttempted = true
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
            )

            PermissionCard(
                title = "电池优化",
                description = "允许幕读在后台运行时，系统更不容易暂停悬浮字幕服务。建议允许。",
                enabled = status.batteryUnrestricted,
                enabledLabel = "已允许",
                disabledLabel = "未设置",
                actionLabel = "去设置",
                onAction = { requestIgnoreBatteryOptimizations(context) },
            )

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "不同品牌对“悬浮窗”“后台高耗电”“自启动”“后台弹出界面”或“锁屏清理”的叫法与入口不同，例如 OriginOS、HyperOS、One UI、ColorOS、MagicOS 等。可以在应用信息或权限管理中检查并允许幕读在后台运行。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(onClick = { openAppDetailsSettings(context) }) {
                        Text("打开应用信息")
                    }
                    Text(
                        "权限检查完成后，可在首页「更多 → 兼容性检测」查看本机系统、屏幕和媒体会话的读取结果，并复制诊断信息。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionCard(
    title: String,
    description: String,
    enabled: Boolean,
    enabledLabel: String,
    disabledLabel: String,
    actionLabel: String,
    showAction: Boolean = !enabled,
    onAction: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = if (enabled) enabledLabel else disabledLabel,
                    color = if (enabled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (showAction) {
                OutlinedButton(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}

private fun readPermissionStatus(context: Context): PermissionStatus {
    val notifications = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    val powerManager = context.getSystemService(PowerManager::class.java)
    return PermissionStatus(
        overlay = Settings.canDrawOverlays(context),
        notificationAccess = hasNotificationAccess(context),
        notifications = notifications,
        batteryUnrestricted = powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true,
    )
}

private fun openOverlayPermissionSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.parse("package:${context.packageName}"),
    )
    if (!launchSettings(context, intent)) {
        launchSettings(context, Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
    }
}

private fun openNotificationAccessSettings(context: Context) {
    launchSettings(context, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
}

private fun openAppNotificationSettings(context: Context) {
    launchSettings(
        context,
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        },
    )
}

private fun requestIgnoreBatteryOptimizations(context: Context) {
    val intent = Intent(
        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
        Uri.parse("package:${context.packageName}"),
    )
    if (!launchSettings(context, intent)) {
        if (!launchSettings(context, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))) {
            openAppDetailsSettings(context)
        }
    }
}

private fun openAppDetailsSettings(context: Context) {
    launchSettings(
        context,
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
        },
    )
}

private fun launchSettings(context: Context, intent: Intent): Boolean =
    try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
