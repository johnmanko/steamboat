package com.johnmanko.app.steamboat.data.db

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index

@Entity(
    tableName = "message_reactions",
    primaryKeys = ["messageId", "senderKey"],
    foreignKeys = [
        ForeignKey(
            entity = MessageEntity::class,
            parentColumns = ["id"],
            childColumns = ["messageId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["sourceProviderKey"], unique = true)],
)
data class MessageReactionEntity(
    val messageId: Long,
    val senderKey: String,
    val emoji: String,
    val sourceProviderKey: String,
    val createdAt: Long,
)
