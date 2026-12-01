package com.example.dorm.data.booking

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.example.dorm.data.remote.NetworkConfig
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException

private val Context.bookingStore by preferencesDataStore(name = "laundry_bookings")

private val bookingMutex = Mutex()

data class BookingSnapshot(
    val bookings: List<Booking>,
    val pending: Set<String>,
    val rejectedCount: Int
)

class BookingRepository(private val context: Context) {
    private val key = stringSetPreferencesKey("reservations_v1")
    private val pendingKey = stringSetPreferencesKey("pending_v1")
    private val rejectedKey = intPreferencesKey("sync_rejected_count")
    val snapshots = context.bookingStore.data.map { prefs ->
        BookingSnapshot(
            prefs[key].orEmpty().mapNotNull(Booking::decode).sortedBy { it.start },
            prefs[pendingKey].orEmpty(),
            prefs[rejectedKey] ?: 0
        )
    }
    val pending = snapshots.map { it.pending }

    suspend fun dismissSyncMessage() {
        context.bookingStore.edit { it.remove(rejectedKey) }
    }

    suspend fun reserve(
        dorm: String,
        room: String,
        candidates: List<Booking>
    ): BookingResult = bookingMutex.withLock {
        if (candidates.isEmpty() || candidates.any { !it.belongsTo(dorm, room) }) return@withLock BookingResult.INVALID
        val keys = candidates.map { it.key }.toSet()
        var validation = BookingResult.INVALID
        // Queue before the request so a process death or a lost HTTP response is recoverable.
        context.bookingStore.edit { p ->
            val old = p[key].orEmpty()
            validation = LaundryRules.checkBatch(
                old.mapNotNull(Booking::decode),
                candidates,
                LaundryRules.now()
            )
            if (validation == BookingResult.OK) {
                p[key] = old + keys
                p[pendingKey] = p[pendingKey].orEmpty() + keys
            }
        }
        if (validation != BookingResult.OK) return@withLock validation
        val result = try {
            NetworkConfig.remote.reserveBatch(candidates)
        } catch (_: IOException) {
            return@withLock BookingResult.PENDING_SYNC
        }
        context.bookingStore.edit { p ->
            p[pendingKey] = p[pendingKey].orEmpty() - keys
            if (result != BookingResult.OK) p[key] = p[key].orEmpty() - keys
        }
        result
    }

    suspend fun cancel(
        dorm: String,
        room: String,
        candidates: List<Booking>
    ): BookingResult = bookingMutex.withLock {
        if (candidates.isEmpty() || candidates.any { !it.belongsTo(dorm, room) }) return@withLock BookingResult.INVALID
        val snapshot = snapshots.first()
        val validation = LaundryRules.checkCancellation(
            snapshot.bookings,
            candidates,
            LaundryRules.now()
        )
        if (validation != BookingResult.OK) return@withLock validation
        // In HTTP mode even a pending request may have reached the server; do not silently cancel it offline.
        if (NetworkConfig.USE_HTTP || candidates.any { it.key !in snapshot.pending }) {
            val result = try {
                NetworkConfig.remote.cancelBatch(candidates)
            } catch (_: IOException) {
                return@withLock BookingResult.NETWORK_ERROR
            }
            if (result != BookingResult.OK) return@withLock result
        }
        val keys = candidates.map { it.key }.toSet()
        context.bookingStore.edit { p ->
            p[key] = p[key].orEmpty() - keys
            p[pendingKey] = p[pendingKey].orEmpty() - keys
        }
        BookingResult.OK
    }

    suspend fun syncPending(): Boolean = bookingMutex.withLock {
        val pending = snapshots.first().pending
        if (pending.isEmpty()) return@withLock true
        // Each pending two-hour window is retried idempotently; partial confirmation is possible.
        for (encoded in pending.sorted()) {
            val candidate = Booking.decode(encoded)
            val result = if (candidate == null) BookingResult.INVALID else try {
                NetworkConfig.remote.reserveBatch(listOf(candidate))
            } catch (_: IOException) {
                return@withLock false
            }
            context.bookingStore.edit { p ->
                p[pendingKey] = p[pendingKey].orEmpty() - encoded
                if (result != BookingResult.OK) {
                    p[key] = p[key].orEmpty() - encoded
                    p[rejectedKey] = (p[rejectedKey] ?: 0) + 1
                }
            }
        }
        true
    }
}
