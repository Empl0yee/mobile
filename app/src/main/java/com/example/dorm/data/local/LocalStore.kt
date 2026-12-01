package com.example.dorm.data.local

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.dorm.data.Booking
import com.example.dorm.data.Notice
import com.example.dorm.data.RegStatus
import com.example.dorm.data.UserProfile
import com.example.dorm.domain.GuideContent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore by preferencesDataStore(name = "dorm_store")

class LocalStore(context: Context) {
    private val ds = context.applicationContext.dataStore

    private object K {
        val DORM = stringPreferencesKey("dorm")
        val NAME = stringPreferencesKey("name")
        val ROOM = stringPreferencesKey("room")
        val STATUS = stringPreferencesKey("status")
        val REG_ID = stringPreferencesKey("reg_id")
        val BOOKING = stringPreferencesKey("booking")
        val NOTICES = stringPreferencesKey("notices")
        val GUIDE = stringPreferencesKey("guide")
        val NOTIF = stringPreferencesKey("notif")
        val SYNC_MSG = stringPreferencesKey("sync_msg")
    }

    private fun slotsKey(dorm: String, date: String) = stringPreferencesKey("slots_${dorm}_$date")

    val profile: Flow<UserProfile> = ds.data.map { p: Preferences ->
        UserProfile(
            dorm = p[K.DORM],
            name = p[K.NAME] ?: "",
            room = p[K.ROOM] ?: "",
            status = runCatching { RegStatus.valueOf(p[K.STATUS] ?: "NONE") }.getOrDefault(RegStatus.NONE),
            regId = p[K.REG_ID] ?: ""
        )
    }
    val booking: Flow<Booking?> = ds.data.map { p -> p[K.BOOKING]?.let { parseBooking(it) } }
    val notices: Flow<List<Notice>> = ds.data.map { p -> p[K.NOTICES]?.let { parseNotices(it) } ?: emptyList() }
    val guide: Flow<List<Boolean>> = ds.data.map { p ->
        val s = p[K.GUIDE] ?: ""
        List(GuideContent.STEPS.size) { i -> s.getOrNull(i) == '1' }
    }
    val notif: Flow<String> = ds.data.map { p -> p[K.NOTIF] ?: "ask" }
    val syncMessage: Flow<String?> = ds.data.map { p -> p[K.SYNC_MSG] }

    suspend fun chooseDorm(dorm: String) {
        ds.edit { p ->
            p[K.DORM] = dorm
            p[K.NAME] = ""
            p[K.ROOM] = ""
            p[K.STATUS] = RegStatus.NONE.name
            p[K.REG_ID] = ""
        }
    }

    suspend fun submitRegistration(name: String, room: String, regId: String) {
        ds.edit { p ->
            p[K.NAME] = name
            p[K.ROOM] = room
            p[K.REG_ID] = regId
            p[K.STATUS] = RegStatus.PENDING.name
        }
    }

    suspend fun setStatus(status: RegStatus) { ds.edit { p -> p[K.STATUS] = status.name } }

    suspend fun saveBooking(b: Booking) { ds.edit { p -> p[K.BOOKING] = bookingToJson(b) } }
    suspend fun clearBooking() { ds.edit { p -> p.remove(K.BOOKING) } }

    suspend fun cacheTaken(dorm: String, date: String, taken: Set<String>) {
        ds.edit { p -> p[slotsKey(dorm, date)] = taken.joinToString(",") }
    }

    suspend fun cachedTaken(dorm: String, date: String): Set<String>? {
        val s = ds.data.first()[slotsKey(dorm, date)] ?: return null
        return s.split(",").filter { it.isNotBlank() }.toSet()
    }

    suspend fun saveNotices(list: List<Notice>) { ds.edit { p -> p[K.NOTICES] = noticesToJson(list) } }

    suspend fun setGuide(list: List<Boolean>) {
        ds.edit { p -> p[K.GUIDE] = list.joinToString("") { b -> if (b) "1" else "0" } }
    }

    suspend fun setNotif(v: String) { ds.edit { p -> p[K.NOTIF] = v } }

    suspend fun setSyncMessage(msg: String?) {
        ds.edit { p -> if (msg == null) p.remove(K.SYNC_MSG) else p[K.SYNC_MSG] = msg }
    }

    suspend fun clearAll() { ds.edit { p -> p.clear() } }
}

private fun bookingToJson(b: Booking): String = JSONObject()
    .put("dorm", b.dorm).put("date", b.date).put("time", b.time).put("room", b.room)
    .put("synced", b.synced).put("remoteId", b.remoteId).toString()

private fun parseBooking(s: String): Booking {
    val o = JSONObject(s)
    return Booking(o.getString("dorm"), o.getString("date"), o.getString("time"), o.getString("room"),
        o.getBoolean("synced"), o.optString("remoteId", ""))
}

private fun noticesToJson(list: List<Notice>): String {
    val arr = JSONArray()
    list.forEach { n ->
        arr.put(JSONObject().put("id", n.id).put("title", n.title).put("body", n.body)
            .put("whenText", n.whenText).put("read", n.read))
    }
    return arr.toString()
}

private fun parseNotices(s: String): List<Notice> {
    val arr = JSONArray(s)
    return (0 until arr.length()).map { i ->
        val o = arr.getJSONObject(i)
        Notice(o.getString("id"), o.getString("title"), o.getString("body"), o.getString("whenText"), o.getBoolean("read"))
    }
}
