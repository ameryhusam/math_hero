package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Lightweight, vector-drawn Math Hero mascot.
 *
 * It intentionally uses Compose drawing primitives instead of a large bitmap:
 * this keeps the mascot crisp at different densities and inexpensive on
 * entry-level Android phones and tablets.
 */
@Composable
fun MathHeroMascot(
    modifier: Modifier = Modifier,
    size: Dp = 68.dp,
) {
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "شخصية بطل الرياضيات" },
    ) {
        val w = this.size.width
        val h = this.size.height
        val centerX = w * 0.5f

        // Soft badge behind the character.
        drawCircle(
            color = Color(0xFFFFD66B).copy(alpha = 0.22f),
            radius = w * 0.48f,
            center = Offset(centerX, h * 0.5f),
        )

        // Hero cape.
        val cape = Path().apply {
            moveTo(w * 0.22f, h * 0.49f)
            cubicTo(w * 0.05f, h * 0.58f, w * 0.13f, h * 0.88f, w * 0.34f, h * 0.84f)
            lineTo(w * 0.68f, h * 0.84f)
            cubicTo(w * 0.91f, h * 0.88f, w * 0.95f, h * 0.59f, w * 0.76f, h * 0.49f)
            close()
        }
        drawPath(cape, color = Color(0xFFEF5350))

        // Body and suit.
        drawRoundRect(
            color = Color(0xFF2563EB),
            topLeft = Offset(w * 0.25f, h * 0.48f),
            size = Size(w * 0.5f, h * 0.4f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.16f),
        )
        drawCircle(
            color = Color(0xFFFFD166),
            radius = w * 0.105f,
            center = Offset(centerX, h * 0.66f),
        )
        drawPath(
            path = Path().apply {
                moveTo(centerX, h * 0.59f)
                lineTo(w * 0.46f, h * 0.69f)
                lineTo(centerX, h * 0.75f)
                lineTo(w * 0.54f, h * 0.69f)
                close()
            },
            color = Color(0xFF1E40AF),
        )

        // Head.
        drawCircle(
            color = Color(0xFFFFD7B5),
            radius = w * 0.285f,
            center = Offset(centerX, h * 0.34f),
        )
        // Hair.
        val hair = Path().apply {
            moveTo(w * 0.22f, h * 0.31f)
            cubicTo(w * 0.2f, h * 0.06f, w * 0.77f, h * 0.04f, w * 0.79f, h * 0.31f)
            cubicTo(w * 0.68f, h * 0.22f, w * 0.58f, h * 0.25f, w * 0.49f, h * 0.2f)
            cubicTo(w * 0.4f, h * 0.29f, w * 0.31f, h * 0.28f, w * 0.22f, h * 0.31f)
            close()
        }
        drawPath(hair, color = Color(0xFF263238))

        // Eyes and friendly smile.
        drawCircle(Color(0xFF263238), w * 0.025f, Offset(w * 0.4f, h * 0.37f))
        drawCircle(Color(0xFF263238), w * 0.025f, Offset(w * 0.6f, h * 0.37f))
        val smile = Path().apply {
            moveTo(w * 0.41f, h * 0.45f)
            cubicTo(w * 0.46f, h * 0.51f, w * 0.55f, h * 0.51f, w * 0.6f, h * 0.45f)
        }
        drawPath(
            path = smile,
            color = Color(0xFF9A3412),
            style = Stroke(width = w * 0.018f),
        )

        // Small gold star on the cape.
        val starCenter = Offset(w * 0.82f, h * 0.18f)
        drawCircle(Color(0xFFFFD166), radius = w * 0.09f, center = starCenter)
        drawCircle(Color.White, radius = w * 0.035f, center = starCenter)
    }
}
