package com.naimr02.traylane

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import com.naimr02.traylane.ui.components.ExpressiveConnectedButtonGroup
import com.naimr02.traylane.ui.components.ExpressiveToast
import com.naimr02.traylane.ui.components.ExpressiveToastHost
import com.naimr02.traylane.ui.components.ExpressiveToastKind
import com.naimr02.traylane.ui.components.stageTaskCountLabel
import com.naimr02.traylane.ui.theme.TraylaneTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Covers the single bottom toast queue, singular/plural task counts, and the Selected
 * accessibility state on the stock M3E ButtonGroup toggles.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExpressiveComponentsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var toast by mutableStateOf<ExpressiveToast?>(null)

    @Test
    fun expressiveToastHost_singleQueueReplacesPreviousToast_andUndoFiresOnce() {
        var undoCount = 0
        val created = ExpressiveToast(
            message = "Task created",
            detail = "Refine card shape",
            kind = ExpressiveToastKind.Positive,
            nonce = 1L,
        )
        val deleted = ExpressiveToast(
            message = "Task deleted",
            detail = "Test task",
            kind = ExpressiveToastKind.Destructive,
            actionLabel = "Undo",
            onAction = { undoCount++ },
            nonce = 2L,
        )

        toast = created
        composeRule.setContent {
            TraylaneTheme(darkTheme = false, dynamicColor = false) {
                ExpressiveToastHost(
                    toast = toast,
                    onDismiss = { toast = null },
                    autoDismissMillis = 0L,
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Task created").assertIsDisplayed()
        composeRule.onAllNodesWithTag("expressive_toast_host").assertCountEquals(1)

        // A second, unrelated toast must replace — never stack on top of — the first one.
        composeRule.runOnUiThread { toast = deleted }
        composeRule.waitForIdle()

        composeRule.onAllNodesWithTag("expressive_toast_host").assertCountEquals(1)
        composeRule.onNodeWithText("Task deleted").assertIsDisplayed()
        composeRule.onNodeWithText("Task created").assertDoesNotExist()

        composeRule.onNodeWithTag("expressive_toast_undo").performClick()
        composeRule.waitForIdle()

        assertEquals(1, undoCount)
    }

    @Test
    fun stageTaskCountLabel_rendersOneTaskVersusManyTasks() {
        composeRule.setContent {
            TraylaneTheme(darkTheme = false, dynamicColor = false) {
                Column {
                    Text(text = stageTaskCountLabel(1), modifier = Modifier.testTag("count_one"))
                    Text(text = stageTaskCountLabel(2), modifier = Modifier.testTag("count_two"))
                }
            }
        }

        composeRule.onNodeWithTag("count_one").assertTextEquals("1 task")
        composeRule.onNodeWithTag("count_two").assertTextEquals("2 tasks")
    }

    @Test
    fun cardDensitySelector_exposesSelectedSemanticsOnUnifiedConnectedGroup() {
        composeRule.setContent {
            TraylaneTheme(darkTheme = false, dynamicColor = false) {
                Box(modifier = Modifier.width(400.dp)) {
                    ExpressiveConnectedButtonGroup(
                        items = listOf("Cozy", "Compact"),
                        selectedItem = "Cozy",
                        onSelect = { },
                        labelProvider = { it },
                        iconProvider = { Icons.Outlined.ViewAgenda },
                        testTagPrefix = "card_density",
                        role = Role.RadioButton,
                    )
                }
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithTag("card_density_0")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))
        composeRule.onNodeWithTag("card_density_1")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, false))

        // Both segments stretch evenly across the full container width (50% / 50%).
        val firstWidth = composeRule.onNodeWithTag("card_density_0").getUnclippedBoundsInRoot().width
        val secondWidth = composeRule.onNodeWithTag("card_density_1").getUnclippedBoundsInRoot().width
        assertTrue(firstWidth.value > 140f)
        assertTrue(secondWidth.value > 140f)
        assertTrue(kotlin.math.abs(firstWidth.value - secondWidth.value) < 2f)
    }
}
