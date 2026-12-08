package com.example.dorm.data.server

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

internal fun JSONObject.nullableInt(key: String): Int? = if (isNull(key)) null else getInt(key)

data class AdminDorm(val id: Int, val name: String, val duration: Int, val rooms: Int, val machines: Int)
data class AdminRoom(val id: Int, val number: String, val type: String, val dormId: Int, val dormName: String, val residents: List<String>) {
    val capacity: Int get() = if (type == "SINGLE") 1 else 2
}
data class AdminMachine(val id: Int, val name: String, val number: String, val dormId: Int, val dormName: String, val working: Boolean)
data class AdminUser(val id: Int, val name: String, val email: String, val role: String, val roomId: Int?, val room: String?, val dormId: Int?, val dormName: String?, val managedId: Int?)

class AdminApi internal constructor(private val api: ServerApi, private val token: String, private val actor: ServerProfile) {
    private suspend fun rows(path: String) = (api.request(path, token = token) as JSONArray).objects()
    private suspend fun write(path: String, method: String, body: JSONObject? = null) {
        api.request(path, method, body, token)
    }
    suspend fun profile() = api.profile(token)
    suspend fun dorms(): List<AdminDorm> = rows("dormitories").map {
        val count = it.getJSONObject("_count")
        AdminDorm(it.getInt("id"), it.getString("name"), it.getInt("slotDurationHours"), count.getInt("rooms"), count.getInt("laundryMachines"))
    }
    suspend fun rooms(dormId: Int): List<AdminRoom> = rows("rooms?dormitoryId=$dormId").map {
        AdminRoom(it.getInt("id"), it.getString("number"), it.getString("type"), it.getInt("dormitoryId"),
            it.getJSONObject("dormitory").getString("name"), it.getJSONArray("users").objects().map { u -> u.getString("name") })
    }
    suspend fun machines(dormId: Int): List<AdminMachine> = rows("laundry-machines?dormitoryId=$dormId").map {
        AdminMachine(it.getInt("id"), it.getString("name"), it.getString("machineNumber"), it.getInt("dormitoryId"),
            it.getJSONObject("dormitory").getString("name"), it.getBoolean("isWorking"))
    }
    suspend fun users(): List<AdminUser> = rows("users").map {
        val room = it.optJSONObject("room")
        val dorm = room?.optJSONObject("dormitory")
        AdminUser(it.getInt("id"), it.getString("name"), it.getString("email"), it.getString("role"), it.nullableInt("roomId"),
            room?.getString("number"), dorm?.getInt("id"), dorm?.getString("name"), it.nullableInt("managedDormitoryId"))
    }
    suspend fun saveDorm(id: Int?, name: String, duration: Int) = write(
        if (id == null) "dormitories" else "dormitories/$id", if (id == null) "POST" else "PATCH",
        JSONObject().put("name", name).put("slotDurationHours", duration))
    suspend fun deleteDorm(id: Int) = write("dormitories/$id", "DELETE")
    suspend fun saveRoom(id: Int?, number: String, type: String, dormId: Int) = write(
        if (id == null) "rooms" else "rooms/$id", if (id == null) "POST" else "PATCH",
        JSONObject().put("number", number).put("type", type).apply { if (id == null) put("dormitoryId", dormId) })
    suspend fun deleteRoom(id: Int) = write("rooms/$id", "DELETE")
    suspend fun saveMachine(id: Int?, name: String, number: String, dormId: Int) = write(
        if (id == null) "laundry-machines" else "laundry-machines/$id", if (id == null) "POST" else "PATCH",
        JSONObject().put("name", name).put("machineNumber", number).put("dormitoryId", dormId))
    suspend fun machineStatus(id: Int, working: Boolean) = write("laundry-machines/$id/status", "PATCH", JSONObject().put("isWorking", working))
    suspend fun deleteMachine(id: Int) = write("laundry-machines/$id", "DELETE")
    suspend fun assignRoom(id: Int, roomId: Int) = write("users/$id/room", "PATCH", JSONObject().put("roomId", roomId))
    suspend fun setRole(id: Int, role: String, managedId: Int?) {
        if (!canChangeAdminRole(actor.id, actor.role, id)) {
            throw ApiException(403, "Role change is not permitted")
        }
        write("users/$id/role", "PATCH",
            JSONObject().put("role", role).apply { if (role == "DORMITORY_ADMIN") put("managedDormitoryId", requireNotNull(managedId)) })
    }
    suspend fun slots(dormId: Int, day: LocalDate) = api.slots(dormId, day)
}
