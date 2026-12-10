package com.example.productivityautopilot.data.export

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.productivityautopilot.data.database.*
import com.example.productivityautopilot.model.Priority
import com.example.productivityautopilot.notification.AppTheme
import com.example.productivityautopilot.notification.SettingsManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

data class FullBackupData(
    val version: Int = 1,
    val exportTimestamp: Long = System.currentTimeMillis(),
    val appVersion: String = "1.0",
    val tasks: List<TaskEntity>,
    val focusSessions: List<FocusSessionEntity>,
    val habits: List<HabitEntity>,
    val habitCompletions: List<HabitCompletionEntity>,
    val sleepRecords: List<SleepRecordEntity>,
    val preferences: Map<String, String>
)

object BackupRestoreManager {

    suspend fun createBackupJson(context: Context): String = withContext(Dispatchers.IO) {
        val db = ProductivityDatabase.getDatabase(context)
        val settings = SettingsManager(context)

        val tasks = db.taskDao().getAllTasksFlow().first()
        val sessions = db.focusSessionDao().getAllSessionsFlow().first()
        val habits = db.habitDao().getAllHabitsFlow().first()
        val completions = db.habitDao().getCompletionsForDatesFlow((0..365).map { LocalDate.now().minusDays(it.toLong()).toString() }).first()
        val sleepRecords = db.sleepRecordDao().getSleepRecordsForDatesFlow((0..365).map { LocalDate.now().minusDays(it.toLong()).toString() }).first()

        val jsonRoot = JSONObject()
        jsonRoot.put("version", 1)
        jsonRoot.put("exportTimestamp", System.currentTimeMillis())
        jsonRoot.put("appVersion", "1.0")

        // Tasks JSON Array
        val tasksArray = JSONArray()
        tasks.forEach { task ->
            val obj = JSONObject()
            obj.put("id", task.id)
            obj.put("title", task.title)
            obj.put("description", task.description)
            obj.put("subject", task.subject)
            obj.put("priority", task.priority.name)
            obj.put("estimatedDurationMinutes", task.estimatedDurationMinutes)
            obj.put("deadline", task.deadline)
            obj.put("isCompleted", task.isCompleted)
            obj.put("createdAt", task.createdAt)
            task.completedAt?.let { obj.put("completedAt", it) }
            tasksArray.put(obj)
        }
        jsonRoot.put("tasks", tasksArray)

        // Focus Sessions JSON Array
        val sessionsArray = JSONArray()
        sessions.forEach { session ->
            val obj = JSONObject()
            obj.put("id", session.id)
            obj.put("taskId", session.taskId)
            obj.put("startTime", session.startTime)
            obj.put("endTime", session.endTime)
            obj.put("actualDurationMinutes", session.actualDurationMinutes)
            obj.put("estimatedDurationMinutes", session.estimatedDurationMinutes)
            obj.put("completedAt", session.completedAt)
            session.activityTitle?.let { obj.put("activityTitle", it) }
            session.subject?.let { obj.put("subject", it) }
            session.notes?.let { obj.put("notes", it) }
            obj.put("sessionType", session.sessionType)
            sessionsArray.put(obj)
        }
        jsonRoot.put("focusSessions", sessionsArray)

        // Habits JSON Array
        val habitsArray = JSONArray()
        habits.forEach { habit ->
            val obj = JSONObject()
            obj.put("id", habit.id)
            obj.put("name", habit.name)
            obj.put("createdAt", habit.createdAt)
            habitsArray.put(obj)
        }
        jsonRoot.put("habits", habitsArray)

        // Habit Completions JSON Array
        val completionsArray = JSONArray()
        completions.forEach { comp ->
            val obj = JSONObject()
            obj.put("id", comp.id)
            obj.put("habitId", comp.habitId)
            obj.put("date", comp.date)
            obj.put("isCompleted", comp.isCompleted)
            obj.put("completedAt", comp.completedAt)
            completionsArray.put(obj)
        }
        jsonRoot.put("habitCompletions", completionsArray)

        // Sleep Records JSON Array
        val sleepArray = JSONArray()
        sleepRecords.forEach { sleep ->
            val obj = JSONObject()
            obj.put("date", sleep.date)
            obj.put("durationHours", sleep.durationHours.toDouble())
            obj.put("recoveryRating", sleep.recoveryRating)
            obj.put("updatedAt", sleep.updatedAt)
            sleepArray.put(obj)
        }
        jsonRoot.put("sleepRecords", sleepArray)

        // Preferences Object
        val prefsObj = JSONObject()
        prefsObj.put("appTheme", settings.appTheme.name)
        prefsObj.put("dailyReminderEnabled", settings.dailyReminderEnabled)
        prefsObj.put("reminderHour", settings.reminderHour)
        prefsObj.put("reminderMinute", settings.reminderMinute)
        prefsObj.put("sessionNotificationEnabled", settings.sessionNotificationEnabled)
        prefsObj.put("defaultFocusDuration", settings.defaultFocusDuration.toDouble())
        prefsObj.put("dailyGoalHours", settings.dailyGoalHours.toDouble())
        prefsObj.put("reduceMotionEnabled", settings.reduceMotionEnabled)
        prefsObj.put("onboardingCompleted", settings.onboardingCompleted)
        prefsObj.put("lastSleepPromptDate", settings.lastSleepPromptDate)
        jsonRoot.put("preferences", prefsObj)

        jsonRoot.toString(2)
    }

    suspend fun exportBackupToUri(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val jsonString = createBackupJson(context)
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                outputStream.write(jsonString.toByteArray(Charsets.UTF_8))
            }
            val settings = SettingsManager(context)
            settings.lastBackupTimestamp = System.currentTimeMillis()
            true
        } catch (e: Exception) {
            false
        }
    }

    suspend fun restoreBackupFromUri(context: Context, uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val jsonString = context.contentResolver.openInputStream(uri)?.use { inputStream ->
                inputStream.bufferedReader(Charsets.UTF_8).readText()
            } ?: return@withContext Result.failure(Exception("Failed to read file."))

            val root = JSONObject(jsonString)
            if (!root.has("tasks") || !root.has("focusSessions") || !root.has("habits")) {
                return@withContext Result.failure(Exception("Invalid backup file format."))
            }

            val db = ProductivityDatabase.getDatabase(context)
            val settings = SettingsManager(context)

            // Parse Tasks
            val parsedTasks = mutableListOf<TaskEntity>()
            val tasksArray = root.getJSONArray("tasks")
            for (i in 0 until tasksArray.length()) {
                val obj = tasksArray.getJSONObject(i)
                parsedTasks.add(
                    TaskEntity(
                        id = obj.getString("id"),
                        title = obj.getString("title"),
                        description = obj.optString("description", ""),
                        subject = obj.getString("subject"),
                        priority = try { Priority.valueOf(obj.getString("priority")) } catch (e: Exception) { Priority.MEDIUM },
                        estimatedDurationMinutes = obj.getInt("estimatedDurationMinutes"),
                        deadline = obj.optString("deadline", ""),
                        isCompleted = obj.getBoolean("isCompleted"),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        completedAt = if (obj.has("completedAt")) obj.getLong("completedAt") else null
                    )
                )
            }

            // Parse Focus Sessions
            val parsedSessions = mutableListOf<FocusSessionEntity>()
            val sessionsArray = root.getJSONArray("focusSessions")
            for (i in 0 until sessionsArray.length()) {
                val obj = sessionsArray.getJSONObject(i)
                parsedSessions.add(
                    FocusSessionEntity(
                        id = obj.getString("id"),
                        taskId = obj.getString("taskId"),
                        startTime = obj.getLong("startTime"),
                        endTime = obj.getLong("endTime"),
                        actualDurationMinutes = obj.getInt("actualDurationMinutes"),
                        estimatedDurationMinutes = obj.getInt("estimatedDurationMinutes"),
                        completedAt = obj.getLong("completedAt"),
                        activityTitle = if (obj.has("activityTitle")) obj.getString("activityTitle") else null,
                        subject = if (obj.has("subject")) obj.getString("subject") else null,
                        notes = if (obj.has("notes")) obj.getString("notes") else null,
                        sessionType = obj.optString("sessionType", "COUNTDOWN")
                    )
                )
            }

            // Parse Habits
            val parsedHabits = mutableListOf<HabitEntity>()
            val habitsArray = root.getJSONArray("habits")
            for (i in 0 until habitsArray.length()) {
                val obj = habitsArray.getJSONObject(i)
                parsedHabits.add(
                    HabitEntity(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }

            // Parse Habit Completions
            val parsedCompletions = mutableListOf<HabitCompletionEntity>()
            val completionsArray = root.getJSONArray("habitCompletions")
            for (i in 0 until completionsArray.length()) {
                val obj = completionsArray.getJSONObject(i)
                parsedCompletions.add(
                    HabitCompletionEntity(
                        id = obj.getString("id"),
                        habitId = obj.getString("habitId"),
                        date = obj.getString("date"),
                        isCompleted = obj.getBoolean("isCompleted"),
                        completedAt = obj.optLong("completedAt", System.currentTimeMillis())
                    )
                )
            }

            // Parse Sleep Records
            val parsedSleep = mutableListOf<SleepRecordEntity>()
            val sleepArray = root.getJSONArray("sleepRecords")
            for (i in 0 until sleepArray.length()) {
                val obj = sleepArray.getJSONObject(i)
                parsedSleep.add(
                    SleepRecordEntity(
                        date = obj.getString("date"),
                        durationHours = obj.getDouble("durationHours").toFloat(),
                        recoveryRating = obj.getInt("recoveryRating"),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }

            // Atomic Database Restoration via Room withTransaction
            db.withTransaction {
                db.taskDao().deleteAllTasks()
                db.focusSessionDao().deleteAllSessions()

                parsedTasks.forEach { db.taskDao().insertTask(it) }
                parsedSessions.forEach { db.focusSessionDao().insertSession(it) }
                parsedHabits.forEach { db.habitDao().insertHabit(it) }
                parsedCompletions.forEach { db.habitDao().insertCompletion(it) }
                parsedSleep.forEach { db.sleepRecordDao().insertSleepRecord(it) }
            }

            // Restore Preferences
            if (root.has("preferences")) {
                val prefsObj = root.getJSONObject("preferences")
                if (prefsObj.has("appTheme")) {
                    try { settings.appTheme = AppTheme.valueOf(prefsObj.getString("appTheme")) } catch (e: Exception) {}
                }
                if (prefsObj.has("dailyReminderEnabled")) settings.dailyReminderEnabled = prefsObj.getBoolean("dailyReminderEnabled")
                if (prefsObj.has("reminderHour")) settings.reminderHour = prefsObj.getInt("reminderHour")
                if (prefsObj.has("reminderMinute")) settings.reminderMinute = prefsObj.getInt("reminderMinute")
                if (prefsObj.has("sessionNotificationEnabled")) settings.sessionNotificationEnabled = prefsObj.getBoolean("sessionNotificationEnabled")
                if (prefsObj.has("defaultFocusDuration")) settings.defaultFocusDuration = prefsObj.getDouble("defaultFocusDuration").toFloat()
                if (prefsObj.has("dailyGoalHours")) settings.dailyGoalHours = prefsObj.getDouble("dailyGoalHours").toFloat()
                if (prefsObj.has("reduceMotionEnabled")) settings.reduceMotionEnabled = prefsObj.getBoolean("reduceMotionEnabled")
                if (prefsObj.has("onboardingCompleted")) settings.onboardingCompleted = prefsObj.getBoolean("onboardingCompleted")
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception("Failed to restore backup: ${e.localizedMessage}"))
        }
    }
}
