package com.apdurden.fastspark.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.apdurden.fastspark.domain.FastingStage
import com.apdurden.fastspark.ui.util.TimeFormatters
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun FastingRingTimer(
    isFasting: Boolean,
    progressFraction: Float,
    elapsedMillis: Long,
    remainingMillis: Long,
    overtimeMillis: Long,
    targetDurationMinutes: Int,
    planLabel: String,
    currentStage: FastingStage,
    isGoalReached: Boolean,
    showRemaining: Boolean,
    onToggleDisplayMode: () -> Unit,
    modifier: Modifier = Modifier,
    ringSize: Dp = 264.dp,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = if (isFasting) progressFraction.coerceIn(0f, 1f) else 0f,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "ring_progress",
    )

    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val stageColor = Color(currentStage.accentHex)
    val surfaceColor = MaterialTheme.colorScheme.surface

    val arcColors = remember(primaryColor, secondaryColor, stageColor, isGoalReached) {
        if (isGoalReached) {
            listOf(secondaryColor, Color(0xFF00B894), primaryColor, secondaryColor)
        } else {
            listOf(primaryColor, stageColor, secondaryColor, primaryColor)
        }
    }

    val displayedClock = when {
        !isFasting -> TimeFormatters.formatClockHms(targetDurationMinutes * 60_000L)
        showRemaining && !isGoalReached -> TimeFormatters.formatClockHms(remainingMillis)
        else -> TimeFormatters.formatClockHms(elapsedMillis)
    }

    val modeCaption = when {
        !isFasting -> "$planLabel TARGET"
        isGoalReached -> "GOAL REACHED!"
        showRemaining -> "REMAINING · TAP TO FLIP"
        else -> "ELAPSED · TAP TO FLIP"
    }

    Box(
        modifier = modifier
            .size(ringSize)
            .clip(CircleShape)
            .clickable(
                enabled = isFasting,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggleDisplayMode,
            )
            .semantics {
                contentDescription = "$modeCaption $displayedClock"
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(ringSize)) {
            val strokePx = 18.dp.toPx()
            val inset = strokePx / 2f + 6.dp.toPx()
            val diameter = size.minDimension - inset * 2f
            val topLeft = Offset(inset, inset)
            val arcSize = Size(diameter, diameter)
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = diameter / 2f

            // Background track ring
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )

            // Active progress sweep
            if (isFasting) {
                val sweep = (animatedProgress * 360f).coerceAtLeast(3f)
                rotate(degrees = -90f, pivot = center) {
                    drawArc(
                        brush = Brush.sweepGradient(colors = arcColors, center = center),
                        startAngle = 0f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round),
                    )
                }

                // Glowing leading orb
                val headAngleRad = ((-90f + sweep) * PI / 180.0).toFloat()
                val headOffset = Offset(
                    x = center.x + cos(headAngleRad) * radius,
                    y = center.y + sin(headAngleRad) * radius,
                )
                drawCircle(
                    color = stageColor.copy(alpha = 0.28f),
                    radius = strokePx * 0.85f,
                    center = headOffset,
                )
                drawCircle(
                    color = surfaceColor,
                    radius = strokePx * 0.34f,
                    center = headOffset,
                )
            }

            // Stage milestone dots along the ring
            val targetHours = (targetDurationMinutes / 60f).coerceAtLeast(1f)
            FastingStage.entries
                .filter { it.startHour > 0 && it.startHour < targetHours }
                .forEach { stage ->
                    val fraction = (stage.startHour / targetHours).coerceIn(0f, 1f)
                    val angleRad = ((-90f + fraction * 360f) * PI / 180.0).toFloat()
                    val dotOffset = Offset(
                        x = center.x + cos(angleRad) * radius,
                        y = center.y + sin(angleRad) * radius,
                    )
                    val passed = isFasting && animatedProgress >= fraction
                    drawCircle(
                        color = if (passed) surfaceColor else Color(stage.accentHex).copy(alpha = 0.65f),
                        radius = if (passed) 3.5.dp.toPx() else 3.dp.toPx(),
                        center = dotOffset,
                    )
                }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 24.dp),
        ) {
            Text(
                text = modeCaption,
                style = MaterialTheme.typography.labelSmall,
                color = if (isGoalReached) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = displayedClock,
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(8.dp))

            when {
                !isFasting -> {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = "Ready to glow",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                }
                isGoalReached -> {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(50),
                    ) {
                        val overtimeText = TimeFormatters.formatHoursMinutesCompact(overtimeMillis)
                        Text(
                            text = if (overtimeMillis >= 60_000L) "100% · +$overtimeText bonus" else "100% complete!",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                }
                else -> {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50),
                    ) {
                        val percent = (animatedProgress * 100f).roundToInt().coerceIn(0, 100)
                        Text(
                            text = "$percent% of $planLabel",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}
