// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.tutorial

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.orangecat624.lrchud.R
import io.github.orangecat624.lrchud.overlay.OverlayGlassDrawable
import io.github.orangecat624.lrchud.overlay.OverlayGlassStyles
import io.github.orangecat624.lrchud.overlay.SubtitleColors
import io.github.orangecat624.lrchud.ui.theme.LocalLrcHudPalette
import io.github.orangecat624.lrchud.ui.theme.TimeBand
import kotlin.math.cos
import kotlin.math.sin

private const val TUTORIAL_PAGE_COUNT = 6
private val TutorialChapters = listOf("欢迎", "开始", "页面", "悬浮", "外观", "说明")

/**
 * A small printed guide to LrcHud: fixed header and chapter tabs, a softly
 * illustrated paper page, and one clear action at a time. Only the page body
 * scrolls, so navigation never scrolls out of reach on shorter screens.
 */
@Composable
fun TutorialDialog(onDismiss: () -> Unit) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    val palette = LocalLrcHudPalette.current
    val lastPage = TUTORIAL_PAGE_COUNT - 1
    val paperShape = RoundedCornerShape(32.dp)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp)
                    .heightIn(max = 720.dp)
                    .fillMaxHeight(),
                shape = paperShape,
                color = Color.Transparent,
                tonalElevation = 0.dp,
                shadowElevation = 14.dp,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    palette.surface,
                                    palette.background,
                                ),
                            ),
                        )
                        .drawBehind {
                            drawPaperOrnaments(
                                accent = palette.accent,
                                width = size.width,
                                height = size.height,
                            )
                        },
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 22.dp)
                            .padding(top = 12.dp, bottom = 14.dp),
                    ) {
                        TutorialHeader(
                            page = page,
                            onDismiss = onDismiss,
                        )

                        Crossfade(
                            targetState = page,
                            animationSpec = tween(durationMillis = 220),
                            label = "tutorialPage",
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        ) { currentPage ->
                            when (currentPage) {
                                0 -> WelcomePage()
                                1 -> GettingStartedPage()
                                2 -> PagesAndGesturesPage()
                                3 -> OverlayPage()
                                4 -> AppearancePage()
                                else -> NotesPage()
                            }
                        }

                        Spacer(Modifier.height(4.dp))
                        TutorialChapterRail(
                            currentPage = page,
                            onSelect = { page = it },
                        )
                        Spacer(Modifier.height(8.dp))
                        TutorialNavigation(
                            page = page,
                            lastPage = lastPage,
                            onPrevious = { page -= 1 },
                            onNext = {
                                if (page < lastPage) page += 1 else onDismiss()
                            },
                        )
                    }
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPaperOrnaments(
    accent: Color,
    width: Float,
    height: Float,
) {
    val fine = 1.dp.toPx()
    // Concentric arcs echo the main screen's orbital backdrop without becoming
    // a second focal point. They live on the paper, behind everything else.
    val topRight = Offset(width * 1.04f, height * 0.025f)
    drawCircle(
        color = accent.copy(alpha = 0.105f),
        radius = width * 0.67f,
        center = topRight,
        style = Stroke(width = fine),
    )
    drawCircle(
        color = accent.copy(alpha = 0.075f),
        radius = width * 0.52f,
        center = topRight,
        style = Stroke(width = fine),
    )
    drawCircle(
        color = accent.copy(alpha = 0.065f),
        radius = width * 0.82f,
        center = Offset(-width * 0.10f, height * 0.93f),
        style = Stroke(width = fine),
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(accent.copy(alpha = 0.09f), Color.Transparent),
            center = Offset(width * 0.86f, height * 0.08f),
            radius = width * 0.76f,
        ),
        radius = width * 0.76f,
        center = Offset(width * 0.86f, height * 0.08f),
    )
}

@Composable
private fun TutorialHeader(
    page: Int,
    onDismiss: () -> Unit,
) {
    val palette = LocalLrcHudPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(palette.accent),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "幕读",
            style = androidx.compose.material3.MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = palette.headline,
        )
        Text(
            text = " LrcHud",
            fontFamily = FontFamily.Serif,
            fontStyle = FontStyle.Italic,
            fontSize = 15.sp,
            color = palette.accent,
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = "${(page + 1).toString().padStart(2, '0')} / ${TUTORIAL_PAGE_COUNT.toString().padStart(2, '0')}",
            fontFamily = FontFamily.Serif,
            fontStyle = FontStyle.Italic,
            fontSize = 14.sp,
            color = palette.muted,
        )
        Spacer(Modifier.width(4.dp))
        TextButton(
            onClick = onDismiss,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            colors = ButtonDefaults.textButtonColors(contentColor = palette.muted),
        ) {
            Text("关闭", style = androidx.compose.material3.MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun TutorialScrollable(
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(16.dp),
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 4.dp, bottom = 8.dp, end = 2.dp),
        verticalArrangement = verticalArrangement,
        content = content,
    )
}

@Composable
private fun TutorialPageHeading(
    title: String,
    lede: String? = null,
) {
    val palette = LocalLrcHudPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(
            text = title,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 27.sp,
            lineHeight = 34.sp,
            letterSpacing = 0.2.sp,
            color = palette.headline,
        )
        if (lede != null) {
            Text(
                text = lede,
                fontSize = 13.5.sp,
                lineHeight = 21.sp,
                color = palette.muted,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 01 · Cover
// ---------------------------------------------------------------------------

@Composable
private fun WelcomePage() {
    val palette = LocalLrcHudPalette.current
    TutorialScrollable(
        verticalArrangement = Arrangement.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TutorialCoverArt(modifier = Modifier.fillMaxWidth().height(204.dp))
            Text(
                text = "欢迎使用幕读",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 38.sp,
                lineHeight = 45.sp,
                letterSpacing = 1.2.sp,
                textAlign = TextAlign.Center,
                color = palette.headline,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "把本地 LRC / VTT 字幕同步到\nDLsite Sound 的播放进度，并以歌词式\n悬浮窗显示在其他应用上方。",
                fontSize = 14.5.sp,
                lineHeight = 24.sp,
                textAlign = TextAlign.Center,
                color = palette.text.copy(alpha = 0.82f),
            )
            Spacer(Modifier.height(8.dp))
            TutorialPrivacyPill()
        }
    }
}

@Composable
private fun TutorialCoverArt(modifier: Modifier = Modifier) {
    val palette = LocalLrcHudPalette.current
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val orbit = size.height * 0.40f
        val fine = 1.dp.toPx()
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.accent.copy(alpha = 0.22f),
                    palette.accent.copy(alpha = 0.05f),
                    Color.Transparent,
                ),
                center = center,
                radius = orbit * 1.95f,
            ),
            radius = orbit * 1.95f,
            center = center,
        )
        drawCircle(
            color = palette.accent.copy(alpha = 0.16f),
            radius = orbit * 1.46f,
            center = center,
            style = Stroke(width = fine),
        )
        drawCircle(
            color = palette.accent.copy(alpha = 0.27f),
            radius = orbit * 1.28f,
            center = center,
            style = Stroke(
                width = 1.3.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 7.dp.toPx())),
            ),
        )
        // A vinyl-like listening plate: soft grooves sit behind a waveform
        // built from the same rounded strokes as the main screen's level meter.
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.accent.copy(alpha = 0.25f),
                    palette.accent.copy(alpha = 0.10f),
                ),
                center = Offset(center.x - orbit * 0.22f, center.y - orbit * 0.26f),
                radius = orbit * 1.36f,
            ),
            radius = orbit,
            center = center,
        )
        drawCircle(
            color = palette.surface.copy(alpha = 0.56f),
            radius = orbit,
            center = center,
            style = Stroke(width = 4.dp.toPx()),
        )
        drawCircle(
            color = palette.accent.copy(alpha = 0.32f),
            radius = orbit,
            center = center,
            style = Stroke(width = fine),
        )
        listOf(0.77f, 0.63f, 0.50f).forEachIndexed { index, ratio ->
            drawCircle(
                color = palette.accent.copy(alpha = 0.15f - index * 0.025f),
                radius = orbit * ratio,
                center = center,
                style = Stroke(width = fine),
            )
        }
        val waveHeights = listOf(0.045f, 0.085f, 0.13f, 0.07f, 0.11f, 0.21f, 0.16f, 0.10f, 0.17f, 0.13f, 0.25f, 0.19f, 0.115f, 0.15f, 0.095f, 0.06f)
        val step = 8.4.dp.toPx()
        val barWidth = 2.6.dp.toPx()
        val firstX = center.x - step * (waveHeights.size - 1) / 2f
        waveHeights.forEachIndexed { index, fraction ->
            val x = firstX + step * index
            val halfHeight = orbit * fraction
            val intensity = 0.42f + 0.58f * (1f - kotlin.math.abs(index - 10) / 11f).coerceIn(0f, 1f)
            drawLine(
                color = palette.accentStrong.copy(alpha = intensity),
                start = Offset(x, center.y - halfHeight),
                end = Offset(x, center.y + halfHeight),
                strokeWidth = barWidth,
                cap = StrokeCap.Round,
            )
        }
        // A small guiding star on the orbit; no character or mascot.
        val starAngle = Math.toRadians(-38.0)
        val star = Offset(
            center.x + cos(starAngle).toFloat() * orbit * 1.28f,
            center.y + sin(starAngle).toFloat() * orbit * 1.28f,
        )
        drawCircle(color = palette.surface, radius = 5.dp.toPx(), center = star)
        drawCircle(color = palette.accent, radius = 3.dp.toPx(), center = star)
        drawCircle(
            color = palette.accent.copy(alpha = 0.34f),
            radius = 9.dp.toPx(),
            center = star,
            style = Stroke(width = fine),
        )
    }
}

@Composable
private fun TutorialPrivacyPill() {
    val palette = LocalLrcHudPalette.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(palette.accent.copy(alpha = 0.08f))
            .border(1.dp, palette.accent.copy(alpha = 0.19f), RoundedCornerShape(50))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(palette.accent),
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = "本地读取 · 不使用网络",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = palette.text.copy(alpha = 0.80f),
            letterSpacing = 0.3.sp,
        )
    }
}

// ---------------------------------------------------------------------------
// 02 · Getting started
// ---------------------------------------------------------------------------

@Composable
private fun GettingStartedPage() {
    TutorialScrollable(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TutorialPageHeading(
            title = "三步开始使用",
            lede = "第一次使用，按下面的顺序设置即可。",
        )
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            TutorialStepNumber(
                number = "01",
                title = "先选一部作品",
                body = "在首页「选择作品」，挑一部跟随；\n也可只选单个字幕文件。",
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TutorialFormatTag("LRC")
                    TutorialFormatTag("VTT")
                    TutorialFormatTag("TXT · 仅 WebVTT")
                }
            }
            TutorialStepNumber(
                number = "02",
                title = "打开两项权限",
                body = "在右上角「权限」开启悬浮窗、\n通知使用权；并建议允许后台运行。",
            )
            TutorialStepNumber(
                number = "03",
                title = "播放，再显示字幕",
                body = "在 DLsite Sound 播放后，\n回到幕读点「显示悬浮字幕」。",
            )
        }
        TutorialTipBand(text = "运行时，通知栏可「设置」或「停止」。")
    }
}

@Composable
private fun TutorialStepNumber(
    number: String,
    title: String,
    body: String,
    extra: (@Composable () -> Unit)? = null,
) {
    val palette = LocalLrcHudPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(13.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(modifier = Modifier.width(39.dp)) {
            Text(
                text = number,
                fontFamily = FontFamily.Serif,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Bold,
                fontSize = 25.sp,
                color = palette.accent,
            )
            Spacer(Modifier.height(3.dp))
            Box(
                modifier = Modifier
                    .width(17.dp)
                    .height(2.dp)
                    .clip(RoundedCornerShape(50))
                    .background(palette.accent.copy(alpha = 0.32f)),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.headline,
            )
            Text(
                text = body,
                fontSize = 13.5.sp,
                lineHeight = 21.5.sp,
                color = palette.text.copy(alpha = 0.82f),
            )
            if (extra != null) {
                Spacer(Modifier.height(2.dp))
                extra()
            }
        }
    }
}

@Composable
private fun TutorialFormatTag(text: String) {
    val palette = LocalLrcHudPalette.current
    Text(
        text = text,
        fontSize = 9.5.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.5.sp,
        color = palette.accentStrong,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(palette.surface.copy(alpha = 0.72f))
            .border(1.dp, palette.accent.copy(alpha = 0.19f), RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 4.dp),
    )
}

@Composable
private fun TutorialTipBand(text: String) {
    val palette = LocalLrcHudPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.accent.copy(alpha = 0.07f))
            .border(1.dp, palette.accent.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .padding(top = 5.dp)
                .size(5.dp)
                .clip(CircleShape)
                .background(palette.accent),
        )
        Text(
            text = text,
            fontSize = 12.5.sp,
            lineHeight = 19.5.sp,
            color = palette.text.copy(alpha = 0.82f),
            modifier = Modifier.weight(1f),
        )
    }
}

// ---------------------------------------------------------------------------
// 03 · The three top-level pages and navigation gestures
// ---------------------------------------------------------------------------

@Composable
private fun PagesAndGesturesPage() {
    TutorialScrollable(verticalArrangement = Arrangement.spacedBy(11.dp)) {
        TutorialPageHeading(
            title = "三个页面分别做什么",
            lede = "用底部导航栏切换字幕、作品和设置。",
        )
        TutorialDockPreview()
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TutorialPageNote(
                icon = R.drawable.ic_nav_subtitles,
                title = "字幕",
                body = "跟读正在播放的这一句；\n实时同步可在主界面开关。",
            )
            TutorialPageNote(
                icon = R.drawable.ic_nav_works,
                title = "作品库",
                body = "最近跟随会进入「最近在听」，轻点那里的封面即可开始跟随，再点一次停止。\n向下浏览时，顶部工具区自动收起；向上滑再出现。\n搜索、筛选、排序，或切换列表 / 封面。\n列表 / 封面网格点播放钮或「跟随」可开始或停止，\n只设为当前作品，不会自动跳主界面；看字幕再点「字幕」。\n收藏夹旁的「＋」可批量加入作品；长按作品可批量整理。\n点列表 / 封面网格的封面可滑看特典图，也能调整顺序或设为封面。",
            )
            TutorialPageNote(
                icon = R.drawable.ic_nav_settings,
                title = "设置",
                body = "调整应用外观和悬浮字幕设置。",
            )
        }
        TutorialGestureNote()
    }
}

@Composable
private fun TutorialDockPreview() {
    val palette = LocalLrcHudPalette.current
    val shape = RoundedCornerShape(27.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp)
            .height(54.dp)
            .shadow(8.dp, shape)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        palette.surface.copy(alpha = 0.96f),
                        palette.surface.copy(alpha = 0.80f),
                    ),
                ),
            )
            .border(1.dp, palette.themeBorder, shape)
            .padding(3.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TutorialDockItem(
            label = "字幕",
            iconRes = R.drawable.ic_nav_subtitles,
            selected = false,
            modifier = Modifier.weight(1f),
        )
        TutorialDockItem(
            label = "作品",
            iconRes = R.drawable.ic_nav_works,
            selected = true,
            modifier = Modifier.weight(1f),
        )
        TutorialDockItem(
            label = "设置",
            iconRes = R.drawable.ic_nav_settings,
            selected = false,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun TutorialDockItem(
    label: String,
    iconRes: Int,
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLrcHudPalette.current
    val shape = RoundedCornerShape(24.dp)
    val foreground = if (selected) palette.buttonContent else palette.muted
    Column(
        modifier = modifier
            .height(48.dp)
            .clip(shape)
            .background(if (selected) palette.accentStrong else Color.Transparent, shape)
            .padding(top = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = foreground,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = foreground,
            fontSize = 9.5.sp,
            letterSpacing = 0.8.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

@Composable
private fun TutorialPageNote(
    icon: Int,
    title: String,
    body: String,
) {
    val palette = LocalLrcHudPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(11.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .padding(top = 1.dp)
                .size(31.dp)
                .clip(CircleShape)
                .background(palette.accent.copy(alpha = 0.09f))
                .border(1.dp, palette.accent.copy(alpha = 0.17f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = palette.accentStrong,
                modifier = Modifier.size(16.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.headline,
            )
            Text(
                text = body,
                fontSize = 12.8.sp,
                lineHeight = 20.sp,
                color = palette.text.copy(alpha = 0.80f),
            )
        }
    }
}

@Composable
private fun TutorialGestureNote() {
    val palette = LocalLrcHudPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(17.dp))
            .background(palette.accent.copy(alpha = 0.075f))
            .border(1.dp, palette.accent.copy(alpha = 0.17f), RoundedCornerShape(17.dp))
            .padding(horizontal = 13.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "点按或长拖翻页",
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.headline,
            )
        }
        Text(
            text = "点底部标签，页面顺着方向滑过去。\n横向拖过约四分之一屏宽才翻页；\n快划、轻扫不会误触；一次只翻一页。",
            fontSize = 12.5.sp,
            lineHeight = 19.5.sp,
            color = palette.text.copy(alpha = 0.82f),
        )
    }
}

// ---------------------------------------------------------------------------
// 04 · The floating subtitle
// ---------------------------------------------------------------------------

@Composable
private fun OverlayPage() {
    TutorialScrollable(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TutorialPageHeading(
            title = "悬浮字幕怎么用",
            lede = "深色悬浮窗显示当前歌词，可移动和缩放。",
        )
        TutorialFloatingPreview()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TutorialCaption(text = "顶部短柄：移动")
            TutorialCaption(text = "右下折角：缩放")
        }
        Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
            TutorialSimpleNote(
                title = "自动居中",
                body = "当前句自动居中并高亮；\n上下滑动可看前后句，停手约3秒回到当前句。",
            )
            TutorialSimpleNote(
                title = "点击穿透",
                body = "开启后只显示、不拦截触摸。这时不能拖动、缩放或滚动；需要调整时，先在设置里关闭。",
            )
        }
    }
}

@Composable
private fun TutorialFloatingPreview() {
    val density = LocalDensity.current.density
    val shape = RoundedCornerShape(26.dp)
    val glass = remember(density) {
        OverlayGlassDrawable(
            style = OverlayGlassStyles.byId(OverlayGlassStyles.DEFAULT_ID),
            backgroundAlpha = 0.91f,
            borderWidthDp = 1f,
            density = density,
        )
    }
    val warmWhite = Color(0xFFFFF3DD)
    val lavender = Color(0xFFB7A4F1)
    val textStyle = TextStyle(
        shadow = Shadow(
            color = Color(0xAA15111F),
            offset = Offset(0f, 3f),
            blurRadius = 10f,
        ),
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
            .shadow(12.dp, shape)
            .clip(shape)
            .drawBehind {
                glass.setBounds(0, 0, size.width.toInt(), size.height.toInt())
                glass.draw(drawContext.canvas.nativeCanvas)
            },
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 7.dp)
                .width(31.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(50))
                .background(lavender.copy(alpha = 0.68f)),
        )
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = "上一句示例",
                color = warmWhite.copy(alpha = 0.45f),
                fontSize = 13.sp,
                style = textStyle,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "当前句 · 居中高亮",
                color = warmWhite,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                style = textStyle,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "下一句示例",
                color = warmWhite.copy(alpha = 0.45f),
                fontSize = 13.sp,
                style = textStyle,
                textAlign = TextAlign.Center,
            )
        }
        Canvas(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 11.dp, bottom = 10.dp)
                .size(18.dp),
        ) {
            val stroke = 1.6.dp.toPx()
            val color = lavender.copy(alpha = 0.73f)
            val path = Path().apply {
                moveTo(size.width * 0.22f, size.height * 0.82f)
                lineTo(size.width * 0.82f, size.height * 0.82f)
                lineTo(size.width * 0.82f, size.height * 0.22f)
            }
            drawPath(
                path = path,
                color = color,
                style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

@Composable
private fun TutorialCaption(text: String) {
    val palette = LocalLrcHudPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(4.dp)
                .clip(CircleShape)
                .background(palette.accent.copy(alpha = 0.72f)),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            color = palette.muted,
            letterSpacing = 0.2.sp,
        )
    }
}

@Composable
private fun TutorialSimpleNote(
    title: String,
    body: String,
) {
    val palette = LocalLrcHudPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(palette.accent),
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = title,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.headline,
            )
        }
        Text(
            text = body,
            fontSize = 12.8.sp,
            lineHeight = 20.sp,
            color = palette.text.copy(alpha = 0.80f),
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}

// ---------------------------------------------------------------------------
// 05 · Appearance and personalisation
// ---------------------------------------------------------------------------

@Composable
private fun AppearancePage() {
    val palette = LocalLrcHudPalette.current
    TutorialScrollable(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TutorialPageHeading(
            title = "外观设置",
            lede = "在「设置」里调整，预览会立即更新。",
        )
        TutorialMiniHeading("文字")
        TutorialColorSamples()
        Text(
            text = "7 种字体 · 16 种低饱和文字色，分暖色与冷色；字号上限与文字透明度也能调。",
            fontSize = 12.8.sp,
            lineHeight = 20.sp,
            color = palette.text.copy(alpha = 0.82f),
        )
        TutorialMiniHeading("玻璃底色")
        TutorialGlassSamples()
        Text(
            text = "暮紫、暖茶、松墨、夜蓝。还能微调背景浓度、描边与窗口大小。",
            fontSize = 12.8.sp,
            lineHeight = 20.sp,
            color = palette.text.copy(alpha = 0.82f),
        )
        TutorialMiniHeading("应用外观")
        TutorialTimeBandSamples()
        Text(
            text = "自动 / 白昼 / 夜间。自动会按本地时间走过七段色带；主界面的月亮或太阳也能切换。",
            fontSize = 12.8.sp,
            lineHeight = 20.sp,
            color = palette.text.copy(alpha = 0.82f),
        )
    }
}

@Composable
private fun TutorialMiniHeading(text: String) {
    val palette = LocalLrcHudPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(palette.accent),
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.headline,
        )
    }
}

@Composable
private fun TutorialColorSamples() {
    val palette = LocalLrcHudPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(SubtitleColors.warm, SubtitleColors.cool).forEach { group ->
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                group.forEach { choice ->
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(Color(choice.argb))
                            .border(1.dp, palette.line.copy(alpha = 0.60f), CircleShape),
                    )
                }
            }
        }
    }
}

@Composable
private fun TutorialGlassSamples() {
    val palette = LocalLrcHudPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OverlayGlassStyles.all.forEach { style ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(style.top), Color(style.middle), Color(style.bottom)),
                            ),
                        )
                        .border(1.dp, palette.line.copy(alpha = 0.55f), RoundedCornerShape(13.dp)),
                )
                Text(
                    text = style.label,
                    fontSize = 10.5.sp,
                    color = palette.muted,
                )
            }
        }
    }
}

@Composable
private fun TutorialTimeBandSamples() {
    val palette = LocalLrcHudPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TimeBand.entries.forEach { band ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(band.middle)
                    .border(1.dp, palette.line.copy(alpha = 0.45f), RoundedCornerShape(50)),
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 06 · Notes, privacy, and quiet limits
// ---------------------------------------------------------------------------

@Composable
private fun NotesPage() {
    TutorialScrollable(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TutorialPageHeading(
            title = "隐私与使用说明",
            lede = "关于本地读取、权限、显示和连接测试。",
        )
        Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
            TutorialPrivacyNote(
                mark = "读",
                title = "字幕只在本机读取",
                body = "字幕只来自你选择的本地文件。\n幕读不下载字幕，也不申请网络权限。",
            )
            TutorialPrivacyNote(
                mark = "听",
                title = "通知使用权只读进度",
                body = "读取 DLsite Sound 的播放状态与进度。",
            )
            TutorialPrivacyNote(
                mark = "锁",
                title = "解锁后才出现",
                body = "锁屏或熄屏时隐藏，解锁后恢复显示。",
            )
            TutorialPrivacyNote(
                mark = "字",
                title = "自动缩小字号",
                body = "长句放不下时会自动缩小字号。\n需要更大字号，可调大窗口或字号上限。",
            )
            TutorialPrivacyNote(
                mark = "测",
                title = "连接测试",
                body = "「更多 → 连接测试」可检查读取；\n确认并重置只清空测试，不影响播放。",
            )
        }
        TutorialTipBand(text = "随时可在「更多」再次打开本教程。")
    }
}

@Composable
private fun TutorialPrivacyNote(
    mark: String,
    title: String,
    body: String,
) {
    val palette = LocalLrcHudPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(11.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .padding(top = 1.dp)
                .size(30.dp)
                .clip(CircleShape)
                .background(palette.accent.copy(alpha = 0.09f))
                .border(1.dp, palette.accent.copy(alpha = 0.18f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = mark,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = palette.accentStrong,
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.headline,
            )
            Text(
                text = body,
                fontSize = 12.5.sp,
                lineHeight = 19.5.sp,
                color = palette.text.copy(alpha = 0.80f),
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Chapter tabs and navigation
// ---------------------------------------------------------------------------

@Composable
private fun TutorialChapterRail(
    currentPage: Int,
    onSelect: (Int) -> Unit,
) {
    val palette = LocalLrcHudPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        TutorialChapters.forEachIndexed { index, label ->
            val selected = index == currentPage
            val reached = index < currentPage
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .selectable(
                        selected = selected,
                        role = Role.Tab,
                        onClick = { onSelect(index) },
                    )
                    .padding(horizontal = 2.dp, vertical = 5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            when {
                                selected -> palette.accentStrong
                                reached -> palette.accent.copy(alpha = 0.42f)
                                else -> palette.line.copy(alpha = 0.48f)
                            },
                        ),
                )
                Text(
                    text = label,
                    fontSize = 10.5.sp,
                    color = if (selected) palette.headline else palette.muted,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    letterSpacing = 0.4.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun TutorialNavigation(
    page: Int,
    lastPage: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    val palette = LocalLrcHudPalette.current
    val primaryShape = RoundedCornerShape(17.dp)
    val primaryColors = ButtonDefaults.buttonColors(
        containerColor = palette.buttonBackground,
        contentColor = palette.buttonContent,
    )
    if (page == 0) {
        Button(
            onClick = onNext,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = primaryShape,
            colors = primaryColors,
            contentPadding = PaddingValues(horizontal = 20.dp),
        ) {
            Text("开始了解", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp)
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TextButton(
                onClick = onPrevious,
                modifier = Modifier.height(48.dp),
                 contentPadding = PaddingValues(horizontal = 9.dp),
                colors = ButtonDefaults.textButtonColors(contentColor = palette.muted),
            ) {
                Text("上一步", fontSize = 13.5.sp)
            }
            Spacer(Modifier.weight(1f))
            Button(
                onClick = onNext,
                modifier = Modifier
                    .widthIn(min = 148.dp)
                    .height(52.dp),
                shape = primaryShape,
                colors = primaryColors,
                contentPadding = PaddingValues(horizontal = 24.dp),
            ) {
                Text(
                    text = if (page < lastPage) "下一步" else "开始使用",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp,
                )
            }
        }
    }
}
