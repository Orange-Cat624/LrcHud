// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.preview

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.session.PlaybackState
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import io.github.orangecat624.lrchud.OverlaySettingsActivity
import io.github.orangecat624.lrchud.PermissionsActivity
import io.github.orangecat624.lrchud.ProbeActivity
import io.github.orangecat624.lrchud.R
import io.github.orangecat624.lrchud.WorksActivity
import io.github.orangecat624.lrchud.lrc.LrcDocument
import io.github.orangecat624.lrchud.lrc.LrcLine
import io.github.orangecat624.lrchud.lrc.LrcLoadException
import io.github.orangecat624.lrchud.lrc.LoadedLrcFile
import io.github.orangecat624.lrchud.lrc.SubtitleFormat
import io.github.orangecat624.lrchud.lrc.SubtitleParser
import io.github.orangecat624.lrchud.lrc.loadLrcFile
import io.github.orangecat624.lrchud.media.MediaSessionProbeState
import io.github.orangecat624.lrchud.media.hasNotificationAccess
import io.github.orangecat624.lrchud.media.readMediaSessionProbe
import io.github.orangecat624.lrchud.overlay.OverlayLrcStore
import io.github.orangecat624.lrchud.overlay.OverlayService
import io.github.orangecat624.lrchud.sync.LrcSynchronizer
import io.github.orangecat624.lrchud.sync.SyncedLrcLine
import io.github.orangecat624.lrchud.ui.theme.LocalLrcHudPalette
import io.github.orangecat624.lrchud.ui.theme.LrcHudPalette
import io.github.orangecat624.lrchud.ui.theme.ThemeMode
import io.github.orangecat624.lrchud.ui.theme.ThemeSettings
import io.github.orangecat624.lrchud.ui.tutorial.TutorialDialog
import io.github.orangecat624.lrchud.ui.tutorial.TutorialPreferences
import io.github.orangecat624.lrchud.works.Work
import io.github.orangecat624.lrchud.works.WorkLibraryStore
import io.github.orangecat624.lrchud.works.WorkSubtitleMatcher
import java.io.IOException
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

private sealed interface LrcPreviewUiState {
    data object Empty : LrcPreviewUiState
    data object Loading : LrcPreviewUiState
    data class Loaded(val file: LoadedLrcFile) : LrcPreviewUiState
    data class Error(val message: String) : LrcPreviewUiState
}

private data class ActiveWorkPreview(
    val workId: String,
    val workName: String,
    val trackTitle: String?,
    val notificationAccessGranted: Boolean,
    val matchedSubtitleName: String?,
    val file: LoadedLrcFile?,
    val parseFailed: Boolean,
    val probeError: String?,
)

private enum class LrcMainTab {
    SUBTITLES,
    WORKS,
    SETTINGS,
}

@Composable
fun LrcPreviewScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val palette = LocalLrcHudPalette.current
    var selectedUri by rememberSaveable { mutableStateOf<String?>(null) }
    var loadRequest by remember { mutableStateOf(0) }
    var uiState by remember { mutableStateOf<LrcPreviewUiState>(LrcPreviewUiState.Empty) }
    var showTutorial by rememberSaveable {
        mutableStateOf(!TutorialPreferences.hasSeenTutorial(context))
    }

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

    val pickFile: () -> Unit = { filePicker.launch(arrayOf("*/*")) }

    var activeWorkPreview by remember { mutableStateOf<ActiveWorkPreview?>(null) }
    LaunchedEffect(Unit) {
        var knownWorkId: String? = null
        var knownRevision = Long.MIN_VALUE
        var loadedWork: Work? = null
        while (isActive) {
            val workId = WorkLibraryStore.activeWorkId(context)
            val revision = WorkLibraryStore.activeWorkRevision(context)
            if (workId != knownWorkId || revision != knownRevision) {
                knownWorkId = workId
                knownRevision = revision
                loadedWork = withContext(Dispatchers.IO) {
                    if (workId == null) {
                        null
                    } else {
                        WorkLibraryStore.loadAll(context).firstOrNull { it.id == workId }
                    }
                }
                if (loadedWork == null) activeWorkPreview = null
            }
            val work = loadedWork
            if (work != null) {
                val nextPreview = withContext(Dispatchers.IO) {
                    buildActiveWorkPreview(context, work, activeWorkPreview)
                }
                if (nextPreview != activeWorkPreview) activeWorkPreview = nextPreview
            } else {
                activeWorkPreview = null
            }
            delay(ACTIVE_WORK_POLL_INTERVAL_MS)
        }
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
                val loadedFile = loadLrcFile(context, uriString.toUri())
                if (loadedFile.document.lines.none { it.text.isNotBlank() }) {
                    LrcPreviewUiState.Error("这个字幕文件里没有可显示的歌词。")
                } else {
                    LrcPreviewUiState.Loaded(loadedFile)
                }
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
        if (loadedState is LrcPreviewUiState.Loaded) {
            val wasFollowingWork = WorkLibraryStore.activeWorkId(context) != null
            WorkLibraryStore.clearActiveWork(context)
            activeWorkPreview = null
            if (OverlayService.isRunning) {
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
    }

    val openWorks: () -> Unit = {
        context.startActivity(Intent(context, WorksActivity::class.java))
    }
    val openSettings: () -> Unit = {
        context.startActivity(Intent(context, OverlaySettingsActivity::class.java))
    }

    Box(modifier = modifier.fillMaxSize().background(palette.background)) {
        LrcBackdrop(palette, Modifier.fillMaxSize())
        Column(modifier = Modifier.fillMaxSize()) {
            LrcTopBar(
                onOpenPermissions = {
                    context.startActivity(Intent(context, PermissionsActivity::class.java))
                },
                onOpenTutorial = { showTutorial = true },
                onOpenProbe = {
                    context.startActivity(Intent(context, ProbeActivity::class.java))
                },
            )
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                val workPreview = activeWorkPreview
                val workFile = workPreview?.file
                when {
                    workPreview != null && workFile != null -> key(workPreview.workId) {
                        LrcLoadedContent(
                            modifier = Modifier.fillMaxSize(),
                            file = workFile,
                            onPickFile = openWorks,
                            changeLabel = "更换作品",
                            autoFollowInitially = true,
                            sourceIsWork = true,
                            workName = workPreview.workName,
                        )
                    }

                    workPreview != null -> LrcWorkWaitingContent(
                        modifier = Modifier.fillMaxSize(),
                        preview = workPreview,
                        onOpenWorks = openWorks,
                        onOpenPermissions = {
                            context.startActivity(Intent(context, PermissionsActivity::class.java))
                        },
                    )

                    else -> when (val state = uiState) {
                        LrcPreviewUiState.Empty -> LrcEmptyContent(
                            modifier = Modifier.fillMaxSize(),
                            onPickFile = pickFile,
                            onOpenWorks = openWorks,
                        )

                        LrcPreviewUiState.Loading -> LrcLoadingContent(Modifier.fillMaxSize())
                        is LrcPreviewUiState.Error -> LrcErrorContent(
                            modifier = Modifier.fillMaxSize(),
                            message = state.message,
                            onPickFile = pickFile,
                        )

                        is LrcPreviewUiState.Loaded -> LrcLoadedContent(
                            modifier = Modifier.fillMaxSize(),
                            file = state.file,
                            onPickFile = pickFile,
                        )
                    }
                }
            }
            LrcBottomBar(
                selected = LrcMainTab.SUBTITLES,
                onSelect = { tab ->
                    when (tab) {
                        LrcMainTab.SUBTITLES -> Unit
                        LrcMainTab.WORKS -> openWorks()
                        LrcMainTab.SETTINGS -> openSettings()
                    }
                },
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
private fun LrcTopBar(
    onOpenPermissions: () -> Unit,
    onOpenTutorial: () -> Unit,
    onOpenProbe: () -> Unit,
) {
    val context = LocalContext.current
    val palette = LocalLrcHudPalette.current
    val themeSettings = remember(context) { ThemeSettings.get(context) }
    var moreOpen by remember { mutableStateOf(false) }
    val toggleTheme: () -> Unit = {
        val next = if (palette.isDark) ThemeMode.LIGHT else ThemeMode.DARK
        themeSettings.select(next)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(48.dp)
            .padding(start = 24.dp, end = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_brand_cat),
            contentDescription = null,
            modifier = Modifier.size(28.dp),
        )
        Spacer(Modifier.width(9.dp))
        Text(
            text = "幕读",
            color = palette.text,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "LrcHud",
            color = palette.faint,
            fontFamily = FontFamily.Serif,
            fontStyle = FontStyle.Italic,
            fontSize = 11.sp,
        )
        Spacer(Modifier.weight(1f))
        TextButton(
            onClick = onOpenPermissions,
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
            colors = ButtonDefaults.textButtonColors(contentColor = palette.muted),
        ) {
            Text("权限", fontSize = 12.sp, letterSpacing = 0.5.sp)
        }
        Spacer(Modifier.width(1.dp))
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = toggleTheme)
                .semantics {
                    contentDescription = if (palette.isDark) "切换到白昼主题" else "切换到夜间主题"
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(palette.themeButtonBackground)
                    .border(1.dp, palette.themeBorder, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(
                        if (palette.isDark) R.drawable.ic_theme_sun else R.drawable.ic_theme_moon,
                    ),
                    contentDescription = null,
                    tint = palette.text,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Spacer(Modifier.width(1.dp))
        Box {
            TextButton(
                onClick = { moreOpen = true },
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                colors = ButtonDefaults.textButtonColors(contentColor = palette.muted),
            ) {
                Text(
                    text = "···",
                    fontFamily = FontFamily.Serif,
                    fontSize = 19.sp,
                    letterSpacing = 1.sp,
                )
            }
            DropdownMenu(expanded = moreOpen, onDismissRequest = { moreOpen = false }) {
                DropdownMenuItem(
                    text = { Text("使用教程") },
                    onClick = {
                        moreOpen = false
                        onOpenTutorial()
                    },
                )
                DropdownMenuItem(
                    text = { Text("连接测试") },
                    onClick = {
                        moreOpen = false
                        onOpenProbe()
                    },
                )
            }
        }
    }
}

@Composable
private fun LrcBottomBar(
    selected: LrcMainTab,
    onSelect: (LrcMainTab) -> Unit,
) {
    val palette = LocalLrcHudPalette.current
    val dockShape = RoundedCornerShape(30.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .shadow(14.dp, dockShape)
                .clip(dockShape)
                .background(
                    brush = Brush.verticalGradient(
                        listOf(
                            palette.surface.copy(alpha = 0.90f),
                            palette.surface.copy(alpha = 0.72f),
                        ),
                    ),
                    shape = dockShape,
                )
                .border(1.dp, palette.themeBorder, dockShape)
                .padding(5.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LrcBottomItem(
                label = "字幕",
                iconRes = R.drawable.ic_nav_subtitles,
                selected = selected == LrcMainTab.SUBTITLES,
                onClick = { onSelect(LrcMainTab.SUBTITLES) },
                modifier = Modifier.weight(1f),
            )
            LrcBottomItem(
                label = "作品",
                iconRes = R.drawable.ic_nav_works,
                selected = selected == LrcMainTab.WORKS,
                onClick = { onSelect(LrcMainTab.WORKS) },
                modifier = Modifier.weight(1f),
            )
            LrcBottomItem(
                label = "设置",
                iconRes = R.drawable.ic_nav_settings,
                selected = selected == LrcMainTab.SETTINGS,
                onClick = { onSelect(LrcMainTab.SETTINGS) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun LrcBottomItem(
    label: String,
    iconRes: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLrcHudPalette.current
    val itemShape = RoundedCornerShape(25.dp)
    val background by animateColorAsState(
        targetValue = if (selected) palette.accentStrong else Color.Transparent,
        label = "bottomDockItemBackground",
    )
    val foreground by animateColorAsState(
        targetValue = if (selected) palette.buttonContent else palette.muted,
        label = "bottomDockItemContent",
    )
    Box(
        modifier = modifier
            .height(50.dp)
            .clip(itemShape)
            .background(background, itemShape)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = foreground,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = label,
                color = foreground,
                fontSize = 10.sp,
                letterSpacing = 0.8.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            )
        }
    }
}

@Composable
internal fun LrcBackdrop(
    palette: LrcHudPalette,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier) {
        val timeBackdrop = palette.timeBackdrop
        if (timeBackdrop != null) {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(timeBackdrop.top, timeBackdrop.middle, timeBackdrop.bottom),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                ),
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        timeBackdrop.glow.copy(alpha = if (palette.isDark) 0.26f else 0.34f),
                        timeBackdrop.glow.copy(alpha = 0f),
                    ),
                    center = Offset(size.width * 0.95f, size.height * 0.05f),
                    radius = size.width * 1.05f,
                ),
            )
            val center = Offset(size.width * 1.15f, size.height * 0.06f)
            repeat(3) { index ->
                drawCircle(
                    color = palette.text.copy(alpha = if (palette.isDark) 0.035f else 0.05f),
                    radius = size.width * (0.44f + 0.07f * index),
                    center = center,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
            return@Canvas
        }
        if (palette.isDark) {
            drawRect(color = palette.background)
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x3D9D6DD8), Color(0x009D6DD8)),
                    center = Offset(size.width * 1.05f, -size.height * 0.08f),
                    radius = size.width * 1.15f,
                ),
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x24E88D4C), Color(0x00E88D4C)),
                    center = Offset(-size.width * 0.15f, size.height * 1.05f),
                    radius = size.width * 0.95f,
                ),
            )
            val center = Offset(size.width * 1.31f, size.height * 0.06f)
            repeat(6) { index ->
                drawCircle(
                    color = Color.White.copy(alpha = 0.022f),
                    radius = size.width * (0.34f + 0.09f * index),
                    center = center,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
        } else {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFF8F3E9), Color(0xFFF0E9DD)),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                ),
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x40D5B599), Color(0x00D5B599)),
                    center = Offset(size.width * 0.95f, size.height * 0.04f),
                    radius = size.width * 0.95f,
                ),
            )
            val center = Offset(size.width * 0.97f, size.height * 0.05f)
            drawCircle(
                color = Color(0x163A2342),
                radius = size.width * 0.44f,
                center = center,
                style = Stroke(width = 1.dp.toPx()),
            )
            drawCircle(
                color = Color(0x103A2342),
                radius = size.width * (0.44f - 0.055f),
                center = center,
                style = Stroke(width = 1.dp.toPx()),
            )
            var seed = 17L
            repeat(56) {
                seed = (seed * 1103515245L + 12345L) and 0x7FFFFFFFL
                val x = (seed % 1000) / 1000f * size.width
                seed = (seed * 1103515245L + 12345L) and 0x7FFFFFFFL
                val y = (seed % 1000) / 1000f * size.height
                drawCircle(
                    color = Color(0x0C3A2342),
                    radius = 1.1.dp.toPx(),
                    center = Offset(x, y),
                )
            }
        }
    }
}

@Composable
private fun LrcLoadingContent(modifier: Modifier = Modifier) {
    val palette = LocalLrcHudPalette.current
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(
                color = palette.accent,
                strokeWidth = 2.dp,
                modifier = Modifier.size(30.dp),
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = "正在读取字幕…",
                color = palette.muted,
                fontSize = 13.sp,
                letterSpacing = 0.6.sp,
            )
        }
    }
}

@Composable
private fun LrcEmptyContent(
    modifier: Modifier,
    onPickFile: () -> Unit,
    onOpenWorks: () -> Unit,
) {
    val palette = LocalLrcHudPalette.current
    Column(modifier = modifier.padding(horizontal = 16.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    painter = painterResource(R.drawable.ic_brand_cat_large),
                    contentDescription = null,
                    modifier = Modifier
                        .size(116.dp)
                        .clip(CircleShape)
                        .border(1.dp, palette.line, CircleShape),
                )
                Spacer(Modifier.height(25.dp))
                Text(
                    text = "从一部作品开始。",
                    color = palette.headline,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.4).sp,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "选定作品后，字幕会跟着 DLsite Sound 的进度，\n自动出现在这里。",
                    color = palette.muted,
                    fontSize = 14.sp,
                    lineHeight = 23.sp,
                    letterSpacing = 0.3.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(18.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(4.dp)
                            .background(palette.accent, CircleShape),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "本地读取 · 不使用网络",
                        color = palette.faint,
                        fontSize = 10.sp,
                        letterSpacing = 0.7.sp,
                    )
                }
            }
        }
        LrcPrimaryAction(text = "选择作品", onClick = onOpenWorks)
        Spacer(Modifier.height(6.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            TextButton(
                onClick = onPickFile,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                colors = ButtonDefaults.textButtonColors(contentColor = palette.muted),
            ) {
                Text("只有一个字幕文件？手动选择", fontSize = 12.sp, letterSpacing = 0.2.sp)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun LrcErrorContent(
    modifier: Modifier,
    message: String,
    onPickFile: () -> Unit,
) {
    val palette = LocalLrcHudPalette.current
    Column(modifier = modifier.padding(horizontal = 16.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "无法读取字幕",
                    color = palette.headline,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = message,
                    color = palette.error,
                    fontSize = 14.sp,
                    lineHeight = 22.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
        LrcPrimaryAction(text = "重新选择字幕文件", onClick = onPickFile)
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun LrcWorkWaitingContent(
    modifier: Modifier,
    preview: ActiveWorkPreview,
    onOpenWorks: () -> Unit,
    onOpenPermissions: () -> Unit,
) {
    val palette = LocalLrcHudPalette.current
    val hasAccess = preview.notificationAccessGranted
    val message = when {
        !hasAccess -> "需要通知使用权，才能读取 DLsite Sound 的播放进度。"
        preview.probeError != null -> "读取播放进度失败：${preview.probeError}"
        preview.trackTitle == null -> "在 DLsite Sound 里播放这部作品的章节，字幕会自动出现在这里。"
        preview.parseFailed -> "已匹配到「${preview.matchedSubtitleName ?: "字幕文件"}」，但这个字幕无法解析。"
        else -> "「${preview.trackTitle}」还没有匹配到字幕。到作品字幕夹里重新扫描，或为这一章手动绑定字幕。"
    }

    Column(modifier = modifier.padding(horizontal = 16.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    painter = painterResource(R.drawable.ic_brand_cat_large),
                    contentDescription = null,
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .border(1.dp, palette.line, CircleShape),
                )
                Spacer(Modifier.height(22.dp))
                Text(
                    text = "正在跟随作品",
                    color = palette.accent,
                    fontFamily = FontFamily.Serif,
                    fontSize = 10.sp,
                    letterSpacing = 2.sp,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = preview.workName,
                    color = palette.headline,
                    fontSize = 25.sp,
                    lineHeight = 34.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.4).sp,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = message,
                    color = if (preview.probeError != null && hasAccess) palette.error else palette.muted,
                    fontSize = 14.sp,
                    lineHeight = 23.sp,
                    letterSpacing = 0.2.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (hasAccess) {
            LrcPrimaryAction(text = "打开作品字幕夹", onClick = onOpenWorks)
        } else {
            LrcPrimaryAction(text = "去开启权限", onClick = onOpenPermissions)
        }
        Spacer(Modifier.height(15.dp))
    }
}

@Composable
private fun LrcLoadedContent(
    modifier: Modifier,
    file: LoadedLrcFile,
    onPickFile: () -> Unit,
    changeLabel: String = "更换",
    autoFollowInitially: Boolean = false,
    sourceIsWork: Boolean = false,
    workName: String? = null,
) {
    val context = LocalContext.current
    val palette = LocalLrcHudPalette.current
    var liveSyncEnabled by rememberSaveable { mutableStateOf(autoFollowInitially) }
    var mediaState by remember { mutableStateOf<MediaSessionProbeState?>(null) }
    var serviceRunning by remember { mutableStateOf(OverlayService.isRunning) }
    var message by remember { mutableStateOf<String?>(null) }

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

    LaunchedEffect(Unit) {
        while (isActive) {
            serviceRunning = OverlayService.isRunning
            delay(500)
        }
    }

    val startCurrentSourceOverlay: () -> Unit = {
        if (sourceIsWork) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, OverlayService::class.java),
            )
        } else {
            startOverlayService(context, file)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        startCurrentSourceOverlay()
        serviceRunning = true
        message = if (granted) {
            "悬浮字幕已启动。"
        } else {
            "悬浮字幕已启动；未允许通知，可在幕读中停止。"
        }
    }

    val syncedLine = if (liveSyncEnabled) {
        currentSyncedLine(mediaState, file.document)?.takeIf { it.line.text.isNotBlank() }
    } else {
        null
    }
    var pausedPreviewIndex by remember(file.document) { mutableStateOf<Int?>(null) }
    val firstLineIndex = remember(file.document) {
        file.document.lines.indexOfFirst { it.text.isNotBlank() }.let { if (it < 0) 0 else it }
    }
    val heroIndex = syncedLine?.lineIndex
        ?: pausedPreviewIndex?.takeIf { it in file.document.lines.indices }
        ?: firstLineIndex
    LaunchedEffect(syncedLine?.lineIndex, file.document) {
        if (syncedLine != null) pausedPreviewIndex = syncedLine.lineIndex
    }
    val totalLines = file.document.lines.size
    val nowPlaying = syncedLine != null
    val timecode = playbackTimecode(liveSyncEnabled, mediaState)
    val lyricLines = remember(file.document) {
        file.document.lines.withIndex().filter { (_, line) -> line.text.isNotBlank() }
    }

    val overlayClick: () -> Unit = {
        if (serviceRunning) {
            context.stopService(Intent(context, OverlayService::class.java))
            serviceRunning = false
            message = "已停止悬浮字幕。"
        } else {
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
                    startCurrentSourceOverlay()
                    serviceRunning = true
                    message = "悬浮字幕已启动。"
                }
            }
        }
    }

    Box(modifier = modifier) {
        val watermarkSize = if (palette.isDark) 128.sp else 190.sp
        Text(
            text = String.format(Locale.US, "%02d", heroIndex + 1),
            color = palette.headline.copy(alpha = if (palette.isDark) 0.035f else 0.04f),
            fontFamily = FontFamily.Serif,
            fontStyle = if (palette.isDark) FontStyle.Normal else FontStyle.Italic,
            fontSize = watermarkSize,
            lineHeight = watermarkSize,
            letterSpacing = (-0.08f * watermarkSize.value).sp,
            maxLines = 1,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(
                    x = if (palette.isDark) 24.dp else 8.dp,
                    y = if (palette.isDark) 80.dp else 88.dp,
                )
                .clearAndSetSemantics {},
        )

        Column(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 26.dp)) {
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(palette.line))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .border(1.dp, palette.accent.copy(alpha = 0.55f), RoundedCornerShape(5.dp))
                            .padding(horizontal = 7.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = if (file.format == SubtitleFormat.LRC) "LRC" else "VTT",
                            color = palette.accent,
                            fontFamily = FontFamily.Serif,
                            fontSize = 10.sp,
                            letterSpacing = 1.sp,
                        )
                    }
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = file.fileName,
                            color = palette.text,
                            fontSize = 12.5.sp,
                            letterSpacing = 0.2.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = fileDetails(file, workName),
                            color = palette.faint,
                            fontSize = 9.7.sp,
                            letterSpacing = 0.45.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    TextButton(
                        onClick = onPickFile,
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                        colors = ButtonDefaults.textButtonColors(contentColor = palette.muted),
                    ) {
                        Text(
                            text = changeLabel,
                            fontSize = 11.sp,
                            textDecoration = TextDecoration.Underline,
                        )
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(palette.line))
                Spacer(Modifier.height(17.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(5.dp).background(palette.accent, CircleShape))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (nowPlaying) "NOW PLAYING" else "NOW PREVIEWING",
                        color = palette.accent,
                        fontFamily = FontFamily.Serif,
                        fontSize = 10.sp,
                        letterSpacing = 2.sp,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = String.format(Locale.US, "%02d — %02d", heroIndex + 1, totalLines),
                        color = palette.muted,
                        fontFamily = FontFamily.Serif,
                        fontSize = 10.sp,
                        letterSpacing = 1.6.sp,
                    )
                }
            }

            LrcLyricsList(
                lines = lyricLines,
                currentIndex = heroIndex,
                modifier = Modifier.fillMaxWidth().weight(1f),
            )

            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 26.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    EditorialWave(
                        color = palette.accent,
                        isPlaying = liveSyncEnabled &&
                            mediaState?.playbackState == PlaybackState.STATE_PLAYING,
                        modifier = Modifier.width(169.dp).height(26.dp),
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = timecode,
                        color = palette.faint,
                        fontFamily = FontFamily.Serif,
                        fontSize = 10.sp,
                        letterSpacing = 1.3.sp,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(13.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(palette.line))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(5.dp)
                            .background(if (liveSyncEnabled) palette.accent else palette.faint, CircleShape),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "实时同步",
                        color = palette.text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.weight(1f))
                    LrcSyncSwitch(
                        checked = liveSyncEnabled,
                        onCheckedChange = { liveSyncEnabled = it },
                    )
                }
                Spacer(Modifier.height(4.dp))
                LiveSyncDetail(
                    liveSyncEnabled = liveSyncEnabled,
                    state = mediaState,
                    onOpenNotificationSettings = { openNotificationAccessSettings(context) },
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "本地读取 · 不使用网络",
                    color = palette.faint.copy(alpha = 0.76f),
                    fontSize = 9.5.sp,
                    letterSpacing = 0.66.sp,
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 11.dp, bottom = 8.dp),
            ) {
                LrcPrimaryAction(
                    text = if (serviceRunning) "停止悬浮字幕" else "显示悬浮字幕",
                    running = serviceRunning,
                    onClick = overlayClick,
                )
                message?.let { text ->
                    Spacer(Modifier.height(7.dp))
                    Text(
                        text = text,
                        color = palette.muted,
                        fontSize = 10.5.sp,
                        lineHeight = 15.sp,
                        letterSpacing = 0.2.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun LrcLyricsList(
    lines: List<IndexedValue<LrcLine>>,
    currentIndex: Int,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val targetPosition = remember(lines, currentIndex) {
        lines.indexOfFirst { it.index == currentIndex }.coerceAtLeast(0)
    }
    BoxWithConstraints(modifier = modifier) {
        val density = LocalDensity.current
        val viewportHeightPx = with(density) { maxHeight.roundToPx() }
        val edgePadding = maxHeight / 2
        val topInsetPx = with(density) { edgePadding.roundToPx() }
        LaunchedEffect(targetPosition, lines, viewportHeightPx) {
            if (lines.isEmpty()) return@LaunchedEffect
            val target = targetPosition.coerceIn(lines.indices)
            val currentlyVisible = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == target }
            val animate = currentlyVisible != null || abs(target - listState.firstVisibleItemIndex) <= 4
            val item = if (currentlyVisible != null) {
                currentlyVisible
            } else {
                if (animate) {
                    listState.animateScrollToItem(target)
                } else {
                    listState.scrollToItem(target)
                }
                snapshotFlow {
                    listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == target }
                }.filterNotNull().first()
            }
            val viewportCenter = listState.layoutInfo.viewportSize.height / 2
            // LazyList item offsets are measured inside the content padding.
            val delta = item.offset + topInsetPx + item.size / 2 - viewportCenter
            if (delta != 0) {
                listState.animateScrollBy(
                    value = delta.toFloat(),
                    animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
                )
            }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 26.dp)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    val fadeHeight = 30.dp.toPx()
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black),
                            startY = 0f,
                            endY = fadeHeight,
                        ),
                        size = Size(size.width, fadeHeight),
                        blendMode = BlendMode.DstIn,
                    )
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Black, Color.Transparent),
                            startY = size.height - fadeHeight,
                            endY = size.height,
                        ),
                        topLeft = Offset(0f, size.height - fadeHeight),
                        size = Size(size.width, fadeHeight),
                        blendMode = BlendMode.DstIn,
                    )
                },
            contentPadding = PaddingValues(top = edgePadding, bottom = edgePadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            itemsIndexed(lines, key = { _, item -> item.index }) { position, indexed ->
                LrcLyricLine(
                    text = indexed.value.text,
                    isCurrent = indexed.index == currentIndex,
                    distance = abs(position - targetPosition),
                )
            }
        }
    }
}

@Composable
private fun LrcLyricLine(
    text: String,
    isCurrent: Boolean,
    distance: Int,
) {
    val palette = LocalLrcHudPalette.current
    val fontSize = if (isCurrent) currentLyricFontSizeFor(text) else 16.sp
    val color = when {
        isCurrent -> palette.headline
        distance <= 1 -> palette.muted
        distance == 2 -> palette.muted.copy(alpha = 0.82f)
        else -> palette.muted.copy(alpha = 0.62f)
    }
    Text(
        text = text,
        color = color,
        fontSize = fontSize,
        lineHeight = (fontSize.value * if (isCurrent) 1.36f else 1.5f).sp,
        fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
        letterSpacing = if (isCurrent) (-0.035f * fontSize.value).sp else 0.2.sp,
        textAlign = TextAlign.Center,
        maxLines = 4,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = if (isCurrent) 8.dp else 1.dp),
    )
}

private fun currentLyricFontSizeFor(text: String): TextUnit = when {
    text.length > 52 -> 23.sp
    text.length > 36 -> 27.sp
    text.length > 24 -> 31.sp
    text.length > 16 -> 35.sp
    else -> 38.sp
}

private fun formatClock(timeMs: Long): String {
    val value = timeMs.coerceAtLeast(0L)
    return String.format(
        Locale.US,
        "%02d:%02d",
        value / 60_000L,
        (value / 1_000L) % 60L,
    )
}

private fun fileDetails(file: LoadedLrcFile, workName: String?): String = buildString {
    append(workName?.trim()?.takeIf { it.isNotEmpty() } ?: file.charsetName)
    append(" · ")
    append(file.document.lines.size)
    append(" 行")
    if (file.format == SubtitleFormat.LRC) {
        append(" · 偏移 ")
        append(file.document.offsetMs)
        append(" ms")
    }
}

private fun buildActiveWorkPreview(
    context: Context,
    work: Work,
    previous: ActiveWorkPreview?,
): ActiveWorkPreview {
    val probe = readMediaSessionProbe(context)
    val title = probe.title?.trim()?.takeIf { it.isNotEmpty() }
    val matched = if (probe.notificationAccessGranted) {
        WorkSubtitleMatcher.match(title, work)
    } else {
        null
    }
    val cachedFile = previous?.file?.takeIf {
        matched != null && it.fileName == matched.fileName && it.sourceText == matched.text
    }
    val parsed = if (matched != null && cachedFile == null) {
        SubtitleParser.parseForFile(matched.fileName, matched.text)
    } else {
        null
    }
    val file = cachedFile ?: if (matched != null && parsed != null) {
        LoadedLrcFile(
            fileName = matched.fileName,
            charsetName = "作品库",
            sourceText = matched.text,
            format = parsed.format,
            document = parsed.document,
        )
    } else {
        null
    }
    return ActiveWorkPreview(
        workId = work.id,
        workName = work.name,
        trackTitle = title,
        notificationAccessGranted = probe.notificationAccessGranted,
        matchedSubtitleName = matched?.fileName,
        file = file,
        parseFailed = matched != null && file == null,
        probeError = probe.error,
    )
}

private fun playbackTimecode(
    enabled: Boolean,
    state: MediaSessionProbeState?,
): String {
    if (!enabled) return "预览模式"
    val position = state?.estimatedPositionMs ?: return "等待播放"
    val duration = state.durationMs
    return if (duration != null && duration > 0L) {
        "${formatClock(position)} — ${formatClock(duration)}"
    } else {
        formatClock(position)
    }
}

@Composable
private fun EditorialWave(
    color: Color,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    val phase = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var previousFrame = withFrameNanos { it }
        while (isActive) {
            val now = withFrameNanos { it }
            val stepSeconds = (now - previousFrame).coerceIn(0L, 50_000_000L) / 1_000_000_000f
            phase.floatValue = (phase.floatValue + stepSeconds * 3.4f) % 6.2831855f
            previousFrame = now
        }
    }
    Canvas(modifier) {
        val currentPhase = phase.floatValue
        val count = 34
        val barWidth = 2.dp.toPx()
        val gap = 3.dp.toPx()
        for (index in 0 until count) {
            val envelope = 0.24f + 0.76f * abs(sin((index / 33f) * Math.PI * 1.55f + 0.2f)).toFloat()
            val signal = abs(sin(index * 0.73f + 0.8f + currentPhase * 1.3f)) * 0.68f +
                abs(sin(index * 0.21f + 1.4f - currentPhase * 0.95f)) * 0.32f
            val barHeight = (0.15f + signal * 0.85f) * envelope * size.height
            drawRoundRect(
                color = color.copy(alpha = 0.42f + 0.52f * envelope),
                topLeft = Offset(index * (barWidth + gap), size.height / 2f - barHeight / 2f),
                size = Size(barWidth, barHeight.coerceAtLeast(3.dp.toPx())),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}

@Composable
private fun LrcSyncSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val palette = LocalLrcHudPalette.current
    val trackColor by animateColorAsState(
        targetValue = if (checked) palette.switchOn else palette.line,
        animationSpec = tween(durationMillis = 280),
        label = "syncTrack",
    )
    val knobOffset by animateDpAsState(
        targetValue = if (checked) 17.dp else 3.dp,
        animationSpec = tween(durationMillis = 280),
        label = "syncKnob",
    )
    Box(
        modifier = Modifier
            .size(48.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .semantics { contentDescription = "实时同步" },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(34.dp)
                .height(20.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(trackColor),
        ) {
            Box(
                modifier = Modifier
                .offset {
                    IntOffset(knobOffset.roundToPx(), 3.dp.roundToPx())
                }
                    .size(14.dp)
                    .background(if (checked) palette.switchKnob else palette.faint, CircleShape),
            )
        }
    }
}

@Composable
private fun LiveSyncDetail(
    liveSyncEnabled: Boolean,
    state: MediaSessionProbeState?,
    onOpenNotificationSettings: () -> Unit,
) {
    val palette = LocalLrcHudPalette.current
    val style = Pair(10.sp, 14.5.sp)
    when {
        !liveSyncEnabled -> {
            Text(
                text = "开启后会跟随 DLsite Sound 播放进度",
                color = palette.faint,
                fontFamily = FontFamily.Serif,
                fontSize = style.first,
                lineHeight = style.second,
                letterSpacing = 0.4.sp,
            )
        }

        state == null -> {
            Text(
                text = "正在读取 DLsite Sound…",
                color = palette.faint,
                fontSize = style.first,
                lineHeight = style.second,
            )
        }

        !state.notificationAccessGranted -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "需要开启通知使用权，才能读取播放进度。",
                    color = palette.muted,
                    fontSize = 10.sp,
                    lineHeight = 14.5.sp,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "去开启",
                    color = palette.accent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier.clickable(role = Role.Button, onClick = onOpenNotificationSettings),
                )
            }
        }

        state.error != null -> {
            Text(
                text = "读取失败：${state.error}",
                color = palette.error,
                fontSize = 10.sp,
                lineHeight = 14.5.sp,
            )
        }

        !state.hasDlsiteSession -> {
            Text(
                text = "等待在 DLsite Sound 中播放音频…",
                color = palette.faint,
                fontSize = 10.sp,
                lineHeight = 14.5.sp,
            )
        }

        state.playbackState == null ||
            state.playbackState == PlaybackState.STATE_NONE ||
            state.playbackState == PlaybackState.STATE_STOPPED -> {
            Text(
                text = "DLsite Sound 当前没有播放。",
                color = palette.faint,
                fontSize = 10.sp,
                lineHeight = 14.5.sp,
            )
        }

        else -> {
            val title = state.title?.trim()?.takeIf { it.isNotEmpty() }
            val source = buildString {
                append("DLsite Sound")
                if (title != null) {
                    append(" · ")
                    append(title)
                }
            }
            Text(
                text = source,
                color = palette.faint,
                fontFamily = FontFamily.Serif,
                fontSize = 10.sp,
                lineHeight = 14.5.sp,
                letterSpacing = 0.4.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LrcPrimaryAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    running: Boolean = false,
) {
    val palette = LocalLrcHudPalette.current
    val shape = RoundedCornerShape(15.dp)
    val background = if (running) Color.Transparent else palette.buttonBackground
    val content = if (running) palette.text else palette.buttonContent
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(shape)
            .background(background)
            .then(if (running) Modifier.border(1.dp, palette.line, shape) else Modifier)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(R.drawable.ic_primary_wave),
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = text,
                color = content,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
            )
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

private fun startOverlayService(context: Context, file: LoadedLrcFile) {
    WorkLibraryStore.clearActiveWork(context)
    OverlayLrcStore.save(context, file)
    ContextCompat.startForegroundService(context, Intent(context, OverlayService::class.java))
}

private fun openOverlaySettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        "package:${context.packageName}".toUri(),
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

private const val LIVE_SYNC_POLL_INTERVAL_MS = 100L
private const val ACTIVE_WORK_POLL_INTERVAL_MS = 400L
