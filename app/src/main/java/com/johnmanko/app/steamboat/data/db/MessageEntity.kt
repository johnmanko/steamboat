package com.johnmanko.app.steamboat.data.db

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.johnmanko.app.steamboat.domain.MessageAttachments
import com.johnmanko.app.steamboat.domain.PendingAttachment
import com.johnmanko.app.steamboat.domain.VCards

@Entity(
    tableName = "messages",
    foreignKeys = [
        ForeignKey(
            entity = ConversationEntity::class,
            parentColumns = ["id"],
            childColumns = ["conversationId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["conversationId", "sentAt"]),
        Index(value = ["providerKey"], unique = true),
        Index(value = ["conversationId", "seen"]),
        Index(value = ["reactionOf"]),
    ],
)
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val conversationId: Long,
    val body: String,
    val sentAt: Long,
    val outgoing: Boolean,
    val status: String,
    val seen: Boolean,
    val providerKey: String?,
    val mediaPath: String? = null,
    val mediaMime: String? = null,
    val attachments: String? = null,
    val senderMatchKey: String? = null,
    val pinnedAt: Long = 0,
    val pinNote: String = "",
    val reactionOf: Long? = null,
    val sendAt: Long = 0,
) {
    fun isPinned(): Boolean = pinnedAt > 0L

    fun hasPinNote(): Boolean = pinNote.isNotBlank()

    fun mediaParts(): List<PendingAttachment> {
        val stored = MessageAttachments.decode(attachments)
        if (stored.isNotEmpty()) return stored
        val path = mediaPath ?: return emptyList()
        return listOf(PendingAttachment(path, mediaMime ?: "image/jpeg"))
    }

    fun listSnippet(): String {
        if (body.isNotBlank()) return body
        val parts = mediaParts()
        return when {
            parts.any { it.isVideo } || mediaMime?.startsWith("video/") == true -> "Video"
            parts.any { it.isAudio } || mediaMime?.startsWith("audio/") == true -> "Audio"
            parts.any { it.isImage } || mediaMime?.startsWith("image/") == true -> "Photo"
            parts.any { it.isCard } || VCards.isCard(mediaMime) -> "Contact"
            parts.isNotEmpty() || !mediaPath.isNullOrBlank() -> "Photo"
            else -> ""
        }
    }
}
