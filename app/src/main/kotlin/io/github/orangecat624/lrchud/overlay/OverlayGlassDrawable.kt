// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.overlay

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * A quiet frosted-glass panel drawn entirely by the overlay window.
 *
 * Android's system window blur was ruled out on the target device: applying
 * it to a small `TYPE_APPLICATION_OVERLAY` blurs the whole app underneath.
 * This drawable therefore builds the frosted feeling from the things that
 * stay local to the panel: a dark translucent three-stop gradient, two soft
 * light blooms, a restrained top sheen, fine grain and a luminous inner rim.
 * No real under-window pixels are sampled or blurred.
 */
class OverlayGlassDrawable(
    private val style: OverlayGlassStyle,
    private val backgroundAlpha: Float,
    borderWidthDp: Float,
    private val density: Float,
) : Drawable() {
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val grainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = grainShader
    }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
    }
    private val boundsRect = RectF()
    private val clipPath = Path()
    private val borderWidthPx = (borderWidthDp * density).coerceAtLeast(0f)
    private val cornerRadiusPx = CORNER_RADIUS_DP * density
    private val rimTop = withAlpha(
        blendRgb(style.glowPrimary, Color.WHITE, 0.42f),
        (255 * 0.56f).roundToInt(),
    )
    private val rimBottom = withAlpha(style.glowSecondary, (255 * 0.12f).roundToInt())
    private var drawableAlpha = 255
    private var colorFilter: ColorFilter? = null

    override fun draw(canvas: Canvas) {
        if (bounds.isEmpty) return
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        val left = bounds.left.toFloat()
        val top = bounds.top.toFloat()
        val right = bounds.right.toFloat()
        val bottom = bounds.bottom.toFloat()
        val alpha = (backgroundAlpha * drawableAlpha / 255f * 255f).roundToInt().coerceIn(0, 255)
        boundsRect.set(left, top, right, bottom)

        clipPath.reset()
        clipPath.addRoundRect(boundsRect, cornerRadiusPx, cornerRadiusPx, Path.Direction.CW)
        val save = canvas.save()
        canvas.clipPath(clipPath)

        // The ground: three low-saturation ink tones with translucency.
        fillPaint.colorFilter = colorFilter
        fillPaint.shader = LinearGradient(
            left,
            top,
            left,
            bottom,
            intArrayOf(
                withAlpha(style.top, (alpha * 0.97f).roundToInt()),
                withAlpha(style.middle, alpha),
                withAlpha(style.bottom, alpha),
            ),
            floatArrayOf(0f, 0.56f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(left, top, right, bottom, fillPaint)

        // Frosted light caught at opposite corners, never enough to compete
        // with the words in the middle.
        glowPaint.colorFilter = colorFilter
        glowPaint.shader = RadialGradient(
            left + w * 0.17f,
            top + h * 0.04f,
            max(1f, max(w * 0.72f, h * 0.95f)),
            withAlpha(style.glowPrimary, (alpha * 0.28f).roundToInt()),
            Color.TRANSPARENT,
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(left, top, right, bottom, glowPaint)
        glowPaint.shader = RadialGradient(
            right - w * 0.06f,
            bottom - h * 0.02f,
            max(1f, max(w * 0.58f, h * 0.78f)),
            withAlpha(style.glowSecondary, (alpha * 0.18f).roundToInt()),
            Color.TRANSPARENT,
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(left, top, right, bottom, glowPaint)

        // The words stay in the calm centre of the glass: a soft dark veil
        // there hides sharp text showing through while the edges stay airy.
        glowPaint.shader = RadialGradient(
            left + w * 0.5f,
            top + h * 0.5f,
            max(1f, max(w * 0.68f, h * 0.85f)),
            withAlpha(style.bottom, (alpha * 0.56f).roundToInt()),
            Color.TRANSPARENT,
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(left, top, right, bottom, glowPaint)

        // A breath of reflected light along the top edge.
        sheenPaint.colorFilter = colorFilter
        sheenPaint.shader = LinearGradient(
            left,
            top,
            left,
            top + h * 0.40f,
            Color.argb((alpha * 0.10f).roundToInt(), 255, 246, 235),
            Color.TRANSPARENT,
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(left, top, right, top + h * 0.40f, sheenPaint)

        // Fine, deterministic grain breaks up banding and reads as etched
        // glass instead of a flat translucent rectangle.
        grainPaint.colorFilter = colorFilter
        grainPaint.alpha = (drawableAlpha / 255f * 235f).roundToInt().coerceIn(0, 255)
        canvas.drawRect(left, top, right, bottom, grainPaint)
        canvas.restoreToCount(save)

        if (borderWidthPx > 0f) {
            val inset = borderWidthPx / 2f
            boundsRect.inset(inset, inset)
            borderPaint.strokeWidth = borderWidthPx
            borderPaint.shader = LinearGradient(
                left,
                top,
                left,
                bottom,
                intArrayOf(rimTop, rimBottom),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP,
            )
            borderPaint.colorFilter = colorFilter
            val r = (cornerRadiusPx - inset).coerceAtLeast(0f)
            canvas.drawRoundRect(boundsRect, r, r, borderPaint)
        }
    }

    override fun setAlpha(alpha: Int) {
        val safeAlpha = alpha.coerceIn(0, 255)
        if (drawableAlpha != safeAlpha) {
            drawableAlpha = safeAlpha
            invalidateSelf()
        }
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        this.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    private companion object {
        const val CORNER_RADIUS_DP = 26f

        val grainShader: BitmapShader by lazy {
            val size = 96
            val pixels = IntArray(size * size)
            val random = Random(624)
            for (i in pixels.indices) {
                val alpha = random.nextInt(0, 19)
                pixels[i] = if (random.nextBoolean()) {
                    Color.argb(alpha, 255, 255, 255)
                } else {
                    Color.argb(alpha, 0, 0, 0)
                }
            }
            val bitmap = Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
            BitmapShader(bitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        }

        fun withAlpha(color: Int, alpha: Int): Int =
            (color and 0x00FFFFFF) or (alpha.coerceIn(0, 255) shl 24)

        fun blendRgb(from: Int, to: Int, fraction: Float): Int {
            val f = fraction.coerceIn(0f, 1f)
            fun channel(shift: Int): Int {
                val fromChannel = (from ushr shift) and 0xFF
                val toChannel = (to ushr shift) and 0xFF
                return (fromChannel + (toChannel - fromChannel) * f).roundToInt().coerceIn(0, 255)
            }
            return Color.rgb(channel(16), channel(8), channel(0))
        }
    }
}
