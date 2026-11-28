package com.naimr02.traylane.data

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.io.OutputStreamWriter

const val MIN_KANBAN_STAGES = 2
const val MAX_KANBAN_STAGES = 7

@Immutable
enum class WorkspaceTemplate {
    DEFAULT_BOARD,
    SPRINT_BOARD,
    MINIMAL_THREE_STAGE,
}

class KanbanRepository(
    private val columnDao: KanbanColumnDao,
    private val taskDao: TaskDao,
) {
    val columns: Flow<List<KanbanColumnEntity>> = columnDao.observeColumns()
    val tasks: Flow<List<TaskEntity>> = taskDao.observeActiveTasks()
    val archivedTasks: Flow<List<TaskEntity>> = taskDao.observeArchivedTasks()
    val archivedCount: Flow<Int> = taskDao.observeArchivedCount()

    suspend fun hasExistingColumns(): Boolean = columnDao.getColumnCount() > 0

    suspend fun seedWorkspaceTemplate(template: WorkspaceTemplate) {
        if (columnDao.getColumnCount() > 0) return

        val columnsToInsert = when (template) {
            WorkspaceTemplate.DEFAULT_BOARD -> listOf(
                KanbanColumnEntity(title = "Backlog", position = 0, accentIndex = 0, isDoneColumn = false),
                KanbanColumnEntity(title = "To Do", position = 1, accentIndex = 2, isDoneColumn = false),
                KanbanColumnEntity(title = "In Progress", position = 2, accentIndex = 1, isDoneColumn = false),
                KanbanColumnEntity(title = "Done", position = 3, accentIndex = 3, isDoneColumn = true),
            )
            WorkspaceTemplate.SPRINT_BOARD -> listOf(
                KanbanColumnEntity(title = "Backlog", position = 0, accentIndex = 0, isDoneColumn = false),
                KanbanColumnEntity(title = "Sprint Ready", position = 1, accentIndex = 8, isDoneColumn = false),
                KanbanColumnEntity(title = "In Progress", position = 2, accentIndex = 1, isDoneColumn = false, wipLimit = 3),
                KanbanColumnEntity(title = "Review", position = 3, accentIndex = 5, isDoneColumn = false),
                KanbanColumnEntity(title = "Done", position = 4, accentIndex = 3, isDoneColumn = true),
            )
            WorkspaceTemplate.MINIMAL_THREE_STAGE -> listOf(
                KanbanColumnEntity(title = "To Do", position = 0, accentIndex = 0, isDoneColumn = false),
                KanbanColumnEntity(title = "Doing", position = 1, accentIndex = 1, isDoneColumn = false),
                KanbanColumnEntity(title = "Done", position = 2, accentIndex = 3, isDoneColumn = true),
            )
        }
        columnDao.insertColumns(columnsToInsert)
    }

    suspend fun createTask(
        columnId: Long,
        title: String,
        description: String,
        priority: Priority,
        dueDateLabel: String,
        tagsCsv: String,
        subtasksJson: String = "[]",
        effortPoints: Int? = null,
        isDoneColumn: Boolean,
    ): Long {
        val existing = taskDao.getTasksForColumnSync(columnId)
        // Shift existing tasks down so the newly created task lands prominently at the top
        if (existing.isNotEmpty()) {
            val shifted = existing.mapIndexed { idx, task -> task.copy(position = idx + 1) }
            taskDao.updateTasks(shifted)
        }
        val task = TaskEntity(
            columnId = columnId,
            title = title.trim(),
            description = description.trim(),
            priority = priority,
            dueDateLabel = dueDateLabel.trim(),
            tagsCsv = normalizeTagsCsv(tagsCsv),
            subtasksJson = subtasksJson,
            effortPoints = effortPoints,
            position = 0,
            completedAt = if (isDoneColumn) System.currentTimeMillis() else null,
        )
        return taskDao.insertTask(task)
    }

    suspend fun updateTask(
        task: TaskEntity,
        targetColumnId: Long,
        title: String,
        description: String,
        priority: Priority,
        dueDateLabel: String,
        tagsCsv: String,
        subtasksJson: String,
        effortPoints: Int? = null,
        targetIsDoneColumn: Boolean,
    ) {
        val movedColumn = task.columnId != targetColumnId
        val nextPosition = if (movedColumn) {
            val targetTasks = taskDao.getTasksForColumnSync(targetColumnId)
            if (targetTasks.isNotEmpty()) {
                taskDao.updateTasks(targetTasks.mapIndexed { idx, t -> t.copy(position = idx + 1) })
            }
            0
        } else {
            task.position
        }

        val updated = task.copy(
            columnId = targetColumnId,
            title = title.trim(),
            description = description.trim(),
            priority = priority,
            dueDateLabel = dueDateLabel.trim(),
            tagsCsv = normalizeTagsCsv(tagsCsv),
            subtasksJson = subtasksJson,
            effortPoints = effortPoints,
            position = nextPosition,
            completedAt = if (targetIsDoneColumn) (task.completedAt ?: System.currentTimeMillis()) else null,
        )
        taskDao.updateTask(updated)

        if (movedColumn) {
            reindexColumnTasks(task.columnId)
        }
    }

    suspend fun moveTaskToColumn(
        taskId: Long,
        targetColumnId: Long,
        targetIsDoneColumn: Boolean,
    ): Boolean {
        val task = taskDao.getTaskById(taskId) ?: return false
        if (task.columnId == targetColumnId) return false
        val previousColumnId = task.columnId

        val targetTasks = taskDao.getTasksForColumnSync(targetColumnId)
        if (targetTasks.isNotEmpty()) {
            taskDao.updateTasks(targetTasks.mapIndexed { idx, t -> t.copy(position = idx + 1) })
        }

        taskDao.updateTask(
            task.copy(
                columnId = targetColumnId,
                position = 0,
                completedAt = if (targetIsDoneColumn) System.currentTimeMillis() else null,
            ),
        )
        reindexColumnTasks(previousColumnId)
        return true
    }

    suspend fun reorderTaskInColumn(taskId: Long, moveUp: Boolean) {
        val task = taskDao.getTaskById(taskId) ?: return
        val siblings = taskDao.getTasksForColumnSync(task.columnId).toMutableList()
        val index = siblings.indexOfFirst { it.id == taskId }
        if (index == -1) return
        val targetIndex = if (moveUp) index - 1 else index + 1
        if (targetIndex !in siblings.indices) return

        val item = siblings.removeAt(index)
        siblings.add(targetIndex, item)
        val reindexed = siblings.mapIndexed { idx, t -> t.copy(position = idx) }
        taskDao.updateTasks(reindexed)
    }

    suspend fun moveTaskToColumnAtPosition(
        taskId: Long,
        targetColumnId: Long,
        targetPosition: Int,
        targetIsDoneColumn: Boolean,
    ): Boolean {
        val task = taskDao.getTaskById(taskId) ?: return false
        val previousColumnId = task.columnId
        val targetTasks = taskDao.getTasksForColumnSync(targetColumnId)
            .filter { it.id != taskId }
            .toMutableList()
        val insertIndex = targetPosition.coerceIn(0, targetTasks.size)
        val movedTask = task.copy(
            columnId = targetColumnId,
            position = insertIndex,
            completedAt = if (targetIsDoneColumn) (task.completedAt ?: System.currentTimeMillis()) else null,
        )
        targetTasks.add(insertIndex, movedTask)
        taskDao.updateTasks(targetTasks.mapIndexed { idx, t -> t.copy(position = idx) })
        if (previousColumnId != targetColumnId) {
            reindexColumnTasks(previousColumnId)
        }
        return true
    }

    suspend fun duplicateTask(task: TaskEntity): Long {
        val siblings = taskDao.getTasksForColumnSync(task.columnId).toMutableList()
        val insertIndex = (siblings.indexOfFirst { it.id == task.id }.takeIf { it >= 0 } ?: 0) + 1
        val copyEntity = task.copy(
            id = 0L,
            title = "${task.title} (Copy)",
            position = insertIndex,
            createdAt = System.currentTimeMillis(),
        )
        val newId = taskDao.insertTask(copyEntity)
        val inserted = copyEntity.copy(id = newId)
        siblings.add(insertIndex.coerceIn(0, siblings.size), inserted)
        taskDao.updateTasks(siblings.mapIndexed { idx, t -> t.copy(position = idx) })
        return newId
    }

    suspend fun deleteTask(taskId: Long): TaskEntity? {
        val task = taskDao.getTaskById(taskId) ?: return null
        taskDao.deleteTaskById(taskId)
        reindexColumnTasks(task.columnId)
        return task
    }

    suspend fun restoreDeletedTask(task: TaskEntity): Long {
        val siblings = taskDao.getTasksForColumnSync(task.columnId).toMutableList()
        val insertIndex = task.position.coerceIn(0, siblings.size)
        val restoredId = taskDao.insertTask(task.copy(id = 0L, position = insertIndex))
        val updatedList = taskDao.getTasksForColumnSync(task.columnId).toMutableList()
        val restored = updatedList.firstOrNull { it.id == restoredId }
        if (restored != null) {
            updatedList.remove(restored)
            updatedList.add(insertIndex.coerceIn(0, updatedList.size), restored)
            taskDao.updateTasks(updatedList.mapIndexed { idx, t -> t.copy(position = idx) })
        }
        return restoredId
    }

    suspend fun sweepColumnTasks(columnId: Long): List<TaskEntity> {
        val existing = taskDao.getTasksForColumnSync(columnId)
        if (existing.size < 2) return emptyList()
        val now = System.currentTimeMillis()
        val archived = existing.map { task ->
            task.copy(
                isArchived = true,
                archivedAt = now,
            )
        }
        taskDao.updateTasks(archived)
        return archived
    }

    suspend fun restoreSweptTasks(columnId: Long, tasks: List<TaskEntity>) {
        if (tasks.isEmpty()) return
        val existing = taskDao.getTasksForColumnSync(columnId)
        val restored = tasks
            .sortedBy { it.position }
            .mapIndexed { idx, task ->
                task.copy(
                    columnId = columnId,
                    isArchived = false,
                    archivedAt = null,
                    position = existing.size + idx,
                )
            }
        taskDao.updateTasks(restored)
        reindexColumnTasks(columnId)
    }

    suspend fun restoreArchivedTask(task: TaskEntity): String? {
        val cols = columnDao.getColumnsSync()
        if (cols.isEmpty()) return null
        val targetCol = cols.firstOrNull { it.id == task.columnId } ?: cols.first()
        val targetIsDone = cols.lastOrNull()?.id == targetCol.id
        val existingActive = taskDao.getTasksForColumnSync(targetCol.id)
        if (existingActive.isNotEmpty()) {
            taskDao.updateTasks(existingActive.mapIndexed { idx, t -> t.copy(position = idx + 1) })
        }
        taskDao.updateTask(
            task.copy(
                columnId = targetCol.id,
                isArchived = false,
                archivedAt = null,
                position = 0,
                completedAt = if (targetIsDone) (task.completedAt ?: System.currentTimeMillis()) else null,
            ),
        )
        return targetCol.title
    }

    suspend fun deleteArchivedTask(taskId: Long) {
        taskDao.deleteTaskById(taskId)
    }

    suspend fun emptyArchive() {
        taskDao.deleteAllArchivedTasks()
    }

    suspend fun addColumn(title: String, accentIndex: Int? = null): Long {
        val existing = columnDao.getColumnsSync()
        if (existing.size >= MAX_KANBAN_STAGES) return -1L
        val trimmed = title.trim()
        val resolvedAccent = accentIndex ?: (existing.size % 10)
        val newCol = KanbanColumnEntity(
            title = trimmed,
            position = existing.size,
            accentIndex = resolvedAccent,
            isDoneColumn = true,
        )
        val insertedId = columnDao.insertColumn(newCol)
        syncPositionalColumnMetadata()
        return insertedId
    }

    suspend fun updateColumn(
        column: KanbanColumnEntity,
        newTitle: String,
        accentIndex: Int,
        wipLimit: Int? = column.wipLimit,
    ) {
        val trimmed = newTitle.trim()
        if (trimmed.isEmpty()) return
        val cols = columnDao.getColumnsSync()
        val isLastStage = cols.lastOrNull()?.id == column.id
        columnDao.updateColumn(
            column.copy(
                title = trimmed,
                accentIndex = accentIndex,
                isDoneColumn = isLastStage,
                wipLimit = wipLimit?.takeIf { it > 0 },
            ),
        )
    }

    suspend fun reorderColumn(columnId: Long, moveLeft: Boolean) {
        val cols = columnDao.getColumnsSync().toMutableList()
        val index = cols.indexOfFirst { it.id == columnId }
        if (index == -1) return
        val targetIndex = if (moveLeft) index - 1 else index + 1
        if (targetIndex !in cols.indices) return

        val item = cols.removeAt(index)
        cols.add(targetIndex, item)
        columnDao.updateColumns(
            cols.mapIndexed { idx, c ->
                c.copy(position = idx, isDoneColumn = idx == cols.lastIndex)
            },
        )
    }

    suspend fun reorderColumns(orderedColumnIds: List<Long>) {
        val cols = columnDao.getColumnsSync()
        if (cols.size <= 1) return
        val byId = cols.associateBy { it.id }
        val reordered = orderedColumnIds.mapNotNull { byId[it] }.toMutableList()
        // Append any columns that might not have been in the list safely
        cols.forEach { existing ->
            if (reordered.none { it.id == existing.id }) {
                reordered.add(existing)
            }
        }
        columnDao.updateColumns(
            reordered.mapIndexed { idx, c ->
                c.copy(position = idx, isDoneColumn = idx == reordered.lastIndex)
            },
        )
    }

    suspend fun deleteColumn(column: KanbanColumnEntity) {
        val cols = columnDao.getColumnsSync()
        if (cols.size <= MIN_KANBAN_STAGES) return // Keep at least MIN_KANBAN_STAGES workflow stages
        columnDao.deleteColumn(column)
        syncPositionalColumnMetadata()
    }

    private suspend fun syncPositionalColumnMetadata() {
        val cols = columnDao.getColumnsSync()
        if (cols.isNotEmpty()) {
            columnDao.updateColumns(
                cols.mapIndexed { idx, c ->
                    c.copy(position = idx, isDoneColumn = idx == cols.lastIndex)
                },
            )
        }
    }

    suspend fun exportBoardToStream(outputStream: OutputStream) = withContext(Dispatchers.IO) {
        val cols = columnDao.getColumnsSync()
        val allTasks = taskDao.getAllTasksSync()
        BufferedWriter(OutputStreamWriter(outputStream, Charsets.UTF_8)).use { writer ->
            KanbanBackupJson.writeTo(
                writer = writer,
                columns = cols,
                tasks = allTasks,
            )
            writer.flush()
        }
    }

    suspend fun parseBackupFromStream(inputStream: InputStream): BackupParseResult = withContext(Dispatchers.IO) {
        BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8)).use { reader ->
            KanbanBackupJson.decodeFromReader(reader)
        }
    }

    suspend fun exportBoardJson(): String {
        val cols = columnDao.getColumnsSync()
        val allTasks = taskDao.getAllTasksSync()
        return KanbanBackupJson.encode(columns = cols, tasks = allTasks)
    }

    suspend fun restoreBoardFromPreview(preview: BoardBackupPreview) {
        columnDao.replaceBoardData(columns = preview.columns, tasks = preview.tasks)
    }

    private suspend fun reindexColumnTasks(columnId: Long) {
        val remaining = taskDao.getTasksForColumnSync(columnId)
        if (remaining.isNotEmpty()) {
            taskDao.updateTasks(remaining.mapIndexed { idx, t -> t.copy(position = idx) })
        }
    }

    private fun normalizeTagsCsv(raw: String): String =
        raw.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString(", ")
}
