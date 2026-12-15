// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.overlay

/**
 * Keeps the overlay position inside the usable screen area.
 *
 * x is the horizontal offset from the screen center (Gravity.CENTER_HORIZONTAL),
 * y is the offset from the top edge.
 */
object OverlayGeometry {
    fun clampedPosition(
        x: Int,
        y: Int,
        displayWidth: Int,
        displayHeight: Int,
        overlayWidth: Int,
        overlayHeight: Int,
    ): Pair<Int, Int> {
        val safeWidth = displayWidth.coerceAtLeast(1)
        val safeHeight = displayHeight.coerceAtLeast(1)
        val maxAbsX = ((safeWidth - overlayWidth) / 2).coerceAtLeast(0)
        val maxY = (safeHeight - overlayHeight).coerceAtLeast(0)
        return x.coerceIn(-maxAbsX, maxAbsX) to y.coerceIn(0, maxY)
    }

    fun scaledAndClampedPosition(
        x: Int,
        y: Int,
        oldWidth: Int,
        oldHeight: Int,
        newWidth: Int,
        newHeight: Int,
        overlayWidth: Int,
        overlayHeight: Int,
    ): Pair<Int, Int> {
        val scaledX = if (oldWidth > 0) {
            (x.toLong() * newWidth / oldWidth).toInt()
        } else {
            x
        }
        val scaledY = if (oldHeight > 0) {
            (y.toLong() * newHeight / oldHeight).toInt()
        } else {
            y
        }
        return clampedPosition(
            x = scaledX,
            y = scaledY,
            displayWidth = newWidth,
            displayHeight = newHeight,
            overlayWidth = overlayWidth,
            overlayHeight = overlayHeight,
        )
    }
}
