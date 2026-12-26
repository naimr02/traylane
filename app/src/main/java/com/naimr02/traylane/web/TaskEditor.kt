package com.naimr02.traylane.web

import com.naimr02.traylane.data.EFFORT_POINT_OPTIONS
import com.naimr02.traylane.data.KanbanRepository
import com.naimr02.traylane.data.Priority
import com.naimr02.traylane.data.SubtaskItem
import com.naimr02.traylane.data.SubtaskJson
import com.naimr02.traylane.data.TaskEntity
import java.util.UUID

const val MAX_WEB_TITLE_LENGTH = 200
const val MAX_WEB_DESCRIPTION_LENGTH = 10_000
const val MAX_WEB_DUE_DATE_LENGTH = 40
const val MAX_WEB_TAGS = 20
const val MAX_WEB_TAG_LENGTH = 40
const val MAX_WEB_SUBTASKS = 100

private val TASK_FIELDS = setOf(
    "columnId", "title", "description", "priority", "dueDate", "tags", "subtasks", "effort",
)

/**
 * The only board changes a browser can make. Stages, the archive and backups have no counterpart
 * here, and an archived task counts as missing.
 */
class TaskEditor(private val repository: KanbanRepository) {

    suspend fun create(input: Map<String, Any?>): Long {
        input.requireOnly(TASK_FIELDS)
        val columnId = input.long("columnId")
        val title = input.line("title", MAX_WEB_TITLE_LENGTH)
        return repository.inTransaction {
            repository.createTask(
                columnId = columnId,
                title = title,
                description = if ("description" in input) input.description() else "",
                priority = if ("priority" in input) input.priority() else Priority.MEDIUM,
                dueDateLabel = if ("dueDate" in input) input.dueDate() else "",
                tagsCsv = if ("tags" in input) input.tagsCsv() else "",
                subtasksJson = if ("subtasks" in input) input.subtasksJson(emptyList()) else "[]",
                effortPoints = if ("effort" in input) input.effort() else null,
                isDoneColumn = isDoneColumn(columnId),
            )
        }
    }

    /** Changes only the fields that [input] names. */
    suspend fun update(taskId: Long, input: Map<String, Any?>) {
        input.requireOnly(TASK_FIELDS)
        repository.inTransaction {
            val task = activeTask(taskId)
            val columnId = if ("columnId" in input) input.long("columnId") else task.columnId
            repository.updateTask(
                task = task,
                targetColumnId = columnId,
                title = if ("title" in input) input.line("title", MAX_WEB_TITLE_LENGTH) else task.title,
                description = if ("description" in input) input.description() else task.description,
                priority = if ("priority" in input) input.priority() else task.priority,
                dueDateLabel = if ("dueDate" in input) input.dueDate() else task.dueDateLabel,
                tagsCsv = if ("tags" in input) input.tagsCsv() else task.tagsCsv,
                subtasksJson = if ("subtasks" in input) input.subtasksJson(task.subtasks) else task.subtasksJson,
                effortPoints = if ("effort" in input) input.effort() else task.effortPoints,
                targetIsDoneColumn = isDoneColumn(columnId),
            )
        }
    }

    /** The position counts the other tasks of the target stage; one past the end means last. */
    suspend fun move(taskId: Long, input: Map<String, Any?>) {
        input.requireOnly(setOf("columnId", "position"))
        val columnId = input.long("columnId")
        val position = input.long("position")
        if (position < 0) throw invalid("position")
        repository.inTransaction {
            activeTask(taskId)
            repository.moveTaskToColumnAtPosition(
                taskId = taskId,
                targetColumnId = columnId,
                targetPosition = position.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                targetIsDoneColumn = isDoneColumn(columnId),
            )
        }
    }

    suspend fun setSubtaskDone(taskId: Long, input: Map<String, Any?>) {
        input.requireOnly(setOf("id", "done"))
        val subtaskId = input["id"] as? String ?: throw invalid("id")
        val done = input["done"] as? Boolean ?: throw invalid("done")
        repository.inTransaction {
            val task = activeTask(taskId)
            val index = task.subtasks.indexOfFirst { it.id == subtaskId }
            if (index == -1) throw HttpException(404, "not_found")
            val subtasks = task.subtasks.mapIndexed { i, item -> if (i == index) item.copy(isDone = done) else item }
            repository.updateTask(
                task = task,
                targetColumnId = task.columnId,
                title = task.title,
                description = task.description,
                priority = task.priority,
                dueDateLabel = task.dueDateLabel,
                tagsCsv = task.tagsCsv,
                subtasksJson = SubtaskJson.encode(subtasks),
                effortPoints = task.effortPoints,
                targetIsDoneColumn = isDoneColumn(task.columnId),
            )
        }
    }

    suspend fun delete(taskId: Long) {
        repository.inTransaction {
            activeTask(taskId)
            repository.deleteTask(taskId)
        }
    }

    private suspend fun activeTask(taskId: Long): TaskEntity =
        repository.getActiveTask(taskId) ?: throw HttpException(404, "not_found")

    /** The last stage is the done stage. */
    private suspend fun isDoneColumn(columnId: Long): Boolean {
        val columns = repository.getColumns()
        if (columns.none { it.id == columnId }) throw invalid("columnId")
        return columns.last().id == columnId
    }
}

private fun invalid(field: String) = HttpException(400, "invalid_$field")

private fun Map<String, Any?>.requireOnly(fields: Set<String>) {
    if (!fields.containsAll(keys)) throw HttpException(400, "unknown_field")
}

private fun Map<String, Any?>.long(field: String): Long = this[field] as? Long ?: throw invalid(field)

private fun Any?.asLine(field: String, maxLength: Int): String {
    val text = (this as? String)?.trim() ?: throw invalid(field)
    if (text.length > maxLength || text.any { it.isISOControl() }) throw invalid(field)
    return text
}

private fun Map<String, Any?>.line(field: String, maxLength: Int): String =
    this[field].asLine(field, maxLength).ifEmpty { throw invalid(field) }

private fun Map<String, Any?>.dueDate(): String = this["dueDate"].asLine("dueDate", MAX_WEB_DUE_DATE_LENGTH)

private fun Map<String, Any?>.description(): String =
    (this["description"] as? String)?.takeIf { it.length <= MAX_WEB_DESCRIPTION_LENGTH }
        ?: throw invalid("description")

private fun Map<String, Any?>.priority(): Priority =
    Priority.entries.firstOrNull { it.name == this["priority"] } ?: throw invalid("priority")

private fun Map<String, Any?>.effort(): Int? {
    val value = this["effort"]
    val points = (value as? Long)?.toInt()
    if (value != null && (points == null || points.toLong() != value || points !in EFFORT_POINT_OPTIONS)) {
        throw invalid("effort")
    }
    return points
}

private fun Map<String, Any?>.tagsCsv(): String {
    val tags = this["tags"] as? List<*> ?: throw invalid("tags")
    if (tags.size > MAX_WEB_TAGS) throw invalid("tags")
    return tags.joinToString(", ") { tag ->
        tag.asLine("tags", MAX_WEB_TAG_LENGTH).also { if (',' in it) throw invalid("tags") }
    }
}

/** Keeps the id of a subtask in [existing]; anything else gets a new one. */
private fun Map<String, Any?>.subtasksJson(existing: List<SubtaskItem>): String {
    val items = this["subtasks"] as? List<*> ?: throw invalid("subtasks")
    if (items.size > MAX_WEB_SUBTASKS) throw invalid("subtasks")
    val unusedIds = existing.mapTo(HashSet()) { it.id }
    return SubtaskJson.encode(
        items.map { item ->
            val fields = item as? Map<*, *> ?: throw invalid("subtasks")
            val id = fields["id"]
            SubtaskItem(
                id = if (id is String && unusedIds.remove(id)) id else UUID.randomUUID().toString(),
                title = fields["title"].asLine("subtasks", MAX_WEB_TITLE_LENGTH)
                    .ifEmpty { throw invalid("subtasks") },
                isDone = fields["done"] as? Boolean ?: throw invalid("subtasks"),
            )
        },
    )
}
