package com.apdurden.fastspark.widget

import com.apdurden.fastspark.domain.ActiveFast
import com.apdurden.fastspark.domain.CompletedFast
import com.apdurden.fastspark.domain.FastingPersistedState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class WidgetStateMapperTest {
    private val zone = ZoneOffset.UTC
    private val today = LocalDate.of(2026, 12, 5)
    private val now = today.atTime(15, 0).atZone(zone).toInstant().toEpochMilli()
    private val elapsedRealtime = 500_000L

    @Test
    fun idleState_showsStartFastSelectedPlanAndStreak() {
        val yesterdayFast = CompletedFast(
            id = "y1",
            planId = "16_8",
            planLabel = "16:8",
            startEpochMillis = now - 40 * 3_600_000L,
            endEpochMillis = now - 24 * 3_600_000L,
            targetDurationMinutes = 16 * 60,
            completedGoal = true,
            xpEarned = 210,
        )
        val state = FastingPersistedState(
            selectedPlanId = "18_6",
            completedFasts = listOf(yesterdayFast),
        )

        val display = WidgetStateMapper.map(state, now, elapsedRealtime, zone)

        assertFalse(display.isFasting)
        assertEquals("FastSpark", display.headerLabel)
        assertEquals("1d", display.streakText)
        assertEquals("READY · 18:6", display.timeCaption)
        assertEquals("18h", display.idleTimeText)
        assertEquals("Start Fast", display.actionButtonLabel)
        assertEquals(WidgetActionStyle.PRIMARY_START, display.actionButtonStyle)
        assertEquals(0, display.progressThousandths)
    }

    @Test
    fun activeFastingState_countsDownTimeLeftWithStageAndStopButton() {
        val twelveHours = 12 * 3_600_000L
        val fourHours = 4 * 3_600_000L
        val active = ActiveFast(
            id = "a1",
            planId = "16_8",
            planLabel = "16:8",
            startEpochMillis = now - twelveHours,
            targetDurationMinutes = 16 * 60,
        )
        val state = FastingPersistedState(activeFast = active)

        val display = WidgetStateMapper.map(state, now, elapsedRealtime, zone)

        assertTrue(display.isFasting)
        assertFalse(display.isGoalReached)
        assertEquals("Fat Burning", display.headerLabel)
        assertEquals("TIME LEFT · 16:8", display.timeCaption)
        assertTrue(display.chronometerCountDown)
        assertEquals(elapsedRealtime + fourHours, display.chronometerBaseElapsedRealtime)
        assertEquals("%s", display.chronometerFormat)
        assertEquals("Stop Fast", display.actionButtonLabel)
        assertEquals(WidgetActionStyle.TONAL_STOP, display.actionButtonStyle)
        assertEquals(750, display.progressThousandths)
    }

    @Test
    fun goalReachedState_flipsToBonusOvertimeAndFinishButton() {
        val seventeenHours = 17 * 3_600_000L
        val oneHour = 1 * 3_600_000L
        val active = ActiveFast(
            id = "a2",
            planId = "16_8",
            planLabel = "16:8",
            startEpochMillis = now - seventeenHours,
            targetDurationMinutes = 16 * 60,
        )
        val state = FastingPersistedState(activeFast = active)

        val display = WidgetStateMapper.map(state, now, elapsedRealtime, zone)

        assertTrue(display.isFasting)
        assertTrue(display.isGoalReached)
        assertEquals("Ketosis", display.headerLabel)
        assertEquals("GOAL REACHED · BONUS", display.timeCaption)
        assertFalse(display.chronometerCountDown)
        assertEquals(elapsedRealtime - oneHour, display.chronometerBaseElapsedRealtime)
        assertEquals("+%s", display.chronometerFormat)
        assertEquals("Finish", display.actionButtonLabel)
        assertEquals(WidgetActionStyle.COMPLETE_FINISH, display.actionButtonStyle)
        assertEquals(1000, display.progressThousandths)
    }
}
