package com.example.dorm.data.booking

import java.time.*
import java.time.temporal.TemporalAdjusters
import java.util.Locale

data class Booking(
    val dorm: String,
    val room: String,
    val laundry: Int,
    val date: LocalDate,
    val hour: Int
) {
    val key: String get() = "$dorm|$room|$laundry|$date|$hour"
    val start: LocalDateTime get() = date.atTime(hour, 0)
    val end: LocalDateTime get() = start.plusHours(2)
    val timeLabel: String get() = String.format(
        Locale.ROOT,
        "%02d:00 – %02d:00",
        hour,
        hour + 2
    )

    fun belongsTo(d: String, r: String) = dorm == d && room == LaundryRules.normalizeRoom(r)

    companion object {
        fun decode(value: String): Booking? = runCatching {
            val p = value.split('|')
            require(p.size == 5)
            Booking(
                p[0],
                p[1],
                p[2].toInt(),
                LocalDate.parse(p[3]),
                p[4].toInt()
            ).also {
                require(LaundryRules.valid(it))
            }
        }.getOrNull()
    }
}

enum class BookingResult {
    OK,
    INVALID,
    PAST,
    OUTSIDE_MONTH,
    TAKEN,
    LIMIT,
    OVERLAP,
    NOT_FOUND,
    STORAGE_ERROR,
    NETWORK_ERROR,
    PENDING_SYNC
}

object LaundryRules {
    val zone: ZoneId = ZoneId.of("Europe/Warsaw")
    const val WEEK_LIMIT = 3
    val hours = (8..20 step 2).toList()

    fun laundries(dorm: String): List<Int> = when (dorm) {
        "1" -> listOf(1)
        "6" -> (1..7).toList()
        "8" -> (1..10).toList()
        else -> emptyList()
    }

    fun now(): LocalDateTime = LocalDateTime.now(zone)

    fun monthEnd(today: LocalDate): LocalDate = YearMonth.from(today).atEndOfMonth()

    fun inBookingMonth(date: LocalDate, today: LocalDate): Boolean = YearMonth.from(date) == YearMonth.from(today)

    fun normalizeRoom(room: String) = room.trim().uppercase(Locale.ROOT)

    fun monday(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    fun valid(b: Booking): Boolean = b.room.matches(Regex("[0-9]{1,4}[A-Z]?")) && b.laundry in laundries(b.dorm) && b.hour in hours

    fun weeklyCount(
        all: Collection<Booking>,
        dorm: String,
        room: String,
        date: LocalDate
    ): Int = all.count {
        it.belongsTo(dorm, room) && monday(it.date) == monday(date)
    }

    fun check(
        all: Collection<Booking>,
        b: Booking,
        now: LocalDateTime
    ): BookingResult = when {
        !valid(b) -> BookingResult.INVALID
        !b.start.isAfter(now) -> BookingResult.PAST
        !inBookingMonth(b.date, now.toLocalDate()) -> BookingResult.OUTSIDE_MONTH
        all.any {
            it.dorm == b.dorm && it.laundry == b.laundry && it.date == b.date && it.hour == b.hour
        } -> BookingResult.TAKEN
        all.any {
            it.belongsTo(b.dorm, b.room) && it.date == b.date && it.hour == b.hour
        } -> BookingResult.OVERLAP
        weeklyCount(all, b.dorm, b.room, b.date) >= WEEK_LIMIT -> BookingResult.LIMIT
        else -> BookingResult.OK
    }
}

// Keep individual two-hour slots in storage; merge only for display.
data class BookingGroup(val slots: List<Booking>) {
    val first get() = slots.first()
    val dorm get() = first.dorm
    val laundry get() = first.laundry
    val date get() = first.date
    val start get() = first.start
    val end get() = slots.last().end
    val timeLabel get() = String.format(
        Locale.ROOT,
        "%02d:00 – %02d:00",
        first.hour,
        slots.last().hour + 2
    )
}

fun groupBookings(bookings: Collection<Booking>): List<BookingGroup> = bookings
    .groupBy {
        Triple(it.dorm to it.room, it.laundry, it.date)
    }
    .values.flatMap { entries ->
        val groups = mutableListOf<MutableList<Booking>>()
        entries.distinct().sortedBy { it.hour }.forEach { b ->
            val last = groups.lastOrNull()
            if (last != null && last.last().end == b.start) last.add(b)
            else groups.add(mutableListOf(b))
        }
        groups.map { BookingGroup(it.toList()) }
    }.sortedBy { it.start }

fun LaundryRules.checkBatch(
    all: Collection<Booking>,
    candidates: List<Booking>,
    now: LocalDateTime
): BookingResult {
    if (candidates.isEmpty() || candidates.size > WEEK_LIMIT || candidates.distinct().size != candidates.size) return BookingResult.INVALID
    val working = all.toMutableList()
    for (b in candidates) {
        val result = check(working, b, now)
        if (result != BookingResult.OK) return result
        working.add(b)
    }
    return BookingResult.OK
}

fun LaundryRules.checkCancellation(
    all: Collection<Booking>,
    candidates: List<Booking>,
    now: LocalDateTime
): BookingResult = when {
    candidates.isEmpty() || candidates.distinct().size != candidates.size -> BookingResult.INVALID
    candidates.any { it !in all } -> BookingResult.NOT_FOUND
    candidates.any { !it.start.isAfter(now) } -> BookingResult.PAST
    else -> BookingResult.OK
}
