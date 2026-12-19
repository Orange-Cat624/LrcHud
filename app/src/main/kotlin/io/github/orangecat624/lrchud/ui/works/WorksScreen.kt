// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.works

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.orangecat624.lrchud.media.readMediaSessionProbe
import io.github.orangecat624.lrchud.overlay.OverlayService
import io.github.orangecat624.lrchud.ui.navigation.LocalLrcPageActive
import io.github.orangecat624.lrchud.works.Work
import io.github.orangecat624.lrchud.works.WorkLibraryStore
import io.github.orangecat624.lrchud.works.WorkScanException
import io.github.orangecat624.lrchud.works.WorkSubtitle
import io.github.orangecat624.lrchud.works.WorkSubtitleMatcher
import io.github.orangecat624.lrchud.works.scanWorkFolder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.util.Locale
import java.util.UUID

private const val MAX_COVER_BYTES = 8 * 1024 * 1024
internal const val WORKS_NOTICE_VISIBLE_MS = 5_000L

internal data class WorksNotice(
    val id: Long,
    val text: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorksScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val pageActive = LocalLrcPageActive.current
    var works by remember { mutableStateOf<List<Work>>(emptyList()) }
    var activeWorkId by remember { mutableStateOf<String?>(null) }
    var serviceRunning by remember { mutableStateOf(OverlayService.isRunning) }
    var currentTrackTitle by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<WorksNotice?>(null) }
    var noticeSerial by remember { mutableStateOf(0L) }
    var renameWorkId by rememberSaveable { mutableStateOf<String?>(null) }
    var coverWorkId by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteWorkId by rememberSaveable { mutableStateOf<String?>(null) }
    var manualBindWorkId by rememberSaveable { mutableStateOf<String?>(null) }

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

    fun showNotice(text: String) {
        noticeSerial += 1
        notice = WorksNotice(id = noticeSerial, text = text)
    }

    // The notice used to be plain remembered state with no owner for clearing
    // it. Give every notice an id so a replacement restarts the full display
    // interval, and only the currently visible notice may clear itself.
    LaunchedEffect(notice?.id) {
        val shown = notice ?: return@LaunchedEffect
        delay(WORKS_NOTICE_VISIBLE_MS)
        if (notice?.id == shown.id) notice = null
    }

    LaunchedEffect(pageActive) {
        if (!pageActive) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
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
    }

    val followWork: (String) -> Unit = { workId ->
        try {
            WorkLibraryStore.setActiveWorkId(context, workId)
            activeWorkId = workId
            if (OverlayService.isRunning) {
                // The user already chose to show the overlay: reload it with this work.
                ContextCompat.startForegroundService(context, Intent(context, OverlayService::class.java))
            }
            onBack()
        } catch (e: Exception) {
            showNotice("开始跟随失败：${e.message ?: e.javaClass.simpleName}")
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
                showNotice("正在扫描字幕文件夹…")
                try {
                    val scanned = withContext(Dispatchers.IO) {
                        scanWorkFolder(context, uri) { !scope.isActive }
                    }
                    val work = Work(
                        id = UUID.randomUUID().toString(),
                        name = scanned.name,
                        folderUri = scanned.folderUri,
                        subtitles = scanned.subtitles,
                        createdAtMs = System.currentTimeMillis(),
                    )
                    withContext(Dispatchers.IO) { WorkLibraryStore.upsert(context, work) }
                    reloadWorks()
                    showNotice(buildString {
                        append("已添加「${scanned.name.take(28)}」：找到 ${scanned.subtitles.size} 个字幕")
                        if (scanned.skippedSubtitleCount > 0) {
                            append("，跳过 ${scanned.skippedSubtitleCount} 个无法解析的字幕文件")
                        }
                    })
                } catch (e: CancellationException) {
                    throw e
                } catch (e: WorkScanException) {
                    showNotice(e.message ?: "无法读取这个文件夹")
                } catch (e: Exception) {
                    showNotice("扫描失败：${e.message ?: e.javaClass.simpleName}")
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
                    val coverFile = withContext(Dispatchers.IO) {
                        WorkLibraryStore.saveCover(context, targetId, bytes)
                    }
                    val applied = withContext(Dispatchers.IO) {
                        val replacement = WorkLibraryStore.replaceCover(context, targetId, coverFile)
                        if (replacement.applied &&
                            replacement.previousCover != null &&
                            replacement.previousCover != coverFile
                        ) {
                            WorkLibraryStore.deleteCover(context, replacement.previousCover)
                        }
                        replacement
                    }
                    if (applied.applied) {
                        reloadWorks()
                        showNotice("封面已更新。")
                    } else {
                        withContext(Dispatchers.IO) {
                            WorkLibraryStore.deleteCover(context, coverFile)
                        }
                        showNotice("这部作品已不存在，未更新封面。")
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    showNotice("更换封面失败：${e.message ?: e.javaClass.simpleName}")
                } finally {
                    busy = false
                }
            }
        }
    }

    val stopFollowing: (Work) -> Unit = { work ->
        context.stopService(Intent(context, OverlayService::class.java))
        WorkLibraryStore.clearActiveWork(context)
        activeWorkId = null
        serviceRunning = false
        showNotice("已停止跟随这部作品。")
    }

    val rescanWork: (Work) -> Unit = { work ->
        val folderUri = work.folderUri
        if (folderUri == null) {
            showNotice("这个作品没有记录原始文件夹，无法重新扫描。")
        } else {
            scope.launch {
                busy = true
                showNotice("正在重新扫描「${work.name.take(24)}」…")
                try {
                    val scanned = withContext(Dispatchers.IO) {
                        scanWorkFolder(context, Uri.parse(folderUri)) { !scope.isActive }
                    }
                    if (scanned.skippedSubtitleCount > 0) {
                        throw WorkScanException(
                            "有 ${scanned.skippedSubtitleCount} 个字幕这次无法读取，已保留原有字幕和手动匹配，请稍后重试",
                        )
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
                    showNotice(buildString {
                        append("重新扫描完成：找到 ${scanned.subtitles.size} 个字幕")
                        if (scanned.skippedSubtitleCount > 0) {
                            append("，跳过 ${scanned.skippedSubtitleCount} 个无法读取的文件")
                        }
                    })
                } catch (e: CancellationException) {
                    throw e
                } catch (e: WorkScanException) {
                    showNotice(e.message ?: "无法重新扫描这个文件夹")
                } catch (e: Exception) {
                    showNotice("重新扫描失败：${e.message ?: e.javaClass.simpleName}")
                } finally {
                    busy = false
                }
            }
        }
    }

    val clearManualBinding: (Work) -> Unit = { work ->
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
                    showNotice("已恢复这首曲目的自动匹配。")
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    showNotice("恢复自动匹配失败：${e.message ?: e.javaClass.simpleName}")
                } finally {
                    busy = false
                }
            }
        }
    }

    WorksBookshelf(
        works = works,
        activeWorkId = activeWorkId,
        serviceRunning = serviceRunning,
        currentTitle = currentTrackTitle,
        busy = busy,
        notice = notice,
        onBack = onBack,
        onAdd = { folderPicker.launch(null) },
        onFollow = { work -> followWork(work.id) },
        onStop = stopFollowing,
        onRename = { work -> renameWorkId = work.id },
        onChangeCover = { work ->
            coverWorkId = work.id
            coverPicker.launch(arrayOf("image/*"))
        },
        onRescan = rescanWork,
        onDelete = { work -> deleteWorkId = work.id },
        onManualMatch = { work -> if (currentTrackTitle != null) manualBindWorkId = work.id },
        onClearManualBinding = clearManualBinding,
    )
    val renameWork = works.firstOrNull { it.id == renameWorkId }
    if (renameWork != null) {
        RenameWorkDialog(
            work = renameWork,
            onDismiss = { renameWorkId = null },
            onSave = { newName ->
                scope.launch {
                    busy = true
                    try {
                        val renamed = withContext(Dispatchers.IO) {
                            WorkLibraryStore.rename(context, renameWork.id, newName)
                        }
                        if (renamed) {
                            reloadWorks()
                            showNotice("作品名称已更新。")
                        } else {
                            showNotice("这部作品已不存在，未改名。")
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        showNotice("作品改名失败：${e.message ?: e.javaClass.simpleName}")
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
                                showNotice("已删除作品字幕夹；原始文件夹未改动。")
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                showNotice("删除作品失败：${e.message ?: e.javaClass.simpleName}")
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
                        showNotice("已记住这首曲目的手动匹配：${subtitle.fileName}")
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        showNotice("保存手动匹配失败：${e.message ?: e.javaClass.simpleName}")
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
private fun RenameWorkDialog(work: Work, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by rememberSaveable(work.id) { mutableStateOf(work.name) }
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

internal fun loadCoverBitmap(file: File, targetPx: Int): ImageBitmap? {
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
