package com.johnmanko.app.steamboat.data.links

import com.johnmanko.app.steamboat.data.db.LinkPreviewEntity
import com.johnmanko.app.steamboat.data.prefs.LinkPreviewMode
import com.johnmanko.app.steamboat.ui.format.SocialPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LinkPreviewStoreTest {
    @Test
    fun theNeverNoticeWaitsUntilALinkHasNotBeenFetched() {
        val saved = setOf("https://www.yahoo.com/a")
        assertFalse(
            showPreviewDisabledNotice(
                LinkPreviewMode.NEVER,
                listOf("https://www.yahoo.com/a"),
                saved,
            ),
        )
        assertTrue(
            showPreviewDisabledNotice(
                LinkPreviewMode.NEVER,
                listOf("https://www.yahoo.com/a", "https://example.com"),
                saved,
            ),
        )
        assertFalse(
            showPreviewDisabledNotice(
                LinkPreviewMode.ASK,
                listOf("https://example.com"),
                emptySet(),
            ),
        )
        assertFalse(
            showPreviewDisabledNotice(
                LinkPreviewMode.NEVER,
                listOf("https://www.youtube.com/watch?v=dQw4w9WgXcQ"),
                emptySet(),
            ),
        )
    }

    @Test
    fun anEmptyYouTubePreviewIsFetchedAgain() = runBlocking {
        val records = MemoryPreviews()
        val url = "https://youtu.be/dQw4w9WgXcQ"
        records.upsert(row(7, url, ""))
        var fetches = 0
        val store = LinkPreviewStore(records) {
            fetches++
            SocialPreview("Never Gonna Give You Up", "Rick Astley", "https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg")
        }

        store.ensure(7, url)

        assertEquals(1, fetches)
        assertEquals("Never Gonna Give You Up", records.find(7, url)?.title)
    }

    @Test
    fun aSavedPreviewIsNotFetchedAgain() = runBlocking {
        val records = MemoryPreviews()
        records.upsert(row(7, "https://example.com", "Example"))
        var fetches = 0
        val store = LinkPreviewStore(records) {
            fetches++
            SocialPreview("Other", "", null)
        }

        store.ensure(7, "https://example.com")

        assertEquals(0, fetches)
        assertEquals("Example", records.find(7, "https://example.com")?.title)
    }

    @Test
    fun aFetchedCardIsSavedOnThatMessage() = runBlocking {
        val records = MemoryPreviews()
        val store = LinkPreviewStore(records) {
            SocialPreview("Republican midterm losses", "A Yahoo article", "https://img.example/a.jpg")
        }

        store.ensure(4, "https://www.yahoo.com/news/a")

        val saved = records.find(4, "https://www.yahoo.com/news/a")
        assertEquals("Republican midterm losses", saved?.title)
        assertEquals("A Yahoo article", saved?.description)
        assertEquals("https://img.example/a.jpg", saved?.imageUrl)
        assertNull(records.find(9, "https://www.yahoo.com/news/a"))
    }

    @Test
    fun aPageWithoutACardIsRememberedSoItIsNotFetchedAgain() = runBlocking {
        val records = MemoryPreviews()
        var fetches = 0
        val store = LinkPreviewStore(records) {
            fetches++
            null
        }

        store.ensure(4, "https://example.com")
        store.ensure(4, "https://example.com")

        assertEquals(1, fetches)
        assertEquals("", records.find(4, "https://example.com")?.title)
        assertNull(records.find(4, "https://example.com")?.toSocialPreview())
    }

    @Test
    fun aFailedFetchIsLeftUnsavedSoItCanBeTriedAgain() = runBlocking {
        val records = MemoryPreviews()
        var fetches = 0
        val store = LinkPreviewStore(records) {
            fetches++
            if (fetches == 1) throw IllegalStateException("offline")
            SocialPreview("Example", "", null)
        }

        store.ensure(4, "https://example.com")
        assertNull(records.find(4, "https://example.com"))
        store.ensure(4, "https://example.com")

        assertEquals(2, fetches)
        assertEquals("Example", records.find(4, "https://example.com")?.title)
    }

    @Test
    fun purgeRemovesEverySavedPreview() = runBlocking {
        val records = MemoryPreviews()
        records.upsert(row(1, "https://a.example", "A"))
        records.upsert(row(2, "https://b.example", "B"))
        val store = LinkPreviewStore(records) { null }

        store.purge()

        assertNull(records.find(1, "https://a.example"))
        assertNull(records.find(2, "https://b.example"))
    }

    @Test
    fun expiredPreviewsAreDeletedAndAPreviewFetchedAtTheCutoffStays() = runBlocking {
        val records = MemoryPreviews()
        val now = 1_781_000_000_000L
        val age = PreviewAge(4, PreviewAgeUnit.DAY)
        val cutoff = age.cutoffMillis(now, java.time.ZoneOffset.UTC)
        records.upsert(row(1, "https://old.example", "Old", fetchedAt = cutoff - 1))
        records.upsert(row(2, "https://kept.example", "Kept", fetchedAt = cutoff))
        val store = LinkPreviewStore(
            records = records,
            fetch = { null },
            now = { now },
            zone = { java.time.ZoneOffset.UTC },
        )

        store.deleteExpired(null)
        assertEquals("Old", records.find(1, "https://old.example")?.title)
        store.deleteExpired(age)

        assertNull(records.find(1, "https://old.example"))
        assertEquals("Kept", records.find(2, "https://kept.example")?.title)
    }

    @Test
    fun aFetchedPreviewRecordsWhenItWasFetched() = runBlocking {
        val records = MemoryPreviews()
        val store = LinkPreviewStore(records, now = { 42L }) { SocialPreview("Example", "", null) }

        store.ensure(4, "https://example.com")

        assertEquals(42L, records.find(4, "https://example.com")?.fetchedAt)
    }

    private fun row(messageId: Long, url: String, title: String, fetchedAt: Long = 0) = LinkPreviewEntity(
        messageId = messageId,
        url = url,
        title = title,
        description = "",
        imageUrl = "",
        fetchedAt = fetchedAt,
    )

    private class MemoryPreviews : LinkPreviewRecords {
        private val rows = MutableStateFlow<List<LinkPreviewEntity>>(emptyList())

        override fun observe(messageId: Long): Flow<List<LinkPreviewEntity>> =
            rows.map { saved -> saved.filter { it.messageId == messageId } }

        override suspend fun find(messageId: Long, url: String): LinkPreviewEntity? =
            rows.value.firstOrNull { it.messageId == messageId && it.url == url }

        override suspend fun upsert(preview: LinkPreviewEntity) {
            rows.value = rows.value.filterNot { it.messageId == preview.messageId && it.url == preview.url } + preview
        }

        override suspend fun deleteFetchedBefore(cutoff: Long) {
            rows.value = rows.value.filterNot { it.fetchedAt < cutoff }
        }

        override suspend fun deleteAll() {
            rows.value = emptyList()
        }
    }
}
