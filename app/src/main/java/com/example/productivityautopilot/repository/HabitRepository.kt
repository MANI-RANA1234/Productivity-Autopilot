package com.example.productivityautopilot.repository

import com.example.productivityautopilot.data.database.HabitCompletionEntity
import com.example.productivityautopilot.data.database.HabitDao
import com.example.productivityautopilot.data.database.HabitEntity
import kotlinx.coroutines.flow.Flow

class HabitRepository(private val habitDao: HabitDao) {
    val allHabits: Flow<List<HabitEntity>> = habitDao.getAllHabitsFlow()

    fun getCompletionsForDates(dates: List<String>): Flow<List<HabitCompletionEntity>> =
        habitDao.getCompletionsForDatesFlow(dates)

    suspend fun insertHabit(habit: HabitEntity) {
        habitDao.insertHabit(habit)
    }

    suspend fun updateHabit(habit: HabitEntity) {
        habitDao.updateHabit(habit)
    }

    suspend fun deleteHabit(habit: HabitEntity) {
        habitDao.deleteCompletionsForHabit(habit.id)
        habitDao.deleteHabit(habit)
    }

    suspend fun toggleCompletion(habitId: String, date: String, isCompleted: Boolean) {
        val id = "${habitId}_$date"
        val completion = HabitCompletionEntity(
            id = id,
            habitId = habitId,
            date = date,
            isCompleted = isCompleted
        )
        habitDao.insertCompletion(completion)
    }
}
