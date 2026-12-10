package com.example.productivityautopilot.notification

import android.content.Context
import android.content.SharedPreferences

enum class AppTheme {
    SYSTEM_DEFAULT,
    MIDNIGHT,
    GRAPHITE,
    NORD,
    DUSK,
    EMBER,
    SAGE,
    OCEAN,
    FOREST,
    SAND,
    LIGHT
}

class SettingsManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("productivity_autopilot_prefs", Context.MODE_PRIVATE)

    var appTheme: AppTheme
        get() {
            val name = prefs.getString("app_theme", AppTheme.SYSTEM_DEFAULT.name) ?: AppTheme.SYSTEM_DEFAULT.name
            return try {
                AppTheme.valueOf(name)
            } catch (e: Exception) {
                AppTheme.SYSTEM_DEFAULT
            }
        }
        set(value) = prefs.edit().putString("app_theme", value.name).apply()

    var onboardingCompleted: Boolean
        get() = prefs.getBoolean("onboarding_completed", false)
        set(value) = prefs.edit().putBoolean("onboarding_completed", value).apply()

    var dailyReminderEnabled: Boolean
        get() = prefs.getBoolean("daily_reminder_enabled", true)
        set(value) = prefs.edit().putBoolean("daily_reminder_enabled", value).apply()

    var reminderHour: Int
        get() = prefs.getInt("reminder_hour", 8)
        set(value) = prefs.edit().putInt("reminder_hour", value).apply()

    var reminderMinute: Int
        get() = prefs.getInt("reminder_minute", 0)
        set(value) = prefs.edit().putInt("reminder_minute", value).apply()

    var sessionNotificationEnabled: Boolean
        get() = prefs.getBoolean("session_notification_enabled", true)
        set(value) = prefs.edit().putBoolean("session_notification_enabled", value).apply()

    var defaultFocusDuration: Float
        get() = prefs.getFloat("default_focus_duration", 25f)
        set(value) = prefs.edit().putFloat("default_focus_duration", value).apply()

    var dailyGoalHours: Float
        get() = prefs.getFloat("daily_goal_hours", 4.0f)
        set(value) = prefs.edit().putFloat("daily_goal_hours", value).apply()

    var reduceMotionEnabled: Boolean
        get() = prefs.getBoolean("reduce_motion_enabled", false)
        set(value) = prefs.edit().putBoolean("reduce_motion_enabled", value).apply()

    var lastSleepPromptDate: String
        get() = prefs.getString("last_sleep_prompt_date", "") ?: ""
        set(value) = prefs.edit().putString("last_sleep_prompt_date", value).apply()

    var lastBackupTimestamp: Long
        get() = prefs.getLong("last_backup_timestamp", 0L)
        set(value) = prefs.edit().putLong("last_backup_timestamp", value).apply()

    // Persistent Focus Timer State
    var timerTargetEndTimeMillis: Long
        get() = prefs.getLong("timer_target_end_time", 0L)
        set(value) = prefs.edit().putLong("timer_target_end_time", value).apply()

    var timerTotalDurationSeconds: Long
        get() = prefs.getLong("timer_total_duration_seconds", 1500L)
        set(value) = prefs.edit().putLong("timer_total_duration_seconds", value).apply()

    var timerRemainingSecondsSaved: Long
        get() = prefs.getLong("timer_remaining_seconds_saved", 1500L)
        set(value) = prefs.edit().putLong("timer_remaining_seconds_saved", value).apply()

    var timerStateSaved: String
        get() = prefs.getString("timer_state_saved", "IDLE") ?: "IDLE"
        set(value) = prefs.edit().putString("timer_state_saved", value).apply()

    var timerTaskIdSaved: String?
        get() = prefs.getString("timer_task_id_saved", null)
        set(value) = prefs.edit().putString("timer_task_id_saved", value).apply()

    var timerActivityTitleSaved: String?
        get() = prefs.getString("timer_activity_title_saved", null)
        set(value) = prefs.edit().putString("timer_activity_title_saved", value).apply()

    var timerActivitySubjectSaved: String?
        get() = prefs.getString("timer_activity_subject_saved", null)
        set(value) = prefs.edit().putString("timer_activity_subject_saved", value).apply()

    var timerActivityNotesSaved: String?
        get() = prefs.getString("timer_activity_notes_saved", null)
        set(value) = prefs.edit().putString("timer_activity_notes_saved", value).apply()

    // Persistent Pending Session Completion State (Survives App Process Death)
    var pendingSessionStatus: String
        get() = prefs.getString("pending_session_status", "NONE") ?: "NONE"
        set(value) = prefs.edit().putString("pending_session_status", value).apply()

    var pendingSessionId: String
        get() = prefs.getString("pending_session_id", "") ?: ""
        set(value) = prefs.edit().putString("pending_session_id", value).apply()

    var pendingTaskId: String
        get() = prefs.getString("pending_task_id", "STANDALONE_POMODORO") ?: "STANDALONE_POMODORO"
        set(value) = prefs.edit().putString("pending_task_id", value).apply()

    var pendingStartTime: Long
        get() = prefs.getLong("pending_start_time", 0L)
        set(value) = prefs.edit().putLong("pending_start_time", value).apply()

    var pendingEndTime: Long
        get() = prefs.getLong("pending_end_time", 0L)
        set(value) = prefs.edit().putLong("pending_end_time", value).apply()

    var pendingActualMinutes: Int
        get() = prefs.getInt("pending_actual_minutes", 25)
        set(value) = prefs.edit().putInt("pending_actual_minutes", value).apply()

    var pendingEstimatedMinutes: Int
        get() = prefs.getInt("pending_estimated_minutes", 25)
        set(value) = prefs.edit().putInt("pending_estimated_minutes", value).apply()

    var pendingCompletedAt: Long
        get() = prefs.getLong("pending_completed_at", 0L)
        set(value) = prefs.edit().putLong("pending_completed_at", value).apply()

    var pendingActivityTitle: String
        get() = prefs.getString("pending_activity_title", "") ?: ""
        set(value) = prefs.edit().putString("pending_activity_title", value).apply()

    var pendingSubject: String
        get() = prefs.getString("pending_subject", "") ?: ""
        set(value) = prefs.edit().putString("pending_subject", value).apply()

    var pendingNotes: String
        get() = prefs.getString("pending_notes", "") ?: ""
        set(value) = prefs.edit().putString("pending_notes", value).apply()

    fun clearPendingSessionState() {
        prefs.edit()
            .putString("pending_session_status", "NONE")
            .putString("pending_session_id", "")
            .putString("pending_task_id", "STANDALONE_POMODORO")
            .putLong("pending_start_time", 0L)
            .putLong("pending_end_time", 0L)
            .putInt("pending_actual_minutes", 25)
            .putInt("pending_estimated_minutes", 25)
            .putLong("pending_completed_at", 0L)
            .putString("pending_activity_title", "")
            .putString("pending_subject", "")
            .putString("pending_notes", "")
            .putString("timer_state_saved", "IDLE")
            .putLong("timer_target_end_time", 0L)
            .apply()
    }
}
