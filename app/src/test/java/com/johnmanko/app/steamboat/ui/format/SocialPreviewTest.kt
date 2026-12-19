package com.johnmanko.app.steamboat.ui.format

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SocialPreviewTest {
    @Test
    fun openGraphTagsBecomeAPreview() {
        val html = """
            <html><head>
            <meta property="og:title" content="Bakery &amp; Co">
            <meta property="og:description" content="A slice is waiting">
            <meta property="og:image" content="https://example.com/slice.jpg">
            </head></html>
        """.trimIndent()
        val preview = parseSocialPreview(html)
        assertEquals("Bakery & Co", preview?.title)
        assertEquals("A slice is waiting", preview?.description)
        assertEquals("https://example.com/slice.jpg", preview?.imageUrl)
    }

    @Test
    fun aPageTitleIsUsedWhenOpenGraphIsMissing() {
        val html = "<html><head><title>Example Domain</title><meta name=\"description\" content=\"An example\"></head></html>"
        val preview = parseSocialPreview(html)
        assertEquals("Example Domain", preview?.title)
        assertEquals("An example", preview?.description)
        assertNull(preview?.imageUrl)
    }

    @Test
    fun openGraphIgnoresABarePageTitle() {
        val html = "<html><head><title>Facebook</title></head></html>"
        assertNull(parseOpenGraph(html))
        assertEquals("Facebook", parseSocialPreview(html)?.title)
    }

    @Test
    fun aPageWithoutATitleOrDescriptionHasNoPreview() {
        assertNull(parseSocialPreview("<html><body>Hello</body></html>"))
    }

    @Test
    fun anEmptyMetaValueDoesNotHideTheRealTitle() {
        val html = """
            <meta name="keywords" content="">
            <meta property="og:title" content="Republican midterm losses">
            <meta property="og:description" content="A Yahoo article">
        """.trimIndent()
        val preview = parseSocialPreview(html)
        assertEquals("Republican midterm losses", preview?.title)
        assertEquals("A Yahoo article", preview?.description)
    }

    @Test
    fun numericEntitiesInTheDescriptionBecomeCharacters() {
        val html = """<meta property="og:description" content="JD Vance&#x27;s speech">"""
        assertEquals("JD Vance's speech", parseSocialPreview(html)?.description)
    }
}
