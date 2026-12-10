package com.example.productivityautopilot.data.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SleepRecordDao {
    @Query("SELECT * FROM sleep_records WHERE date = :date")
    suspend fun getSleepRecordForDate(date: String): SleepRecordEntity?

    @Query("SELECT * FROM sleep_records WHERE date IN (:dates)")
    fun getSleepRecordsForDatesFlow(dates: List<String>): Flow<List<SleepRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSleepRecord(record: SleepRecordEntity)
}
