package com.johnmanko.app.steamboat.data.themes

import androidx.compose.ui.graphics.Color
import com.johnmanko.app.steamboat.ui.theme.GoghPalette
import com.johnmanko.app.steamboat.ui.theme.SlateGray
import com.johnmanko.app.steamboat.ui.theme.ThemeWash
import com.johnmanko.app.steamboat.ui.theme.contrastInk
import com.johnmanko.app.steamboat.ui.theme.contrastRatio
import com.johnmanko.app.steamboat.ui.theme.materialScheme
import com.johnmanko.app.steamboat.ui.theme.readableWith
import com.johnmanko.app.steamboat.ui.theme.rendered
import com.johnmanko.app.steamboat.ui.theme.textCandidates
import com.johnmanko.app.steamboat.ui.theme.onContent
import com.johnmanko.app.steamboat.ui.theme.toPastel
import com.johnmanko.app.steamboat.ui.theme.themeColor
import com.johnmanko.app.steamboat.ui.theme.themeWash
import com.johnmanko.app.steamboat.ui.theme.withContrastText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.max
import kotlin.math.min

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
    fun everyThemeAndBackgroundKeepsPageTextReadable() {
        val bundle = ThemeBundleJson.parse(bundledAsset())
        val failures = mutableListOf<String>()
        for (spec in bundle.themes) {
            val palette = spec.toTestPalette()
            val pastel = palette.toPastel()
            if (contrastRatio(pastel.onOutgoing, pastel.outgoing) < 4.5f) {
                failures += "${spec.name} outgoing bubble"
            }
            if (contrastRatio(pastel.onIncoming, pastel.incoming) < 4.5f) {
                failures += "${spec.name} incoming bubble"
            }
            pastel.avatars.forEachIndexed { index, color ->
                if (contrastRatio(color.onContent(), color) < 4.5f) {
                    failures += "${spec.name} avatar $index"
                }
            }
            val candidates = palette.textCandidates()
            for (render in BackgroundRender.entries) {
                val wash = palette.themeWash().rendered(render).readableWith(candidates)
                val ink = palette.contrastInk(wash)
                val scheme = palette.materialScheme().withContrastText(wash, candidates)
                val stops = listOf(wash.top, wash.middle, wash.bottom)
                val inkWorst = stops.minOf { contrastRatio(ink, it) }
                val quietWorst = stops.minOf { contrastRatio(scheme.onSurfaceVariant, it) }
                val accentWorst = stops.minOf { contrastRatio(scheme.primary, it) }
                if (inkWorst < 4.5f || quietWorst < 4.5f || accentWorst < 4.5f) {
                    failures += "${spec.name} ${render.name} ink=$inkWorst quiet=$quietWorst accent=$accentWorst"
                }
            }
        }
        assertEquals(emptyList<String>(), failures)
    }

    @Test
    fun theBlendSwapsTheBackgroundWithTheBrightColor() {
        val purple = Color(0xFF08144B)
        val pink = Color(0xFFFF0BC4)
        val wash = palette(purple, Color(0xFFD2D4DB), pink).themeWash()
        assertEquals(purple, wash.top)
        val towardPink = wash.middle.red - wash.top.red
        val towardPinkFromBottom = wash.bottom.red - wash.middle.red
        assertTrue(towardPink < towardPinkFromBottom)
        val page = wash.readableWith(palette(purple, Color(0xFFD2D4DB), pink).textCandidates())
        assertEquals(purple, page.top)
        assertTrue(page.bottom.red > page.bottom.green)
        assertTrue(page.bottom.red > page.bottom.blue)
        val ink = palette(purple, Color(0xFFD2D4DB), pink).contrastInk(page)
        assertTrue(contrastRatio(ink, page.top) >= 4.5f)
        assertTrue(contrastRatio(ink, page.bottom) >= 4.5f)
    }

    @Test
    fun aGrayCursorIsReplacedByAQuietPaletteColor() {
        val bundle = ThemeBundleJson.parse(bundledAsset())
        val dracula = bundle.themes.first { it.name == "Dracula" }.toTestPalette().themeWash()
        assertTrue(dracula.bottom.blue > dracula.bottom.red)
        assertTrue(dracula.bottom.blue > dracula.bottom.green)
        val forest = bundle.themes.first { it.name == "Gruvbox Dark Medium Forest" }.toTestPalette().themeWash()
        assertTrue(forest.bottom.green > forest.bottom.red)
        assertTrue(forest.bottom.green > forest.bottom.blue)

        val gray = mutableListOf<String>()
        for (spec in bundle.themes) {
            val palette = spec.toTestPalette()
            val colorful = palette.ansi.drop(1).take(6).any { spread(it) >= 0.25f }
            if (colorful && spread(palette.themeWash().bottom) < 0.08f) gray += spec.name
        }
        assertEquals(emptyList<String>(), gray)
    }

    @Test
    fun winterWonderlandAvatarsKeepThePaletteColors() {
        val winter = ThemeBundleJson.parse(bundledAsset()).themes
            .first { it.id == "WinterWonderland" }
            .toTestPalette()
        val source = winter.ansi.drop(1).take(6)
        val avatars = winter.toPastel().avatars
        assertTrue(avatars.size > source.size)
        avatars.forEach { avatar ->
            val nearest = source.minBy { hueGap(avatar, it) }
            assertTrue(hueGap(avatar, nearest) <= 12f)
            assertTrue(spread(avatar) > 0.22f)
        }
    }

    private fun ThemeSpec.toTestPalette() = GoghPalette(
        id = id,
        name = name,
        background = themeColor(background),
        foreground = themeColor(foreground),
        cursor = themeColor(cursor),
        ansi = colors.map(::themeColor),
        previewOutgoing = previewOutgoing,
        previewIncoming = previewIncoming,
    )

    private fun bundledAsset(): String {
        val file = listOf(
            File("src/main/assets/themes/bundled.json"),
            File("app/src/main/assets/themes/bundled.json"),
        ).first { it.exists() }
        return file.readText()
    }

    private fun palette(background: Color, foreground: Color, cursor: Color = foreground) = GoghPalette(
        id = "sample",
        name = "Sample",
        background = background,
        foreground = foreground,
        cursor = cursor,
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

    private fun spread(color: Color): Float =
        max(color.red, max(color.green, color.blue)) - min(color.red, min(color.green, color.blue))

    private fun hueGap(first: Color, second: Color): Float {
        val gap = kotlin.math.abs(hueOf(first) - hueOf(second))
        return min(gap, 360f - gap)
    }

    private fun hueOf(color: Color): Float {
        val highest = max(color.red, max(color.green, color.blue))
        val lowest = min(color.red, min(color.green, color.blue))
        val span = highest - lowest
        if (span == 0f) return 0f
        val sector = when (highest) {
            color.red -> ((color.green - color.blue) / span).mod(6f)
            color.green -> ((color.blue - color.red) / span) + 2f
            else -> ((color.red - color.green) / span) + 4f
        }
        return sector * 60f
    }
}
