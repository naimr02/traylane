package com.naimr02.traylane.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface KanbanColumnDao {
    @Query("SELECT * FROM kanban_columns ORDER BY position ASC, id ASC")
    fun observeColumns(): Flow<List<KanbanColumnEntity>>

    @Query("SELECT * FROM kanban_columns ORDER BY position ASC, id ASC")
    suspend fun getColumnsSync(): List<KanbanColumnEntity>

    @Query("SELECT COUNT(*) FROM kanban_columns")
    suspend fun getColumnCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertColumn(column: KanbanColumnEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertColumns(columns: List<KanbanColumnEntity>): List<Long>

    @Update
    suspend fun updateColumn(column: KanbanColumnEntity)

    @Update
    suspend fun updateColumns(columns: List<KanbanColumnEntity>)

    @Delete
    suspend fun deleteColumn(column: KanbanColumnEntity)

    @Query("DELETE FROM tasks")
    suspend fun deleteAllTasks()

    @Query("DELETE FROM kanban_columns")
    suspend fun deleteAllColumns()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasksForRestore(tasks: List<TaskEntity>)

    @Transaction
    suspend fun replaceBoardData(
        columns: List<KanbanColumnEntity>,
        tasks: List<TaskEntity>,
    ) {
        deleteAllTasks()
        deleteAllColumns()
        val idMap = mutableMapOf<Long, Long>()
        val sortedColumns = columns.sortedBy { it.position }
        sortedColumns.forEachIndexed { index, col ->
            val newId = insertColumn(
                col.copy(
                    id = 0L,
                    position = index,
                    isDoneColumn = index == sortedColumns.lastIndex,
                ),
            )
            idMap[col.id] = newId
        }
        val fallbackColumnId = idMap.values.firstOrNull() ?: return
        val remappedTasks = tasks
            .groupBy { idMap[it.columnId] ?: fallbackColumnId }
            .flatMap { (newColId, colTasks) ->
                val activeTasks = colTasks
                    .filter { !it.isArchived }
                    .sortedBy { it.position }
                    .mapIndexed { idx, task ->
                        task.copy(
                            id = 0L,
                            columnId = newColId,
                            position = idx,
                        )
                    }
                val archivedTasks = colTasks
                    .filter { it.isArchived }
                    .map { task ->
                        task.copy(
                            id = 0L,
                            columnId = newColId,
                        )
                    }
                activeTasks + archivedTasks
            }
        if (remappedTasks.isNotEmpty()) {
            insertTasksForRestore(remappedTasks)
        }
    }
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE isArchived = 0 ORDER BY columnId ASC, position ASC, createdAt DESC")
    fun observeActiveTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE isArchived = 1 ORDER BY archivedAt DESC, createdAt DESC")
    fun observeArchivedTasks(): Flow<List<TaskEntity>>

    @Query("SELECT COUNT(*) FROM tasks WHERE isArchived = 1")
    fun observeArchivedCount(): Flow<Int>

    @Query("SELECT * FROM tasks ORDER BY isArchived ASC, columnId ASC, position ASC, createdAt DESC")
    suspend fun getAllTasksSync(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE columnId = :columnId AND isArchived = 0 ORDER BY position ASC, createdAt DESC")
    suspend fun getTasksForColumnSync(columnId: Long): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    suspend fun getTaskById(taskId: Long): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(tasks: List<TaskEntity>)

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Update
    suspend fun updateTasks(tasks: List<TaskEntity>)

    @Delete
    suspend fun deleteTask(task: TaskEntity)

    @Delete
    suspend fun deleteTasks(tasks: List<TaskEntity>)

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTaskById(taskId: Long)

    @Query("DELETE FROM tasks WHERE isArchived = 1")
    suspend fun deleteAllArchivedTasks()
}
