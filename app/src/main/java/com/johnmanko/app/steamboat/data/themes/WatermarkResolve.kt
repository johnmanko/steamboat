package com.johnmanko.app.steamboat.data.themes

import com.johnmanko.app.steamboat.data.prefs.WatermarkSettings

sealed interface ResolvedWatermark {
    data object None : ResolvedWatermark

    data class Asset(val asset: String) : ResolvedWatermark

    data class File(val path: String) : ResolvedWatermark
}

fun resolveWatermark(settings: WatermarkSettings, watermarks: List<ThemeWatermark>): ResolvedWatermark {
    if (settings.useCustom) {
        val path = settings.customPath
        if (!path.isNullOrBlank()) return ResolvedWatermark.File(path)
    }
    if (settings.cleared) return ResolvedWatermark.None
    val chosen = watermarks.firstOrNull { it.id == settings.themeImageId }
        ?: watermarks.firstOrNull { settings.themeImageId == null && it.default }
    return if (chosen == null) ResolvedWatermark.None else ResolvedWatermark.Asset(chosen.asset)
}
