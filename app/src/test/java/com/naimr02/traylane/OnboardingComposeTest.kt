package com.naimr02.traylane

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.naimr02.traylane.data.ThemeMode
import com.naimr02.traylane.ui.screens.AppearanceOnboardingPage
import com.naimr02.traylane.ui.screens.InteractiveCompletionOnboardingPage
import com.naimr02.traylane.ui.theme.TraylaneTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// Compose test v2's runComposeUiTest expects a JUnit4 Compose test environment without Robolectric's
// own Activity/looper setup; mixing the two here breaks the existing page assertions. createComposeRule
// is therefore retained deliberately alongside Robolectric.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OnboardingComposeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun page2_usesRealTaskCardAndSweepBar_withInteractiveStageTransitions() {
        composeRule.setContent {
            TraylaneTheme(darkTheme = false, dynamicColor = false) {
                InteractiveCompletionOnboardingPage()
            }
        }

        // Starts in Review with full sample TaskEntity properties rendered by real TaskCard
        composeRule.onNodeWithTag("task_card_9001").assertIsDisplayed().assertHasNoClickAction()
        composeRule.onNodeWithText("Refine expressive card shape morphing").assertIsDisplayed()
        composeRule.onNodeWithText("URGENT").assertIsDisplayed()
        composeRule.onNodeWithText("Today").assertIsDisplayed()
        composeRule.onNodeWithText("3p").assertIsDisplayed()
        composeRule.onNodeWithText("2/4").assertIsDisplayed()
        composeRule.onNodeWithText("#Design").assertIsDisplayed()
        composeRule.onNodeWithText("#Motion").assertIsDisplayed()
        composeRule.onNodeWithTag("task_move_left_9001").assertIsDisplayed()
        composeRule.onNodeWithTag("task_move_right_9001").assertIsDisplayed()
        composeRule.onNodeWithText("Complete").assertIsDisplayed()
        composeRule.onNodeWithTag("sweep_completed_bar").assertDoesNotExist()

        // Tap Complete ✓ -> moves into Done, shows Completed chip & real SweepCompletedBar
        composeRule.onNodeWithTag("task_move_right_9001").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Completed").assertIsDisplayed()
        composeRule.onNodeWithTag("sweep_completed_bar").assertIsDisplayed()
        composeRule.onNodeWithText("1 completed task (3p)").assertIsDisplayed()
        composeRule.onNodeWithTag("task_move_right_9001").assertDoesNotExist()

        // Tap Sweep -> transitions to swept state with Reset demo
        composeRule.onNodeWithTag("sweep_completed_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("onboarding_preview_swept_state").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_reset_demo_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("task_card_9001").assertIsDisplayed()
        composeRule.onNodeWithText("Complete").assertIsDisplayed()
    }

    @Test
    fun page3_usesRealTaskCardAndSharedSettingsThemeControls() {
        var selectedMode = ThemeMode.AUTO
        var dynamicEnabled = false

        composeRule.setContent {
            var mode by remember { mutableStateOf(selectedMode) }
            var dynamic by remember { mutableStateOf(dynamicEnabled) }
            TraylaneTheme(
                darkTheme = mode == ThemeMode.DARK,
                dynamicColor = dynamic,
            ) {
                AppearanceOnboardingPage(
                    themeMode = mode,
                    useDynamicColor = dynamic,
                    onSelectThemeMode = {
                        mode = it
                        selectedMode = it
                    },
                    onToggleDynamicColor = {
                        dynamic = it
                        dynamicEnabled = it
                    },
                )
            }
        }

        composeRule.onNodeWithTag("task_card_9002").assertIsDisplayed().assertHasNoClickAction()
        composeRule.onNodeWithText("Refine expressive card shape morphing").assertIsDisplayed()
        composeRule.onNodeWithText("URGENT").assertIsDisplayed()
        composeRule.onNodeWithText("Today").assertIsDisplayed()
        composeRule.onNodeWithText("3p").assertIsDisplayed()
        composeRule.onNodeWithText("2/4").assertIsDisplayed()
        composeRule.onNodeWithText("#Design").assertIsDisplayed()
        composeRule.onNodeWithText("#Motion").assertIsDisplayed()

        composeRule.onNodeWithTag("onboarding_theme_mode_2").performScrollTo().performClick()
        composeRule.onNodeWithTag("onboarding_dynamic_color_row").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(ThemeMode.DARK, selectedMode)
        assertTrue(dynamicEnabled)
    }
}
