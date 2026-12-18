package com.naimr02.traylane

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import androidx.window.core.layout.WindowSizeClass
import com.naimr02.traylane.data.BackupParseError
import com.naimr02.traylane.data.BackupParseResult
import com.naimr02.traylane.data.KanbanBackupJson
import com.naimr02.traylane.data.KanbanColumnEntity
import com.naimr02.traylane.data.Priority
import com.naimr02.traylane.data.SubtaskItem
import com.naimr02.traylane.data.SubtaskJson
import com.naimr02.traylane.data.TaskEntity
import com.naimr02.traylane.ui.BoardPulseSnapshot
import com.naimr02.traylane.ui.KanbanColumnWithTasks
import com.naimr02.traylane.ui.screens.BoardLayoutMode
import com.naimr02.traylane.ui.screens.boardLayoutModeFor
import com.naimr02.traylane.ui.components.BoardPulseContent
import com.naimr02.traylane.ui.components.ExpressiveConnectedButtonGroup
import com.naimr02.traylane.ui.components.TaskCard
import com.naimr02.traylane.ui.components.highlightedTaskCardColor
import com.naimr02.traylane.ui.components.kanbanColumnContainerColor
import com.naimr02.traylane.ui.components.restingTaskCardColor
import com.naimr02.traylane.ui.components.taskCardContainerTarget
import com.naimr02.traylane.ui.components.taskCardHairlineColor
import com.naimr02.traylane.ui.components.TaskEditorContent
import com.naimr02.traylane.ui.theme.TraylaneTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import kotlin.math.abs

/**
 * Covers the unified card density selector, adaptive breakpoints and inline panes, TaskCard
 * accessibility action labels, and a full offline JSON backup round-trip with graceful failure.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdaptiveBoardAndBackupTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun cardDensitySelector_isFullWidthGroupWithSelectedSemantics() {
        composeRule.setContent {
            TraylaneTheme(darkTheme = true, dynamicColor = false) {
                Box(modifier = Modifier.width(360.dp)) {
                    ExpressiveConnectedButtonGroup(
                        items = listOf("Cozy", "Compact"),
                        selectedItem = "Compact",
                        onSelect = { },
                        labelProvider = { it },
                        testTagPrefix = "card_density",
                        role = Role.RadioButton,
                    )
                }
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithTag("card_density_1")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))
        composeRule.onNodeWithTag("card_density_0")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, false))

        val firstBounds = composeRule.onNodeWithTag("card_density_0").getUnclippedBoundsInRoot()
        val secondBounds = composeRule.onNodeWithTag("card_density_1").getUnclippedBoundsInRoot()
        assertTrue(firstBounds.width.value > 140f)
        assertTrue(abs(firstBounds.width.value - secondBounds.width.value) < 2f)
    }

    @Test
    fun adaptiveBreakpoints_mapCompactMediumAndExpandedWidths() {
        assertEquals(
            BoardLayoutMode.COMPACT,
            boardLayoutModeFor(WindowSizeClass.compute(400f, 900f)),
        )
        assertEquals(
            BoardLayoutMode.MEDIUM,
            boardLayoutModeFor(WindowSizeClass.compute(700f, 900f)),
        )
        assertEquals(
            BoardLayoutMode.EXPANDED,
            boardLayoutModeFor(WindowSizeClass.compute(1200f, 900f)),
        )
    }

    @Test
    fun adaptivePanes_renderInlineEditorAndBoardPulseContent() {
        val column = KanbanColumnEntity(id = 1L, title = "To Do", position = 0)
        val columnWithTasks = KanbanColumnWithTasks(column = column, tasks = emptyList(), totalTaskCount = 0)

        composeRule.setContent {
            TraylaneTheme(darkTheme = false, dynamicColor = false) {
                Box(modifier = Modifier.width(600.dp)) {
                    TaskEditorContent(
                        existingTask = null,
                        initialColumnId = 1L,
                        columns = listOf(column),
                        onSave = { _, _, _, _, _, _, _, _ -> },
                        onDismiss = { },
                        modifier = Modifier.testTag("task_editor_pane"),
                    )
                }
                Box(modifier = Modifier.width(600.dp)) {
                    BoardPulseContent(
                        columns = listOf(columnWithTasks),
                        pulse = BoardPulseSnapshot(),
                        onSelectTaskStage = { _, _ -> },
                        onDismiss = { },
                        modifier = Modifier.testTag("board_pulse_pane"),
                    )
                }
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithTag("task_editor_pane").assertIsDisplayed()
        composeRule.onNodeWithTag("board_pulse_pane").assertIsDisplayed()
        composeRule.onNodeWithTag("task_title_input").assertIsDisplayed()
    }

    @Test
    fun taskCard_exposesEditAndQuickActionsClickLabels() {
        val task = TaskEntity(
            id = 42L,
            columnId = 1L,
            title = "Accessible card",
            priority = Priority.HIGH,
        )

        composeRule.setContent {
            TraylaneTheme(darkTheme = false, dynamicColor = false) {
                TaskCard(
                    task = task,
                    isDoneColumn = false,
                    columnAccentIndex = 0,
                    nextColumnIsDone = false,
                    nextColumnAccentIndex = 1,
                    isEmphasized = false,
                    canMoveLeft = false,
                    canMoveRight = true,
                    onEdit = { },
                    onLongPress = { },
                    onMoveLeft = { },
                    onMoveRight = { },
                )
            }
        }

        composeRule.waitForIdle()

        val config = composeRule.onNodeWithTag("task_card_42").fetchSemanticsNode().config
        assertEquals("Edit task", config[SemanticsActions.OnClick].label)
        assertEquals("Quick actions", config[SemanticsActions.OnLongClick].label)
    }

    @Test
    fun offlineJsonBackup_roundTripsEveryField_andFailsGracefullyOnMalformedInput() {
        val columns = listOf(
            KanbanColumnEntity(id = 1L, title = "Backlog", position = 0, accentIndex = 2, wipLimit = 4),
            KanbanColumnEntity(id = 2L, title = "Done", position = 1, accentIndex = 3, isDoneColumn = true),
        )
        val tasks = listOf(
            TaskEntity(
                id = 7L,
                columnId = 1L,
                title = "Round trip",
                description = "Every field survives",
                priority = Priority.URGENT,
                dueDateLabel = "Tomorrow",
                tagsCsv = "Design,Motion",
                subtasksJson = SubtaskJson.encode(
                    listOf(SubtaskItem("s1", "Write", true), SubtaskItem("s2", "Verify", false)),
                ),
                effortPoints = 8,
                position = 0,
                createdAt = 1_700_000_000_000L,
            ),
            TaskEntity(
                id = 8L,
                columnId = 2L,
                title = "Archived",
                priority = Priority.LOW,
                position = 0,
                createdAt = 1_700_000_001_000L,
                completedAt = 1_700_000_002_000L,
                isArchived = true,
                archivedAt = 1_700_000_003_000L,
            ),
        )

        val out = ByteArrayOutputStream()
        BufferedWriter(OutputStreamWriter(out, Charsets.UTF_8)).use { writer ->
            KanbanBackupJson.writeTo(writer, columns, tasks, exportedAt = 1_700_000_009_000L)
        }

        val result = BufferedReader(
            InputStreamReader(ByteArrayInputStream(out.toByteArray()), Charsets.UTF_8),
        ).use { reader -> KanbanBackupJson.decodeFromReader(reader) }

        assertTrue(result is BackupParseResult.Success)
        val preview = (result as BackupParseResult.Success).preview
        assertEquals(2, preview.columns.size)
        assertEquals(4, preview.columns[0].wipLimit)
        assertTrue(preview.columns[1].isDoneColumn)
        assertEquals(2, preview.tasks.size)
        assertEquals(Priority.URGENT, preview.tasks[0].priority)
        assertEquals("Design,Motion", preview.tasks[0].tagsCsv)
        assertEquals(8, preview.tasks[0].effortPoints)
        assertEquals(2, preview.tasks[0].subtasks.size)
        assertTrue(preview.tasks[0].subtasks[0].isDone)
        assertTrue(preview.tasks[1].isArchived)
        assertEquals(1_700_000_003_000L, preview.tasks[1].archivedAt)

        val malformed = KanbanBackupJson.decode("{ definitely not a board }")
        assertTrue(malformed is BackupParseResult.Error)
        assertEquals(BackupParseError.InvalidJson, (malformed as BackupParseResult.Error).error)
    }

    @Test
    fun restingTaskCard_isOpaqueAndLighterThanColumn_inLightTheme() {
        var resting: Color? = null
        var column: Color? = null
        var highlight: Color? = null
        var hairline: Color? = null

        composeRule.setContent {
            TraylaneTheme(darkTheme = false, dynamicColor = false) {
                resting = restingTaskCardColor(isDark = false)
                column = kanbanColumnContainerColor()
                highlight = highlightedTaskCardColor()
                hairline = taskCardHairlineColor(isDark = false)
            }
        }
        composeRule.waitForIdle()

        val restingColor = requireNotNull(resting)
        val columnColor = requireNotNull(column)
        val highlightColor = requireNotNull(highlight)

        assertEquals(1f, restingColor.alpha)
        assertEquals(1f, highlightColor.alpha)
        assertTrue(restingColor != columnColor)
        assertTrue(restingColor.luminance() > columnColor.luminance())
        assertTrue(highlightColor != restingColor)
        assertTrue(requireNotNull(hairline).alpha > 0f)
    }

    @Test
    fun restingTaskCard_isOpaqueAndElevatedAboveColumn_inDarkTheme() {
        var resting: Color? = null
        var column: Color? = null
        var highlight: Color? = null

        composeRule.setContent {
            TraylaneTheme(darkTheme = true, dynamicColor = false) {
                resting = restingTaskCardColor(isDark = true)
                column = kanbanColumnContainerColor()
                highlight = highlightedTaskCardColor()
            }
        }
        composeRule.waitForIdle()

        val restingColor = requireNotNull(resting)
        val columnColor = requireNotNull(column)

        assertEquals(1f, restingColor.alpha)
        assertEquals(1f, requireNotNull(highlight).alpha)
        assertTrue(restingColor != columnColor)
        // Dark mode: the card must be the *lighter* tonal step, never surfaceContainerLowest.
        assertTrue(restingColor.luminance() > columnColor.luminance())
    }

    @Test
    fun taskCard_cooldownSettlesOnTheSameOpaqueRestingFillAsAColdCard() {
        val emphasized = mutableStateOf(true)
        var animated: Color? = null
        var resting: Color? = null
        var column: Color? = null

        composeRule.setContent {
            TraylaneTheme(darkTheme = true, dynamicColor = false) {
                val restingColor = restingTaskCardColor(isDark = true)
                resting = restingColor
                column = kanbanColumnContainerColor()
                val color by animateColorAsState(
                    targetValue = taskCardContainerTarget(
                        isEmphasized = emphasized.value,
                        isDoneColumn = false,
                        restingColor = restingColor,
                        highlightColor = highlightedTaskCardColor(),
                        doneColor = restingColor,
                    ),
                    label = "task_card_cooldown_regression",
                )
                animated = color
            }
        }
        composeRule.mainClock.advanceTimeBy(2_000)
        composeRule.waitForIdle()
        assertTrue(requireNotNull(animated) != requireNotNull(resting))

        composeRule.runOnUiThread { emphasized.value = false }
        composeRule.mainClock.advanceTimeBy(5_000)
        composeRule.waitForIdle()

        val settled = requireNotNull(animated)
        // Cold-start card and post-cooldown card resolve to exactly the same opaque fill.
        assertEquals(requireNotNull(resting), settled)
        assertEquals(1f, settled.alpha)
        assertTrue(settled.luminance() > requireNotNull(column).luminance())
    }
}
