package com.johnmanko.app.steamboat.data.links

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DirectPreviewTest {
    @Test
    fun anXStatusUsesTheTwitterOEmbedEndpoint() {
        assertEquals(
            "https://api.twitter.com/1/statuses/oembed.json?omit_script=true&url=https%3A%2F%2Fx.com%2Fjack%2Fstatus%2F20",
            xOEmbedUrl("https://x.com/jack/status/20?s=20"),
        )
        assertEquals(
            "https://api.twitter.com/1/statuses/oembed.json?omit_script=true&url=https%3A%2F%2Ftwitter.com%2Fjack%2Fstatus%2F20",
            xOEmbedUrl("https://mobile.twitter.com/jack/status/20"),
        )
        assertNull(xOEmbedUrl("https://x.com/jack"))
    }

    @Test
    fun aRumbleVideoUsesTheRumbleOEmbedEndpoint() {
        val page = "https://rumble.com/v7fns6m-lofi-house.html"
        assertEquals(
            "https://rumble.com/api/Media/oembed.json?url=https%3A%2F%2Frumble.com%2Fv7fns6m-lofi-house.html",
            rumbleOEmbedUrl(page),
        )
        assertTrue(rumbleOEmbedUrl("https://rumble.com/embed/v7dhf94/")!!.contains("embed"))
        assertNull(rumbleOEmbedUrl("https://rumble.com/c/LofiGirl"))
    }

    @Test
    fun gabFacebookAndInstagramAreRequestedFromThePage() {
        assertTrue(silentPreview("https://gab.com/a") is SilentPreview.OpenGraph)
        assertTrue(silentPreview("https://www.facebook.com/facebook") is SilentPreview.OpenGraph)
        assertTrue(silentPreview("https://www.instagram.com/p/BwwA0oSFh0_/") is SilentPreview.OpenGraph)
        assertTrue(silentPreview("https://fb.watch/abc") is SilentPreview.OpenGraph)
        assertNull(silentPreview("https://example.com/watch?v=dQw4w9WgXcQ"))
    }
}
