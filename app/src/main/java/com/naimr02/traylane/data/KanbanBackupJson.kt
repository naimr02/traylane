package com.naimr02.traylane.data

import android.util.JsonReader
import android.util.JsonToken
import android.util.JsonWriter
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.CancellationException
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.EOFException
import java.io.StringReader
import java.io.StringWriter

@Immutable
data class BoardBackupPreview(
    val exportedAt: Long,
    val columns: List<KanbanColumnEntity>,
    val tasks: List<TaskEntity>,
)

sealed interface BackupParseResult {
    data class Success(val preview: BoardBackupPreview) : BackupParseResult
    data class Error(val error: BackupParseError) : BackupParseResult
}

/** Reasons a backup can be rejected; the UI layer maps each one to a localized message. */
sealed interface BackupParseError {
    data object EmptyFile : BackupParseError
    data object InvalidJson : BackupParseError
    data object NotTraylaneBackup : BackupParseError
    data class UnsupportedSchemaVersion(val schemaVersion: Int) : BackupParseError
    data object MissingStages : BackupParseError
    data class TooFewStages(val minimumStages: Int) : BackupParseError
}

object KanbanBackupJson {
    private const val APP_NAME = "Traylane"
    private const val SCHEMA_VERSION = 1

    private data class RawTaskRecord(
        val columnId: Long?,
        val title: String,
        val description: String,
        val priority: Priority,
        val dueDateLabel: String,
        val tagsCsv: String,
        val subtasksJson: String,
        val effortPoints: Int?,
        val position: Int,
        val createdAt: Long,
        val completedAt: Long?,
        val isArchived: Boolean,
        val archivedAt: Long?,
    )

    fun encode(
        columns: List<KanbanColumnEntity>,
        tasks: List<TaskEntity>,
        exportedAt: Long = System.currentTimeMillis(),
    ): String {
        val stringWriter = StringWriter()
        BufferedWriter(stringWriter).use { buffered ->
            writeTo(
                writer = buffered,
                columns = columns,
                tasks = tasks,
                exportedAt = exportedAt,
            )
        }
        return stringWriter.toString()
    }

    fun writeTo(
        writer: BufferedWriter,
        columns: List<KanbanColumnEntity>,
        tasks: List<TaskEntity>,
        exportedAt: Long = System.currentTimeMillis(),
    ) {
        val json = JsonWriter(writer).apply {
            setIndent("  ")
        }
        json.beginObject()
        json.name("app").value(APP_NAME)
        json.name("schemaVersion").value(SCHEMA_VERSION)
        json.name("exportedAt").value(exportedAt)

        json.name("columns").beginArray()
        columns.sortedBy { it.position }.forEach { col ->
            json.beginObject()
            json.name("id").value(col.id)
            json.name("title").value(col.title)
            json.name("position").value(col.position)
            json.name("accentIndex").value(col.accentIndex)
            json.name("isDoneColumn").value(col.isDoneColumn)
            if (col.wipLimit != null) {
                json.name("wipLimit").value(col.wipLimit)
            }
            json.endObject()
        }
        json.endArray()

        json.name("tasks").beginArray()
        tasks.forEach { task ->
            json.beginObject()
            json.name("columnId").value(task.columnId)
            json.name("title").value(task.title)
            json.name("description").value(task.description)
            json.name("priority").value(task.priority.name)
            json.name("dueDateLabel").value(task.dueDateLabel)
            json.name("tagsCsv").value(task.tagsCsv)
            json.name("subtasksJson").value(task.subtasksJson)
            if (task.effortPoints != null) {
                json.name("effortPoints").value(task.effortPoints)
            }
            json.name("position").value(task.position)
            json.name("createdAt").value(task.createdAt)
            json.name("completedAt")
            if (task.completedAt != null) {
                json.value(task.completedAt)
            } else {
                json.nullValue()
            }
            json.name("isArchived").value(task.isArchived)
            if (task.archivedAt != null) {
                json.name("archivedAt").value(task.archivedAt)
            }
            json.endObject()
        }
        json.endArray()
        json.endObject()
        json.flush()
    }

    fun decode(rawJson: String): BackupParseResult {
        if (rawJson.isBlank()) {
            return BackupParseResult.Error(BackupParseError.EmptyFile)
        }
        return BufferedReader(StringReader(rawJson)).use { reader ->
            decodeFromReader(reader)
        }
    }

    fun decodeFromReader(reader: BufferedReader): BackupParseResult {
        var startedRootObject = false
        return try {
            val json = JsonReader(reader)
            val firstToken = try {
                json.peek()
            } catch (_: EOFException) {
                return BackupParseResult.Error(BackupParseError.EmptyFile)
            }
            if (firstToken == JsonToken.END_DOCUMENT) {
                return BackupParseResult.Error(BackupParseError.EmptyFile)
            }

            var appName = ""
            var schemaVersion = -1
            var exportedAt = System.currentTimeMillis()
            var hasColumnsField = false
            val parsedColumns = mutableListOf<KanbanColumnEntity>()
            val rawTasks = mutableListOf<RawTaskRecord>()

            json.beginObject()
            startedRootObject = true
            while (json.hasNext()) {
                when (json.nextName()) {
                    "app" -> appName = readStringOrDefault(json, "")
                    "schemaVersion" -> schemaVersion = readIntOrNull(json) ?: -1
                    "exportedAt" -> exportedAt = readLongOrNull(json) ?: System.currentTimeMillis()
                    "columns" -> {
                        if (json.peek() == JsonToken.NULL) {
                            json.skipValue()
                        } else {
                            hasColumnsField = true
                            parseColumnsArray(json, parsedColumns)
                        }
                    }
                    "tasks" -> {
                        if (json.peek() == JsonToken.NULL) {
                            json.skipValue()
                        } else {
                            parseTasksArray(json, rawTasks)
                        }
                    }
                    else -> json.skipValue()
                }
            }
            json.endObject()

            if (appName != APP_NAME) {
                return BackupParseResult.Error(BackupParseError.NotTraylaneBackup)
            }
            if (schemaVersion < 1 || schemaVersion > SCHEMA_VERSION) {
                return BackupParseResult.Error(BackupParseError.UnsupportedSchemaVersion(schemaVersion))
            }
            if (!hasColumnsField) {
                return BackupParseResult.Error(BackupParseError.MissingStages)
            }
            if (parsedColumns.size < MIN_KANBAN_STAGES) {
                return BackupParseResult.Error(BackupParseError.TooFewStages(MIN_KANBAN_STAGES))
            }

            val boundedColumns = parsedColumns
                .sortedBy { it.position }
                .take(MAX_KANBAN_STAGES)
                .mapIndexed { idx, col -> col.copy(position = idx) }
            val validColumnIds = boundedColumns.map { it.id }.toSet()
            val fallbackColumnId = boundedColumns.first().id

            val parsedTasks = rawTasks.map { raw ->
                val resolvedColumnId = if (raw.columnId != null && raw.columnId in validColumnIds) {
                    raw.columnId
                } else {
                    fallbackColumnId
                }
                TaskEntity(
                    columnId = resolvedColumnId,
                    title = raw.title,
                    description = raw.description,
                    priority = raw.priority,
                    dueDateLabel = raw.dueDateLabel,
                    tagsCsv = raw.tagsCsv,
                    subtasksJson = raw.subtasksJson,
                    effortPoints = raw.effortPoints,
                    position = raw.position,
                    createdAt = raw.createdAt,
                    completedAt = raw.completedAt,
                    isArchived = raw.isArchived,
                    archivedAt = raw.archivedAt,
                )
            }

            BackupParseResult.Success(
                BoardBackupPreview(
                    exportedAt = exportedAt,
                    columns = boundedColumns,
                    tasks = parsedTasks,
                ),
            )
        } catch (_: EOFException) {
            if (!startedRootObject) {
                BackupParseResult.Error(BackupParseError.EmptyFile)
            } else {
                BackupParseResult.Error(BackupParseError.InvalidJson)
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            BackupParseResult.Error(BackupParseError.InvalidJson)
        }
    }

    private fun parseColumnsArray(
        json: JsonReader,
        out: MutableList<KanbanColumnEntity>,
    ) {
        json.beginArray()
        var index = 0
        while (json.hasNext()) {
            if (json.peek() != JsonToken.BEGIN_OBJECT) {
                json.skipValue()
                index++
                continue
            }
            var id = (index + 1).toLong()
            var title = ""
            var position = index
            var accentIndex = index % 10
            var isDone = false
            var wipLimit: Int? = null

            json.beginObject()
            while (json.hasNext()) {
                when (json.nextName()) {
                    "id" -> id = readLongOrNull(json) ?: id
                    "title" -> title = readStringOrDefault(json, "").trim()
                    "position" -> position = readIntOrNull(json) ?: position
                    "accentIndex" -> accentIndex = readIntOrNull(json) ?: accentIndex
                    "isDoneColumn" -> isDone = readBooleanOrDefault(json, false)
                    "wipLimit" -> wipLimit = readIntOrNull(json)?.takeIf { it > 0 }
                    else -> json.skipValue()
                }
            }
            json.endObject()

            if (title.isNotEmpty()) {
                out.add(
                    KanbanColumnEntity(
                        id = id,
                        title = title,
                        position = position,
                        accentIndex = accentIndex,
                        isDoneColumn = isDone,
                        wipLimit = wipLimit,
                    ),
                )
            }
            index++
        }
        json.endArray()
    }

    private fun parseTasksArray(
        json: JsonReader,
        out: MutableList<RawTaskRecord>,
    ) {
        val defaultNow = System.currentTimeMillis()
        json.beginArray()
        var index = 0
        while (json.hasNext()) {
            if (json.peek() != JsonToken.BEGIN_OBJECT) {
                json.skipValue()
                index++
                continue
            }
            var columnId: Long? = null
            var title = ""
            var description = ""
            var priority = Priority.MEDIUM
            var dueDateLabel = ""
            var tagsCsv = ""
            var rawSubtasksJson = "[]"
            var effortPoints: Int? = null
            var position = index
            var createdAt = defaultNow
            var completedAt: Long? = null
            var isArchived = false
            var archivedAt: Long? = null

            json.beginObject()
            while (json.hasNext()) {
                when (json.nextName()) {
                    "columnId" -> columnId = readLongOrNull(json)
                    "title" -> title = readStringOrDefault(json, "").trim()
                    "description" -> description = readStringOrDefault(json, "")
                    "priority" -> {
                        val name = readStringOrDefault(json, Priority.MEDIUM.name)
                        priority = Priority.entries.firstOrNull { it.name == name } ?: Priority.MEDIUM
                    }
                    "dueDateLabel" -> dueDateLabel = readStringOrDefault(json, "")
                    "tagsCsv" -> tagsCsv = readStringOrDefault(json, "")
                    "subtasksJson" -> rawSubtasksJson = readStringOrDefault(json, "[]")
                    "effortPoints" -> effortPoints = readIntOrNull(json)?.takeIf { it > 0 }
                    "position" -> position = readIntOrNull(json) ?: position
                    "createdAt" -> createdAt = readLongOrNull(json) ?: defaultNow
                    "completedAt" -> completedAt = readLongOrNull(json)
                    "isArchived" -> isArchived = readBooleanOrDefault(json, false)
                    "archivedAt" -> archivedAt = readLongOrNull(json)
                    else -> json.skipValue()
                }
            }
            json.endObject()

            if (title.isNotEmpty()) {
                val safeSubtasksJson = SubtaskJson.encode(SubtaskJson.decode(rawSubtasksJson))
                out.add(
                    RawTaskRecord(
                        columnId = columnId,
                        title = title,
                        description = description,
                        priority = priority,
                        dueDateLabel = dueDateLabel,
                        tagsCsv = tagsCsv,
                        subtasksJson = safeSubtasksJson,
                        effortPoints = effortPoints,
                        position = position,
                        createdAt = createdAt,
                        completedAt = completedAt,
                        isArchived = isArchived,
                        archivedAt = if (isArchived) archivedAt else null,
                    ),
                )
            }
            index++
        }
        json.endArray()
    }

    private fun readStringOrDefault(json: JsonReader, default: String): String {
        return when (json.peek()) {
            JsonToken.NULL -> {
                json.skipValue()
                default
            }
            JsonToken.STRING, JsonToken.NUMBER -> json.nextString()
            JsonToken.BOOLEAN -> json.nextBoolean().toString()
            else -> {
                json.skipValue()
                default
            }
        }
    }

    private fun readIntOrNull(json: JsonReader): Int? {
        return when (json.peek()) {
            JsonToken.NULL -> {
                json.skipValue()
                null
            }
            JsonToken.NUMBER -> json.nextInt()
            JsonToken.STRING -> json.nextString().toIntOrNull()
            else -> {
                json.skipValue()
                null
            }
        }
    }

    private fun readLongOrNull(json: JsonReader): Long? {
        return when (json.peek()) {
            JsonToken.NULL -> {
                json.skipValue()
                null
            }
            JsonToken.NUMBER -> json.nextLong()
            JsonToken.STRING -> json.nextString().toLongOrNull()
            else -> {
                json.skipValue()
                null
            }
        }
    }

    private fun readBooleanOrDefault(json: JsonReader, default: Boolean): Boolean {
        return when (json.peek()) {
            JsonToken.NULL -> {
                json.skipValue()
                default
            }
            JsonToken.BOOLEAN -> json.nextBoolean()
            JsonToken.STRING -> json.nextString().toBooleanStrictOrNull() ?: default
            else -> {
                json.skipValue()
                default
            }
        }
    }
}
