package com.johnmanko.app.steamboat.data.db

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import com.johnmanko.app.steamboat.data.links.LinkPreviewRecords
import kotlinx.coroutines.flow.Flow

@Dao
interface LinkPreviewDao : LinkPreviewRecords {
    @Query("SELECT * FROM link_previews WHERE messageId = :messageId")
    override fun observe(messageId: Long): Flow<List<LinkPreviewEntity>>

    @Query("SELECT * FROM link_previews WHERE messageId = :messageId AND url = :url LIMIT 1")
    override suspend fun find(messageId: Long, url: String): LinkPreviewEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    override suspend fun upsert(preview: LinkPreviewEntity)

    @Query("DELETE FROM link_previews WHERE fetchedAt < :cutoff")
    override suspend fun deleteFetchedBefore(cutoff: Long)

    @Query("DELETE FROM link_previews")
    override suspend fun deleteAll()
}
