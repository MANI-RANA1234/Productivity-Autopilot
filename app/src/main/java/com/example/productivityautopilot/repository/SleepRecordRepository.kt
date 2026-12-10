package com.example.productivityautopilot.repository

import com.example.productivityautopilot.data.database.SleepRecordDao
import com.example.productivityautopilot.data.database.SleepRecordEntity
import kotlinx.coroutines.flow.Flow

class SleepRecordRepository(private val sleepRecordDao: SleepRecordDao) {
    fun getSleepRecordsForDates(dates: List<String>): Flow<List<SleepRecordEntity>> =
        sleepRecordDao.getSleepRecordsForDatesFlow(dates)

    suspend fun getSleepRecordForDate(date: String): SleepRecordEntity? =
        sleepRecordDao.getSleepRecordForDate(date)

    suspend fun insertSleepRecord(record: SleepRecordEntity) {
        sleepRecordDao.insertSleepRecord(record)
    }
}
