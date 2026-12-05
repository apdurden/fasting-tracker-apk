package com.apdurden.fastspark.data

import android.content.Context
import com.apdurden.fastspark.domain.ActiveFast
import com.apdurden.fastspark.domain.FastCompletionCelebration
import com.apdurden.fastspark.domain.FastingPersistedState
import com.apdurden.fastspark.domain.FastingPlans
import com.apdurden.fastspark.domain.FastingSettings
import com.apdurden.fastspark.domain.GamificationEngine
import com.apdurden.fastspark.notifications.NotificationScheduler
import com.apdurden.fastspark.notifications.WorkManagerNotificationScheduler
import com.apdurden.fastspark.widget.FastSparkWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

interface StateStore {
    fun load(): FastingPersistedState
    fun save(state: FastingPersistedState)
}

class JsonFileStateStore(
    private val file: File,
) : StateStore {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    override fun load(): FastingPersistedState {
        if (!file.exists()) return FastingPersistedState()
        return runCatching {
            json.decodeFromString(FastingPersistedState.serializer(), file.readText())
        }.getOrElse { FastingPersistedState() }
    }

    override fun save(state: FastingPersistedState) {
        runCatching {
            file.parentFile?.mkdirs()
            val encoded = json.encodeToString(FastingPersistedState.serializer(), state)
            val tempFile = File(file.parentFile, "${file.name}.tmp")
            tempFile.writeText(encoded)
            if (!tempFile.renameTo(file)) {
                file.writeText(encoded)
                tempFile.delete()
            }
        }
    }
}

class FastingRepository(
    private val store: StateStore,
    private val notificationScheduler: NotificationScheduler,
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
    private val zoneIdProvider: () -> ZoneId = { ZoneId.systemDefault() },
    private val onStateChanged: () -> Unit = {},
) {
    private val lock = Any()
    private val _state: MutableStateFlow<FastingPersistedState>

    val state: StateFlow<FastingPersistedState>
        get() = _state.asStateFlow()

    init {
        val loaded = store.load()
        val withAutoFreeze = GamificationEngine.applyAutoFreezeIfNeeded(
            state = loaded,
            today = currentLocalDate(),
            zoneId = zoneIdProvider(),
        )
        _state = MutableStateFlow(withAutoFreeze)
        if (withAutoFreeze != loaded) {
            store.save(withAutoFreeze)
        }
    }

    private fun currentLocalDate(): LocalDate =
        Instant.ofEpochMilli(clockMillis()).atZone(zoneIdProvider()).toLocalDate()

    fun refreshDailyState() {
        synchronized(lock) {
            val current = _state.value
            val updated = GamificationEngine.applyAutoFreezeIfNeeded(
                state = current,
                today = currentLocalDate(),
                zoneId = zoneIdProvider(),
            )
            if (updated != current) {
                commitState(updated)
            }
        }
    }

    fun selectPlan(planId: String) {
        synchronized(lock) {
            val current = _state.value
            val updated = current.copy(selectedPlanId = planId)
            commitState(updated)
        }
    }

    fun setCustomDuration(durationMinutes: Int, selectCustom: Boolean = true) {
        synchronized(lock) {
            val clamped = durationMinutes.coerceIn(
                FastingPlans.MIN_CUSTOM_MINUTES,
                FastingPlans.MAX_CUSTOM_MINUTES,
            )
            val current = _state.value
            val updated = current.copy(
                customDurationMinutes = clamped,
                selectedPlanId = if (selectCustom) FastingPlans.CUSTOM_PLAN_ID else current.selectedPlanId,
            )
            commitState(updated)
        }
    }

    fun startFast(startEpochMillis: Long = clockMillis()) {
        synchronized(lock) {
            val now = clockMillis()
            val safeStart = startEpochMillis.coerceAtMost(now)
            val current = _state.value
            val plan = FastingPlans.resolve(current.selectedPlanId, current.customDurationMinutes)
            val active = ActiveFast(
                id = UUID.randomUUID().toString(),
                planId = plan.id,
                planLabel = plan.label,
                startEpochMillis = safeStart,
                targetDurationMinutes = plan.durationMinutes,
            )
            val updated = current.copy(activeFast = active)
            commitState(updated)
            syncNotifications(updated, now)
        }
    }

    fun updateActiveFastStartTime(newStartEpochMillis: Long) {
        synchronized(lock) {
            val current = _state.value
            val active = current.activeFast ?: return
            val now = clockMillis()
            val safeStart = newStartEpochMillis.coerceAtMost(now)
            val updated = current.copy(
                activeFast = active.copy(startEpochMillis = safeStart),
            )
            commitState(updated)
            syncNotifications(updated, now)
        }
    }

    fun updateActiveFastGoal(planId: String, customDurationMinutes: Int? = null) {
        synchronized(lock) {
            val current = _state.value
            val active = current.activeFast ?: return
            val nextCustom = (customDurationMinutes ?: current.customDurationMinutes).coerceIn(
                FastingPlans.MIN_CUSTOM_MINUTES,
                FastingPlans.MAX_CUSTOM_MINUTES,
            )
            val resolved = FastingPlans.resolve(planId, nextCustom)
            val updated = current.copy(
                selectedPlanId = resolved.id,
                customDurationMinutes = nextCustom,
                activeFast = active.copy(
                    planId = resolved.id,
                    planLabel = resolved.label,
                    targetDurationMinutes = resolved.durationMinutes,
                ),
            )
            commitState(updated)
            syncNotifications(updated, clockMillis())
        }
    }

    fun finishActiveFast(endEpochMillis: Long = clockMillis()): FastCompletionCelebration? {
        synchronized(lock) {
            val current = _state.value
            val result = GamificationEngine.completeFast(
                state = current,
                endEpochMillis = endEpochMillis,
                today = currentLocalDate(),
                zoneId = zoneIdProvider(),
            ) ?: return null
            val (nextState, celebration) = result
            commitState(nextState)
            notificationScheduler.cancelAll()
            return celebration
        }
    }

    fun discardActiveFast() {
        synchronized(lock) {
            val current = _state.value
            if (current.activeFast == null) return
            commitState(current.copy(activeFast = null))
            notificationScheduler.cancelAll()
        }
    }

    fun activateGraceDayToday(): Boolean {
        synchronized(lock) {
            val current = _state.value
            val updated = GamificationEngine.activateFreezeForToday(
                state = current,
                today = currentLocalDate(),
                zoneId = zoneIdProvider(),
            )
            if (updated == current) return false
            commitState(updated)
            return true
        }
    }

    fun deleteCompletedFast(fastId: String) {
        synchronized(lock) {
            val current = _state.value
            val filtered = current.completedFasts.filterNot { it.id == fastId }
            if (filtered.size == current.completedFasts.size) return
            commitState(current.copy(completedFasts = filtered))
        }
    }

    fun updateSettings(transform: (FastingSettings) -> FastingSettings) {
        synchronized(lock) {
            val current = _state.value
            val nextSettings = transform(current.settings)
            val updated = current.copy(settings = nextSettings)
            commitState(updated)
            syncNotifications(updated, clockMillis())
        }
    }

    private fun commitState(updated: FastingPersistedState) {
        _state.value = updated
        store.save(updated)
        onStateChanged()
    }

    private fun syncNotifications(state: FastingPersistedState, now: Long) {
        val active = state.activeFast
        if (active != null) {
            notificationScheduler.scheduleForActiveFast(
                activeFast = active,
                nowEpochMillis = now,
                showNotifications = state.settings.notificationsEnabled,
            )
        } else {
            notificationScheduler.cancelAll()
        }
    }

    companion object {
        @Volatile
        private var instance: FastingRepository? = null

        fun getInstance(context: Context): FastingRepository {
            return instance ?: synchronized(this) {
                val appContext = context.applicationContext
                instance ?: FastingRepository(
                    store = JsonFileStateStore(File(appContext.filesDir, "fastspark_state.json")),
                    notificationScheduler = WorkManagerNotificationScheduler(appContext),
                    onStateChanged = { FastSparkWidgetProvider.requestUpdate(appContext) },
                ).also { instance = it }
            }
        }
    }
}
