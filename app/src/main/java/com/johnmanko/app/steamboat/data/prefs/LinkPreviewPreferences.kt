package com.johnmanko.app.steamboat.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.johnmanko.app.steamboat.data.links.PreviewAgeUnit
import com.johnmanko.app.steamboat.data.links.PreviewRetention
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
            entries.firstOrNull { it.name == value } ?: NEVER
    }
}

enum class LinkTapAction {
    OPEN,
    COPY,
    ASK,
    ;

    companion object {
        fun fromStored(value: String?): LinkTapAction =
            entries.firstOrNull { it.name == value } ?: OPEN
    }
}

class LinkPreviewPreferences(private val context: Context) {
    val mode: Flow<LinkPreviewMode> = context.linkPreviewStore.data.map { prefs ->
        LinkPreviewMode.fromStored(prefs[Mode])
    }

    val tap: Flow<LinkTapAction> = context.linkPreviewStore.data.map { prefs ->
        LinkTapAction.fromStored(prefs[Tap])
    }

    val retention: Flow<PreviewRetention> = context.linkPreviewStore.data.map { prefs ->
        PreviewRetention(
            enabled = prefs[AgeEnabled] == true,
            amount = (prefs[AgeAmount] ?: 1).coerceIn(1, PreviewRetention.MAX_AMOUNT),
            unit = PreviewAgeUnit.fromStored(prefs[AgeUnit]),
        )
    }

    suspend fun setMode(mode: LinkPreviewMode) {
        context.linkPreviewStore.edit { prefs -> prefs[Mode] = mode.name }
    }

    suspend fun setTap(action: LinkTapAction) {
        context.linkPreviewStore.edit { prefs -> prefs[Tap] = action.name }
    }

    suspend fun setRetention(retention: PreviewRetention) {
        context.linkPreviewStore.edit { prefs ->
            prefs[AgeEnabled] = retention.enabled
            prefs[AgeAmount] = retention.amount.coerceIn(1, PreviewRetention.MAX_AMOUNT)
            prefs[AgeUnit] = retention.unit.name
        }
    }

    private companion object {
        val Mode = stringPreferencesKey("mode")
        val Tap = stringPreferencesKey("tap")
        val AgeEnabled = booleanPreferencesKey("age_enabled")
        val AgeAmount = intPreferencesKey("age_amount")
        val AgeUnit = stringPreferencesKey("age_unit")
    }
}
