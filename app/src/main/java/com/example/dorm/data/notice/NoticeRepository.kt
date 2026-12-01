package com.example.dorm.data.notice

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.example.dorm.data.remote.DormRemote
import com.example.dorm.data.remote.NetworkConfig
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

private val Context.noticeStore by preferencesDataStore(name = "notice_cache_v1")

data class Notice(
    val id: String,
    val title: String,
    val titlePl: String,
    val body: String,
    val bodyPl: String,
    val important: Boolean,
    val read: Boolean = false,
    val receivedAt: Long? = null
)

data class NoticeState(
    val dorm: String = "",
    val items: List<Notice> = emptyList(),
    val updated: Long? = null,
    val loading: Boolean = false,
    val error: Boolean = false
)

class NoticeRepository(
    private val context: Context,
    private val remote: DormRemote = NetworkConfig.remote
) {
    private fun key(dorm: String) = stringPreferencesKey("notices_$dorm")

    private fun time(dorm: String) = longPreferencesKey("updated_$dorm")

    private fun receivedKey(dorm: String) = stringPreferencesKey("received_$dorm")

    private fun readIds(dorm: String) = stringSetPreferencesKey("read_$dorm")

    private fun decode(raw: String?): List<Notice> {
        if (raw == null) return emptyList()
        val a = JSONArray(raw)
        return (0 until a.length()).map { i ->
            a.getJSONObject(i).let { n ->
                Notice(
                    n.getString("id"),
                    n.getString("title"),
                    n.getString("titlePl"),
                    n.getString("body"),
                    n.getString("bodyPl"),
                    n.getBoolean("important"),
                    n.getBoolean("read"),
                    n.optLong("receivedAt", 0L).takeIf { it > 0L }
                )
            }
        }
    }

    private fun encode(items: List<Notice>) = JSONArray().apply {
        items.forEach { n ->
            put(
                JSONObject().apply {
                    put("id", n.id)
                    put("title", n.title)
                    put("titlePl", n.titlePl)
                    put("body", n.body)
                    put("bodyPl", n.bodyPl)
                    put("important", n.important)
                    put("read", n.read)
                    n.receivedAt?.let { put("receivedAt", it) }
                }
            )
        }
    }.toString()

    suspend fun cached(dorm: String): NoticeState {
        val p = context.noticeStore.data.first()
        return try {
            NoticeState(dorm, decode(p[key(dorm)]), p[time(dorm)])
        } catch (_: org.json.JSONException) {
            NoticeState(dorm, error = true)
        }
    }

    suspend fun refresh(dorm: String): NoticeState {
        val fresh = remote.notices(dorm)
        context.noticeStore.edit { p ->
            val old = runCatching { decode(p[key(dorm)]) }.getOrDefault(emptyList()).associateBy { it.id }
            val seen = p[readIds(dorm)].orEmpty() + old.values.filter { it.read }.map { it.id }
            p[readIds(dorm)] = seen
            val now = System.currentTimeMillis()
            val received = runCatching { JSONObject(p[receivedKey(dorm)] ?: "{}") }.getOrElse { JSONObject() }
            old.values.forEach { n ->
                n.receivedAt?.let {
                    if (!received.has(n.id)) received.put(n.id, it)
                }
            }
            val dated = fresh.map { n ->
                val first = received.optLong(n.id, 0L).takeIf { it > 0L } ?: now
                received.put(n.id, first)
                n.copy(read = n.id in seen, receivedAt = first)
            }
            p[receivedKey(dorm)] = received.toString()
            p[key(dorm)] = encode(dated)
            p[time(dorm)] = now
        }
        return cached(dorm)
    }

    suspend fun markRead(dorm: String, id: String): NoticeState {
        context.noticeStore.edit { p ->
            p[readIds(dorm)] = p[readIds(dorm)].orEmpty() + id
            p[key(dorm)] = encode(decode(p[key(dorm)]).map { if (it.id == id) it.copy(read = true) else it })
        }
        return cached(dorm)
    }
}
