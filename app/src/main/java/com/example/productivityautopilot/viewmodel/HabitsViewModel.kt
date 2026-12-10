package com.example.productivityautopilot.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.productivityautopilot.data.database.*
import com.example.productivityautopilot.repository.HabitRepository
import com.example.productivityautopilot.repository.SleepRecordRepository
import com.example.productivityautopilot.util.WeeklyDateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate

class HabitsViewModel(application: Application) : AndroidViewModel(application) {
    private val habitRepository: HabitRepository
    private val sleepRecordRepository: SleepRecordRepository

    val currentWeekDates: List<LocalDate> = WeeklyDateUtils.getCurrentWeekDates()
    val dateStrings: List<String> = currentWeekDates.map { it.toString() }

    val habits: StateFlow<List<HabitEntity>>
    val habitCompletions: StateFlow<Map<Pair<String, String>, Boolean>>
    val weeklySleepRecords: StateFlow<Map<String, SleepRecordEntity>>

    init {
        val db = ProductivityDatabase.getDatabase(application)
        habitRepository = HabitRepository(db.habitDao())
        sleepRecordRepository = SleepRecordRepository(db.sleepRecordDao())

        habits = habitRepository.allHabits.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        habitCompletions = habitRepository.getCompletionsForDates(dateStrings).map { completions ->
            completions.associate { Pair(it.habitId, it.date) to it.isCompleted }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

        weeklySleepRecords = sleepRecordRepository.getSleepRecordsForDates(dateStrings).map { records ->
            records.associateBy { it.date }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())
    }

    fun addHabit(name: String) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val habit = HabitEntity(
                id = System.currentTimeMillis().toString(),
                name = trimmed
            )
            habitRepository.insertHabit(habit)
        }
    }

    fun updateHabit(habit: HabitEntity, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val updated = habit.copy(name = trimmed)
            habitRepository.updateHabit(updated)
        }
    }

    fun deleteHabit(habit: HabitEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            habitRepository.deleteHabit(habit)
        }
    }

    fun toggleHabitCompletion(habitId: String, date: String, currentStatus: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            habitRepository.toggleCompletion(habitId, date, !currentStatus)
        }
    }

    fun saveSleepRecord(date: String, durationHours: Float, recoveryRating: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val record = SleepRecordEntity(
                date = date,
                durationHours = durationHours,
                recoveryRating = recoveryRating,
                updatedAt = System.currentTimeMillis()
            )
            sleepRecordRepository.insertSleepRecord(record)

            // Automate "8 Hours of Sleep" habit completion for this date
            val allCurrentHabits = habits.value
            val sleepHabit = allCurrentHabits.find { it.name.equals("8 Hours of Sleep", ignoreCase = true) }
            sleepHabit?.let {
                val autoCompleted = durationHours >= 8.0f
                habitRepository.toggleCompletion(it.id, date, autoCompleted)
            }
        }
    }
}
