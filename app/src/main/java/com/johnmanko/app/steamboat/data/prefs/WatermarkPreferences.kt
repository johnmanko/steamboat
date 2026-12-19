package com.johnmanko.app.steamboat.data.prefs

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.watermarkStore by preferencesDataStore(name = "watermark")

enum class WatermarkFit {
    NONE,
    FIT_WIDTH,
    FIT_HEIGHT,
    FILL,
    ;

    companion object {
        fun fromStored(value: String?): WatermarkFit = when (value) {
            NONE.name -> NONE
            FIT_HEIGHT.name -> FIT_HEIGHT
            FILL.name -> FILL
            FIT_WIDTH.name, "FIT" -> FIT_WIDTH
            else -> FIT_WIDTH
        }
    }
}

data class WatermarkSettings(
    val enabled: Boolean = true,
    val opacityPercent: Int = DEFAULT_OPACITY,
    val fit: WatermarkFit = WatermarkFit.FIT_WIDTH,
    /** Null uses the current theme's default picture, unless [cleared] is set. */
    val themeImageId: String? = null,
    val customPath: String? = null,
    val useCustom: Boolean = false,
    val cleared: Boolean = false,
) {
    fun shownOpacity(): Int = opacityPercent.coerceIn(MIN_OPACITY, MAX_OPACITY)

    fun opacityFraction(): Float = shownOpacity() / 100f

    companion object {
        const val MIN_OPACITY = 5
        const val MAX_OPACITY = 50
        const val DEFAULT_OPACITY = 15
    }
}

class WatermarkPreferences(private val context: Context) {
    val settings: Flow<WatermarkSettings> = context.watermarkStore.data.map { prefs ->
        WatermarkSettings(
            enabled = prefs[Enabled] ?: true,
            opacityPercent = prefs[Opacity] ?: WatermarkSettings.DEFAULT_OPACITY,
            fit = WatermarkFit.fromStored(prefs[Fit]),
            themeImageId = prefs[ThemeImage],
            customPath = prefs[ImagePath],
            useCustom = prefs[UseCustom] ?: false,
            cleared = prefs[Cleared] ?: false,
        )
    }

    suspend fun setEnabled(enabled: Boolean) {
        context.watermarkStore.edit { prefs -> prefs[Enabled] = enabled }
    }

    suspend fun setOpacity(percent: Int) {
        val stored = percent.coerceIn(WatermarkSettings.MIN_OPACITY, WatermarkSettings.MAX_OPACITY)
        context.watermarkStore.edit { prefs -> prefs[Opacity] = stored }
    }

    suspend fun setFit(fit: WatermarkFit) {
        context.watermarkStore.edit { prefs -> prefs[Fit] = fit.name }
    }

    suspend fun setImage(uri: Uri) = withContext(Dispatchers.IO) {
        val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
        val dest = File(directory(), "custom.${extension(mime)}")
        val copied = context.contentResolver.openInputStream(uri)?.use { input ->
            dest.outputStream().use { input.copyTo(it) }
            true
        } ?: false
        if (!copied) return@withContext
        directory().listFiles()?.forEach { file ->
            if (file.absolutePath != dest.absolutePath) file.delete()
        }
        context.watermarkStore.edit { prefs ->
            prefs[ImagePath] = dest.absolutePath
            prefs[UseCustom] = true
            prefs[Cleared] = false
        }
    }

    suspend fun selectCustom() {
        context.watermarkStore.edit { prefs ->
            if (prefs[ImagePath].isNullOrBlank()) return@edit
            prefs[UseCustom] = true
            prefs[Cleared] = false
        }
    }

    suspend fun selectThemeImage(id: String) {
        context.watermarkStore.edit { prefs ->
            prefs[UseCustom] = false
            prefs[Cleared] = false
            prefs[ThemeImage] = id
        }
    }

    suspend fun clearSelection() {
        context.watermarkStore.edit { prefs ->
            prefs[UseCustom] = false
            prefs[Cleared] = true
            prefs.remove(ThemeImage)
        }
    }

    suspend fun removeCustom() = withContext(Dispatchers.IO) {
        var path: String? = null
        context.watermarkStore.edit { prefs ->
            path = prefs[ImagePath]
            prefs.remove(ImagePath)
            if (prefs[UseCustom] == true) {
                prefs[UseCustom] = false
                prefs[Cleared] = true
                prefs.remove(ThemeImage)
            }
        }
        path?.let { File(it).delete() }
    }

    /**
     * A theme with a default picture was selected while the watermark is on.
     * That picture becomes current and the strength returns to 15%.
     */
    suspend fun useThemeDefault(id: String) {
        val enabled = context.watermarkStore.data.map { it[Enabled] ?: true }.first()
        if (!enabled) return
        context.watermarkStore.edit { prefs ->
            prefs[Opacity] = WatermarkSettings.DEFAULT_OPACITY
            prefs[UseCustom] = false
            prefs[Cleared] = false
            prefs[ThemeImage] = id
        }
    }

    private fun directory(): File = File(context.filesDir, "watermark").apply { mkdirs() }

    private fun extension(mime: String): String = when (mime) {
        "image/png" -> "png"
        "image/webp" -> "webp"
        "image/gif" -> "gif"
        else -> "jpg"
    }

    private companion object {
        val Enabled = booleanPreferencesKey("enabled")
        val Opacity = intPreferencesKey("opacity")
        val Fit = stringPreferencesKey("fit")
        val ImagePath = stringPreferencesKey("image_path")
        val ThemeImage = stringPreferencesKey("theme_image")
        val UseCustom = booleanPreferencesKey("use_custom")
        val Cleared = booleanPreferencesKey("cleared")
    }
}
