package com.example.productivityautopilot.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sleep_records")
data class SleepRecordEntity(
    @PrimaryKey
    val date: String, // "yyyy-MM-dd"
    val durationHours: Float,
    val recoveryRating: Int, // 0 to 10
    val updatedAt: Long = System.currentTimeMillis()
)
