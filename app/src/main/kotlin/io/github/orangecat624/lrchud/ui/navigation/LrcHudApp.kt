// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.input.pointer.pointerInput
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
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val SETTINGS_TOUCH_TOKEN = "pager-settings"
private const val TAB_TRANSITION_MS = 300

/**
 * The three top-level destinations live in one Activity and one pager.
 *
 * Direction comes from tab order: Subtitles (0) < Works (1) < Settings (2).
 * A tap animates through page positions, while a horizontal drag follows the
 * finger and settles on one of the pages. There is no fade-through or
 * left-to-right activity transition that could contradict the move direction.
 */
@Composable
fun LrcHudApp(startTab: LrcMainTab = LrcMainTab.SUBTITLES) {
    val palette = LocalLrcHudPalette.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val tabs = LrcMainTab.entries
    val pagerState = rememberPagerState(
        initialPage = startTab.ordinal,
        pageCount = { tabs.size },
    )
    val scope = rememberCoroutineScope()
    val activeTab = tabs[pagerState.currentPage]
    val lastTabIndex = tabs.lastIndex

    val goToTab: (LrcMainTab) -> Unit = { tab ->
        val fromPage = pagerState.currentPage
        if (fromPage != tab.ordinal || pagerState.isScrollInProgress) {
            val extraPages = (abs(tab.ordinal - fromPage) - 1).coerceAtLeast(0)
            scope.launch {
                pagerState.animateScrollToPage(
                    page = tab.ordinal,
                    animationSpec = tween(
                        durationMillis = TAB_TRANSITION_MS + extraPages * 80,
                        easing = FastOutSlowInEasing,
                    ),
                )
            }
        }
    }

    BackHandler(enabled = pagerState.currentPage != startTab.ordinal) {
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
                    SETTINGS_TOUCH_TOKEN,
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
                OverlayService.setUiTouchSuppressed(context, SETTINGS_TOUCH_TOKEN, false)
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
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .pointerInput(pagerState, lastTabIndex) {
                        // Deliberately manual: the stock pager turns a quick
                        // 60dp flick into a page change. Watching subtitles
                        // should tolerate that kind of accidental brush.
                        val switchThresholdPx = 88.dp.toPx()
                        var startPage = 0
                        var direction = 0
                        var totalDrag = 0f
                        var dispatched = 0f
                        var directionAllowed = false

                        fun settle(targetPage: Int) {
                            scope.launch {
                                pagerState.animateScrollToPage(
                                    page = targetPage,
                                    animationSpec = tween(
                                        durationMillis = 280,
                                        easing = FastOutSlowInEasing,
                                    ),
                                )
                            }
                        }

                        detectHorizontalDragGestures(
                            onDragStart = {
                                startPage = pagerState.currentPage
                                direction = 0
                                totalDrag = 0f
                                dispatched = 0f
                                directionAllowed = false
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                totalDrag += dragAmount
                                if (direction == 0) {
                                    direction = if (dragAmount < 0f) 1 else -1
                                    directionAllowed = startPage + direction in 0..lastTabIndex
                                }
                                if (!directionAllowed) return@detectHorizontalDragGestures
                                // Follow the finger, but cap the pull to 80%
                                // of one page: a single gesture can never skip
                                // over an intermediate destination.
                                val pageWidth = pagerState.layoutInfo.pageSize.toFloat()
                                if (pageWidth <= 0f) return@detectHorizontalDragGestures
                                val maxPull = pageWidth * 0.80f
                                val next = (dispatched + dragAmount).coerceIn(-maxPull, maxPull)
                                val delta = next - dispatched
                                if (delta != 0f) {
                                    pagerState.dispatchRawDelta(delta)
                                    dispatched = next
                                }
                            },
                            onDragEnd = {
                                if (directionAllowed) {
                                    val changedPage = abs(totalDrag) >= switchThresholdPx
                                    settle(
                                        if (changedPage) {
                                            (startPage + direction).coerceIn(0, lastTabIndex)
                                        } else {
                                            startPage
                                        },
                                    )
                                }
                            },
                            onDragCancel = {
                                if (directionAllowed) settle(startPage)
                            },
                        )
                    },
                userScrollEnabled = false,
                beyondViewportPageCount = tabs.lastIndex,
                pageSpacing = 0.dp,
            ) { page ->
                when (tabs[page]) {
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
            LrcBottomBar(
                selected = activeTab,
                onSelect = goToTab,
            )
        }
    }
}
