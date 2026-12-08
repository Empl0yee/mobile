package com.example.dorm

import com.example.dorm.data.server.dormZone
import com.example.dorm.data.server.utcDaysForLocalDay
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

class ServerTimeTest {
    @Test fun winterDay() {
        val day = LocalDate.of(2026, 12, 10)
        assertEquals(listOf(day.minusDays(1), day), utcDaysForLocalDay(day))
        assertEquals(13, Instant.parse("2026-12-10T12:00:00Z").atZone(dormZone).hour)
    }
    @Test fun summerDay() {
        val day = LocalDate.of(2026, 7, 10)
        assertEquals(listOf(day.minusDays(1), day), utcDaysForLocalDay(day))
        assertEquals(14, Instant.parse("2026-07-10T12:00:00Z").atZone(dormZone).hour)
    }
    @Test fun daylightSavingBoundaries() {
        val spring = LocalDate.of(2026, 3, 29)
        val autumn = LocalDate.of(2026, 10, 25)
        assertEquals(23L, Duration.between(spring.atStartOfDay(dormZone), spring.plusDays(1).atStartOfDay(dormZone)).toHours())
        assertEquals(25L, Duration.between(autumn.atStartOfDay(dormZone), autumn.plusDays(1).atStartOfDay(dormZone)).toHours())
        assertEquals(listOf(spring.minusDays(1), spring), utcDaysForLocalDay(spring))
        assertEquals(listOf(autumn.minusDays(1), autumn), utcDaysForLocalDay(autumn))
    }
}
