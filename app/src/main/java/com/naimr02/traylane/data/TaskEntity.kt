package com.naimr02.traylane.data

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import org.json.JSONArray
import org.json.JSONObject

@Immutable
data class SubtaskItem(
    val id: String,
    val title: String,
    val isDone: Boolean = false,
)

object SubtaskJson {
    fun decode(raw: String): List<SubtaskItem> {
        if (raw.isBlank() || raw == "[]") return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val title = obj.optString("title", "").trim()
                    if (title.isNotEmpty()) {
                        add(
                            SubtaskItem(
                                id = obj.optString("id", "sub_$i"),
                                title = title,
                                isDone = obj.optBoolean("isDone", false),
                            ),
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encode(items: List<SubtaskItem>): String {
        if (items.isEmpty()) return "[]"
        val array = JSONArray()
        items.forEach { item ->
            val trimmed = item.title.trim()
            if (trimmed.isNotEmpty()) {
                array.put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("title", trimmed)
                        put("isDone", item.isDone)
                    },
                )
            }
        }
        return array.toString()
    }
}

val EFFORT_POINT_OPTIONS: List<Int?> = listOf(null, 1, 2, 3, 5, 8)

@Immutable
@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = KanbanColumnEntity::class,
            parentColumns = ["id"],
            childColumns = ["columnId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["columnId"]),
        Index(value = ["position"]),
        Index(value = ["columnId", "position"]),
        Index(value = ["isArchived"]),
        Index(value = ["isArchived", "columnId"]),
    ],
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val columnId: Long,
    val title: String,
    val description: String = "",
    val priority: Priority = Priority.MEDIUM,
    val dueDateLabel: String = "",
    val tagsCsv: String = "",
    val subtasksJson: String = "[]",
    val effortPoints: Int? = null,
    val position: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
    val isArchived: Boolean = false,
    val archivedAt: Long? = null,
) {
    val tagList: List<String>
        get() = tagsCsv
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

    val subtasks: List<SubtaskItem>
        get() = SubtaskJson.decode(subtasksJson)
}
