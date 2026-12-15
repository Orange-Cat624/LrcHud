// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.overlay

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.TextView
import androidx.core.app.NotificationCompat
import io.github.orangecat624.lrchud.R
import io.github.orangecat624.lrchud.lrc.LrcDocument
import io.github.orangecat624.lrchud.media.DlsitePlaybackSnapshot
import io.github.orangecat624.lrchud.media.DlsiteSessionTracker
import io.github.orangecat624.lrchud.sync.LrcSynchronizer
import io.github.orangecat624.lrchud.sync.PlaybackPositionCalculator
import kotlin.math.roundToInt

class OverlayService : Service() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private lateinit var windowManager: WindowManager

    private var overlayView: TextView? = null
    private var overlayParams: WindowManager.LayoutParams? = null
    private var displayedText: String? = null
    private var document: LrcDocument? = null
    private var playbackSnapshot: DlsitePlaybackSnapshot? = null
    private var tracker: DlsiteSessionTracker? = null
    private var promotedToForeground = false
    private var fontSizeSp = OverlaySettings.DEFAULT_FONT_SIZE_SP
    private var clickThrough = false
    private var displayWidth = 0
    private var displayHeight = 0
    private var lastOverlayWidth = 0
    private var lastOverlayHeight = 0

    private val overlayTicker = object : Runnable {
        override fun run() {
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

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        createNotificationChannel()
        windowManager = getSystemService(WindowManager::class.java)
        val (initialWidth, initialHeight) = currentDisplaySize()
        displayWidth = initialWidth
        displayHeight = initialHeight
        loadSettings()
        OverlaySettings.registerListener(this, settingsListener)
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

        val loadedDocument = OverlayLrcStore.load(this)
        if (loadedDocument == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        document = loadedDocument
        loadSettings()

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
        applyAppearance()

        return START_STICKY
    }

    override fun onDestroy() {
        isRunning = false
        mainHandler.removeCallbacksAndMessages(null)
        OverlaySettings.unregisterListener(this, settingsListener)
        tracker?.stop()
        tracker = null
        overlayView?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        overlayView = null
        overlayParams = null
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

        val view = createOverlayView()
        val params = createOverlayParams()
        installDragHandler(view, params)

        return try {
            windowManager.addView(view, params)
            overlayView = view
            overlayParams = params
            true
        } catch (_: RuntimeException) {
            false
        }
    }

    private fun createOverlayView(): TextView {
        val maxWidth = (displayWidth * 0.9f).toInt()
        val cornerRadius = dp(12).toFloat()
        val background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            this.cornerRadius = cornerRadius
            setColor(0xCC000000.toInt())
        }

        return TextView(this).apply {
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSizeSp)
            gravity = Gravity.CENTER
            maxLines = 4
            ellipsize = TextUtils.TruncateAt.END
            setLineSpacing(0f, 1.1f)
            setPadding(dp(14), dp(8), dp(14), dp(8))
            this.maxWidth = maxWidth
            setBackgroundDrawable(background)
            visibility = android.view.View.GONE
        }
    }

    private fun createOverlayParams(): WindowManager.LayoutParams {
        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            overlayWindowFlags(),
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            val saved = OverlaySettings.savedPosition(this@OverlayService)
            if (saved != null) {
                x = saved.first
                y = saved.second
            } else {
                x = 0
                y = (displayHeight * 0.72f).toInt()
            }
        }
    }

    private fun overlayWindowFlags(): Int {
        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        return if (clickThrough) {
            flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        } else {
            flags
        }
    }

    private fun loadSettings() {
        fontSizeSp = OverlaySettings.fontSizeSp(this)
        clickThrough = OverlaySettings.isClickThrough(this)
    }

    private fun applyAppearance() {
        val view = overlayView ?: return
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSizeSp)
        val params = overlayParams ?: return
        params.flags = overlayWindowFlags()
        runCatching { windowManager.updateViewLayout(view, params) }
    }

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

        val sizeChanged = newWidth != displayWidth || newHeight != displayHeight
        val oldWidth = displayWidth
        val oldHeight = displayHeight
        if (sizeChanged) {
            displayWidth = newWidth
            displayHeight = newHeight
        }

        val view = overlayView ?: return
        val params = overlayParams ?: return
        val viewWidth = view.width.takeIf { it > 0 } ?: lastOverlayWidth
        val viewHeight = view.height.takeIf { it > 0 } ?: lastOverlayHeight
        val currentX = params.x
        val currentY = params.y
        val (newX, newY) = if (sizeChanged) {
            OverlayGeometry.scaledAndClampedPosition(
                x = currentX,
                y = currentY,
                oldWidth = oldWidth,
                oldHeight = oldHeight,
                newWidth = newWidth,
                newHeight = newHeight,
                overlayWidth = viewWidth,
                overlayHeight = viewHeight,
            )
        } else {
            OverlayGeometry.clampedPosition(
                x = currentX,
                y = currentY,
                displayWidth = newWidth,
                displayHeight = newHeight,
                overlayWidth = viewWidth,
                overlayHeight = viewHeight,
            )
        }

        if (sizeChanged) {
            val newMaxWidth = (newWidth * 0.9f).toInt()
            if (view.maxWidth != newMaxWidth) {
                view.maxWidth = newMaxWidth
            }
        }

        if (newX != currentX || newY != currentY) {
            params.x = newX
            params.y = newY
        }
        if (sizeChanged || newX != currentX || newY != currentY) {
            runCatching { windowManager.updateViewLayout(view, params) }
            OverlaySettings.savePosition(this, params.x, params.y)
        }
    }

    private fun installDragHandler(
        view: TextView,
        params: WindowManager.LayoutParams,
    ) {
        var startX = 0
        var startY = 0
        var startRawX = 0f
        var startRawY = 0f

        view.setOnTouchListener { touchedView, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    startRawX = event.rawX
                    startRawY = event.rawY
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val (newX, newY) = OverlayGeometry.clampedPosition(
                        x = startX + (event.rawX - startRawX).toInt(),
                        y = startY + (event.rawY - startRawY).toInt(),
                        displayWidth = displayWidth,
                        displayHeight = displayHeight,
                        overlayWidth = touchedView.width,
                        overlayHeight = touchedView.height,
                    )
                    params.x = newX
                    params.y = newY
                    windowManager.updateViewLayout(touchedView, params)
                    true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    OverlaySettings.savePosition(this, params.x, params.y)
                    true
                }
                else -> false
            }
        }
    }

    private fun updateOverlay() {
        val view = overlayView ?: return
        if (view.width > 0) lastOverlayWidth = view.width
        if (view.height > 0) lastOverlayHeight = view.height
        val snapshot = playbackSnapshot
        val currentDocument = document

        if (currentDocument == null ||
            snapshot == null ||
            snapshot.positionMs < 0L ||
            !isDisplayableState(snapshot.state)
        ) {
            hideOverlay(view)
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
        val text = LrcSynchronizer.currentLine(currentDocument, positionMs)
            ?.line
            ?.text

        if (text.isNullOrEmpty()) {
            hideOverlay(view)
            return
        }

        if (displayedText != text || view.visibility != android.view.View.VISIBLE) {
            view.text = text
            view.visibility = android.view.View.VISIBLE
            displayedText = text
        }
    }

    private fun hideOverlay(view: TextView) {
        if (view.visibility != android.view.View.GONE) {
            view.visibility = android.view.View.GONE
        }
        displayedText = null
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
        val channel = NotificationChannel(
            CHANNEL_ID,
            "悬浮字幕",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "幕读悬浮字幕的运行状态"
        }
        getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
    }

    private fun buildNotification() =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_subtitle_notification)
            .setContentTitle("幕读正在显示悬浮字幕")
            .setContentText("可以在通知中停止悬浮字幕")
            .setOngoing(true)
            .setShowWhen(false)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, "停止", stopPendingIntent())
            .build()

    private fun stopPendingIntent(): PendingIntent {
        val intent = Intent(this, OverlayService::class.java).setAction(ACTION_STOP)
        return PendingIntent.getService(
            this,
            STOP_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).roundToInt()

    companion object {
        const val ACTION_STOP = "io.github.orangecat624.lrchud.action.STOP_OVERLAY"

        @Volatile
        var isRunning: Boolean = false
            private set

        private const val CHANNEL_ID = "lrchud_overlay"
        private const val NOTIFICATION_ID = 1001
        private const val STOP_REQUEST_CODE = 1002
        private const val TICK_INTERVAL_MS = 50L
        private const val SESSION_REFRESH_INTERVAL_MS = 1_000L
    }
}
