package com.johnmanko.app.steamboat.data.links

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubePreviewTest {
    @Test
    fun aWatchLinkBecomesAnOEmbedRequest() {
        assertEquals(
            "https://www.youtube.com/oembed?url=https%3A%2F%2Fwww.youtube.com%2Fwatch%3Fv%3DdQw4w9WgXcQ&format=json",
            youtubeOEmbedUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ&list=abc"),
        )
    }

    @Test
    fun shortHostsAndShortsUseTheSameVideo() {
        val expected = youtubeOEmbedUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ")
        assertEquals(expected, youtubeOEmbedUrl("https://youtu.be/dQw4w9WgXcQ?t=43"))
        assertEquals(expected, youtubeOEmbedUrl("https://m.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertEquals(expected, youtubeOEmbedUrl("https://www.youtube.com/shorts/dQw4w9WgXcQ"))
        assertEquals(expected, youtubeOEmbedUrl("https://www.youtube.com/embed/dQw4w9WgXcQ"))
        assertEquals(expected, youtubeOEmbedUrl("https://music.youtube.com/watch?v=dQw4w9WgXcQ"))
    }

    @Test
    fun aChannelPageIsNotAVideo() {
        assertNull(youtubeOEmbedUrl("https://www.youtube.com/@RickAstleyYT"))
        assertNull(youtubeOEmbedUrl("https://example.com/watch?v=dQw4w9WgXcQ"))
        assertFalse(isYouTubeVideo("https://www.youtube.com/"))
    }

    @Test
    fun oEmbedJsonBecomesACard() {
        val json = """
            {"title":"Rick Astley - Never Gonna Give You Up","author_name":"Rick Astley","thumbnail_url":"https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg","html":"\u003ciframe title=\u0022Rick\u0022\u003e"}
        """.trimIndent()
        val preview = parseYouTubeOEmbed(json)
        assertEquals("Rick Astley - Never Gonna Give You Up", preview?.title)
        assertEquals("Rick Astley", preview?.description)
        assertEquals("https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg", preview?.imageUrl)
    }

    @Test
    fun aDocumentWithoutATitleHasNoCard() {
        assertNull(parseYouTubeOEmbed("""{"author_name":"Rick Astley"}"""))
    }

    @Test
    fun anXPostUsesTheAuthorAndTheText() {
        val json = """
            {"author_name":"jack","html":"<blockquote><p lang=\"en\">just setting up my twttr</p></blockquote>"}
        """.trimIndent()
        val preview = parseOEmbed(json)
        assertEquals("jack", preview?.title)
        assertEquals("just setting up my twttr", preview?.description)
        assertNull(preview?.imageUrl)
    }
}
