package com.example.productivityautopilot.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.productivityautopilot.data.database.HabitEntity
import com.example.productivityautopilot.data.database.SleepRecordEntity
import com.example.productivityautopilot.util.WeeklyDateUtils
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitsScreen(
    habits: List<HabitEntity>,
    habitCompletions: Map<Pair<String, String>, Boolean>,
    weeklySleepRecords: Map<String, SleepRecordEntity>,
    onToggleHabitCompletion: (habitId: String, date: String, currentStatus: Boolean) -> Unit,
    onAddHabit: (name: String) -> Unit,
    onUpdateHabit: (habit: HabitEntity, newName: String) -> Unit,
    onDeleteHabit: (habit: HabitEntity) -> Unit,
    onEditSleepClick: () -> Unit
) {
    val scrollState = rememberScrollState()
    val gridScrollState = rememberScrollState()

    val currentWeekDates = remember { WeeklyDateUtils.getCurrentWeekDates() }
    val today = remember { LocalDate.now() }

    var selectedDayForSleepDetail by remember { mutableStateOf(today) }
    var showAddHabitDialog by remember { mutableStateOf(false) }
    var habitToEdit by remember { mutableStateOf<HabitEntity?>(null) }
    var habitToDelete by remember { mutableStateOf<HabitEntity?>(null) }

    val dateRangeText = remember { WeeklyDateUtils.formatDateRange() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Sleep & Habits",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = dateRangeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showAddHabitDialog = true }) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "Add Habit", tint = MaterialTheme.colorScheme.primary)
                    }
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
            // SECTION 1: WEEKLY HABIT TRACKER GRID
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "WEEKLY HABIT TRACKER",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(onClick = { showAddHabitDialog = true }) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Habit")
                        }
                    }

                    if (habits.isEmpty()) {
                        Text(
                            text = "No habits tracked yet. Tap 'Add Habit' to start!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        // Horizontally scrollable Habit Grid Table
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(gridScrollState)
                        ) {
                            // Table Header Row: Habit Name | Sun | Mon | Tue | Wed | Thu | Fri | Sat
                            Row(
                                modifier = Modifier.padding(bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Habit",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(140.dp)
                                )

                                currentWeekDates.forEach { date ->
                                    val isToday = date == today
                                    val dayName = date.format(DateTimeFormatter.ofPattern("EEE"))

                                    Box(
                                        modifier = Modifier
                                            .width(44.dp)
                                            .padding(horizontal = 2.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(
                                                if (isToday) MaterialTheme.colorScheme.primaryContainer
                                                else MaterialTheme.colorScheme.surfaceVariant
                                            )
                                            .padding(vertical = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = dayName,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                            // Habit Rows
                            habits.forEach { habit ->
                                Row(
                                    modifier = Modifier
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Habit Title & Menu
                                    Row(
                                        modifier = Modifier
                                            .width(140.dp)
                                            .clickable { habitToEdit = habit }
                                            .padding(end = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = habit.name,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = Icons.Default.MoreVert,
                                            contentDescription = "Manage habit",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    // 7 Day Checkbox Cells
                                    currentWeekDates.forEach { date ->
                                        val dateStr = date.toString()
                                        val isCompleted = habitCompletions[Pair(habit.id, dateStr)] == true
                                        val isToday = date == today

                                        Box(
                                            modifier = Modifier
                                                .width(44.dp)
                                                .padding(horizontal = 2.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Surface(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .clickable {
                                                        onToggleHabitCompletion(habit.id, dateStr, isCompleted)
                                                    },
                                                shape = CircleShape,
                                                color = if (isCompleted) MaterialTheme.colorScheme.primary
                                                else if (isToday) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                                else MaterialTheme.colorScheme.surfaceVariant,
                                                border = if (isCompleted) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    if (isCompleted) {
                                                        Icon(
                                                            imageVector = Icons.Default.Check,
                                                            contentDescription = "Completed",
                                                            tint = MaterialTheme.colorScheme.onPrimary,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                if (habit != habits.last()) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                                }
                            }
                        }
                    }
                }
            }

            // SECTION 2: WEEKLY SLEEP OVERVIEW GRAPH (CUSTOM LINE CHART)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bedtime,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "WEEKLY SLEEP OVERVIEW",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        IconButton(onClick = onEditSleepClick, modifier = Modifier.size(24.dp)) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit sleep",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Custom Weekly Sleep Duration Line Chart
                    WeeklySleepLineChart(
                        currentWeekDates = currentWeekDates,
                        weeklySleepRecords = weeklySleepRecords,
                        today = today,
                        selectedDay = selectedDayForSleepDetail,
                        onDaySelected = { date -> selectedDayForSleepDetail = date }
                    )

                    // Selected Day Detail Card
                    val selectedDateStr = selectedDayForSleepDetail.toString()
                    val selectedRecord = weeklySleepRecords[selectedDateStr]
                    val dayFormatted = selectedDayForSleepDetail.format(DateTimeFormatter.ofPattern("EEEE, MMM d"))

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = dayFormatted,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            if (selectedRecord != null) {
                                val recText = when (selectedRecord.recoveryRating) {
                                    in 0..3 -> "Exhausted"
                                    in 4..6 -> "Moderate"
                                    in 7..8 -> "Well Rested"
                                    else -> "Fully Recovered"
                                }
                                Text(
                                    text = "Sleep: ${String.format(Locale.getDefault(), "%.1f", selectedRecord.durationHours)} hours • Recovery: ${selectedRecord.recoveryRating}/10 ($recText)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            } else {
                                Text(
                                    text = "No sleep record entered for this date.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Add Habit Dialog
    if (showAddHabitDialog) {
        var newHabitName by remember { mutableStateOf("") }
        var isNameError by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAddHabitDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = "Add New Habit",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            },
            text = {
                OutlinedTextField(
                    value = newHabitName,
                    onValueChange = {
                        newHabitName = it
                        if (it.trim().isNotBlank()) isNameError = false
                    },
                    label = { Text("Habit Name (e.g. Cold Shower)") },
                    singleLine = true,
                    isError = isNameError,
                    supportingText = {
                        if (isNameError) {
                            Text("Habit name is required.", color = MaterialTheme.colorScheme.error)
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newHabitName.trim().isBlank()) {
                            isNameError = true
                        } else {
                            onAddHabit(newHabitName.trim())
                            showAddHabitDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Add Habit", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddHabitDialog = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    // Manage/Rename/Delete Habit Dialog
    if (habitToEdit != null) {
        val targetHabit = habitToEdit!!
        var editName by remember { mutableStateOf(targetHabit.name) }

        AlertDialog(
            onDismissRequest = { habitToEdit = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = "Manage Habit",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Habit Name") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        )
                    )

                    Button(
                        onClick = {
                            habitToDelete = targetHabit
                            habitToEdit = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Delete Habit")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editName.trim().isNotBlank()) {
                            onUpdateHabit(targetHabit, editName.trim())
                            habitToEdit = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Save Changes")
                }
            },
            dismissButton = {
                TextButton(onClick = { habitToEdit = null }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    // Delete Habit Confirmation Dialog
    if (habitToDelete != null) {
        AlertDialog(
            onDismissRequest = { habitToDelete = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text("Delete Habit?", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
            },
            text = {
                Text(
                    "This will permanently delete this habit and all its completion records.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = habitToDelete
                        habitToDelete = null
                        target?.let { onDeleteHabit(it) }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { habitToDelete = null }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
fun WeeklySleepLineChart(
    currentWeekDates: List<LocalDate>,
    weeklySleepRecords: Map<String, SleepRecordEntity>,
    today: LocalDate,
    selectedDay: LocalDate,
    onDaySelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val surfaceVariantColor = MaterialTheme.colorScheme.surfaceVariant
    val outlineColor = MaterialTheme.colorScheme.outline
    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant
    val onBackgroundColor = MaterialTheme.colorScheme.onBackground

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(180.dp)
            .pointerInput(currentWeekDates) {
                detectTapGestures { offset ->
                    val width = size.width
                    val padding = 24.dp.toPx()
                    val spacing = (width - 2 * padding) / 6f
                    val index = ((offset.x - padding + spacing / 2f) / spacing)
                        .toInt()
                        .coerceIn(0, 6)
                    onDaySelected(currentWeekDates[index])
                }
            }
    ) {
        val width = size.width
        val height = size.height

        val padding = 24.dp.toPx()
        val topPadding = 28.dp.toPx()
        val bottomPadding = 32.dp.toPx()
        val chartHeight = height - topPadding - bottomPadding
        val spacing = (width - 2 * padding) / 6f

        // 1. Draw 8.0h Target Line (Dashed)
        val targetY = topPadding + chartHeight * (1f - (8.0f / 12.0f))
        val dashPathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)

        drawLine(
            color = outlineColor.copy(alpha = 0.6f),
            start = Offset(padding, targetY),
            end = Offset(width - padding, targetY),
            strokeWidth = 1.5.dp.toPx(),
            pathEffect = dashPathEffect
        )

        // Draw "8.0h Target" Label on top-right of dashed line
        val targetTextLayout = textMeasurer.measure(
            text = "8.0h Target",
            style = TextStyle(
                color = onSurfaceVariantColor.copy(alpha = 0.8f),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            )
        )
        drawText(
            textLayoutResult = targetTextLayout,
            topLeft = Offset(width - padding - targetTextLayout.size.width, targetY - targetTextLayout.size.height - 2.dp.toPx())
        )

        // Calculate (x, y) coordinates for all 7 days
        val points = currentWeekDates.mapIndexed { index, date ->
            val dateStr = date.toString()
            val record = weeklySleepRecords[dateStr]
            val duration = record?.durationHours
            val x = padding + index * spacing
            val y = duration?.let {
                topPadding + chartHeight * (1f - (it.coerceIn(0f, 12f) / 12f))
            }
            Triple(x, y, duration)
        }

        // 2. Connect Contiguous Recorded Days with Smooth Lines & Gradient Fill
        var i = 0
        while (i < points.size) {
            if (points[i].second != null) {
                val startSegment = i
                while (i < points.size && points[i].second != null) {
                    i++
                }
                val endSegment = i - 1

                if (endSegment > startSegment) {
                    val linePath = Path()
                    val fillPath = Path()

                    val startX = points[startSegment].first
                    val startY = points[startSegment].second!!

                    linePath.moveTo(startX, startY)
                    fillPath.moveTo(startX, topPadding + chartHeight)
                    fillPath.lineTo(startX, startY)

                    for (j in (startSegment + 1)..endSegment) {
                        val prevX = points[j - 1].first
                        val prevY = points[j - 1].second!!
                        val currX = points[j].first
                        val currY = points[j].second!!

                        val controlX1 = prevX + (currX - prevX) / 2f
                        val controlY1 = prevY
                        val controlX2 = prevX + (currX - prevX) / 2f
                        val controlY2 = currY

                        linePath.cubicTo(controlX1, controlY1, controlX2, controlY2, currX, currY)
                        fillPath.cubicTo(controlX1, controlY1, controlX2, controlY2, currX, currY)
                    }

                    val lastX = points[endSegment].first
                    fillPath.lineTo(lastX, topPadding + chartHeight)
                    fillPath.close()

                    // Draw Gradient Area under segment
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(primaryColor.copy(alpha = 0.25f), primaryColor.copy(alpha = 0.02f)),
                            startY = topPadding,
                            endY = topPadding + chartHeight
                        )
                    )

                    // Draw Line
                    drawPath(
                        path = linePath,
                        color = primaryColor,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            } else {
                i++
            }
        }

        // 3. Draw Data Points, Top Labels, and Bottom Day Labels
        currentWeekDates.forEachIndexed { index, date ->
            val (x, y, duration) = points[index]
            val isToday = date == today
            val isSelected = date == selectedDay
            val dayLabel = date.format(DateTimeFormatter.ofPattern("EEE"))

            if (y != null && duration != null) {
                // Recorded Day
                val radius = if (isSelected) 7.dp.toPx() else 5.dp.toPx()

                // Glow ring if selected
                if (isSelected) {
                    drawCircle(
                        color = primaryColor.copy(alpha = 0.3f),
                        radius = 12.dp.toPx(),
                        center = Offset(x, y)
                    )
                }

                // Solid Point
                drawCircle(
                    color = if (isSelected || isToday) primaryColor else secondaryColor,
                    radius = radius,
                    center = Offset(x, y)
                )
                drawCircle(
                    color = surfaceVariantColor,
                    radius = 2.5.dp.toPx(),
                    center = Offset(x, y)
                )

                // Top Duration Label (e.g. "7.5h")
                val durationText = "${String.format(Locale.getDefault(), "%.1f", duration)}h"
                val textLayout = textMeasurer.measure(
                    text = durationText,
                    style = TextStyle(
                        color = if (isSelected) primaryColor else onBackgroundColor,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.SemiBold
                    )
                )
                drawText(
                    textLayoutResult = textLayout,
                    topLeft = Offset(x - textLayout.size.width / 2f, y - textLayout.size.height - 4.dp.toPx())
                )
            } else {
                // Missing Day (Gap)
                val missingY = topPadding + chartHeight * 0.85f
                drawCircle(
                    color = outlineColor.copy(alpha = 0.4f),
                    radius = 3.dp.toPx(),
                    center = Offset(x, missingY),
                    style = Stroke(width = 1.dp.toPx())
                )

                val noDataTextLayout = textMeasurer.measure(
                    text = "No Data",
                    style = TextStyle(
                        color = onSurfaceVariantColor.copy(alpha = 0.5f),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Normal
                    )
                )
                drawText(
                    textLayoutResult = noDataTextLayout,
                    topLeft = Offset(x - noDataTextLayout.size.width / 2f, missingY - noDataTextLayout.size.height - 2.dp.toPx())
                )
            }

            // Bottom X-Axis Day Label (Sun, Mon, Tue...)
            val dayTextLayout = textMeasurer.measure(
                text = dayLabel,
                style = TextStyle(
                    color = if (isSelected || isToday) primaryColor else onSurfaceVariantColor,
                    fontSize = 12.sp,
                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal
                )
            )
            drawText(
                textLayoutResult = dayTextLayout,
                topLeft = Offset(x - dayTextLayout.size.width / 2f, topPadding + chartHeight + 8.dp.toPx())
            )
        }
    }
}
