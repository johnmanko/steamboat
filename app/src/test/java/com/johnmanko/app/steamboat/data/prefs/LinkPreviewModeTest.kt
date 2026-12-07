package com.johnmanko.app.steamboat.data.prefs

import org.junit.Assert.assertEquals
import org.junit.Test

class LinkPreviewModeTest {
    @Test
    fun aNewInstallLeavesPreviewsOff() {
        assertEquals(LinkPreviewMode.NEVER, LinkPreviewMode.fromStored(null))
        assertEquals(LinkPreviewMode.ASK, LinkPreviewMode.fromStored("ASK"))
        assertEquals(LinkPreviewMode.ALWAYS, LinkPreviewMode.fromStored("ALWAYS"))
    }

    @Test
    fun aNewInstallOpensLinksInTheBrowser() {
        assertEquals(LinkTapAction.OPEN, LinkTapAction.fromStored(null))
        assertEquals(LinkTapAction.COPY, LinkTapAction.fromStored("COPY"))
        assertEquals(LinkTapAction.ASK, LinkTapAction.fromStored("ASK"))
    }
}
