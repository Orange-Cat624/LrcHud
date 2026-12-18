// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.probe

import android.content.Intent
import android.media.session.PlaybackState
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.orangecat624.lrchud.media.MediaSessionProbeState
import io.github.orangecat624.lrchud.media.readMediaSessionProbe
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProbeScreen(
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    var probeState by remember { mutableStateOf(MediaSessionProbeState()) }
    var polling by remember { mutableStateOf(true) }
    var completed by remember { mutableStateOf(false) }

    LaunchedEffect(polling) {
        if (!polling) return@LaunchedEffect
        while (isActive) {
            probeState = readMediaSessionProbe(context)
            delay(PROBE_INTERVAL_MS)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("幕读 · 会话连接测试") },
                navigationIcon = {
                    if (onBack != null) {
                        TextButton(onClick = onBack) {
                            Text("返回")
                        }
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (completed) {
                ProbeCompletedCard(
                    onDone = onBack,
                    onRetest = {
                        probeState = MediaSessionProbeState()
                        completed = false
                        polling = true
                    },
                )
            } else {
                Text(
                    text = "这个页面用来验证：幕读能否通过系统的“通知使用权”读取 DLsite Sound 的播放状态和进度。",
                    style = MaterialTheme.typography.bodyMedium,
                )

                NotificationAccessCard(
                    state = probeState,
                    onOpenSettings = {
                        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    },
                )
                DlsiteSessionCard(
                    state = probeState,
                    onConfirm = {
                        // Clear this run's diagnostic snapshot first, then stop
                        // sampling. Reopening the page starts a fresh test.
                        polling = false
                        completed = true
                        probeState = MediaSessionProbeState()
                    },
                )

                Text(
                    text = "提示：先在 DLsite Sound 里播放音频，再回到本页查看数据。测试通过后可以确认并重置；重置只清空本页读数，不会停止或修改 DLsite Sound。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ProbeCompletedCard(
    onDone: (() -> Unit)?,
    onRetest: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("测试通过", style = MaterialTheme.typography.titleLarge)
            Text(
                "通知使用权和 DLsite Sound 的媒体会话都能正常读取。",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                "本次测试读数已重置，轮询已停止，不会再继续计时。重新打开本页会开始一次新的测试。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (onDone != null) {
                Button(
                    onClick = onDone,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("完成")
                }
                OutlinedButton(
                    onClick = onRetest,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("重新测试")
                }
            } else {
                Button(
                    onClick = onRetest,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("重新测试")
                }
            }
        }
    }
}

@Composable
private fun NotificationAccessCard(
    state: MediaSessionProbeState,
    onOpenSettings: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("第一步：通知使用权", style = MaterialTheme.typography.titleMedium)
            Text(
                text = if (state.notificationAccessGranted) "已开启" else "未开启",
                color = if (state.notificationAccessGranted) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.error
                },
                fontWeight = FontWeight.Medium,
            )
            if (!state.notificationAccessGranted) {
                Text(
                    text = "幕读只使用这个权限读取媒体播放信息，不读取通知内容。打开系统设置后，在列表里找到“幕读”并打开开关，然后返回本页。",
                    style = MaterialTheme.typography.bodySmall,
                )
                Button(onClick = onOpenSettings) {
                    Text("打开通知使用权设置")
                }
            }
        }
    }
}

@Composable
private fun DlsiteSessionCard(
    state: MediaSessionProbeState,
    onConfirm: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("第二步：DLsite Sound 媒体会话", style = MaterialTheme.typography.titleMedium)

            when {
                !state.notificationAccessGranted -> {
                    Text("请先在第一步中开启通知使用权。")
                }

                state.error != null -> {
                    Text(
                        text = "读取失败：${state.error}",
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                !state.hasDlsiteSession -> {
                    Text("未找到 DLsite Sound 的媒体会话。")
                }

                state.playbackState == null || state.playbackState == PlaybackState.STATE_NONE -> {
                    Text("找到了 DLsite Sound 的会话，但当前还没有可用的播放状态。请先开始播放，再回到本页。")
                }

                else -> {
                    Text(
                        text = "已连接",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium,
                    )
                    HorizontalDivider()
                    InfoRow("播放状态", playbackStateLabel(state.playbackState))
                    InfoRow("当前位置", formatPosition(state.rawPositionMs))
                    InfoRow("按系统时钟估算", formatPosition(state.estimatedPositionMs))
                    InfoRow("总时长", formatPosition(state.durationMs))
                    InfoRow("播放速度", formatSpeed(state.speed))
                    InfoRow(
                        "支持拖动进度",
                        supportsAction(state.actions, PlaybackState.ACTION_SEEK_TO),
                    )
                    InfoRow(
                        "支持调整倍速",
                        supportsAction(state.actions, PlaybackState.ACTION_SET_PLAYBACK_SPEED),
                    )
                    val lastUpdate = state.lastPositionUpdateElapsedMs
                    val elapsed = lastUpdate?.let {
                        (state.sampledElapsedMs - it).coerceAtLeast(0L)
                    }
                    InfoRow(
                        "距上次位置更新",
                        when {
                            elapsed == null -> "—"
                            state.playbackState == PlaybackState.STATE_PAUSED ->
                                "已暂停，位置未变化"

                            else -> formatUpdateAge(elapsed)
                        },
                    )
                }
            }

            if (state.notificationAccessGranted && state.error == null) {
                Text(
                    text = "系统当前活动会话：${state.activeSessionCount} 个，其中 DLsite Sound ${state.dlsiteSessionCount} 个",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (isProbeSuccessful(state)) {
                HorizontalDivider()
                Button(
                    onClick = onConfirm,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("测试无误，确认并重置")
                }
                Text(
                    "确认后会清空本次测试读数并停止轮询，不会改动 DLsite Sound 的播放状态。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End,
        )
    }
}

private fun supportsAction(actions: Long, action: Long): String =
    if ((actions and action) != 0L) "是" else "否"

private fun playbackStateLabel(state: Int?): String = when (state) {
    PlaybackState.STATE_PLAYING -> "播放中"
    PlaybackState.STATE_PAUSED -> "已暂停"
    PlaybackState.STATE_STOPPED -> "已停止"
    PlaybackState.STATE_BUFFERING -> "缓冲中"
    PlaybackState.STATE_CONNECTING -> "连接中"
    PlaybackState.STATE_FAST_FORWARDING -> "快进中"
    PlaybackState.STATE_REWINDING -> "快退中"
    PlaybackState.STATE_ERROR -> "出错"
    PlaybackState.STATE_NONE, null -> "无状态"
    else -> "其他状态（$state）"
}

private fun formatPosition(positionMs: Long?): String {
    if (positionMs == null) return "—"
    val value = positionMs.coerceAtLeast(0L)
    val minutes = value / 60_000L
    val seconds = (value / 1_000L) % 60L
    val millis = value % 1_000L
    return String.format(Locale.US, "%02d:%02d.%03d", minutes, seconds, millis)
}

private fun formatSpeed(speed: Float?): String =
    if (speed == null) "—" else String.format(Locale.US, "%.2f×", speed)

private const val PROBE_INTERVAL_MS = 250L
