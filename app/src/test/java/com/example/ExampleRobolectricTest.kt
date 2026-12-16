package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import androidx.test.core.app.ApplicationProvider
import com.example.domain.model.ActivitySummary
import com.example.domain.model.AppLanguage
import com.example.service.AutoTrackingLiveState
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.stringsFor
import com.example.ui.screens.AutoActivityTrackingScreen
import com.example.ui.theme.IsabiCareTheme
import com.example.ui.viewmodel.ActivitiesUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("IsabiCare AI", appName)
    }

    @Test
    fun `auto activity tracking screen renders and customizes sleep alarm without crashing`() {
        var selectedDelaySec = 60L
        var soundEnabled = true

        composeTestRule.setContent {
            var uiState by remember {
                mutableStateOf(
                    ActivitiesUiState(
                        autoTrackingEnabled = false,
                        sleepAlarmDelaySeconds = 60L,
                        sleepAlarmSoundEnabled = true
                    )
                )
            }
            CompositionLocalProvider(LocalAppStrings provides stringsFor(AppLanguage.ENGLISH)) {
                IsabiCareTheme(darkTheme = false) {
                    AutoActivityTrackingScreen(
                        summary = ActivitySummary(),
                        uiState = uiState,
                        autoTrackingLive = AutoTrackingLiveState(),
                        recordedSessions = emptyList(),
                        unconfirmedCount = 0,
                        onBack = {},
                        onToggleAutoTracking = { enabled ->
                            uiState = uiState.copy(autoTrackingEnabled = enabled)
                        },
                        onToggleAutoSleep = { enabled ->
                            uiState = uiState.copy(autoSleepDetectionEnabled = enabled)
                        },
                        onToggleAutoMovement = { enabled ->
                            uiState = uiState.copy(autoMovementDetectionEnabled = enabled)
                        },
                        onUpdateSleepAlarmDelay = { secs ->
                            selectedDelaySec = secs
                            uiState = uiState.copy(sleepAlarmDelaySeconds = secs)
                        },
                        onUpdateStationaryAutoEnd = { secs ->
                            uiState = uiState.copy(stationaryAutoEndSeconds = secs)
                        },
                        onToggleSleepAlarmSound = { enabled ->
                            soundEnabled = enabled
                            uiState = uiState.copy(sleepAlarmSoundEnabled = enabled)
                        },
                        onToggleRecordGpsRoutes = { enabled ->
                            uiState = uiState.copy(recordGpsRoutesEnabled = enabled)
                        },
                        onToggleCloudSync = { enabled ->
                            uiState = uiState.copy(cloudActivitySyncEnabled = enabled)
                        },
                        onToggleBatterySaver = { enabled ->
                            uiState = uiState.copy(batterySaverTrackingEnabled = enabled)
                        },
                        onClearGpsRoutes = {},
                        onClearUnconfirmedSessions = {},
                        onConfirmActiveSession = {},
                        onPauseActivity = {},
                        onContinueActivity = {},
                        onEndActivity = {},
                        onOpenActivityReview = {},
                        onOpenHistory = {},
                        onPermissionDenied = {}
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("auto_tracking_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("auto_tracking_control_card").assertIsDisplayed()

        composeTestRule.onNodeWithTag("auto_tracking_screen")
            .performScrollToNode(hasTestTag("sleep_alarm_settings_card"))
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("sleep_alarm_preset_300s").performClick()
        composeTestRule.waitForIdle()
        assertEquals(300L, selectedDelaySec)

        composeTestRule.onNodeWithTag("sleep_alarm_increase_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(360L, selectedDelaySec)

        composeTestRule.onNodeWithTag("sleep_alarm_sound_toggle").performClick()
        composeTestRule.waitForIdle()
        assertFalse(soundEnabled)
    }

    @Test
    fun `sleep confirmation modal renders and triggers accept and reject callbacks`() {
        var accepted = false
        var rejected = false

        composeTestRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides stringsFor(AppLanguage.ENGLISH)) {
                IsabiCareTheme(darkTheme = false) {
                    com.example.ui.components.AutoTrackingPromptHost(
                        liveState = AutoTrackingLiveState(
                            isServiceRunning = true,
                            isAutoMonitorActive = true,
                            isAlarmRinging = true,
                            activePrompt = com.example.service.AutoTrackingPrompt.SleepDetectedRecording(
                                inactiveSeconds = 120L,
                                thresholdSeconds = 120L
                            )
                        ),
                        onConfirmActiveSleep = { accepted = true },
                        onClassifyActiveMovement = {},
                        onDiscardActiveSession = { rejected = true },
                        onKeepUnconfirmed = {},
                        onConfirmReviewedSession = { _, _ -> },
                        onDiscardReviewedSession = {},
                        onOpenActivityReview = {}
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sleep_alarm_prompt_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("sleep_prompt_accept_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        org.junit.Assert.assertTrue(accepted)

        composeTestRule.onNodeWithTag("sleep_prompt_reject_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        org.junit.Assert.assertTrue(rejected)
    }
}

