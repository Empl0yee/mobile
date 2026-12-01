package com.example.dorm.domain

import com.example.dorm.data.Booking
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

object BookingRules {
    val TIMES = listOf("00:00", "06:00", "09:00", "12:00", "15:00", "18:00", "21:00")
    const val LEAD_MINUTES = 30
    const val DAYS_AHEAD = 3
    private const val SLOT_MS = 3 * 60 * 60 * 1000L

    fun endTime(start: String): String =
        String.format(Locale.US, "%02d:00", (start.substring(0, 2).toInt() + 3) % 24)

    fun range(start: String) = "$start–${endTime(start)}"

    sealed interface Check {
        object Ok : Check
        object RoomAlreadyBooked : Check
        object SlotTaken : Check
    }

    fun check(existing: Booking?, slotTaken: Boolean): Check = when {
        existing != null -> Check.RoomAlreadyBooked
        slotTaken -> Check.SlotTaken
        else -> Check.Ok
    }

    fun startMillis(date: LocalDate, time: String, zone: ZoneId = ZoneId.systemDefault()): Long =
        date.atTime(LocalTime.parse(time)).atZone(zone).toInstant().toEpochMilli()

    fun slotPassed(date: LocalDate, time: String, now: Long) = startMillis(date, time) <= now

    fun isPast(b: Booking, now: Long) =
        startMillis(LocalDate.parse(b.date), b.time) + SLOT_MS <= now

    fun dayLabel(date: LocalDate, today: LocalDate = LocalDate.now()): String =
        when (ChronoUnit.DAYS.between(today, date)) {
            0L -> "Today"
            1L -> "Tomorrow"
            else -> date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
        }
}