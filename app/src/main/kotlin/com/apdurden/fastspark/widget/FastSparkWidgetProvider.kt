package com.apdurden.fastspark.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.apdurden.fastspark.MainActivity
import com.apdurden.fastspark.R
import com.apdurden.fastspark.data.FastingRepository
import com.apdurden.fastspark.domain.FastingPlans
import com.apdurden.fastspark.ui.util.TimeFormatters

class FastSparkWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val repo = FastingRepository.getInstance(context)
        repo.refreshDailyState()
        val displayState = WidgetStateMapper.map(
            state = repo.state.value,
            nowEpochMillis = System.currentTimeMillis(),
            elapsedRealtimeNow = SystemClock.elapsedRealtime(),
        )
        appWidgetIds.forEach { appWidgetId ->
            val views = buildRemoteViews(context, displayState)
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TOGGLE_FAST) {
            handleToggleFast(context)
        }
    }

    private fun handleToggleFast(context: Context) {
        val repo = FastingRepository.getInstance(context)
        val current = repo.state.value

        if (current.activeFast == null) {
            val plan = FastingPlans.resolve(current.selectedPlanId, current.customDurationMinutes)
            repo.startFast()
            Toast.makeText(
                context.applicationContext,
                "Fast started (${plan.label})!",
                Toast.LENGTH_SHORT,
            ).show()
        } else {
            val celebration = repo.finishActiveFast()
            if (celebration != null) {
                val fast = celebration.completedFast
                val message = if (fast.completedGoal) {
                    "Fast crushed! +${fast.xpEarned} XP · ${celebration.newStreakDays}d streak"
                } else {
                    "Fast stopped & logged (${TimeFormatters.formatMinutesLabel(fast.actualDurationMinutes)})"
                }
                Toast.makeText(
                    context.applicationContext,
                    message,
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }

        requestUpdate(context)
    }

    companion object {
        const val ACTION_TOGGLE_FAST = "com.apdurden.fastspark.action.WIDGET_TOGGLE_FAST"

        fun requestUpdate(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val component = ComponentName(appContext, FastSparkWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return

            val repo = FastingRepository.getInstance(appContext)
            val displayState = WidgetStateMapper.map(
                state = repo.state.value,
                nowEpochMillis = System.currentTimeMillis(),
                elapsedRealtimeNow = SystemClock.elapsedRealtime(),
            )
            ids.forEach { appWidgetId ->
                manager.updateAppWidget(appWidgetId, buildRemoteViews(appContext, displayState))
            }
        }

        private fun buildRemoteViews(
            context: Context,
            state: WidgetDisplayState,
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_fastspark)

            views.setTextViewText(R.id.widget_stage_label, state.headerLabel)
            views.setTextViewText(R.id.widget_streak_text, state.streakText)
            views.setTextViewText(R.id.widget_time_caption, state.timeCaption)

            if (state.isFasting) {
                views.setViewVisibility(R.id.widget_chronometer, View.VISIBLE)
                views.setViewVisibility(R.id.widget_idle_time, View.GONE)
                views.setChronometerCountDown(R.id.widget_chronometer, state.chronometerCountDown)
                views.setChronometer(
                    R.id.widget_chronometer,
                    state.chronometerBaseElapsedRealtime,
                    state.chronometerFormat,
                    true,
                )
                views.setViewVisibility(R.id.widget_progress, View.VISIBLE)
                views.setProgressBar(R.id.widget_progress, 1000, state.progressThousandths, false)
            } else {
                views.setChronometer(
                    R.id.widget_chronometer,
                    state.chronometerBaseElapsedRealtime,
                    "%s",
                    false,
                )
                views.setViewVisibility(R.id.widget_chronometer, View.GONE)
                views.setViewVisibility(R.id.widget_idle_time, View.VISIBLE)
                views.setTextViewText(R.id.widget_idle_time, state.idleTimeText)
                views.setViewVisibility(R.id.widget_progress, View.INVISIBLE)
            }

            // On-brand Material You action pill styling
            views.setTextViewText(R.id.widget_action_button, state.actionButtonLabel)
            when (state.actionButtonStyle) {
                WidgetActionStyle.PRIMARY_START -> {
                    views.setInt(R.id.widget_action_button, "setBackgroundResource", R.drawable.widget_btn_primary)
                    views.setTextColor(
                        R.id.widget_action_button,
                        ContextCompat.getColor(context, R.color.widget_on_primary),
                    )
                }
                WidgetActionStyle.TONAL_STOP -> {
                    views.setInt(R.id.widget_action_button, "setBackgroundResource", R.drawable.widget_btn_tonal)
                    views.setTextColor(
                        R.id.widget_action_button,
                        ContextCompat.getColor(context, R.color.widget_on_primary_container),
                    )
                }
                WidgetActionStyle.COMPLETE_FINISH -> {
                    views.setInt(R.id.widget_action_button, "setBackgroundResource", R.drawable.widget_btn_complete)
                    views.setTextColor(
                        R.id.widget_action_button,
                        ContextCompat.getColor(context, R.color.widget_on_secondary),
                    )
                }
            }

            // Tap card body -> open FastSpark
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPendingIntent = PendingIntent.getActivity(
                context,
                1001,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent)

            // Tap Start/Stop/Finish pill -> toggle fast directly from home screen
            val toggleIntent = Intent(context, FastSparkWidgetProvider::class.java).apply {
                action = ACTION_TOGGLE_FAST
            }
            val togglePendingIntent = PendingIntent.getBroadcast(
                context,
                1002,
                toggleIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_action_button, togglePendingIntent)

            return views
        }
    }
}
