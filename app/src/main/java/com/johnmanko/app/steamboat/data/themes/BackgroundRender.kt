package com.johnmanko.app.steamboat.data.themes

/**
 * How the page behind the app is drawn.
 * [COLOR_ONE] is the theme's own background color, and the first color of the blend.
 * [COLOR_TWO] is the palette color that complements the background, the other end of the blend.
 * [THEME] is the same solid as [COLOR_ONE].
 */
enum class BackgroundRender {
    NONE,
    GRADIENT,
    COLOR_ONE,
    COLOR_TWO,
    THEME,
    ;

    companion object {
        fun fromStored(value: String?): BackgroundRender? =
            entries.firstOrNull { it.name == value }
    }
}

/**
 * Gogh themes start on their own background color, which is the first solid choice.
 * Steamboat and Winter Wonderland start on the blend.
 * Holly Jolly starts on the second solid color.
 * System keeps the blend.
 */
fun defaultBackgroundRender(themeId: String?): BackgroundRender = when (themeId?.substringAfterLast('/')) {
    null -> BackgroundRender.GRADIENT
    "HollyJolly" -> BackgroundRender.COLOR_TWO
    "Steamboat", "WinterWonderland" -> BackgroundRender.GRADIENT
    else -> BackgroundRender.COLOR_ONE
}
