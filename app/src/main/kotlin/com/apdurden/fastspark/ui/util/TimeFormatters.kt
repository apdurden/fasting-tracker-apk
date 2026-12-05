package com.apdurden.fastspark.ui.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object TimeFormatters {
    private val timeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
    private val shortDateFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())

    fun formatClockHms(millis: Long): String {
        val totalSeconds = (millis.coerceAtLeast(0L)) / 1_000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    }

    fun formatHoursMinutesCompact(millis: Long): String {
        val totalMinutes = (millis.coerceAtLeast(0L)) / 60_000L
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
            hours > 0 -> "${hours}h"
            else -> "${minutes}m"
        }
    }

    fun formatMinutesLabel(minutes: Int): String {
        val safe = minutes.coerceAtLeast(0)
        val hours = safe / 60
        val mins = safe % 60
        return when {
            hours > 0 && mins > 0 -> "${hours}h ${mins}m"
            hours > 0 -> "${hours}h"
            else -> "${mins}m"
        }
    }

    fun formatRelativeDateTime(
        epochMillis: Long,
        nowEpochMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String {
        val zoned = Instant.ofEpochMilli(epochMillis).atZone(zoneId)
        val today = Instant.ofEpochMilli(nowEpochMillis).atZone(zoneId).toLocalDate()
        val date = zoned.toLocalDate()
        val timeText = zoned.format(timeFormatter)

        return when (date) {
            today -> "Today, $timeText"
            today.minusDays(1) -> "Yesterday, $timeText"
            today.plusDays(1) -> "Tomorrow, $timeText"
            else -> "${zoned.format(shortDateFormatter)}, $timeText"
        }
    }

    fun formatTimeOnly(
        epochMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String = Instant.ofEpochMilli(epochMillis).atZone(zoneId).format(timeFormatter)

    fun formatShortDate(
        epochMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String = Instant.ofEpochMilli(epochMillis).atZone(zoneId).format(shortDateFormatter)

    fun formatMonthYear(date: LocalDate): String = date.format(monthYearFormatter)
}
