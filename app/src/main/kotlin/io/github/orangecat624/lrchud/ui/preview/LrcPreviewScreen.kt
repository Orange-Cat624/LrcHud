// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.preview

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.orangecat624.lrchud.ProbeActivity
import io.github.orangecat624.lrchud.lrc.LrcLoadException
import io.github.orangecat624.lrchud.lrc.LrcLine
import io.github.orangecat624.lrchud.lrc.LoadedLrcFile
import io.github.orangecat624.lrchud.lrc.loadLrcFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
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
        // LRC files are often reported as application/octet-stream or an unknown MIME type.
        filePicker.launch(arrayOf("*/*"))
    }

    LaunchedEffect(selectedUri, loadRequest) {
        val uriString = selectedUri
        if (uriString == null) {
            uiState = LrcPreviewUiState.Empty
            return@LaunchedEffect
        }

        uiState = LrcPreviewUiState.Loading
        uiState = withContext(Dispatchers.IO) {
            try {
                LrcPreviewUiState.Loaded(loadLrcFile(context, Uri.parse(uriString)))
            } catch (e: CancellationException) {
                throw e
            } catch (e: LrcLoadException) {
                LrcPreviewUiState.Error(e.message ?: "读取 LRC 失败")
            } catch (_: SecurityException) {
                LrcPreviewUiState.Error("没有读取这个文件的权限，请重新选择文件")
            } catch (e: IOException) {
                LrcPreviewUiState.Error("读取文件失败：${e.message ?: "未知错误"}")
            } catch (e: RuntimeException) {
                LrcPreviewUiState.Error("读取 LRC 失败：${e.message ?: e.javaClass.simpleName}")
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("幕读 · 字幕") },
                actions = {
                    TextButton(
                        onClick = {
                            context.startActivity(Intent(context, ProbeActivity::class.java))
                        },
                    ) {
                        Text("连接测试")
                    }
                },
            )
        },
    ) { innerPadding ->
        when (val state = uiState) {
            LrcPreviewUiState.Empty -> LrcEmptyContent(
                modifier = Modifier.padding(innerPadding),
                onPickFile = pickFile,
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
}

@Composable
private fun LrcEmptyContent(
    modifier: Modifier,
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
            Text("还没有选择字幕文件", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "选择一个 .lrc 文件后，这里会显示解析出的时间轴和字幕。",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
            Button(onClick = onPickFile) {
                Text("选择 LRC 文件")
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
                Text("重新选择 LRC 文件")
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
    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = file.fileName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = "编码：${file.charsetName} · 共 ${file.document.lines.size} 行 · " +
                    "LRC 偏移：${file.document.offsetMs} ms（暂未应用）",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = onPickFile) {
                Text("更换 LRC 文件")
            }
        }

        HorizontalDivider()

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            itemsIndexed(file.document.lines) { index, line ->
                LrcLineRow(line)
                if (index != file.document.lines.lastIndex) {
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun LrcLineRow(line: LrcLine) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = formatTimestamp(line.timeMs),
            modifier = Modifier.width(104.dp),
            style = MaterialTheme.typography.labelMedium,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = line.text.ifEmpty { "（空字幕）" },
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = if (line.text.isEmpty()) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        )
    }
}

private fun formatTimestamp(timeMs: Long): String {
    val value = timeMs.coerceAtLeast(0L)
    val minutes = value / 60_000L
    val seconds = (value / 1_000L) % 60L
    val millis = value % 1_000L
    return String.format(Locale.US, "[%02d:%02d.%03d]", minutes, seconds, millis)
}
