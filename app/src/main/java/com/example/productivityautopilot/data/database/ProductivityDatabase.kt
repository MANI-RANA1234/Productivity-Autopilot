package com.example.productivityautopilot.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.productivityautopilot.model.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        TaskEntity::class,
        FocusSessionEntity::class,
        HabitEntity::class,
        HabitCompletionEntity::class,
        SleepRecordEntity::class
    ],
    version = 5,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class ProductivityDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun habitDao(): HabitDao
    abstract fun sleepRecordDao(): SleepRecordDao

    companion object {
        @Volatile
        private var INSTANCE: ProductivityDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                try {
                    db.execSQL("ALTER TABLE `tasks` ADD COLUMN `completedAt` INTEGER DEFAULT NULL")
                } catch (e: Exception) {
                    // Column may already exist
                }
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                try {
                    db.execSQL("ALTER TABLE `focus_sessions` ADD COLUMN `activityTitle` TEXT DEFAULT NULL")
                    db.execSQL("ALTER TABLE `focus_sessions` ADD COLUMN `subject` TEXT DEFAULT NULL")
                    db.execSQL("ALTER TABLE `focus_sessions` ADD COLUMN `notes` TEXT DEFAULT NULL")
                } catch (e: Exception) {
                    // Columns may already exist
                }
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                try {
                    db.execSQL("ALTER TABLE `focus_sessions` ADD COLUMN `sessionType` TEXT NOT NULL DEFAULT 'COUNTDOWN'")
                } catch (e: Exception) {
                    // Column may already exist
                }
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `habits` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `habit_completions` (
                        `id` TEXT NOT NULL,
                        `habitId` TEXT NOT NULL,
                        `date` TEXT NOT NULL,
                        `isCompleted` INTEGER NOT NULL,
                        `completedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE UNIQUE INDEX IF NOT EXISTS `index_habit_completions_habitId_date`
                    ON `habit_completions` (`habitId`, `date`)
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sleep_records` (
                        `date` TEXT NOT NULL,
                        `durationHours` REAL NOT NULL,
                        `recoveryRating` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`date`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getDatabase(context: Context): ProductivityDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ProductivityDatabase::class.java,
                    "productivity_autopilot_db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .addCallback(DatabaseCallback())
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    CoroutineScope(Dispatchers.IO).launch {
                        populateInitialTasks(database.taskDao())
                        populateInitialHabits(database.habitDao())
                    }
                }
            }

            private suspend fun populateInitialTasks(dao: TaskDao) {
                val initialEntities = listOf(
                    TaskEntity(
                        id = "1",
                        title = "Data Structures Problem Set 4",
                        description = "Complete graphs and trees exercises",
                        subject = "Computer Science",
                        priority = Priority.HIGH,
                        estimatedDurationMinutes = 90,
                        deadline = "Today, 11:59 PM",
                        isCompleted = false
                    ),
                    TaskEntity(
                        id = "2",
                        title = "Quantum Mechanics Chapter 3 Review",
                        description = "Wave functions and Schrödinger equation",
                        subject = "Physics",
                        priority = Priority.MEDIUM,
                        estimatedDurationMinutes = 60,
                        deadline = "Tomorrow, 5:00 PM",
                        isCompleted = false
                    ),
                    TaskEntity(
                        id = "3",
                        title = "Calculus II Integration Practice",
                        description = "Integration by parts and partial fractions",
                        subject = "Mathematics",
                        priority = Priority.HIGH,
                        estimatedDurationMinutes = 45,
                        deadline = "Oct 28",
                        isCompleted = true,
                        completedAt = System.currentTimeMillis()
                    ),
                    TaskEntity(
                        id = "4",
                        title = "Macroeconomics Essay Outline",
                        description = "Fiscal policy and inflation analysis",
                        subject = "Economics",
                        priority = Priority.LOW,
                        estimatedDurationMinutes = 120,
                        deadline = "Oct 30",
                        isCompleted = false
                    ),
                    TaskEntity(
                        id = "5",
                        title = "Organic Chemistry Lab Report",
                        description = "Titration results and reaction mechanisms",
                        subject = "Chemistry",
                        priority = Priority.MEDIUM,
                        estimatedDurationMinutes = 150,
                        deadline = "Nov 2",
                        isCompleted = false
                    )
                )
                for (task in initialEntities) {
                    dao.insertTask(task)
                }
            }

            private suspend fun populateInitialHabits(dao: HabitDao) {
                val defaultHabits = listOf(
                    "Meditation",
                    "Workout",
                    "No Sugar",
                    "Journaling",
                    "Reading",
                    "8 Hours of Sleep"
                )
                defaultHabits.forEachIndexed { index, name ->
                    dao.insertHabit(
                        HabitEntity(
                            id = "habit_default_${index + 1}",
                            name = name,
                            createdAt = System.currentTimeMillis() + index
                        )
                    )
                }
            }
        }
    }
}
