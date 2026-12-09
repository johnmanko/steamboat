package com.johnmanko.app.steamboat.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.menuBarStore by preferencesDataStore(name = "menu_bar")

enum class MenuBarSize {
    SMALL,
    MEDIUM,
    LARGE,
    ;

    companion object {
        fun fromStored(value: String?): MenuBarSize =
            entries.firstOrNull { it.name == value } ?: SMALL
    }
}

class MenuBarPreferences(private val context: Context) {
    val size: Flow<MenuBarSize> = context.menuBarStore.data.map { prefs ->
        MenuBarSize.fromStored(prefs[Size])
    }

    suspend fun setSize(size: MenuBarSize) {
        context.menuBarStore.edit { prefs -> prefs[Size] = size.name }
    }

    private companion object {
        val Size = stringPreferencesKey("size")
    }
}
