package com.apdurden.fastspark.domain

import com.apdurden.fastspark.notifications.MilestoneNotificationPlanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class GamificationEngineTest {
    private val zone = ZoneOffset.UTC
    private val today = LocalDate.of(2026, 12, 5)

    private fun epochOn(date: LocalDate, hour: Int = 12): Long =
        date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()

    private fun completedFastOn(
        date: LocalDate,
        hours: Int = 16,
        targetHours: Int = 16,
        completedGoal: Boolean = true,
        xp: Int = 210,
    ): CompletedFast {
        val end = epochOn(date, 12)
        val start = end - hours * 3_600_000L
        return CompletedFast(
            id = "fast-$date-$hours",
            planId = "${targetHours}_0",
            planLabel = "${targetHours}h",
            startEpochMillis = start,
            endEpochMillis = end,
            targetDurationMinutes = targetHours * 60,
            completedGoal = completedGoal,
            xpEarned = xp,
        )
    }

    @Test
    fun fastingStages_progressAcrossThresholds() {
        assertEquals(FastingStage.DIGESTING, FastingStage.forElapsedMillis(0L))
        assertEquals(FastingStage.DIGESTING, FastingStage.forElapsedMillis(3 * 3_600_000L))
        assertEquals(FastingStage.BLOOD_SUGAR_DROP, FastingStage.forElapsedMillis(4 * 3_600_000L))
        assertEquals(FastingStage.FAT_BURNING, FastingStage.forElapsedMillis(12 * 3_600_000L))
        assertEquals(FastingStage.KETOSIS, FastingStage.forElapsedMillis(16 * 3_600_000L))
        assertEquals(FastingStage.AUTOPHAGY, FastingStage.forElapsedMillis(24 * 3_600_000L))
        assertEquals(FastingStage.AUTOPHAGY, FastingStage.forElapsedMillis(36 * 3_600_000L))
        assertNull(FastingStage.AUTOPHAGY.nextStage())
    }

    @Test
    fun streakCalculation_countsConsecutiveGoalDaysAndFreezes() {
        val fasts = listOf(
            completedFastOn(today),
            completedFastOn(today.minusDays(1)),
            completedFastOn(today.minusDays(3)),
            completedFastOn(today.minusDays(4), completedGoal = false),
        )
        val frozen = setOf(today.minusDays(2).toString())

        val summary = GamificationEngine.calculateStreak(fasts, frozen, today, zone)
        assertEquals(4, summary.currentStreakDays)
        assertEquals(4, summary.longestStreakDays)
        assertTrue(summary.isTodayCompleted)
        assertFalse(summary.streakAtRisk)
        assertTrue(today.minusDays(4) in summary.partialOnlyDates)
    }

    @Test
    fun autoFreeze_protectsSingleMissedYesterdayOnly() {
        val state = FastingPersistedState(
            completedFasts = listOf(
                completedFastOn(today.minusDays(2)),
                completedFastOn(today.minusDays(3)),
            ),
            availableFreezes = 2,
            settings = FastingSettings(autoUseStreakFreeze = true),
        )

        val updated = GamificationEngine.applyAutoFreezeIfNeeded(state, today, zone)
        assertEquals(1, updated.availableFreezes)
        assertTrue(today.minusDays(1).toString() in updated.frozenDatesIso)

        val summary = GamificationEngine.calculateStreak(updated.completedFasts, updated.frozenDatesIso, today, zone)
        assertEquals(3, summary.currentStreakDays)
        assertTrue(summary.streakAtRisk)
    }

    @Test
    fun autoFreeze_doesNotSpendShieldWhenNoActiveStreakTwoDaysAgo() {
        val state = FastingPersistedState(
            completedFasts = listOf(completedFastOn(today.minusDays(5))),
            availableFreezes = 1,
            settings = FastingSettings(autoUseStreakFreeze = true),
        )

        val updated = GamificationEngine.applyAutoFreezeIfNeeded(state, today, zone)
        assertEquals(1, updated.availableFreezes)
        assertTrue(updated.frozenDatesIso.isEmpty())
    }

    @Test
    fun activateFreezeForToday_protectsTodayAndConsumesShield() {
        val state = FastingPersistedState(
            completedFasts = listOf(completedFastOn(today.minusDays(1))),
            availableFreezes = 1,
        )

        val updated = GamificationEngine.activateFreezeForToday(state, today, zone)
        assertEquals(0, updated.availableFreezes)
        assertTrue(today.toString() in updated.frozenDatesIso)

        val summary = GamificationEngine.calculateStreak(updated.completedFasts, updated.frozenDatesIso, today, zone)
        assertEquals(2, summary.currentStreakDays)
        assertTrue(summary.isTodayFrozen)
        assertFalse(summary.streakAtRisk)
    }

    @Test
    fun completeFast_triggersMascotEvolutionBadgesAndEarnedFreezeAtSevenDays() {
        // 6 prior days already completed; completing day 7 should evolve to SUNBEAM_BUDDY and earn +1 freeze
        val history = (1..6).map { completedFastOn(today.minusDays(it.toLong())) }
        val startMillis = epochOn(today, 12) - 16 * 3_600_000L
        val active = ActiveFast(
            id = "day-7",
            planId = "16_8",
            planLabel = "16:8",
            startEpochMillis = startMillis,
            targetDurationMinutes = 16 * 60,
        )
        val initial = FastingPersistedState(
            activeFast = active,
            completedFasts = history,
            availableFreezes = 1,
            earnedFreezeMilestones = 0,
        )

        val pair = GamificationEngine.completeFast(initial, epochOn(today, 12), today, zone)
        assertNotNull(pair)
        val (nextState, celebration) = pair!!

        assertNull(nextState.activeFast)
        assertEquals(7, celebration.newStreakDays)
        assertEquals(MascotEvolution.SUNBEAM_BUDDY, celebration.evolvedMascotTo)
        assertEquals(1, celebration.earnedFreezesCount)
        assertEquals(2, nextState.availableFreezes)
        assertTrue(celebration.newlyUnlockedBadges.any { it.id == BadgeId.WEEK_WARRIOR })
    }

    @Test
    fun milestoneNotificationPlanner_mergesStageAtGoalAndSkipsPastMilestones() {
        val now = 10_000_000_000L
        // Retroactively started 5 hours ago on a 16:8 fast -> 4h stage already passed, 12h pending, 16h merged with goal!
        val active = ActiveFast(
            id = "retro-16-8",
            planId = "16_8",
            planLabel = "16:8",
            startEpochMillis = now - 5 * 3_600_000L,
            targetDurationMinutes = 16 * 60,
        )

        val planned = MilestoneNotificationPlanner.planNotifications(active, now)
        assertEquals(2, planned.size)
        assertTrue(planned[0].title.contains("Fat Burning"))
        assertTrue(planned[1].title.contains("Ketosis"))
        assertTrue(planned[1].title.contains("Goal reached"))
    }

    @Test
    fun xpCalculation_guardsVeryShortFastsAndRewardsGoals() {
        assertEquals(0, GamificationEngine.calculateFastXp(actualDurationMinutes = 5, completedGoal = false, streakDaysAfterFast = 0))
        val goalXp = GamificationEngine.calculateFastXp(actualDurationMinutes = 16 * 60, completedGoal = true, streakDaysAfterFast = 4)
        // 960 / 6 = 160 + 50 goal + 20 streak = 230
        assertEquals(230, goalXp)
    }
}
