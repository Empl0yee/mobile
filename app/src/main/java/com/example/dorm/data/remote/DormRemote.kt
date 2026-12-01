package com.example.dorm.data.remote

import com.example.dorm.data.booking.*
import com.example.dorm.data.notice.Notice
import com.example.dorm.data.user.RegStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.IOException
import java.time.LocalDate

object DemoSettings {
    val mode = MutableStateFlow("online")
}

interface DormRemote {
    suspend fun registrationStatus(room: String): RegStatus

    suspend fun notices(dorm: String): List<Notice>

    suspend fun reserveBatch(candidates: List<Booking>): BookingResult

    suspend fun cancelBatch(candidates: List<Booking>): BookingResult

    suspend fun checkConnection()

    suspend fun takenSlots(dorm: String, date: LocalDate): List<Booking>
}

object FakeDormRemote : DormRemote {
    override suspend fun checkConnection() {
        delay(500)
        when (DemoSettings.mode.value) {
            "offline" -> throw IOException("Simulated offline")
            "error" -> throw IOException("Simulated HTTP 500")
            "invalid" -> throw IOException("Simulated invalid response")
        }
    }

    override suspend fun registrationStatus(room: String): RegStatus {
        checkConnection()
        return if (room.startsWith("0")) RegStatus.REJECTED else RegStatus.APPROVED
    }

    override suspend fun notices(dorm: String): List<Notice> {
        checkConnection()
        if (DemoSettings.mode.value == "empty") return emptyList()
        return listOf(
            Notice(
                "water",
                "Water supply interruption",
                "Przerwa w dostawie wody",
                "Water may be unavailable on 4th December from 10:00 to 12:00 in DS $dorm.",
                "Brak wody 4 Grudnia od 10:00 do 12:00 w DS $dorm.",
                true
            ),
            Notice(
                "quiet",
                "Cleanliness inspection",
                "Kontrola czystosci",
                "On Tuesday, December 8, there will be a cleanliness inspection of the rooms, please tidy up your rooms.",
                "We wtorek, 8 grudnia, odbędzie się kontrola czystosci pokoju. Prosimy o posprzątanie pokoi.",
                false
            ),
            Notice(
                "welcome",
                "Welcome to your dormitory",
                "Witaj w akademiku",
                "Explore the resident guide.",
                "Zapoznaj się z poradnikiem.",
                false
            )
        )
    }

    override suspend fun reserveBatch(candidates: List<Booking>): BookingResult {
        checkConnection()
        val result = LaundryRules.checkBatch(emptyList(), candidates, LaundryRules.now())
        if (result != BookingResult.OK) return result
        val occupied = candidates.groupBy { it.dorm }.flatMap { (dorm, slots) ->
            slots.map { it.date }.distinct().flatMap { takenSlots(dorm, it) }
        }
        return if (candidates.any { b ->
            occupied.any {
                it.dorm == b.dorm && it.date == b.date && it.laundry == b.laundry && it.hour == b.hour
            }
        }) BookingResult.TAKEN else BookingResult.OK
    }

    override suspend fun cancelBatch(candidates: List<Booking>): BookingResult {
        checkConnection()
        return if (candidates.any { !it.start.isAfter(LaundryRules.now()) }) BookingResult.PAST else BookingResult.OK
    }

    override suspend fun takenSlots(
        dorm: String,
        date: LocalDate
    ): List<Booking> {
        checkConnection()

        return LaundryRules.laundries(dorm).flatMap { floor ->
            LaundryRules.hours
                .filter { hour ->
                    (date.dayOfMonth + floor * 3 + hour) % 5 == 0
                }
                .map { hour ->
                    Booking(
                        dorm = dorm,
                        room = "REMOTE",
                        laundry = floor,
                        date = date,
                        hour = hour
                    )
                }
        }
    }
}
