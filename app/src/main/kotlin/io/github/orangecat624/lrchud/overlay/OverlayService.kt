// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.overlay

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Notification
import android.app.KeyguardManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.os.PowerManager
import android.provider.Settings
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.StyleSpan
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import io.github.orangecat624.lrchud.MainActivity
import io.github.orangecat624.lrchud.OverlaySettingsActivity
import io.github.orangecat624.lrchud.R
import io.github.orangecat624.lrchud.lrc.LrcDocument
import io.github.orangecat624.lrchud.lrc.SubtitleParser
import io.github.orangecat624.lrchud.media.DlsitePlaybackSnapshot
import io.github.orangecat624.lrchud.media.DlsiteSessionTracker
import io.github.orangecat624.lrchud.sync.LrcSynchronizer
import io.github.orangecat624.lrchud.sync.PlaybackPositionCalculator
import io.github.orangecat624.lrchud.works.Work
import io.github.orangecat624.lrchud.works.WorkLibraryStore
import io.github.orangecat624.lrchud.works.WorkSubtitleMatcher
import kotlin.math.roundToInt

class OverlayService : Service() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private lateinit var windowManager: WindowManager

    private var overlayView: LyricOverlayView? = null
    private var overlayParams: WindowManager.LayoutParams? = null
    private var document: LrcDocument? = null
    private var playbackSnapshot: DlsitePlaybackSnapshot? = null
    private var tracker: DlsiteSessionTracker? = null
    private var promotedToForeground = false
    private var workMode = false
    private var activeWork: Work? = null
    private var activeWorkSubtitlePath: String? = null
    private var lastWorkTrackKey: String? = null

    private var fontSizeSp = OverlaySettings.DEFAULT_FONT_SIZE_SP
    private var fontFamily = OverlaySettings.DEFAULT_FONT_FAMILY
    private var textColor = OverlaySettings.DEFAULT_TEXT_COLOR
    private var textAlpha = OverlaySettings.DEFAULT_TEXT_ALPHA
    private var backgroundAlpha = OverlaySettings.DEFAULT_BACKGROUND_ALPHA
    private var borderWidthDp = OverlaySettings.DEFAULT_BORDER_WIDTH_DP
    private var clickThrough = false
    private var panelWidthFraction = OverlaySettings.DEFAULT_PANEL_WIDTH_FRACTION
    private var panelHeightFraction = OverlaySettings.DEFAULT_PANEL_HEIGHT_FRACTION

    private var displayWidth = 0
    private var displayHeight = 0
    private var panelWidthPx = 0
    private var panelHeightPx = 0
    private val suppressedBy = mutableSetOf<String>()

    private val touchSuppressed: Boolean
        get() = suppressedBy.isNotEmpty()

    private var moveStartX = 0
    private var moveStartY = 0
    private var resizeStartWidth = 0
    private var resizeStartHeight = 0
    private var resizeStartX = 0
    private var resizeStartY = 0
    private val screenOffAutoExit = ScreenOffAutoExitTimer(AUTO_EXIT_SCREEN_OFF_MS)
    private var overlayVisible = false
    private var overlayLineIndex = -1
    private var notificationDocument: LrcDocument? = null
    private var notificationLineIndex = Int.MIN_VALUE
    private val lyricNotificationResurface = Runnable { resurfaceLyricNotificationIfLocked() }

    private val overlayTicker = object : Runnable {
        override fun run() {
            if (checkScreenOffTimeout()) return
            updateOverlay()
            mainHandler.postDelayed(this, TICK_INTERVAL_MS)
        }
    }

    private val sessionRefresh = object : Runnable {
        override fun run() {
            tracker?.refresh()
            refreshOverlayGeometry()
            mainHandler.postDelayed(this, SESSION_REFRESH_INTERVAL_MS)
        }
    }

    private val settingsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        mainHandler.post {
            loadSettings()
            applyAppearance()
        }
    }

    private val uiStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                ACTION_UI_TOUCH_SUPPRESS -> {
                    val token = intent.getStringExtra(EXTRA_SUPPRESSION_TOKEN).orEmpty()
                    suppressedBy.add(token)
                    applyInteractionFlags()
                }

                ACTION_UI_TOUCH_RESTORE -> {
                    val token = intent.getStringExtra(EXTRA_SUPPRESSION_TOKEN).orEmpty()
                    suppressedBy.remove(token)
                    applyInteractionFlags()
                }

                ACTION_RESET_PANEL -> resetPanelToDefaults()
            }
        }
    }

    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val now = SystemClock.elapsedRealtime()
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    screenOffAutoExit.onScreenOff(now)
                    mainHandler.removeCallbacks(lyricNotificationResurface)
                }

                Intent.ACTION_SCREEN_ON -> {
                    if (screenOffAutoExit.onScreenOn(now)) {
                        stopSelf()
                    } else {
                        scheduleLyricNotificationResurface()
                    }
                }
            }
        }
    }

    private val gestureHandler = object : LyricOverlayView.GestureListener {
        override fun onMoveStart() {
            val params = overlayParams ?: return
            moveStartX = params.x
            moveStartY = params.y
        }

        override fun onMoveBy(dx: Int, dy: Int) {
            val view = overlayView ?: return
            val params = overlayParams ?: return
            val (newX, newY) = OverlayGeometry.clampedPosition(
                x = moveStartX + dx,
                y = moveStartY + dy,
                displayWidth = displayWidth,
                displayHeight = displayHeight,
                overlayWidth = panelWidthPx,
                overlayHeight = panelHeightPx,
            )
            params.x = newX
            params.y = newY
            updateWindowLayout(view, params)
        }

        override fun onMoveEnd() {
            val params = overlayParams ?: return
            OverlaySettings.savePosition(this@OverlayService, params.x, params.y)
        }

        override fun onResizeStart() {
            val params = overlayParams ?: return
            resizeStartWidth = params.width
            resizeStartHeight = params.height
            resizeStartX = params.x
            resizeStartY = params.y
        }

        override fun onResizeBy(dx: Int, dy: Int) {
            val view = overlayView ?: return
            val params = overlayParams ?: return
            val minWidth = (displayWidth * OverlaySettings.MIN_PANEL_WIDTH_FRACTION).roundToInt()
                .coerceAtLeast(1)
            val maxWidth = (displayWidth * OverlaySettings.MAX_PANEL_WIDTH_FRACTION).roundToInt()
                .coerceAtLeast(minWidth)
            val minHeight = (displayHeight * OverlaySettings.MIN_PANEL_HEIGHT_FRACTION).roundToInt()
                .coerceAtLeast(1)
            val maxHeight = (displayHeight * OverlaySettings.MAX_PANEL_HEIGHT_FRACTION).roundToInt()
                .coerceAtLeast(minHeight)

            val newWidth = (resizeStartWidth + dx).coerceIn(minWidth, maxWidth)
            val newHeight = (resizeStartHeight + dy).coerceIn(minHeight, maxHeight)
            val newX = resizeStartX + (newWidth - resizeStartWidth) / 2
            val (clampedX, clampedY) = OverlayGeometry.clampedPosition(
                x = newX,
                y = resizeStartY,
                displayWidth = displayWidth,
                displayHeight = displayHeight,
                overlayWidth = newWidth,
                overlayHeight = newHeight,
            )

            params.width = newWidth
            params.height = newHeight
            params.x = clampedX
            params.y = clampedY
            panelWidthPx = newWidth
            panelHeightPx = newHeight
            updateWindowLayout(view, params)
        }

        override fun onResizeEnd() {
            val params = overlayParams ?: return
            if (displayWidth > 0 && displayHeight > 0) {
                OverlaySettings.setPanelWidthFraction(
                    this@OverlayService,
                    params.width.toFloat() / displayWidth,
                )
                OverlaySettings.setPanelHeightFraction(
                    this@OverlayService,
                    params.height.toFloat() / displayHeight,
                )
            }
            OverlaySettings.savePosition(this@OverlayService, params.x, params.y)
        }
    }

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        createNotificationChannel()
        windowManager = getSystemService(WindowManager::class.java)
        val (initialWidth, initialHeight) = currentDisplaySize()
        displayWidth = initialWidth
        displayHeight = initialHeight
        loadSettings()
        updatePanelSize()
        OverlaySettings.registerListener(this, settingsListener)
        val uiFilter = IntentFilter().apply {
            addAction(ACTION_UI_TOUCH_SUPPRESS)
            addAction(ACTION_UI_TOUCH_RESTORE)
            addAction(ACTION_RESET_PANEL)
        }
        ContextCompat.registerReceiver(
            this,
            uiStateReceiver,
            uiFilter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        ContextCompat.registerReceiver(
            this,
            screenStateReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
            },
            ContextCompat.RECEIVER_EXPORTED,
        )
        mainHandler.post(overlayTicker)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (!promoteToForeground()) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        val work = WorkLibraryStore.activeWork(this)
        workMode = work != null
        activeWork = work
        activeWorkSubtitlePath = null
        lastWorkTrackKey = null
        overlayLineIndex = -1
        overlayVisible = false
        if (work == null) {
            val loadedDocument = OverlayLrcStore.load(this)
            if (loadedDocument == null) {
                stopSelf()
                return START_NOT_STICKY
            }
            document = loadedDocument
        } else {
            document = null
            overlayView?.let { hideOverlay(it) }
        }
        loadSettings()
        updatePanelSize()

        val currentTracker = tracker ?: DlsiteSessionTracker(this, mainHandler) { snapshot ->
            playbackSnapshot = snapshot
        }.also { tracker = it }
        currentTracker.start()
        mainHandler.removeCallbacks(sessionRefresh)
        mainHandler.postDelayed(sessionRefresh, SESSION_REFRESH_INTERVAL_MS)

        if (!ensureOverlay()) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (workMode) {
            refreshWorkDocument(playbackSnapshot)
            if (document == null) {
                overlayView?.let { hideOverlay(it) }
            }
        }
        overlayView?.setLines(document?.lines ?: emptyList())
        applyAppearance()

        return START_STICKY
    }

    override fun onDestroy() {
        isRunning = false
        mainHandler.removeCallbacksAndMessages(null)
        OverlaySettings.unregisterListener(this, settingsListener)
        tracker?.stop()
        tracker = null
        runCatching { unregisterReceiver(uiStateReceiver) }
        runCatching { unregisterReceiver(screenStateReceiver) }
        overlayView?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        overlayView = null
        overlayParams = null
        getSystemService(NotificationManager::class.java)?.cancel(LYRIC_NOTIFICATION_ID)
        if (promotedToForeground) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            promotedToForeground = false
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun promoteToForeground(): Boolean {
        val notification = buildNotification()
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            promotedToForeground = true
            true
        } catch (_: RuntimeException) {
            false
        }
    }

    private fun ensureOverlay(): Boolean {
        if (overlayView != null) return true

        val view = LyricOverlayView(this, gestureHandler).apply {
            visibility = View.GONE
        }
        val params = createOverlayParams()

        return try {
            windowManager.addView(view, params)
            overlayView = view
            overlayParams = params
            true
        } catch (_: RuntimeException) {
            false
        }
    }

    private fun createOverlayParams(): WindowManager.LayoutParams {
        val params = WindowManager.LayoutParams(
            panelWidthPx,
            panelHeightPx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            overlayWindowFlags(),
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            val saved = OverlaySettings.savedPosition(this@OverlayService)
            if (saved != null) {
                val (clampedX, clampedY) = OverlayGeometry.clampedPosition(
                    x = saved.first,
                    y = saved.second,
                    displayWidth = displayWidth,
                    displayHeight = displayHeight,
                    overlayWidth = panelWidthPx,
                    overlayHeight = panelHeightPx,
                )
                x = clampedX
                y = clampedY
            } else {
                x = 0
                y = defaultPanelY()
            }
        }
        return params
    }

    private fun overlayWindowFlags(): Int {
        var flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        if (clickThrough || touchSuppressed) {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }
        return flags
    }

    private fun loadSettings() {
        fontSizeSp = OverlaySettings.fontSizeSp(this)
        fontFamily = OverlaySettings.fontFamily(this)
        textColor = OverlaySettings.textColor(this)
        textAlpha = OverlaySettings.textAlpha(this)
        backgroundAlpha = OverlaySettings.backgroundAlpha(this)
        borderWidthDp = OverlaySettings.borderWidthDp(this)
        clickThrough = OverlaySettings.isClickThrough(this)
        panelWidthFraction = OverlaySettings.panelWidthFraction(this)
        panelHeightFraction = OverlaySettings.panelHeightFraction(this)
    }

    private fun applyAppearance() {
        val view = overlayView ?: return
        applyOverlayStyle(view, showHandles = !clickThrough && !touchSuppressed)

        val params = overlayParams ?: return
        val panelChanged = updatePanelSize()
        val oldX = params.x
        val oldY = params.y
        if (panelChanged) {
            params.width = panelWidthPx
            params.height = panelHeightPx
            val (newX, newY) = OverlayGeometry.clampedPosition(
                x = oldX,
                y = oldY,
                displayWidth = displayWidth,
                displayHeight = displayHeight,
                overlayWidth = panelWidthPx,
                overlayHeight = panelHeightPx,
            )
            params.x = newX
            params.y = newY
        }
        params.flags = overlayWindowFlags()
        updateWindowLayout(view, params)
        if (params.x != oldX || params.y != oldY) {
            OverlaySettings.savePosition(this, params.x, params.y)
        }
    }

    private fun updatePanelSize(): Boolean {
        if (displayWidth <= 0 || displayHeight <= 0) return false
        val newWidth = (displayWidth * panelWidthFraction).roundToInt().coerceIn(1, displayWidth)
        val newHeight = (displayHeight * panelHeightFraction).roundToInt().coerceIn(1, displayHeight)
        val changed = newWidth != panelWidthPx || newHeight != panelHeightPx
        panelWidthPx = newWidth
        panelHeightPx = newHeight
        return changed
    }

    private fun updateWindowLayout(view: View, params: WindowManager.LayoutParams) {
        runCatching { windowManager.updateViewLayout(view, params) }
    }

    private fun applyOverlayStyle(view: LyricOverlayView, showHandles: Boolean) {
        view.applyStyle(
            maxFontSizeSp = fontSizeSp,
            fontFamily = fontFamily,
            textColor = textColor,
            textAlpha = textAlpha,
            backgroundAlpha = backgroundAlpha,
            borderWidthDp = borderWidthDp,
            showHandles = showHandles,
        )
    }

    /**
     * @return true when the continuous screen-off timeout has expired and the
     * service is stopping.
     */
    private fun checkScreenOffTimeout(): Boolean {
        val now = SystemClock.elapsedRealtime()
        val interactive = getSystemService(PowerManager::class.java)?.isInteractive ?: true
        if (!interactive) {
            screenOffAutoExit.onScreenOff(now)
            if (screenOffAutoExit.shouldExitWhileScreenOff(now)) {
                stopSelf()
                return true
            }
        } else if (screenOffAutoExit.onScreenOn(now)) {
            stopSelf()
            return true
        }
        return false
    }

    private fun applyInteractionFlags() {
        val view = overlayView ?: return
        view.setHandlesVisible(!clickThrough && !touchSuppressed)
        val params = overlayParams ?: return
        params.flags = overlayWindowFlags()
        updateWindowLayout(view, params)
    }

    private fun resetPanelToDefaults() {
        if (displayWidth <= 0 || displayHeight <= 0) return
        panelWidthFraction = OverlaySettings.DEFAULT_PANEL_WIDTH_FRACTION
        panelHeightFraction = OverlaySettings.DEFAULT_PANEL_HEIGHT_FRACTION
        updatePanelSize()

        val view = overlayView
        val params = overlayParams
        if (view != null && params != null) {
            params.width = panelWidthPx
            params.height = panelHeightPx
            params.x = 0
            params.y = defaultPanelY()
            updateWindowLayout(view, params)
        }

        OverlaySettings.clearPanelSize(this)
        OverlaySettings.clearPosition(this)
    }

    private fun defaultPanelY(): Int =
        ((displayHeight - panelHeightPx) * 0.58f).toInt().coerceAtLeast(0)

    private fun currentDisplaySize(): Pair<Int, Int> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = runCatching {
                windowManager.currentWindowMetrics.bounds
            }.getOrNull()
            if (bounds != null && bounds.width() > 0 && bounds.height() > 0) {
                return bounds.width() to bounds.height()
            }
        }
        val metrics = resources.displayMetrics
        return metrics.widthPixels to metrics.heightPixels
    }

    private fun refreshOverlayGeometry() {
        val (newWidth, newHeight) = currentDisplaySize()
        if (newWidth <= 0 || newHeight <= 0) return

        val displayChanged = newWidth != displayWidth || newHeight != displayHeight
        val oldDisplayWidth = displayWidth
        val oldDisplayHeight = displayHeight
        if (displayChanged) {
            displayWidth = newWidth
            displayHeight = newHeight
        }
        val panelChanged = updatePanelSize()

        val view = overlayView ?: return
        val params = overlayParams ?: return
        var changed = false
        if (panelChanged) {
            params.width = panelWidthPx
            params.height = panelHeightPx
            changed = true
        }

        val currentX = params.x
        val currentY = params.y
        val (newX, newY) = if (displayChanged) {
            OverlayGeometry.scaledAndClampedPosition(
                x = currentX,
                y = currentY,
                oldWidth = oldDisplayWidth,
                oldHeight = oldDisplayHeight,
                newWidth = displayWidth,
                newHeight = displayHeight,
                overlayWidth = panelWidthPx,
                overlayHeight = panelHeightPx,
            )
        } else {
            OverlayGeometry.clampedPosition(
                x = currentX,
                y = currentY,
                displayWidth = displayWidth,
                displayHeight = displayHeight,
                overlayWidth = panelWidthPx,
                overlayHeight = panelHeightPx,
            )
        }
        if (newX != currentX || newY != currentY) {
            params.x = newX
            params.y = newY
            changed = true
        }
        if (changed) {
            updateWindowLayout(view, params)
            OverlaySettings.savePosition(this, params.x, params.y)
        }
    }

    private fun updateOverlay() {
        val view = overlayView ?: return
        if (workMode) {
            refreshWorkDocument(playbackSnapshot)
        }
        val snapshot = playbackSnapshot
        val currentDocument = document

        if (currentDocument == null ||
            snapshot == null ||
            snapshot.positionMs < 0L ||
            !isDisplayableState(snapshot.state)
        ) {
            overlayVisible = false
            overlayLineIndex = -1
            hideOverlay(view)
            syncLyricNotification()
            return
        }

        val positionMs = PlaybackPositionCalculator.extrapolatedPositionMs(
            isPlaying = snapshot.state == PlaybackState.STATE_PLAYING,
            basePositionMs = snapshot.positionMs,
            lastPositionUpdateElapsedMs = snapshot.lastPositionUpdateElapsedMs,
            speed = snapshot.speed,
            nowElapsedMs = SystemClock.elapsedRealtime(),
            durationMs = snapshot.durationMs,
        )
        val syncedLine = LrcSynchronizer.currentLine(currentDocument, positionMs)
        if (syncedLine == null || syncedLine.line.text.isEmpty()) {
            overlayVisible = false
            overlayLineIndex = -1
            hideOverlay(view)
            syncLyricNotification()
            return
        }

        overlayVisible = true
        overlayLineIndex = syncedLine.lineIndex
        if (view.visibility != View.VISIBLE) {
            view.visibility = View.VISIBLE
        }
        val nextLine = currentDocument.lines.getOrNull(syncedLine.lineIndex + 1)
        val nextLineInMs = if (nextLine != null && nextLine.text.isNotEmpty()) {
            (nextLine.timeMs - (positionMs + currentDocument.offsetMs)).coerceAtLeast(0L)
        } else {
            null
        }
        view.setCurrentLine(
            index = overlayLineIndex,
            isPlaying = snapshot.state == PlaybackState.STATE_PLAYING,
            nextLineInMs = nextLineInMs,
        )
        syncLyricNotification()
    }

    /**
     * Resolves the current DLsite Sound title against the active work whenever
     * its metadata changes. A missing or ambiguous match hides the overlay
     * instead of showing the previous chapter's subtitles.
     */
    private fun refreshWorkDocument(snapshot: DlsitePlaybackSnapshot?) {
        val work = activeWork ?: return
        val title = snapshot?.title?.trim()?.takeIf { it.isNotEmpty() } ?: return
        val trackKey = WorkSubtitleMatcher.bindingKey(title)
        if (trackKey == lastWorkTrackKey) return
        lastWorkTrackKey = trackKey

        val subtitle = WorkSubtitleMatcher.match(title, work)
        if (subtitle == null) {
            activeWorkSubtitlePath = null
            document = null
            overlayLineIndex = -1
            return
        }
        if (subtitle.relativePath == activeWorkSubtitlePath && document != null) return

        val parsed = runCatching { SubtitleParser.parseDocument(subtitle.text) }.getOrNull()
        if (parsed == null || parsed.lines.isEmpty()) {
            activeWorkSubtitlePath = null
            document = null
            overlayLineIndex = -1
            return
        }
        document = parsed
        activeWorkSubtitlePath = subtitle.relativePath
        overlayLineIndex = -1
        overlayView?.setLines(parsed.lines)
    }

    private fun hideOverlay(view: LyricOverlayView) {
        if (view.visibility != View.GONE) {
            view.visibility = View.GONE
        }
    }

    private fun isDisplayableState(state: Int): Boolean = when (state) {
        PlaybackState.STATE_PLAYING,
        PlaybackState.STATE_PAUSED,
        PlaybackState.STATE_BUFFERING,
        PlaybackState.STATE_CONNECTING,
        PlaybackState.STATE_FAST_FORWARDING,
        PlaybackState.STATE_REWINDING,
        -> true

        else -> false
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.deleteNotificationChannel(LEGACY_CHANNEL_ID)
        val lyricChannel = NotificationChannel(
            CHANNEL_ID,
            "锁屏歌词",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "在锁屏和通知栏显示当前歌词"
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(lyricChannel)

        val serviceChannel = NotificationChannel(
            SERVICE_CHANNEL_ID,
            "后台运行",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "悬浮字幕的运行状态"
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_SECRET
        }
        manager.createNotificationChannel(serviceChannel)
    }

    private fun buildNotification(): Notification =
        NotificationCompat.Builder(this, SERVICE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_subtitle_notification)
            .setContentTitle("幕读正在显示悬浮字幕")
            .setContentText("可以在通知中打开设置或停止悬浮字幕")
            .setContentIntent(mainPendingIntent())
            .setOngoing(true)
            .setShowWhen(false)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, "设置", settingsPendingIntent())
            .addAction(0, "停止", stopPendingIntent())
            .build()

    private fun buildLyricNotification(
        currentDocument: LrcDocument,
        lineIndex: Int,
    ): Notification {
        val currentLine = currentDocument.lines[lineIndex].text
        val bigText = buildNotificationBigText(currentDocument, lineIndex) ?: currentLine
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_subtitle_notification)
            .setContentTitle("幕读 · 锁屏歌词")
            .setContentText(currentLine)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setContentIntent(mainPendingIntent())
            .setShowWhen(false)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .addAction(0, "设置", settingsPendingIntent())
            .addAction(0, "停止", stopPendingIntent())
            .build()
    }

    private fun buildNotificationBigText(
        currentDocument: LrcDocument?,
        lineIndex: Int,
    ): CharSequence? {
        if (currentDocument == null || lineIndex !in currentDocument.lines.indices) return null
        val builder = SpannableStringBuilder()
        for (index in (lineIndex - 1)..(lineIndex + 1)) {
            val line = currentDocument.lines.getOrNull(index)
                ?.text
                ?.takeIf { it.isNotEmpty() }
                ?: continue
            if (builder.isNotEmpty()) builder.append('\n')
            val start = builder.length
            builder.append(line)
            if (index == lineIndex) {
                builder.setSpan(
                    StyleSpan(Typeface.BOLD),
                    start,
                    builder.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                )
            }
        }
        return builder.takeIf { it.isNotEmpty() }
    }

    private fun syncLyricNotification() {
        val lineIndex = if (overlayVisible) overlayLineIndex else -1
        if (notificationDocument === document && notificationLineIndex == lineIndex) {
            return
        }
        notificationDocument = document
        notificationLineIndex = lineIndex
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val currentDocument = document
        if (currentDocument == null ||
            lineIndex !in currentDocument.lines.indices ||
            currentDocument.lines[lineIndex].text.isEmpty()
        ) {
            manager.cancel(LYRIC_NOTIFICATION_ID)
            return
        }
        runCatching {
            manager.notify(
                LYRIC_NOTIFICATION_ID,
                buildLyricNotification(currentDocument, lineIndex),
            )
        }
    }

    private fun scheduleLyricNotificationResurface() {
        mainHandler.removeCallbacks(lyricNotificationResurface)
        mainHandler.postDelayed(
            lyricNotificationResurface,
            LOCKSCREEN_NOTIFICATION_RESURFACE_DELAY_MS,
        )
    }

    /**
     * OriginOS does not surface notifications that were posted before the
     * device entered the keyguard. Re-posting the lyric notification after the
     * screen wakes makes it appear immediately on the lock screen; future line
     * updates then update that visible notification normally.
     */
    private fun resurfaceLyricNotificationIfLocked() {
        val interactive = getSystemService(PowerManager::class.java)?.isInteractive ?: true
        if (!interactive) return
        if (getSystemService(KeyguardManager::class.java)?.isKeyguardLocked != true) return
        val currentDocument = document ?: return
        val lineIndex = if (overlayVisible) overlayLineIndex else -1
        if (lineIndex !in currentDocument.lines.indices) return
        if (currentDocument.lines[lineIndex].text.isEmpty()) return

        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.cancel(LYRIC_NOTIFICATION_ID)
        notificationDocument = currentDocument
        notificationLineIndex = lineIndex
        runCatching {
            manager.notify(
                LYRIC_NOTIFICATION_ID,
                buildLyricNotification(currentDocument, lineIndex),
            )
        }
    }

    private fun mainPendingIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        return PendingIntent.getActivity(
            this,
            MAIN_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun settingsPendingIntent(): PendingIntent {
        val intent = Intent(this, OverlaySettingsActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        return PendingIntent.getActivity(
            this,
            SETTINGS_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun stopPendingIntent(): PendingIntent {
        val intent = Intent(this, OverlayService::class.java).setAction(ACTION_STOP)
        return PendingIntent.getService(
            this,
            STOP_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        const val ACTION_STOP = "io.github.orangecat624.lrchud.action.STOP_OVERLAY"

        @Volatile
        var isRunning: Boolean = false
            private set

        fun setUiTouchSuppressed(
            context: Context,
            token: String,
            suppressed: Boolean,
        ) {
            if (!isRunning) return
            val action = if (suppressed) ACTION_UI_TOUCH_SUPPRESS else ACTION_UI_TOUCH_RESTORE
            context.sendBroadcast(
                Intent(action)
                    .setPackage(context.packageName)
                    .putExtra(EXTRA_SUPPRESSION_TOKEN, token),
            )
        }

        fun resetPanelLayout(context: Context) {
            if (!isRunning) {
                OverlaySettings.clearPanelSize(context)
                OverlaySettings.clearPosition(context)
                return
            }
            context.sendBroadcast(Intent(ACTION_RESET_PANEL).setPackage(context.packageName))
        }

        private const val ACTION_UI_TOUCH_SUPPRESS =
            "io.github.orangecat624.lrchud.action.UI_TOUCH_SUPPRESS"
        private const val ACTION_UI_TOUCH_RESTORE =
            "io.github.orangecat624.lrchud.action.UI_TOUCH_RESTORE"
        private const val ACTION_RESET_PANEL =
            "io.github.orangecat624.lrchud.action.RESET_PANEL"
        private const val EXTRA_SUPPRESSION_TOKEN = "suppression_token"
        private const val CHANNEL_ID = "lrchud_lyrics"
        private const val SERVICE_CHANNEL_ID = "lrchud_service"
        private const val LEGACY_CHANNEL_ID = "lrchud_overlay"
        private const val NOTIFICATION_ID = 1001
        private const val LYRIC_NOTIFICATION_ID = 1005
        private const val STOP_REQUEST_CODE = 1002
        private const val MAIN_REQUEST_CODE = 1003
        private const val SETTINGS_REQUEST_CODE = 1004
        private const val AUTO_EXIT_SCREEN_OFF_MS = 25 * 60 * 1000L
        private const val LOCKSCREEN_NOTIFICATION_RESURFACE_DELAY_MS = 200L
        private const val TICK_INTERVAL_MS = 50L
        private const val SESSION_REFRESH_INTERVAL_MS = 1_000L
    }
}
