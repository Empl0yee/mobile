package com.example.dorm.data.remote

import com.example.dorm.data.booking.*
import com.example.dorm.data.notice.Notice
import com.example.dorm.data.user.RegStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate

object NetworkConfig {
    // Set true only with the supplied local test server running and debug HTTP enabled.
    const val USE_HTTP = false
    const val BASE_URL = "http://10.0.2.2:8765"
    val remote: DormRemote = if (USE_HTTP) HttpDormRemote(BASE_URL) else FakeDormRemote
}

class HttpDormRemote(private val baseUrl: String) : DormRemote {
    private suspend fun request(
        path: String,
        method: String = "GET",
        payload: JSONArray? = null
    ): JSONArray = withContext(Dispatchers.IO) {
        val mode = DemoSettings.mode.value
        if (mode == "offline") throw IOException("Simulated offline")
        val suffix = if (mode in listOf("error", "invalid", "empty")) "?mode=$mode" else ""
        val c = URL(baseUrl.trimEnd('/') + path + suffix).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 5000
            c.readTimeout = 5000
            c.requestMethod = method
            c.setRequestProperty("Accept", "application/json")
            if (payload != null) {
                c.doOutput = true
                c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                c.outputStream.use {
                    it.write(payload.toString().toByteArray(Charsets.UTF_8))
                }
            }
            val code = c.responseCode
            if (code !in 200..299) throw IOException("HTTP $code")
            val body = c.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            try {
                JSONArray(body)
            } catch (e: Exception) {
                throw IOException("Invalid JSON", e)
            }
        } finally {
            c.disconnect()
        }
    }

    override suspend fun checkConnection() {
        request("/health")
    }

    // The test service checks fictional room codes; no name or actual resident list is transmitted.
    override suspend fun registrationStatus(room: String): RegStatus = try {
        val a = request(
            "/registration/status",
            "POST",
            JSONArray().put(JSONObject().put("room", room))
        )
        RegStatus.valueOf(a.getJSONObject(0).getString("status")).also {
            require(it == RegStatus.APPROVED || it == RegStatus.REJECTED || it == RegStatus.PENDING)
        }
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        throw IOException("Invalid registration response", e)
    }

    private suspend fun bookingRequest(path: String, candidates: List<Booking>): BookingResult = try {
        val payload = JSONArray().apply {
            candidates.forEach { b ->
                put(
                    JSONObject().put("dorm", b.dorm).put("room", b.room).put("floor", b.laundry).put("date", b.date.toString()).put("hour", b.hour)
                )
            }
        }
        val result = BookingResult.valueOf(request(path, "POST", payload).getJSONObject(0).getString("result"))
        require(
            result in setOf(
                BookingResult.OK,
                BookingResult.INVALID,
                BookingResult.PAST,
                BookingResult.OUTSIDE_MONTH,
                BookingResult.TAKEN,
                BookingResult.LIMIT,
                BookingResult.OVERLAP,
                BookingResult.NOT_FOUND
            )
        )
        result
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        throw IOException("Invalid booking response", e)
    }

    override suspend fun reserveBatch(candidates: List<Booking>) = bookingRequest("/bookings", candidates)

    override suspend fun cancelBatch(candidates: List<Booking>) = bookingRequest("/bookings/cancel", candidates)

    override suspend fun notices(dorm: String): List<Notice> = try {
        require(dorm in listOf("1", "6", "8"))
        val a = request("/dorms/$dorm/notices")
        (0 until a.length()).map { i ->
            a.getJSONObject(i).let { n ->
                Notice(
                    n.getString("id"),
                    n.getString("title"),
                    n.getString("titlePl"),
                    n.getString("body"),
                    n.getString("bodyPl"),
                    n.getBoolean("important")
                )
            }
        }.also { list ->
            require(
                list.map { it.id }.distinct().size == list.size && list.all { it.id.isNotBlank() && it.title.isNotBlank() }
            )
        }
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        throw IOException("Invalid notices response", e)
    }

    override suspend fun takenSlots(dorm: String, date: LocalDate): List<Booking> = try {
        require(dorm in listOf("1", "6", "8"))
        val a = request("/dorms/$dorm/slots/$date")
        (0 until a.length()).map { i ->
            a.getJSONObject(i).let { n ->
                Booking(
                    dorm,
                    "REMOTE",
                    n.getInt("floor"),
                    date,
                    n.getInt("hour")
                )
            }
        }.also {
            require(
                it.all { b ->
                    b.laundry in LaundryRules.laundries(dorm) && b.hour in LaundryRules.hours
                } && it.distinct().size == it.size
            )
        }
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        throw IOException("Invalid slots response", e)
    }
}
