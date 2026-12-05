package com.apdurden.fastspark.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apdurden.fastspark.domain.ActiveFast
import com.apdurden.fastspark.domain.FastingPlans
import com.apdurden.fastspark.domain.FastingStage
import com.apdurden.fastspark.domain.MascotEvolution
import com.apdurden.fastspark.domain.MascotMood
import com.apdurden.fastspark.ui.FastSparkUiState
import com.apdurden.fastspark.ui.components.FastingRingTimer
import com.apdurden.fastspark.ui.components.MascotCompanion
import com.apdurden.fastspark.ui.theme.FastSparkTheme
import com.apdurden.fastspark.ui.theme.GraceFrost
import com.apdurden.fastspark.ui.util.TimeFormatters

@Composable
fun TimerScreen(
    uiState: FastSparkUiState,
    onSelectPlan: (String) -> Unit,
    onOpenCustomPicker: (isActiveGoal: Boolean) -> Unit,
    onStartFastNow: () -> Unit,
    onOpenStartEarlier: () -> Unit,
    onOpenEditStartTime: () -> Unit,
    onRequestFinishFast: () -> Unit,
    onToggleTimerDisplay: () -> Unit,
    onOpenStagesSheet: () -> Unit,
    onOpenGraceDaySheet: () -> Unit,
    onOpenSettingsSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val active = uiState.activeFast
    val isFasting = active != null

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Top Header: Brand + Streak/Freeze Pill + Settings
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "FastSpark",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Lv.${uiState.levelProgress.level} · ${uiState.levelProgress.title}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (uiState.streakSummary.isTodayFrozen) {
                        GraceFrost.copy(alpha = 0.16f)
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onOpenGraceDaySheet),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = "Streak",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "${uiState.streakSummary.currentStreakDays}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        if (uiState.availableFreezes > 0 || uiState.streakSummary.isTodayFrozen) {
                            Spacer(modifier = Modifier.width(2.dp))
                            Icon(
                                imageVector = Icons.Rounded.AcUnit,
                                contentDescription = "Streak Freezes",
                                tint = GraceFrost,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = "${uiState.availableFreezes}",
                                style = MaterialTheme.typography.labelMedium,
                                color = GraceFrost,
                            )
                        }
                    }
                }

                IconButton(onClick = onOpenSettingsSheet) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Companion Mascot & Live Stage Banner
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .clickable(onClick = onOpenStagesSheet),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MascotCompanion(
                    evolution = uiState.mascotEvolution,
                    mood = uiState.mascotMood,
                    size = 76.dp,
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val badgeColor = if (isFasting) {
                            Color(uiState.currentStage.accentHex)
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(badgeColor),
                        )
                        Text(
                            text = if (isFasting) {
                                uiState.currentStage.title
                            } else {
                                uiState.mascotEvolution.displayName
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    Text(
                        text = uiState.encouragingMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "View fasting stages",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Hero Timer Card
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                FastingRingTimer(
                    isFasting = isFasting,
                    progressFraction = uiState.progressFraction,
                    elapsedMillis = uiState.elapsedMillis,
                    remainingMillis = uiState.remainingMillis,
                    overtimeMillis = uiState.overtimeMillis,
                    targetDurationMinutes = active?.targetDurationMinutes ?: uiState.selectedPlan.durationMinutes,
                    planLabel = active?.planLabel ?: uiState.selectedPlan.label,
                    currentStage = uiState.currentStage,
                    isGoalReached = uiState.isGoalReached,
                    showRemaining = uiState.showRemainingTimer,
                    onToggleDisplayMode = onToggleTimerDisplay,
                )

                if (active != null) {
                    // Retroactive Start Time & Goal adjustment chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        EditableTimeCard(
                            label = "STARTED",
                            value = TimeFormatters.formatRelativeDateTime(active.startEpochMillis, uiState.nowEpochMillis),
                            onClick = onOpenEditStartTime,
                            modifier = Modifier.weight(1f),
                        )
                        EditableTimeCard(
                            label = "GOAL",
                            value = TimeFormatters.formatRelativeDateTime(active.targetEndEpochMillis, uiState.nowEpochMillis),
                            onClick = { onOpenCustomPicker(true) },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Next stage mini progress strip
                    uiState.nextStage?.let { upcoming ->
                        val untilMillis = uiState.millisUntilNextStage ?: 0L
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .clickable(onClick = onOpenStagesSheet)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.Bolt,
                                        contentDescription = null,
                                        tint = Color(upcoming.accentHex),
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "Next: ${upcoming.title}",
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                                Text(
                                    text = "in ${TimeFormatters.formatHoursMinutesCompact(untilMillis)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            LinearProgressIndicator(
                                progress = { uiState.stageProgress },
                                color = Color(upcoming.accentHex),
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50)),
                            )
                        }
                    }

                    // End / Complete Fast button
                    Button(
                        onClick = onRequestFinishFast,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = if (uiState.isGoalReached) {
                            ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary,
                            )
                        } else {
                            ButtonDefaults.buttonColors()
                        },
                    ) {
                        Icon(
                            imageVector = if (uiState.isGoalReached) Icons.Rounded.CheckCircle else Icons.Rounded.Stop,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (uiState.isGoalReached) "Finish & Celebrate!" else "End Fast",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                } else {
                    // Idle State: Plan Presets + Custom Picker + Start Now / Start Earlier
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Choose fasting length",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = uiState.selectedPlan.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FastingPlans.presets.forEach { preset ->
                                val selected = uiState.selectedPlan.id == preset.id
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectPlan(preset.id) },
                                    label = {
                                        Text(
                                            text = preset.label,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    ),
                                )
                            }

                            val customSelected = uiState.selectedPlan.isCustom
                            FilterChip(
                                selected = customSelected,
                                onClick = { onOpenCustomPicker(false) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.Tune,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                label = {
                                    Text(
                                        text = if (customSelected) uiState.selectedPlan.label else "Custom",
                                        fontWeight = if (customSelected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                ),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = onStartFastNow,
                            modifier = Modifier
                                .weight(1.35f)
                                .height(56.dp),
                            shape = RoundedCornerShape(20.dp),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Start Fast", style = MaterialTheme.typography.titleMedium)
                        }

                        FilledTonalButton(
                            onClick = onOpenStartEarlier,
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp),
                            shape = RoundedCornerShape(20.dp),
                        ) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Earlier", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }
        }

        // Streak-at-risk Grace Day callout (only when relevant)
        AnimatedVisibility(visible = uiState.streakSummary.streakAtRisk && !isFasting && uiState.availableFreezes > 0) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = GraceFrost.copy(alpha = 0.13f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(onClick = onOpenGraceDaySheet),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AcUnit,
                        contentDescription = null,
                        tint = GraceFrost,
                        modifier = Modifier.size(24.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Need a rest day?",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Use a Grace Day shield to protect your ${uiState.streakSummary.currentStreakDays}-day streak.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = GraceFrost)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun EditableTimeCard(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                )
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Edit $label",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun TimerScreenActivePreview() {
    val now = 1_796_444_000_000L
    val active = ActiveFast(
        id = "preview",
        planId = "16_8",
        planLabel = "16:8",
        startEpochMillis = now - 13 * 3_600_000L - 22 * 60_000L,
        targetDurationMinutes = 16 * 60,
    )
    FastSparkTheme(dynamicColor = false) {
        TimerScreen(
            uiState = FastSparkUiState(
                nowEpochMillis = now,
                activeFast = active,
                elapsedMillis = active.elapsedMillis(now),
                remainingMillis = active.remainingMillis(now),
                progressFraction = active.progressFraction(now),
                currentStage = FastingStage.FAT_BURNING,
                nextStage = FastingStage.KETOSIS,
                millisUntilNextStage = 2 * 3_600_000L + 38 * 60_000L,
                stageProgress = 0.35f,
                mascotEvolution = MascotEvolution.SUNBEAM_BUDDY,
                mascotMood = MascotMood.FASTING_ENERGIZED,
                encouragingMessage = FastingStage.FAT_BURNING.encouragement,
                availableFreezes = 2,
            ),
            onSelectPlan = {},
            onOpenCustomPicker = {},
            onStartFastNow = {},
            onOpenStartEarlier = {},
            onOpenEditStartTime = {},
            onRequestFinishFast = {},
            onToggleTimerDisplay = {},
            onOpenStagesSheet = {},
            onOpenGraceDaySheet = {},
            onOpenSettingsSheet = {},
        )
    }
}
