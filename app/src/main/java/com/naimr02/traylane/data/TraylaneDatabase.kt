package com.naimr02.traylane.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

class KanbanTypeConverters {
    @TypeConverter
    fun fromPriority(priority: Priority): String = priority.name

    @TypeConverter
    fun toPriority(raw: String): Priority =
        Priority.entries.firstOrNull { it.name == raw } ?: Priority.MEDIUM
}

@Database(
    entities = [KanbanColumnEntity::class, TaskEntity::class],
    version = 6,
    exportSchema = true,
)
@TypeConverters(KanbanTypeConverters::class)
abstract class TraylaneDatabase : RoomDatabase() {
    abstract fun columnDao(): KanbanColumnDao
    abstract fun taskDao(): TaskDao

    companion object {
        @Volatile
        private var INSTANCE: TraylaneDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE tasks ADD COLUMN subtasksJson TEXT NOT NULL DEFAULT '[]'",
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE tasks ADD COLUMN effortPoints INTEGER",
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_tasks_position` ON `tasks` (`position`)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_tasks_columnId_position` ON `tasks` (`columnId`, `position`)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_kanban_columns_position` ON `kanban_columns` (`position`)",
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE kanban_columns ADD COLUMN wipLimit INTEGER DEFAULT NULL",
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN isArchived INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE tasks ADD COLUMN archivedAt INTEGER DEFAULT NULL")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_isArchived` ON `tasks` (`isArchived`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_isArchived_columnId` ON `tasks` (`isArchived`, `columnId`)")
            }
        }

        fun getInstance(context: Context): TraylaneDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TraylaneDatabase::class.java,
                    "traylane.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
