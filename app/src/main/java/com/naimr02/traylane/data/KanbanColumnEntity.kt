package com.naimr02.traylane.data

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Immutable
@Entity(
    tableName = "kanban_columns",
    indices = [Index(value = ["position"])],
)
data class KanbanColumnEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val position: Int,
    val accentIndex: Int = 0,
    val isDoneColumn: Boolean = false,
    val wipLimit: Int? = null,
)
