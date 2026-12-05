package com.apdurden.fastspark.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.apdurden.fastspark.domain.FastCompletionCelebration
import com.apdurden.fastspark.domain.FastingPlans
import com.apdurden.fastspark.domain.FastingSettings
import com.apdurden.fastspark.domain.FastingStage
import com.apdurden.fastspark.domain.GamificationEngine
import com.apdurden.fastspark.domain.MascotEvolution
import com.apdurden.fastspark.domain.MascotMood
import com.apdurden.fastspark.domain.StreakSummary
import com.apdurden.fastspark.ui.theme.GraceFrost
import com.apdurden.fastspark.ui.util.TimeFormatters
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CustomDurationSheet(
    initialDurationMinutes: Int,
    isEditingActiveGoal: Boolean,
    onSelectPreset: (String) -> Unit,
    onApplyCustom: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var hours by remember { mutableIntStateOf((initialDurationMinutes / 60).coerceIn(1, 72)) }
    var minutes by remember { mutableIntStateOf(((initialDurationMinutes % 60) / 15) * 15) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = if (isEditingActiveGoal) "Adjust Fasting Goal" else "Custom Fasting Length",
                style = MaterialTheme.typography.headlineSmall,
            )

            if (isEditingActiveGoal) {
                Text(
                    text = "Quick presets",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FastingPlans.presets.forEach { preset ->
                        FilterChip(
                            selected = hours * 60 + minutes == preset.durationMinutes,
                            onClick = {
                                onSelectPreset(preset.id)
                                onDismiss()
                            },
                            label = { Text(preset.label) },
                        )
                    }
                }
                HorizontalDivider()
            }

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = TimeFormatters.formatMinutesLabel(hours * 60 + minutes),
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    val targetStage = FastingStage.forElapsedMillis((hours * 60 + minutes) * 60_000L)
                    Text(
                        text = "Reaches ${targetStage.title} stage",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                    )
                }
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Hours", style = MaterialTheme.typography.titleSmall)
                    Text("$hours h", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = hours.toFloat(),
                    onValueChange = { hours = it.roundToInt().coerceIn(1, 72) },
                    valueRange = 1f..72f,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Extra minutes", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(0, 15, 30, 45).forEach { m ->
                        val enabled = hours < 72 || m == 0
                        FilterChip(
                            selected = minutes == m,
                            enabled = enabled,
                            onClick = { minutes = m },
                            label = { Text("+${m}m") },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val total = (hours * 60 + minutes).coerceIn(
                        FastingPlans.MIN_CUSTOM_MINUTES,
                        FastingPlans.MAX_CUSTOM_MINUTES,
                    )
                    onApplyCustom(total)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text(if (isEditingActiveGoal) "Update Goal" else "Use ${TimeFormatters.formatMinutesLabel(hours * 60 + minutes)}")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RetroactiveStartTimeDialog(
    title: String,
    initialStartEpochMillis: Long,
    nowEpochMillis: Long,
    onConfirmStartEpochMillis: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val zoneId = remember { ZoneId.systemDefault() }
    val initialZoned = remember(initialStartEpochMillis) {
        Instant.ofEpochMilli(initialStartEpochMillis).atZone(zoneId)
    }
    var selectedDate by remember { mutableStateOf(initialZoned.toLocalDate()) }
    var showDatePicker by remember { mutableStateOf(false) }

    val timeState = rememberTimePickerState(
        initialHour = initialZoned.hour,
        initialMinute = initialZoned.minute,
        is24Hour = false,
    )

    val combinedMillis = remember(selectedDate, timeState.hour, timeState.minute) {
        selectedDate
            .atTime(LocalTime.of(timeState.hour, timeState.minute))
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
    }
    val isInFuture = combinedMillis > nowEpochMillis + 30_000L

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            selectedDate = Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate()
                        }
                        showDatePicker = false
                    },
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Quick jump",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val quickOptions = listOf(
                        "30m ago" to (nowEpochMillis - 30 * 60_000L),
                        "1h ago" to (nowEpochMillis - 60 * 60_000L),
                        "2h ago" to (nowEpochMillis - 120 * 60_000L),
                        "Last night 8 PM" to LocalDate.now(zoneId).minusDays(1)
                            .atTime(20, 0).atZone(zoneId).toInstant().toEpochMilli(),
                    )
                    quickOptions.forEach { (label, millis) ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                onConfirmStartEpochMillis(millis.coerceAtMost(nowEpochMillis))
                                onDismiss()
                            },
                            label = { Text(label) },
                        )
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("Date", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = when (selectedDate) {
                                LocalDate.now(zoneId) -> "Today"
                                LocalDate.now(zoneId).minusDays(1) -> "Yesterday"
                                else -> selectedDate.toString()
                            },
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    FilledTonalButton(onClick = { showDatePicker = true }) {
                        Text("Change Date")
                    }
                }

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    TimePicker(state = timeState)
                }

                if (isInFuture) {
                    Text(
                        text = "Start time cannot be in the future.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isInFuture,
                onClick = {
                    onConfirmStartEpochMillis(combinedMillis.coerceAtMost(nowEpochMillis))
                    onDismiss()
                },
            ) {
                Text("Save Start Time")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FastingStagesSheet(
    isFasting: Boolean,
    elapsedMillis: Long,
    currentStage: FastingStage,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Fasting Stages",
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = "Watch your body shift gears as your timer climbs.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(4.dp))

            FastingStage.entries.forEach { stage ->
                val isCurrent = isFasting && stage == currentStage
                val isUnlocked = isFasting && elapsedMillis >= stage.startMillis
                val accent = Color(stage.accentHex)

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = when {
                        isCurrent -> MaterialTheme.colorScheme.primaryContainer
                        isUnlocked -> MaterialTheme.colorScheme.surfaceContainerHigh
                        else -> MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = if (isUnlocked || !isFasting) 0.22f else 0.10f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isUnlocked && !isCurrent) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Unlocked",
                                    tint = accent,
                                    modifier = Modifier.size(22.dp),
                                )
                            } else {
                                Text(
                                    text = "${stage.startHour}h",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = accent,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = stage.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isCurrent) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                                if (isCurrent) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(50),
                                    ) {
                                        Text(
                                            text = "NOW",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = stage.tagline,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isCurrent) {
                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GraceDaySheet(
    streakSummary: StreakSummary,
    availableFreezes: Int,
    autoFreezeEnabled: Boolean,
    onActivateGraceDay: () -> Unit,
    onToggleAutoFreeze: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(GraceFrost.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AcUnit,
                        contentDescription = null,
                        tint = GraceFrost,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Column {
                    Text("Streak Freezes & Grace Days", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "Life happens — keep your streak safe on rest days.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "$availableFreezes / ${GamificationEngine.MAX_STORED_FREEZES} Shields Available",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "Earn +1 shield every 7-day streak milestone",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(GamificationEngine.MAX_STORED_FREEZES) { idx ->
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = if (idx < availableFreezes) GraceFrost else MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Auto-protect missed day", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Automatically spend 1 shield if you miss yesterday during a streak.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = autoFreezeEnabled, onCheckedChange = onToggleAutoFreeze)
            }

            val canUseToday = availableFreezes > 0 && !streakSummary.isTodayCompleted && !streakSummary.isTodayFrozen
            Button(
                enabled = canUseToday,
                onClick = {
                    onActivateGraceDay()
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Icon(Icons.Rounded.AcUnit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    when {
                        streakSummary.isTodayFrozen -> "Grace Day Active Today"
                        streakSummary.isTodayCompleted -> "Today Already Completed!"
                        availableFreezes <= 0 -> "No Shields Left (Hit 7-Day Streak)"
                        else -> "Use Grace Day Shield Today"
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: FastingSettings,
    onToggleNotifications: (Boolean) -> Unit,
    onToggleRemainingDefault: (Boolean) -> Unit,
    onToggleAutoFreeze: (Boolean) -> Unit,
    onToggleDynamicColors: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Preferences", style = MaterialTheme.typography.headlineSmall)

            SettingSwitchRow(
                icon = Icons.Rounded.NotificationsActive,
                title = "Milestone & goal alerts",
                subtitle = "Notify when you unlock Fat Burn, Ketosis, Autophagy, or reach your goal.",
                checked = settings.notificationsEnabled,
                onCheckedChange = onToggleNotifications,
            )

            SettingSwitchRow(
                icon = Icons.Rounded.Schedule,
                title = "Show remaining time by default",
                subtitle = "You can always tap the timer ring to flip between elapsed and remaining.",
                checked = settings.showRemainingByDefault,
                onCheckedChange = onToggleRemainingDefault,
            )

            SettingSwitchRow(
                icon = Icons.Rounded.AcUnit,
                title = "Auto-use Streak Freeze",
                subtitle = "Automatically protect a single missed day when you have a shield.",
                checked = settings.autoUseStreakFreeze,
                onCheckedChange = onToggleAutoFreeze,
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SettingSwitchRow(
                    icon = Icons.Rounded.Palette,
                    title = "Material You dynamic colors",
                    subtitle = "Match your phone's wallpaper colors, or turn off for FastSpark Coral.",
                    checked = settings.useDynamicColors,
                    onCheckedChange = onToggleDynamicColors,
                )
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CelebrationDialog(
    celebration: FastCompletionCelebration,
    currentMascot: MascotEvolution,
    onDismiss: () -> Unit,
) {
    val fast = celebration.completedFast
    AlertDialog(
        onDismissRequest = onDismiss,
        title = null,
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MascotCompanion(
                    evolution = celebration.evolvedMascotTo ?: currentMascot,
                    mood = MascotMood.CELEBRATING,
                    size = 104.dp,
                )

                Text(
                    text = if (fast.completedGoal) "Fast Crushed!" else "Fast Logged!",
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = if (fast.completedGoal) {
                        "You completed ${TimeFormatters.formatMinutesLabel(fast.actualDurationMinutes)} and reached ${fast.reachedStage.title}!"
                    } else {
                        "Logged ${TimeFormatters.formatMinutesLabel(fast.actualDurationMinutes)} — every bit of momentum counts."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "+${fast.xpEarned} XP",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(50),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "${celebration.newStreakDays}d Streak",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }

                celebration.evolvedMascotTo?.let { evolved ->
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "Companion Evolved!",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                            Text(
                                text = "Meet ${evolved.displayName}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        }
                    }
                }

                celebration.leveledUpTo?.let { newLevel ->
                    Text(
                        text = "Level Up! You're now Level $newLevel (${GamificationEngine.titleForLevel(newLevel)})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                    )
                }

                if (celebration.earnedFreezesCount > 0) {
                    Text(
                        text = "+${celebration.earnedFreezesCount} Streak Freeze Shield earned!",
                        style = MaterialTheme.typography.labelLarge,
                        color = GraceFrost,
                        textAlign = TextAlign.Center,
                    )
                }

                if (celebration.newlyUnlockedBadges.isNotEmpty()) {
                    HorizontalDivider()
                    Text(
                        text = "Badges Unlocked",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        celebration.newlyUnlockedBadges.forEach { badge ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(50),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.EmojiEvents,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(badge.title, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text("Awesome!")
            }
        },
    )
}

@Composable
fun EndEarlyConfirmDialog(
    elapsedMillis: Long,
    targetDurationMinutes: Int,
    onLogPartial: () -> Unit,
    onDiscard: () -> Unit,
    onKeepFasting: () -> Unit,
) {
    val elapsedMinutes = (elapsedMillis / 60_000L).toInt()
    AlertDialog(
        onDismissRequest = onKeepFasting,
        title = { Text("End fast early?") },
        text = {
            Text(
                text = "You've fasted ${TimeFormatters.formatMinutesLabel(elapsedMinutes)} of your ${TimeFormatters.formatMinutesLabel(targetDurationMinutes)} goal. " +
                    "You can still log it to your history (goal streaks count full goal fasts), or keep going!",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(onClick = onLogPartial) {
                Text("Log Partial")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onDiscard) {
                    Text("Discard", color = MaterialTheme.colorScheme.error)
                }
                OutlinedButton(onClick = onKeepFasting) {
                    Text("Keep Going")
                }
            }
        },
    )
}
