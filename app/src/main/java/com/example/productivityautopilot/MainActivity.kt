package com.example.productivityautopilot

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.productivityautopilot.data.export.BackupRestoreManager
import com.example.productivityautopilot.notification.AppTheme
import com.example.productivityautopilot.notification.FocusAlarmSoundManager
import com.example.productivityautopilot.notification.NotificationHelper
import com.example.productivityautopilot.notification.SettingsManager
import com.example.productivityautopilot.ui.screens.*
import com.example.productivityautopilot.ui.theme.ProductivityAutopilotTheme
import com.example.productivityautopilot.viewmodel.FocusViewModel
import com.example.productivityautopilot.viewmodel.HabitsViewModel
import com.example.productivityautopilot.viewmodel.TimerState
import kotlinx.coroutines.launch
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        NotificationHelper.createNotificationChannel(this)
        val settings = SettingsManager(this)
        if (settings.dailyReminderEnabled) {
            NotificationHelper.scheduleDailyReminder(this, settings.reminderHour, settings.reminderMinute)
        }

        setContent {
            var currentTheme by remember { mutableStateOf(settings.appTheme) }

            ProductivityAutopilotTheme(theme = currentTheme) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val permissionLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.RequestPermission()
                    ) {}

                    LaunchedEffect(Unit) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }

                var showOnboarding by remember { mutableStateOf(!settings.onboardingCompleted) }

                if (showOnboarding) {
                    OnboardingScreen(
                        onGetStarted = {
                            settings.onboardingCompleted = true
                            showOnboarding = false
                        }
                    )
                } else {
                    ProductivityAutopilotApp(
                        currentTheme = currentTheme,
                        onThemeChanged = { newTheme ->
                            settings.appTheme = newTheme
                            currentTheme = newTheme
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ProductivityAutopilotApp(
    currentTheme: AppTheme = AppTheme.SYSTEM_DEFAULT,
    onThemeChanged: (AppTheme) -> Unit = {},
    focusViewModel: FocusViewModel = viewModel(),
    habitsViewModel: HabitsViewModel = viewModel()
) {
    val context = LocalContext.current
    val settingsManager = remember { SettingsManager(context) }
    val todayStr = remember { LocalDate.now().toString() }
    val coroutineScope = rememberCoroutineScope()

    var showDailySleepPopup by remember { mutableStateOf(false) }
    var editSleepForDate by remember { mutableStateOf<String?>(null) }

    // SAF Launchers for Backup & Restore
    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val success = BackupRestoreManager.exportBackupToUri(context, uri)
                Toast.makeText(
                    context,
                    if (success) "Backup exported successfully!" else "Failed to export backup.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val result = BackupRestoreManager.restoreBackupFromUri(context, uri)
                result.onSuccess {
                    Toast.makeText(context, "Backup restored successfully!", Toast.LENGTH_SHORT).show()
                    onThemeChanged(settingsManager.appTheme)
                }.onFailure { ex ->
                    Toast.makeText(context, "Restore failed: ${ex.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    // Sync persistent timer & pending completion state on launch / resume
    LaunchedEffect(Unit) {
        focusViewModel.checkPendingCompletionState(context)

        if (settingsManager.lastSleepPromptDate != todayStr) {
            showDailySleepPopup = true
        }
    }

    var selectedTab by remember { mutableStateOf(NavigationTab.HOME) }
    var showTaskSelection by remember { mutableStateOf(false) }
    var showLeaveConfirmation by remember { mutableStateOf(false) }

    val tasks by focusViewModel.tasks.collectAsStateWithLifecycle()
    val todaysFocusMinutes by focusViewModel.todaysFocusMinutes.collectAsStateWithLifecycle()
    val todaysSessionsCount by focusViewModel.todaysSessionsCount.collectAsStateWithLifecycle()
    val weekFocusMinutes by focusViewModel.weekFocusMinutes.collectAsStateWithLifecycle()
    val weekSessionsCount by focusViewModel.weekSessionsCount.collectAsStateWithLifecycle()
    val averageSessionMinutes by focusViewModel.averageSessionMinutes.collectAsStateWithLifecycle()
    val weeklyDailyFocus by focusViewModel.weeklyDailyFocus.collectAsStateWithLifecycle()
    val plannedVsActualData by focusViewModel.plannedVsActualData.collectAsStateWithLifecycle()
    val bestProductivityTime by focusViewModel.bestProductivityTime.collectAsStateWithLifecycle()
    val mostProductiveDay by focusViewModel.mostProductiveDay.collectAsStateWithLifecycle()
    val subjectBreakdowns by focusViewModel.subjectBreakdowns.collectAsStateWithLifecycle()
    val subjectDetailedBreakdowns by focusViewModel.subjectDetailedBreakdowns.collectAsStateWithLifecycle()
    val estimationAccuracy by focusViewModel.estimationAccuracy.collectAsStateWithLifecycle()
    val autopilotRecommendation by focusViewModel.autopilotRecommendation.collectAsStateWithLifecycle()
    val standaloneSessions by focusViewModel.standaloneSessions.collectAsStateWithLifecycle()
    val isStopwatchMode by focusViewModel.isStopwatchMode.collectAsStateWithLifecycle()

    val habits by habitsViewModel.habits.collectAsStateWithLifecycle()
    val habitCompletions by habitsViewModel.habitCompletions.collectAsStateWithLifecycle()
    val weeklySleepRecords by habitsViewModel.weeklySleepRecords.collectAsStateWithLifecycle()

    val selectedTask by focusViewModel.selectedTask.collectAsStateWithLifecycle()
    val timerState by focusViewModel.timerState.collectAsStateWithLifecycle()
    val remainingSeconds by focusViewModel.remainingSeconds.collectAsStateWithLifecycle()
    val totalSeconds by focusViewModel.totalDurationSeconds.collectAsStateWithLifecycle()
    val draftSession by focusViewModel.draftSession.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    val isSessionActive = selectedTask != null && (timerState == TimerState.RUNNING || timerState == TimerState.PAUSED)

    // Handle Android system back gesture when session is active
    BackHandler(enabled = isSessionActive) {
        showLeaveConfirmation = true
    }

    // Handle Session Complete screen / Standalone Activity Recording
    if (draftSession != null) {
        val session = draftSession!!
        val isStandalone = session.taskId == "STANDALONE_POMODORO"

        if (isStandalone) {
            StandaloneActivityRecordingDialog(
                session = session,
                onSave = { activityTitle, subject, notes ->
                    focusViewModel.saveStandaloneActivity(context, activityTitle, subject, notes)
                },
                onDiscard = {
                    focusViewModel.discardDraftSession(context)
                },
                onStopAlarm = {
                    FocusAlarmSoundManager.stopAlarm()
                }
            )
        } else {
            val task = tasks.find { it.id == session.taskId }
            SessionCompleteScreen(
                session = session,
                task = task,
                onSave = {
                    focusViewModel.saveDraftSession(context)
                },
                onDiscard = {
                    focusViewModel.discardDraftSession(context)
                },
                onStopAlarm = {
                    FocusAlarmSoundManager.stopAlarm()
                }
            )
        }
        return
    }

    // Handle Active Focus Timer screen for task-linked sessions
    if (selectedTask != null && selectedTask?.id != "STANDALONE_POMODORO" && timerState != TimerState.IDLE) {
        FocusTimerScreen(
            task = selectedTask!!,
            timerState = timerState,
            remainingSeconds = remainingSeconds,
            totalSeconds = totalSeconds,
            onPause = { focusViewModel.pauseTimer(context) },
            onResume = { focusViewModel.resumeTimer(context) },
            onStop = { focusViewModel.stopTimerManually(context) }
        )

        if (showLeaveConfirmation) {
            AlertDialog(
                onDismissRequest = { showLeaveConfirmation = false },
                containerColor = MaterialTheme.colorScheme.surface,
                title = {
                    Text(
                        text = "Leave focus session?",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                },
                text = {
                    Text(
                        text = "Your current session is still in progress. Leaving will discard this session.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showLeaveConfirmation = false
                            focusViewModel.cancelActiveSession(context)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Leave Session", color = MaterialTheme.colorScheme.onError)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showLeaveConfirmation = false }) {
                        Text("Continue Session", color = MaterialTheme.colorScheme.primary)
                    }
                }
            )
        }
        return
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    selected = selectedTab == NavigationTab.HOME,
                    onClick = { selectedTab = NavigationTab.HOME },
                    icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                    label = { Text("Home") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == NavigationTab.TASKS,
                    onClick = { selectedTab = NavigationTab.TASKS },
                    icon = { Icon(Icons.Default.List, contentDescription = "Tasks") },
                    label = { Text("Tasks") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == NavigationTab.FOCUS,
                    onClick = { selectedTab = NavigationTab.FOCUS },
                    icon = { Icon(Icons.Default.Timer, contentDescription = "Focus") },
                    label = { Text("Focus") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == NavigationTab.HABITS,
                    onClick = { selectedTab = NavigationTab.HABITS },
                    icon = { Icon(Icons.Default.Bedtime, contentDescription = "Sleep & Habits") },
                    label = { Text("Habits") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == NavigationTab.STATS,
                    onClick = { selectedTab = NavigationTab.STATS },
                    icon = { Icon(Icons.Default.BarChart, contentDescription = "Stats") },
                    label = { Text("Stats") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == NavigationTab.SETTINGS,
                    onClick = { selectedTab = NavigationTab.SETTINGS },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                    label = { Text("Settings") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (selectedTab) {
                NavigationTab.HOME -> {
                    HomeScreen(
                        tasks = tasks,
                        todaysFocusMinutes = todaysFocusMinutes,
                        todaysSessionsCount = todaysSessionsCount,
                        weekFocusMinutes = weekFocusMinutes,
                        recommendation = autopilotRecommendation,
                        onStartFocus = { showTaskSelection = true },
                        onNavigateToTasks = { selectedTab = NavigationTab.TASKS },
                        onTaskClick = { task ->
                            focusViewModel.startFocus(context, task)
                        },
                        onStartFocusForTask = { task ->
                            focusViewModel.startFocus(context, task)
                        }
                    )
                }
                NavigationTab.TASKS -> {
                    TasksScreen(
                        tasks = tasks,
                        onToggleTaskComplete = { taskId ->
                            focusViewModel.toggleTaskComplete(taskId)
                        },
                        onAddTask = { newTask ->
                            focusViewModel.addTask(newTask)
                        },
                        onUpdateTask = { updatedTask ->
                            focusViewModel.updateTask(updatedTask)
                        },
                        onStartFocusForTask = { task ->
                            focusViewModel.startFocus(context, task)
                        },
                        onDeleteTask = { task ->
                            focusViewModel.deleteTask(task, context) { errorMsg ->
                                if (errorMsg != null) {
                                    Toast.makeText(context, errorMsg, Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    )
                }
                NavigationTab.FOCUS -> {
                    FocusScreen(
                        timerState = timerState,
                        remainingSeconds = remainingSeconds,
                        totalSeconds = totalSeconds,
                        isStopwatchMode = isStopwatchMode,
                        standaloneSessions = standaloneSessions,
                        onModeChange = { isStopwatch ->
                            focusViewModel.setFocusMode(isStopwatch, context)
                        },
                        onStartFocus = { durationMinutes ->
                            focusViewModel.startStandalonePomodoro(context, durationMinutes)
                        },
                        onStartStopwatch = {
                            focusViewModel.startStopwatch(context)
                        },
                        onPause = {
                            focusViewModel.pauseTimer(context)
                        },
                        onResume = {
                            focusViewModel.resumeTimer(context)
                        },
                        onReset = {
                            focusViewModel.resetFocusState(context)
                        },
                        onCancel = {
                            focusViewModel.cancelActiveSession(context)
                        },
                        onEndStopwatch = {
                            focusViewModel.endStopwatch(context)
                        },
                        onSaveProgress = {
                            focusViewModel.saveTimerProgress(context)
                        },
                        onEditSession = { session ->
                            focusViewModel.updateSession(session)
                        },
                        onDeleteSession = { session ->
                            focusViewModel.deleteSession(session)
                        }
                    )
                }
                NavigationTab.HABITS -> {
                    HabitsScreen(
                        habits = habits,
                        habitCompletions = habitCompletions,
                        weeklySleepRecords = weeklySleepRecords,
                        onToggleHabitCompletion = { habitId, date, currentStatus ->
                            habitsViewModel.toggleHabitCompletion(habitId, date, currentStatus)
                        },
                        onAddHabit = { name ->
                            habitsViewModel.addHabit(name)
                        },
                        onUpdateHabit = { habit, newName ->
                            habitsViewModel.updateHabit(habit, newName)
                        },
                        onDeleteHabit = { habit ->
                            habitsViewModel.deleteHabit(habit)
                        },
                        onEditSleepClick = {
                            editSleepForDate = todayStr
                        }
                    )
                }
                NavigationTab.STATS -> StatsScreen(
                    weekFocusMinutes = weekFocusMinutes,
                    weekSessionsCount = weekSessionsCount,
                    averageSessionMinutes = averageSessionMinutes,
                    weeklyDailyFocus = weeklyDailyFocus,
                    plannedVsActual = plannedVsActualData,
                    bestProductivityTime = bestProductivityTime,
                    mostProductiveDay = mostProductiveDay,
                    subjectBreakdowns = subjectBreakdowns,
                    subjectDetailedBreakdowns = subjectDetailedBreakdowns,
                    estimationAccuracy = estimationAccuracy,
                    completedTasksCount = tasks.count { it.isCompleted },
                    totalTasksCount = tasks.size
                )
                NavigationTab.SETTINGS -> {
                    SettingsScreen(
                        currentTheme = currentTheme,
                        onThemeChanged = onThemeChanged,
                        onExportData = { onResult ->
                            focusViewModel.exportSessions(context, onResult)
                        },
                        onBackupData = {
                            backupLauncher.launch("productivity_autopilot_backup_${LocalDate.now()}.json")
                        },
                        onRestoreData = {
                            restoreLauncher.launch(arrayOf("application/json", "*/*"))
                        },
                        onClearData = { onCleared ->
                            focusViewModel.clearAllData(context, onCleared)
                        }
                    )
                }
            }
        }
    }

    if (showTaskSelection) {
        TaskSelectionDialog(
            tasks = tasks,
            onDismiss = { showTaskSelection = false },
            onTaskSelected = { task ->
                showTaskSelection = false
                focusViewModel.startFocus(context, task)
            },
            onStartStandalonePomodoro = {
                showTaskSelection = false
                focusViewModel.startStandalonePomodoro(context, 25)
            }
        )
    }

    // Daily Sleep Check-In Popup (Triggered once per calendar date)
    if (showDailySleepPopup) {
        val todayRecord = weeklySleepRecords[todayStr]
        DailySleepCheckInDialog(
            initialDurationHours = todayRecord?.durationHours ?: 7.5f,
            initialRecoveryRating = todayRecord?.recoveryRating ?: 8,
            dateString = todayStr,
            onDismiss = {
                showDailySleepPopup = false
            },
            onSave = { durationHours, recoveryRating ->
                habitsViewModel.saveSleepRecord(todayStr, durationHours, recoveryRating)
                settingsManager.lastSleepPromptDate = todayStr
                showDailySleepPopup = false
            }
        )
    }

    // Edit Sleep Record Dialog
    if (editSleepForDate != null) {
        val targetDate = editSleepForDate!!
        val record = weeklySleepRecords[targetDate]
        DailySleepCheckInDialog(
            initialDurationHours = record?.durationHours ?: 7.5f,
            initialRecoveryRating = record?.recoveryRating ?: 8,
            dateString = targetDate,
            onDismiss = {
                editSleepForDate = null
            },
            onSave = { durationHours, recoveryRating ->
                habitsViewModel.saveSleepRecord(targetDate, durationHours, recoveryRating)
                if (targetDate == todayStr) {
                    settingsManager.lastSleepPromptDate = todayStr
                }
                editSleepForDate = null
            }
        )
    }
}

enum class NavigationTab {
    HOME, TASKS, FOCUS, HABITS, STATS, SETTINGS
}
