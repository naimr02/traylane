package com.naimr02.traylane.web

import android.util.JsonWriter
import com.naimr02.traylane.data.KanbanColumnEntity
import com.naimr02.traylane.data.TaskEntity
import java.io.StringWriter

/** The board as the web page reads it. Archived tasks are never included. */
object BoardJson {
    fun encode(
        columns: List<KanbanColumnEntity>,
        tasks: List<TaskEntity>,
        authRequired: Boolean,
        readOnly: Boolean,
    ): String {
        val byColumn = tasks.filterNot { it.isArchived }.groupBy { it.columnId }
        val out = StringWriter()
        JsonWriter(out).use { json ->
            json.beginObject()
            json.name("readOnly").value(readOnly)
            json.name("authRequired").value(authRequired)
            json.name("columns").beginArray()
            columns.sortedBy { it.position }.forEach { column ->
                json.beginObject()
                json.name("id").value(column.id)
                json.name("title").value(column.title)
                json.name("accentIndex").value(column.accentIndex.toLong())
                json.name("isDone").value(column.isDoneColumn)
                json.name("wipLimit")
                val wipLimit = column.wipLimit
                if (wipLimit == null) json.nullValue() else json.value(wipLimit.toLong())
                json.name("tasks").beginArray()
                byColumn[column.id].orEmpty().sortedBy { it.position }.forEach { json.task(it) }
                json.endArray()
                json.endObject()
            }
            json.endArray()
            json.endObject()
        }
        return out.toString()
    }

    private fun JsonWriter.task(task: TaskEntity) {
        beginObject()
        name("id").value(task.id)
        name("title").value(task.title)
        name("description").value(task.description)
        name("priority").value(task.priority.name)
        name("dueDate").value(task.dueDateLabel)
        name("tags").beginArray()
        task.tagList.forEach { value(it) }
        endArray()
        name("subtasks").beginArray()
        task.subtasks.forEach { subtask ->
            beginObject()
            name("id").value(subtask.id)
            name("title").value(subtask.title)
            name("done").value(subtask.isDone)
            endObject()
        }
        endArray()
        name("effort")
        val effort = task.effortPoints
        if (effort == null) nullValue() else value(effort.toLong())
        endObject()
    }
}
