// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.works

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.StrokeCap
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
import io.github.orangecat624.lrchud.works.Work
import io.github.orangecat624.lrchud.works.WorkLibraryStore
import kotlinx.coroutines.Dispatchers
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
 * A quiet, full-screen gallery for the uncropped cover art.
 *
 * The bookshelf intentionally keeps its compact, spine-like crop. This layer
 * is opened only from a cover tap and uses ContentScale.Fit in a preview-sized
 * container, so landscape, portrait and unusually tall artwork all show in
 * full. The warm key light, cool rim light and vignette are original Compose
 * drawing; no generative imagery or fake product UI is involved.
 */
@Composable
internal fun CoverPreviewOverlay(
    work: Work,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    var bitmap by remember(work.id, work.coverFile) { mutableStateOf<ImageBitmap?>(null) }
    var loadFinished by remember(work.id, work.coverFile) { mutableStateOf(false) }

    LaunchedEffect(work.id, work.coverFile) {
        bitmap = withContext(Dispatchers.IO) {
            val file = work.coverFile
                ?.let { WorkLibraryStore.coverFile(context, it) }
                ?: return@withContext null
            loadCoverForPreview(file)
        }
        loadFinished = true
    }

    BackHandler(onBack = onDismiss)
    DisposableEffect(view) {
        val window = context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previousLightStatus = controller?.isAppearanceLightStatusBars
        val previousLightNavigation = controller?.isAppearanceLightNavigationBars
        // The gallery is always a dark stage. Keep system-bar icons legible
        // and restore the app theme's values when the viewer closes.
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

    // A Dialog is used instead of an in-layout overlay so the gallery also
    // covers the app's bottom navigation, not just the bookshelf content.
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
        // A full-size dismiss target sits underneath the content. The close
        // pill is the explicit control; tapping the surrounding stage also
        // returns to the bookshelf.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(GalleryPlum, GalleryInk)))
                .clickable(onClickLabel = "关闭封面预览", role = Role.Button, onClick = onDismiss),
        )
        CoverPreviewLighting(
            breath = lightBreath,
            modifier = Modifier.fillMaxSize(),
        )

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
                Row(
                    modifier = Modifier.weight(1f),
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
                        text = "封面预览",
                        color = GalleryIvory.copy(alpha = 0.88f),
                        fontSize = 14.sp,
                        letterSpacing = 2.2.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.085f))
                        .border(1.dp, Color.White.copy(alpha = 0.17f), RoundedCornerShape(50))
                        .clickable(
                            onClickLabel = "关闭封面预览",
                            role = Role.Button,
                            onClick = onDismiss,
                        )
                        .padding(horizontal = 17.dp, vertical = 9.dp),
                ) {
                    Text(
                        text = "关闭",
                        color = GalleryIvory,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.6.sp,
                    )
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 26.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                val aspect = bitmap?.let { it.width.toFloat() / it.height.toFloat() } ?: 0.72f
                val availableWidth = (maxWidth - 8.dp).coerceAtLeast(1.dp)
                val availableHeight = (maxHeight - 16.dp).coerceAtLeast(1.dp)
                val width = if (aspect >= availableWidth.value / availableHeight.value) {
                    availableWidth
                } else {
                    availableHeight * aspect
                }
                val height = width / aspect

                if (bitmap != null) {
                    PreviewArtwork(
                        bitmap = bitmap!!,
                        contentDescription = "${work.name} 完整封面",
                        width = width,
                        height = height,
                        settled = settled,
                    )
                } else if (!loadFinished) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(34.dp),
                        color = GalleryGold,
                        trackColor = Color.White.copy(alpha = 0.12f),
                        strokeWidth = 2.5.dp,
                    )
                } else {
                    PreviewFallback(
                        name = work.name,
                        width = width,
                        height = height,
                        settled = settled,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp)
                    .padding(top = 5.dp, bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = work.name,
                    color = GalleryIvory,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 21.sp,
                    lineHeight = 29.sp,
                    letterSpacing = 0.3.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(9.dp))
                Box(
                    modifier = Modifier
                        .width(32.dp)
                        .height(1.dp)
                        .background(GalleryGold.copy(alpha = 0.72f)),
                )
                Spacer(Modifier.height(9.dp))
                Text(
                    text = "完整封面 · 保留原始比例",
                    color = GalleryMuted.copy(alpha = 0.84f),
                    fontSize = 11.5.sp,
                    letterSpacing = 0.8.sp,
                )
            }
            }
        }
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

        // Broad, warm key light falling from the upper left.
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
        // Cool lilac rim light from the opposite side, like a studio kicker.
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

        // Two deliberately soft light beams. Their low opacity keeps the
        // backdrop quiet while giving the artwork a lit-from-behind presence.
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

        // A soft pool of light where the artwork floats.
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

        // Gentle vignette draws the eye back to the full-size artwork.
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
        // A barely-there edge catches the key light without cropping or
        // covering the illustration itself.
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
