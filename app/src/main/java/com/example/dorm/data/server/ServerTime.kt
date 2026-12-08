package com.example.dorm.data.server

import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

val dormZone: ZoneId = ZoneId.of("Europe/Warsaw")

fun utcDaysForLocalDay(day: LocalDate): List<LocalDate> {
    val first = day.atStartOfDay(dormZone).toInstant().atZone(ZoneOffset.UTC).toLocalDate()
    val last = day.plusDays(1).atStartOfDay(dormZone).toInstant().minusNanos(1).atZone(ZoneOffset.UTC).toLocalDate()
    return generateSequence(first) { it.plusDays(1) }.takeWhile { !it.isAfter(last) }.toList()
}

fun serverTimeLabel(start: java.time.Instant, end: java.time.Instant): String {
    val a = start.atZone(dormZone)
    val b = end.atZone(dormZone)
    val f = java.time.format.DateTimeFormatter.ofPattern("HH:mm")
    val date = java.time.format.DateTimeFormatter.ofPattern("dd.MM")
    return "${a.format(f)} – ${b.format(f)}" +
        if (a.toLocalDate() != b.toLocalDate()) " (${b.format(date)})" else ""
}
