package com.apdurden.fastspark.domain

import java.time.LocalDate
import java.time.ZoneId

data class StreakSummary(
    val currentStreakDays: Int,
    val longestStreakDays: Int,
    val isTodayCompleted: Boolean,
    val isTodayFrozen: Boolean,
    val streakAtRisk: Boolean,
    val completedDates: Set<LocalDate>,
    val partialOnlyDates: Set<LocalDate>,
    val frozenDates: Set<LocalDate>,
)

data class LevelProgress(
    val level: Int,
    val title: String,
    val totalXp: Int,
    val xpIntoLevel: Int,
    val xpForNextLevel: Int,
    val progressFraction: Float,
)

enum class BadgeId {
    FIRST_SPARK,
    THREE_DAY_FLAME,
    WEEK_WARRIOR,
    FORTNIGHT_STARLIGHT,
    PHOENIX_THIRTY,
    FAT_BURNER,
    KETOSIS_CLUB,
    AUTOPHAGY_ACE,
    FIFTY_HOURS,
    CONSISTENCY_PRO,
}

data class BadgeProgress(
    val id: BadgeId,
    val title: String,
    val description: String,
    val unlocked: Boolean,
    val currentValue: Int,
    val targetValue: Int,
) {
    val progressFraction: Float
        get() = if (targetValue <= 0) 1f else (currentValue.toFloat() / targetValue.toFloat()).coerceIn(0f, 1f)
}

data class FastCompletionCelebration(
    val completedFast: CompletedFast,
    val newStreakDays: Int,
    val earnedFreezesCount: Int,
    val evolvedMascotTo: MascotEvolution?,
    val newlyUnlockedBadges: List<BadgeProgress>,
    val leveledUpTo: Int?,
)

object GamificationEngine {
    const val MAX_STORED_FREEZES = 3
    const val STREAK_DAYS_PER_EARNED_FREEZE = 7
    const val MIN_XP_DURATION_MINUTES = 15

    fun parseFrozenDates(frozenDatesIso: Set<String>): Set<LocalDate> =
        frozenDatesIso.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.toSet()

    fun calculateStreak(
        completedFasts: List<CompletedFast>,
        frozenDatesIso: Set<String>,
        today: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): StreakSummary {
        val completedGoalDates = completedFasts
            .filter { it.completedGoal }
            .map { it.endLocalDate(zoneId) }
            .toSet()

        val allFastDates = completedFasts
            .map { it.endLocalDate(zoneId) }
            .toSet()

        val frozenDates = parseFrozenDates(frozenDatesIso)
        val qualifyingDates = completedGoalDates + frozenDates
        val partialOnlyDates = allFastDates - completedGoalDates - frozenDates

        val isTodayCompleted = today in completedGoalDates
        val isTodayFrozen = today in frozenDates

        val currentStreak = when {
            today in qualifyingDates -> countBackwardStreak(qualifyingDates, today)
            today.minusDays(1) in qualifyingDates -> countBackwardStreak(qualifyingDates, today.minusDays(1))
            else -> 0
        }

        val longestStreak = computeLongestStreak(qualifyingDates)
        val streakAtRisk = currentStreak > 0 && !isTodayCompleted && !isTodayFrozen

        return StreakSummary(
            currentStreakDays = currentStreak,
            longestStreakDays = longestStreak,
            isTodayCompleted = isTodayCompleted,
            isTodayFrozen = isTodayFrozen,
            streakAtRisk = streakAtRisk,
            completedDates = completedGoalDates,
            partialOnlyDates = partialOnlyDates,
            frozenDates = frozenDates,
        )
    }

    private fun countBackwardStreak(qualifyingDates: Set<LocalDate>, startDate: LocalDate): Int {
        var count = 0
        var cursor = startDate
        while (cursor in qualifyingDates) {
            count++
            cursor = cursor.minusDays(1)
        }
        return count
    }

    private fun computeLongestStreak(qualifyingDates: Set<LocalDate>): Int {
        if (qualifyingDates.isEmpty()) return 0
        val sorted = qualifyingDates.sorted()
        var best = 1
        var current = 1
        for (i in 1 until sorted.size) {
            if (sorted[i - 1].plusDays(1) == sorted[i]) {
                current++
                if (current > best) best = current
            } else {
                current = 1
            }
        }
        return best
    }

    /**
     * If auto-freeze is enabled and the user had a streak going 2 days ago but missed only yesterday,
     * automatically spend 1 freeze shield to protect yesterday and preserve their streak.
     */
    fun applyAutoFreezeIfNeeded(
        state: FastingPersistedState,
        today: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): FastingPersistedState {
        if (!state.settings.autoUseStreakFreeze || state.availableFreezes <= 0) return state

        val yesterday = today.minusDays(1)
        val dayBeforeYesterday = today.minusDays(2)

        val completedGoalDates = state.completedFasts
            .filter { it.completedGoal }
            .map { it.endLocalDate(zoneId) }
            .toSet()
        val frozenDates = parseFrozenDates(state.frozenDatesIso)
        val qualifyingDates = completedGoalDates + frozenDates

        val missedYesterdayOnly = yesterday !in qualifyingDates && dayBeforeYesterday in qualifyingDates
        if (!missedYesterdayOnly) return state

        return state.copy(
            frozenDatesIso = state.frozenDatesIso + yesterday.toString(),
            availableFreezes = (state.availableFreezes - 1).coerceAtLeast(0),
        )
    }

    /**
     * Manually activates a Grace Day shield for today if one is available and today isn't already covered.
     */
    fun activateFreezeForToday(
        state: FastingPersistedState,
        today: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): FastingPersistedState {
        if (state.availableFreezes <= 0) return state
        val summary = calculateStreak(state.completedFasts, state.frozenDatesIso, today, zoneId)
        if (summary.isTodayCompleted || summary.isTodayFrozen) return state

        return state.copy(
            frozenDatesIso = state.frozenDatesIso + today.toString(),
            availableFreezes = (state.availableFreezes - 1).coerceAtLeast(0),
        )
    }

    fun calculateFastXp(
        actualDurationMinutes: Int,
        completedGoal: Boolean,
        streakDaysAfterFast: Int,
    ): Int {
        if (actualDurationMinutes < MIN_XP_DURATION_MINUTES) return 0
        val durationXp = (actualDurationMinutes / 6).coerceAtLeast(5)
        val goalBonus = if (completedGoal) 50 else 0
        val streakBonus = if (completedGoal && streakDaysAfterFast > 0) {
            (streakDaysAfterFast * 5).coerceAtMost(50)
        } else {
            0
        }
        return durationXp + goalBonus + streakBonus
    }

    fun calculateLevelProgress(totalXp: Int): LevelProgress {
        val safeXp = totalXp.coerceAtLeast(0)
        var level = 1
        var remaining = safeXp
        while (true) {
            val needed = xpNeededForLevel(level)
            if (remaining < needed) {
                return LevelProgress(
                    level = level,
                    title = titleForLevel(level),
                    totalXp = safeXp,
                    xpIntoLevel = remaining,
                    xpForNextLevel = needed,
                    progressFraction = (remaining.toFloat() / needed.toFloat()).coerceIn(0f, 1f),
                )
            }
            remaining -= needed
            level++
        }
    }

    fun xpNeededForLevel(level: Int): Int = 150 + (level - 1).coerceAtLeast(0) * 75

    fun titleForLevel(level: Int): String = when {
        level <= 2 -> "Spark Starter"
        level <= 4 -> "Steady Burner"
        level <= 7 -> "Rhythm Keeper"
        level <= 10 -> "Ketosis Captain"
        level <= 14 -> "Autophagy Ace"
        else -> "Fasting Legend"
    }

    fun evaluateBadges(
        completedFasts: List<CompletedFast>,
        streakSummary: StreakSummary,
    ): List<BadgeProgress> {
        val goalFastsCount = completedFasts.count { it.completedGoal }
        val totalHours = (completedFasts.sumOf { it.actualDurationMinutes } / 60)
        val maxHours = (completedFasts.maxOfOrNull { it.actualDurationMinutes } ?: 0) / 60
        val bestStreak = maxOf(streakSummary.currentStreakDays, streakSummary.longestStreakDays)

        return listOf(
            BadgeProgress(
                id = BadgeId.FIRST_SPARK,
                title = "First Spark",
                description = "Complete your first goal fast",
                unlocked = goalFastsCount >= 1,
                currentValue = goalFastsCount.coerceAtMost(1),
                targetValue = 1,
            ),
            BadgeProgress(
                id = BadgeId.THREE_DAY_FLAME,
                title = "3-Day Flame",
                description = "Keep a 3-day fasting streak",
                unlocked = bestStreak >= 3,
                currentValue = bestStreak.coerceAtMost(3),
                targetValue = 3,
            ),
            BadgeProgress(
                id = BadgeId.WEEK_WARRIOR,
                title = "7-Day Sunbeam",
                description = "Keep a 7-day fasting streak",
                unlocked = bestStreak >= 7,
                currentValue = bestStreak.coerceAtMost(7),
                targetValue = 7,
            ),
            BadgeProgress(
                id = BadgeId.FORTNIGHT_STARLIGHT,
                title = "14-Day Starlight",
                description = "Reach a 14-day fasting streak",
                unlocked = bestStreak >= 14,
                currentValue = bestStreak.coerceAtMost(14),
                targetValue = 14,
            ),
            BadgeProgress(
                id = BadgeId.PHOENIX_THIRTY,
                title = "30-Day Phoenix",
                description = "Reach an epic 30-day streak",
                unlocked = bestStreak >= 30,
                currentValue = bestStreak.coerceAtMost(30),
                targetValue = 30,
            ),
            BadgeProgress(
                id = BadgeId.FAT_BURNER,
                title = "Fuel Switcher",
                description = "Reach the 12h Fat Burning stage",
                unlocked = maxHours >= 12,
                currentValue = maxHours.coerceAtMost(12),
                targetValue = 12,
            ),
            BadgeProgress(
                id = BadgeId.KETOSIS_CLUB,
                title = "Ketosis Club",
                description = "Reach the 16h Ketosis stage",
                unlocked = maxHours >= 16,
                currentValue = maxHours.coerceAtMost(16),
                targetValue = 16,
            ),
            BadgeProgress(
                id = BadgeId.AUTOPHAGY_ACE,
                title = "Cellular Renewal",
                description = "Reach the 24h Autophagy stage",
                unlocked = maxHours >= 24,
                currentValue = maxHours.coerceAtMost(24),
                targetValue = 24,
            ),
            BadgeProgress(
                id = BadgeId.FIFTY_HOURS,
                title = "50-Hour Club",
                description = "Log 50 total hours of fasting",
                unlocked = totalHours >= 50,
                currentValue = totalHours.coerceAtMost(50),
                targetValue = 50,
            ),
            BadgeProgress(
                id = BadgeId.CONSISTENCY_PRO,
                title = "Consistency Pro",
                description = "Complete 10 goal fasts",
                unlocked = goalFastsCount >= 10,
                currentValue = goalFastsCount.coerceAtMost(10),
                targetValue = 10,
            ),
        )
    }

    /**
     * Completes an active fast, computes XP, updated streak, earned streak freezes, mascot evolution,
     * level-up, and newly unlocked badges in one pure deterministic transition.
     */
    fun completeFast(
        state: FastingPersistedState,
        endEpochMillis: Long,
        today: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Pair<FastingPersistedState, FastCompletionCelebration>? {
        val active = state.activeFast ?: return null
        val safeEnd = endEpochMillis.coerceAtLeast(active.startEpochMillis)
        val actualMinutes = ((safeEnd - active.startEpochMillis) / 60_000L).toInt()
        val completedGoal = actualMinutes >= active.targetDurationMinutes

        val previousStreak = calculateStreak(state.completedFasts, state.frozenDatesIso, today, zoneId)
        val previousBadges = evaluateBadges(state.completedFasts, previousStreak)
            .filter { it.unlocked }
            .map { it.id }
            .toSet()
        val previousMascot = MascotEvolution.forStreak(previousStreak.currentStreakDays)
        val previousLevel = calculateLevelProgress(state.completedFasts.sumOf { it.xpEarned }).level

        val tentativeFast = CompletedFast(
            id = active.id,
            planId = active.planId,
            planLabel = active.planLabel,
            startEpochMillis = active.startEpochMillis,
            endEpochMillis = safeEnd,
            targetDurationMinutes = active.targetDurationMinutes,
            completedGoal = completedGoal,
            xpEarned = 0,
        )
        val tentativeHistory = listOf(tentativeFast) + state.completedFasts
        val newStreak = calculateStreak(tentativeHistory, state.frozenDatesIso, today, zoneId)

        val xpEarned = calculateFastXp(
            actualDurationMinutes = actualMinutes,
            completedGoal = completedGoal,
            streakDaysAfterFast = newStreak.currentStreakDays,
        )
        val finalFast = tentativeFast.copy(xpEarned = xpEarned)
        val updatedHistory = listOf(finalFast) + state.completedFasts

        val achievedMilestones = newStreak.currentStreakDays / STREAK_DAYS_PER_EARNED_FREEZE
        val newlyEarnedFreezes = (achievedMilestones - state.earnedFreezeMilestones).coerceAtLeast(0)
        val nextAvailableFreezes = (state.availableFreezes + newlyEarnedFreezes).coerceAtMost(MAX_STORED_FREEZES)
        val nextMilestones = maxOf(state.earnedFreezeMilestones, achievedMilestones)

        val newState = state.copy(
            activeFast = null,
            completedFasts = updatedHistory,
            availableFreezes = nextAvailableFreezes,
            earnedFreezeMilestones = nextMilestones,
        )

        val newBadges = evaluateBadges(updatedHistory, newStreak)
        val newlyUnlockedBadges = newBadges.filter { it.unlocked && it.id !in previousBadges }
        val newMascot = MascotEvolution.forStreak(newStreak.currentStreakDays)
        val evolvedTo = if (newMascot.ordinal > previousMascot.ordinal) newMascot else null
        val newLevel = calculateLevelProgress(updatedHistory.sumOf { it.xpEarned }).level
        val leveledUpTo = if (newLevel > previousLevel) newLevel else null

        val celebration = FastCompletionCelebration(
            completedFast = finalFast,
            newStreakDays = newStreak.currentStreakDays,
            earnedFreezesCount = newlyEarnedFreezes,
            evolvedMascotTo = evolvedTo,
            newlyUnlockedBadges = newlyUnlockedBadges,
            leveledUpTo = leveledUpTo,
        )
        return newState to celebration
    }
}
