package com.johnmanko.app.steamboat.ui.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassLookSupportTest {
    @Test
    fun olderAndroidDoesNotSupportBackdropBlur() {
        assertFalse(glassLookSupported(sdkInt = 29, sdkIntFull = 0))
        assertFalse(glassLookSupported(sdkInt = 36, sdkIntFull = 3_600_000))
        assertFalse(glassLookSupported(sdkInt = 37, sdkIntFull = 3_700_000))
        assertFalse(glassLookSupported(sdkInt = 37, sdkIntFull = 3_700_001))
    }

    @Test
    fun api372AndLaterSupportBackdropBlur() {
        assertTrue(glassLookSupported(sdkInt = 37, sdkIntFull = 3_700_002))
        assertTrue(glassLookSupported(sdkInt = 38, sdkIntFull = 3_800_000))
    }
}
