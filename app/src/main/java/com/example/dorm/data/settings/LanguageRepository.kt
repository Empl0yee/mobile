package com.example.dorm.data.settings

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.settingsStore by preferencesDataStore(name = "app_settings")

class LanguageRepository(private val context: Context) {
    private val key = stringPreferencesKey("language")
    val language = context.settingsStore.data.map { if (it[key] == "pl") "pl" else "en" }

    suspend fun setLanguage(value: String) {
        require(value in listOf("en", "pl"))
        context.settingsStore.edit { it[key] = value }
    }
}
