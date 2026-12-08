package com.johnmanko.app.steamboat.data.db

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageReactionDao {
    @Query(
        """
        SELECT message_reactions.messageId AS messageId,
               message_reactions.senderKey AS senderKey,
               message_reactions.emoji AS emoji,
               message_reactions.sourceProviderKey AS sourceProviderKey,
               message_reactions.createdAt AS createdAt
        FROM message_reactions
        INNER JOIN messages ON messages.id = message_reactions.messageId
        WHERE messages.conversationId = :conversationId
        ORDER BY message_reactions.createdAt ASC, message_reactions.senderKey ASC
        """,
    )
    fun observe(conversationId: Long): Flow<List<MessageReactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(reaction: MessageReactionEntity)

    @Query(
        """
        DELETE FROM message_reactions
        WHERE messageId = :messageId AND senderKey = :senderKey AND emoji = :emoji
        """,
    )
    suspend fun remove(messageId: Long, senderKey: String, emoji: String)

    @Query("DELETE FROM message_reactions WHERE sourceProviderKey = :sourceProviderKey")
    suspend fun removeBySource(sourceProviderKey: String)

    @Query(
        """
        SELECT * FROM message_reactions
        WHERE messageId = :messageId AND senderKey = :senderKey
        LIMIT 1
        """,
    )
    suspend fun find(messageId: Long, senderKey: String): MessageReactionEntity?
}
