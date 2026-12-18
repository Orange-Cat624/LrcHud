// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.works

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.orangecat624.lrchud.ui.preview.LrcBackdrop
import io.github.orangecat624.lrchud.ui.theme.LocalLrcHudPalette
import io.github.orangecat624.lrchud.works.Work
import io.github.orangecat624.lrchud.works.WorkLibraryStore
import io.github.orangecat624.lrchud.works.WorkSubtitleMatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WorksBookshelf(
    works: List<Work>,
    activeWorkId: String?,
    serviceRunning: Boolean,
    currentTitle: String?,
    busy: Boolean,
    message: String?,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onFollow: (Work) -> Unit,
    onStop: (Work) -> Unit,
    onRename: (Work) -> Unit,
    onChangeCover: (Work) -> Unit,
    onRescan: (Work) -> Unit,
    onDelete: (Work) -> Unit,
    onManualMatch: (Work) -> Unit,
    onClearManualBinding: (Work) -> Unit,
) {
    val palette = LocalLrcHudPalette.current
    val activeWork = works.firstOrNull { it.id == activeWorkId }
    val shelves = remember(works) { works.chunked(3) }

    Box(modifier = Modifier.fillMaxSize()) {
        LrcBackdrop(palette, Modifier.matchParentSize())
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        scrolledContainerColor = Color.Transparent,
                        titleContentColor = palette.headline,
                        navigationIconContentColor = palette.text,
                        actionIconContentColor = palette.buttonContent,
                    ),
                    navigationIcon = {
                        TextButton(
                            onClick = onBack,
                            colors = ButtonDefaults.textButtonColors(contentColor = palette.text),
                        ) { Text("返回", fontSize = 14.sp) }
                    },
                    title = {
                        Text(
                            text = "我的书架",
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    actions = {
                        Button(
                            onClick = onAdd,
                            enabled = !busy,
                            shape = RoundedCornerShape(23.dp),
                            contentPadding = PaddingValues(horizontal = 15.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.buttonBackground,
                                contentColor = palette.buttonContent,
                            ),
                        ) {
                            Text("添加作品", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(Modifier.width(7.dp))
                    },
                )
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "把故事，一册一册收好。",
                        style = MaterialTheme.typography.headlineSmall,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.headline,
                        lineHeight = 30.sp,
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = "每部作品是一册书。点「开始跟随」回到主界面看匹配字幕；需要悬浮窗时，在主界面再打开。",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "支持 LRC · VTT · TXT",
                            color = palette.muted,
                            fontSize = 10.5.sp,
                            letterSpacing = 0.8.sp,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = if (works.isEmpty()) "空书架" else "${works.size} 册藏书",
                            color = palette.accentStrong,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.5.sp,
                        )
                    }
                }
                if (busy) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(top = 11.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = palette.accentStrong,
                        trackColor = palette.line,
                    )
                }
                if (message != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(top = 10.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = palette.surface.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, palette.themeBorder),
                    ) {
                        Text(
                            text = message,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.text,
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 13.dp, bottom = 34.dp),
                    verticalArrangement = Arrangement.spacedBy(17.dp),
                ) {
                    if (works.isEmpty() && !busy) {
                        item(key = "empty-shelf") {
                            EmptyBookshelf(onAdd = onAdd)
                        }
                    } else {
                        if (activeWork != null) {
                            item(key = "reading-slip-${activeWork.id}") {
                                ActiveReadingSlip(
                                    work = activeWork,
                                    isRunning = serviceRunning,
                                    currentTitle = currentTitle,
                                    busy = busy,
                                    onManualMatch = { onManualMatch(activeWork) },
                                    onClearManualBinding = { onClearManualBinding(activeWork) },
                                )
                            }
                        }
                        items(shelves, key = { row -> row.joinToString("|") { it.id } }) { row ->
                            ShelfRow(
                                row = row,
                                activeWorkId = activeWorkId,
                                busy = busy,
                                onFollow = onFollow,
                                onStop = onStop,
                                onRename = onRename,
                                onChangeCover = onChangeCover,
                                onRescan = onRescan,
                                onDelete = onDelete,
                            )
                        }
                        item(key = "shelf-hint") {
                            Text(
                                text = "每本书右上角的「···」\n可改名、换封面、重新扫描或删除。",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp),
                                color = palette.muted,
                                fontSize = 11.sp,
                                lineHeight = 17.sp,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShelfRow(
    row: List<Work>,
    activeWorkId: String?,
    busy: Boolean,
    onFollow: (Work) -> Unit,
    onStop: (Work) -> Unit,
    onRename: (Work) -> Unit,
    onChangeCover: (Work) -> Unit,
    onRescan: (Work) -> Unit,
    onDelete: (Work) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            row.forEach { work ->
                ShelfBook(
                    work = work,
                    isActive = work.id == activeWorkId,
                    busy = busy,
                    onFollow = { onFollow(work) },
                    onStop = { onStop(work) },
                    onRename = { onRename(work) },
                    onChangeCover = { onChangeCover(work) },
                    onRescan = { onRescan(work) },
                    onDelete = { onDelete(work) },
                    modifier = Modifier.weight(1f),
                )
            }
            repeat(3 - row.size) {
                Spacer(Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(9.dp))
        ShelfBoard(Modifier.fillMaxWidth())
    }
}

@Composable
private fun ShelfBook(
    work: Work,
    isActive: Boolean,
    busy: Boolean,
    onFollow: () -> Unit,
    onStop: () -> Unit,
    onRename: () -> Unit,
    onChangeCover: () -> Unit,
    onRescan: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLrcHudPalette.current
    var menuOpen by remember(work.id) { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            BookshelfCover(work = work, modifier = Modifier.fillMaxWidth())
            if (isActive) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 8.dp, top = 8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(palette.accentStrong)
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = "在读",
                        color = palette.buttonContent,
                        fontSize = 9.sp,
                        lineHeight = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 1.dp, end = 1.dp),
            ) {
                BookOptionsButton(
                    contentDescription = "${work.name} 的更多操作",
                    onClick = { menuOpen = true },
                )
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("改名") },
                        enabled = !busy,
                        onClick = { menuOpen = false; onRename() },
                    )
                    DropdownMenuItem(
                        text = { Text("换封面") },
                        enabled = !busy,
                        onClick = { menuOpen = false; onChangeCover() },
                    )
                    DropdownMenuItem(
                        text = { Text("重新扫描") },
                        enabled = !busy,
                        onClick = { menuOpen = false; onRescan() },
                    )
                    DropdownMenuItem(
                        text = { Text("删除") },
                        enabled = !busy,
                        onClick = { menuOpen = false; onDelete() },
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = work.name,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 36.dp),
            color = palette.headline,
            fontSize = 13.5.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = buildString {
                append("${work.subtitles.size} 个字幕")
                if (isActive) append(" · 在读")
            },
            color = palette.muted,
            fontSize = 10.5.sp,
            letterSpacing = 0.2.sp,
        )
        Spacer(Modifier.height(8.dp))
        if (isActive) {
            Button(
                onClick = onStop,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(horizontal = 4.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accentStrong,
                    contentColor = palette.buttonContent,
                ),
            ) {
                Text("停止跟随", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        } else {
            OutlinedButton(
                onClick = onFollow,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(horizontal = 4.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.accentStrong),
                border = BorderStroke(1.dp, palette.accentStrong.copy(alpha = 0.5f)),
            ) {
                Text("开始跟随", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
}

@Composable
private fun BookshelfCover(work: Work, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val palette = LocalLrcHudPalette.current
    var bitmap by remember(work.coverFile) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(work.coverFile) {
        bitmap = withContext(Dispatchers.IO) {
            val file = work.coverFile?.let { WorkLibraryStore.coverFile(context, it) } ?: return@withContext null
            loadCoverBitmap(file, 320)
        }
    }
    val shape = RoundedCornerShape(topStart = 7.dp, topEnd = 18.dp, bottomEnd = 16.dp, bottomStart = 7.dp)
    Box(modifier = modifier.aspectRatio(0.72f)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(start = 5.dp, top = 5.dp)
                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomEnd = 14.dp, bottomStart = 4.dp))
                .background(palette.surface.copy(alpha = 0.95f)),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(end = 5.dp, bottom = 5.dp)
                .clip(shape),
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
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(palette.accentStrong, palette.accent))),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(9.dp)
                        .border(1.dp, palette.buttonContent.copy(alpha = 0.48f), RoundedCornerShape(6.dp)),
                )
                Text(
                    text = work.name.firstOrNull { !it.isWhitespace() }?.toString() ?: "书",
                    modifier = Modifier.align(Alignment.Center),
                    color = palette.buttonContent.copy(alpha = 0.94f),
                    fontSize = 46.sp,
                    lineHeight = 48.sp,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .width(12.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Black.copy(alpha = 0.24f), Color.Transparent),
                        ),
                    ),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.18f)),
            )
        }
    }
}

@Composable
private fun BookOptionsButton(
    contentDescription: String,
    onClick: () -> Unit,
) {
    val palette = LocalLrcHudPalette.current
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(palette.surface.copy(alpha = 0.86f)),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(16.dp)) {
                val gap = size.width / 4f
                val radius = size.minDimension * 0.105f
                repeat(3) { index ->
                    drawCircle(
                        color = palette.text,
                        radius = radius,
                        center = Offset(gap * (index + 1), size.height / 2f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ShelfBoard(modifier: Modifier = Modifier) {
    val palette = LocalLrcHudPalette.current
    val shape = RoundedCornerShape(7.dp)
    val highlight = lerp(palette.accentStrong, Color.White, if (palette.isDark) 0.24f else 0.22f)
    val shade = lerp(palette.accentStrong, Color.Black, if (palette.isDark) 0.22f else 0.26f)
    Box(
        modifier = modifier
            .height(14.dp)
            .shadow(6.dp, shape)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(highlight, palette.accentStrong, shade))),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.26f)),
        )
    }
}

@Composable
private fun ActiveReadingSlip(
    work: Work,
    isRunning: Boolean,
    currentTitle: String?,
    busy: Boolean,
    onManualMatch: () -> Unit,
    onClearManualBinding: () -> Unit,
) {
    val palette = LocalLrcHudPalette.current
    val matched = WorkSubtitleMatcher.match(currentTitle, work)
    val bindingKey = currentTitle?.takeIf { it.isNotBlank() }?.let(WorkSubtitleMatcher::bindingKey)
    val hasManualBinding = bindingKey != null && work.manualBindings.containsKey(bindingKey)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(12.dp, RoundedCornerShape(26.dp)),
        shape = RoundedCornerShape(26.dp),
        color = palette.accentStrong,
        contentColor = palette.buttonContent,
        border = BorderStroke(1.dp, palette.buttonContent.copy(alpha = 0.12f)),
    ) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 15.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(palette.buttonContent.copy(alpha = 0.14f))
                        .border(1.dp, palette.buttonContent.copy(alpha = 0.4f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "读",
                        color = palette.buttonContent,
                        fontFamily = FontFamily.Serif,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.width(11.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isRunning) "悬浮字幕已开启" else "正在读这一本",
                        color = palette.buttonContent.copy(alpha = 0.78f),
                        fontSize = 10.5.sp,
                        letterSpacing = 0.7.sp,
                    )
                    Text(
                        text = work.name,
                        color = palette.buttonContent,
                        fontSize = 16.sp,
                        lineHeight = 21.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.height(11.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(palette.buttonContent.copy(alpha = 0.16f)),
            )
            Spacer(Modifier.height(11.dp))
            if (currentTitle == null) {
                Text(
                    text = "等待 DLsite Sound 播放…",
                    color = palette.buttonContent.copy(alpha = 0.86f),
                    fontSize = 12.5.sp,
                )
            } else {
                Text(
                    text = "当前曲目：$currentTitle",
                    color = palette.buttonContent,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = when {
                        matched == null -> "未匹配到字幕，可以手动指定一次。"
                        hasManualBinding -> "已手动匹配：${matched.fileName}"
                        else -> "已匹配：${matched.fileName}"
                    },
                    color = palette.buttonContent.copy(alpha = 0.86f),
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    fontWeight = if (matched == null) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = onManualMatch,
                        enabled = !busy,
                        colors = ButtonDefaults.textButtonColors(contentColor = palette.buttonContent),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    ) { Text(if (matched == null) "手动匹配" else "更改手动匹配", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                    if (hasManualBinding) {
                        TextButton(
                            onClick = onClearManualBinding,
                            enabled = !busy,
                            colors = ButtonDefaults.textButtonColors(contentColor = palette.buttonContent),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        ) { Text("恢复自动匹配", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyBookshelf(onAdd: () -> Unit) {
    val palette = LocalLrcHudPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 32.dp, bottom = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(
            modifier = Modifier
                .width(102.dp)
                .aspectRatio(0.72f),
        ) {
            val outline = palette.accentStrong.copy(alpha = 0.45f)
            drawRoundRect(
                color = outline,
                cornerRadius = CornerRadius(13.dp.toPx()),
                style = Stroke(
                    width = 1.4.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(9.dp.toPx(), 6.dp.toPx())),
                ),
            )
            val centerX = size.width / 2f
            val centerY = size.height / 2f
            val arm = 12.dp.toPx()
            drawLine(
                color = outline,
                start = Offset(centerX - arm, centerY),
                end = Offset(centerX + arm, centerY),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = outline,
                start = Offset(centerX, centerY - arm),
                end = Offset(centerX, centerY + arm),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
        Spacer(Modifier.height(24.dp))
        Text(
            text = "书架还空着。",
            style = MaterialTheme.typography.headlineSmall,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.SemiBold,
            color = palette.headline,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "添加第一部作品，把散落的字幕收成一册书。",
            color = palette.muted,
            fontSize = 13.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(17.dp))
        Button(
            onClick = onAdd,
            shape = RoundedCornerShape(26.dp),
            contentPadding = PaddingValues(horizontal = 22.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.buttonBackground,
                contentColor = palette.buttonContent,
            ),
        ) { Text("添加第一部作品", fontWeight = FontWeight.SemiBold) }
        Spacer(Modifier.height(11.dp))
        Text(
            text = "支持 LRC · VTT · TXT",
            color = palette.muted,
            fontSize = 11.sp,
            letterSpacing = 0.5.sp,
        )
    }
}
