package com.apdurden.fastspark.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiPiece(
    val originXFraction: Float,
    val velocityX: Float,
    val velocityY: Float,
    val gravity: Float,
    val sizeDp: Float,
    val spinSpeed: Float,
    val initialRotation: Float,
    val wobblePhase: Float,
    val color: Color,
    val isCircle: Boolean,
)

@Composable
fun ConfettiOverlay(
    triggerKey: Any?,
    modifier: Modifier = Modifier,
) {
    if (triggerKey == null) return

    val progress = remember(triggerKey) { Animatable(0f) }
    val pieces = remember(triggerKey) {
        val palette = listOf(
            Color(0xFFFF6B4A),
            Color(0xFFFFC107),
            Color(0xFF00C49A),
            Color(0xFF7C4DFF),
            Color(0xFFFF4081),
            Color(0xFF29B6F6),
        )
        val rng = Random(triggerKey.hashCode())
        List(78) {
            val angle = rng.nextFloat() * PI.toFloat() * 0.9f + PI.toFloat() * 0.05f
            val speed = 0.28f + rng.nextFloat() * 0.65f
            ConfettiPiece(
                originXFraction = 0.15f + rng.nextFloat() * 0.70f,
                velocityX = cos(angle) * speed * (if (rng.nextBoolean()) 1f else -1f) * 0.55f,
                velocityY = -0.35f - rng.nextFloat() * 0.55f,
                gravity = 1.15f + rng.nextFloat() * 0.55f,
                sizeDp = 6f + rng.nextFloat() * 7f,
                spinSpeed = 240f + rng.nextFloat() * 480f * (if (rng.nextBoolean()) 1f else -1f),
                initialRotation = rng.nextFloat() * 360f,
                wobblePhase = rng.nextFloat() * 6.28f,
                color = palette[rng.nextInt(palette.size)],
                isCircle = rng.nextFloat() < 0.35f,
            )
        }
    }

    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 3200, easing = LinearEasing),
        )
    }

    val t = progress.value
    if (t >= 1f) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val fadeAlpha = if (t > 0.72f) ((1f - t) / 0.28f).coerceIn(0f, 1f) else 1f
        val timeSec = t * 2.4f

        pieces.forEach { piece ->
            val x = w * piece.originXFraction +
                piece.velocityX * w * timeSec +
                sin(timeSec * 5f + piece.wobblePhase) * 16f
            val y = h * 0.28f +
                piece.velocityY * h * timeSec +
                0.5f * piece.gravity * h * timeSec * timeSec

            if (y in -40f..(h + 40f)) {
                val px = piece.sizeDp * density
                val color = piece.color.copy(alpha = fadeAlpha)
                if (piece.isCircle) {
                    drawCircle(
                        color = color,
                        radius = px * 0.45f,
                        center = Offset(x, y),
                    )
                } else {
                    rotate(
                        degrees = piece.initialRotation + piece.spinSpeed * timeSec,
                        pivot = Offset(x, y),
                    ) {
                        drawRect(
                            color = color,
                            topLeft = Offset(x - px * 0.5f, y - px * 0.28f),
                            size = Size(px, px * 0.56f),
                        )
                    }
                }
            }
        }
    }
}
