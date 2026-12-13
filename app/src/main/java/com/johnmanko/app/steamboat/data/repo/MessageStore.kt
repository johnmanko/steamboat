package com.johnmanko.app.steamboat.data.repo

import android.util.Log
import androidx.room3.withWriteTransaction
import com.johnmanko.app.steamboat.data.db.ContactEntity
import com.johnmanko.app.steamboat.data.db.ConversationEntity
import com.johnmanko.app.steamboat.data.db.ConversationMemberEntity
import com.johnmanko.app.steamboat.data.db.DeletedMessageEntity
import com.johnmanko.app.steamboat.data.db.MessageEntity
import com.johnmanko.app.steamboat.data.db.MessageReactionEntity
import com.johnmanko.app.steamboat.data.db.SteamboatDatabase
import com.johnmanko.app.steamboat.domain.GroupPerson
import com.johnmanko.app.steamboat.domain.Groups
import com.johnmanko.app.steamboat.domain.MessageStatus
import com.johnmanko.app.steamboat.domain.ParsedSmsReaction
import com.johnmanko.app.steamboat.domain.PhoneNumbers
import com.johnmanko.app.steamboat.domain.ReactionAction
import com.johnmanko.app.steamboat.domain.ReactionCandidate
import com.johnmanko.app.steamboat.domain.SmsReactions
import com.johnmanko.app.steamboat.domain.updatedPinState
import com.johnmanko.app.steamboat.notify.ActiveConversation

data class ImportedSms(
    val providerKey: String,
    val address: String,
    val body: String,
    val sentAt: Long,
    val outgoing: Boolean,
    val seen: Boolean,
    val status: String,
    val mediaPath: String? = null,
    val mediaMime: String? = null,
)

/**
 * All message and thread writes go through here so snippet, unread, and contact
 * columns stay consistent. Reads that feed the UI are paged.
 */
class MessageStore(private val database: SteamboatDatabase) {
    private val contacts get() = database.contacts()
    private val conversations get() = database.conversations()
    private val members get() = database.members()
    private val messages get() = database.messages()
    private val reactions get() = database.reactions()
    private val deletedMessages get() = database.deletedMessages()

    fun observeConversation(id: Long) = conversations.observe(id)

    fun observeMembers(conversationId: Long) = members.observe(conversationId)

    fun observeMemberFaces(conversationId: Long) = members.observeFaces(conversationId)

    fun observeAllMemberFaces() = members.observeFaces()

    suspend fun phonesFor(lookupKey: String): List<ContactEntity> = contacts.phones(lookupKey)

    suspend fun memberAddresses(conversationId: Long): List<String> =
        members.list(conversationId).map { it.address }

    suspend fun listMembers(conversationId: Long): List<ConversationMemberEntity> =
        members.list(conversationId)

    fun conversationPaging() = conversations.paging()

    fun searchConversations(query: String) = conversations.search(query)

    fun contactPaging() = contacts.paging()

    fun searchContacts(query: String, digits: String) = contacts.search(query, digits)

    fun peoplePaging() = contacts.people()

    fun searchPeople(query: String, digits: String) = contacts.searchPeople(query, digits)

    suspend fun contactByMatchKey(matchKey: String) = contacts.findByMatchKey(matchKey)

    fun messagePaging(conversationId: Long) = messages.paging(conversationId)

    fun observePinned(conversationId: Long) = messages.observePinned(conversationId)

    fun observeReactions(conversationId: Long) = reactions.observe(conversationId)

    suspend fun setMessagePinned(messageId: Long, pinned: Boolean, note: String? = null) {
        val existing = messages.get(messageId) ?: return
        val next = updatedPinState(
            pinnedAt = existing.pinnedAt,
            note = existing.pinNote,
            pinned = pinned,
            replacementNote = note,
            now = System.currentTimeMillis(),
        )
        messages.setPinned(messageId, next.pinnedAt, next.note)
    }

    suspend fun setMessageNote(messageId: Long, note: String) {
        val existing = messages.get(messageId) ?: return
        messages.setPinned(messageId, existing.pinnedAt, note.trim())
    }

    fun searchMessages(query: String) = messages.search(query)

    fun searchFiltered(query: String, pinnedOnly: Boolean, media: Boolean) = messages.searchFiltered(
        query,
        if (pinnedOnly) 1 else 0,
        if (media) 1 else 0,
    )

    suspend fun getConversation(id: Long) = conversations.get(id)

    suspend fun findByMatchKey(matchKey: String) = conversations.findByMatchKey(matchKey)

    suspend fun getMessage(id: Long) = messages.get(id)

    suspend fun latestMessages(conversationId: Long, limit: Int) = messages.latest(conversationId, limit)

    suspend fun replaceContacts(rows: List<ContactEntity>) {
        database.withWriteTransaction {
            contacts.replaceAll(rows)
            conversations.linkMatchingContacts()
            conversations.refreshContactPhotos()
        }
    }

    suspend fun upsertContacts(rows: List<ContactEntity>) {
        if (rows.isEmpty()) return
        database.withWriteTransaction {
            contacts.upsertAll(rows)
            conversations.linkMatchingContacts()
            conversations.refreshContactPhotos()
        }
    }

    suspend fun relinkContacts() {
        conversations.linkMatchingContacts()
        conversations.refreshContactPhotos()
    }

    suspend fun linkManually(conversationId: Long, lookupKey: String, title: String, photoUri: String?) {
        conversations.linkManually(conversationId, lookupKey, title, photoUri)
    }

    suspend fun unlink(conversationId: Long) {
        conversations.unlink(conversationId)
    }

    suspend fun providerKeys(conversationId: Long): List<String> = messages.providerKeys(conversationId)

    /** Removes messages those people sent in this group. Other messages stay. */
    suspend fun deleteMessagesFrom(conversationId: Long, matchKeys: Collection<String>) {
        val keys = matchKeys.filter { it.isNotBlank() }.distinct()
        if (keys.isEmpty()) return
        database.withWriteTransaction {
            val doomed = messages.fromSenders(conversationId, keys)
            if (doomed.isEmpty()) return@withWriteTransaction
            val tombstones = doomed
                .mapNotNull { it.providerKey?.takeIf { key -> key.isNotBlank() } }
                .distinct()
                .map { DeletedMessageEntity(providerKey = it) }
            if (tombstones.isNotEmpty()) deletedMessages.insertAll(tombstones)
            messages.deleteByIds(doomed.map { it.id })
            val latest = messages.latest(conversationId, limit = 1).firstOrNull()
            if (latest == null) {
                conversations.replaceSnippet(conversationId, "", 0)
            } else {
                conversations.replaceSnippet(conversationId, latest.listSnippet(), latest.sentAt)
            }
            conversations.refreshUnread(conversationId)
        }
    }

    /** Remembers system message ids, then removes the thread. Import will skip those ids. */
    suspend fun suppressAndDelete(id: Long, providerKeys: List<String>) {
        database.withWriteTransaction {
            val rows = providerKeys
                .filter { it.isNotBlank() }
                .distinct()
                .map { DeletedMessageEntity(providerKey = it) }
            if (rows.isNotEmpty()) deletedMessages.insertAll(rows)
            conversations.delete(id)
        }
    }

    suspend fun markRead(conversationId: Long) {
        database.withWriteTransaction {
            messages.markSeen(conversationId)
            val reactions = messages.unseenReactionIds(conversationId)
            if (reactions.isNotEmpty()) messages.markSeenByIds(reactions)
            conversations.clearUnread(conversationId)
        }
    }

    suspend fun updateStatus(messageId: Long, status: String) {
        messages.updateStatus(messageId, status)
    }

    suspend fun scheduledMessages(): List<MessageEntity> = messages.withStatus(MessageStatus.SCHEDULED)

    /** Moves a message that is still waiting. Returns false when it already left the queue. */
    suspend fun reschedule(messageId: Long, sendAt: Long): Boolean =
        messages.updateSendAt(messageId, sendAt, MessageStatus.SCHEDULED) > 0

    /** Sends a waiting message immediately and drops its scheduled time. */
    suspend fun claimScheduledNow(messageId: Long, sentAt: Long): MessageEntity? = database.withWriteTransaction {
        val claimed = messages.claimScheduledNow(
            id = messageId,
            sending = MessageStatus.SENDING,
            scheduled = MessageStatus.SCHEDULED,
            sentAt = sentAt,
        )
        if (claimed == 0) return@withWriteTransaction null
        val message = messages.get(messageId) ?: return@withWriteTransaction null
        conversations.updateSnippetIfNewer(message.conversationId, message.listSnippet(), sentAt)
        message
    }

    /** Marks a due scheduled message as sending. Returns null when another caller already claimed it. */
    suspend fun claimScheduled(messageId: Long, sentAt: Long): MessageEntity? = database.withWriteTransaction {
        val claimed = messages.claimScheduled(
            id = messageId,
            sending = MessageStatus.SENDING,
            scheduled = MessageStatus.SCHEDULED,
            sentAt = sentAt,
        )
        if (claimed == 0) return@withWriteTransaction null
        val message = messages.get(messageId) ?: return@withWriteTransaction null
        conversations.updateSnippetIfNewer(message.conversationId, message.listSnippet(), sentAt)
        message
    }

    /** Removes a message that has not been sent and restores the conversation preview. */
    suspend fun deleteScheduled(messageId: Long): MessageEntity? = database.withWriteTransaction {
        val message = messages.get(messageId) ?: return@withWriteTransaction null
        if (message.status != MessageStatus.SCHEDULED) return@withWriteTransaction null
        messages.deleteByIds(listOf(messageId))
        val latest = messages.latest(message.conversationId, limit = 1).firstOrNull()
        if (latest == null) {
            conversations.replaceSnippet(message.conversationId, "", 0)
        } else {
            conversations.replaceSnippet(message.conversationId, latest.listSnippet(), latest.sentAt)
        }
        message
    }

    suspend fun attachProviderKey(messageId: Long, providerKey: String) {
        messages.updateProviderKey(messageId, providerKey)
    }

    suspend fun refreshUnread(conversationId: Long) {
        conversations.refreshUnread(conversationId)
    }

    suspend fun refreshAllUnread() {
        conversations.refreshAllUnread()
    }

    suspend fun openConversation(
        address: String,
        title: String,
        photoUri: String?,
        lookupKey: String?,
        manual: Boolean,
    ): Long {
        val key = PhoneNumbers.matchKey(address)
        require(key.isNotEmpty())
        val existing = conversations.findByMatchKey(key)
        if (existing != null) {
            if (manual && lookupKey != null) {
                conversations.linkManually(existing.id, lookupKey, title, photoUri)
            }
            return existing.id
        }
        return conversations.insert(
            ConversationEntity(
                address = address,
                matchKey = key,
                title = if (manual && title.isNotBlank()) title else formatAddress(address),
                photoUri = if (manual) photoUri else null,
                contactLookupKey = if (manual) lookupKey else null,
                contactLinkedManually = manual && lookupKey != null,
                snippet = "",
                updatedAt = 0,
                unreadCount = 0,
            ),
        )
    }

    suspend fun openGroup(people: List<GroupPerson>): Long = database.withWriteTransaction {
        insertGroup(people)
    }

    private suspend fun insertGroup(people: List<GroupPerson>): Long {
        val distinct = people.distinctBy { it.matchKey }
        val key = Groups.key(distinct)
        conversations.findByMatchKey(key)?.let { return it.id }
        val id = conversations.insert(
            ConversationEntity(
                address = Groups.address(distinct),
                matchKey = key,
                title = Groups.title(distinct),
                photoUri = null,
                contactLookupKey = null,
                contactLinkedManually = false,
                snippet = "",
                updatedAt = 0,
                unreadCount = 0,
            ),
        )
        members.insertAll(distinct.map { it.toMember(id) })
        return id
    }

    /**
     * Opens the conversation for these people plus [person]. The current thread stays
     * as it was, because an SMS or MMS group is the set of recipients on each message.
     */
    suspend fun addPerson(conversationId: Long, person: GroupPerson): Long = database.withWriteTransaction {
        val conversation = conversations.get(conversationId) ?: return@withWriteTransaction conversationId
        val current = members.list(conversationId)
        val base = if (current.size >= 2) {
            current.map { GroupPerson(it.matchKey, it.address, it.title) }
        } else {
            listOf(GroupPerson(conversation.matchKey, conversation.address, conversation.title))
        }
        val next = (base + person).distinctBy { it.matchKey }
        if (next.size < 2) return@withWriteTransaction conversationId
        insertGroup(next)
    }

    /**
     * Opens the conversation for everyone except [matchKey]. The current thread stays
     * as it was. One remaining person opens that one-to-one conversation.
     */
    suspend fun removePerson(conversationId: Long, matchKey: String): Long = database.withWriteTransaction {
        val current = members.list(conversationId)
        if (current.size < 2) return@withWriteTransaction conversationId
        val next = current.filterNot { it.matchKey == matchKey }.map {
            GroupPerson(it.matchKey, it.address, it.title)
        }
        if (next.size == current.size) return@withWriteTransaction conversationId
        when {
            next.size >= 2 -> insertGroup(next)
            next.size == 1 -> conversationFor(next.first())
            else -> conversationId
        }
    }

    private suspend fun conversationFor(person: GroupPerson): Long {
        conversations.findByMatchKey(person.matchKey)?.let { return it.id }
        val contact = contacts.findByMatchKey(person.matchKey)
        return openConversation(
            address = contact?.phoneNumber?.takeIf { it.isNotBlank() } ?: person.address,
            title = contact?.displayName?.takeIf { it.isNotBlank() } ?: person.title,
            photoUri = contact?.photoUri,
            lookupKey = contact?.lookupKey,
            manual = contact != null,
        )
    }

    suspend fun setGroupName(conversationId: Long, raw: String) = database.withWriteTransaction {
        val people = members.list(conversationId)
        if (people.size < 2) return@withWriteTransaction
        val custom = Groups.name(raw)
        val next = people.map { GroupPerson(it.matchKey, it.address, it.title) }
        conversations.setGroupName(conversationId, custom, Groups.shownTitle(custom, next))
    }

    suspend fun hasProviderKey(providerKey: String): Boolean = messages.findByProviderKey(providerKey) != null

    suspend fun messageIdForProviderKey(providerKey: String): Long? = messages.findByProviderKey(providerKey)

    /** Sample audio used to carry its credit in the bubble. The credit lives in the README. */
    suspend fun blankBodies(providerKeys: List<String>) {
        val keys = providerKeys.filter { it.isNotBlank() }
        if (keys.isEmpty()) return
        database.withWriteTransaction {
            if (messages.blankBodies(keys) == 0) return@withWriteTransaction
            val id = keys.firstNotNullOfOrNull { messages.findByProviderKey(it) } ?: return@withWriteTransaction
            val message = messages.get(id) ?: return@withWriteTransaction
            val latest = messages.latest(message.conversationId, limit = 1).firstOrNull() ?: return@withWriteTransaction
            conversations.replaceSnippet(message.conversationId, latest.listSnippet(), latest.sentAt)
        }
    }

    /** Turns a failed download placeholder into the retrieved message. */
    suspend fun completeDownload(
        messageId: Long,
        body: String,
        sentAt: Long,
        providerKey: String,
        mediaPath: String?,
        mediaMime: String?,
        attachments: String?,
    ) {
        val current = messages.get(messageId) ?: return
        val snippet = current.copy(
            body = body,
            sentAt = sentAt,
            status = MessageStatus.RECEIVED,
            providerKey = providerKey,
            mediaPath = mediaPath,
            mediaMime = mediaMime,
            attachments = attachments,
        ).listSnippet()
        database.withWriteTransaction {
            messages.replaceDownloaded(
                id = messageId,
                body = body,
                sentAt = sentAt,
                status = MessageStatus.RECEIVED,
                providerKey = providerKey,
                mediaPath = mediaPath,
                mediaMime = mediaMime,
                attachments = attachments,
            )
            val latest = messages.latest(current.conversationId, limit = 1).firstOrNull()
            if (latest?.id == messageId) conversations.updateSnippet(current.conversationId, snippet)
        }
    }

    suspend fun saveDraft(conversationId: Long, body: String, attachments: String) {
        conversations.saveDraft(
            id = conversationId,
            body = body,
            attachments = attachments,
            draftAt = System.currentTimeMillis(),
        )
    }

    suspend fun clearDraft(conversationId: Long) {
        conversations.clearDraft(conversationId)
    }

    suspend fun setPinned(conversationId: Long, pinned: Boolean) {
        conversations.setPinned(
            id = conversationId,
            pinnedAt = if (pinned) System.currentTimeMillis() else 0L,
        )
    }

    suspend fun addMessage(message: MessageEntity, countUnread: Boolean): Long = database.withWriteTransaction {
        val id = messages.insert(message)
        conversations.updateSnippetIfNewer(message.conversationId, message.listSnippet(), message.sentAt)
        if (countUnread) conversations.refreshUnread(message.conversationId)
        id
    }

    suspend fun importMessages(rows: List<ImportedSms>) {
        if (rows.isEmpty()) return
        database.withWriteTransaction {
            val cache = HashMap<String, ConversationEntity>()
            for (row in rows) {
                if (messages.findByProviderKey(row.providerKey) != null) continue
                if (deletedMessages.find(row.providerKey) != null) continue
                val conversation = ensureConversation(cache, row.address, row.sentAt, row.body)
                if (row.outgoing) {
                    val duplicate = messages.findOutgoingDuplicate(
                        conversationId = conversation.id,
                        body = row.body,
                        start = row.sentAt - DUPLICATE_WINDOW_MS,
                        end = row.sentAt + DUPLICATE_WINDOW_MS,
                    )
                    if (duplicate != null) {
                        messages.updateProviderKey(duplicate, row.providerKey)
                        continue
                    }
                }
                Log.i(TAG, "Imported ${if (row.outgoing) "out" else "in"} from ${row.address}: ${row.body}")
                messages.insert(
                    MessageEntity(
                        conversationId = conversation.id,
                        body = row.body,
                        sentAt = row.sentAt,
                        outgoing = row.outgoing,
                        status = row.status,
                        seen = row.seen,
                        providerKey = row.providerKey,
                        mediaPath = row.mediaPath,
                        mediaMime = row.mediaMime,
                        senderMatchKey = if (row.outgoing) null else PhoneNumbers.matchKey(row.address),
                    ),
                )
                conversations.updateSnippetIfNewer(conversation.id, row.body, row.sentAt)
            }
            attachLooseReactions()
        }
    }

    /** Turns reaction texts already in the database into emoji on the quoted message. */
    suspend fun attachOutstandingReactions() {
        database.withWriteTransaction {
            attachLooseReactions()
        }
    }

    /**
     * Stores an outgoing tapback without listing it as a message. The text stays
     * in the database so it can be written to the phone's SMS store.
     */
    suspend fun addHiddenReaction(conversationId: Long, body: String, sentAt: Long, targetId: Long): Long =
        messages.insert(
            MessageEntity(
                conversationId = conversationId,
                body = body,
                sentAt = sentAt,
                outgoing = true,
                status = MessageStatus.SENDING,
                seen = true,
                providerKey = null,
                reactionOf = targetId,
            ),
        )

    suspend fun reactionFrom(messageId: Long, senderKey: String): MessageReactionEntity? =
        reactions.find(messageId, senderKey)

    suspend fun clearReaction(messageId: Long, senderKey: String, emoji: String) {
        reactions.remove(messageId, senderKey, emoji)
    }

    suspend fun saveReaction(messageId: Long, senderKey: String, emoji: String, sourceProviderKey: String, createdAt: Long) {
        reactions.upsert(
            MessageReactionEntity(
                messageId = messageId,
                senderKey = senderKey,
                emoji = emoji,
                sourceProviderKey = sourceProviderKey,
                createdAt = createdAt,
            ),
        )
    }

    suspend fun revertOutgoingReaction(messageId: Long) {
        val message = messages.get(messageId) ?: return
        val targetId = message.reactionOf ?: return
        val parsed = SmsReactions.parse(message.body) ?: return
        val source = SmsReactions.outgoingKey(messageId)
        if (parsed.action == ReactionAction.ADD) {
            reactions.removeBySource(source)
        } else {
            saveReaction(targetId, SmsReactions.SELF, parsed.emoji, source, message.sentAt)
        }
    }

    private suspend fun attachLooseReactions() {
        val loose = messages.looseReactions()
        if (loose.isEmpty()) return
        val restoreSnippet = mutableSetOf<Long>()
        val visibleByConversation = HashMap<Long, MutableList<MessageEntity>>()
        suspend fun visibleOf(id: Long): MutableList<MessageEntity> =
            visibleByConversation.getOrPut(id) { messages.visible(id).toMutableList() }
        for ((conversationId, pending) in loose.groupBy { it.conversationId }) {
            val conversation = conversations.get(conversationId) ?: continue
            val visible = visibleOf(conversationId)
            for (message in pending.sortedBy { it.sentAt }) {
                val parsed = SmsReactions.parse(message.body) ?: continue
                val located = locateReaction(message, conversation, parsed, visible, ::visibleOf) ?: continue
                val sender = senderKey(message, conversation)
                if (sender.isEmpty()) continue
                val providerKey = message.providerKey ?: "message:${message.id}"
                when (parsed.action) {
                    ReactionAction.ADD -> reactions.upsert(
                        MessageReactionEntity(
                            messageId = located.targetId,
                            senderKey = sender,
                            emoji = parsed.emoji,
                            sourceProviderKey = providerKey,
                            createdAt = message.sentAt,
                        ),
                    )
                    ReactionAction.REMOVE -> reactions.remove(located.targetId, sender, parsed.emoji)
                }
                val seen = message.outgoing || ActiveConversation.id.value == located.conversationId
                messages.hideAsReaction(message.id, located.targetId, seen)
                visible.removeAll { it.id == message.id }
                if (!message.outgoing) {
                    conversations.updateSnippetIfNewer(located.conversationId, parsed.emoji, message.sentAt)
                    conversations.refreshUnread(located.conversationId)
                }
                if (located.conversationId != conversationId) restoreSnippet += conversationId
            }
        }
        for (conversationId in restoreSnippet) {
            val latest = messages.latest(conversationId, limit = 1).firstOrNull()
            if (latest != null) {
                conversations.replaceSnippet(conversationId, latest.listSnippet(), latest.sentAt)
            } else {
                conversations.replaceSnippet(conversationId, "", 0)
            }
            conversations.refreshUnread(conversationId)
        }
    }

    private suspend fun locateReaction(
        message: MessageEntity,
        conversation: ConversationEntity,
        parsed: ParsedSmsReaction,
        visibleHere: List<MessageEntity>,
        visibleOf: suspend (Long) -> List<MessageEntity>,
    ): LocatedReaction? {
        val local = SmsReactions.matchingMessage(candidates(visibleHere, message), parsed.quote, parsed.media)
        if (local != null) return LocatedReaction(local.id, conversation.id)
        val sender = senderKey(message, conversation)
        if (message.outgoing || sender.isEmpty()) return null
        var best: ReactionCandidate? = null
        var conversationId = 0L
        for (id in members.conversationIds(sender)) {
            if (id == conversation.id) continue
            val match = SmsReactions.matchingMessage(candidates(visibleOf(id), message), parsed.quote, parsed.media) ?: continue
            val current = best
            if (current == null || match.sentAt > current.sentAt || (match.sentAt == current.sentAt && match.id > current.id)) {
                best = match
                conversationId = id
            }
        }
        val found = best ?: return null
        return LocatedReaction(found.id, conversationId)
    }

    private fun candidates(rows: List<MessageEntity>, reaction: MessageEntity): List<ReactionCandidate> =
        rows.filter { other ->
            other.id != reaction.id &&
                (other.sentAt < reaction.sentAt || (other.sentAt == reaction.sentAt && other.id < reaction.id))
        }.map {
            ReactionCandidate(
                id = it.id,
                body = it.body,
                sentAt = it.sentAt,
                mediaQuote = SmsReactions.mediaNoun(it.body, it.mediaParts()),
            )
        }

    private fun senderKey(message: MessageEntity, conversation: ConversationEntity): String {
        if (message.outgoing) return SmsReactions.SELF
        message.senderMatchKey?.takeIf { it.isNotBlank() }?.let { return it }
        val key = conversation.matchKey
        if (key.startsWith("g:")) return ""
        return key
    }

    private data class LocatedReaction(val targetId: Long, val conversationId: Long)

    private suspend fun ensureConversation(
        cache: MutableMap<String, ConversationEntity>,
        address: String,
        sentAt: Long,
        snippet: String,
    ): ConversationEntity {
        val key = PhoneNumbers.matchKey(address)
        cache[key]?.let { return it }
        conversations.findByMatchKey(key)?.let { existing ->
            cache[key] = existing
            return existing
        }
        val id = conversations.insert(
            ConversationEntity(
                address = address,
                matchKey = key,
                title = formatAddress(address),
                photoUri = null,
                contactLookupKey = null,
                contactLinkedManually = false,
                snippet = snippet,
                updatedAt = sentAt,
                unreadCount = 0,
            ),
        )
        val created = conversations.get(id) ?: error("Conversation $id was not stored")
        cache[key] = created
        return created
    }

    private fun GroupPerson.toMember(conversationId: Long) = ConversationMemberEntity(
        conversationId = conversationId,
        matchKey = matchKey,
        address = address,
        title = title,
    )

    private fun formatAddress(address: String): String = PhoneNumbers.display(address)

    private companion object {
        const val TAG = "Steamboat"
        const val DUPLICATE_WINDOW_MS = 15_000L
    }
}
