package com.johnmanko.app.steamboat.data.links

import com.johnmanko.app.steamboat.data.db.LinkPreviewEntity
import com.johnmanko.app.steamboat.data.prefs.LinkPreviewMode
import com.johnmanko.app.steamboat.ui.format.SocialPreview
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onStart

class LinkPreviewStore(
    private val records: LinkPreviewRecords,
    private val now: () -> Long = { System.currentTimeMillis() },
    private val zone: () -> ZoneId = { ZoneId.systemDefault() },
    private val age: suspend () -> PreviewAge? = { null },
    private val fetch: suspend (String) -> SocialPreview?,
) {
    fun observe(messageId: Long): Flow<List<LinkPreviewEntity>> =
        records.observe(messageId).onStart { deleteExpired(age()) }

    /** Fetches [url] once and saves the card on [messageId]. A saved row is never fetched again. */
    suspend fun ensure(messageId: Long, url: String) {
        val existing = records.find(messageId, url)
        if (existing != null && !(isYouTubeVideo(url) && existing.toSocialPreview() == null)) return
        val preview = try {
            fetch(url)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            return
        }
        records.upsert(
            LinkPreviewEntity(
                messageId = messageId,
                url = url,
                title = preview?.title.orEmpty(),
                description = preview?.description.orEmpty(),
                imageUrl = preview?.imageUrl.orEmpty(),
                fetchedAt = now(),
            ),
        )
    }

    /** Removes previews fetched before [age]. A missing age keeps every saved preview. */
    suspend fun deleteExpired(age: PreviewAge?) {
        val limit = age ?: return
        records.deleteFetchedBefore(limit.cutoffMillis(now(), zone()))
    }

    suspend fun purge() {
        records.deleteAll()
    }
}

/** The Never notice is for a message that still has a link with no saved preview. */
fun showPreviewDisabledNotice(mode: LinkPreviewMode, urls: List<String>, savedUrls: Set<String>): Boolean =
    mode == LinkPreviewMode.NEVER && urls.any { it !in savedUrls && !isSilentPreview(it) }

fun LinkPreviewEntity.toSocialPreview(): SocialPreview? {
    if (title.isBlank() && description.isBlank()) return null
    return SocialPreview(
        title = title,
        description = description,
        imageUrl = imageUrl.takeIf { it.isNotEmpty() },
    )
}
