package com.apdurden.fastspark.domain

import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Serializable
data class ActiveFast(
    val id: String,
    val planId: String,
    val planLabel: String,
    val startEpochMillis: Long,
    val targetDurationMinutes: Int,
) {
    val targetDurationMillis: Long
        get() = targetDurationMinutes * 60_000L

    val targetEndEpochMillis: Long
        get() = startEpochMillis + targetDurationMillis

    fun elapsedMillis(nowEpochMillis: Long): Long =
        (nowEpochMillis - startEpochMillis).coerceAtLeast(0L)

    fun remainingMillis(nowEpochMillis: Long): Long =
        (targetEndEpochMillis - nowEpochMillis).coerceAtLeast(0L)

    fun overtimeMillis(nowEpochMillis: Long): Long =
        (nowEpochMillis - targetEndEpochMillis).coerceAtLeast(0L)

    fun progressFraction(nowEpochMillis: Long): Float {
        if (targetDurationMillis <= 0L) return 1f
        return (elapsedMillis(nowEpochMillis).toFloat() / targetDurationMillis.toFloat()).coerceIn(0f, 1f)
    }

    fun isGoalReached(nowEpochMillis: Long): Boolean =
        elapsedMillis(nowEpochMillis) >= targetDurationMillis
}

@Serializable
data class CompletedFast(
    val id: String,
    val planId: String,
    val planLabel: String,
    val startEpochMillis: Long,
    val endEpochMillis: Long,
    val targetDurationMinutes: Int,
    val completedGoal: Boolean,
    val xpEarned: Int,
) {
    val actualDurationMillis: Long
        get() = (endEpochMillis - startEpochMillis).coerceAtLeast(0L)

    val actualDurationMinutes: Int
        get() = (actualDurationMillis / 60_000L).toInt()

    val reachedStage: FastingStage
        get() = FastingStage.forElapsedMillis(actualDurationMillis)

    fun endLocalDate(zoneId: ZoneId = ZoneId.systemDefault()): LocalDate =
        Instant.ofEpochMilli(endEpochMillis).atZone(zoneId).toLocalDate()
}

@Serializable
data class FastingSettings(
    val notificationsEnabled: Boolean = true,
    val showRemainingByDefault: Boolean = false,
    val autoUseStreakFreeze: Boolean = true,
    val useDynamicColors: Boolean = true,
)

@Serializable
data class FastingPersistedState(
    val activeFast: ActiveFast? = null,
    val selectedPlanId: String = "16_8",
    val customDurationMinutes: Int = 16 * 60,
    val completedFasts: List<CompletedFast> = emptyList(),
    val frozenDatesIso: Set<String> = emptySet(),
    val availableFreezes: Int = 1,
    val earnedFreezeMilestones: Int = 0,
    val settings: FastingSettings = FastingSettings(),
)
