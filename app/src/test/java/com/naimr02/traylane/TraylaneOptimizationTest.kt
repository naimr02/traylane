package com.naimr02.traylane

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.os.Looper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.naimr02.traylane.data.BackupParseResult
import com.naimr02.traylane.data.TraylaneDatabase
import com.naimr02.traylane.data.KanbanBackupJson
import com.naimr02.traylane.data.KanbanColumnEntity
import com.naimr02.traylane.data.KanbanRepository
import com.naimr02.traylane.data.Priority
import com.naimr02.traylane.data.SubtaskItem
import com.naimr02.traylane.data.SubtaskJson
import com.naimr02.traylane.data.TaskEntity
import com.naimr02.traylane.data.ThemePreferences
import com.naimr02.traylane.data.WorkspaceTemplate
import com.naimr02.traylane.ui.KanbanViewModel
import com.naimr02.traylane.ui.StartupState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TraylaneOptimizationTest {

    @Test
    fun streamingBackup_roundTripsColumnsTasksArchiveAndWipFields() {
        val columns = listOf(
            KanbanColumnEntity(id = 1L, title = "To Do", position = 0, accentIndex = 0, isDoneColumn = false, wipLimit = 3),
            KanbanColumnEntity(id = 2L, title = "Done", position = 1, accentIndex = 3, isDoneColumn = true, wipLimit = null),
        )
        val tasks = listOf(
            TaskEntity(
                id = 10L,
                columnId = 1L,
                title = "Stream JSON efficiently",
                description = "Use JsonWriter and JsonReader",
                priority = Priority.HIGH,
                dueDateLabel = "Today",
                tagsCsv = "Performance, Data",
                subtasksJson = SubtaskJson.encode(listOf(SubtaskItem("s1", "Benchmark", true))),
                effortPoints = 5,
                position = 0,
                createdAt = 1_700_000_000_000L,
                completedAt = null,
                isArchived = false,
                archivedAt = null,
            ),
            TaskEntity(
                id = 11L,
                columnId = 2L,
                title = "Archived completed task",
                priority = Priority.LOW,
                effortPoints = null,
                position = 0,
                createdAt = 1_700_000_001_000L,
                completedAt = 1_700_000_002_000L,
                isArchived = true,
                archivedAt = 1_700_000_003_000L,
            ),
        )

        val out = ByteArrayOutputStream()
        BufferedWriter(OutputStreamWriter(out, Charsets.UTF_8)).use { writer ->
            KanbanBackupJson.writeTo(
                writer = writer,
                columns = columns,
                tasks = tasks,
                exportedAt = 1_700_000_005_000L,
            )
        }

        val result = BufferedReader(
            InputStreamReader(ByteArrayInputStream(out.toByteArray()), Charsets.UTF_8),
        ).use { reader ->
            KanbanBackupJson.decodeFromReader(reader)
        }

        assertTrue(result is BackupParseResult.Success)
        val preview = (result as BackupParseResult.Success).preview
        assertEquals(1_700_000_005_000L, preview.exportedAt)
        assertEquals(2, preview.columns.size)
        assertEquals(3, preview.columns[0].wipLimit)
        assertNull(preview.columns[1].wipLimit)
        assertEquals(2, preview.tasks.size)
        assertEquals(5, preview.tasks[0].effortPoints)
        assertEquals("Benchmark", preview.tasks[0].subtasks.single().title)
        assertFalse(preview.tasks[0].isArchived)
        assertNull(preview.tasks[0].archivedAt)
        assertNull(preview.tasks[1].effortPoints)
        assertEquals(1_700_000_002_000L, preview.tasks[1].completedAt)
        assertTrue(preview.tasks[1].isArchived)
        assertEquals(1_700_000_003_000L, preview.tasks[1].archivedAt)
    }

    @Test
    fun streamingBackup_olderFileWithoutWipOrArchiveFields_defaultsSafely() {
        val legacyJson = """
            {
              "app": "Traylane",
              "schemaVersion": 1,
              "exportedAt": 1700000000000,
              "columns": [
                { "id": 1, "title": "To Do", "position": 0, "accentIndex": 0, "isDoneColumn": false },
                { "id": 2, "title": "Done", "position": 1, "accentIndex": 3, "isDoneColumn": true }
              ],
              "tasks": [
                { "columnId": 1, "title": "Legacy task", "priority": "MEDIUM", "position": 0, "createdAt": 1700000000000, "completedAt": null }
              ]
            }
        """.trimIndent()

        val result = KanbanBackupJson.decode(legacyJson)
        assertTrue(result is BackupParseResult.Success)
        val preview = (result as BackupParseResult.Success).preview
        assertEquals(2, preview.columns.size)
        assertNull(preview.columns[0].wipLimit)
        assertNull(preview.columns[1].wipLimit)
        val task = preview.tasks.single()
        assertEquals("Legacy task", task.title)
        assertFalse(task.isArchived)
        assertNull(task.archivedAt)
    }

    @Test
    fun roomMigration3To6_andNonDestructiveSweepRestore_worksEndToEnd() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_migration_3_to_6.db"
        context.deleteDatabase(dbName)

        // Create a v3 SQLite database manually with existing stage + task rows
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(dbFile, null).use { sqlite ->
            sqlite.execSQL(
                "CREATE TABLE IF NOT EXISTS `kanban_columns` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`title` TEXT NOT NULL, " +
                    "`position` INTEGER NOT NULL, " +
                    "`accentIndex` INTEGER NOT NULL, " +
                    "`isDoneColumn` INTEGER NOT NULL)",
            )
            sqlite.execSQL(
                "CREATE TABLE IF NOT EXISTS `tasks` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`columnId` INTEGER NOT NULL, " +
                    "`title` TEXT NOT NULL, " +
                    "`description` TEXT NOT NULL, " +
                    "`priority` TEXT NOT NULL, " +
                    "`dueDateLabel` TEXT NOT NULL, " +
                    "`tagsCsv` TEXT NOT NULL, " +
                    "`subtasksJson` TEXT NOT NULL, " +
                    "`effortPoints` INTEGER, " +
                    "`position` INTEGER NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL, " +
                    "`completedAt` INTEGER, " +
                    "FOREIGN KEY(`columnId`) REFERENCES `kanban_columns`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)",
            )
            sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_columnId` ON `tasks` (`columnId`)")
            sqlite.execSQL("INSERT INTO `kanban_columns` (`id`, `title`, `position`, `accentIndex`, `isDoneColumn`) VALUES (1, 'To Do', 0, 0, 0)")
            sqlite.execSQL("INSERT INTO `kanban_columns` (`id`, `title`, `position`, `accentIndex`, `isDoneColumn`) VALUES (2, 'Done', 1, 3, 1)")
            sqlite.execSQL(
                "INSERT INTO `tasks` (`id`, `columnId`, `title`, `description`, `priority`, `dueDateLabel`, `tagsCsv`, `subtasksJson`, `effortPoints`, `position`, `createdAt`, `completedAt`) " +
                    "VALUES (100, 2, 'Existing v3 task A', '', 'HIGH', 'Completed', '', '[]', 3, 0, 1000, 2000)",
            )
            sqlite.execSQL(
                "INSERT INTO `tasks` (`id`, `columnId`, `title`, `description`, `priority`, `dueDateLabel`, `tagsCsv`, `subtasksJson`, `effortPoints`, `position`, `createdAt`, `completedAt`) " +
                    "VALUES (101, 2, 'Existing v3 task B', '', 'LOW', 'Completed', '', '[]', 1, 1, 1001, 2001)",
            )
            sqlite.version = 3
        }

        val migratedDb = Room.databaseBuilder(context, TraylaneDatabase::class.java, dbName)
            .addMigrations(
                TraylaneDatabase.MIGRATION_1_2,
                TraylaneDatabase.MIGRATION_2_3,
                TraylaneDatabase.MIGRATION_3_4,
                TraylaneDatabase.MIGRATION_4_5,
                TraylaneDatabase.MIGRATION_5_6,
            )
            .allowMainThreadQueries()
            .build()

        try {
            val repo = KanbanRepository(migratedDb.columnDao(), migratedDb.taskDao())
            val cols = migratedDb.columnDao().getColumnsSync()
            val activeBeforeSweep = repo.tasks.first()
            assertEquals(2, cols.size)
            assertEquals(2, activeBeforeSweep.size)
            assertFalse(activeBeforeSweep[0].isArchived)
            assertNull(activeBeforeSweep[0].archivedAt)

            // Non-destructive sweep moves tasks from Done to Archive
            val swept = repo.sweepColumnTasks(2L)
            assertEquals(2, swept.size)
            assertEquals(0, repo.tasks.first().size)
            assertEquals(2, repo.archivedCount.first())
            val archivedList = repo.archivedTasks.first()
            assertEquals(2, archivedList.size)
            assertTrue(archivedList.all { it.isArchived && it.archivedAt != null })

            // Undo sweep restores both tasks back to Done
            repo.restoreSweptTasks(2L, swept)
            assertEquals(2, repo.tasks.first().size)
            assertEquals(0, repo.archivedCount.first())

            // Sweep again, then restore single task and empty remainder
            repo.sweepColumnTasks(2L)
            val firstArchived = repo.archivedTasks.first().first()
            val restoredStage = repo.restoreArchivedTask(firstArchived)
            assertEquals("Done", restoredStage)
            assertEquals(1, repo.tasks.first().size)
            assertEquals(1, repo.archivedCount.first())

            repo.emptyArchive()
            assertEquals(0, repo.archivedCount.first())
            assertEquals(1, repo.tasks.first().size)
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun workspaceTemplates_seedColumnsWithZeroDummyTasks() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()

        WorkspaceTemplate.entries.forEach { template ->
            val db = Room.inMemoryDatabaseBuilder(context, TraylaneDatabase::class.java)
                .allowMainThreadQueries()
                .build()
            try {
                val repo = KanbanRepository(db.columnDao(), db.taskDao())
                assertFalse(repo.hasExistingColumns())

                repo.seedWorkspaceTemplate(template)

                val cols = db.columnDao().getColumnsSync()
                val activeTasks = repo.tasks.first()
                val archivedTasks = repo.archivedTasks.first()

                assertEquals(0, activeTasks.size)
                assertEquals(0, archivedTasks.size)

                when (template) {
                    WorkspaceTemplate.DEFAULT_BOARD -> {
                        assertEquals(listOf("Backlog", "To Do", "In Progress", "Done"), cols.map { it.title })
                        assertTrue(cols.last().isDoneColumn)
                    }
                    WorkspaceTemplate.SPRINT_BOARD -> {
                        assertEquals(listOf("Backlog", "Sprint Ready", "In Progress", "Review", "Done"), cols.map { it.title })
                        assertEquals(3, cols[2].wipLimit)
                        assertTrue(cols.last().isDoneColumn)
                    }
                    WorkspaceTemplate.MINIMAL_THREE_STAGE -> {
                        assertEquals(listOf("To Do", "Doing", "Done"), cols.map { it.title })
                        assertTrue(cols.last().isDoneColumn)
                    }
                }
            } finally {
                db.close()
            }
        }
    }

    @Test
    fun onboardingStartup_emptyDbShowsOnboarding_existingDbBypassesAutomatically() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = ThemePreferences(context)

        // 1. Fresh install: no onboarding pref & empty Room database -> must route to onboarding
        prefs.setHasCompletedOnboarding(false)
        val freshDb = Room.inMemoryDatabaseBuilder(context, TraylaneDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = KanbanRepository(freshDb.columnDao(), freshDb.taskDao())
            val vm = KanbanViewModel(repo, prefs)
            val resolvedFresh = awaitStartupResolved(vm)
            assertTrue(resolvedFresh.isResolved)
            assertFalse(resolvedFresh.hasCompletedOnboarding)
            assertFalse(prefs.hasCompletedOnboarding())
            assertEquals(0, repo.tasks.first().size)
        } finally {
            freshDb.close()
        }

        // 2. Upgrade scenario: no onboarding pref yet, but columns already exist in Room -> auto-bypass
        prefs.setHasCompletedOnboarding(false)
        val upgradeDb = Room.inMemoryDatabaseBuilder(context, TraylaneDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = KanbanRepository(upgradeDb.columnDao(), upgradeDb.taskDao())
            repo.seedWorkspaceTemplate(WorkspaceTemplate.MINIMAL_THREE_STAGE)
            val vm = KanbanViewModel(repo, prefs)
            val resolvedUpgrade = awaitStartupResolved(vm)
            assertTrue(resolvedUpgrade.isResolved)
            assertTrue(resolvedUpgrade.hasCompletedOnboarding)
            assertTrue(prefs.hasCompletedOnboarding())
            assertEquals(0, repo.tasks.first().size)
        } finally {
            upgradeDb.close()
            prefs.setHasCompletedOnboarding(false)
        }
    }

    private fun awaitStartupResolved(vm: KanbanViewModel): StartupState {
        val deadline = System.currentTimeMillis() + 5_000L
        while (!vm.startupState.value.isResolved && System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            if (!vm.startupState.value.isResolved) {
                Thread.sleep(10L)
            }
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        return vm.startupState.value
    }
}
