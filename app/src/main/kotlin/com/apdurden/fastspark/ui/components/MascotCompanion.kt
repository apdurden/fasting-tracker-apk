package com.apdurden.fastspark.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.apdurden.fastspark.domain.MascotEvolution
import com.apdurden.fastspark.domain.MascotMood
import com.apdurden.fastspark.ui.theme.GraceFrost
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MascotCompanion(
    evolution: MascotEvolution,
    mood: MascotMood,
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
) {
    val transition = rememberInfiniteTransition(label = "mascot_anim")

    val bobPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "bob",
    )

    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )

    val orbitAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "orbit",
    )

    val blinkCycle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "blink",
    )

    val bodyColor = Color(evolution.bodyHex)
    val coreColor = Color(evolution.coreHex)
    val auraColor = Color(evolution.auraHex)

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val bobAmplitude = when (mood) {
            MascotMood.CELEBRATING -> h * 0.06f
            MascotMood.RESTING -> h * 0.02f
            else -> h * 0.038f
        }
        val cy = h * 0.54f + sin(bobPhase) * bobAmplitude
        val unit = minOf(w, h)

        // Soft glowing aura behind mascot
        val auraRadius = unit * 0.42f * pulse
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    auraColor.copy(alpha = if (mood == MascotMood.RESTING) 0.22f else 0.40f),
                    auraColor.copy(alpha = 0f),
                ),
                center = Offset(cx, cy),
                radius = auraRadius,
            ),
            radius = auraRadius,
            center = Offset(cx, cy),
        )

        // Grace Day protective frost ring
        if (mood == MascotMood.GRACE_SHIELD) {
            drawCircle(
                color = GraceFrost.copy(alpha = 0.45f),
                radius = unit * 0.44f,
                center = Offset(cx, cy),
                style = Stroke(width = unit * 0.035f),
            )
        }

        // Tier-specific back ornaments
        when (evolution) {
            MascotEvolution.SUNBEAM_BUDDY -> drawSunRays(cx, cy, unit, orbitAngle, auraColor)
            MascotEvolution.COSMIC_PHOENIX -> drawPhoenixWings(cx, cy, unit, sin(bobPhase), auraColor, bodyColor)
            else -> Unit
        }

        // Main flame / spark body
        val bodyScale = when (evolution) {
            MascotEvolution.TINY_SPARK -> 0.80f
            MascotEvolution.COZY_FLAME -> 0.92f
            else -> 1.0f
        }
        drawFlameBody(
            cx = cx,
            cy = cy,
            unit = unit * bodyScale,
            bodyColor = bodyColor,
            coreColor = coreColor,
            flicker = sin(bobPhase * 2f) * unit * 0.02f,
        )

        // Tier-specific top / orbiting ornaments
        when (evolution) {
            MascotEvolution.TINY_SPARK -> {
                drawSparkle(
                    center = Offset(cx + unit * 0.24f, cy - unit * 0.26f),
                    radius = unit * 0.065f * pulse,
                    color = coreColor,
                )
            }
            MascotEvolution.COZY_FLAME -> {
                drawSparkle(
                    center = Offset(cx - unit * 0.28f, cy - unit * 0.20f),
                    radius = unit * 0.055f * pulse,
                    color = coreColor,
                )
                drawSparkle(
                    center = Offset(cx + unit * 0.28f, cy - unit * 0.26f),
                    radius = unit * 0.065f * pulse,
                    color = auraColor,
                )
            }
            MascotEvolution.STARLIGHT_GUARDIAN -> {
                drawCrown(cx, cy - unit * 0.34f, unit * 0.16f)
                drawOrbitingStars(cx, cy, unit * 0.41f, orbitAngle, coreColor)
            }
            MascotEvolution.COSMIC_PHOENIX -> {
                drawCrown(cx, cy - unit * 0.35f, unit * 0.17f)
                drawOrbitingStars(cx, cy, unit * 0.44f, orbitAngle, Color(0xFFFFF176))
            }
            MascotEvolution.SUNBEAM_BUDDY -> {
                drawSparkle(
                    center = Offset(cx + unit * 0.32f, cy - unit * 0.30f),
                    radius = unit * 0.07f * pulse,
                    color = Color.White.copy(alpha = 0.9f),
                )
            }
        }

        // Expressive face (eyes, cheeks, smile)
        val isBlinking = blinkCycle > 0.94f && mood != MascotMood.CELEBRATING
        drawMascotFace(
            cx = cx,
            cy = cy + unit * 0.05f * bodyScale,
            unit = unit * bodyScale,
            mood = mood,
            isBlinking = isBlinking,
        )
    }
}

private fun DrawScope.drawFlameBody(
    cx: Float,
    cy: Float,
    unit: Float,
    bodyColor: Color,
    coreColor: Color,
    flicker: Float,
) {
    val topY = cy - unit * 0.39f
    val bottomY = cy + unit * 0.30f
    val halfW = unit * 0.29f

    val outerPath = Path().apply {
        moveTo(cx + flicker, topY)
        cubicTo(
            cx + halfW * 0.72f, cy - unit * 0.16f,
            cx + halfW * 1.18f, cy + unit * 0.05f,
            cx + halfW * 0.90f, cy + unit * 0.20f,
        )
        cubicTo(
            cx + halfW * 0.62f, bottomY + unit * 0.03f,
            cx - halfW * 0.62f, bottomY + unit * 0.03f,
            cx - halfW * 0.90f, cy + unit * 0.20f,
        )
        cubicTo(
            cx - halfW * 1.18f, cy + unit * 0.05f,
            cx - halfW * 0.72f, cy - unit * 0.16f,
            cx + flicker, topY,
        )
        close()
    }

    drawPath(
        path = outerPath,
        brush = Brush.verticalGradient(
            colors = listOf(coreColor, bodyColor),
            startY = topY,
            endY = bottomY,
        ),
    )

    // Warm inner belly glow
    val innerPath = Path().apply {
        val innerTop = cy - unit * 0.16f
        val innerBottom = cy + unit * 0.26f
        val innerW = halfW * 0.64f
        moveTo(cx, innerTop)
        cubicTo(
            cx + innerW, cy,
            cx + innerW, innerBottom,
            cx, innerBottom,
        )
        cubicTo(
            cx - innerW, innerBottom,
            cx - innerW, cy,
            cx, innerTop,
        )
        close()
    }
    drawPath(
        path = innerPath,
        color = coreColor.copy(alpha = 0.68f),
    )
}

private fun DrawScope.drawMascotFace(
    cx: Float,
    cy: Float,
    unit: Float,
    mood: MascotMood,
    isBlinking: Boolean,
) {
    val eyeOffsetX = unit * 0.115f
    val eyeY = cy - unit * 0.01f
    val eyeColor = Color(0xFF2D1B18)

    // Rosy cheeks
    val cheekColor = Color(0xFFFF6E87).copy(alpha = 0.42f)
    drawCircle(
        color = cheekColor,
        radius = unit * 0.055f,
        center = Offset(cx - eyeOffsetX * 1.45f, eyeY + unit * 0.07f),
    )
    drawCircle(
        color = cheekColor,
        radius = unit * 0.055f,
        center = Offset(cx + eyeOffsetX * 1.45f, eyeY + unit * 0.07f),
    )

    // Eyes
    when {
        mood == MascotMood.RESTING || isBlinking -> {
            // Cozy happy closed-arc eyes
            listOf(-eyeOffsetX, eyeOffsetX).forEach { dx ->
                val arc = Path().apply {
                    moveTo(cx + dx - unit * 0.045f, eyeY)
                    quadraticTo(cx + dx, eyeY + unit * 0.04f, cx + dx + unit * 0.045f, eyeY)
                }
                drawPath(
                    path = arc,
                    color = eyeColor,
                    style = Stroke(width = unit * 0.028f, cap = StrokeCap.Round),
                )
            }
        }
        mood == MascotMood.CELEBRATING || mood == MascotMood.FASTING_RADIANT -> {
            // Cheerful upward joyful arcs (^^)
            listOf(-eyeOffsetX, eyeOffsetX).forEach { dx ->
                val arc = Path().apply {
                    moveTo(cx + dx - unit * 0.048f, eyeY + unit * 0.02f)
                    quadraticTo(cx + dx, eyeY - unit * 0.045f, cx + dx + unit * 0.048f, eyeY + unit * 0.02f)
                }
                drawPath(
                    path = arc,
                    color = eyeColor,
                    style = Stroke(width = unit * 0.032f, cap = StrokeCap.Round),
                )
            }
        }
        else -> {
            // Bright expressive round eyes with tiny white highlight
            val eyeRadius = unit * 0.044f
            listOf(-eyeOffsetX, eyeOffsetX).forEach { dx ->
                drawCircle(
                    color = eyeColor,
                    radius = eyeRadius,
                    center = Offset(cx + dx, eyeY),
                )
                drawCircle(
                    color = Color.White,
                    radius = eyeRadius * 0.36f,
                    center = Offset(cx + dx - eyeRadius * 0.28f, eyeY - eyeRadius * 0.28f),
                )
            }
        }
    }

    // Smile
    val smileY = eyeY + unit * 0.075f
    val smileW = if (mood == MascotMood.CELEBRATING) unit * 0.085f else unit * 0.062f
    val smileDepth = if (mood == MascotMood.CELEBRATING) unit * 0.07f else unit * 0.042f
    val smilePath = Path().apply {
        moveTo(cx - smileW, smileY)
        quadraticTo(cx, smileY + smileDepth, cx + smileW, smileY)
    }
    drawPath(
        path = smilePath,
        color = eyeColor,
        style = Stroke(width = unit * 0.028f, cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawSunRays(
    cx: Float,
    cy: Float,
    unit: Float,
    angle: Float,
    rayColor: Color,
) {
    rotate(degrees = angle, pivot = Offset(cx, cy)) {
        val count = 10
        val inner = unit * 0.34f
        val outer = unit * 0.44f
        for (i in 0 until count) {
            val rad = (i * 2.0 * PI / count).toFloat()
            val start = Offset(cx + cos(rad) * inner, cy + sin(rad) * inner)
            val end = Offset(cx + cos(rad) * outer, cy + sin(rad) * outer)
            drawLine(
                color = rayColor.copy(alpha = 0.72f),
                start = start,
                end = end,
                strokeWidth = unit * 0.038f,
                cap = StrokeCap.Round,
            )
        }
    }
}

private fun DrawScope.drawPhoenixWings(
    cx: Float,
    cy: Float,
    unit: Float,
    flap: Float,
    wingOuter: Color,
    wingInner: Color,
) {
    val flapLift = flap * unit * 0.045f
    listOf(-1f, 1f).forEach { dir ->
        val wingPath = Path().apply {
            moveTo(cx + dir * unit * 0.18f, cy + unit * 0.04f)
            cubicTo(
                cx + dir * unit * 0.36f, cy - unit * 0.14f - flapLift,
                cx + dir * unit * 0.48f, cy - unit * 0.08f - flapLift,
                cx + dir * unit * 0.45f, cy + unit * 0.10f - flapLift * 0.5f,
            )
            cubicTo(
                cx + dir * unit * 0.40f, cy + unit * 0.22f,
                cx + dir * unit * 0.26f, cy + unit * 0.22f,
                cx + dir * unit * 0.18f, cy + unit * 0.16f,
            )
            close()
        }
        drawPath(
            path = wingPath,
            brush = Brush.linearGradient(
                colors = listOf(wingInner, wingOuter),
                start = Offset(cx, cy),
                end = Offset(cx + dir * unit * 0.48f, cy),
            ),
        )
    }
}

private fun DrawScope.drawCrown(cx: Float, baseY: Float, crownWidth: Float) {
    val crownH = crownWidth * 0.72f
    val path = Path().apply {
        moveTo(cx - crownWidth * 0.55f, baseY)
        lineTo(cx - crownWidth * 0.65f, baseY - crownH * 0.85f)
        lineTo(cx - crownWidth * 0.22f, baseY - crownH * 0.38f)
        lineTo(cx, baseY - crownH)
        lineTo(cx + crownWidth * 0.22f, baseY - crownH * 0.38f)
        lineTo(cx + crownWidth * 0.65f, baseY - crownH * 0.85f)
        lineTo(cx + crownWidth * 0.55f, baseY)
        close()
    }
    drawPath(path = path, color = Color(0xFFFFD54F))
    drawPath(
        path = path,
        color = Color(0xFFFFA000),
        style = Stroke(width = crownWidth * 0.10f, join = StrokeJoin.Round),
    )
}

private fun DrawScope.drawOrbitingStars(
    cx: Float,
    cy: Float,
    radius: Float,
    angleDeg: Float,
    color: Color,
) {
    for (i in 0 until 3) {
        val rad = ((angleDeg + i * 120f) * PI / 180.0).toFloat()
        val x = cx + cos(rad) * radius
        val y = cy + sin(rad) * radius * 0.88f
        drawSparkle(Offset(x, y), radius * 0.14f, color)
    }
}

private fun DrawScope.drawSparkle(center: Offset, radius: Float, color: Color) {
    val inner = radius * 0.32f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path = path, color = color)
}
