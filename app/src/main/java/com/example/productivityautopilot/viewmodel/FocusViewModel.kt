package com.example.productivityautopilot.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.productivityautopilot.data.autopilot.AutopilotRecommendation
import com.example.productivityautopilot.data.autopilot.AutopilotRecommendationEngine
import com.example.productivityautopilot.data.database.ProductivityDatabase
import com.example.productivityautopilot.data.export.CsvExporter
import com.example.productivityautopilot.model.FocusSession
import com.example.productivityautopilot.model.Priority
import com.example.productivityautopilot.model.Task
import com.example.productivityautopilot.notification.FocusAlarmManager
import com.example.productivityautopilot.notification.FocusAlarmSoundManager
import com.example.productivityautopilot.notification.NotificationHelper
import com.example.productivityautopilot.notification.SettingsManager
import com.example.productivityautopilot.repository.FocusSessionRepository
import com.example.productivityautopilot.repository.TaskRepository
import com.example.productivityautopilot.util.WeeklyDateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Calendar
import kotlin.math.abs

enum class TimerState {
    IDLE, RUNNING, PAUSED, COMPLETED
}

data class DayFocus(
    val dayName: String,
    val minutes: Int,
    val isToday: Boolean
)

data class PlannedVsActualData(
    val plannedMinutes: Int,
    val actualMinutes: Int
) {
    val differenceMinutes: Int get() = actualMinutes - plannedMinutes
}

data class SubjectBreakdown(
    val subject: String,
    val totalMinutes: Int,
    val sessionCount: Int
)

data class ActivityBreakdown(
    val title: String,
    val totalMinutes: Int,
    val sessionCount: Int,
    val isTask: Boolean
)

data class SubjectDetailedBreakdown(
    val subject: String,
    val totalMinutes: Int,
    val sessionCount: Int,
    val activities: List<ActivityBreakdown>
)

data class EstimationAccuracyData(
    val plannedMinutes: Int,
    val actualMinutes: Int,
    val accuracyPercent: Int,
    val differenceMinutes: Int
)

class FocusViewModel(application: Application) : AndroidViewModel(application) {
    private val taskRepository: TaskRepository
    private val sessionRepository: FocusSessionRepository

    val tasks: StateFlow<List<Task>>
    val sessions: StateFlow<List<FocusSession>>

    private val _selectedTask = MutableStateFlow<Task?>(null)
    val selectedTask: StateFlow<Task?> = _selectedTask.asStateFlow()

    private val _timerState = MutableStateFlow(TimerState.IDLE)
    val timerState: StateFlow<TimerState> = _timerState.asStateFlow()

    private val _isStopwatchMode = MutableStateFlow(false)
    val isStopwatchMode: StateFlow<Boolean> = _isStopwatchMode.asStateFlow()

    private val _totalDurationSeconds = MutableStateFlow(0L)
    val totalDurationSeconds: StateFlow<Long> = _totalDurationSeconds.asStateFlow()

    private val _remainingSeconds = MutableStateFlow(0L)
    val remainingSeconds: StateFlow<Long> = _remainingSeconds.asStateFlow()

    private val _draftSession = MutableStateFlow<FocusSession?>(null)
    val draftSession: StateFlow<FocusSession?> = _draftSession.asStateFlow()

    var sessionStartTime: Long = 0L
        private set
    var targetEndTimeMillis: Long = 0L
        private set

    private var timerJob: Job? = null
    private var isSavingSession = false
    private var isDeletingTask = false

    init {
        val db = ProductivityDatabase.getDatabase(application)
        taskRepository = TaskRepository(db.taskDao())
        sessionRepository = FocusSessionRepository(db.focusSessionDao())

        tasks = taskRepository.allTasks.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        sessions = sessionRepository.allSessions.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    val standaloneSessions: StateFlow<List<FocusSession>> = sessions.map { sessionList ->
        sessionList.filter { it.taskId == "STANDALONE_POMODORO" || it.activityTitle != null }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Weekly Filtered Sessions Stream (Sunday 00:00:00 to Saturday 23:59:59)
    val weeklySessions: Flow<List<FocusSession>> = sessions.map { sessionList ->
        val (start, end) = WeeklyDateUtils.getCurrentWeekBounds()
        sessionList.filter { it.completedAt in start until end }
    }

    val todaysFocusMinutes: StateFlow<Int> = sessions.map { sessionList ->
        val startOfDay = getStartOfTodayMillis()
        sessionList.filter { it.completedAt >= startOfDay }
            .sumOf { it.actualDurationMinutes }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val todaysSessionsCount: StateFlow<Int> = sessions.map { sessionList ->
        val startOfDay = getStartOfTodayMillis()
        sessionList.count { it.completedAt >= startOfDay }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val weekFocusMinutes: StateFlow<Int> = weeklySessions.map { sessionList ->
        sessionList.sumOf { it.actualDurationMinutes }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val weekSessionsCount: StateFlow<Int> = weeklySessions.map { sessionList ->
        sessionList.size
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val averageSessionMinutes: StateFlow<Int> = weeklySessions.map { sessionList ->
        if (sessionList.isEmpty()) 0
        else (sessionList.sumOf { it.actualDurationMinutes } / sessionList.size)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val weeklyDailyFocus: StateFlow<List<DayFocus>> = weeklySessions.map { sessionList ->
        val zone = ZoneId.systemDefault()
        val weekDates = WeeklyDateUtils.getCurrentWeekDates()
        val today = LocalDate.now()

        weekDates.map { targetDate ->
            val dayStart = targetDate.atStartOfDay(zone).toInstant().toEpochMilli()
            val dayEnd = targetDate.atTime(LocalTime.MAX).atZone(zone).toInstant().toEpochMilli()

            val minutes = sessionList.filter { it.completedAt in dayStart..dayEnd }
                .sumOf { it.actualDurationMinutes }

            DayFocus(
                dayName = targetDate.format(DateTimeFormatter.ofPattern("EEE")),
                minutes = minutes,
                isToday = targetDate == today
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val plannedVsActualData: StateFlow<PlannedVsActualData> = combine(tasks, weeklySessions) { taskList, sessionList ->
        val taskIdsWithSessions = sessionList.map { it.taskId }.filter { it != "STANDALONE_POMODORO" }.toSet()
        val focusedTasks = taskList.filter { it.id in taskIdsWithSessions }

        val planned = focusedTasks.sumOf { it.estimatedMinutes }
        val actual = sessionList.sumOf { it.actualDurationMinutes }

        PlannedVsActualData(plannedMinutes = planned, actualMinutes = actual)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlannedVsActualData(0, 0))

    val bestProductivityTime: StateFlow<String> = weeklySessions.map { sessionList ->
        if (sessionList.isEmpty()) return@map "No data this week"
        val blocks = mapOf(
            "12 AM – 6 AM" to 0..5,
            "6 AM – 9 AM" to 6..8,
            "9 AM – 12 PM" to 9..11,
            "12 PM – 3 PM" to 12..14,
            "3 PM – 6 PM" to 15..17,
            "6 PM – 9 PM" to 18..20,
            "9 PM – 12 AM" to 21..23
        )
        val blockTotals = mutableMapOf<String, Int>()
        for (session in sessionList) {
            val cal = Calendar.getInstance().apply { timeInMillis = session.startTime }
            val hour = cal.get(Calendar.HOUR_OF_DAY)
            for ((blockName, range) in blocks) {
                if (hour in range) {
                    blockTotals[blockName] = (blockTotals[blockName] ?: 0) + session.actualDurationMinutes
                    break
                }
            }
        }
        val best = blockTotals.maxByOrNull { it.value }
        if (best == null || best.value == 0) "No data this week" else best.key
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "No data this week")

    val mostProductiveDay: StateFlow<String> = weeklySessions.map { sessionList ->
        if (sessionList.isEmpty()) return@map "No data this week"
        val dayNames = listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
        val dayTotals = mutableMapOf<String, Int>()
        for (session in sessionList) {
            val cal = Calendar.getInstance().apply { timeInMillis = session.startTime }
            val dayOfWeekIndex = cal.get(Calendar.DAY_OF_WEEK) - 1
            val dayName = dayNames.getOrElse(dayOfWeekIndex) { "Sunday" }
            dayTotals[dayName] = (dayTotals[dayName] ?: 0) + session.actualDurationMinutes
        }
        val best = dayTotals.maxByOrNull { it.value }
        if (best == null || best.value == 0) "No data this week" else best.key
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "No data this week")

    val subjectBreakdowns: StateFlow<List<SubjectBreakdown>> = combine(tasks, weeklySessions) { taskList, sessionList ->
        if (sessionList.isEmpty()) return@combine emptyList()
        val taskMap = taskList.associateBy { it.id }
        val map = mutableMapOf<String, Pair<Int, Int>>()

        for (session in sessionList) {
            val isStandalone = session.taskId == "STANDALONE_POMODORO"
            val task = if (!isStandalone) taskMap[session.taskId] else null
            val subject = session.subject?.takeIf { it.isNotBlank() }
                ?: task?.subject?.takeIf { it.isNotBlank() }
                ?: "General"

            val current = map[subject] ?: Pair(0, 0)
            map[subject] = Pair(current.first + session.actualDurationMinutes, current.second + 1)
        }

        map.map { (subject, data) ->
            SubjectBreakdown(subject = subject, totalMinutes = data.first, sessionCount = data.second)
        }.sortedByDescending { it.totalMinutes }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val subjectDetailedBreakdowns: StateFlow<List<SubjectDetailedBreakdown>> = combine(tasks, weeklySessions) { taskList, sessionList ->
        if (sessionList.isEmpty()) return@combine emptyList()
        val taskMap = taskList.associateBy { it.id }

        val subjectMap = mutableMapOf<String, MutableMap<Pair<String, Boolean>, Pair<Int, Int>>>()

        for (session in sessionList) {
            val isStandalone = session.taskId == "STANDALONE_POMODORO"
            val task = if (!isStandalone) taskMap[session.taskId] else null
            val subject = session.subject?.takeIf { it.isNotBlank() }
                ?: task?.subject?.takeIf { it.isNotBlank() }
                ?: "General"

            val activityTitle = if (isStandalone) {
                session.activityTitle?.takeIf { it.isNotBlank() } ?: "Quick Focus (Pomodoro)"
            } else {
                task?.title ?: session.activityTitle ?: "Focus Task"
            }
            val isTask = !isStandalone && task != null

            val actMap = subjectMap.getOrPut(subject) { mutableMapOf() }
            val key = Pair(activityTitle, isTask)
            val current = actMap[key] ?: Pair(0, 0)
            actMap[key] = Pair(current.first + session.actualDurationMinutes, current.second + 1)
        }

        subjectMap.map { (subj, actMap) ->
            val activities = actMap.map { (key, data) ->
                ActivityBreakdown(
                    title = key.first,
                    totalMinutes = data.first,
                    sessionCount = data.second,
                    isTask = key.second
                )
            }.sortedByDescending { it.totalMinutes }

            SubjectDetailedBreakdown(
                subject = subj,
                totalMinutes = activities.sumOf { it.totalMinutes },
                sessionCount = activities.sumOf { it.sessionCount },
                activities = activities
            )
        }.sortedByDescending { it.totalMinutes }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val estimationAccuracy: StateFlow<EstimationAccuracyData?> = combine(tasks, weeklySessions) { taskList, sessionList ->
        if (sessionList.isEmpty()) return@combine null
        val taskIdsWithSessions = sessionList.map { it.taskId }.filter { it != "STANDALONE_POMODORO" }.toSet()
        val focusedTasks = taskList.filter { it.id in taskIdsWithSessions }

        val planned = focusedTasks.sumOf { it.estimatedMinutes }
        val actual = sessionList.sumOf { it.actualDurationMinutes }

        val maxVal = maxOf(planned, actual)
        val absDiff = abs(actual - planned)
        val accuracy = if (maxVal > 0) {
            ((1f - (absDiff.toFloat() / maxVal.toFloat())) * 100f).toInt().coerceIn(0, 100)
        } else 100

        EstimationAccuracyData(
            plannedMinutes = planned,
            actualMinutes = actual,
            accuracyPercent = accuracy,
            differenceMinutes = actual - planned
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val autopilotRecommendation: StateFlow<AutopilotRecommendation?> = combine(tasks, sessions) { taskList, sessionList ->
        AutopilotRecommendationEngine().recommend(taskList, sessionList, defaultFocusDurationMinutes = 25)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun checkPendingCompletionState(context: Context) {
        val settings = SettingsManager(context)

        // 1. Check if alarm ringtone is playing or pending completion exists
        if (settings.pendingSessionStatus == "AWAITING_LOG") {
            val session = FocusSession(
                id = if (settings.pendingSessionId.isNotBlank()) settings.pendingSessionId else System.currentTimeMillis().toString(),
                taskId = settings.pendingTaskId,
                startTime = settings.pendingStartTime,
                endTime = settings.pendingEndTime,
                actualDurationMinutes = settings.pendingActualMinutes,
                estimatedDurationMinutes = settings.pendingEstimatedMinutes,
                completedAt = settings.pendingCompletedAt,
                activityTitle = settings.pendingActivityTitle.takeIf { it.isNotBlank() },
                subject = settings.pendingSubject.takeIf { it.isNotBlank() },
                notes = settings.pendingNotes.takeIf { it.isNotBlank() }
            )
            _draftSession.value = session
            _timerState.value = TimerState.COMPLETED
            return
        }

        // 2. Monotonic timestamp check for running / paused timers across process death
        val savedState = settings.timerStateSaved
        val targetEndTime = settings.timerTargetEndTimeMillis
        val totalSecs = settings.timerTotalDurationSeconds
        val now = System.currentTimeMillis()

        when (savedState) {
            "RUNNING" -> {
                val diffSecs = (targetEndTime - now) / 1000L
                if (diffSecs <= 0) {
                    val totalMins = (totalSecs / 60).toInt().coerceAtLeast(1)
                    val startTime = if (targetEndTime > 0) targetEndTime - (totalSecs * 1000L) else now - (totalSecs * 1000L)

                    settings.pendingSessionStatus = "AWAITING_LOG"
                    settings.pendingSessionId = now.toString()
                    settings.pendingTaskId = settings.timerTaskIdSaved ?: "STANDALONE_POMODORO"
                    settings.pendingStartTime = startTime
                    settings.pendingEndTime = now
                    settings.pendingActualMinutes = totalMins
                    settings.pendingEstimatedMinutes = totalMins
                    settings.pendingCompletedAt = now
                    settings.timerStateSaved = "COMPLETED_AWAITING_LOG"

                    val session = FocusSession(
                        id = now.toString(),
                        taskId = settings.pendingTaskId,
                        startTime = startTime,
                        endTime = now,
                        actualDurationMinutes = totalMins,
                        estimatedDurationMinutes = totalMins,
                        completedAt = now,
                        activityTitle = if (settings.pendingTaskId == "STANDALONE_POMODORO") "Quick Focus (Pomodoro)" else null
                    )
                    _draftSession.value = session
                    _timerState.value = TimerState.COMPLETED
                } else {
                    _totalDurationSeconds.value = totalSecs
                    _remainingSeconds.value = diffSecs
                    targetEndTimeMillis = targetEndTime
                    sessionStartTime = targetEndTime - (totalSecs * 1000L)
                    _timerState.value = TimerState.RUNNING
                    startTimerJob(context)
                }
            }
            "STOPWATCH_RUNNING" -> {
                val startMillis = if (targetEndTime > 0) targetEndTime else now
                sessionStartTime = startMillis
                _isStopwatchMode.value = true
                val elapsedSecs = (now - startMillis) / 1000L
                _remainingSeconds.value = elapsedSecs
                _timerState.value = TimerState.RUNNING
                startStopwatchJob()
            }
            "PAUSED" -> {
                _totalDurationSeconds.value = totalSecs
                _remainingSeconds.value = settings.timerRemainingSecondsSaved
                _timerState.value = TimerState.PAUSED
            }
        }
    }

    fun exportSessions(context: Context, onResult: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val currentSessions = sessions.value
            if (currentSessions.isEmpty()) {
                withContext(Dispatchers.Main) {
                    onResult("No session data to export yet.")
                }
                return@launch
            }

            val currentTasks = tasks.value
            val csvContent = CsvExporter.generateCsv(currentSessions, currentTasks)

            try {
                val file = File(context.cacheDir, "productivity_autopilot_sessions.csv")
                file.writeText(csvContent)

                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )

                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/csv"
                    putExtra(Intent.EXTRA_SUBJECT, "Productivity Autopilot Sessions CSV")
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }

                val chooserIntent = Intent.createChooser(intent, "Export Session Data (CSV)")
                chooserIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

                withContext(Dispatchers.Main) {
                    context.startActivity(chooserIntent)
                    onResult("Export ready")
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onResult("Export failed: ${e.localizedMessage}")
                }
            }
        }
    }

    fun clearAllData(context: Context, onCleared: () -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val db = ProductivityDatabase.getDatabase(context)
                db.taskDao().deleteAllTasks()
                db.focusSessionDao().deleteAllSessions()

                NotificationHelper.cancelDailyReminder(context)

                withContext(Dispatchers.Main) {
                    resetFocusState(context)
                    onCleared()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onCleared()
                }
            }
        }
    }

    fun deleteTask(task: Task, context: Context, onResult: (String?) -> Unit) {
        if (isDeletingTask) return

        if (_selectedTask.value?.id == task.id && _timerState.value != TimerState.IDLE) {
            onResult("This task is currently in a focus session. Finish or leave the session before deleting it.")
            return
        }

        isDeletingTask = true
        viewModelScope.launch(Dispatchers.IO) {
            try {
                taskRepository.deleteTask(task)
                withContext(Dispatchers.Main) {
                    isDeletingTask = false
                    onResult(null)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    isDeletingTask = false
                    onResult("Failed to delete task: ${e.localizedMessage}")
                }
            }
        }
    }

    fun updateSession(session: FocusSession) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                sessionRepository.insertSession(session)
            } catch (e: Exception) {
                // Ignore DB error
            }
        }
    }

    fun deleteSession(session: FocusSession) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                sessionRepository.deleteSession(session)
            } catch (e: Exception) {
                // Ignore DB error
            }
        }
    }

    fun setFocusMode(isStopwatch: Boolean, context: Context) {
        if (_timerState.value == TimerState.RUNNING || _timerState.value == TimerState.PAUSED) return
        _isStopwatchMode.value = isStopwatch
        resetFocusState(context)
    }

    fun startFocus(context: Context, task: Task, durationMinutes: Int = if (task.estimatedMinutes > 0) task.estimatedMinutes else 25) {
        if (_timerState.value == TimerState.RUNNING || _timerState.value == TimerState.PAUSED || _draftSession.value != null) return

        _isStopwatchMode.value = false
        _selectedTask.value = task
        val totalSecs = durationMinutes * 60L
        _totalDurationSeconds.value = totalSecs
        _remainingSeconds.value = totalSecs
        sessionStartTime = System.currentTimeMillis()
        targetEndTimeMillis = sessionStartTime + (totalSecs * 1000L)
        _timerState.value = TimerState.RUNNING

        val settings = SettingsManager(context)
        settings.timerStateSaved = "RUNNING"
        settings.timerTargetEndTimeMillis = targetEndTimeMillis
        settings.timerTotalDurationSeconds = totalSecs
        settings.timerTaskIdSaved = task.id

        FocusAlarmManager.scheduleCompletionAlarm(context, targetEndTimeMillis)
        startTimerJob(context)
    }

    fun startStandalonePomodoro(context: Context, durationMinutes: Int = 25) {
        if (_timerState.value == TimerState.RUNNING || _timerState.value == TimerState.PAUSED || _draftSession.value != null) return

        _isStopwatchMode.value = false
        val standaloneTask = Task(
            id = "STANDALONE_POMODORO",
            title = "Quick Focus (Pomodoro)",
            description = "Standalone Pomodoro Session",
            subject = "General",
            priority = Priority.MEDIUM,
            estimatedMinutes = durationMinutes,
            deadline = "Today",
            isCompleted = false
        )

        _selectedTask.value = standaloneTask
        val totalSecs = durationMinutes * 60L
        _totalDurationSeconds.value = totalSecs
        _remainingSeconds.value = totalSecs
        sessionStartTime = System.currentTimeMillis()
        targetEndTimeMillis = sessionStartTime + (totalSecs * 1000L)
        _timerState.value = TimerState.RUNNING

        val settings = SettingsManager(context)
        settings.timerStateSaved = "RUNNING"
        settings.timerTargetEndTimeMillis = targetEndTimeMillis
        settings.timerTotalDurationSeconds = totalSecs
        settings.timerTaskIdSaved = "STANDALONE_POMODORO"

        FocusAlarmManager.scheduleCompletionAlarm(context, targetEndTimeMillis)
        startTimerJob(context)
    }

    fun startStopwatch(context: Context) {
        if (_timerState.value == TimerState.RUNNING || _timerState.value == TimerState.PAUSED || _draftSession.value != null) return

        _isStopwatchMode.value = true
        val standaloneTask = Task(
            id = "STANDALONE_POMODORO",
            title = "Quick Focus (Stopwatch)",
            description = "Standalone Stopwatch Session",
            subject = "General",
            priority = Priority.MEDIUM,
            estimatedMinutes = 0,
            deadline = "Today",
            isCompleted = false
        )

        _selectedTask.value = standaloneTask
        _totalDurationSeconds.value = 0L
        _remainingSeconds.value = 0L
        sessionStartTime = System.currentTimeMillis()
        _timerState.value = TimerState.RUNNING

        val settings = SettingsManager(context)
        settings.timerStateSaved = "STOPWATCH_RUNNING"
        settings.timerTargetEndTimeMillis = sessionStartTime

        startStopwatchJob()
    }

    private fun startStopwatchJob() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            val startMillis = sessionStartTime
            while (isActive && _timerState.value == TimerState.RUNNING && _isStopwatchMode.value) {
                val now = System.currentTimeMillis()
                val elapsedSecs = (now - startMillis) / 1000L
                _remainingSeconds.value = elapsedSecs
                delay(500L)
            }
        }
    }

    fun endStopwatch(context: Context) {
        if (!_isStopwatchMode.value) return
        timerJob?.cancel()
        val elapsedSecs = _remainingSeconds.value.coerceAtLeast(1L)
        val actualMinutes = ((elapsedSecs + 30) / 60).toInt().coerceAtLeast(1)
        val now = System.currentTimeMillis()

        val settings = SettingsManager(context)
        settings.pendingSessionStatus = "AWAITING_LOG"
        settings.pendingSessionId = now.toString()
        settings.pendingTaskId = "STANDALONE_POMODORO"
        settings.pendingStartTime = sessionStartTime
        settings.pendingEndTime = now
        settings.pendingActualMinutes = actualMinutes
        settings.pendingEstimatedMinutes = actualMinutes
        settings.pendingCompletedAt = now
        settings.pendingActivityTitle = "Quick Focus (Stopwatch)"
        settings.pendingSubject = "General"
        settings.timerStateSaved = "COMPLETED_AWAITING_LOG"

        _draftSession.value = FocusSession(
            id = now.toString(),
            taskId = "STANDALONE_POMODORO",
            startTime = sessionStartTime,
            endTime = now,
            actualDurationMinutes = actualMinutes,
            estimatedDurationMinutes = actualMinutes,
            completedAt = now,
            activityTitle = "Quick Focus (Stopwatch)",
            subject = "General",
            sessionType = "STOPWATCH"
        )
        _timerState.value = TimerState.COMPLETED
    }

    fun saveTimerProgress(context: Context) {
        if (_timerState.value != TimerState.PAUSED) return
        timerJob?.cancel()
        FocusAlarmManager.cancelCompletionAlarm(context)

        val totalEstSecs = _totalDurationSeconds.value
        val remainingSecs = _remainingSeconds.value
        val elapsedSecs = (totalEstSecs - remainingSecs).coerceAtLeast(1L)
        val actualMinutes = ((elapsedSecs + 30) / 60).toInt().coerceAtLeast(1)
        val estMinutes = (totalEstSecs / 60).toInt().coerceAtLeast(1)
        val now = System.currentTimeMillis()

        val task = _selectedTask.value ?: Task(
            id = "STANDALONE_POMODORO",
            title = "Quick Focus (Pomodoro)",
            description = "Partial Session",
            subject = "General",
            priority = Priority.MEDIUM,
            estimatedMinutes = estMinutes,
            deadline = "Today"
        )

        val settings = SettingsManager(context)
        settings.pendingSessionStatus = "AWAITING_LOG"
        settings.pendingSessionId = now.toString()
        settings.pendingTaskId = task.id
        settings.pendingStartTime = sessionStartTime
        settings.pendingEndTime = now
        settings.pendingActualMinutes = actualMinutes
        settings.pendingEstimatedMinutes = estMinutes
        settings.pendingCompletedAt = now
        settings.pendingActivityTitle = if (task.id == "STANDALONE_POMODORO") "Quick Focus (Pomodoro)" else task.title
        settings.pendingSubject = if (task.id == "STANDALONE_POMODORO") "General" else task.subject
        settings.timerStateSaved = "COMPLETED_AWAITING_LOG"

        _draftSession.value = FocusSession(
            id = now.toString(),
            taskId = task.id,
            startTime = sessionStartTime,
            endTime = now,
            actualDurationMinutes = actualMinutes,
            estimatedDurationMinutes = estMinutes,
            completedAt = now,
            activityTitle = if (task.id == "STANDALONE_POMODORO") "Quick Focus (Pomodoro)" else task.title,
            subject = if (task.id == "STANDALONE_POMODORO") "General" else task.subject,
            sessionType = "PARTIAL"
        )
        _timerState.value = TimerState.COMPLETED
    }

    private fun startTimerJob(context: Context) {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            val startTimeMillis = System.currentTimeMillis()
            val initialRemaining = _remainingSeconds.value
            val endMillis = if (targetEndTimeMillis > 0) targetEndTimeMillis else startTimeMillis + (initialRemaining * 1000L)

            while (isActive && _timerState.value == TimerState.RUNNING) {
                val now = System.currentTimeMillis()
                val diffSecs = (endMillis - now) / 1000L
                if (diffSecs <= 0) {
                    _remainingSeconds.value = 0L
                    _timerState.value = TimerState.COMPLETED
                    onTimerFinished(context)
                    break
                } else {
                    _remainingSeconds.value = diffSecs
                }
                delay(500L)
            }
        }
    }

    fun pauseTimer(context: Context) {
        if (_timerState.value == TimerState.RUNNING) {
            timerJob?.cancel()
            FocusAlarmManager.cancelCompletionAlarm(context)
            _timerState.value = TimerState.PAUSED

            val settings = SettingsManager(context)
            settings.timerStateSaved = "PAUSED"
            settings.timerRemainingSecondsSaved = _remainingSeconds.value
        }
    }

    fun resumeTimer(context: Context) {
        if (_timerState.value == TimerState.PAUSED) {
            if (_isStopwatchMode.value) {
                val currentElapsed = _remainingSeconds.value
                sessionStartTime = System.currentTimeMillis() - (currentElapsed * 1000L)
                _timerState.value = TimerState.RUNNING

                val settings = SettingsManager(context)
                settings.timerStateSaved = "STOPWATCH_RUNNING"
                settings.timerTargetEndTimeMillis = sessionStartTime

                startStopwatchJob()
            } else {
                val remainingSecs = _remainingSeconds.value
                sessionStartTime = System.currentTimeMillis()
                targetEndTimeMillis = sessionStartTime + (remainingSecs * 1000L)
                _timerState.value = TimerState.RUNNING

                val settings = SettingsManager(context)
                settings.timerStateSaved = "RUNNING"
                settings.timerTargetEndTimeMillis = targetEndTimeMillis

                FocusAlarmManager.scheduleCompletionAlarm(context, targetEndTimeMillis)
                startTimerJob(context)
            }
        }
    }

    fun stopTimerManually(context: Context) {
        if (_timerState.value == TimerState.COMPLETED) return
        timerJob?.cancel()
        FocusAlarmManager.cancelCompletionAlarm(context)
        _timerState.value = TimerState.COMPLETED
        onTimerFinished(context)
    }

    private fun onTimerFinished(context: Context) {
        prepareDraftSession(context)
    }

    private fun prepareDraftSession(context: Context) {
        val task = _selectedTask.value ?: return
        val endTime = System.currentTimeMillis()
        val totalEstimatedSecs = _totalDurationSeconds.value
        val remainingSecs = _remainingSeconds.value
        val elapsedSecs = (totalEstimatedSecs - remainingSecs).coerceAtLeast(1L)
        val actualMinutes = ((elapsedSecs + 30) / 60).toInt().coerceAtLeast(1)
        val estimatedMinutes = task.estimatedMinutes.takeIf { it > 0 } ?: (totalEstimatedSecs / 60).toInt()

        val settings = SettingsManager(context)
        settings.pendingSessionStatus = "AWAITING_LOG"
        settings.pendingSessionId = endTime.toString()
        settings.pendingTaskId = task.id
        settings.pendingStartTime = sessionStartTime
        settings.pendingEndTime = endTime
        settings.pendingActualMinutes = actualMinutes
        settings.pendingEstimatedMinutes = estimatedMinutes
        settings.pendingCompletedAt = endTime
        settings.pendingActivityTitle = if (task.id == "STANDALONE_POMODORO") "Quick Focus (Pomodoro)" else task.title
        settings.pendingSubject = if (task.id == "STANDALONE_POMODORO") "General" else task.subject
        settings.timerStateSaved = "COMPLETED_AWAITING_LOG"

        _draftSession.value = FocusSession(
            id = endTime.toString(),
            taskId = task.id,
            startTime = sessionStartTime,
            endTime = endTime,
            actualDurationMinutes = actualMinutes,
            estimatedDurationMinutes = estimatedMinutes,
            completedAt = endTime,
            activityTitle = if (task.id == "STANDALONE_POMODORO") "Quick Focus (Pomodoro)" else task.title,
            subject = if (task.id == "STANDALONE_POMODORO") "General" else task.subject
        )
    }

    fun saveDraftSession(context: Context, onSaved: () -> Unit = {}) {
        if (isSavingSession) return
        val session = _draftSession.value ?: return
        isSavingSession = true

        val isStandalone = session.taskId == "STANDALONE_POMODORO"
        val task = if (!isStandalone) tasks.value.find { it.id == session.taskId } else null
        val taskTitle = if (isStandalone) (session.activityTitle ?: "Quick Focus (Pomodoro)") else (task?.title ?: "Focus Session")
        val durationMins = session.actualDurationMinutes

        viewModelScope.launch(Dispatchers.IO) {
            try {
                sessionRepository.insertSession(session)

                if (!isStandalone && task != null) {
                    val updatedTask = task.copy(
                        isCompleted = true,
                        completedAt = System.currentTimeMillis()
                    )
                    taskRepository.updateTask(updatedTask)
                }

                NotificationHelper.showSessionCompleteNotification(
                    getApplication(),
                    taskTitle,
                    durationMins
                )
            } catch (e: Exception) {
                // Ignore DB error
            } finally {
                withContext(Dispatchers.Main) {
                    FocusAlarmSoundManager.stopAlarm()
                    val settings = SettingsManager(context)
                    settings.clearPendingSessionState()
                    _draftSession.value = null
                    resetFocusState(context)
                    isSavingSession = false
                    onSaved()
                }
            }
        }
    }

    fun saveStandaloneActivity(
        context: Context,
        activityTitle: String,
        subject: String,
        notes: String,
        onSaved: () -> Unit = {}
    ) {
        if (isSavingSession) return
        val draft = _draftSession.value ?: return
        isSavingSession = true

        val updatedSession = draft.copy(
            activityTitle = activityTitle,
            subject = subject,
            notes = notes
        )

        viewModelScope.launch(Dispatchers.IO) {
            try {
                sessionRepository.insertSession(updatedSession)
                NotificationHelper.showSessionCompleteNotification(
                    getApplication(),
                    activityTitle,
                    updatedSession.actualDurationMinutes
                )
            } catch (e: Exception) {
                // Ignore DB error
            } finally {
                withContext(Dispatchers.Main) {
                    FocusAlarmSoundManager.stopAlarm()
                    val settings = SettingsManager(context)
                    settings.clearPendingSessionState()
                    _draftSession.value = null
                    resetFocusState(context)
                    isSavingSession = false
                    onSaved()
                }
            }
        }
    }

    fun discardDraftSession(context: Context, onDiscarded: () -> Unit = {}) {
        FocusAlarmSoundManager.stopAlarm()
        FocusAlarmManager.cancelCompletionAlarm(context)
        val settings = SettingsManager(context)
        settings.clearPendingSessionState()
        _draftSession.value = null
        resetFocusState(context)
        onDiscarded()
    }

    fun cancelActiveSession(context: Context) {
        timerJob?.cancel()
        FocusAlarmSoundManager.stopAlarm()
        FocusAlarmManager.cancelCompletionAlarm(context)
        val settings = SettingsManager(context)
        settings.clearPendingSessionState()
        _draftSession.value = null
        resetFocusState(context)
    }

    fun resetFocusState(context: Context? = null) {
        timerJob?.cancel()
        context?.let {
            FocusAlarmManager.cancelCompletionAlarm(it)
            FocusAlarmSoundManager.stopAlarm()
            val settings = SettingsManager(it)
            settings.clearPendingSessionState()
        }
        _timerState.value = TimerState.IDLE
        _selectedTask.value = null
        _remainingSeconds.value = 0L
        _totalDurationSeconds.value = 0L
        targetEndTimeMillis = 0L
    }

    fun addTask(task: Task) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                taskRepository.insertTask(task)
            } catch (e: Exception) {
                // Ignore DB error
            }
        }
    }

    fun updateTask(task: Task) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                taskRepository.updateTask(task)
            } catch (e: Exception) {
                // Ignore DB error
            }
        }
    }

    fun toggleTaskComplete(taskId: String) {
        if (taskId == "STANDALONE_POMODORO") return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val currentTasks = tasks.value
                val targetTask = currentTasks.find { it.id == taskId }
                targetTask?.let {
                    val newIsCompleted = !it.isCompleted
                    val updated = it.copy(
                        isCompleted = newIsCompleted,
                        completedAt = if (newIsCompleted) System.currentTimeMillis() else null
                    )
                    taskRepository.updateTask(updated)
                }
            } catch (e: Exception) {
                // Ignore DB error
            }
        }
    }

    private fun getStartOfTodayMillis(): Long {
        return LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }
}
