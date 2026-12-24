package com.naimr02.traylane

import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.naimr02.traylane.ui.components.PredictiveBackDismissHandler
import com.naimr02.traylane.ui.components.PredictiveBackMotion
import com.naimr02.traylane.ui.theme.TraylaneTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Covers when a custom surface claims the back gesture and how it follows, commits and cancels. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PredictiveBackDismissTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val motion = PredictiveBackMotion()
    private var enabled by mutableStateOf(true)
    private var dismissCount = 0

    private val dispatcher get() = composeRule.activity.onBackPressedDispatcher

    private fun setContent() {
        composeRule.setContent {
            TraylaneTheme(darkTheme = false, dynamicColor = false) {
                PredictiveBackDismissHandler(enabled = enabled, motion = motion) { dismissCount++ }
            }
        }
    }

    private fun gesture(progress: Float) = BackEventCompat(0f, 0f, progress, BackEventCompat.EDGE_LEFT)

    private fun onUi(block: () -> Unit) {
        composeRule.runOnUiThread(block)
        composeRule.waitForIdle()
    }

    @Test
    fun disabledSurface_leavesBackToTheSystem() {
        enabled = false
        setContent()

        composeRule.runOnIdle { assertFalse(dispatcher.hasEnabledCallbacks()) }
    }

    @Test
    fun committedGesture_followsProgressThenDismisses() {
        setContent()

        onUi { dispatcher.dispatchOnBackStarted(gesture(0f)) }
        onUi { dispatcher.dispatchOnBackProgressed(gesture(0.5f)) }
        assertEquals(0.5f, motion.progress.value, 0.001f)
        assertEquals(0, dismissCount)

        onUi { dispatcher.onBackPressed() }
        assertEquals(1, dismissCount)
    }

    @Test
    fun cancelledGesture_returnsToRestWithoutDismissing() {
        setContent()

        onUi { dispatcher.dispatchOnBackStarted(gesture(0f)) }
        onUi { dispatcher.dispatchOnBackProgressed(gesture(0.5f)) }
        onUi { dispatcher.dispatchOnBackCancelled() }

        assertEquals(0, dismissCount)
        assertEquals(0f, motion.progress.value, 0.01f)
        composeRule.runOnIdle { assertTrue(dispatcher.hasEnabledCallbacks()) }
    }
}
