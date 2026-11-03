package com.example.dorm.data.user

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class RegStatus { NONE, PENDING, APPROVED, REJECTED }

data class UserProfile(
    val dorm: String?,
    val name: String,
    val room: String,
    val status: RegStatus
)

private val Context.dataStore by preferencesDataStore(name = "user_prefs")

class UserRepository(private val context: Context) {
    private object Keys {
        val DORM = stringPreferencesKey("dorm")
        val NAME = stringPreferencesKey("name")
        val ROOM = stringPreferencesKey("room")
        val STATUS = stringPreferencesKey("status")
    }

    val profile: Flow<UserProfile> = context.dataStore.data.map { p ->
        UserProfile(
            dorm = p[Keys.DORM],
            name = p[Keys.NAME] ?: "",
            room = p[Keys.ROOM] ?: "",
            status = runCatching { RegStatus.valueOf(p[Keys.STATUS] ?: "NONE") }
                .getOrDefault(RegStatus.NONE)
        )
    }

    suspend fun chooseDorm(dorm: String) {
        context.dataStore.edit {
            it[Keys.DORM] = dorm
            it[Keys.NAME] = ""
            it[Keys.ROOM] = ""
            it[Keys.STATUS] = RegStatus.NONE.name
        }
    }

    suspend fun submitRegistration(name: String, room: String) {
        context.dataStore.edit {
            it[Keys.NAME] = name
            it[Keys.ROOM] = room
            it[Keys.STATUS] = RegStatus.PENDING.name
        }
    }

    suspend fun setStatus(status: RegStatus) {
        context.dataStore.edit { it[Keys.STATUS] = status.name }
    }

    suspend fun clearAll() {
        context.dataStore.edit { it.clear() }
    }
}