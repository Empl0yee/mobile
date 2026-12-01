package com.example.dorm.data.remote

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.example.dorm.data.booking.Booking
import com.example.dorm.data.booking.LaundryRules
import kotlinx.coroutines.flow.first
import java.time.LocalDate

private val Context.slotCache by preferencesDataStore(name = "slot_cache_v1")

data class SlotState(
    val date: LocalDate,
    val occupied: List<Booking> = emptyList(),
    val updated: Long? = null,
    val loading: Boolean = false,
    val error: Boolean = false
)

class SlotCache(private val context: Context) {
    suspend fun cached(dorm: String, date: LocalDate): SlotState {
        val p = context.slotCache.data.first()
        val key = "${dorm}_$date"
        return SlotState(
            date,
            p[stringSetPreferencesKey(key)].orEmpty().mapNotNull { encoded ->
                val parts = encoded.split('|')
                val floor = parts.getOrNull(0)?.toIntOrNull()
                val hour = parts.getOrNull(1)?.toIntOrNull()
                if (floor != null && hour != null && floor in LaundryRules.laundries(dorm) && hour in LaundryRules.hours) Booking(dorm, "REMOTE", floor, date, hour) else null
            },
            p[longPreferencesKey("time_$key")]
        )
    }

    suspend fun refresh(dorm: String, date: LocalDate): SlotState {
        val slots = NetworkConfig.remote.takenSlots(dorm, date)
        val key = "${dorm}_$date"
        context.slotCache.edit { p ->
            p[stringSetPreferencesKey(key)] = slots.map { "${it.laundry}|${it.hour}" }.toSet()
            p[longPreferencesKey("time_$key")] = System.currentTimeMillis()
        }
        return cached(dorm, date)
    }
}
