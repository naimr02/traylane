package com.naimr02.traylane

import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.naimr02.traylane.data.KanbanColumnEntity
import com.naimr02.traylane.data.Priority
import com.naimr02.traylane.data.TaskEntity
import com.naimr02.traylane.ui.components.MAX_STAGE_TITLE_LENGTH
import com.naimr02.traylane.ui.components.StageTitleInputTransformation
import com.naimr02.traylane.ui.components.TagCsvInputTransformation
import com.naimr02.traylane.ui.components.TaskEditorSheet
import com.naimr02.traylane.ui.components.normalizeTagInput
import com.naimr02.traylane.ui.screens.EditStageSheet
import com.naimr02.traylane.ui.theme.TraylaneTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Covers TextFieldState-backed inputs, the InputTransformation rules and sheet test tags.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TextFieldStateMigrationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val columns = listOf(
        KanbanColumnEntity(
            id = 1L,
            title = "To Do",
            position = 0,
            accentIndex = 0,
            isDoneColumn = false,
            wipLimit = null,
        ),
        KanbanColumnEntity(
            id = 2L,
            title = "Done",
            position = 1,
            accentIndex = 3,
            isDoneColumn = true,
            wipLimit = null,
        ),
    )

    @Test
    fun normalizeTagInput_stripsLeadingWhitespaceAndCollapsesSeparators() {
        assertEquals("design", normalizeTagInput("   design"))
        assertEquals("design, motion", normalizeTagInput("design ,  , motion"))
        assertEquals("a,b", normalizeTagInput("a,,b"))
        assertEquals("a,b", normalizeTagInput("a, ,b"))
        assertEquals("", normalizeTagInput("   "))
    }

    @Test
    fun tagCsvTransformation_normalizesTextEnteredIntoATextFieldState() {
        lateinit var state: TextFieldState
        composeRule.setContent {
            state = rememberTextFieldState()
            BasicTextField(
                state = state,
                inputTransformation = TagCsvInputTransformation,
                modifier = Modifier.testTag("tag_probe"),
            )
        }

        composeRule.onNodeWithTag("tag_probe").performClick()
        composeRule.onNodeWithTag("tag_probe").performTextInput("  design ,  , motion ")
        composeRule.runOnIdle {
            assertEquals("design, motion ", state.text.toString())
        }
    }

    @Test
    fun stageTitleTransformation_capsBufferAtMaxLength() {
        lateinit var state: TextFieldState
        composeRule.setContent {
            state = rememberTextFieldState()
            BasicTextField(
                state = state,
                inputTransformation = StageTitleInputTransformation,
                modifier = Modifier.testTag("stage_probe"),
            )
        }

        composeRule.onNodeWithTag("stage_probe").performClick()
        composeRule.onNodeWithTag("stage_probe")
            .performTextInput("A".repeat(MAX_STAGE_TITLE_LENGTH + 15))
        composeRule.runOnIdle {
            assertEquals(MAX_STAGE_TITLE_LENGTH, state.text.length)
        }
    }

    @Test
    fun taskEditorSheet_exposesTag_keepsTypedEdit_andSubmitsIt() {
        var savedTitle: String? = null
        var saveCount = 0
        val existing = TaskEntity(
            id = 21L,
            columnId = 1L,
            title = "Draft title",
            priority = Priority.MEDIUM,
            position = 0,
            createdAt = 1_700_000_000_000L,
        )

        composeRule.setContent {
            TraylaneTheme(darkTheme = false, dynamicColor = false) {
                TaskEditorSheet(
                    existingTask = existing,
                    initialColumnId = 1L,
                    columns = columns,
                    onSave = { _, title, _, _, _, _, _, _ ->
                        savedTitle = title
                        saveCount++
                    },
                    onDismiss = {},
                )
            }
        }

        composeRule.onNodeWithTag("task_editor_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("task_title_input").performTextReplacement("Refined title")
        composeRule.onNodeWithTag("task_editor_save").performClick()
        composeRule.runOnIdle {
            assertEquals("Refined title", savedTitle)
        }

        // Single-fire dismissal: a second tap on the same CTA must not save (or dismiss) again.
        composeRule.onNodeWithTag("task_editor_save").performClick()
        composeRule.runOnIdle {
            assertEquals(1, saveCount)
        }
    }

    @Test
    fun newTaskEditor_focusesTitleFieldOnceTheSheetIsExpanding() {
        composeRule.setContent {
            TraylaneTheme(darkTheme = false, dynamicColor = false) {
                TaskEditorSheet(
                    existingTask = null,
                    initialColumnId = 1L,
                    columns = columns,
                    onSave = { _, _, _, _, _, _, _, _ -> },
                    onDismiss = {},
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("task_title_input").assertIsFocused()
    }

    @Test
    fun editStageSheet_exposesTag_andAppliesTitleCapOnSave() {
        var savedTitle: String? = null

        composeRule.setContent {
            TraylaneTheme(darkTheme = false, dynamicColor = false) {
                EditStageSheet(
                    column = columns[0],
                    onSave = { title, _, _ -> savedTitle = title },
                    onDismiss = {},
                )
            }
        }

        composeRule.onNodeWithTag("edit_stage_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("edit_stage_name_input")
            .performTextReplacement("S".repeat(MAX_STAGE_TITLE_LENGTH + 8))
        // The cap is enforced in the buffer itself, not at save time.
        composeRule.onNodeWithTag("edit_stage_name_input")
            .assertTextContains("S".repeat(MAX_STAGE_TITLE_LENGTH))
        composeRule.onNodeWithTag("edit_stage_save").performScrollTo().performClick()

        composeRule.runOnIdle {
            assertEquals(MAX_STAGE_TITLE_LENGTH, savedTitle?.length)
            assertTrue(savedTitle?.isNotBlank() == true)
        }
    }
}
