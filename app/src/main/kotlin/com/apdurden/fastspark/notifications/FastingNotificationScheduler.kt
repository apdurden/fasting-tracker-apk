package com.apdurden.fastspark.notifications

import android.content.Context
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.apdurden.fastspark.domain.ActiveFast
import com.apdurden.fastspark.domain.FastingStage
import java.util.concurrent.TimeUnit

interface NotificationScheduler {
    fun scheduleForActiveFast(
        activeFast: ActiveFast,
        nowEpochMillis: Long,
        showNotifications: Boolean = true,
    )
    fun cancelAll()
}

data class ScheduledMilestoneNotification(
    val id: Int,
    val triggerAtEpochMillis: Long,
    val title: String,
    val body: String,
)

object MilestoneNotificationPlanner {
    fun planNotifications(
        activeFast: ActiveFast,
        nowEpochMillis: Long,
    ): List<ScheduledMilestoneNotification> {
        val result = mutableListOf<ScheduledMilestoneNotification>()
        val targetEnd = activeFast.targetEndEpochMillis
        var stageAtGoal: FastingStage? = null

        FastingStage.entries
            .filter { it.startHour > 0 }
            .forEachIndexed { index, stage ->
                val stageTrigger = activeFast.startEpochMillis + stage.startMillis
                if (stageTrigger == targetEnd) {
                    stageAtGoal = stage
                } else if (stageTrigger > nowEpochMillis && stageTrigger < targetEnd) {
                    result += ScheduledMilestoneNotification(
                        id = 4200 + index,
                        triggerAtEpochMillis = stageTrigger,
                        title = "${stage.title} unlocked (${stage.startHour}h)",
                        body = stage.encouragement,
                    )
                }
            }

        if (targetEnd > nowEpochMillis) {
            val matchingStage = stageAtGoal
            val goalTitle = if (matchingStage != null) {
                "Goal reached & ${matchingStage.title} unlocked!"
            } else {
                "Fast complete! ${activeFast.planLabel} goal reached"
            }
            val goalBody = if (matchingStage != null) {
                "You hit ${activeFast.planLabel} and entered ${matchingStage.title}. Open FastSpark to celebrate and claim your XP!"
            } else {
                "Way to go! You completed your ${activeFast.planLabel} fast. Open FastSpark to log it and claim your XP."
            }
            result += ScheduledMilestoneNotification(
                id = 4299,
                triggerAtEpochMillis = targetEnd,
                title = goalTitle,
                body = goalBody,
            )
        }

        return result.sortedBy { it.triggerAtEpochMillis }
    }
}

class WorkManagerNotificationScheduler(
    private val context: Context,
) : NotificationScheduler {

    override fun scheduleForActiveFast(
        activeFast: ActiveFast,
        nowEpochMillis: Long,
        showNotifications: Boolean,
    ) {
        if (showNotifications) {
            FastingMilestoneWorker.ensureNotificationChannel(context)
        }
        cancelAll()

        val workManager = WorkManager.getInstance(context)
        val planned = MilestoneNotificationPlanner.planNotifications(activeFast, nowEpochMillis)

        planned.forEach { item ->
            val delayMillis = (item.triggerAtEpochMillis - nowEpochMillis).coerceAtLeast(1_000L)
            val data = Data.Builder()
                .putString(FastingMilestoneWorker.KEY_TITLE, item.title)
                .putString(FastingMilestoneWorker.KEY_BODY, item.body)
                .putInt(FastingMilestoneWorker.KEY_NOTIFICATION_ID, item.id)
                .putBoolean(FastingMilestoneWorker.KEY_SHOW_NOTIFICATION, showNotifications)
                .build()

            val request = OneTimeWorkRequestBuilder<FastingMilestoneWorker>()
                .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .setInputData(data)
                .addTag(WORK_TAG)
                .build()

            workManager.enqueue(request)
        }
    }

    override fun cancelAll() {
        WorkManager.getInstance(context).cancelAllWorkByTag(WORK_TAG)
    }

    companion object {
        const val WORK_TAG = "fastspark_milestones"
    }
}

object NoOpNotificationScheduler : NotificationScheduler {
    override fun scheduleForActiveFast(
        activeFast: ActiveFast,
        nowEpochMillis: Long,
        showNotifications: Boolean,
    ) = Unit
    override fun cancelAll() = Unit
}
