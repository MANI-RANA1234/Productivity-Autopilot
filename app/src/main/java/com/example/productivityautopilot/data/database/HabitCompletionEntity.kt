package com.example.productivityautopilot.data.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "habit_completions",
    indices = [Index(value = ["habitId", "date"], unique = true)]
)
data class HabitCompletionEntity(
    @PrimaryKey
    val id: String,
    val habitId: String,
    val date: String, // "yyyy-MM-dd"
    val isCompleted: Boolean,
    val completedAt: Long = System.currentTimeMillis()
)
