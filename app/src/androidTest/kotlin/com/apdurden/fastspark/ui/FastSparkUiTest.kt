package com.apdurden.fastspark.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.apdurden.fastspark.ui.screens.TimerScreen
import com.apdurden.fastspark.ui.theme.FastSparkTheme
import org.junit.Rule
import org.junit.Test

class FastSparkUiTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun timerScreen_displaysStartButtonAndPresets() {
        composeTestRule.setContent {
            FastSparkTheme(dynamicColor = false) {
                TimerScreen(
                    uiState = FastSparkUiState(),
                    onSelectPlan = {},
                    onOpenCustomPicker = {},
                    onStartFastNow = {},
                    onOpenStartEarlier = {},
                    onOpenEditStartTime = {},
                    onRequestFinishFast = {},
                    onToggleTimerDisplay = {},
                    onOpenStagesSheet = {},
                    onOpenGraceDaySheet = {},
                    onOpenSettingsSheet = {},
                )
            }
        }

        composeTestRule.onNodeWithText("FastSpark").assertExists()
        composeTestRule.onNodeWithText("Start Fast").assertExists()
        composeTestRule.onNodeWithText("16:8").assertExists()
    }
}
