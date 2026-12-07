package com.johnmanko.app.steamboat.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.linkPreviewStore by preferencesDataStore(name = "link_previews")

enum class LinkPreviewMode {
    ASK,
    ALWAYS,
    NEVER,
    ;

    companion object {
        fun fromStored(value: String?): LinkPreviewMode =
            entries.firstOrNull { it.name == value } ?: ASK
    }
}

class LinkPreviewPreferences(private val context: Context) {
    val mode: Flow<LinkPreviewMode> = context.linkPreviewStore.data.map { prefs ->
        LinkPreviewMode.fromStored(prefs[Mode])
    }

    suspend fun setMode(mode: LinkPreviewMode) {
        context.linkPreviewStore.edit { prefs -> prefs[Mode] = mode.name }
    }

    private companion object {
        val Mode = stringPreferencesKey("mode")
    }
}
