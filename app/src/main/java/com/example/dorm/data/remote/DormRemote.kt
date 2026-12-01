package com.example.dorm.data.remote

import com.example.dorm.data.RegStatus
import kotlinx.coroutines.flow.MutableStateFlow

data class RemoteNotice(val id: String, val title: String, val body: String, val whenText: String)

class SlotTakenException : Exception("Slot already taken")
class RoomHasBookingException : Exception("Room already has a booking")

interface DormRemote {
    suspend fun register(dorm: String, name: String, room: String): String
    suspend fun registrationStatus(id: String): RegStatus
    suspend fun takenSlots(dorm: String, date: String): Set<String>
    suspend fun book(dorm: String, date: String, time: String, room: String): String
    suspend fun cancel(remoteId: String)
    suspend fun notices(dorm: String): List<RemoteNotice>
}

object DemoSettings {
    val offline = MutableStateFlow(false)
}
