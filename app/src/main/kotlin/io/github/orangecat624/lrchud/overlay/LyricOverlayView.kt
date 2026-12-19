// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.text.LineBreaker
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.text.Layout
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.LinearSmoothScroller
import androidx.recyclerview.widget.RecyclerView
import io.github.orangecat624.lrchud.lrc.LrcLine
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * The lyric-style subtitle window.
 *
 * The window itself is moved/resized through [GestureListener]. Inside the
 * window, the RecyclerView scrolls like a lyrics picker: the current audio
 * line is highlighted and centered, and after a manual scroll the view returns
 * to the current line after [AUTO_RETURN_DELAY_MS].
 */
class LyricOverlayView(
    context: Context,
    private val gestures: GestureListener,
) : FrameLayout(context) {
    interface GestureListener {
        fun onMoveStart()
        fun onMoveBy(dx: Int, dy: Int)
        fun onMoveEnd()
        fun onResizeStart()
        fun onResizeBy(dx: Int, dy: Int)
        fun onResizeEnd()
    }

    private val handler = Handler(Looper.getMainLooper())
    private val layoutManager = LinearLayoutManager(context)
    private val adapter = LyricAdapter()
    private val recyclerView = FadingRecyclerView(context)
    private val dragHandleBar = FrameLayout(context)
    private val resizeGrip = ResizeGripView(context)
    private val measureTextView = TextView(context)
    private var dragHandlePill: View? = null

    private var lines: List<LrcLine> = emptyList()
    private var currentLineIndex = -1
    private var autoFollow = true
    private var autoScrollTargetIndex = RecyclerView.NO_POSITION
    private var playbackIsPlaying = false
    private var nextLineDelayMs: Long? = null
    private var fittedFontSizePx = 0f
    private var handlesVisible = true

    private var maxFontSizeSp = OverlaySettings.DEFAULT_FONT_SIZE_SP
    private var fontFamily = OverlaySettings.DEFAULT_FONT_FAMILY
    private var textColor = OverlaySettings.DEFAULT_TEXT_COLOR
    private var textAlpha = OverlaySettings.DEFAULT_TEXT_ALPHA
    private var backgroundAlpha = OverlaySettings.DEFAULT_BACKGROUND_ALPHA
    private var borderWidthDp = OverlaySettings.DEFAULT_BORDER_WIDTH_DP
    private var backdropStyle = OverlayGlassStyles.byId(OverlayGlassStyles.DEFAULT_ID)
    private var chromeColor = Color.argb(168, 0xD9, 0xC7, 0xF4)

    private var normalTypeface: Typeface = Typeface.DEFAULT
    private var boldTypeface: Typeface = Typeface.DEFAULT_BOLD
    private var interactive = true

    private var dragStartRawX = 0f
    private var dragStartRawY = 0f
    private var resizeStartRawX = 0f
    private var resizeStartRawY = 0f

    private val itemHorizontalPadding = dp(18)
    private val itemVerticalPadding = dp(8)

    private val autoReturnRunnable = Runnable {
        if (!autoFollow) {
            autoFollow = true
            applyCurrentTextStyle(centerIfFollowing = true, smoothCenter = true)
        }
    }

    private val startAutoScrollRunnable = Runnable {
        val target = autoScrollTargetIndex
        if (autoFollow && target in lines.indices) {
            startAutoScrollNow(target)
        }
    }

    private val scrollListener = object : RecyclerView.OnScrollListener() {
        override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
            when (newState) {
                RecyclerView.SCROLL_STATE_DRAGGING -> {
                    handler.removeCallbacks(autoReturnRunnable)
                    autoFollow = false
                    stopAutoScroll(cancelScroll = false)
                }

                RecyclerView.SCROLL_STATE_IDLE -> {
                    if (!autoFollow) {
                        handler.removeCallbacks(autoReturnRunnable)
                        handler.postDelayed(autoReturnRunnable, AUTO_RETURN_DELAY_MS)
                    }
                }
            }
        }
    }

    init {
        layoutManager.orientation = RecyclerView.VERTICAL
        recyclerView.layoutManager = layoutManager
        recyclerView.adapter = adapter
        recyclerView.itemAnimator = null
        recyclerView.overScrollMode = View.OVER_SCROLL_NEVER
        recyclerView.isVerticalScrollBarEnabled = false
        recyclerView.clipToPadding = true
        recyclerView.setPadding(0, 0, 0, dp(24))
        recyclerView.addOnScrollListener(scrollListener)
        recyclerView.addOnLayoutChangeListener { _, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
            val widthChanged = (right - left) != (oldRight - oldLeft)
            val heightChanged = (bottom - top) != (oldBottom - oldTop)
            if (widthChanged || heightChanged) {
                post { refreshForSizeChange() }
            }
        }

        configureDragHandleBar()

        val contentColumn = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        contentColumn.addView(
            dragHandleBar,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(22),
            ),
        )
        contentColumn.addView(
            recyclerView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f,
            ),
        )
        addView(
            contentColumn,
            LayoutParams(
                LayoutParams.MATCH_PARENT,
                LayoutParams.MATCH_PARENT,
            ),
        )

        configureResizeGrip()
        addView(
            resizeGrip,
            LayoutParams(dp(36), dp(36), Gravity.BOTTOM or Gravity.END),
        )

        measureTextView.apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            setIncludeFontPadding(false)
            setLineSpacing(0f, LINE_SPACING_MULTIPLIER)
            breakStrategy = simpleBreakStrategy()
            hyphenationFrequency = Layout.HYPHENATION_FREQUENCY_NONE
            gravity = Gravity.CENTER
            setPadding(
                itemHorizontalPadding,
                itemVerticalPadding,
                itemHorizontalPadding,
                itemVerticalPadding,
            )
        }

        updateTypefaces()
        updateBackground()
    }

    fun setLines(newLines: List<LrcLine>) {
        stopAutoScroll()
        lines = newLines
        currentLineIndex = -1
        autoFollow = true
        playbackIsPlaying = false
        nextLineDelayMs = null
        handler.removeCallbacks(autoReturnRunnable)
        fittedFontSizePx = spToPx(maxFontSizeSp)
        recyclerView.visibility = View.INVISIBLE
        adapter.notifyDataSetChanged()
    }

    fun setCurrentLine(
        index: Int,
        isPlaying: Boolean = false,
        nextLineInMs: Long? = null,
    ) {
        val safeIndex = if (index in lines.indices && lines[index].text.isNotBlank()) index else -1
        if (safeIndex == -1) {
            if (currentLineIndex != -1) {
                currentLineIndex = -1
                stopAutoScroll()
            }
            playbackIsPlaying = isPlaying
            nextLineDelayMs = null
            if (recyclerView.visibility != View.INVISIBLE) {
                recyclerView.visibility = View.INVISIBLE
            }
            return
        }
        if (safeIndex != currentLineIndex) {
            val previousIndex = currentLineIndex
            currentLineIndex = safeIndex
            if (recyclerView.visibility != View.VISIBLE) {
                recyclerView.visibility = View.VISIBLE
            }
            if (autoFollow) {
                val newFittedSize = computeFittedFontSizePx()
                val fontChanged = abs(newFittedSize - fittedFontSizePx) > 0.5f
                fittedFontSizePx = newFittedSize
                if (fontChanged) {
                    adapter.notifyDataSetChanged()
                } else {
                    if (previousIndex in lines.indices) adapter.notifyItemChanged(previousIndex + 1)
                    if (safeIndex in lines.indices) adapter.notifyItemChanged(safeIndex + 1)
                }
                if (safeIndex in lines.indices) requestAutoScroll(safeIndex)
            } else {
                if (previousIndex in lines.indices) adapter.notifyItemChanged(previousIndex + 1)
                if (safeIndex in lines.indices) adapter.notifyItemChanged(safeIndex + 1)
            }
        }
        playbackIsPlaying = isPlaying
        nextLineDelayMs = nextLineInMs
        reconsiderAutoScroll()
    }

    fun applyStyle(
        maxFontSizeSp: Float,
        fontFamily: String,
        textColor: Int,
        textAlpha: Float,
        backgroundAlpha: Float,
        borderWidthDp: Float,
        backdropId: String,
        showHandles: Boolean,
    ) {
        val oldFontFamily = this.fontFamily
        val textChanged = this.maxFontSizeSp != maxFontSizeSp ||
            this.fontFamily != fontFamily ||
            this.textColor != textColor ||
            this.textAlpha != textAlpha
        val backgroundChanged = this.backgroundAlpha != backgroundAlpha ||
            this.borderWidthDp != borderWidthDp ||
            this.backdropStyle.id != OverlayGlassStyles.byId(backdropId).id
        val handlesChanged = handlesVisible != showHandles

        this.maxFontSizeSp = maxFontSizeSp.coerceIn(
            OverlaySettings.MIN_FONT_SIZE_SP,
            OverlaySettings.MAX_FONT_SIZE_SP,
        )
        this.fontFamily = if (fontFamily in OverlaySettings.FONT_FAMILIES) {
            fontFamily
        } else {
            OverlaySettings.DEFAULT_FONT_FAMILY
        }
        this.textColor = textColor
        this.textAlpha = textAlpha.coerceIn(
            OverlaySettings.MIN_TEXT_ALPHA,
            OverlaySettings.MAX_TEXT_ALPHA,
        )
        this.backgroundAlpha = backgroundAlpha.coerceIn(
            OverlaySettings.MIN_BACKGROUND_ALPHA,
            OverlaySettings.MAX_BACKGROUND_ALPHA,
        )
        this.borderWidthDp = borderWidthDp.coerceIn(
            OverlaySettings.MIN_BORDER_WIDTH_DP,
            OverlaySettings.MAX_BORDER_WIDTH_DP,
        )
        this.backdropStyle = OverlayGlassStyles.byId(backdropId)

        if (oldFontFamily != this.fontFamily || normalTypeface == Typeface.DEFAULT) {
            updateTypefaces()
        }
        if (backgroundChanged) updateBackground()
        if (handlesChanged) setHandlesVisible(showHandles)
        if (textChanged) {
            applyCurrentTextStyle(centerIfFollowing = true)
        }
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        if (changedView === this && visibility == View.VISIBLE) {
            post {
                if (visibility == View.VISIBLE) {
                    refreshForSizeChange()
                }
            }
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        stopAutoScroll()
        handler.removeCallbacks(autoReturnRunnable)
    }

    private fun configureDragHandleBar() {
        dragHandleBar.setOnTouchListener { _, event ->
            if (!interactive) return@setOnTouchListener false
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    dragStartRawX = event.rawX
                    dragStartRawY = event.rawY
                    gestures.onMoveStart()
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    gestures.onMoveBy(
                        (event.rawX - dragStartRawX).roundToInt(),
                        (event.rawY - dragStartRawY).roundToInt(),
                    )
                    true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    gestures.onMoveEnd()
                    true
                }

                else -> false
            }
        }

        val pill = View(context).also { dragHandlePill = it }
        dragHandleBar.addView(
            pill,
            LayoutParams(dp(36), dp(3), Gravity.CENTER),
        )
        updateDragHandlePill()
    }

    private fun configureResizeGrip() {
        resizeGrip.setOnTouchListener { _, event ->
            if (!interactive) return@setOnTouchListener false
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    resizeStartRawX = event.rawX
                    resizeStartRawY = event.rawY
                    gestures.onResizeStart()
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    gestures.onResizeBy(
                        (event.rawX - resizeStartRawX).roundToInt(),
                        (event.rawY - resizeStartRawY).roundToInt(),
                    )
                    true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    gestures.onResizeEnd()
                    true
                }

                else -> false
            }
        }
    }

    fun setHandlesVisible(visible: Boolean) {
        handlesVisible = visible
        val state = if (visible) View.VISIBLE else View.INVISIBLE
        dragHandleBar.visibility = state
        resizeGrip.visibility = state
    }

    /**
     * Lets the settings screen embed the real overlay as a non-interactive
     * preview. Its list and handles are disabled together, so a vertical
     * swipe over the preview still scrolls the settings page.
     */
    fun setInteractive(enabled: Boolean) {
        interactive = enabled
        recyclerView.isEnabled = enabled
        dragHandleBar.isEnabled = enabled
        resizeGrip.isEnabled = enabled
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        // Returning before child dispatch keeps the embedded settings preview
        // from stealing a vertical drag away from the page's scroll container.
        if (!interactive) return false
        return super.dispatchTouchEvent(ev)
    }

    private fun updateTypefaces() {
        normalTypeface = OverlayFonts.typeface(context, fontFamily, Typeface.NORMAL)
        boldTypeface = Typeface.create(normalTypeface, Typeface.BOLD)
    }

    private fun updateBackground() {
        background = OverlayGlassDrawable(
            style = backdropStyle,
            backgroundAlpha = backgroundAlpha,
            borderWidthDp = borderWidthDp,
            density = resources.displayMetrics.density,
        )
        chromeColor = Color.argb(
            172,
            Color.red(backdropStyle.glowPrimary),
            Color.green(backdropStyle.glowPrimary),
            Color.blue(backdropStyle.glowPrimary),
        )
        updateDragHandlePill()
        resizeGrip.invalidate()
    }

    private fun updateDragHandlePill() {
        val pill = dragHandlePill ?: return
        pill.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(2).toFloat()
            setColor(chromeColor)
        }
    }

    private fun applyCurrentTextStyle(
        centerIfFollowing: Boolean,
        smoothCenter: Boolean = false,
    ) {
        val newFittedSize = computeFittedFontSizePx()
        fittedFontSizePx = newFittedSize
        adapter.notifyDataSetChanged()
        if (centerIfFollowing && autoFollow && currentLineIndex in lines.indices) {
            if (smoothCenter) {
                requestAutoScroll(currentLineIndex)
            } else {
                stopAutoScroll()
                autoScrollTargetIndex = currentLineIndex
                post {
                    if (autoFollow && currentLineIndex in lines.indices) {
                        centerCurrentImmediately()
                    }
                }
            }
        }
    }

    private fun refreshForSizeChange() {
        if (currentLineIndex !in lines.indices) return
        applyCurrentTextStyle(centerIfFollowing = true)
    }

    private fun computeFittedFontSizePx(): Float {
        val maxPx = spToPx(maxFontSizeSp)
        val minPx = spToPx(OverlaySettings.MIN_AUTO_FONT_SIZE_SP)
        val currentText = lines.getOrNull(currentLineIndex)?.text
        if (currentText.isNullOrEmpty()) return maxPx

        val itemWidth = recyclerViewItemWidth()
        val availableHeight = recyclerViewAvailableHeight()
        if (itemWidth <= 0 || availableHeight <= 0) {
            return fittedFontSizePx.takeIf { it > 0f } ?: maxPx
        }

        var low = minPx.roundToInt().coerceAtLeast(1)
        var high = maxPx.roundToInt().coerceAtLeast(low)
        var best = low
        while (low <= high) {
            val middle = (low + high) ushr 1
            val measuredHeight = measureItemHeight(currentText, middle.toFloat(), itemWidth)
            if (measuredHeight <= availableHeight) {
                best = middle
                low = middle + 1
            } else {
                high = middle - 1
            }
        }
        return best.toFloat()
    }

    /**
     * Measures with a real TextView configured exactly like the list items.
     * This is intentionally repeated for each candidate size: StaticLayout's
     * font metrics can differ from TextView's on some OEM font stacks, which
     * previously allowed the last line of a long subtitle to be clipped.
     */
    private fun measureItemHeight(text: String, textSizePx: Float, itemWidth: Int): Int {
        if (itemWidth <= 0) return 0
        measureTextView.setTextSize(TypedValue.COMPLEX_UNIT_PX, textSizePx)
        measureTextView.typeface = boldTypeface
        measureTextView.text = text
        val widthSpec = View.MeasureSpec.makeMeasureSpec(itemWidth, View.MeasureSpec.EXACTLY)
        val heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        measureTextView.measure(widthSpec, heightSpec)
        return measureTextView.measuredHeight
    }

    private fun recyclerViewItemWidth(): Int =
        recyclerView.width - recyclerView.paddingLeft - recyclerView.paddingRight

    private fun recyclerViewAvailableHeight(): Int =
        recyclerView.height - recyclerView.paddingTop - recyclerView.paddingBottom

    private fun centerCurrentImmediately() {
        val index = currentLineIndex
        if (index !in lines.indices || !isShown) return
        if (autoScrollTargetIndex != index) return
        val itemWidth = recyclerViewItemWidth()
        if (itemWidth <= 0) return
        val itemHeight = measureItemHeight(
            lines[index].text,
            fittedFontSizePx,
            itemWidth,
        )
        val contentTop = recyclerView.paddingTop
        val contentHeight = recyclerView.height - recyclerView.paddingTop - recyclerView.paddingBottom
        val topOffset = contentTop + ((contentHeight - itemHeight) / 2).coerceAtLeast(0)
        layoutManager.scrollToPositionWithOffset(index + 1, topOffset)
        autoScrollTargetIndex = index
    }

    private fun requestAutoScroll(index: Int) {
        if (index !in lines.indices) return
        autoScrollTargetIndex = index
        recyclerView.removeCallbacks(startAutoScrollRunnable)
        recyclerView.post(startAutoScrollRunnable)
    }

    private fun startAutoScrollNow(index: Int) {
        if (index !in lines.indices || !isShown) return
        val scroller = object : LinearSmoothScroller(context) {
            override fun calculateDtToFit(
                viewStart: Int,
                viewEnd: Int,
                boxStart: Int,
                boxEnd: Int,
                snapPreference: Int,
            ): Int {
                return (boxStart + (boxEnd - boxStart) / 2) -
                    (viewStart + (viewEnd - viewStart) / 2)
            }

            override fun calculateTimeForDeceleration(dx: Int): Int {
                val distanceDp = abs(dx) / resources.displayMetrics.density
                return (AUTO_SCROLL_BASE_DURATION_MS + distanceDp * 2.0f)
                    .toInt()
                    .coerceIn(AUTO_SCROLL_BASE_DURATION_MS, AUTO_SCROLL_MAX_DURATION_MS)
            }
        }
        scroller.targetPosition = index + 1
        layoutManager.startSmoothScroll(scroller)
    }

    private fun stopAutoScroll(cancelScroll: Boolean = true) {
        recyclerView.removeCallbacks(startAutoScrollRunnable)
        if (cancelScroll) recyclerView.stopScroll()
        autoScrollTargetIndex = RecyclerView.NO_POSITION
    }

    private fun reconsiderAutoScroll() {
        if (!autoFollow) return
        val current = currentLineIndex
        if (current !in lines.indices) return
        if (!playbackIsPlaying) {
            if (autoScrollTargetIndex != RecyclerView.NO_POSITION && autoScrollTargetIndex != current) {
                requestAutoScroll(current)
            }
            return
        }

        val next = current + 1
        val nextExists = next in lines.indices && lines[next].text.isNotEmpty()
        val delay = nextLineDelayMs

        if (autoScrollTargetIndex == next && nextExists) {
            if (delay == null || delay > AUTO_SCROLL_PRE_ROLL_WINDOW_MS + AUTO_SCROLL_PRE_ROLL_HYSTERESIS_MS) {
                requestAutoScroll(current)
            }
            return
        }
        if (autoScrollTargetIndex != current) {
            requestAutoScroll(current)
            return
        }
        if (nextExists && delay != null && delay in 0..AUTO_SCROLL_PRE_ROLL_WINDOW_MS) {
            requestAutoScroll(next)
        }
    }

    private fun currentLineColor(): Int =
        Color.argb(
            (textAlpha * 255f).roundToInt().coerceIn(0, 255),
            Color.red(textColor),
            Color.green(textColor),
            Color.blue(textColor),
        )

    private fun contextLineColor(): Int =
        Color.argb(
            (textAlpha * CONTEXT_ALPHA_FACTOR * 255f).roundToInt().coerceIn(0, 255),
            Color.red(textColor),
            Color.green(textColor),
            Color.blue(textColor),
        )

    /**
     * A short, downward text shadow keeps the softer accent colours readable
     * over bright content showing through a more transparent panel.
     */
    private fun shadowColor(isCurrent: Boolean): Int =
        Color.argb(
            (textAlpha * (if (isCurrent) 0.72f else 0.42f) * 255f).roundToInt().coerceIn(0, 255),
            Color.red(backdropStyle.bottom),
            Color.green(backdropStyle.bottom),
            Color.blue(backdropStyle.bottom),
        )

    private inner class LyricAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        override fun getItemViewType(position: Int): Int =
            if (position == 0 || position == lines.size + 1) TYPE_SPACER else TYPE_LINE

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            if (viewType == TYPE_SPACER) {
                val view = View(parent.context).apply {
                    layoutParams = RecyclerView.LayoutParams(
                        RecyclerView.LayoutParams.MATCH_PARENT,
                        0,
                    )
                }
                return SpacerViewHolder(view)
            }
            val textView = TextView(parent.context).apply {
                layoutParams = RecyclerView.LayoutParams(
                    RecyclerView.LayoutParams.MATCH_PARENT,
                    RecyclerView.LayoutParams.WRAP_CONTENT,
                )
                gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
                setIncludeFontPadding(false)
                setLineSpacing(0f, LINE_SPACING_MULTIPLIER)
                breakStrategy = simpleBreakStrategy()
                hyphenationFrequency = Layout.HYPHENATION_FREQUENCY_NONE
                setTextIsSelectable(false)
                setPadding(itemHorizontalPadding, itemVerticalPadding, itemHorizontalPadding, itemVerticalPadding)
            }
            return LyricViewHolder(textView)
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            if (holder is SpacerViewHolder) {
                val spacerHeight = if (position == 0) {
                    recyclerViewAvailableHeight() / 2
                } else {
                    lastLineSpacerHeight()
                }
                val layoutParams = holder.itemView.layoutParams
                if (layoutParams.height != spacerHeight) {
                    layoutParams.height = spacerHeight
                    holder.itemView.layoutParams = layoutParams
                }
                return
            }
            val lyricHolder = holder as LyricViewHolder
            val lineIndex = position - 1
            val line = lines[lineIndex]
            val isCurrent = lineIndex == currentLineIndex
            val sizePx = fittedFontSizePx.takeIf { it > 0f } ?: spToPx(maxFontSizeSp)
            lyricHolder.textView.text = line.text
            lyricHolder.textView.setTextSize(TypedValue.COMPLEX_UNIT_PX, sizePx)
            lyricHolder.textView.typeface = if (isCurrent) boldTypeface else normalTypeface
            lyricHolder.textView.setTextColor(
                if (isCurrent) currentLineColor() else contextLineColor(),
            )
            lyricHolder.textView.setShadowLayer(
                dp(if (isCurrent) 6 else 4).toFloat(),
                0f,
                dp(1).toFloat(),
                shadowColor(isCurrent),
            )
        }

        override fun getItemCount(): Int = if (lines.isEmpty()) 0 else lines.size + 2
    }

    private class LyricViewHolder(val textView: TextView) : RecyclerView.ViewHolder(textView)

    private class SpacerViewHolder(view: View) : RecyclerView.ViewHolder(view)

    private fun lastLineSpacerHeight(): Int {
        val width = recyclerViewItemWidth()
        val height = recyclerViewAvailableHeight()
        if (width <= 0 || height <= 0 || lines.isEmpty()) return 0
        val lastHeight = measureItemHeight(lines.last().text, fittedFontSizePx, width)
        return (height / 2 - lastHeight / 2).coerceAtLeast(0)
    }

    private inner class ResizeGripView(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        private val path = Path()

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            paint.color = chromeColor
            paint.strokeWidth = dp(2).toFloat()
            val x = width.toFloat() - dp(9)
            val y = height.toFloat() - dp(9)
            val arm = dp(10).toFloat()
            path.reset()
            path.apply {
                moveTo(x - arm, y)
                lineTo(x, y)
                lineTo(x, y - arm)
            }
            canvas.drawPath(path, paint)
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).roundToInt()

    private fun spToPx(value: Float): Float =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            value,
            resources.displayMetrics,
        )

    private fun simpleBreakStrategy(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            LineBreaker.BREAK_STRATEGY_SIMPLE
        } else {
            Layout.BREAK_STRATEGY_SIMPLE
        }

    companion object {
        private const val AUTO_RETURN_DELAY_MS = 3_000L
        private const val AUTO_SCROLL_PRE_ROLL_WINDOW_MS = 360L
        private const val AUTO_SCROLL_PRE_ROLL_HYSTERESIS_MS = 100L
        private const val AUTO_SCROLL_BASE_DURATION_MS = 220
        private const val AUTO_SCROLL_MAX_DURATION_MS = 340
        private const val LINE_SPACING_MULTIPLIER = 1.15f
        private const val CONTEXT_ALPHA_FACTOR = 0.55f
        private const val TYPE_LINE = 0
        private const val TYPE_SPACER = 1

    }
}

/**
 * Dissolves the oldest context lines into the glass instead of cutting them
 * off at the panel edge. The layer is local to the overlay window; it never
 * blurs or modifies the app below.
 */
private class FadingRecyclerView(context: Context) : RecyclerView(context) {
    private val fadePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
    }
    private val fadeHeight = dp(30).toFloat()
    private var topFadeShader: Shader? = null
    private var bottomFadeShader: Shader? = null

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val fade = fadeHeight.coerceAtMost(h / 3f)
        topFadeShader = LinearGradient(
            0f,
            0f,
            0f,
            fade,
            Color.BLACK,
            Color.TRANSPARENT,
            Shader.TileMode.CLAMP,
        )
        bottomFadeShader = LinearGradient(
            0f,
            h - fade,
            0f,
            h.toFloat(),
            Color.TRANSPARENT,
            Color.BLACK,
            Shader.TileMode.CLAMP,
        )
    }

    override fun draw(canvas: Canvas) {
        if (width <= 0 || height <= 0) {
            super.draw(canvas)
            return
        }
        val w = width.toFloat()
        val h = height.toFloat()
        val fade = fadeHeight.coerceAtMost(h / 3f)
        val save = canvas.saveLayer(0f, 0f, w, h, null)
        super.draw(canvas)
        fadePaint.shader = topFadeShader
        canvas.drawRect(0f, 0f, w, fade, fadePaint)
        fadePaint.shader = bottomFadeShader
        canvas.drawRect(0f, h - fade, w, h, fadePaint)
        canvas.restoreToCount(save)
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).roundToInt()
}
