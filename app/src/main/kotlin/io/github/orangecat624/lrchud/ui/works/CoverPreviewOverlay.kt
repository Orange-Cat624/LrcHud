// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.works

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import io.github.orangecat624.lrchud.works.MAX_GALLERY_IMAGE_BYTES
import io.github.orangecat624.lrchud.works.MAX_GALLERY_IMAGES
import io.github.orangecat624.lrchud.works.MAX_GALLERY_TOTAL_BYTES
import io.github.orangecat624.lrchud.works.Work
import io.github.orangecat624.lrchud.works.WorkLibraryStore
import io.github.orangecat624.lrchud.works.isDecodableGalleryImage
import io.github.orangecat624.lrchud.works.readGalleryImageBytes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val PREVIEW_MAX_BITMAP_SIDE = 2048

private val GalleryInk = Color(0xFF0E0A13)
private val GalleryPlum = Color(0xFF211522)
private val GalleryIvory = Color(0xFFFFF4E7)
private val GalleryMuted = Color(0xFFD7C4D4)
private val GalleryGold = Color(0xFFFFD2A2)
private val GalleryLilac = Color(0xFFC4B0F0)

/**
 * The dark, full-screen artwork preview, now also the work's gallery manager.
 *
 * All images are private copies. Horizontal swipes only browse; edits are
 * explicit: append via multi-select, set the current page as cover, move the
 * current image one slot, or remove it (the original work folder is untouched).
 */
@Composable
internal fun CoverPreviewOverlay(
    work: Work,
    onDismiss: () -> Unit,
    onWorkChanged: (Work) -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    var currentWork by remember(work.id) { mutableStateOf(work) }
    var busy by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var pendingRemoval by remember { mutableStateOf<String?>(null) }
    val gallery = currentWork.galleryFiles
    val initialPage = remember(work.id) {
        gallery.indexOf(work.coverFile).takeIf { it >= 0 } ?: 0
    }
    val pagerState = rememberPagerState(initialPage = initialPage) { gallery.size.coerceAtLeast(1) }
    val thumbnailState = rememberLazyListState()

    fun publish(updated: Work) {
        currentWork = updated
        onWorkChanged(updated)
    }

    val addLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isEmpty() || busy) return@rememberLauncherForActivityResult
        val workId = currentWork.id
        val oldSize = currentWork.galleryFiles.size
        scope.launch {
            busy = true
            errorText = null
            feedback = null
            try {
                val result = withContext(Dispatchers.IO) {
                    var skipped = 0
                    val capacity = (MAX_GALLERY_IMAGES - oldSize).coerceAtLeast(0)
                    val candidates = uris.take(capacity)
                    skipped += uris.size - candidates.size
                    val existingBytes = currentWork.galleryFiles.sumOf {
                        WorkLibraryStore.coverFile(context, it)?.length() ?: 0L
                    }
                    var newBytes = 0L
                    val accepted = mutableListOf<ByteArray>()
                    candidates.forEach { uri ->
                        try {
                            val bytes = readGalleryImageBytes(context, uri, MAX_GALLERY_IMAGE_BYTES)
                            require(isDecodableGalleryImage(bytes)) { "图片无法解码" }
                            require(existingBytes + newBytes + bytes.size <= MAX_GALLERY_TOTAL_BYTES) {
                                "图库总大小超过限制"
                            }
                            accepted += bytes
                            newBytes += bytes.size
                        } catch (_: Exception) {
                            skipped++
                        }
                    }
                    if (accepted.isEmpty()) {
                        return@withContext GalleryAddResult(null, 0, skipped)
                    }
                    val updated = WorkLibraryStore.addGalleryImages(context, workId, accepted)
                    GalleryAddResult(updated, accepted.size, skipped)
                }
                val updated = result.work
                if (updated != null) {
                    publish(updated)
                    pagerState.scrollToPage(oldSize)
                    feedback = buildString {
                        append("已添加 ${result.added} 张图片")
                        if (result.skipped > 0) append("，跳过 ${result.skipped} 张无法读取、超过限制或超出容量的图片")
                    }
                } else {
                    errorText = "这部作品已不存在，未能添加图片。"
                }
            } catch (e: Exception) {
                errorText = "添加图片失败：${e.message ?: e.javaClass.simpleName}"
            } finally {
                busy = false
            }
        }
    }

    fun setCurrentAsCover() {
        if (busy) return
        val page = pagerState.currentPage
        val imageName = currentWork.galleryFiles.getOrNull(page) ?: return
        val workId = currentWork.id
        scope.launch {
            busy = true
            errorText = null
            try {
                val updated = withContext(Dispatchers.IO) {
                    WorkLibraryStore.setGalleryCover(context, workId, imageName)
                }
                if (updated != null) {
                    publish(updated)
                    feedback = "已设为封面。"
                } else {
                    errorText = "这部图片已不存在，未更新封面。"
                }
            } catch (e: Exception) {
                errorText = "设置封面失败：${e.message ?: e.javaClass.simpleName}"
            } finally {
                busy = false
            }
        }
    }

    fun moveCurrentImage(delta: Int) {
        if (busy) return
        val page = pagerState.currentPage
        val imageName = currentWork.galleryFiles.getOrNull(page) ?: return
        if (page + delta !in currentWork.galleryFiles.indices) return
        val workId = currentWork.id
        scope.launch {
            busy = true
            errorText = null
            try {
                val updated = withContext(Dispatchers.IO) {
                    WorkLibraryStore.moveGalleryImage(context, workId, imageName, delta)
                }
                if (updated != null) {
                    publish(updated)
                    val newIndex = updated.galleryFiles.indexOf(imageName)
                    if (newIndex >= 0) pagerState.scrollToPage(newIndex)
                    feedback = if (delta < 0) "已前移一位。" else "已后移一位。"
                } else {
                    errorText = "这部作品或图片已不存在，未移动位置。"
                }
            } catch (e: Exception) {
                errorText = "移动图片失败：${e.message ?: e.javaClass.simpleName}"
            } finally {
                busy = false
            }
        }
    }

    fun removeImage(imageName: String) {
        if (busy) return
        val oldIndex = currentWork.galleryFiles.indexOf(imageName)
        if (oldIndex < 0) return
        val removedWasCover = imageName == currentWork.coverFile
        val workId = currentWork.id
        scope.launch {
            busy = true
            errorText = null
            try {
                val updated = withContext(Dispatchers.IO) {
                    WorkLibraryStore.removeGalleryImage(context, workId, imageName)
                }
                if (updated != null) {
                    publish(updated)
                    val target = oldIndex.coerceAtMost((updated.galleryFiles.size - 1).coerceAtLeast(0))
                    pagerState.scrollToPage(target)
                    feedback = when {
                        updated.galleryFiles.isEmpty() -> "已移出最后一张图片；原始作品文件未改动。"
                        removedWasCover && updated.coverFile != null ->
                            "已从图库移出；由相邻图片接替封面，原始作品文件未改动。"
                        else -> "已从图库移出；原始作品文件未改动。"
                    }
                } else {
                    errorText = "这张图片已不在图库中。"
                }
            } catch (e: Exception) {
                errorText = "移出图片失败：${e.message ?: e.javaClass.simpleName}"
            } finally {
                pendingRemoval = null
                busy = false
            }
        }
    }

    BackHandler(onBack = onDismiss)
    DisposableEffect(view) {
        val window = context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previousLightStatus = controller?.isAppearanceLightStatusBars
        val previousLightNavigation = controller?.isAppearanceLightNavigationBars
        controller?.isAppearanceLightStatusBars = false
        controller?.isAppearanceLightNavigationBars = false
        onDispose {
            if (previousLightStatus != null) controller.isAppearanceLightStatusBars = previousLightStatus
            if (previousLightNavigation != null) controller.isAppearanceLightNavigationBars = previousLightNavigation
        }
    }

    val entrance = remember(work.id) { Animatable(0f) }
    LaunchedEffect(work.id) {
        entrance.snapTo(0f)
        entrance.animateTo(1f, tween(durationMillis = 460, easing = FastOutSlowInEasing))
    }
    val settled = FastOutSlowInEasing.transform(entrance.value)

    val lightMotion = rememberInfiniteTransition(label = "cover-preview-light")
    val lightBreath by lightMotion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "cover-preview-light-breath",
    )

    val pageIndex = pagerState.currentPage.coerceIn(0, (gallery.size - 1).coerceAtLeast(0))
    val currentImage = gallery.getOrNull(pageIndex)
    val currentIsCover = currentImage != null && currentImage == currentWork.coverFile

    LaunchedEffect(pagerState.currentPage, gallery) {
        if (gallery.isNotEmpty()) {
            thumbnailState.animateScrollToItem((pagerState.currentPage - 1).coerceAtLeast(0))
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(10f)
                .graphicsLayer { alpha = entrance.value }
                .background(GalleryInk),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(GalleryPlum, GalleryInk))),
            )
            CoverPreviewLighting(breath = lightBreath, modifier = Modifier.fillMaxSize())
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 20.dp, top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(GalleryGold),
                    )
                    Spacer(Modifier.width(9.dp))
                    Text(
                        text = "封面与图库",
                        color = GalleryIvory.copy(alpha = 0.9f),
                        fontSize = 14.sp,
                        letterSpacing = 2.0.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.weight(1f))
                    if (gallery.isNotEmpty()) {
                        Text(
                            text = "${pageIndex + 1} / ${gallery.size}",
                            color = GalleryGold.copy(alpha = 0.94f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp,
                        )
                        Spacer(Modifier.width(12.dp))
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.085f))
                            .border(1.dp, Color.White.copy(alpha = 0.17f), RoundedCornerShape(50))
                            .clickable(onClickLabel = "关闭图库", role = Role.Button, onClick = onDismiss)
                            .padding(horizontal = 17.dp, vertical = 9.dp),
                    ) {
                        Text("关闭", color = GalleryIvory, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                        beyondViewportPageCount = 1,
                        userScrollEnabled = gallery.size > 1,
                    ) { page ->
                        GalleryPagerPage(
                            workName = currentWork.name,
                            imageName = gallery.getOrNull(page),
                            page = page,
                            isCover = gallery.getOrNull(page) != null &&
                                gallery.getOrNull(page) == currentWork.coverFile,
                            settled = settled,
                        )
                    }
                }

                if (gallery.isNotEmpty()) {
                    LazyRow(
                        state = thumbnailState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(76.dp),
                        contentPadding = PaddingValues(horizontal = 22.dp),
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        itemsIndexed(gallery, key = { _, imageName -> imageName }) { index, imageName ->
                            GalleryThumbnail(
                                imageName = imageName,
                                selected = index == pageIndex,
                                isCover = imageName == currentWork.coverFile,
                                enabled = !busy,
                                onClick = {
                                    scope.launch { pagerState.animateScrollToPage(index) }
                                },
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp)
                        .padding(top = 4.dp, bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = currentWork.name,
                        color = GalleryIvory,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 20.sp,
                        lineHeight = 26.sp,
                        letterSpacing = 0.2.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = when {
                            gallery.isEmpty() -> "还没有图片 · 添加作品图片，让封面更合心意"
                            gallery.size == 1 -> "完整封面 · 保留原始比例 · 当前封面"
                            currentIsCover -> "左右滑动欣赏 · 第 ${pageIndex + 1} 张为当前封面"
                            else -> "左右滑动欣赏 · 保留原始比例"
                        },
                        color = if (currentIsCover) GalleryGold.copy(alpha = 0.95f) else GalleryMuted.copy(alpha = 0.84f),
                        fontSize = 11.5.sp,
                        letterSpacing = 0.45.sp,
                        textAlign = TextAlign.Center,
                    )
                    if (feedback != null || errorText != null) {
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = errorText ?: feedback.orEmpty(),
                            color = if (errorText != null) Color(0xFFFFA8A8) else GalleryGold.copy(alpha = 0.9f),
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(9.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = { addLauncher.launch(arrayOf("image/*")) },
                            enabled = !busy && gallery.size < MAX_GALLERY_IMAGES,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(22.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White.copy(alpha = 0.12f),
                                contentColor = GalleryIvory,
                                disabledContainerColor = Color.White.copy(alpha = 0.05f),
                                disabledContentColor = GalleryIvory.copy(alpha = 0.4f),
                            ),
                        ) {
                            Text(
                                text = if (busy) "处理中…" else "＋ 添加图片",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                        }
                        Button(
                            onClick = ::setCurrentAsCover,
                            enabled = currentImage != null && !currentIsCover && !busy,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(22.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GalleryGold,
                                contentColor = Color(0xFF2A1924),
                                disabledContainerColor = GalleryGold.copy(alpha = 0.18f),
                                disabledContentColor = GalleryIvory.copy(alpha = 0.65f),
                            ),
                        ) {
                            Text(
                                text = if (currentIsCover) "✓ 当前封面" else "设为封面",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                    if (currentImage != null) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(
                                onClick = { moveCurrentImage(-1) },
                                enabled = !busy && pageIndex > 0,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(19.dp),
                                contentPadding = PaddingValues(horizontal = 3.dp, vertical = 0.dp),
                                border = BorderStroke(1.dp, GalleryMuted.copy(alpha = 0.35f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = GalleryIvory),
                            ) { Text("← 前移", fontSize = 12.sp, maxLines = 1) }
                            OutlinedButton(
                                onClick = { moveCurrentImage(1) },
                                enabled = !busy && pageIndex < gallery.lastIndex,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(19.dp),
                                contentPadding = PaddingValues(horizontal = 3.dp, vertical = 0.dp),
                                border = BorderStroke(1.dp, GalleryMuted.copy(alpha = 0.35f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = GalleryIvory),
                            ) { Text("后移 →", fontSize = 12.sp, maxLines = 1) }
                            OutlinedButton(
                                onClick = { pendingRemoval = currentImage },
                                enabled = !busy,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(19.dp),
                                contentPadding = PaddingValues(horizontal = 3.dp, vertical = 0.dp),
                                border = BorderStroke(1.dp, Color(0xFFFFB0A6).copy(alpha = 0.42f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFFD0C8)),
                            ) { Text("移出图库", fontSize = 12.sp, maxLines = 1) }
                        }
                    }
                }
            }
        }
    }

    val removing = pendingRemoval
    if (removing != null) {
        AlertDialog(
            onDismissRequest = { if (!busy) pendingRemoval = null },
            title = { Text("从图库移出这张图片？") },
            text = {
                Text(
                    if (removing == currentWork.coverFile && currentWork.galleryFiles.size > 1) {
                        "只会从幕读的私有图库移除，不会删除原始作品文件。当前封面会由相邻图片接替。"
                    } else {
                        "只会从幕读的私有图库移除，不会删除原始作品文件。"
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = { removeImage(removing) }, enabled = !busy) { Text("移出") }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemoval = null }, enabled = !busy) { Text("取消") }
            },
        )
    }
}

private data class GalleryAddResult(val work: Work?, val added: Int, val skipped: Int)

@Composable
private fun GalleryPagerPage(
    workName: String,
    imageName: String?,
    page: Int,
    isCover: Boolean,
    settled: Float,
) {
    val context = LocalContext.current
    var bitmap by remember(imageName) { mutableStateOf<ImageBitmap?>(null) }
    var loadFinished by remember(imageName) { mutableStateOf(false) }
    LaunchedEffect(imageName) {
        bitmap = withContext(Dispatchers.IO) {
            val file = imageName?.let { WorkLibraryStore.coverFile(context, it) }
                ?: return@withContext null
            loadCoverForPreview(file)
        }
        loadFinished = true
    }
    BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val aspect = bitmap?.let { it.width.toFloat() / it.height.toFloat() } ?: 0.72f
        val availableWidth = (maxWidth - 8.dp).coerceAtLeast(1.dp)
        val availableHeight = (maxHeight - 16.dp).coerceAtLeast(1.dp)
        val width = if (aspect >= availableWidth.value / availableHeight.value) {
            availableWidth
        } else {
            availableHeight * aspect
        }
        val height = width / aspect
        val loaded = bitmap
        when {
            loaded != null -> PreviewArtwork(
                bitmap = loaded,
                contentDescription = if (isCover) "$workName 当前封面" else "$workName 图库图片 ${page + 1}",
                width = width,
                height = height,
                settled = settled,
            )
            imageName != null && !loadFinished -> CircularProgressIndicator(
                modifier = Modifier.size(34.dp),
                color = GalleryGold,
                trackColor = Color.White.copy(alpha = 0.12f),
                strokeWidth = 2.5.dp,
            )
            else -> PreviewFallback(name = workName, width = width, height = height, settled = settled)
        }
    }
}

@Composable
private fun GalleryThumbnail(
    imageName: String,
    selected: Boolean,
    isCover: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(11.dp)
    Box(
        modifier = Modifier
            .size(width = 54.dp, height = 62.dp)
            .clip(shape)
            .background(Color(0xFF302332))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) GalleryGold else Color.White.copy(alpha = 0.2f),
                shape = shape,
            )
            .clickable(
                enabled = enabled,
                onClickLabel = if (isCover) "查看当前封面图片" else "查看第 ${imageName.take(8)} 张图片",
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        GalleryThumbnailImage(imageName = imageName, modifier = Modifier.fillMaxSize().padding(if (selected) 2.dp else 0.dp))
        if (isCover) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(GalleryGold)
                    .border(1.dp, GalleryInk.copy(alpha = 0.75f), CircleShape),
            )
        }
    }
}

/** Shared by the gallery filmstrip and the post-import cover chooser. */
@Composable
internal fun GalleryThumbnailImage(imageName: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var bitmap by remember(imageName) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(imageName) {
        bitmap = withContext(Dispatchers.IO) {
            WorkLibraryStore.coverFile(context, imageName)?.let { loadCoverBitmap(it, 180) }
        }
    }
    val loaded = bitmap
    if (loaded != null) {
        Image(
            bitmap = loaded,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        Box(modifier = modifier.background(Color(0xFF3B2A3A)))
    }
}

@Composable
private fun CoverPreviewLighting(
    breath: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val warm = GalleryGold
        val cool = GalleryLilac
        val warmPulse = 0.88f + 0.12f * breath
        val coolPulse = 0.92f + 0.08f * (1f - breath)

        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0f to warm.copy(alpha = 0.30f * warmPulse),
                    0.38f to Color(0xFFE7AA8A).copy(alpha = 0.13f * warmPulse),
                    0.76f to Color(0xFFB77392).copy(alpha = 0.035f),
                    1f to Color.Transparent,
                ),
                center = Offset(w * 0.13f, h * (0.16f + 0.012f * breath)),
                radius = w * 1.06f,
            ),
        )
        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0f to cool.copy(alpha = 0.23f * coolPulse),
                    0.43f to Color(0xFF8B74C7).copy(alpha = 0.10f * coolPulse),
                    0.78f to Color(0xFF694C89).copy(alpha = 0.035f),
                    1f to Color.Transparent,
                ),
                center = Offset(w * 0.94f, h * (0.10f + 0.014f * (1f - breath))),
                radius = w * 0.94f,
            ),
        )

        val warmBeam = Path().apply {
            moveTo(w * 0.01f, 0f)
            lineTo(w * 0.28f, 0f)
            lineTo(w * 0.63f, h * 0.79f)
            lineTo(w * 0.08f, h * 0.63f)
            close()
        }
        drawPath(
            path = warmBeam,
            brush = Brush.linearGradient(
                colors = listOf(
                    warm.copy(alpha = 0.105f * warmPulse),
                    warm.copy(alpha = 0.040f * warmPulse),
                    Color.Transparent,
                ),
                start = Offset(w * 0.07f, 0f),
                end = Offset(w * 0.46f, h * 0.73f),
            ),
        )
        val coolBeam = Path().apply {
            moveTo(w * 0.76f, 0f)
            lineTo(w * 0.93f, 0f)
            lineTo(w * 0.79f, h * 0.57f)
            lineTo(w * 0.47f, h * 0.78f)
            close()
        }
        drawPath(
            path = coolBeam,
            brush = Brush.linearGradient(
                colors = listOf(
                    cool.copy(alpha = 0.095f * coolPulse),
                    cool.copy(alpha = 0.035f * coolPulse),
                    Color.Transparent,
                ),
                start = Offset(w * 0.86f, 0f),
                end = Offset(w * 0.61f, h * 0.70f),
            ),
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFE5C2).copy(alpha = 0.115f * warmPulse),
                    Color(0xFFE2B6A0).copy(alpha = 0.045f),
                    Color.Transparent,
                ),
                center = Offset(w * 0.50f, h * 0.405f),
                radius = w * 0.82f,
            ),
            radius = w * 0.82f,
            center = Offset(w * 0.50f, h * 0.405f),
        )
        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0f to Color.Transparent,
                    0.48f to Color.Transparent,
                    0.78f to Color(0xFF09060D).copy(alpha = 0.24f),
                    1f to Color(0xFF09060D).copy(alpha = 0.72f),
                ),
                center = Offset(w * 0.50f, h * 0.44f),
                radius = w * 1.12f,
            ),
        )
    }
}

@Composable
private fun PreviewArtwork(
    bitmap: ImageBitmap,
    contentDescription: String,
    width: Dp,
    height: Dp,
    settled: Float,
) {
    val shape = RoundedCornerShape(
        topStart = 10.dp,
        topEnd = 26.dp,
        bottomEnd = 24.dp,
        bottomStart = 10.dp,
    )
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .graphicsLayer {
                alpha = settled
                scaleX = 0.935f + 0.065f * settled
                scaleY = 0.935f + 0.065f * settled
                rotationZ = -1.35f * (1f - settled)
                translationY = (1f - settled) * 18.dp.toPx()
            }
            .shadow(
                elevation = 30.dp,
                shape = shape,
                clip = false,
                ambientColor = GalleryGold.copy(alpha = 0.34f),
                spotColor = Color.Black.copy(alpha = 0.60f),
            )
            .clip(shape)
            .background(Color(0xFF2A1C2A)),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.42f),
                            Color.White.copy(alpha = 0.08f),
                            Color(0xFFFFD9B8).copy(alpha = 0.16f),
                        ),
                    ),
                    shape = shape,
                ),
        )
    }
}

@Composable
private fun PreviewFallback(
    name: String,
    width: Dp,
    height: Dp,
    settled: Float,
) {
    val shape = RoundedCornerShape(
        topStart = 10.dp,
        topEnd = 26.dp,
        bottomEnd = 24.dp,
        bottomStart = 10.dp,
    )
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .graphicsLayer {
                alpha = settled
                scaleX = 0.935f + 0.065f * settled
                scaleY = 0.935f + 0.065f * settled
                rotationZ = -1.35f * (1f - settled)
                translationY = (1f - settled) * 18.dp.toPx()
            }
            .shadow(
                elevation = 30.dp,
                shape = shape,
                clip = false,
                ambientColor = GalleryGold.copy(alpha = 0.34f),
                spotColor = Color.Black.copy(alpha = 0.60f),
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFFB97763), Color(0xFF8A5278), Color(0xFF3F2C55)),
                ),
            )
            .border(1.dp, Color.White.copy(alpha = 0.20f), shape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = name.firstOrNull { !it.isWhitespace() }?.toString() ?: "幕",
            color = GalleryIvory.copy(alpha = 0.94f),
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 56.sp,
        )
    }
}

private fun loadCoverForPreview(file: File): ImageBitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > PREVIEW_MAX_BITMAP_SIDE) {
        sample *= 2
    }
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    BitmapFactory.decodeFile(file.path, options)?.asImageBitmap()
}.getOrNull()

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
