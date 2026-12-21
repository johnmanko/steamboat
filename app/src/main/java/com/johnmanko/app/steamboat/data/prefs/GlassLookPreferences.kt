package com.johnmanko.app.steamboat.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.glassLookStore by preferencesDataStore(name = "glass_look")

class GlassLookPreferences(private val context: Context) {
    val enabled: Flow<Boolean> = context.glassLookStore.data.map { prefs ->
        prefs[Enabled] ?: true
    }

    suspend fun setEnabled(enabled: Boolean) {
        context.glassLookStore.edit { prefs -> prefs[Enabled] = enabled }
    }

    private companion object {
        val Enabled = booleanPreferencesKey("enabled")
    }
}
