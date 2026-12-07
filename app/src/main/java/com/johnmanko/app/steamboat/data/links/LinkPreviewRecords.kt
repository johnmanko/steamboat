package com.johnmanko.app.steamboat.data.links

import com.johnmanko.app.steamboat.data.db.LinkPreviewEntity
import kotlinx.coroutines.flow.Flow

interface LinkPreviewRecords {
    fun observe(messageId: Long): Flow<List<LinkPreviewEntity>>

    suspend fun find(messageId: Long, url: String): LinkPreviewEntity?

    suspend fun upsert(preview: LinkPreviewEntity)

    suspend fun deleteFetchedBefore(cutoff: Long)

    suspend fun deleteAll()
}
