package com.apdurden.fastspark.data

import com.apdurden.fastspark.domain.ActiveFast
import com.apdurden.fastspark.domain.FastingPersistedState
import com.apdurden.fastspark.notifications.NotificationScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset

class FastingRepositoryTest {
    private class InMemoryStore : StateStore {
        var current = FastingPersistedState()
        override fun load(): FastingPersistedState = current
        override fun save(state: FastingPersistedState) {
            current = state
        }
    }

    private class RecordingScheduler : NotificationScheduler {
        var scheduledCalls = 0
        var cancelCalls = 0
        var lastScheduledFast: ActiveFast? = null

        override fun scheduleForActiveFast(
            activeFast: ActiveFast,
            nowEpochMillis: Long,
            showNotifications: Boolean,
        ) {
            scheduledCalls++
            lastScheduledFast = activeFast
        }

        override fun cancelAll() {
            cancelCalls++
        }
    }

    @Test
    fun startEditAndFinishFast_persistsStateAndSyncsNotifications() {
        var clock = 1_796_444_000_000L
        val store = InMemoryStore()
        val scheduler = RecordingScheduler()
        val repo = FastingRepository(
            store = store,
            notificationScheduler = scheduler,
            clockMillis = { clock },
            zoneIdProvider = { ZoneOffset.UTC },
        )

        repo.selectPlan("18_6")
        repo.startFast(clock - 2 * 3_600_000L) // Retroactive start 2h ago

        val active = repo.state.value.activeFast
        assertNotNull(active)
        assertEquals("18:6", active!!.planLabel)
        assertEquals(1, scheduler.scheduledCalls)

        // Retroactively edit start time another 4h earlier
        val earlierStart = clock - 6 * 3_600_000L
        repo.updateActiveFastStartTime(earlierStart)
        assertEquals(earlierStart, repo.state.value.activeFast!!.startEpochMillis)
        assertEquals(2, scheduler.scheduledCalls)

        // Advance clock by 12 hours -> total 18 hours reached
        clock += 12 * 3_600_000L
        val celebration = repo.finishActiveFast(clock)
        assertNotNull(celebration)
        assertTrue(celebration!!.completedFast.completedGoal)
        assertNull(repo.state.value.activeFast)
        assertEquals(1, repo.state.value.completedFasts.size)
        assertEquals(1, scheduler.cancelCalls)
    }

    @Test
    fun customDuration_clampsAndUpdatesActiveGoal() {
        val clock = 1_796_444_000_000L
        val store = InMemoryStore()
        val scheduler = RecordingScheduler()
        val repo = FastingRepository(
            store = store,
            notificationScheduler = scheduler,
            clockMillis = { clock },
            zoneIdProvider = { ZoneOffset.UTC },
        )

        repo.setCustomDuration(15 * 60 + 30)
        repo.startFast(clock)
        assertEquals(15 * 60 + 30, repo.state.value.activeFast!!.targetDurationMinutes)

        repo.updateActiveFastGoal("20_4")
        assertEquals(20 * 60, repo.state.value.activeFast!!.targetDurationMinutes)
        assertEquals("20:4", repo.state.value.activeFast!!.planLabel)
        assertEquals(2, scheduler.scheduledCalls)
    }
}
