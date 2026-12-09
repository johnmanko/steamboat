package com.johnmanko.app.steamboat.data.prefs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WatermarkSettingsTest {
    @Test
    fun defaultsAreOnAtFivePercent() {
        val settings = WatermarkSettings()
        assertTrue(settings.enabled)
        assertEquals(5, settings.shownOpacity())
        assertEquals(0.05f, settings.opacityFraction())
        assertEquals(WatermarkFit.FIT, settings.fit)
        assertNull(settings.themeImageId)
        assertNull(settings.customPath)
        assertFalse(settings.useCustom)
        assertFalse(settings.cleared)
    }

    @Test
    fun opacityStaysBetweenFiveAndFifty() {
        assertEquals(5, WatermarkSettings(opacityPercent = 0).shownOpacity())
        assertEquals(50, WatermarkSettings(opacityPercent = 80).shownOpacity())
        assertEquals(0.5f, WatermarkSettings(opacityPercent = 50).opacityFraction())
    }

    @Test
    fun unknownFitFallsBackToFit() {
        assertEquals(WatermarkFit.FIT, WatermarkFit.fromStored(null))
        assertEquals(WatermarkFit.FIT, WatermarkFit.fromStored("stretch"))
        assertEquals(WatermarkFit.NONE, WatermarkFit.fromStored("NONE"))
        assertEquals(WatermarkFit.FILL, WatermarkFit.fromStored("FILL"))
    }
}
