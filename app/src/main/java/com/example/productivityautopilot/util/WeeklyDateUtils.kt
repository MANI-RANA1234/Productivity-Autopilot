package com.example.productivityautopilot.util

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

object WeeklyDateUtils {
    
    /**
     * Returns the start (Sunday 00:00:00) and end (following Sunday 00:00:00 exclusive)
     * timestamp in milliseconds for the current Sunday–Saturday week in local timezone.
     */
    fun getCurrentWeekBounds(): Pair<Long, Long> {
        val zone = ZoneId.systemDefault()
        val now = LocalDate.now()
        val sunday = now.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
        val startOfSunday = sunday.atStartOfDay(zone).toInstant().toEpochMilli()

        val nextSunday = sunday.plusDays(7)
        val endOfSaturdayExclusive = nextSunday.atStartOfDay(zone).toInstant().toEpochMilli()

        return Pair(startOfSunday, endOfSaturdayExclusive)
    }

    /**
     * Returns the 7 LocalDates representing Sunday through Saturday for the current week.
     */
    fun getCurrentWeekDates(): List<LocalDate> {
        val now = LocalDate.now()
        val sunday = now.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
        return (0..6).map { sunday.plusDays(it.toLong()) }
    }

    /**
     * Formats the current Sunday–Saturday week date range string (e.g. "Oct 20 – Oct 26, 2024").
     */
    fun formatDateRange(): String {
        val dates = getCurrentWeekDates()
        val startStr = dates.first().format(DateTimeFormatter.ofPattern("MMM d"))
        val endStr = dates.last().format(DateTimeFormatter.ofPattern("MMM d, yyyy"))
        return "$startStr – $endStr"
    }
}
