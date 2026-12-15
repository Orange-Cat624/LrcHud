// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.overlay

import org.junit.Assert.assertEquals
import org.junit.Test

class OverlayGeometryTest {

    @Test
    fun clampsHorizontalPositionInsideDisplay() {
        val (x, _) = OverlayGeometry.clampedPosition(
            x = 5000,
            y = 500,
            displayWidth = 1260,
            displayHeight = 2800,
            overlayWidth = 500,
            overlayHeight = 200,
        )

        assertEquals(380, x)
    }

    @Test
    fun clampsVerticalPositionInsideDisplay() {
        val (_, y) = OverlayGeometry.clampedPosition(
            x = 0,
            y = 9999,
            displayWidth = 1260,
            displayHeight = 2800,
            overlayWidth = 500,
            overlayHeight = 200,
        )

        assertEquals(2600, y)
    }

    @Test
    fun verticalPositionCannotGoAboveTopEdge() {
        val (_, y) = OverlayGeometry.clampedPosition(
            x = 0,
            y = -300,
            displayWidth = 1260,
            displayHeight = 2800,
            overlayWidth = 500,
            overlayHeight = 200,
        )

        assertEquals(0, y)
    }

    @Test
    fun landscapeRotationKeepsRelativePosition() {
        val (x, y) = OverlayGeometry.scaledAndClampedPosition(
            x = -210,
            y = 1102,
            oldWidth = 1260,
            oldHeight = 2800,
            newWidth = 2800,
            newHeight = 1260,
            overlayWidth = 500,
            overlayHeight = 200,
        )

        assertEquals(-466, x)
        assertEquals(495, y)
    }

    @Test
    fun rotationClampsBottomPositionToNewScreen() {
        val (_, y) = OverlayGeometry.scaledAndClampedPosition(
            x = 0,
            y = 2700,
            oldWidth = 1260,
            oldHeight = 2800,
            newWidth = 2800,
            newHeight = 1260,
            overlayWidth = 500,
            overlayHeight = 200,
        )

        assertEquals(1060, y)
    }

    @Test
    fun zeroOldSizeDoesNotDivideByZero() {
        val (x, y) = OverlayGeometry.scaledAndClampedPosition(
            x = 100,
            y = 200,
            oldWidth = 0,
            oldHeight = 0,
            newWidth = 1260,
            newHeight = 2800,
            overlayWidth = 500,
            overlayHeight = 200,
        )

        assertEquals(100, x)
        assertEquals(200, y)
    }
}
