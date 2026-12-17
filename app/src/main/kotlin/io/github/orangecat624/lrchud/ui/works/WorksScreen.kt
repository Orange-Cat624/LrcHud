// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.works

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.github.orangecat624.lrchud.PermissionsActivity
import io.github.orangecat624.lrchud.media.hasNotificationAccess
import io.github.orangecat624.lrchud.media.readMediaSessionProbe
import io.github.orangecat624.lrchud.overlay.OverlayService
import io.github.orangecat624.lrchud.works.Work
import io.github.orangecat624.lrchud.works.WorkLibraryStore
import io.github.orangecat624.lrchud.works.WorkScanException
import io.github.orangecat624.lrchud.works.WorkSubtitle
import io.github.orangecat624.lrchud.works.WorkSubtitleMatcher
import io.github.orangecat624.lrchud.works.scanWorkFolder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.util.Locale
import java.util.UUID

private const val MAX_COVER_BYTES = 8 * 1024 * 1024

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorksScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var works by remember { mutableStateOf<List<Work>>(emptyList()) }
    var activeWorkId by remember { mutableStateOf<String?>(null) }
    var serviceRunning by remember { mutableStateOf(OverlayService.isRunning) }
    var currentTrackTitle by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var renameWorkId by remember { mutableStateOf<String?>(null) }
    var coverWorkId by remember { mutableStateOf<String?>(null) }
    var deleteWorkId by remember { mutableStateOf<String?>(null) }
    var manualBindWorkId by remember { mutableStateOf<String?>(null) }
    var pendingFollowWorkId by remember { mutableStateOf<String?>(null) }

    fun sortedWorks(context: Context): List<Work> =
        WorkLibraryStore.loadAll(context).sortedBy { it.name.lowercase(Locale.ROOT) }

    fun reloadWorks() {
        scope.launch {
            val loaded = withContext(Dispatchers.IO) { sortedWorks(context) }
            works = loaded
            activeWorkId = WorkLibraryStore.activeWorkId(context)
            serviceRunning = OverlayService.isRunning
        }
    }

    LaunchedEffect(Unit) {
        val loaded = withContext(Dispatchers.IO) { sortedWorks(context) }
        works = loaded
        activeWorkId = WorkLibraryStore.activeWorkId(context)
        while (isActive) {
            val probe = runCatching { withContext(Dispatchers.IO) { readMediaSessionProbe(context) } }.getOrNull()
            currentTrackTitle = probe?.title?.takeIf { it.isNotBlank() }
            serviceRunning = OverlayService.isRunning
            delay(1_000)
        }
    }

    val startFollow: (String) -> Unit = { workId ->
        try {
            WorkLibraryStore.setActiveWorkId(context, workId)
            activeWorkId = workId
            ContextCompat.startForegroundService(context, Intent(context, OverlayService::class.java))
            serviceRunning = true
            message = "已设为当前作品；DLsite Sound 切换章节时会自动匹配字幕。"
        } catch (e: Exception) {
            message = "启动悬浮字幕失败：${e.message ?: e.javaClass.simpleName}"
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val workId = pendingFollowWorkId
        pendingFollowWorkId = null
        if (workId != null) {
            if (granted) {
                startFollow(workId)
            } else {
                message = "没有通知权限，无法显示悬浮字幕。"
            }
        }
    }

    val followWork: (String) -> Unit = { workId ->
        when {
            !Settings.canDrawOverlays(context) || !hasNotificationAccess(context) -> {
                message = "请先在权限页开启悬浮窗和通知使用权，再回来点“跟随播放”。"
                context.startActivity(Intent(context, PermissionsActivity::class.java))
            }

            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED -> {
                pendingFollowWorkId = workId
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }

            else -> startFollow(workId)
        }
    }

    val folderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            } catch (_: SecurityException) {
                // The current import can still read the URI; later rescans may need to re-pick it.
            }
            scope.launch {
                busy = true
                message = "正在扫描字幕文件夹…"
                try {
                    val scanned = withContext(Dispatchers.IO) { scanWorkFolder(context, uri) }
                    val work = Work(
                        id = UUID.randomUUID().toString(),
                        name = scanned.name,
                        folderUri = scanned.folderUri,
                        subtitles = scanned.subtitles,
                        createdAtMs = System.currentTimeMillis(),
                    )
                    withContext(Dispatchers.IO) { WorkLibraryStore.upsert(context, work) }
                    reloadWorks()
                    message = buildString {
                        append("已添加「${scanned.name.take(28)}」：找到 ${scanned.subtitles.size} 个字幕")
                        if (scanned.skippedSubtitleCount > 0) {
                            append("，跳过 ${scanned.skippedSubtitleCount} 个无法解析的字幕文件")
                        }
                    }
                } catch (e: WorkScanException) {
                    message = e.message ?: "无法读取这个文件夹"
                } catch (e: Exception) {
                    message = "扫描失败：${e.message ?: e.javaClass.simpleName}"
                } finally {
                    busy = false
                }
            }
        }
    }

    val coverPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        val targetId = coverWorkId
        coverWorkId = null
        if (uri != null && targetId != null) {
            scope.launch {
                busy = true
                try {
                    val bytes = withContext(Dispatchers.IO) { readBytesLimited(context, uri, MAX_COVER_BYTES) }
                    val oldCover = withContext(Dispatchers.IO) {
                        WorkLibraryStore.loadAll(context).firstOrNull { it.id == targetId }?.coverFile
                    }
                    val coverFile = withContext(Dispatchers.IO) {
                        WorkLibraryStore.saveCover(context, targetId, bytes)
                    }
                    val current = withContext(Dispatchers.IO) {
                        WorkLibraryStore.loadAll(context).firstOrNull { it.id == targetId }
                    }
                    if (current != null) {
                        withContext(Dispatchers.IO) {
                            WorkLibraryStore.upsert(context, current.copy(coverFile = coverFile))
                            if (oldCover != null && oldCover != coverFile) {
                                WorkLibraryStore.deleteCover(context, oldCover)
                            }
                        }
                        message = "封面已更新。"
                    }
                    reloadWorks()
                } catch (e: Exception) {
                    message = "更换封面失败：${e.message ?: e.javaClass.simpleName}"
                } finally {
                    busy = false
                }
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.primary,
                ),
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("返回")
                    }
                },
                title = {
                    Text(
                        text = "作品字幕夹",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                actions = {
                    TextButton(
                        onClick = { folderPicker.launch(null) },
                        enabled = !busy,
                    ) {
                        Text("添加作品")
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
        ) {
            Text(
                text = "每个作品可以选一个字幕文件夹；支持 .lrc、.vtt 和内容为 WebVTT 的 .txt，自动匹配 DLsite Sound 当前章节。悬浮字幕在本页也可以拖动、缩放；挡住按钮时先把它移开，或在悬浮设置中打开点击穿透。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (busy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            }
            message?.let { text ->
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (works.isEmpty() && !busy) {
                    item {
                        Text(
                            text = "还没有作品。点右上角“添加作品”，选择包含 .lrc / .vtt 字幕（或 WebVTT 内容的 .txt）的作品文件夹。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(works, key = { it.id }) { work ->
                    val isActive = activeWorkId == work.id
                    WorkCard(
                        work = work,
                        isActive = isActive,
                        isRunning = isActive && serviceRunning,
                        currentTitle = if (isActive) currentTrackTitle else null,
                        busy = busy,
                        onFollow = { followWork(work.id) },
                        onStop = {
                            context.stopService(Intent(context, OverlayService::class.java))
                            WorkLibraryStore.clearActiveWork(context)
                            activeWorkId = null
                            serviceRunning = false
                            message = "已停止跟随这部作品。"
                        },
                        onRename = { renameWorkId = work.id },
                        onChangeCover = {
                            coverWorkId = work.id
                            coverPicker.launch(arrayOf("image/*"))
                        },
                        onRescan = {
                            val folderUri = work.folderUri
                            if (folderUri == null) {
                                message = "这个作品没有记录原始文件夹，无法重新扫描。"
                            } else {
                                scope.launch {
                                    busy = true
                                    message = "正在重新扫描「${work.name.take(24)}」…"
                                    try {
                                        val scanned = withContext(Dispatchers.IO) {
                                            scanWorkFolder(context, Uri.parse(folderUri))
                                        }
                                        withContext(Dispatchers.IO) {
                                            WorkLibraryStore.updateSubtitles(context, work.id, scanned.subtitles)
                                        }
                                        if (activeWorkId == work.id && OverlayService.isRunning) {
                                            ContextCompat.startForegroundService(
                                                context,
                                                Intent(context, OverlayService::class.java),
                                            )
                                        }
                                        reloadWorks()
                                        message = buildString {
                                            append("重新扫描完成：找到 ${scanned.subtitles.size} 个字幕")
                                            if (scanned.skippedSubtitleCount > 0) {
                                                append("，跳过 ${scanned.skippedSubtitleCount} 个无法读取的文件")
                                            }
                                        }
                                    } catch (e: WorkScanException) {
                                        message = e.message ?: "无法重新扫描这个文件夹"
                                    } catch (e: Exception) {
                                        message = "重新扫描失败：${e.message ?: e.javaClass.simpleName}"
                                    } finally {
                                        busy = false
                                    }
                                }
                            }
                        },
                        onDelete = { deleteWorkId = work.id },
                        onManualMatch = {
                            if (currentTrackTitle != null) manualBindWorkId = work.id
                        },
                        onClearManualBinding = {
                            val title = currentTrackTitle
                            if (title != null) {
                                scope.launch {
                                    busy = true
                                    try {
                                        withContext(Dispatchers.IO) {
                                            WorkLibraryStore.clearManualBinding(
                                                context,
                                                work.id,
                                                WorkSubtitleMatcher.bindingKey(title),
                                            )
                                        }
                                        if (OverlayService.isRunning && activeWorkId == work.id) {
                                            ContextCompat.startForegroundService(
                                                context,
                                                Intent(context, OverlayService::class.java),
                                            )
                                        }
                                        reloadWorks()
                                        message = "已恢复这首曲目的自动匹配。"
                                    } finally {
                                        busy = false
                                    }
                                }
                            }
                        },
                    )
                }
            }
        }
    }

    val renameWork = works.firstOrNull { it.id == renameWorkId }
    if (renameWork != null) {
        RenameWorkDialog(
            work = renameWork,
            onDismiss = { renameWorkId = null },
            onSave = { newName ->
                scope.launch {
                    busy = true
                    try {
                        val current = withContext(Dispatchers.IO) {
                            WorkLibraryStore.loadAll(context).firstOrNull { it.id == renameWork.id }
                        }
                        if (current != null) {
                            withContext(Dispatchers.IO) {
                                WorkLibraryStore.upsert(context, current.copy(name = newName))
                            }
                            reloadWorks()
                            message = "作品名称已更新。"
                        }
                    } finally {
                        busy = false
                        renameWorkId = null
                    }
                }
            },
        )
    }

    val deleteWork = works.firstOrNull { it.id == deleteWorkId }
    if (deleteWork != null) {
        AlertDialog(
            onDismissRequest = { deleteWorkId = null },
            title = { Text("删除作品字幕夹") },
            text = {
                Text("从幕读中删除「${deleteWork.name}」及保存的字幕索引？原始文件夹不会被删除。")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            busy = true
                            try {
                                if (activeWorkId == deleteWork.id) {
                                    context.stopService(Intent(context, OverlayService::class.java))
                                    WorkLibraryStore.clearActiveWork(context)
                                    activeWorkId = null
                                    serviceRunning = false
                                }
                                withContext(Dispatchers.IO) { WorkLibraryStore.delete(context, deleteWork.id) }
                                reloadWorks()
                                message = "已删除作品字幕夹；原始文件夹未改动。"
                            } finally {
                                busy = false
                                deleteWorkId = null
                            }
                        }
                    },
                ) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { deleteWorkId = null }) { Text("取消") }
            },
        )
    }

    val manualBindWork = works.firstOrNull { it.id == manualBindWorkId }
    val manualBindTitle = currentTrackTitle
    if (manualBindWork != null && manualBindTitle != null) {
        ManualBindDialog(
            work = manualBindWork,
            title = manualBindTitle,
            onDismiss = { manualBindWorkId = null },
            onPick = { subtitle ->
                scope.launch {
                    busy = true
                    try {
                        withContext(Dispatchers.IO) {
                            WorkLibraryStore.addManualBinding(
                                context,
                                manualBindWork.id,
                                WorkSubtitleMatcher.bindingKey(manualBindTitle),
                                subtitle.relativePath,
                            )
                        }
                        if (OverlayService.isRunning && activeWorkId == manualBindWork.id) {
                            ContextCompat.startForegroundService(
                                context,
                                Intent(context, OverlayService::class.java),
                            )
                        }
                        reloadWorks()
                        message = "已记住这首曲目的手动匹配：${subtitle.fileName}"
                    } finally {
                        busy = false
                        manualBindWorkId = null
                    }
                }
            },
        )
    }
}

@Composable
private fun WorkCard(
    work: Work,
    isActive: Boolean,
    isRunning: Boolean,
    currentTitle: String?,
    busy: Boolean,
    onFollow: () -> Unit,
    onStop: () -> Unit,
    onRename: () -> Unit,
    onChangeCover: () -> Unit,
    onRescan: () -> Unit,
    onDelete: () -> Unit,
    onManualMatch: () -> Unit,
    onClearManualBinding: () -> Unit,
) {
    val matched = if (isActive) WorkSubtitleMatcher.match(currentTitle, work) else null
    val bindingKey = currentTitle?.takeIf { it.isNotBlank() }?.let(WorkSubtitleMatcher::bindingKey)
    val hasManualBinding = bindingKey != null && work.manualBindings.containsKey(bindingKey)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isActive) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                WorkCover(work = work, size = 64.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = work.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = buildString {
                            append("${work.subtitles.size} 个字幕")
                            if (isActive) append(" · 当前作品")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Button(onClick = if (isRunning) onStop else onFollow, enabled = !busy) {
                    Text(if (isRunning) "停止跟随" else "跟随播放")
                }
            }
            if (isActive) {
                if (currentTitle == null) {
                    Text(
                        text = "等待 DLsite Sound 播放…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(
                        text = "当前曲目：$currentTitle",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = when {
                            matched == null -> "未匹配到字幕，可以手动指定一次。"
                            hasManualBinding -> "已手动匹配：${matched.fileName}"
                            else -> "已匹配：${matched.fileName}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (matched == null) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(
                            onClick = onManualMatch,
                            enabled = !busy,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        ) { Text(if (matched == null) "手动匹配" else "更改手动匹配") }
                        if (hasManualBinding) {
                            TextButton(
                                onClick = onClearManualBinding,
                                enabled = !busy,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            ) { Text("恢复自动匹配") }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onRename, enabled = !busy) { Text("改名") }
                TextButton(onClick = onChangeCover, enabled = !busy) { Text("换封面") }
                TextButton(onClick = onRescan, enabled = !busy) { Text("重新扫描") }
                TextButton(onClick = onDelete, enabled = !busy) { Text("删除") }
            }
        }
    }
}

@Composable
private fun WorkCover(work: Work, size: Dp) {
    val context = LocalContext.current
    var bitmap by remember(work.coverFile) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(work.coverFile) {
        bitmap = withContext(Dispatchers.IO) {
            val file = work.coverFile?.let { WorkLibraryStore.coverFile(context, it) } ?: return@withContext null
            loadCoverBitmap(file, 256)
        }
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        val cover = bitmap
        if (cover != null) {
            Image(
                bitmap = cover,
                contentDescription = "${work.name} 封面",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = work.name.firstOrNull()?.toString() ?: "幕",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun RenameWorkDialog(work: Work, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by remember(work.id) { mutableStateOf(work.name) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("作品名称") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                label = { Text("名称") },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(name.trim()) }, enabled = name.isNotBlank()) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    )
}

@Composable
private fun ManualBindDialog(
    work: Work,
    title: String,
    onDismiss: () -> Unit,
    onPick: (WorkSubtitle) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("为当前曲目选择字幕") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                    items(work.subtitles, key = { it.relativePath }) { subtitle ->
                        TextButton(
                            onClick = { onPick(subtitle) },
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = subtitle.fileName,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Start,
                                )
                                Text(
                                    text = subtitle.relativePath,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    )
}

private fun readBytesLimited(context: Context, uri: Uri, limit: Int): ByteArray {
    val input: InputStream = context.contentResolver.openInputStream(uri)
        ?: throw IllegalArgumentException("无法打开所选图片")
    return input.use {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        var total = 0
        while (true) {
            val read = it.read(buffer)
            if (read < 0) break
            total += read
            if (total > limit) throw IllegalArgumentException("图片过大（超过 8 MB）")
            out.write(buffer, 0, read)
        }
        out.toByteArray()
    }
}

private fun loadCoverBitmap(file: File, targetPx: Int): ImageBitmap? {
    return runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (minOf(bounds.outWidth, bounds.outHeight) / sample > targetPx * 2) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeFile(file.path, options)?.asImageBitmap()
    }.getOrNull()
}
