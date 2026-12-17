// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.preview

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.github.orangecat624.lrchud.ProbeActivity
import io.github.orangecat624.lrchud.OverlaySettingsActivity
import io.github.orangecat624.lrchud.PermissionsActivity
import io.github.orangecat624.lrchud.WorksActivity
import io.github.orangecat624.lrchud.lrc.LrcLoadException
import io.github.orangecat624.lrchud.lrc.LrcDocument
import io.github.orangecat624.lrchud.lrc.LrcLine
import io.github.orangecat624.lrchud.lrc.LoadedLrcFile
import io.github.orangecat624.lrchud.lrc.SubtitleFormat
import io.github.orangecat624.lrchud.lrc.loadLrcFile
import io.github.orangecat624.lrchud.media.MediaSessionProbeState
import io.github.orangecat624.lrchud.media.hasNotificationAccess
import io.github.orangecat624.lrchud.media.readMediaSessionProbe
import io.github.orangecat624.lrchud.overlay.OverlayLrcStore
import io.github.orangecat624.lrchud.overlay.OverlayService
import io.github.orangecat624.lrchud.sync.LrcSynchronizer
import io.github.orangecat624.lrchud.sync.SyncedLrcLine
import io.github.orangecat624.lrchud.ui.components.CatMotif
import io.github.orangecat624.lrchud.ui.permissions.LockScreenDisplayState
import io.github.orangecat624.lrchud.ui.permissions.readLockScreenDisplayState
import io.github.orangecat624.lrchud.ui.tutorial.TutorialDialog
import io.github.orangecat624.lrchud.ui.tutorial.TutorialPreferences
import io.github.orangecat624.lrchud.works.WorkLibraryStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.Locale

private sealed interface LrcPreviewUiState {
    data object Empty : LrcPreviewUiState
    data object Loading : LrcPreviewUiState
    data class Loaded(val file: LoadedLrcFile) : LrcPreviewUiState
    data class Error(val message: String) : LrcPreviewUiState
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LrcPreviewScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var selectedUri by rememberSaveable { mutableStateOf<String?>(null) }
    var loadRequest by remember { mutableStateOf(0) }
    var uiState by remember { mutableStateOf<LrcPreviewUiState>(LrcPreviewUiState.Empty) }
    var showTutorial by rememberSaveable {
        mutableStateOf(!TutorialPreferences.hasSeenTutorial(context))
    }
    var moreMenuOpen by remember { mutableStateOf(false) }

    DisposableEffect(showTutorial) {
        val suppressOverlayTouch = showTutorial
        if (suppressOverlayTouch) {
            OverlayService.setUiTouchSuppressed(context, "tutorial", true)
        }
        onDispose {
            if (suppressOverlayTouch) {
                OverlayService.setUiTouchSuppressed(context, "tutorial", false)
            }
        }
    }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            } catch (_: SecurityException) {
                // Some document providers do not support persistent permissions.
            }
            selectedUri = uri.toString()
            loadRequest++
        }
    }

    val pickFile = {
        // Subtitle files are often reported as application/octet-stream or an unknown MIME type.
        filePicker.launch(arrayOf("*/*"))
    }

    LaunchedEffect(selectedUri, loadRequest) {
        val uriString = selectedUri
        if (uriString == null) {
            uiState = LrcPreviewUiState.Empty
            return@LaunchedEffect
        }

        uiState = LrcPreviewUiState.Loading
        val loadedState = withContext(Dispatchers.IO) {
            try {
                LrcPreviewUiState.Loaded(loadLrcFile(context, Uri.parse(uriString)))
            } catch (e: CancellationException) {
                throw e
            } catch (e: LrcLoadException) {
                LrcPreviewUiState.Error(e.message ?: "读取字幕失败")
            } catch (_: SecurityException) {
                LrcPreviewUiState.Error("没有读取这个文件的权限，请重新选择文件")
            } catch (e: IOException) {
                LrcPreviewUiState.Error("读取文件失败：${e.message ?: "未知错误"}")
            } catch (e: RuntimeException) {
                LrcPreviewUiState.Error("读取字幕失败：${e.message ?: e.javaClass.simpleName}")
            }
        }
        uiState = loadedState
        if (loadedState is LrcPreviewUiState.Loaded && OverlayService.isRunning) {
            val wasFollowingWork = WorkLibraryStore.activeWorkId(context) != null
            WorkLibraryStore.clearActiveWork(context)
            val overlayText = withContext(Dispatchers.IO) { OverlayLrcStore.loadText(context) }
            if (wasFollowingWork || overlayText != loadedState.file.sourceText) {
                withContext(Dispatchers.IO) {
                    OverlayLrcStore.save(context, loadedState.file)
                }
                ContextCompat.startForegroundService(
                    context,
                    Intent(context, OverlayService::class.java),
                )
                Toast.makeText(context, "悬浮字幕已更新", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.primary,
                ),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "幕读",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(MaterialTheme.colorScheme.secondary, CircleShape),
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            context.startActivity(Intent(context, PermissionsActivity::class.java))
                        },
                    ) {
                        Text("权限")
                    }
                    Box {
                        TextButton(onClick = { moreMenuOpen = true }) {
                            Text("更多")
                        }
                        DropdownMenu(
                            expanded = moreMenuOpen,
                            onDismissRequest = { moreMenuOpen = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("作品字幕夹") },
                                onClick = {
                                    moreMenuOpen = false
                                    context.startActivity(Intent(context, WorksActivity::class.java))
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("使用教程") },
                                onClick = {
                                    moreMenuOpen = false
                                    showTutorial = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("连接测试") },
                                onClick = {
                                    moreMenuOpen = false
                                    context.startActivity(Intent(context, ProbeActivity::class.java))
                                },
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        when (val state = uiState) {
            LrcPreviewUiState.Empty -> LrcEmptyContent(
                modifier = Modifier.padding(innerPadding),
                onPickFile = pickFile,
                onOpenWorks = {
                    context.startActivity(Intent(context, WorksActivity::class.java))
                },
            )

            LrcPreviewUiState.Loading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }

            is LrcPreviewUiState.Error -> LrcErrorContent(
                modifier = Modifier.padding(innerPadding),
                message = state.message,
                onPickFile = pickFile,
            )

            is LrcPreviewUiState.Loaded -> LrcLoadedContent(
                modifier = Modifier.padding(innerPadding),
                file = state.file,
                onPickFile = pickFile,
            )
        }
    }

    if (showTutorial) {
        TutorialDialog(
            onDismiss = {
                TutorialPreferences.markTutorialSeen(context)
                showTutorial = false
            },
        )
    }
}

@Composable
private fun LrcEmptyContent(
    modifier: Modifier,
    onPickFile: () -> Unit,
    onOpenWorks: () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 360.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            CatMotif(modifier = Modifier.size(112.dp))
            Text(
                text = "还没有字幕文件",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "选一个字幕文件（.lrc、.vtt，或内容为 WebVTT 的 .txt），字幕就会跟着 DLsite Sound 的播放进度走。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Button(
                onClick = onPickFile,
                modifier = Modifier.height(48.dp),
            ) {
        Text("选择字幕文件")
            }
            OutlinedButton(onClick = onOpenWorks) {
                Text("打开作品字幕夹")
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .background(MaterialTheme.colorScheme.secondary, CircleShape),
                )
                Text(
                    text = "本地读取 · 不使用网络",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

}

@Composable
private fun LrcErrorContent(
    modifier: Modifier,
    message: String,
    onPickFile: () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("无法读取字幕", style = MaterialTheme.typography.titleMedium)
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
            )
            Button(onClick = onPickFile) {
        Text("重新选择字幕文件")
            }
        }
    }
}

@Composable
private fun LrcLoadedContent(
    modifier: Modifier,
    file: LoadedLrcFile,
    onPickFile: () -> Unit,
) {
    val context = LocalContext.current
    var liveSyncEnabled by rememberSaveable { mutableStateOf(false) }
    var mediaState by remember { mutableStateOf<MediaSessionProbeState?>(null) }

    LaunchedEffect(liveSyncEnabled) {
        if (!liveSyncEnabled) {
            mediaState = null
            return@LaunchedEffect
        }
        while (isActive) {
            mediaState = withContext(Dispatchers.IO) {
                readMediaSessionProbe(context)
            }
            delay(LIVE_SYNC_POLL_INTERVAL_MS)
        }
    }

    val syncedLine = currentSyncedLine(mediaState, file.document)
    val highlightedIndex = syncedLine
        ?.takeIf { it.line.text.isNotEmpty() }
        ?.lineIndex

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CatMotif(modifier = Modifier.size(48.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = file.fileName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = buildString {
                                    append("${file.format.displayName} · 编码：${file.charsetName} · 共 ${file.document.lines.size} 行")
                                    if (file.format == SubtitleFormat.LRC) {
                                        append(" · LRC 偏移：${file.document.offsetMs} ms")
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(onClick = onPickFile) {
                            Text("更换字幕")
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text("实时同步", style = MaterialTheme.typography.labelLarge)
                            Switch(
                                checked = liveSyncEnabled,
                                onCheckedChange = { liveSyncEnabled = it },
                            )
                        }
                    }
                }
            }
            if (liveSyncEnabled) {
                LiveSyncPanel(
                    state = mediaState,
                    syncedLine = syncedLine,
                    onOpenNotificationSettings = { openNotificationAccessSettings(context) },
                )
            }
            OverlayControls(file = file)
        }

        HorizontalDivider()

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            itemsIndexed(file.document.lines) { index, line ->
                LrcLineRow(
                    line = line,
                    highlighted = index == highlightedIndex,
                )
            }
        }
    }
}

@Composable
private fun OverlayControls(file: LoadedLrcFile) {
    val context = LocalContext.current
    var message by remember { mutableStateOf<String?>(null) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        startOverlayService(context, file)
        message = if (granted) {
            "悬浮字幕已启动。"
        } else {
            "悬浮字幕已启动；未允许通知，可在幕读中停止。"
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .background(MaterialTheme.colorScheme.secondary, CircleShape),
                )
                Text(
                    text = "悬浮字幕",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = {
                    when {
                        !Settings.canDrawOverlays(context) -> {
                            message = "请先允许“显示在其他应用上层”。"
                            openOverlaySettings(context)
                        }

                        !hasNotificationAccess(context) -> {
                            message = "请先开启通知使用权。"
                            openNotificationAccessSettings(context)
                        }

                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS,
                            ) != PackageManager.PERMISSION_GRANTED -> {
                            notificationPermissionLauncher.launch(
                                Manifest.permission.POST_NOTIFICATIONS,
                            )
                        }

                        else -> {
                            startOverlayService(context, file)
                            message = "悬浮字幕已启动。"
                        }
                    }
                },
            ) {
                Text("显示悬浮字幕")
            }
            TextButton(
                onClick = {
                    context.stopService(Intent(context, OverlayService::class.java))
                    message = "已停止悬浮字幕。"
                },
            ) {
                Text("停止")
            }
            TextButton(
                onClick = {
                    context.startActivity(Intent(context, OverlaySettingsActivity::class.java))
                },
            ) {
                Text("悬浮设置")
            }
        }
        message?.let { text ->
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        }
    }
}

private fun startOverlayService(context: Context, file: LoadedLrcFile) {
    WorkLibraryStore.clearActiveWork(context)
    OverlayLrcStore.save(context, file)
    ContextCompat.startForegroundService(context, Intent(context, OverlayService::class.java))
    val lockScreenState = readLockScreenDisplayState(context)
    if (lockScreenState == LockScreenDisplayState.DISABLED ||
        lockScreenState == LockScreenDisplayState.UNKNOWN
    ) {
        Toast.makeText(
            context,
            "要在锁屏上看到歌词，请到“权限”页检查“锁屏显示”和“通知设置”。",
            Toast.LENGTH_LONG,
        ).show()
    }
}

private fun openOverlaySettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.parse("package:${context.packageName}"),
    )
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
        }
    }
}

private fun openNotificationAccessSettings(context: Context) {
    runCatching {
        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    }
}

@Composable
private fun LiveSyncPanel(
    state: MediaSessionProbeState?,
    syncedLine: SyncedLrcLine?,
    onOpenNotificationSettings: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "当前字幕",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            when {
                state == null -> {
                    Text(
                        text = "正在读取 DLsite Sound…",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                !state.notificationAccessGranted -> {
                    Text(
                        text = "需要开启通知使用权，才能读取播放进度。",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Button(onClick = onOpenNotificationSettings) {
                        Text("打开通知使用权设置")
                    }
                }

                state.error != null -> {
                    Text(
                        text = "读取失败：${state.error}",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                !state.hasDlsiteSession -> {
                    Text(
                        text = "等待在 DLsite Sound 中播放音频…",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                state.playbackState == null ||
                    state.playbackState == PlaybackState.STATE_NONE ||
                    state.playbackState == PlaybackState.STATE_STOPPED -> {
                    Text(
                        text = "DLsite Sound 当前没有播放。",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                else -> {
                    val lineText = syncedLine?.line?.text
                    when {
                        lineText == null -> {
                            Text(
                                text = "尚未到第一句字幕",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }

                        lineText.isEmpty() -> {
                            Text(
                                text = "（当前没有字幕）",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        else -> {
                            Text(
                                text = lineText,
                                style = MaterialTheme.typography.titleLarge,
                            )
                        }
                    }

                    val positionMs = state.estimatedPositionMs
                    Text(
                        text = buildString {
                            append(playbackStateLabel(state.playbackState))
                            if (positionMs != null) {
                                append(" · ")
                                append(formatTimestamp(positionMs))
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private fun currentSyncedLine(
    state: MediaSessionProbeState?,
    document: LrcDocument,
): SyncedLrcLine? {
    if (state == null) return null
    if (!state.notificationAccessGranted || state.error != null) return null
    if (!state.hasDlsiteSession) return null

    val playbackState = state.playbackState ?: return null
    if (playbackState == PlaybackState.STATE_NONE || playbackState == PlaybackState.STATE_STOPPED) {
        return null
    }
    val positionMs = state.estimatedPositionMs ?: return null

    return LrcSynchronizer.currentLine(document, positionMs)
}

@Composable
private fun LrcLineRow(
    line: LrcLine,
    highlighted: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = if (highlighted) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                } else {
                    Color.Transparent
                },
                shape = RoundedCornerShape(12.dp),
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(22.dp)
                .background(
                    color = if (highlighted) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        Color.Transparent
                    },
                    shape = RoundedCornerShape(50),
                ),
        )
        Text(
            text = formatTimestamp(line.timeMs),
            modifier = Modifier.width(104.dp),
            style = MaterialTheme.typography.labelMedium,
            fontFamily = FontFamily.Monospace,
            color = if (highlighted) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        Text(
            text = line.text.ifEmpty { "（空字幕）" },
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (highlighted) FontWeight.Medium else FontWeight.Normal,
            color = if (line.text.isEmpty()) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        )
    }
}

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

private fun formatTimestamp(timeMs: Long): String {
    val value = timeMs.coerceAtLeast(0L)
    val minutes = value / 60_000L
    val seconds = (value / 1_000L) % 60L
    val millis = value % 1_000L
    return String.format(Locale.US, "[%02d:%02d.%03d]", minutes, seconds, millis)
}

private const val LIVE_SYNC_POLL_INTERVAL_MS = 100L
