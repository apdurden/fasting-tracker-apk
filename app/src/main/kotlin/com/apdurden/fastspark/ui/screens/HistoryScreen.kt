package com.apdurden.fastspark.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apdurden.fastspark.domain.CompletedFast
import com.apdurden.fastspark.domain.MascotEvolution
import com.apdurden.fastspark.domain.MascotMood
import com.apdurden.fastspark.domain.StreakSummary
import com.apdurden.fastspark.ui.FastSparkUiState
import com.apdurden.fastspark.ui.components.MascotCompanion
import com.apdurden.fastspark.ui.theme.FastSparkTheme
import com.apdurden.fastspark.ui.theme.GraceFrost
import com.apdurden.fastspark.ui.util.TimeFormatters
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

@Composable
fun HistoryScreen(
    uiState: FastSparkUiState,
    onDeleteFast: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val zoneId = remember { ZoneId.systemDefault() }
    val today = remember(uiState.nowEpochMillis) {
        Instant.ofEpochMilli(uiState.nowEpochMillis).atZone(zoneId).toLocalDate()
    }
    var displayedMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var selectedDate by remember { mutableStateOf<LocalDate?>(null) }
    var pendingDeleteFast by remember { mutableStateOf<CompletedFast?>(null) }

    val filteredFasts = remember(uiState.completedFasts, selectedDate) {
        val filter = selectedDate
        if (filter == null) {
            uiState.completedFasts
        } else {
            uiState.completedFasts.filter { it.endLocalDate(zoneId) == filter }
        }
    }

    pendingDeleteFast?.let { fast ->
        AlertDialog(
            onDismissRequest = { pendingDeleteFast = null },
            title = { Text("Delete fast entry?") },
            text = {
                Text(
                    "Remove the ${fast.planLabel} fast (${TimeFormatters.formatMinutesLabel(fast.actualDurationMinutes)}) from your history?",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteFast(fast.id)
                        pendingDeleteFast = null
                    },
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteFast = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "History & Streaks",
                style = MaterialTheme.typography.headlineMedium,
            )
        }

        // Top 4 Stats Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatMiniCard(
                    value = "${uiState.streakSummary.currentStreakDays}d",
                    label = "Streak",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f),
                )
                StatMiniCard(
                    value = "${uiState.streakSummary.longestStreakDays}d",
                    label = "Best",
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f),
                )
                StatMiniCard(
                    value = "${uiState.totalFastingHours}h",
                    label = "Total",
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.weight(1f),
                )
                StatMiniCard(
                    value = "${uiState.completedFasts.count { it.completedGoal }}",
                    label = "Goals",
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Interactive Monthly Streak Calendar
        item {
            StreakCalendarCard(
                yearMonth = displayedMonth,
                today = today,
                selectedDate = selectedDate,
                streakSummary = uiState.streakSummary,
                onPreviousMonth = { displayedMonth = displayedMonth.minusMonths(1) },
                onNextMonth = { displayedMonth = displayedMonth.plusMonths(1) },
                onSelectDate = { date ->
                    selectedDate = if (selectedDate == date) null else date
                },
            )
        }

        // Section Header + Clear Date Filter
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val filter = selectedDate
                Text(
                    text = if (filter != null) "Fasts on $filter" else "Recent Fasts",
                    style = MaterialTheme.typography.titleMedium,
                )
                if (filter != null) {
                    TextButton(onClick = { selectedDate = null }) {
                        Text("Show All")
                    }
                }
            }
        }

        if (filteredFasts.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MascotCompanion(
                            evolution = uiState.mascotEvolution,
                            mood = MascotMood.RESTING,
                            size = 76.dp,
                        )
                        Text(
                            text = if (selectedDate != null) {
                                "No fasts logged on this day"
                            } else {
                                "Your fasting journey starts here!"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = if (selectedDate != null) {
                                if (selectedDate in uiState.streakSummary.frozenDates) {
                                    "A Grace Day shield protected your streak on this date."
                                } else {
                                    "Tap another date on the calendar or tap Show All."
                                }
                            } else {
                                "Complete your first fast on the Timer tab to light up your streak calendar."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        } else {
            items(filteredFasts, key = { it.id }) { fast ->
                CompletedFastCard(
                    fast = fast,
                    onDeleteClick = { pendingDeleteFast = fast },
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun StatMiniCard(
    value: String,
    label: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = contentColor,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.8f),
            )
        }
    }
}

@Composable
private fun StreakCalendarCard(
    yearMonth: YearMonth,
    today: LocalDate,
    selectedDate: LocalDate?,
    streakSummary: StreakSummary,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
) {
    val firstDayOfMonth = yearMonth.atDay(1)
    // Sunday = 0 .. Saturday = 6
    val leadingBlanks = firstDayOfMonth.dayOfWeek.value % 7
    val daysInMonth = yearMonth.lengthOfMonth()
    val totalCells = ((leadingBlanks + daysInMonth + 6) / 7) * 7

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Month Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onPreviousMonth) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month")
                }
                Text(
                    text = TimeFormatters.formatMonthYear(firstDayOfMonth),
                    style = MaterialTheme.typography.titleMedium,
                )
                IconButton(onClick = onNextMonth) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month")
                }
            }

            // Weekday Headers
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("S", "M", "T", "W", "T", "F", "S").forEach { day ->
                    Text(
                        text = day,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Weeks Grid
            val weeks = totalCells / 7
            for (week in 0 until weeks) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    for (dow in 0 until 7) {
                        val cellIndex = week * 7 + dow
                        val dayNumber = cellIndex - leadingBlanks + 1
                        if (dayNumber !in 1..daysInMonth) {
                            Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                        } else {
                            val date = yearMonth.atDay(dayNumber)
                            val isCompleted = date in streakSummary.completedDates
                            val isFrozen = date in streakSummary.frozenDates
                            val isPartial = date in streakSummary.partialOnlyDates
                            val isToday = date == today
                            val isSelected = date == selectedDate

                            val bgColor = when {
                                isCompleted -> MaterialTheme.colorScheme.primary
                                isFrozen -> GraceFrost.copy(alpha = 0.24f)
                                isPartial -> MaterialTheme.colorScheme.tertiaryContainer
                                else -> Color.Transparent
                            }
                            val textColor = when {
                                isCompleted -> MaterialTheme.colorScheme.onPrimary
                                isFrozen -> GraceFrost
                                isPartial -> MaterialTheme.colorScheme.onTertiaryContainer
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                            val border = when {
                                isSelected -> BorderStroke(2.dp, MaterialTheme.colorScheme.secondary)
                                isToday -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                else -> null
                            }

                            Surface(
                                shape = CircleShape,
                                color = bgColor,
                                border = border,
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(CircleShape)
                                    .clickable { onSelectDate(date) },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "$dayNumber",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = textColor,
                                        fontWeight = if (isCompleted || isToday) FontWeight.Bold else FontWeight.Normal,
                                    )
                                    if (isFrozen && !isCompleted) {
                                        Icon(
                                            imageVector = Icons.Rounded.AcUnit,
                                            contentDescription = "Grace Day",
                                            tint = GraceFrost,
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .padding(bottom = 2.dp)
                                                .size(10.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Legend
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CalendarLegendDot(color = MaterialTheme.colorScheme.primary, label = "Goal Met")
                CalendarLegendDot(color = GraceFrost, label = "Grace Day")
                CalendarLegendDot(color = MaterialTheme.colorScheme.tertiaryContainer, label = "Partial")
            }
        }
    }
}

@Composable
private fun CalendarLegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CompletedFastCard(
    fast: CompletedFast,
    onDeleteClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(fast.reachedStage.accentHex).copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = Color(fast.reachedStage.accentHex),
                    modifier = Modifier.size(22.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = TimeFormatters.formatMinutesLabel(fast.actualDurationMinutes),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Surface(
                        color = if (fast.completedGoal) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = if (fast.completedGoal) "${fast.planLabel} Goal" else "Partial · ${fast.planLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (fast.completedGoal) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }

                Text(
                    text = "${TimeFormatters.formatShortDate(fast.endEpochMillis)} · ${TimeFormatters.formatTimeOnly(fast.startEpochMillis)} → ${TimeFormatters.formatTimeOnly(fast.endEpochMillis)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Text(
                    text = "${fast.reachedStage.title} · +${fast.xpEarned} XP",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(fast.reachedStage.accentHex),
                )
            }

            IconButton(onClick = onDeleteClick) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete fast",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun HistoryScreenPreview() {
    val today = LocalDate.of(2026, 12, 5)
    val now = today.atTime(14, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val sampleFast = CompletedFast(
        id = "1",
        planId = "16_8",
        planLabel = "16:8",
        startEpochMillis = now - 18 * 3_600_000L,
        endEpochMillis = now - 1 * 3_600_000L,
        targetDurationMinutes = 16 * 60,
        completedGoal = true,
        xpEarned = 235,
    )
    FastSparkTheme(dynamicColor = false) {
        HistoryScreen(
            uiState = FastSparkUiState(
                nowEpochMillis = now,
                streakSummary = StreakSummary(
                    currentStreakDays = 5,
                    longestStreakDays = 7,
                    isTodayCompleted = true,
                    isTodayFrozen = false,
                    streakAtRisk = false,
                    completedDates = setOf(today, today.minusDays(1), today.minusDays(3), today.minusDays(4)),
                    partialOnlyDates = setOf(today.minusDays(6)),
                    frozenDates = setOf(today.minusDays(2)),
                ),
                completedFasts = listOf(sampleFast),
                totalFastingHours = 86,
                mascotEvolution = MascotEvolution.COZY_FLAME,
            ),
            onDeleteFast = {},
        )
    }
}
