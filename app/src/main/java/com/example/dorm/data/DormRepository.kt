package com.example.dorm.data

import android.content.Context
import com.example.dorm.data.local.LocalStore
import com.example.dorm.data.remote.DormRemote
import com.example.dorm.data.remote.RoomHasBookingException
import com.example.dorm.data.remote.SlotTakenException
import com.example.dorm.domain.BookingRules
import kotlinx.coroutines.flow.first
import java.io.IOException

class DormRepository(
    private val context: Context,
    private val local: LocalStore = LocalStore(context),
    private val remote: DormRemote = Config.remote()
) {
    val profile = local.profile
    val booking = local.booking
    val notices = local.notices
    val guide = local.guide
    val notif = local.notif
    val syncMessage = local.syncMessage

    sealed interface BookResult {
        object Booked : BookResult
        object BookedOffline : BookResult
        object RoomAlreadyBooked : BookResult
        object SlotTaken : BookResult
    }

    suspend fun chooseDorm(dorm: String) = local.chooseDorm(dorm)

    suspend fun register(name: String, room: String): Boolean {
        val dorm = profile.first().dorm ?: return false
        return try {
            val id = remote.register(dorm, name, room)
            local.submitRegistration(name, room, id)
            true
        } catch (e: IOException) {
            false
        }
    }

    suspend fun refreshRegistration(): Boolean {
        val p = profile.first()
        if (p.regId.isBlank() || p.status == RegStatus.APPROVED) return true
        return try {
            val st = remote.registrationStatus(p.regId)
            if (st != RegStatus.NONE) local.setStatus(st)
            true
        } catch (e: IOException) {
            false
        }
    }

    suspend fun setStatus(s: RegStatus) = local.setStatus(s)

    suspend fun loadSlots(dorm: String, date: String): SlotsResult = try {
        val taken = remote.takenSlots(dorm, date)
        local.cacheTaken(dorm, date, taken)
        SlotsResult(taken, fromCache = false)
    } catch (e: IOException) {
        val cached = local.cachedTaken(dorm, date)
        SlotsResult(cached ?: emptySet(), fromCache = true, hasCache = cached != null)
    }

    suspend fun book(dorm: String, date: String, time: String, room: String): BookResult {
        val existing = booking.first()
        val cached = local.cachedTaken(dorm, date) ?: emptySet()
        when (BookingRules.check(existing, time in cached)) {
            BookingRules.Check.RoomAlreadyBooked -> return BookResult.RoomAlreadyBooked
            BookingRules.Check.SlotTaken -> return BookResult.SlotTaken
            BookingRules.Check.Ok -> Unit
        }
        return try {
            val id = remote.book(dorm, date, time, room)
            local.saveBooking(Booking(dorm, date, time, room, synced = true, remoteId = id))
            BookResult.Booked
        } catch (e: SlotTakenException) {
            BookResult.SlotTaken
        } catch (e: RoomHasBookingException) {
            BookResult.RoomAlreadyBooked
        } catch (e: IOException) {
            // offline: keep it on the phone, WorkManager sends it later
            local.saveBooking(Booking(dorm, date, time, room, synced = false))
            BookResult.BookedOffline
        }
    }

    suspend fun cancel(): Boolean {
        val b = booking.first() ?: return true
        if (b.synced && b.remoteId.isNotBlank()) {
            try { remote.cancel(b.remoteId) } catch (e: IOException) { return false }
        }
        local.clearBooking()
        return true
    }

    suspend fun syncPending(): Boolean {
        val b = booking.first() ?: return true
        if (b.synced) return true
        return try {
            val id = remote.book(b.dorm, b.date, b.time, b.room)
            local.saveBooking(b.copy(synced = true, remoteId = id))
            true
        } catch (e: SlotTakenException) {
            dropFailed(b, "Your offline booking for ${BookingRules.range(b.time)} could not be confirmed: the slot was taken. Please choose another slot.")
            true
        } catch (e: RoomHasBookingException) {
            dropFailed(b, "Your offline booking could not be confirmed: your room already has a booking.")
            true
        } catch (e: IOException) {
            false
        }
    }

    private suspend fun dropFailed(b: Booking, msg: String) {
        local.clearBooking()
        local.setSyncMessage(msg)
    }

    suspend fun clearIfPast() {
        val b = booking.first() ?: return
        if (BookingRules.isPast(b, System.currentTimeMillis())) local.clearBooking()
    }

    suspend fun dismissSyncMessage() = local.setSyncMessage(null)

    suspend fun refreshNotices(dorm: String): Boolean = try {
        val fresh = remote.notices(dorm)
        val old = local.notices.first().associateBy { it.id }
        local.saveNotices(fresh.map { Notice(it.id, it.title, it.body, it.whenText, old[it.id]?.read ?: false) })
        true
    } catch (e: IOException) {
        false
    }

    suspend fun markNoticesRead() = local.saveNotices(local.notices.first().map { it.copy(read = true) })

    suspend fun toggleGuide(i: Int) {
        val list = guide.first().toMutableList()
        if (i in list.indices) {
            list[i] = !list[i]
            local.setGuide(list)
        }
    }

    suspend fun setNotif(v: String) = local.setNotif(v)
    suspend fun resetAll() = local.clearAll()
}
