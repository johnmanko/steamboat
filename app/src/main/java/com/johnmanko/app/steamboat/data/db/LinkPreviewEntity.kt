package com.johnmanko.app.steamboat.data.db

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index

@Entity(
    tableName = "link_previews",
    primaryKeys = ["messageId", "url"],
    indices = [Index(value = ["fetchedAt"])],
    foreignKeys = [
        ForeignKey(
            entity = MessageEntity::class,
            parentColumns = ["id"],
            childColumns = ["messageId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class LinkPreviewEntity(
    val messageId: Long,
    val url: String,
    val title: String,
    val description: String,
    val imageUrl: String,
    val fetchedAt: Long,
)
