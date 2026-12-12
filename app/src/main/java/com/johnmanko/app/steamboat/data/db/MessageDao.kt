package com.johnmanko.app.steamboat.data.db

import androidx.paging.PagingSource
import androidx.room3.Dao
import androidx.room3.DaoReturnTypeConverters
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.paging.PagingSourceDaoReturnTypeConverter
import kotlinx.coroutines.flow.Flow

@Dao
@DaoReturnTypeConverters(PagingSourceDaoReturnTypeConverter::class)
interface MessageDao {
    @Query(
        """
        SELECT * FROM messages
        WHERE conversationId = :conversationId AND reactionOf IS NULL
        ORDER BY sentAt DESC, id DESC
        """,
    )
    fun paging(conversationId: Long): PagingSource<Int, MessageEntity>

    @Query(
        """
        SELECT * FROM messages
        WHERE conversationId = :conversationId AND pinnedAt > 0 AND reactionOf IS NULL
        ORDER BY pinnedAt DESC
        """,
    )
    fun observePinned(conversationId: Long): Flow<List<MessageEntity>>

    @Query("UPDATE messages SET pinnedAt = :pinnedAt, pinNote = :pinNote WHERE id = :id")
    suspend fun setPinned(id: Long, pinnedAt: Long, pinNote: String)

    @Query(
        """
        SELECT messages.id AS id,
               messages.conversationId AS conversationId,
               messages.body AS body,
               messages.sentAt AS sentAt,
               conversations.title AS title,
               conversations.address AS address,
               conversations.matchKey AS matchKey,
               messages.mediaPath AS mediaPath,
               messages.mediaMime AS mediaMime,
               messages.attachments AS attachments,
               conversations.photoUri AS photoUri,
               messages.pinNote AS note,
               (conversations.contactLookupKey IS NOT NULL) AS linked
        FROM messages
        INNER JOIN conversations ON conversations.id = messages.conversationId
        WHERE messages.reactionOf IS NULL
          AND (
            messages.body LIKE '%' || :query || '%' ESCAPE '\'
            OR messages.pinNote LIKE '%' || :query || '%' ESCAPE '\'
          )
        ORDER BY messages.sentAt DESC, messages.id DESC
        """,
    )
    fun search(query: String): PagingSource<Int, MessageSearchHit>

    @Query(
        """
        SELECT messages.id AS id,
               messages.conversationId AS conversationId,
               messages.body AS body,
               messages.sentAt AS sentAt,
               conversations.title AS title,
               conversations.address AS address,
               conversations.matchKey AS matchKey,
               messages.mediaPath AS mediaPath,
               messages.mediaMime AS mediaMime,
               messages.attachments AS attachments,
               conversations.photoUri AS photoUri,
               messages.pinNote AS note,
               (conversations.contactLookupKey IS NOT NULL) AS linked
        FROM messages
        INNER JOIN conversations ON conversations.id = messages.conversationId
        WHERE messages.reactionOf IS NULL
          AND (
            :query = ''
            OR messages.body LIKE '%' || :query || '%' ESCAPE '\'
            OR messages.pinNote LIKE '%' || :query || '%' ESCAPE '\'
          )
          AND (:pinnedOnly = 0 OR messages.pinnedAt > 0)
          AND (
            :media = 0
            OR messages.mediaMime LIKE 'image/%'
            OR messages.mediaMime LIKE 'video/%'
            OR messages.mediaMime LIKE 'audio/%'
            OR (
              messages.mediaPath IS NOT NULL
              AND (messages.mediaMime IS NULL OR messages.mediaMime = '')
            )
            OR messages.attachments LIKE 'image/%'
            OR messages.attachments LIKE '%' || char(10) || 'image/%'
            OR messages.attachments LIKE 'video/%'
            OR messages.attachments LIKE '%' || char(10) || 'video/%'
            OR messages.attachments LIKE 'audio/%'
            OR messages.attachments LIKE '%' || char(10) || 'audio/%'
          )
        ORDER BY
            CASE WHEN :pinnedOnly = 1 THEN messages.pinnedAt ELSE 0 END DESC,
            messages.sentAt DESC,
            messages.id DESC
        """,
    )
    fun searchFiltered(
        query: String,
        pinnedOnly: Int,
        media: Int,
    ): PagingSource<Int, MessageSearchHit>

    @Query(
        """
        SELECT * FROM messages
        WHERE conversationId = :conversationId AND reactionOf IS NULL
        ORDER BY sentAt DESC, id DESC
        LIMIT :limit
        """,
    )
    suspend fun latest(conversationId: Long, limit: Int): List<MessageEntity>

    @Query(
        """
        SELECT * FROM messages
        WHERE reactionOf IS NULL
          AND (
            body LIKE 'Loved %'
            OR body LIKE 'Liked %'
            OR body LIKE 'Disliked %'
            OR body LIKE 'Laughed at %'
            OR body LIKE 'Emphasized %'
            OR body LIKE 'Questioned %'
            OR body LIKE 'Removed %'
            OR body LIKE 'Reacted %'
            OR body LIKE '% to "%' OR body LIKE '% to “%'
            OR body LIKE '% to an image'
            OR body LIKE '% to a movie'
            OR body LIKE '% to an audio message'
          )
        ORDER BY sentAt ASC, id ASC
        """,
    )
    suspend fun looseReactions(): List<MessageEntity>

    @Query("UPDATE messages SET reactionOf = :targetId, seen = :seen WHERE id = :id")
    suspend fun hideAsReaction(id: Long, targetId: Long, seen: Boolean)

    @Query(
        """
        SELECT reaction.id FROM messages AS reaction
        INNER JOIN messages AS target ON target.id = reaction.reactionOf
        WHERE target.conversationId = :conversationId AND reaction.seen = 0
        """,
    )
    suspend fun unseenReactionIds(conversationId: Long): List<Long>

    @Query("UPDATE messages SET seen = 1 WHERE id IN (:ids)")
    suspend fun markSeenByIds(ids: List<Long>)

    @Query(
        """
        SELECT * FROM messages
        WHERE conversationId = :conversationId AND reactionOf IS NULL
        """,
    )
    suspend fun visible(conversationId: Long): List<MessageEntity>

    @Insert
    suspend fun insert(message: MessageEntity): Long

    @Query("UPDATE messages SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String)

    @Query("SELECT * FROM messages WHERE status = :status ORDER BY sendAt ASC")
    suspend fun withStatus(status: String): List<MessageEntity>

    @Query(
        """
        UPDATE messages
        SET status = :sending, sentAt = :sentAt
        WHERE id = :id AND status = :scheduled AND sendAt <= :sentAt
        """,
    )
    suspend fun claimScheduled(id: Long, sending: String, scheduled: String, sentAt: Long): Int

    @Query(
        """
        UPDATE messages
        SET status = :sending, sentAt = :sentAt, sendAt = :sentAt
        WHERE id = :id AND status = :scheduled
        """,
    )
    suspend fun claimScheduledNow(id: Long, sending: String, scheduled: String, sentAt: Long): Int

    @Query("UPDATE messages SET sendAt = :sendAt WHERE id = :id AND status = :scheduled")
    suspend fun updateSendAt(id: Long, sendAt: Long, scheduled: String): Int

    @Query("UPDATE messages SET body = '' WHERE providerKey IN (:keys) AND body != ''")
    suspend fun blankBodies(keys: List<String>): Int

    @Query(
        """
        UPDATE messages
        SET body = :body,
            sentAt = :sentAt,
            status = :status,
            providerKey = :providerKey,
            mediaPath = :mediaPath,
            mediaMime = :mediaMime,
            attachments = :attachments
        WHERE id = :id
        """,
    )
    suspend fun replaceDownloaded(
        id: Long,
        body: String,
        sentAt: Long,
        status: String,
        providerKey: String,
        mediaPath: String?,
        mediaMime: String?,
        attachments: String?,
    )

    @Query("UPDATE messages SET providerKey = :providerKey WHERE id = :id AND providerKey IS NULL")
    suspend fun updateProviderKey(id: Long, providerKey: String)

    @Query("UPDATE messages SET seen = 1 WHERE conversationId = :conversationId AND seen = 0")
    suspend fun markSeen(conversationId: Long)

    @Query("SELECT * FROM messages WHERE id = :id")
    suspend fun get(id: Long): MessageEntity?

    @Query("SELECT id FROM messages WHERE providerKey = :providerKey LIMIT 1")
    suspend fun findByProviderKey(providerKey: String): Long?

    @Query(
        """
        SELECT providerKey FROM messages
        WHERE conversationId = :conversationId AND providerKey IS NOT NULL
        """,
    )
    suspend fun providerKeys(conversationId: Long): List<String>

    @Query(
        """
        SELECT * FROM messages
        WHERE conversationId = :conversationId
          AND outgoing = 0
          AND senderMatchKey IN (:matchKeys)
        """,
    )
    suspend fun fromSenders(conversationId: Long, matchKeys: List<String>): List<MessageEntity>

    @Query("DELETE FROM messages WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query(
        """
        SELECT id FROM messages
        WHERE conversationId = :conversationId
          AND outgoing = 1
          AND body = :body
          AND sentAt BETWEEN :start AND :end
          AND providerKey IS NULL
        LIMIT 1
        """,
    )
    suspend fun findOutgoingDuplicate(
        conversationId: Long,
        body: String,
        start: Long,
        end: Long,
    ): Long?
}
