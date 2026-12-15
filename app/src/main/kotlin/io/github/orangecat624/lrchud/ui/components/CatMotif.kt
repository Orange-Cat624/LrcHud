// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path

/**
 * A small cat-shaped speech bubble used as an in-app decorative motif.
 *
 * The launcher icon is intentionally handled separately.
 */
@Composable
fun CatMotif(
    modifier: Modifier = Modifier,
    faceColor: Color = MaterialTheme.colorScheme.primaryContainer,
    earColor: Color = MaterialTheme.colorScheme.secondary,
    detailColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val leftEar = Path().apply {
            moveTo(w * 0.16f, h * 0.34f)
            lineTo(w * 0.22f, h * 0.05f)
            lineTo(w * 0.45f, h * 0.27f)
            close()
        }
        val rightEar = Path().apply {
            moveTo(w * 0.84f, h * 0.34f)
            lineTo(w * 0.78f, h * 0.05f)
            lineTo(w * 0.55f, h * 0.27f)
            close()
        }
        drawPath(leftEar, earColor)
        drawPath(rightEar, earColor)

        val faceTop = h * 0.25f
        val faceHeight = h * 0.69f
        drawRoundRect(
            color = faceColor,
            topLeft = Offset(w * 0.10f, faceTop),
            size = Size(w * 0.80f, faceHeight),
            cornerRadius = CornerRadius(w * 0.24f, h * 0.24f),
        )

        val eyeRadius = w * 0.033f
        drawCircle(
            color = detailColor,
            radius = eyeRadius,
            center = Offset(w * 0.36f, h * 0.47f),
        )
        drawCircle(
            color = detailColor,
            radius = eyeRadius,
            center = Offset(w * 0.64f, h * 0.47f),
        )

        val nose = Path().apply {
            moveTo(w * 0.465f, h * 0.55f)
            lineTo(w * 0.535f, h * 0.55f)
            lineTo(w * 0.50f, h * 0.595f)
            close()
        }
        drawPath(nose, earColor)

        val lineHeight = h * 0.055f
        drawRoundRect(
            color = detailColor.copy(alpha = 0.85f),
            topLeft = Offset(w * 0.29f, h * 0.69f),
            size = Size(w * 0.42f, lineHeight),
            cornerRadius = CornerRadius(lineHeight / 2f, lineHeight / 2f),
        )
        drawRoundRect(
            color = detailColor.copy(alpha = 0.55f),
            topLeft = Offset(w * 0.36f, h * 0.79f),
            size = Size(w * 0.28f, lineHeight),
            cornerRadius = CornerRadius(lineHeight / 2f, lineHeight / 2f),
        )
    }
}
