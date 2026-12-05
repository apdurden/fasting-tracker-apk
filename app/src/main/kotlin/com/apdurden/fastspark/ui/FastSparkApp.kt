package com.apdurden.fastspark.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apdurden.fastspark.ui.components.CelebrationDialog
import com.apdurden.fastspark.ui.components.ConfettiOverlay
import com.apdurden.fastspark.ui.components.CustomDurationSheet
import com.apdurden.fastspark.ui.components.EndEarlyConfirmDialog
import com.apdurden.fastspark.ui.components.FastingStagesSheet
import com.apdurden.fastspark.ui.components.GraceDaySheet
import com.apdurden.fastspark.ui.components.RetroactiveStartTimeDialog
import com.apdurden.fastspark.ui.components.SettingsSheet
import com.apdurden.fastspark.ui.screens.BadgesScreen
import com.apdurden.fastspark.ui.screens.HistoryScreen
import com.apdurden.fastspark.ui.screens.TimerScreen
import com.apdurden.fastspark.ui.theme.FastSparkTheme

private enum class FastSparkTab(
    val label: String,
    val icon: ImageVector,
) {
    TIMER("Timer", Icons.Rounded.Timer),
    HISTORY("History", Icons.Rounded.History),
    BADGES("Badges", Icons.Rounded.EmojiEvents),
}

private enum class TimePickerMode {
    START_EARLIER,
    EDIT_ACTIVE_START,
}

@Composable
fun FastSparkApp(
    viewModel: FastingViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTab by remember { mutableStateOf(FastSparkTab.TIMER) }
    var customPickerForActiveGoal by remember { mutableStateOf<Boolean?>(null) }
    var timePickerMode by remember { mutableStateOf<TimePickerMode?>(null) }
    var showStagesSheet by remember { mutableStateOf(false) }
    var showGraceDaySheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showEndEarlyConfirm by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (!granted) {
            viewModel.setNotificationsEnabled(false)
        }
    }

    fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && uiState.settings.notificationsEnabled) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.refreshDailyState()
    }

    LaunchedEffect(uiState.feedbackMessage) {
        val message = uiState.feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearFeedback()
    }

    FastSparkTheme(dynamicColor = uiState.settings.useDynamicColors) {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    NavigationBar {
                        FastSparkTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                            )
                        }
                    }
                },
            ) { innerPadding ->
                val contentModifier = Modifier.padding(innerPadding)
                when (selectedTab) {
                    FastSparkTab.TIMER -> TimerScreen(
                        uiState = uiState,
                        onSelectPlan = viewModel::selectPlan,
                        onOpenCustomPicker = { isActiveGoal -> customPickerForActiveGoal = isActiveGoal },
                        onStartFastNow = {
                            requestNotificationPermissionIfNeeded()
                            viewModel.startFastNow()
                        },
                        onOpenStartEarlier = { timePickerMode = TimePickerMode.START_EARLIER },
                        onOpenEditStartTime = { timePickerMode = TimePickerMode.EDIT_ACTIVE_START },
                        onRequestFinishFast = {
                            if (uiState.isGoalReached) {
                                viewModel.finishActiveFast()
                            } else {
                                showEndEarlyConfirm = true
                            }
                        },
                        onToggleTimerDisplay = viewModel::toggleTimerDisplayMode,
                        onOpenStagesSheet = { showStagesSheet = true },
                        onOpenGraceDaySheet = { showGraceDaySheet = true },
                        onOpenSettingsSheet = { showSettingsSheet = true },
                        modifier = contentModifier,
                    )

                    FastSparkTab.HISTORY -> HistoryScreen(
                        uiState = uiState,
                        onDeleteFast = viewModel::deleteCompletedFast,
                        modifier = contentModifier,
                    )

                    FastSparkTab.BADGES -> BadgesScreen(
                        uiState = uiState,
                        onOpenGraceDaySheet = { showGraceDaySheet = true },
                        modifier = contentModifier,
                    )
                }
            }

            // Full-screen celebratory confetti overlay when completing a fast
            ConfettiOverlay(triggerKey = uiState.pendingCelebration?.completedFast?.id)
        }

        // Modals & Bottom Sheets
        customPickerForActiveGoal?.let { isActiveGoal ->
            CustomDurationSheet(
                initialDurationMinutes = if (isActiveGoal) {
                    uiState.activeFast?.targetDurationMinutes ?: uiState.customDurationMinutes
                } else {
                    uiState.customDurationMinutes
                },
                isEditingActiveGoal = isActiveGoal,
                onSelectPreset = { presetId ->
                    if (isActiveGoal) {
                        viewModel.updateActiveGoalPreset(presetId)
                    } else {
                        viewModel.selectPlan(presetId)
                    }
                },
                onApplyCustom = { minutes ->
                    viewModel.setCustomDuration(minutes, updateActiveIfRunning = isActiveGoal)
                },
                onDismiss = { customPickerForActiveGoal = null },
            )
        }

        timePickerMode?.let { mode ->
            val initialMillis = when (mode) {
                TimePickerMode.START_EARLIER -> uiState.nowEpochMillis - 60 * 60_000L
                TimePickerMode.EDIT_ACTIVE_START -> uiState.activeFast?.startEpochMillis ?: uiState.nowEpochMillis
            }
            RetroactiveStartTimeDialog(
                title = if (mode == TimePickerMode.START_EARLIER) {
                    "When did you start fasting?"
                } else {
                    "Edit fast start time"
                },
                initialStartEpochMillis = initialMillis,
                nowEpochMillis = uiState.nowEpochMillis,
                onConfirmStartEpochMillis = { chosenMillis ->
                    when (mode) {
                        TimePickerMode.START_EARLIER -> {
                            requestNotificationPermissionIfNeeded()
                            viewModel.startFastEarlier(chosenMillis)
                        }
                        TimePickerMode.EDIT_ACTIVE_START -> {
                            viewModel.editActiveStartTime(chosenMillis)
                        }
                    }
                },
                onDismiss = { timePickerMode = null },
            )
        }

        if (showStagesSheet) {
            FastingStagesSheet(
                isFasting = uiState.activeFast != null,
                elapsedMillis = uiState.elapsedMillis,
                currentStage = uiState.currentStage,
                onDismiss = { showStagesSheet = false },
            )
        }

        if (showGraceDaySheet) {
            GraceDaySheet(
                streakSummary = uiState.streakSummary,
                availableFreezes = uiState.availableFreezes,
                autoFreezeEnabled = uiState.settings.autoUseStreakFreeze,
                onActivateGraceDay = viewModel::activateGraceDayToday,
                onToggleAutoFreeze = viewModel::setAutoUseStreakFreeze,
                onDismiss = { showGraceDaySheet = false },
            )
        }

        if (showSettingsSheet) {
            SettingsSheet(
                settings = uiState.settings,
                onToggleNotifications = { enabled ->
                    viewModel.setNotificationsEnabled(enabled)
                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS,
                        ) == PackageManager.PERMISSION_GRANTED
                        if (!granted) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                },
                onToggleRemainingDefault = viewModel::setShowRemainingByDefault,
                onToggleAutoFreeze = viewModel::setAutoUseStreakFreeze,
                onToggleDynamicColors = viewModel::setUseDynamicColors,
                onDismiss = { showSettingsSheet = false },
            )
        }

        if (showEndEarlyConfirm && uiState.activeFast != null) {
            EndEarlyConfirmDialog(
                elapsedMillis = uiState.elapsedMillis,
                targetDurationMinutes = uiState.activeFast!!.targetDurationMinutes,
                onLogPartial = {
                    showEndEarlyConfirm = false
                    viewModel.finishActiveFast()
                },
                onDiscard = {
                    showEndEarlyConfirm = false
                    viewModel.discardActiveFast()
                },
                onKeepFasting = { showEndEarlyConfirm = false },
            )
        }

        uiState.pendingCelebration?.let { celebration ->
            CelebrationDialog(
                celebration = celebration,
                currentMascot = uiState.mascotEvolution,
                onDismiss = viewModel::dismissCelebration,
            )
        }
    }
}
