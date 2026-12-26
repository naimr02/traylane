package com.naimr02.traylane

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.naimr02.traylane.data.KanbanRepository
import com.naimr02.traylane.data.Priority
import com.naimr02.traylane.data.TaskEntity
import com.naimr02.traylane.data.TraylaneDatabase
import com.naimr02.traylane.data.WebAccessMode
import com.naimr02.traylane.data.WebServerPreferences
import com.naimr02.traylane.data.WorkspaceTemplate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Covers card order when the phone and a browser write at the same time. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RepositoryTransactionTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database = Room.inMemoryDatabaseBuilder(context, TraylaneDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    private val repository = KanbanRepository(database)

    @After
    fun closeDatabase() = database.close()

    private suspend fun create(columnId: Long, title: String): Long = repository.createTask(
        columnId = columnId,
        title = title,
        description = "",
        priority = Priority.MEDIUM,
        dueDateLabel = "",
        tagsCsv = "",
        isDoneColumn = false,
    )

    private suspend fun assertOrderIsIntact(): List<TaskEntity> {
        val tasks = repository.tasks.first()
        tasks.groupBy { it.columnId }.values.forEach { column ->
            assertEquals(column.indices.toList(), column.map { it.position })
        }
        return tasks
    }

    @Test
    fun simultaneousWritesKeepEveryCardInOrder() = runBlocking {
        repository.seedWorkspaceTemplate(WorkspaceTemplate.MINIMAL_THREE_STAGE)
        val columns = repository.getColumns().map { it.id }
        val seeded = List(12) { create(columns[it % 3], "Seed $it") }

        List(60) { n ->
            async(Dispatchers.IO) {
                val id = seeded[n % seeded.size]
                when (n % 5) {
                    0 -> create(columns[n % 3], "Extra $n")
                    1 -> repository.moveTaskToColumn(id, columns[(n + 1) % 3], targetIsDoneColumn = false)
                    2 -> repository.moveTaskToColumnAtPosition(id, columns[n % 3], n % 4, targetIsDoneColumn = false)
                    3 -> repository.reorderTaskInColumn(id, moveUp = n % 2 == 0)
                    else -> repository.duplicateTask(repository.getActiveTask(id)!!)
                }
            }
        }.awaitAll()

        val tasks = assertOrderIsIntact()
        assertEquals(12 + 12 + 12, tasks.size)
        assertTrue(tasks.map { it.id }.containsAll(seeded))
    }

    @Test
    fun aFailedWriteLeavesTheBoardAsItWas() = runBlocking {
        repository.seedWorkspaceTemplate(WorkspaceTemplate.MINIMAL_THREE_STAGE)
        val column = repository.getColumns().first().id
        create(column, "Only")

        val failure = runCatching {
            repository.inTransaction {
                create(column, "Half done")
                error("stop")
            }
        }

        assertTrue(failure.isFailure)
        assertEquals(listOf("Only"), assertOrderIsIntact().map { it.title })
    }

    @Test
    fun savingAnOldCopyOfAMovedTaskKeepsTheOrder() = runBlocking {
        repository.seedWorkspaceTemplate(WorkspaceTemplate.MINIMAL_THREE_STAGE)
        val (first, second) = repository.getColumns().map { it.id }
        val id = create(first, "Edited on the phone")
        create(first, "Other")
        val stale = repository.getActiveTask(id)!!
        repository.moveTaskToColumn(id, second, targetIsDoneColumn = false)

        repository.updateTask(
            task = stale,
            targetColumnId = first,
            title = "Saved",
            description = "",
            priority = Priority.LOW,
            dueDateLabel = "",
            tagsCsv = "",
            subtasksJson = "[]",
            targetIsDoneColumn = false,
        )

        assertEquals(listOf("Saved", "Other"), assertOrderIsIntact().map { it.title })
    }

    @Test
    fun webSettingsChangesReachOtherInstances() = runBlocking {
        val observed = WebServerPreferences(context)
        assertEquals(WebAccessMode.READ_ONLY, observed.changes.first().accessMode)

        WebServerPreferences(context).setAccessMode(WebAccessMode.FULL_EDIT)

        assertEquals(WebAccessMode.FULL_EDIT, observed.changes.first().accessMode)
    }
}
