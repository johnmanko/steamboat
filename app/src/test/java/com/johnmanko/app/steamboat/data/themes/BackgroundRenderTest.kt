package com.johnmanko.app.steamboat.data.themes

import androidx.compose.ui.graphics.Color
import com.johnmanko.app.steamboat.ui.theme.GoghPalette
import com.johnmanko.app.steamboat.ui.theme.SlateGray
import com.johnmanko.app.steamboat.ui.theme.ThemeWash
import com.johnmanko.app.steamboat.ui.theme.contrastInk
import com.johnmanko.app.steamboat.ui.theme.contrastRatio
import com.johnmanko.app.steamboat.ui.theme.rendered
import com.johnmanko.app.steamboat.ui.theme.themeWash
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackgroundRenderTest {
    private val wash = ThemeWash(
        top = Color(0xFF112233),
        middle = Color(0xFF445566),
        bottom = Color(0xFF778899),
    )

    @Test
    fun goghThemesStartOnTheirOwnColor() {
        assertEquals(BackgroundRender.COLOR_ONE, defaultBackgroundRender("BlueMoonLight"))
        assertEquals(BackgroundRender.COLOR_ONE, defaultBackgroundRender("bundled/BlueMoonLight"))
        assertEquals(BackgroundRender.COLOR_ONE, defaultBackgroundRender("Dracula"))
    }

    @Test
    fun originalThemesUseTheChosenStart() {
        assertEquals(BackgroundRender.GRADIENT, defaultBackgroundRender("Steamboat"))
        assertEquals(BackgroundRender.COLOR_TWO, defaultBackgroundRender("bundled/HollyJolly"))
        assertEquals(BackgroundRender.GRADIENT, defaultBackgroundRender("WinterWonderland"))
        assertEquals(BackgroundRender.GRADIENT, defaultBackgroundRender(null))
    }

    @Test
    fun eachChoicePaintsTheColorItNames() {
        assertEquals(SlateGray, wash.rendered(BackgroundRender.NONE).middle)
        assertEquals(wash, wash.rendered(BackgroundRender.GRADIENT))
        assertEquals(wash.top, wash.rendered(BackgroundRender.COLOR_ONE).bottom)
        assertEquals(wash.bottom, wash.rendered(BackgroundRender.COLOR_TWO).top)
        assertEquals(wash.top, wash.rendered(BackgroundRender.THEME).bottom)
    }

    @Test
    fun theBlendIsTheThemeBackgroundAndASecondColorTheTextCanSitOn() {
        val background = Color(0xFF282A36)
        val foreground = Color(0xFFF8F8F2)
        val sample = palette(background, foreground)
        val wash = sample.themeWash()
        val ink = sample.contrastInk(ThemeWash(background, background, background))
        assertEquals(background, wash.top)
        assertTrue(contrastRatio(ink, wash.bottom) >= 4.5f)
        assertTrue(wash.bottom != background)

        val lightBackground = Color(0xFFF4F8FC)
        val lightText = Color(0xFF1B3A32)
        val lightSample = palette(lightBackground, lightText)
        val light = lightSample.themeWash()
        val lightInk = lightSample.contrastInk(ThemeWash(lightBackground, lightBackground, lightBackground))
        assertEquals(lightBackground, light.top)
        assertTrue(contrastRatio(lightInk, light.bottom) >= 4.5f)
    }

    private fun palette(background: Color, foreground: Color) = GoghPalette(
        id = "sample",
        name = "Sample",
        background = background,
        foreground = foreground,
        cursor = foreground,
        ansi = listOf(
            Color(0xFF21222C),
            Color(0xFFFF5555),
            Color(0xFF50FA7B),
            Color(0xFFF1FA8C),
            Color(0xFFBD93F9),
            Color(0xFFFF79C6),
            Color(0xFF8BE9FD),
            foreground,
        ),
        previewOutgoing = "Hello",
        previewIncoming = "Hi",
    )
}
