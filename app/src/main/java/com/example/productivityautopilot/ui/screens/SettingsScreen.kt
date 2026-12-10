package com.example.productivityautopilot.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.productivityautopilot.notification.AppTheme
import com.example.productivityautopilot.notification.NotificationHelper
import com.example.productivityautopilot.notification.SettingsManager
import com.example.productivityautopilot.ui.theme.*
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class ThemePreviewItem(
    val theme: AppTheme,
    val name: String,
    val bg: Color,
    val surface: Color,
    val primary: Color
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    currentTheme: AppTheme = AppTheme.SYSTEM_DEFAULT,
    onThemeChanged: (AppTheme) -> Unit = {},
    onExportData: ((String) -> Unit) -> Unit = {},
    onBackupData: () -> Unit = {},
    onRestoreData: () -> Unit = {},
    onClearData: (() -> Unit) -> Unit = {}
) {
    val context = LocalContext.current
    val settingsManager = remember { SettingsManager(context) }

    var defaultFocusDuration by remember { mutableFloatStateOf(settingsManager.defaultFocusDuration) }
    var dailyGoalHours by remember { mutableFloatStateOf(settingsManager.dailyGoalHours) }
    var dailyReminderEnabled by remember { mutableStateOf(settingsManager.dailyReminderEnabled) }
    var sessionNotificationEnabled by remember { mutableStateOf(settingsManager.sessionNotificationEnabled) }
    var reduceMotionEnabled by remember { mutableStateOf(settingsManager.reduceMotionEnabled) }
    var reminderHour by remember { mutableIntStateOf(settingsManager.reminderHour) }
    var reminderMinute by remember { mutableIntStateOf(settingsManager.reminderMinute) }

    var showClearDataDialog by remember { mutableStateOf(false) }
    var showRestoreConfirmDialog by remember { mutableStateOf(false) }
    var showTimePickerDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val reminderTimeFormatted = formatTimeStr(reminderHour, reminderMinute)

    val themeLabel = when (currentTheme) {
        AppTheme.SYSTEM_DEFAULT -> "System Default"
        AppTheme.MIDNIGHT -> "Midnight (Default)"
        AppTheme.GRAPHITE -> "Graphite"
        AppTheme.NORD -> "Nord"
        AppTheme.DUSK -> "Dusk"
        AppTheme.EMBER -> "Ember"
        AppTheme.SAGE -> "Sage"
        AppTheme.OCEAN -> "Ocean"
        AppTheme.FOREST -> "Forest"
        AppTheme.SAND -> "Sand"
        AppTheme.LIGHT -> "Light"
    }

    val lastBackupTimestamp = settingsManager.lastBackupTimestamp
    val lastBackupFormatted = remember(lastBackupTimestamp) {
        if (lastBackupTimestamp > 0) {
            try {
                val formatter = DateTimeFormatter.ofPattern("MMM d, yyyy, h:mm a")
                    .withZone(ZoneId.systemDefault())
                "Last Backup: ${formatter.format(Instant.ofEpochMilli(lastBackupTimestamp))}"
            } catch (e: Exception) {
                "Last Backup: Unknown"
            }
        } else {
            "Last Backup: Never"
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Settings",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Section: Focus & Goals
            SettingsSectionHeader(title = "Focus & Goals")
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Default Focus Duration
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Default Focus Duration",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "${defaultFocusDuration.toInt()} mins",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = defaultFocusDuration,
                            onValueChange = {
                                defaultFocusDuration = it
                                settingsManager.defaultFocusDuration = it
                            },
                            valueRange = 10f..60f,
                            steps = 10,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    // Daily Focus Goal
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Daily Focus Goal",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "${String.format("%.1f", dailyGoalHours)} hours",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = dailyGoalHours,
                            onValueChange = {
                                dailyGoalHours = it
                                settingsManager.dailyGoalHours = it
                            },
                            valueRange = 1f..10f,
                            steps = 17,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }

            // Section: Notifications & Reminders
            SettingsSectionHeader(title = "Reminders & Notifications")
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    SettingsSwitchRow(
                        title = "Daily Study Reminder",
                        subtitle = "Notify me at $reminderTimeFormatted every day",
                        checked = dailyReminderEnabled,
                        onCheckedChange = { newValue ->
                            dailyReminderEnabled = newValue
                            settingsManager.dailyReminderEnabled = newValue
                            if (newValue) {
                                NotificationHelper.scheduleDailyReminder(context, reminderHour, reminderMinute)
                            } else {
                                NotificationHelper.cancelDailyReminder(context)
                            }
                        },
                        icon = Icons.Default.Notifications
                    )

                    if (dailyReminderEnabled) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showTimePickerDialog = true }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Reminder Time",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = reminderTimeFormatted,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    SettingsSwitchRow(
                        title = "Session Complete Alert",
                        subtitle = "Notify when focus session is saved",
                        checked = sessionNotificationEnabled,
                        onCheckedChange = { newValue ->
                            sessionNotificationEnabled = newValue
                            settingsManager.sessionNotificationEnabled = newValue
                        },
                        icon = Icons.Default.CheckCircle
                    )
                }
            }

            // Section: Appearance & Behavior
            SettingsSectionHeader(title = "Appearance & Behavior")
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showThemeDialog = true }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = "Theme / Appearance",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = themeLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = themeLabel,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    SettingsSwitchRow(
                        title = "Reduce Motion",
                        subtitle = "Minimize animations across screens",
                        checked = reduceMotionEnabled,
                        onCheckedChange = { newValue ->
                            reduceMotionEnabled = newValue
                            settingsManager.reduceMotionEnabled = newValue
                        },
                        icon = Icons.Default.Animation
                    )
                }
            }

            // Section: Data & Backup
            SettingsSectionHeader(title = "Data & Backup")
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Export Full JSON Backup
                    Button(
                        onClick = onBackupData,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(imageVector = Icons.Default.Backup, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Backup Full App Data (JSON)", fontWeight = FontWeight.Bold)
                    }

                    // Restore Full JSON Backup
                    OutlinedButton(
                        onClick = { showRestoreConfirmDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(imageVector = Icons.Default.Restore, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Restore App Data from Backup", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }

                    Text(
                        text = lastBackupFormatted,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp)
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    // Export CSV Sessions
                    OutlinedButton(
                        onClick = {
                            onExportData { message ->
                                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Icon(imageVector = Icons.Default.Download, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Export Session Data (CSV)")
                    }

                    // Clear All Data
                    Button(
                        onClick = { showClearDataDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Clear All Data")
                    }
                }
            }

            // App Version Info
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Productivity Autopilot v1.0 • Offline Local Storage",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showThemeDialog) {
        val themePreviews = listOf(
            ThemePreviewItem(AppTheme.SYSTEM_DEFAULT, "System Default", Color(0xFF17191D), Color(0xFF22262C), Color(0xFF00E5FF)),
            ThemePreviewItem(AppTheme.MIDNIGHT, "Midnight", MidnightBackground, MidnightSurface, MidnightPrimary),
            ThemePreviewItem(AppTheme.GRAPHITE, "Graphite", GraphiteBackground, GraphiteSurface, GraphitePrimary),
            ThemePreviewItem(AppTheme.NORD, "Nord", NordBackground, NordSurface, NordPrimary),
            ThemePreviewItem(AppTheme.DUSK, "Dusk", DuskBackground, DuskSurface, DuskPrimary),
            ThemePreviewItem(AppTheme.EMBER, "Ember", EmberBackground, EmberSurface, EmberPrimary),
            ThemePreviewItem(AppTheme.SAGE, "Sage", SageBackground, SageSurface, SagePrimary),
            ThemePreviewItem(AppTheme.OCEAN, "Ocean", OceanBackground, OceanSurface, OceanPrimary),
            ThemePreviewItem(AppTheme.FOREST, "Forest", ForestBackground, ForestSurface, ForestPrimary),
            ThemePreviewItem(AppTheme.SAND, "Sand", SandBackground, SandSurface, SandPrimary),
            ThemePreviewItem(AppTheme.LIGHT, "Light", LightBackground, LightSurface, LightPrimary)
        )

        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = "Select Theme",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    themePreviews.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { item ->
                                val isSelected = currentTheme == item.theme
                                Card(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            settingsManager.appTheme = item.theme
                                            onThemeChanged(item.theme)
                                            showThemeDialog = false
                                        },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = item.surface),
                                    border = BorderStroke(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) item.primary else MaterialTheme.colorScheme.outline
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = item.name,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (item.bg == LightBackground || item.bg == SandBackground) Color(0xFF0F172A) else Color.White
                                            )
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = "Selected",
                                                    tint = item.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(16.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                        ) {
                                            Box(modifier = Modifier.weight(1f).fillMaxHeight().background(item.bg))
                                            Box(modifier = Modifier.weight(1f).fillMaxHeight().background(item.surface))
                                            Box(modifier = Modifier.weight(1f).fillMaxHeight().background(item.primary))
                                        }
                                    }
                                }
                            }
                            if (rowItems.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    if (showRestoreConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreConfirmDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text("Restore Backup?", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
            },
            text = {
                Text(
                    "This will replace your current tasks, sessions, habits, sleep records, and settings with the selected backup file. This action cannot be undone.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRestoreConfirmDialog = false
                        onRestoreData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Select Backup File", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreConfirmDialog = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    if (showTimePickerDialog) {
        val presetTimes = listOf(
            Pair(7, 0) to "7:00 AM",
            Pair(8, 0) to "8:00 AM",
            Pair(9, 0) to "9:00 AM",
            Pair(18, 0) to "6:00 PM",
            Pair(20, 0) to "8:00 PM",
            Pair(21, 0) to "9:00 PM"
        )

        AlertDialog(
            onDismissRequest = { showTimePickerDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = "Select Reminder Time",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    presetTimes.forEach { (timePair, label) ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    reminderHour = timePair.first
                                    reminderMinute = timePair.second
                                    settingsManager.reminderHour = timePair.first
                                    settingsManager.reminderMinute = timePair.second
                                    if (dailyReminderEnabled) {
                                        NotificationHelper.cancelDailyReminder(context)
                                        NotificationHelper.scheduleDailyReminder(context, timePair.first, timePair.second)
                                    }
                                    showTimePickerDialog = false
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = if (reminderHour == timePair.first && reminderMinute == timePair.second)
                                MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = label,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (reminderHour == timePair.first && reminderMinute == timePair.second)
                                    MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showTimePickerDialog = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    if (showClearDataDialog) {
        AlertDialog(
            onDismissRequest = { showClearDataDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = "Clear all data?",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            },
            text = {
                Text(
                    text = "This will permanently delete all tasks and focus session data. This action cannot be undone.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearDataDialog = false
                        onClearData {
                            Toast.makeText(context, "All productivity data cleared.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Clear Data", color = MaterialTheme.colorScheme.onError)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDataDialog = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

fun formatTimeStr(hour: Int, minute: Int): String {
    val h = if (hour % 12 == 0) 12 else hour % 12
    val amPm = if (hour >= 12) "PM" else "AM"
    val mStr = String.format("%02d", minute)
    return "$h:$mStr $amPm"
}

@Composable
fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp)
    )
}

@Composable
fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}
