package com.example.dorm

import com.example.dorm.data.server.*
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class ServerBookingRulesTest {
    private val now = Instant.parse("2026-12-08T08:00:00Z")
    private val day = LocalDate.of(2026, 12, 8)
    private fun slot(id: Int, start: String, end: String, machine: Int = 1, booked: Boolean = false, working: Boolean = true) =
        ServerSlot(id, machine, "Machine $machine", "WM-$machine", Instant.parse(start), Instant.parse(end), booked, working)
    private val a = slot(1, "2026-12-08T11:00:00Z", "2026-12-08T13:00:00Z")
    private val b = slot(2, "2026-12-08T13:00:00Z", "2026-12-08T15:00:00Z")
    private val c = slot(3, "2026-12-08T15:00:00Z", "2026-12-08T17:00:00Z")
    private val d = slot(4, "2026-12-08T17:00:00Z", "2026-12-08T19:00:00Z")

    @Test fun contiguousSlotsGroupAndKeepServerIds() {
        val group = groupServerBookings(listOf(c, a, b, b)).single()
        assertEquals(listOf(1, 2, 3), group.slots.map { it.id })
        assertEquals("12:00 – 18:00", group.timeLabel)
    }
    @Test fun differentMachinesAndGapsDoNotMerge() {
        assertEquals(2, groupServerBookings(listOf(a, c)).size)
        assertEquals(2, groupServerBookings(listOf(a, b.copy(machineId = 2))).size)
    }
    @Test fun separateCalendarDaysDoNotMerge() {
        val first = slot(5, "2026-12-08T21:00:00Z", "2026-12-08T23:00:00Z")
        val second = slot(6, "2026-12-08T23:00:00Z", "2026-12-09T01:00:00Z")
        assertEquals(2, groupServerBookings(listOf(first, second)).size)
    }
    @Test fun weeklyLimitCountsSlotsNotGroups() {
        assertEquals(3, weeklySlotCount(listOf(a,b,c), day))
        assertFalse(canSelectSlot(d, listOf(a,b,c), emptyList(), now))
        assertFalse(canSelectSlot(d, listOf(a), listOf(b,c), now))
        assertTrue(canSelectSlot(d, listOf(a,b), emptyList(), now))
    }
    @Test fun cancellationRestoresOneSlotAndPastSlotsStillCount() {
        val past = slot(7, "2026-12-07T09:00:00Z", "2026-12-07T11:00:00Z")
        assertEquals(3, weeklySlotCount(listOf(past,a,b), day))
        assertFalse(canSelectSlot(c, listOf(past,a,b), emptyList(), now))
        assertTrue(canSelectSlot(c, listOf(past,a), emptyList(), now))
    }
    @Test fun weekBoundaryResetsQuotaButSelectionCannotCrossWeeks() {
        val next = slot(8, "2026-12-14T11:00:00Z", "2026-12-14T13:00:00Z")
        assertEquals(LocalDate.of(2026,12,7), weekStart(day))
        assertEquals(0, weeklySlotCount(listOf(a,b,c), next.date))
        assertTrue(canSelectSlot(next, listOf(a,b,c), emptyList(), now))
        assertFalse(canSelectSlot(next, emptyList(), listOf(a), now))
    }
    @Test fun overlapPastUnavailableAndOutsideMonthRejected() {
        val overlap = slot(9, "2026-12-08T12:00:00Z", "2026-12-08T14:00:00Z", 2)
        assertFalse(canSelectSlot(overlap, listOf(a), emptyList(), now))
        assertFalse(canSelectSlot(overlap, emptyList(), listOf(a), now))
        assertTrue(canSelectSlot(b, listOf(a), emptyList(), now))
        assertFalse(canSelectSlot(a.copy(booked = true), emptyList(), emptyList(), now))
        assertFalse(canSelectSlot(a.copy(working = false), emptyList(), emptyList(), now))
        assertFalse(canSelectSlot(a, emptyList(), emptyList(), a.startsAt))
        assertFalse(isBookableDate(day.minusDays(1), day))
        assertFalse(isBookableDate(LocalDate.of(2027,1,1), day))
    }
    @Test fun eveningLabelAndRealMidnight() {
        val evening = slot(10, "2026-12-08T20:00:00Z", "2026-12-08T22:00:00Z")
        val night = slot(11, "2026-12-08T22:00:00Z", "2026-12-09T00:00:00Z")
        assertEquals("21:00 – 23:00", evening.timeLabel)
        assertEquals("23:00 – 01:00 (09.12)", night.timeLabel)
    }
    @Test fun overnightSlotsAreHiddenAndCannotBeSelected() {
        val evening = slot(10, "2026-12-08T20:00:00Z", "2026-12-08T22:00:00Z")
        val night = slot(11, "2026-12-08T22:00:00Z", "2026-12-09T00:00:00Z")
        val endingAtMidnight = slot(12, "2026-12-08T21:00:00Z", "2026-12-08T23:00:00Z")
        assertFalse(evening.crossesLocalDate)
        assertTrue(night.crossesLocalDate)
        assertTrue(endingAtMidnight.crossesLocalDate)
        assertTrue(canSelectSlot(evening, emptyList(), emptyList(), now))
        assertFalse(canSelectSlot(night, emptyList(), emptyList(), now))
        assertFalse(canSelectSlot(endingAtMidnight, emptyList(), emptyList(), now))
        assertEquals(listOf(10), listOf(evening, night, endingAtMidnight).filterNot { it.crossesLocalDate }.map { it.id })
        assertEquals(1, weeklySlotCount(listOf(night), day))
        assertEquals(listOf(11), groupServerBookings(listOf(night)).single().slots.map { it.id })
    }
    @Test fun overnightFilterUsesWarsawSummerTime() {
        val summer = slot(13, "2026-07-08T20:00:00Z", "2026-07-08T22:00:00Z")
        val dst = slot(14, "2026-03-29T00:00:00Z", "2026-03-29T02:00:00Z")
        assertTrue(summer.crossesLocalDate)
        assertFalse(dst.crossesLocalDate)
    }
    @Test fun dstAndSummerTimeLabels() {
        assertEquals("22:00 – 00:00 (09.07)", serverTimeLabel(Instant.parse("2026-07-08T20:00:00Z"), Instant.parse("2026-07-08T22:00:00Z")))
        assertEquals("01:00 – 04:00", serverTimeLabel(Instant.parse("2026-03-29T00:00:00Z"), Instant.parse("2026-03-29T02:00:00Z")))
    }
}
