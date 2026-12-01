package com.example.dorm.data.remote

import com.example.dorm.data.RegStatus
import kotlinx.coroutines.delay
import java.io.IOException
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID

object FakeDormRemote : DormRemote {
    private val bookedSlots = mutableMapOf<String, String>()
    private val byRoom = mutableMapOf<String, String>()
    private val keysOf = mutableMapOf<String, Pair<String, String>>()

    private suspend fun network() {
        delay(500)
        if (DemoSettings.offline.value) throw IOException("Simulated offline")
    }

    private fun sampleTaken(date: String): Set<String> =
        when (ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(date)).toInt()) {
            0 -> setOf("06:00", "09:00", "12:00")
            1 -> setOf("15:00", "18:00")
            2 -> setOf("09:00")
            else -> emptySet()
        }

    override suspend fun register(dorm: String, name: String, room: String): String {
        network()
        return "${System.currentTimeMillis()}-$room"
    }

    override suspend fun registrationStatus(id: String): RegStatus {
        network()
        val at = id.substringBefore("-").toLongOrNull() ?: return RegStatus.PENDING
        val room = id.substringAfter("-", "")
        if (System.currentTimeMillis() - at < 8_000) return RegStatus.PENDING
        return if (room.startsWith("0")) RegStatus.REJECTED else RegStatus.APPROVED
    }

    override suspend fun takenSlots(dorm: String, date: String): Set<String> {
        network()
        val prefix = "$dorm|$date|"
        val mine = bookedSlots.keys.filter { it.startsWith(prefix) }.map { it.removePrefix(prefix) }
        return sampleTaken(date) + mine
    }

    override suspend fun book(dorm: String, date: String, time: String, room: String): String {
        network()
        val slotKey = "$dorm|$date|$time"
        val roomKey = "$dorm|$room"
        if (time in sampleTaken(date) || bookedSlots.containsKey(slotKey)) throw SlotTakenException()
        if (byRoom.containsKey(roomKey)) throw RoomHasBookingException()
        val id = UUID.randomUUID().toString()
        bookedSlots[slotKey] = room
        byRoom[roomKey] = id
        keysOf[id] = slotKey to roomKey
        return id
    }

    override suspend fun cancel(remoteId: String) {
        network()
        keysOf.remove(remoteId)?.let { (slotKey, roomKey) ->
            bookedSlots.remove(slotKey)
            byRoom.remove(roomKey)
        }
    }

    override suspend fun notices(dorm: String): List<RemoteNotice> {
        network()
        return listOf(
            RemoteNotice("n1", "Water shut-off Tuesday, 9:00–12:00", "DS $dorm. Please store some water if you need it.", "Today"),
            RemoteNotice("n2", "Quiet hours reminder", "DS $dorm. Quiet hours start at 22:00.", "Yesterday"),
            RemoteNotice("n3", "Welcome to the new semester", "Check the guide for your first week.", "Last week")
        )
    }
}
