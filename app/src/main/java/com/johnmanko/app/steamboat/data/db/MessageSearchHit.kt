package com.johnmanko.app.steamboat.data.db

import com.johnmanko.app.steamboat.domain.MessageAttachments
import com.johnmanko.app.steamboat.domain.VCards

data class MessageSearchHit(
    val id: Long,
    val conversationId: Long,
    val body: String,
    val sentAt: Long,
    val title: String,
    val address: String,
    val matchKey: String,
    val mediaPath: String? = null,
    val mediaMime: String? = null,
    val attachments: String? = null,
    val photoUri: String? = null,
    val note: String = "",
    val linked: Boolean = false,
) {
    /** Label for a hit whose body is empty, based on the media it carries. */
    fun blankMedia(): BlankMedia? {
        if (body.isNotBlank()) return null
        val mimes = MessageAttachments.decode(attachments).map { it.mime }.toMutableList()
        if (!mediaMime.isNullOrBlank()) mimes += mediaMime
        return when {
            mimes.any { it.startsWith("video/") } -> BlankMedia.Video
            mimes.any { it.startsWith("audio/") } -> BlankMedia.Audio
            mimes.any { it.startsWith("image/") } -> BlankMedia.Photo
            mimes.any { VCards.isCard(it) } -> BlankMedia.Contact
            mimes.isNotEmpty() || !mediaPath.isNullOrBlank() -> BlankMedia.Photo
            else -> null
        }
    }
}

enum class BlankMedia { Photo, Video, Audio, Contact }
