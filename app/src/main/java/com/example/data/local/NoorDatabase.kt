package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [WorkspaceTaskEntity::class, ExpenseEntity::class],
    version = 6,
    exportSchema = false,
)
abstract class NoorDatabase : RoomDatabase() {
    abstract fun workspaceTaskDao(): WorkspaceTaskDao
    abstract fun expenseDao(): ExpenseDao

    companion object {
        @Volatile
        private var instance: NoorDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE workspace_tasks ADD COLUMN bossName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE workspace_tasks ADD COLUMN areaName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE workspace_tasks ADD COLUMN remark TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE workspace_tasks ADD COLUMN recurrence TEXT NOT NULL DEFAULT 'ONCE'")
                db.execSQL("ALTER TABLE workspace_tasks ADD COLUMN recurrenceDayOfWeek INTEGER")
                db.execSQL("ALTER TABLE workspace_tasks ADD COLUMN goalType TEXT")
                db.execSQL("ALTER TABLE workspace_tasks ADD COLUMN monthKey TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE workspace_tasks ADD COLUMN dueDateMillis INTEGER")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE workspace_tasks ADD COLUMN remarkHistoryJson TEXT NOT NULL DEFAULT '[]'")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE workspace_tasks ADD COLUMN goalConfigJson TEXT NOT NULL DEFAULT '{}'")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE workspace_tasks ADD COLUMN isStarred INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `expenses` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `category` TEXT NOT NULL,
                        `dateMillis` INTEGER NOT NULL,
                        `monthKey` TEXT NOT NULL,
                        `isImportant` INTEGER NOT NULL DEFAULT 1
                    )
                    """.trimIndent(),
                )
            }
        }

        fun getInstance(context: Context): NoorDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    NoorDatabase::class.java,
                    "noor_launcher.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
