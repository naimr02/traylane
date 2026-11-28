package com.naimr02.traylane

import com.naimr02.traylane.data.TaskEntity
import com.naimr02.traylane.ui.components.shouldShowDueDateChip
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskCardDueChipTest {

    @Test
    fun dueChip_followsCompletionState_notDueDateLabelText() {
        val unfinishedTaskWithCompletedLabel = TaskEntity(
            columnId = 1L,
            title = "Unfinished task whose due label reads Completed",
            dueDateLabel = "Completed",
            completedAt = null,
        )
        assertTrue(shouldShowDueDateChip(unfinishedTaskWithCompletedLabel, isDoneColumn = true))
        assertTrue(shouldShowDueDateChip(unfinishedTaskWithCompletedLabel, isDoneColumn = false))

        val completedTask = TaskEntity(
            columnId = 1L,
            title = "Completed task",
            dueDateLabel = "Completed",
            completedAt = 1_700_000_000_000L,
        )
        assertFalse(shouldShowDueDateChip(completedTask, isDoneColumn = true))

        val taskWithoutDueDate = TaskEntity(
            columnId = 1L,
            title = "No due date",
            dueDateLabel = "",
            completedAt = null,
        )
        assertFalse(shouldShowDueDateChip(taskWithoutDueDate, isDoneColumn = false))
    }
}
