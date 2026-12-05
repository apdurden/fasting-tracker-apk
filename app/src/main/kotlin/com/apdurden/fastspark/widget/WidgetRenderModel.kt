package com.apdurden.fastspark.widget

import com.apdurden.fastspark.domain.FastingPersistedState
import com.apdurden.fastspark.domain.FastingPlans
import com.apdurden.fastspark.domain.FastingStage
import com.apdurden.fastspark.domain.GamificationEngine
import com.apdurden.fastspark.ui.util.TimeFormatters
import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToInt

enum class WidgetActionStyle {
    PRIMARY_START,
    TONAL_STOP,
    COMPLETE_FINISH,
}

data class WidgetDisplayState(
    val headerLabel: String,
    val streakText: String,
    val timeCaption: String,
    val isFasting: Boolean,
    val isGoalReached: Boolean,
    val chronometerCountDown: Boolean,
    val chronometerBaseElapsedRealtime: Long,
    val chronometerFormat: String,
    val idleTimeText: String,
    val actionButtonLabel: String,
    val actionButtonStyle: WidgetActionStyle,
    val progressThousandths: Int,
)

object WidgetStateMapper {
    fun map(
        state: FastingPersistedState,
        nowEpochMillis: Long,
        elapsedRealtimeNow: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): WidgetDisplayState {
        val today = Instant.ofEpochMilli(nowEpochMillis).atZone(zoneId).toLocalDate()
        val streakSummary = GamificationEngine.calculateStreak(
            completedFasts = state.completedFasts,
            frozenDatesIso = state.frozenDatesIso,
            today = today,
            zoneId = zoneId,
        )
        val streakText = "${streakSummary.currentStreakDays}d"
        val active = state.activeFast

        if (active == null) {
            val plan = FastingPlans.resolve(state.selectedPlanId, state.customDurationMinutes)
            val header = when {
                streakSummary.isTodayFrozen -> "Grace Day Active"
                streakSummary.isTodayCompleted -> "FastSpark · Done!"
                else -> "FastSpark"
            }
            return WidgetDisplayState(
                headerLabel = header,
                streakText = streakText,
                timeCaption = "READY · ${plan.label}",
                isFasting = false,
                isGoalReached = false,
                chronometerCountDown = false,
                chronometerBaseElapsedRealtime = elapsedRealtimeNow,
                chronometerFormat = "%s",
                idleTimeText = TimeFormatters.formatMinutesLabel(plan.durationMinutes),
                actionButtonLabel = "Start Fast",
                actionButtonStyle = WidgetActionStyle.PRIMARY_START,
                progressThousandths = 0,
            )
        }

        val elapsed = active.elapsedMillis(nowEpochMillis)
        val remaining = active.remainingMillis(nowEpochMillis)
        val overtime = active.overtimeMillis(nowEpochMillis)
        val isGoalReached = active.isGoalReached(nowEpochMillis)
        val stage = FastingStage.forElapsedMillis(elapsed)
        val progressThousandths = (active.progressFraction(nowEpochMillis) * 1000f)
            .roundToInt()
            .coerceIn(0, 1000)

        return if (isGoalReached) {
            WidgetDisplayState(
                headerLabel = stage.title,
                streakText = streakText,
                timeCaption = "GOAL REACHED · BONUS",
                isFasting = true,
                isGoalReached = true,
                chronometerCountDown = false,
                chronometerBaseElapsedRealtime = elapsedRealtimeNow - overtime,
                chronometerFormat = "+%s",
                idleTimeText = "",
                actionButtonLabel = "Finish",
                actionButtonStyle = WidgetActionStyle.COMPLETE_FINISH,
                progressThousandths = 1000,
            )
        } else {
            WidgetDisplayState(
                headerLabel = stage.title,
                streakText = streakText,
                timeCaption = "TIME LEFT · ${active.planLabel}",
                isFasting = true,
                isGoalReached = false,
                chronometerCountDown = true,
                chronometerBaseElapsedRealtime = elapsedRealtimeNow + remaining,
                chronometerFormat = "%s",
                idleTimeText = "",
                actionButtonLabel = "Stop Fast",
                actionButtonStyle = WidgetActionStyle.TONAL_STOP,
                progressThousandths = progressThousandths,
            )
        }
    }
}
