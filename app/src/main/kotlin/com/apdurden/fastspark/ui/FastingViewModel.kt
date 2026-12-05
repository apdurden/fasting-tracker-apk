package com.apdurden.fastspark.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.apdurden.fastspark.data.FastingRepository
import com.apdurden.fastspark.domain.ActiveFast
import com.apdurden.fastspark.domain.BadgeProgress
import com.apdurden.fastspark.domain.CompletedFast
import com.apdurden.fastspark.domain.FastCompletionCelebration
import com.apdurden.fastspark.domain.FastingPersistedState
import com.apdurden.fastspark.domain.FastingPlanPreset
import com.apdurden.fastspark.domain.FastingPlans
import com.apdurden.fastspark.domain.FastingSettings
import com.apdurden.fastspark.domain.FastingStage
import com.apdurden.fastspark.domain.GamificationEngine
import com.apdurden.fastspark.domain.LevelProgress
import com.apdurden.fastspark.domain.MascotEvolution
import com.apdurden.fastspark.domain.MascotMood
import com.apdurden.fastspark.domain.StreakSummary
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class FastSparkUiState(
    val nowEpochMillis: Long = System.currentTimeMillis(),
    val activeFast: ActiveFast? = null,
    val selectedPlan: FastingPlanPreset = FastingPlans.presets[1],
    val customDurationMinutes: Int = 16 * 60,
    val elapsedMillis: Long = 0L,
    val remainingMillis: Long = 0L,
    val overtimeMillis: Long = 0L,
    val progressFraction: Float = 0f,
    val isGoalReached: Boolean = false,
    val currentStage: FastingStage = FastingStage.DIGESTING,
    val nextStage: FastingStage? = FastingStage.BLOOD_SUGAR_DROP,
    val millisUntilNextStage: Long? = null,
    val stageProgress: Float = 0f,
    val showRemainingTimer: Boolean = false,
    val streakSummary: StreakSummary = StreakSummary(
        currentStreakDays = 0,
        longestStreakDays = 0,
        isTodayCompleted = false,
        isTodayFrozen = false,
        streakAtRisk = false,
        completedDates = emptySet(),
        partialOnlyDates = emptySet(),
        frozenDates = emptySet(),
    ),
    val availableFreezes: Int = 1,
    val levelProgress: LevelProgress = GamificationEngine.calculateLevelProgress(0),
    val badges: List<BadgeProgress> = emptyList(),
    val mascotEvolution: MascotEvolution = MascotEvolution.TINY_SPARK,
    val highestUnlockedMascot: MascotEvolution = MascotEvolution.TINY_SPARK,
    val mascotMood: MascotMood = MascotMood.RESTING,
    val encouragingMessage: String = "Ready whenever you are — pick a fasting rhythm and spark up!",
    val completedFasts: List<CompletedFast> = emptyList(),
    val totalFastingHours: Int = 0,
    val averageFastMinutes: Int = 0,
    val settings: FastingSettings = FastingSettings(),
    val pendingCelebration: FastCompletionCelebration? = null,
    val feedbackMessage: String? = null,
)

class FastingViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = FastingRepository.getInstance(application)

    private val tickerFlow = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1_000L)
        }
    }

    private val showRemainingOverride = MutableStateFlow<Boolean?>(null)
    private val pendingCelebration = MutableStateFlow<FastCompletionCelebration?>(null)
    private val feedbackMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<FastSparkUiState> = combine(
        repository.state,
        tickerFlow,
        showRemainingOverride,
        pendingCelebration,
        feedbackMessage,
    ) { persisted, nowMillis, remainingOverride, celebration, feedback ->
        buildUiState(
            persisted = persisted,
            nowMillis = nowMillis,
            showRemaining = remainingOverride ?: persisted.settings.showRemainingByDefault,
            celebration = celebration,
            feedback = feedback,
            zoneId = ZoneId.systemDefault(),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = buildUiState(
            persisted = repository.state.value,
            nowMillis = System.currentTimeMillis(),
            showRemaining = repository.state.value.settings.showRemainingByDefault,
            celebration = null,
            feedback = null,
            zoneId = ZoneId.systemDefault(),
        ),
    )

    fun refreshDailyState() {
        repository.refreshDailyState()
    }

    fun selectPlan(planId: String) {
        repository.selectPlan(planId)
    }

    fun setCustomDuration(durationMinutes: Int, updateActiveIfRunning: Boolean = false) {
        if (updateActiveIfRunning && repository.state.value.activeFast != null) {
            repository.updateActiveFastGoal(FastingPlans.CUSTOM_PLAN_ID, durationMinutes)
            feedbackMessage.value = "Fasting goal updated!"
        } else {
            repository.setCustomDuration(durationMinutes, selectCustom = true)
        }
    }

    fun updateActiveGoalPreset(planId: String) {
        repository.updateActiveFastGoal(planId)
        feedbackMessage.value = "Fasting goal updated!"
    }

    fun startFastNow() {
        repository.startFast(System.currentTimeMillis())
    }

    fun startFastEarlier(startEpochMillis: Long) {
        repository.startFast(startEpochMillis)
        feedbackMessage.value = "Fast started with your earlier time!"
    }

    fun editActiveStartTime(newStartEpochMillis: Long) {
        repository.updateActiveFastStartTime(newStartEpochMillis)
        feedbackMessage.value = "Start time updated & milestones adjusted!"
    }

    fun finishActiveFast() {
        val celebration = repository.finishActiveFast(System.currentTimeMillis())
        if (celebration != null) {
            pendingCelebration.value = celebration
        }
    }

    fun discardActiveFast() {
        repository.discardActiveFast()
        feedbackMessage.value = "Fast discarded."
    }

    fun toggleTimerDisplayMode() {
        val current = showRemainingOverride.value ?: repository.state.value.settings.showRemainingByDefault
        showRemainingOverride.value = !current
    }

    fun activateGraceDayToday() {
        val activated = repository.activateGraceDayToday()
        feedbackMessage.value = if (activated) {
            "Grace Day shield activated! Your streak is safe today."
        } else {
            "No Grace Day needed or no freezes left right now."
        }
    }

    fun deleteCompletedFast(fastId: String) {
        repository.deleteCompletedFast(fastId)
        feedbackMessage.value = "Entry removed from history."
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        repository.updateSettings { it.copy(notificationsEnabled = enabled) }
    }

    fun setShowRemainingByDefault(showRemaining: Boolean) {
        showRemainingOverride.value = showRemaining
        repository.updateSettings { it.copy(showRemainingByDefault = showRemaining) }
    }

    fun setAutoUseStreakFreeze(enabled: Boolean) {
        repository.updateSettings { it.copy(autoUseStreakFreeze = enabled) }
    }

    fun setUseDynamicColors(enabled: Boolean) {
        repository.updateSettings { it.copy(useDynamicColors = enabled) }
    }

    fun dismissCelebration() {
        pendingCelebration.value = null
    }

    fun clearFeedback() {
        feedbackMessage.value = null
    }

    companion object {
        fun buildUiState(
            persisted: FastingPersistedState,
            nowMillis: Long,
            showRemaining: Boolean,
            celebration: FastCompletionCelebration?,
            feedback: String?,
            zoneId: ZoneId,
        ): FastSparkUiState {
            val today: LocalDate = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
            val active = persisted.activeFast
            val selectedPlan = FastingPlans.resolve(persisted.selectedPlanId, persisted.customDurationMinutes)

            val elapsed = active?.elapsedMillis(nowMillis) ?: 0L
            val remaining = active?.remainingMillis(nowMillis) ?: (selectedPlan.durationMinutes * 60_000L)
            val overtime = active?.overtimeMillis(nowMillis) ?: 0L
            val progress = active?.progressFraction(nowMillis) ?: 0f
            val goalReached = active?.isGoalReached(nowMillis) ?: false

            val currentStage = if (active != null) FastingStage.forElapsedMillis(elapsed) else FastingStage.DIGESTING
            val nextStage = if (active != null) currentStage.nextStage() else FastingStage.BLOOD_SUGAR_DROP
            val millisUntilNext = if (active != null) currentStage.millisUntilNextStage(elapsed) else null
            val stageProgress = if (active != null) currentStage.progressWithinStage(elapsed) else 0f

            val streakSummary = GamificationEngine.calculateStreak(
                completedFasts = persisted.completedFasts,
                frozenDatesIso = persisted.frozenDatesIso,
                today = today,
                zoneId = zoneId,
            )
            val totalXp = persisted.completedFasts.sumOf { it.xpEarned }
            val levelProgress = GamificationEngine.calculateLevelProgress(totalXp)
            val badges = GamificationEngine.evaluateBadges(persisted.completedFasts, streakSummary)
            val mascotEvolution = MascotEvolution.forStreak(streakSummary.currentStreakDays)
            val highestMascot = MascotEvolution.forStreak(
                maxOf(streakSummary.currentStreakDays, streakSummary.longestStreakDays),
            )

            val mood = when {
                celebration != null -> MascotMood.CELEBRATING
                active != null && (goalReached || currentStage.ordinal >= FastingStage.KETOSIS.ordinal) ->
                    MascotMood.FASTING_RADIANT
                active != null && currentStage.ordinal >= FastingStage.FAT_BURNING.ordinal ->
                    MascotMood.FASTING_ENERGIZED
                active != null -> MascotMood.FASTING_CALM
                streakSummary.isTodayFrozen -> MascotMood.GRACE_SHIELD
                else -> MascotMood.RESTING
            }

            val encouragingMessage = when {
                active != null && goalReached ->
                    "Goal crushed! You can finish now to celebrate, or keep cruising for bonus XP."
                active != null ->
                    currentStage.encouragement
                streakSummary.isTodayFrozen ->
                    "Grace Day shield is up — rest easy, your ${streakSummary.currentStreakDays}-day streak is protected!"
                streakSummary.isTodayCompleted ->
                    "Awesome work today! ${mascotEvolution.displayName} is recharging for your next fast."
                streakSummary.streakAtRisk ->
                    "Keep your ${streakSummary.currentStreakDays}-day flame glowing — start a fast or use a Grace Day!"
                else ->
                    "Pick a rhythm below or tap Start Earlier if you already finished dinner."
            }

            val totalMinutes = persisted.completedFasts.sumOf { it.actualDurationMinutes }
            val avgMinutes = if (persisted.completedFasts.isEmpty()) 0 else totalMinutes / persisted.completedFasts.size

            return FastSparkUiState(
                nowEpochMillis = nowMillis,
                activeFast = active,
                selectedPlan = selectedPlan,
                customDurationMinutes = persisted.customDurationMinutes,
                elapsedMillis = elapsed,
                remainingMillis = remaining,
                overtimeMillis = overtime,
                progressFraction = progress,
                isGoalReached = goalReached,
                currentStage = currentStage,
                nextStage = nextStage,
                millisUntilNextStage = millisUntilNext,
                stageProgress = stageProgress,
                showRemainingTimer = showRemaining,
                streakSummary = streakSummary,
                availableFreezes = persisted.availableFreezes,
                levelProgress = levelProgress,
                badges = badges,
                mascotEvolution = mascotEvolution,
                highestUnlockedMascot = highestMascot,
                mascotMood = mood,
                encouragingMessage = encouragingMessage,
                completedFasts = persisted.completedFasts,
                totalFastingHours = totalMinutes / 60,
                averageFastMinutes = avgMinutes,
                settings = persisted.settings,
                pendingCelebration = celebration,
                feedbackMessage = feedback,
            )
        }
    }
}
