package com.example.dorm.data.server

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.LocalDate

object ServerConfig {
    const val BASE_URL = "http://127.0.0.1:3000/api/"
}

data class ServerDorm(val id: Int, val name: String, val slotDurationHours: Int)
data class ServerMachine(val id: Int, val name: String, val number: String, val working: Boolean)
data class ServerProfile(
    val id: Int, val email: String, val name: String,
    val dormId: Int, val dormName: String, val room: String,
    val role: String = "USER", val managedDormitoryId: Int? = null
) {
    val isAdmin: Boolean get() = role == "DORMITORY_ADMIN" || role == "ROOT_ADMIN"
    val isRoot: Boolean get() = role == "ROOT_ADMIN"
}


internal fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }

internal fun parseSlot(o: JSONObject, booked: Boolean = o.getBoolean("isBooked")): ServerSlot {
    val m = o.getJSONObject("machine")
    return ServerSlot(o.getInt("id"), m.getInt("id"), m.getString("name"), m.getString("machineNumber"),
        Instant.parse(o.getString("startsAt")), Instant.parse(o.getString("endsAt")), booked,
        m.optBoolean("isWorking", true)).also { require(it.id > 0 && it.endsAt > it.startsAt) }
}

internal fun slotJson(s: ServerSlot) = JSONObject().put("id", s.id).put("startsAt", s.startsAt.toString())
    .put("endsAt", s.endsAt.toString()).put("isBooked", s.booked)
    .put("machine", JSONObject().put("id", s.machineId).put("name", s.machineName)
        .put("machineNumber", s.machineNumber).put("isWorking", s.working))

internal fun parseProfile(o: JSONObject): ServerProfile {
    val role = o.getString("role")
    val room = o.optJSONObject("room")
    val dorm = room?.optJSONObject("dormitory")
    val managed = o.optJSONObject("managedDormitory")
    val managedId = o.nullableInt("managedDormitoryId")
    if (role !in setOf("USER", "DORMITORY_ADMIN", "ROOT_ADMIN")) {
        throw IOException("Unknown account role")
    }
    if (role == "USER" && dorm == null) {
        throw ApiException(403, "A resident room assignment is required")
    }
    return ServerProfile(
        o.getInt("id"), o.getString("email"), o.getString("name"),
        if (role == "USER") dorm!!.getInt("id") else managedId ?: 0,
        if (role == "USER") dorm!!.getString("name") else managed?.optString("name").orEmpty(),
        room?.optString("number").orEmpty(), role, managedId
    )
}

class ServerApi(private val baseUrl: String = ServerConfig.BASE_URL) {
    internal suspend fun request(path: String, method: String = "GET", body: JSONObject? = null, token: String? = null): Any =
        withContext(Dispatchers.IO) {
            val connection = URL(baseUrl.trimEnd('/') + "/" + path).openConnection() as HttpURLConnection
            try {
                connection.instanceFollowRedirects = false
                connection.useCaches = false
                connection.requestMethod = method
                connection.connectTimeout = 7000
                connection.readTimeout = 10000
                connection.setRequestProperty("Accept", "application/json")
                if (token != null) connection.setRequestProperty("Authorization", "Bearer $token")
                if (body != null) {
                    connection.doOutput = true
                    connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val raw = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                if (code !in 200..299) {
                    val message = runCatching { JSONObject(raw).opt("message").toString() }.getOrDefault("Request failed")
                    throw ApiException(code, message)
                }
                try { JSONTokener(raw).nextValue() } catch (e: Exception) { throw IOException("Invalid server JSON", e) }
            } finally { connection.disconnect() }
        }

    suspend fun dormitories(): List<ServerDorm> = (request("dormitories") as JSONArray).objects().map {
        ServerDorm(it.getInt("id"), it.getString("name"), it.getInt("slotDurationHours"))
    }

    suspend fun machines(dormId: Int): List<ServerMachine> = (request("laundry-machines?dormitoryId=$dormId") as JSONArray).objects().map {
        ServerMachine(it.getInt("id"), it.getString("name"), it.getString("machineNumber"), it.getBoolean("isWorking"))
    }

    suspend fun register(email: String, password: String, name: String, dormId: Int, room: String): String =
        (request("auth/register", "POST", JSONObject().put("email", email).put("password", password)
            .put("name", name).put("dormitoryId", dormId).put("roomNumber", room)) as JSONObject).getString("accessToken")

    suspend fun login(email: String, password: String): String =
        (request("auth/login", "POST", JSONObject().put("email", email).put("password", password)) as JSONObject).getString("accessToken")

    suspend fun profile(token: String): ServerProfile {
        val o = request("auth/me", token = token) as JSONObject
        return parseProfile(o)
    }

    suspend fun slots(dormId: Int, day: LocalDate): List<ServerSlot> {
        val rows = mutableListOf<ServerSlot>()
        for (date in utcDaysForLocalDay(day)) {
            rows += (request("laundry-slots?dormitoryId=$dormId&date=$date") as JSONArray).objects().map { parseSlot(it) }
        }
        return rows.filter { it.date == day }.distinctBy { it.id }.sortedBy { it.startsAt }
    }

    suspend fun book(slotId: Int, token: String, userId: Int): ServerSlot {
        val o = request("laundry-slots/$slotId/book", "POST", token = token) as JSONObject
        require(o.getInt("id") == slotId && o.getInt("userId") == userId)
        return parseSlot(o, true)
    }

    suspend fun cancel(slotId: Int, token: String) {
        val o = request("laundry-slots/$slotId/booking", "DELETE", token = token) as JSONObject
        require(o.getInt("id") == slotId && o.getBoolean("cancelled") && o.isNull("userId"))
    }
}
