// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.orangecat624.lrchud.overlay.OverlayService
import io.github.orangecat624.lrchud.ui.overlay.OverlaySettingsScreen
import io.github.orangecat624.lrchud.ui.preview.LrcBackdrop
import io.github.orangecat624.lrchud.ui.preview.LrcPreviewScreen
import io.github.orangecat624.lrchud.ui.theme.LocalLrcHudPalette
import io.github.orangecat624.lrchud.ui.works.WorksScreen
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

/** True only for the top-level page currently selected by the filmstrip. */
val LocalLrcPageActive = compositionLocalOf { true }

/**
 * The three top-level destinations live in one Activity and one hand-driven
 * filmstrip (a Compose Row of full-width pages).
 *
 * The native Pager's velocity fling was deliberately not used: a short fast
 * flick advanced a page even after its positional threshold was raised. Here
 * the finger moves [pageOffset] directly, and release only changes page when
 * the deliberate drag distance threshold is met. Direction comes purely from
 * page order and finger movement, so every transition is physically continuous:
 * pages can never jump across the user's finger.
 */
@Composable
fun LrcHudApp(startTab: LrcMainTab = LrcMainTab.SUBTITLES) {
    val palette = LocalLrcHudPalette.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current
    val tabs = LrcMainTab.entries
    val lastTabIndex = tabs.lastIndex
    val scope = rememberCoroutineScope()
    val settingsTouchToken = remember { "pager-settings-${UUID.randomUUID()}" }

    // Page units: 0 = Subtitles, -1 = Works, -2 = Settings. Keeping this as a
    // page fraction (not pixels) makes rotation and density changes harmless.
    var pageOffset by rememberSaveable { mutableStateOf(-startTab.ordinal.toFloat()) }
    val animationJob = remember { mutableStateOf<Job?>(null) }
    val selectedPage by remember {
        derivedStateOf { (-pageOffset).roundToInt().coerceIn(0, lastTabIndex) }
    }
    val activeTab = tabs[selectedPage]

    fun animateToPage(targetPage: Int, extraPages: Int = 0) {
        val target = targetPage.coerceIn(0, lastTabIndex)
        val targetOffset = -target.toFloat()
        animationJob.value?.cancel()
        if (abs(targetOffset - pageOffset) < 0.0001f) {
            pageOffset = targetOffset
            return
        }
        val startOffset = pageOffset
        animationJob.value = scope.launch {
            Animatable(startOffset, Float.VectorConverter).animateTo(
                targetValue = targetOffset,
                animationSpec = tween(
                    durationMillis = 300 + extraPages * 80,
                    easing = FastOutSlowInEasing,
                ),
            ) { pageOffset = value }
            pageOffset = targetOffset
        }
    }

    val goToTab: (LrcMainTab) -> Unit = { tab ->
        val target = tab.ordinal
        if (abs(pageOffset - (-target.toFloat())) > 0.0001f) {
            val nearestPage = (-pageOffset).roundToInt().coerceIn(0, lastTabIndex)
            val extraPages = (abs(target - nearestPage) - 1).coerceAtLeast(0)
            animateToPage(target, extraPages)
        }
    }

    BackHandler(enabled = selectedPage != startTab.ordinal) {
        goToTab(startTab)
    }

    // The Settings tab may be laid over a running overlay. Suppress its touch
    // handling only while Settings is the active page and the Activity is
    // resumed; leaving the tab or backgrounding the app restores it.
    DisposableEffect(activeTab, lifecycleOwner) {
        if (activeTab != LrcMainTab.SETTINGS) {
            onDispose {}
        } else {
            fun syncTouchSuppression() {
                OverlayService.setUiTouchSuppressed(
                    context,
                    settingsTouchToken,
                    lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED),
                )
            }
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME || event == Lifecycle.Event.ON_PAUSE) {
                    syncTouchSuppression()
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            syncTouchSuppression()
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                OverlayService.setUiTouchSuppressed(context, settingsTouchToken, false)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        LrcBackdrop(palette, Modifier.matchParentSize())
        Column(modifier = Modifier.fillMaxSize()) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .pointerInput(Unit) {
                        val switchThresholdPx = 88.dp.toPx()
                        var startPage = startTab.ordinal
                        var startOffset = -startTab.ordinal.toFloat()
                        var totalDrag = 0f

                        detectHorizontalDragGestures(
                            onDragStart = {
                                animationJob.value?.cancel()
                                startOffset = pageOffset
                                startPage = (-startOffset).roundToInt().coerceIn(0, lastTabIndex)
                                totalDrag = 0f
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                totalDrag += dragAmount
                                val pageWidth = size.width.toFloat()
                                if (pageWidth > 0f) {
                                    // Follow the finger one-to-one, limited to
                                    // 80% of the neighbouring page so one
                                    // gesture can never skip an intermediate
                                    // destination or expose empty gutter.
                                    val desired = startOffset + totalDrag / pageWidth
                                    val low = maxOf(-lastTabIndex.toFloat(), startOffset - 0.8f)
                                    val high = minOf(0f, startOffset + 0.8f)
                                    pageOffset = desired.coerceIn(low, high)
                                }
                            },
                            onDragEnd = {
                                val move = if (totalDrag < 0f) 1 else -1
                                val canMove = startPage + move in 0..lastTabIndex
                                val reachedThreshold = abs(totalDrag) >= switchThresholdPx
                                val target = if (canMove && reachedThreshold) startPage + move else startPage
                                animateToPage(target)
                            },
                            onDragCancel = {
                                animateToPage(startPage)
                            },
                        )
                    },
                contentAlignment = Alignment.TopStart,
            ) {
                val pageWidth = maxWidth
                val pageWidthPx = with(density) { pageWidth.toPx() }
                Row(
                    modifier = Modifier
                        .fillMaxHeight()
                        .wrapContentWidth(align = Alignment.Start, unbounded = true)
                        .requiredWidth(pageWidth * tabs.size)
                        .offset { IntOffset((pageOffset * pageWidthPx).roundToInt(), 0) },
                ) {
                    tabs.forEach { tab ->
                        Box(
                            modifier = Modifier
                                .width(pageWidth)
                                .fillMaxHeight()
                                .then(
                                    if (tab == activeTab) Modifier
                                    else Modifier.clearAndSetSemantics {},
                                ),
                        ) {
                            CompositionLocalProvider(LocalLrcPageActive provides (tab == activeTab)) {
                                when (tab) {
                                LrcMainTab.SUBTITLES -> LrcPreviewScreen(
                                    modifier = Modifier.fillMaxSize(),
                                    onOpenWorks = { goToTab(LrcMainTab.WORKS) },
                                )

                                LrcMainTab.WORKS -> WorksScreen(
                                    onBack = { goToTab(LrcMainTab.SUBTITLES) },
                                )

                                LrcMainTab.SETTINGS -> OverlaySettingsScreen(
                                    onBack = { goToTab(LrcMainTab.SUBTITLES) },
                                )
                                }
                            }
                        }
                    }
                }
            }
            LrcBottomBar(
                selected = activeTab,
                onSelect = goToTab,
            )
        }
    }
}
