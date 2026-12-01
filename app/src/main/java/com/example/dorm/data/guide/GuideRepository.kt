package com.example.dorm.data.guide

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map
import com.example.dorm.ui.guide.GUIDE_STEP_COUNT

private val Context.guideStore by preferencesDataStore(name = "guide_prefs")

class GuideRepository(private val context: Context) {
    private val key = stringSetPreferencesKey("completed_steps")
    val completed = context.guideStore.data.map { prefs ->
        prefs[key].orEmpty().mapNotNull { it.toIntOrNull() }.filter { it in 1..GUIDE_STEP_COUNT }.toSet()
    }

    suspend fun toggle(id: Int) {
        require(id in 1..GUIDE_STEP_COUNT)
        context.guideStore.edit { prefs ->
            val old = prefs[key].orEmpty()
            val item = id.toString()
            prefs[key] = if (item in old) old - item else old + item
        }
    }

    suspend fun reset() {
        context.guideStore.edit { it.remove(key) }
    }
}
