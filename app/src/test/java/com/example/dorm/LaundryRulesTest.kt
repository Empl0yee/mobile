package com.example.dorm

import com.example.dorm.data.booking.*
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class LaundryRulesTest {
    private val date = LocalDate.of(2026, 12, 7)
    private val now = date.atStartOfDay()

    private fun b(
        dorm: String = "6",
        room: String = "603",
        floor: Int = 1,
        day: LocalDate = date,
        hour: Int = 8
    ) = Booking(dorm, room, floor, day, hour)

    @Test
    fun layout() {
        assertEquals(listOf(1), LaundryRules.laundries("1"))
        assertEquals((1..7).toList(), LaundryRules.laundries("6"))
        assertEquals((1..10).toList(), LaundryRules.laundries("8"))
        assertEquals(listOf(8, 10, 12, 14, 16, 18, 20), LaundryRules.hours)
        assertEquals(
            BookingResult.INVALID,
            LaundryRules.check(emptyList(), b(floor=0), now)
        )
        assertEquals(
            BookingResult.INVALID,
            LaundryRules.check(emptyList(), b(dorm="1", floor=2), now)
        )
    }

    @Test
    fun limitAndIsolation() {
        val all = listOf(b(), b(hour=10, floor=2), b(hour=12, floor=3))
        assertEquals(BookingResult.LIMIT, LaundryRules.check(all, b(hour=14), now))
        assertEquals(
            BookingResult.OK,
            LaundryRules.check(all, b(day=date.plusWeeks(1)), now)
        )
        assertEquals(BookingResult.OK, LaundryRules.check(all, b(dorm="8"), now))
        assertEquals(
            BookingResult.OK,
            LaundryRules.check(all, b(room="604", hour=14), now)
        )
        assertEquals(
            BookingResult.OK,
            LaundryRules.check(all.dropLast(1), b(hour=14), now)
        )
        assertEquals(3, LaundryRules.weeklyCount(all, "6", "603", date.plusDays(6)))
        assertEquals(0, LaundryRules.weeklyCount(all, "6", "603", date.plusDays(7)))
    }

    @Test
    fun conflictsAndPast() {
        assertEquals(
            BookingResult.TAKEN,
            LaundryRules.check(listOf(b()), b(room="604"), now)
        )
        assertEquals(
            BookingResult.OVERLAP,
            LaundryRules.check(listOf(b()), b(floor=2), now)
        )
        assertEquals(
            BookingResult.PAST,
            LaundryRules.check(emptyList(), b(day=date.minusDays(1)), now)
        )
        assertEquals(
            BookingResult.PAST,
            LaundryRules.check(emptyList(), b(), date.atTime(8, 0))
        )
    }

    @Test
    fun encoding() {
        assertEquals(b(), Booking.decode(b().key))
        assertNull(Booking.decode("not a reservation"))
        assertNull(Booking.decode(b(floor=0).key))
        assertTrue(b(room="214A").belongsTo("6", "214a"))
    }

    @Test
    fun batchGroupingAndCancellation() {
        val slots = listOf(b(hour=12), b(hour=14), b(hour=16))
        assertEquals(BookingResult.OK, LaundryRules.checkBatch(emptyList(), slots, now))
        assertEquals("12:00 – 16:00", groupBookings(slots.take(2)).single().timeLabel)
        assertEquals(2, groupBookings(listOf(b(hour=12), b(hour=14, floor=2))).size)
        assertEquals(2, groupBookings(listOf(b(hour=12), b(hour=16))).size)
        assertEquals(
            BookingResult.LIMIT,
            LaundryRules.checkBatch(slots, listOf(b(hour=18)), now)
        )
        assertEquals(
            BookingResult.OVERLAP,
            LaundryRules.checkBatch(emptyList(), listOf(b(), b(floor=2)), now)
        )
        assertEquals(
            BookingResult.OK,
            LaundryRules.checkCancellation(slots, slots.take(2), now)
        )
        val remaining = slots - slots.take(2).toSet()
        assertEquals(1, LaundryRules.weeklyCount(remaining, "6", "603", date))
        assertEquals(
            BookingResult.OK,
            LaundryRules.checkBatch(remaining, slots.take(2), now)
        )
    }

    @Test
    fun monthBoundaryAndElapsedSlots() {
        val end = LocalDate.of(2026, 12, 31)
        val next = end.plusDays(1)
        assertEquals(end, LaundryRules.monthEnd(end))
        assertEquals(
            BookingResult.OK,
            LaundryRules.check(emptyList(), b(day=end), end.atStartOfDay())
        )
        assertEquals(
            BookingResult.OUTSIDE_MONTH,
            LaundryRules.check(emptyList(), b(day=next), end.atStartOfDay())
        )
        assertEquals(
            BookingResult.OK,
            LaundryRules.check(emptyList(), b(day=next), next.atStartOfDay())
        )
        assertEquals(
            BookingResult.PAST,
            LaundryRules.check(emptyList(), b(day=end), next.atStartOfDay())
        )
        for (hour in LaundryRules.hours) {
            assertEquals(
                BookingResult.PAST,
                LaundryRules.check(
                    emptyList(),
                    b(day=end, hour=hour),
                    end.atTime(21, 45)
                )
            )
        }
        assertEquals(
            BookingResult.OK,
            LaundryRules.check(
                emptyList(),
                b(day=end, hour=20),
                end.atTime(19, 59)
            )
        )
        assertEquals(
            BookingResult.PAST,
            LaundryRules.check(
                emptyList(),
                b(day=end, hour=20),
                end.atTime(20, 0)
            )
        )
        assertEquals(
            LocalDate.of(2028, 2, 29),
            LaundryRules.monthEnd(LocalDate.of(2028, 2, 1))
        )
        assertEquals(
            BookingResult.OUTSIDE_MONTH,
            LaundryRules.checkBatch(
                emptyList(),
                listOf(b(day=end), b(day=next)),
                end.atStartOfDay()
            )
        )
        val previous = listOf(
            b(day=end, hour=8),
            b(day=end, hour=10),
            b(day=end, hour=12)
        )
        assertEquals(
            BookingResult.LIMIT,
            LaundryRules.check(previous, b(day=next), next.atStartOfDay())
        )
    }
}
