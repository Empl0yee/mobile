package com.example.dorm.data.server

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

data class ServerSlot(
    val id: Int,
    val machineId: Int,
    val machineName: String,
    val machineNumber: String,
    val startsAt: Instant,
    val endsAt: Instant,
    val booked: Boolean,
    val working: Boolean
) {
    val date: LocalDate get() = startsAt.atZone(dormZone).toLocalDate()
    val timeLabel: String get() = serverTimeLabel(startsAt, endsAt)
    val crossesLocalDate: Boolean get() = date != endsAt.atZone(dormZone).toLocalDate()
}

const val SERVER_WEEK_LIMIT = 3

fun weekStart(day: LocalDate): LocalDate = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

fun weeklySlotCount(own: List<ServerSlot>, day: LocalDate): Int {
    val start = weekStart(day)
    return own.distinctBy { it.id }.count { it.date >= start && it.date < start.plusDays(7) }
}

fun slotsOverlap(a: ServerSlot, b: ServerSlot): Boolean =
    a.startsAt < b.endsAt && b.startsAt < a.endsAt

fun isBookableDate(day: LocalDate, today: LocalDate): Boolean =
    day >= today && YearMonth.from(day) == YearMonth.from(today)

fun canSelectSlot(slot: ServerSlot, own: List<ServerSlot>, selected: List<ServerSlot>, now: Instant): Boolean {
    if (slot.crossesLocalDate || slot.booked || !slot.working || slot.startsAt <= now || !isBookableDate(slot.date, now.atZone(dormZone).toLocalDate())) return false
    if (own.any { it.id == slot.id || slotsOverlap(it, slot) }) return false
    if (selected.any { it.id == slot.id || slotsOverlap(it, slot) || weekStart(it.date) != weekStart(slot.date) }) return false
    return weeklySlotCount(own, slot.date) + selected.size < SERVER_WEEK_LIMIT
}

data class ServerBookingGroup(val slots: List<ServerSlot>) {
    val startsAt: Instant get() = slots.first().startsAt
    val endsAt: Instant get() = slots.last().endsAt
    val date: LocalDate get() = slots.first().date
    val machineId: Int get() = slots.first().machineId
    val machineName: String get() = slots.first().machineName
    val machineNumber: String get() = slots.first().machineNumber
    val timeLabel: String get() = serverTimeLabel(startsAt, endsAt)
}

fun groupServerBookings(slots: List<ServerSlot>): List<ServerBookingGroup> {
    val result = mutableListOf<ServerBookingGroup>()
    for (sameMachineAndDay in slots.distinctBy { it.id }.groupBy { it.machineId to it.date }.values) {
        var group = mutableListOf<ServerSlot>()
        for (slot in sameMachineAndDay.sortedBy { it.startsAt }) {
            if (group.isNotEmpty() && group.last().endsAt != slot.startsAt) {
                result.add(ServerBookingGroup(group.toList()))
                group = mutableListOf()
            }
            group.add(slot)
        }
        if (group.isNotEmpty()) result.add(ServerBookingGroup(group.toList()))
    }
    return result.sortedBy { it.startsAt }
}
