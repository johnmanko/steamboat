package com.johnmanko.app.steamboat.data.repo

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.paging.Pager
import androidx.paging.PagingData
import com.johnmanko.app.steamboat.BuildConfig
import com.johnmanko.app.steamboat.R
import com.johnmanko.app.steamboat.data.contacts.ContactDetails
import com.johnmanko.app.steamboat.data.contacts.ContactSync
import com.johnmanko.app.steamboat.data.prefs.QuickReplies
import com.johnmanko.app.steamboat.data.db.ContactEntity
import com.johnmanko.app.steamboat.data.sample.SampleInbox
import com.johnmanko.app.steamboat.data.db.ConversationEntity
import com.johnmanko.app.steamboat.data.db.MessageEntity
import com.johnmanko.app.steamboat.data.db.ConversationMemberEntity
import com.johnmanko.app.steamboat.data.sms.AttachmentStore
import com.johnmanko.app.steamboat.data.sms.BlockedNumbers
import com.johnmanko.app.steamboat.data.sms.MessageTransport
import com.johnmanko.app.steamboat.data.sms.MmsArchive
import com.johnmanko.app.steamboat.data.sms.MmsBudget
import com.johnmanko.app.steamboat.data.sms.MmsNotice
import com.johnmanko.app.steamboat.data.sms.MmsSender
import com.johnmanko.app.steamboat.sms.MmsDownload
import com.johnmanko.app.steamboat.data.sms.RcsAvailability
import com.johnmanko.app.steamboat.data.sms.PhoneMessages
import com.johnmanko.app.steamboat.data.sms.SendScheduler
import com.johnmanko.app.steamboat.data.sms.SmsImporter
import com.johnmanko.app.steamboat.data.sms.SmsSender
import com.johnmanko.app.steamboat.data.sms.isDefaultSmsApp
import com.johnmanko.app.steamboat.domain.GroupPerson
import com.johnmanko.app.steamboat.domain.ScheduledSend
import com.johnmanko.app.steamboat.domain.MessageAttachments
import com.johnmanko.app.steamboat.domain.MmsMedia
import com.johnmanko.app.steamboat.domain.MessageStatus
import com.johnmanko.app.steamboat.domain.PendingAttachment
import com.johnmanko.app.steamboat.domain.PhoneNumbers
import com.johnmanko.app.steamboat.domain.VCardDetail
import com.johnmanko.app.steamboat.domain.VCardDraft
import com.johnmanko.app.steamboat.domain.VCardField
import com.johnmanko.app.steamboat.domain.VCardKind
import com.johnmanko.app.steamboat.domain.VCards
import com.johnmanko.app.steamboat.domain.fields
import com.johnmanko.app.steamboat.sms.ShareIntents
import com.johnmanko.app.steamboat.domain.ReactionAction
import com.johnmanko.app.steamboat.domain.SmsReactions
import com.johnmanko.app.steamboat.notify.ActiveConversation
import com.johnmanko.app.steamboat.notify.NotificationCenter
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import com.johnmanko.app.steamboat.data.db.MessageSearchHit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class MessagingRepository(
    private val context: Context,
    private val store: MessageStore,
    private val contactSync: ContactSync,
    private val smsImporter: SmsImporter,
    private val smsSender: SmsSender,
    private val mmsSender: MmsSender,
    private val attachments: AttachmentStore,
    private val rcs: RcsAvailability,
    private val notifications: NotificationCenter,
    private val quickReplies: QuickReplies,
    private val sampleInbox: SampleInbox,
) {
    private val contactMutex = Mutex()
    private val importMutex = Mutex()
    private val alarms = SendScheduler(context)
    private val mmsArchive = MmsArchive(context)
    private val mmsBudget = MmsBudget(context)
    private val contactDetails = ContactDetails(context)
    private val phoneMessages = PhoneMessages(context)

    @OptIn(ExperimentalCoroutinesApi::class)
    fun conversations(query: Flow<String>): Flow<PagingData<ConversationEntity>> =
        query.flatMapLatest { raw ->
            Pager(PagingConfigs.lists) {
                val pattern = PhoneNumbers.likePattern(raw)
                if (pattern.isEmpty()) store.conversationPaging() else store.searchConversations(pattern)
            }.flow
        }

    suspend fun contactPhones(lookupKey: String): List<ContactEntity> =
        withContext(Dispatchers.IO) { store.phonesFor(lookupKey) }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun contacts(query: Flow<String>, people: Boolean = false): Flow<PagingData<ContactEntity>> =
        query.flatMapLatest { raw ->
            Pager(PagingConfigs.lists) {
                val pattern = PhoneNumbers.likePattern(raw)
                if (pattern.isEmpty()) {
                    if (people) store.peoplePaging() else store.contactPaging()
                } else if (people) {
                    store.searchPeople(pattern, PhoneNumbers.digits(raw))
                } else {
                    store.searchContacts(pattern, PhoneNumbers.digits(raw))
                }
            }.flow
        }

    fun messages(conversationId: Long): Flow<PagingData<MessageEntity>> =
        Pager(PagingConfigs.messages) { store.messagePaging(conversationId) }.flow

    fun observePinnedMessages(conversationId: Long) = store.observePinned(conversationId)

    suspend fun setMessagePinned(messageId: Long, pinned: Boolean, note: String? = null) =
        withContext(Dispatchers.IO) {
            store.setMessagePinned(messageId, pinned, note)
        }

    suspend fun setMessageNote(messageId: Long, note: String) =
        withContext(Dispatchers.IO) {
            store.setMessageNote(messageId, note)
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun messageHits(
        query: Flow<String>,
        pinnedOnly: Flow<Boolean>,
        mediaOnly: Flow<Boolean>,
    ): Flow<PagingData<MessageSearchHit>> =
        combine(query, pinnedOnly, mediaOnly) { raw, pinned, media -> Triple(raw, pinned, media) }
            .flatMapLatest { (raw, pinned, media) ->
                val pattern = PhoneNumbers.likePattern(raw)
                when {
                    pinned || media -> Pager(PagingConfigs.lists) {
                        store.searchFiltered(pattern, pinned, media)
                    }.flow
                    pattern.isEmpty() -> flowOf(PagingData.empty())
                    else -> Pager(PagingConfigs.lists) { store.searchMessages(pattern) }.flow
                }
            }

    fun observeConversation(id: Long) = store.observeConversation(id)

    suspend fun getConversation(id: Long) = withContext(Dispatchers.IO) { store.getConversation(id) }

    fun observeMembers(id: Long) = store.observeMembers(id)

    fun observeMemberFaces(id: Long) = store.observeMemberFaces(id)

    fun observeAllMemberFaces() = store.observeAllMemberFaces()

    suspend fun installSampleInbox(): Boolean = withContext(Dispatchers.IO) {
        if (!BuildConfig.DEBUG) return@withContext false
        sampleInbox.install()
    }

    suspend fun syncContacts() = withContext(Dispatchers.IO) {
        contactMutex.withLock {
            if (!hasPermission(Manifest.permission.READ_CONTACTS)) return@withLock
            store.replaceContacts(contactSync.read())
        }
    }

    suspend fun importSms() = withContext(Dispatchers.IO) {
        importMutex.withLock {
            if (!smsImporter.canRead()) return@withLock
            val blocked = HashMap<String, Boolean>()
            smsImporter.readAll { page ->
                val visible = page.filterNot { row ->
                    !row.outgoing && blocked.getOrPut(row.address) { BlockedNumbers.isBlocked(context, row.address) }
                }
                store.importMessages(visible)
            }
            store.attachOutstandingReactions()
            store.refreshAllUnread()
            store.relinkContacts()
        }
    }

    fun observeReactions(conversationId: Long) = store.observeReactions(conversationId)

    suspend fun openConversation(contact: ContactEntity): Long = withContext(Dispatchers.IO) {
        store.openConversation(
            address = contact.phoneNumber,
            title = contact.displayName,
            photoUri = contact.photoUri,
            lookupKey = contact.lookupKey,
            manual = true,
        )
    }

    suspend fun openGroup(contacts: List<ContactEntity>): Long = withContext(Dispatchers.IO) {
        store.openGroup(contacts.map { it.toPerson() })
    }

    /** Opens a thread for the selected contacts and numbers that are not contacts. */
    suspend fun openRecipients(contacts: List<ContactEntity>, numbers: List<String>): Long =
        withContext(Dispatchers.IO) {
            val people = contacts.map { it.toPerson() } + numbers.map { number ->
                val address = PhoneNumbers.display(number)
                GroupPerson(
                    matchKey = PhoneNumbers.matchKey(address),
                    address = address,
                    title = address,
                )
            }.filter { it.matchKey.isNotEmpty() }
            when {
                people.isEmpty() -> 0L
                people.size == 1 && contacts.size == 1 -> store.openConversation(
                    address = contacts.first().phoneNumber,
                    title = contacts.first().displayName,
                    photoUri = contacts.first().photoUri,
                    lookupKey = contacts.first().lookupKey,
                    manual = true,
                )
                people.size == 1 -> store.openConversation(
                    address = people.first().address,
                    title = people.first().address,
                    photoUri = null,
                    lookupKey = null,
                    manual = false,
                )
                else -> store.openGroup(people)
            }
        }

    suspend fun addPerson(conversationId: Long, contact: ContactEntity): Long = withContext(Dispatchers.IO) {
        store.addPerson(conversationId, contact.toPerson())
    }

    suspend fun removePerson(conversationId: Long, matchKey: String): Long = withContext(Dispatchers.IO) {
        store.removePerson(conversationId, matchKey)
    }

    suspend fun setGroupName(conversationId: Long, name: String) = withContext(Dispatchers.IO) {
        store.setGroupName(conversationId, name)
    }

    suspend fun openConversation(address: String): Long = withContext(Dispatchers.IO) {
        store.openConversation(
            address = address,
            title = address,
            photoUri = null,
            lookupKey = null,
            manual = false,
        )
    }

    suspend fun hasContact(matchKey: String): Boolean = withContext(Dispatchers.IO) {
        matchKey.isNotEmpty() && store.contactByMatchKey(matchKey) != null
    }

    /** Saves this conversation's number as a contact and links the thread. */
    suspend fun addContact(conversationId: Long, name: String): Boolean = withContext(Dispatchers.IO) {
        val conversation = store.getConversation(conversationId) ?: return@withContext false
        val existing = store.contactByMatchKey(conversation.matchKey)
        if (existing == null && !contactSync.insert(name, conversation.address)) return@withContext false
        syncContacts()
        val saved = store.contactByMatchKey(conversation.matchKey) ?: return@withContext false
        linkContact(conversationId, saved)
        true
    }

    suspend fun linkContact(conversationId: Long, contact: ContactEntity) = withContext(Dispatchers.IO) {
        store.linkManually(
            conversationId = conversationId,
            lookupKey = contact.lookupKey,
            title = contact.displayName,
            photoUri = contact.photoUri,
        )
    }

    suspend fun unlinkContact(conversationId: Long) = withContext(Dispatchers.IO) {
        store.unlink(conversationId)
    }

    suspend fun conversationMembers(conversationId: Long): List<ConversationMemberEntity> =
        withContext(Dispatchers.IO) { store.listMembers(conversationId) }

    /**
     * Blocks each number. For a group, [removeMessages] drops only those people's
     * messages. For one person, it removes the conversation.
     */
    suspend fun blockNumbers(
        addresses: List<String>,
        conversationId: Long,
        removeMessages: Boolean,
        group: Boolean,
    ): Boolean = withContext(Dispatchers.IO) {
        val blocked = addresses.filter { BlockedNumbers.block(context, it) }
        if (blocked.isNotEmpty() && removeMessages) {
            if (group) {
                deleteMessagesFrom(conversationId, blocked)
            } else {
                deleteConversation(conversationId)
            }
        }
        blocked.isNotEmpty()
    }

    suspend fun blockedMatchKeys(): Set<String> = withContext(Dispatchers.IO) {
        BlockedNumbers.matchKeys(context)
    }

    suspend fun unblockNumber(address: String): Boolean = withContext(Dispatchers.IO) {
        BlockedNumbers.unblock(context, address)
    }

    suspend fun deleteMessagesFrom(conversationId: Long, addresses: List<String>) = withContext(Dispatchers.IO) {
        val keys = addresses.map { PhoneNumbers.matchKey(it) }.filter { it.isNotEmpty() }
        store.deleteMessagesFrom(conversationId, keys)
    }

    suspend fun deleteConversation(conversationId: Long) = withContext(Dispatchers.IO) {
        val conversation = store.getConversation(conversationId) ?: return@withContext
        val group = store.memberAddresses(conversationId).size >= 2
        val system = if (group) PhoneMessages.Rows.EMPTY else phoneMessages.find(conversation.address)
        store.suppressAndDelete(conversationId, store.providerKeys(conversationId) + system.providerKeys())
        if (!group) phoneMessages.delete(system)
        notifications.cancel(conversationId)
        notifications.forgetThread(conversationId)
    }

    suspend fun saveDraft(conversationId: Long, body: String, attachments: List<PendingAttachment>) =
        withContext(Dispatchers.IO) {
            store.saveDraft(conversationId, body, MessageAttachments.encode(attachments))
        }

    suspend fun clearDraft(conversationId: Long) = withContext(Dispatchers.IO) {
        store.clearDraft(conversationId)
    }

    suspend fun setPinned(conversationId: Long, pinned: Boolean) = withContext(Dispatchers.IO) {
        store.setPinned(conversationId, pinned)
    }

    suspend fun markRead(conversationId: Long) = withContext(Dispatchers.IO) {
        store.markRead(conversationId)
        notifications.cancel(conversationId)
    }

    suspend fun stageAttachment(uri: Uri): PendingAttachment = withContext(Dispatchers.IO) {
        attachments.stage(uri)
    }

    /** Copies a file shared from another app when the message can carry that type. */
    suspend fun stageShared(intent: Intent): PendingAttachment? = withContext(Dispatchers.IO) {
        val uri = ShareIntents.stream(intent) ?: return@withContext null
        val resolverType = runCatching { context.contentResolver.getType(uri) }.getOrNull()
        val mime = ShareIntents.mime(intent.type, resolverType, displayName(uri)) ?: return@withContext null
        runCatching { attachments.stage(uri, mime) }.getOrNull()
    }

    /** Name and primary number start selected. Every other fact on the contact is available. */
    suspend fun newContactCard(lookupKey: String): VCardDraft? = withContext(Dispatchers.IO) {
        contactDetails.load(lookupKey)?.withDefaults() ?: phonesFallback(lookupKey)?.withDefaults()
    }

    /** Reopens a card that is already attached, including facts that were left off. */
    suspend fun editContactCard(path: String): VCardDraft? = withContext(Dispatchers.IO) {
        val text = runCatching { File(path).readText() }.getOrNull() ?: return@withContext null
        val card = VCards.read(text) ?: return@withContext null
        val source = card.lookupKey?.let { contactDetails.load(it) }
        if (source == null) VCardDraft(card.lookupKey, card.fields()) else source.matching(card)
    }

    suspend fun attachContactCard(existing: List<PendingAttachment>, draft: VCardDraft): AttachmentBatch =
        withContext(Dispatchers.IO) {
            val pending = writeCard(draft) ?: return@withContext AttachmentBatch(existing, 0)
            val used = existing.sumOf { File(it.path).length() }
            if (MessageAttachments.fits(used, File(pending.path).length(), mmsBudget.maxBytes())) {
                AttachmentBatch(existing + pending, 0)
            } else {
                attachments.discard(pending)
                AttachmentBatch(existing, 1)
            }
        }

    suspend fun replaceContactCard(path: String, draft: VCardDraft): PendingAttachment? =
        withContext(Dispatchers.IO) {
            val pending = writeCard(draft) ?: return@withContext null
            attachments.discard(PendingAttachment(path, VCards.MIME))
            pending
        }

    /** Writes an incoming contact card into the device contacts. */
    suspend fun saveContactCard(path: String): Boolean = withContext(Dispatchers.IO) {
        val text = runCatching { File(path).readText() }.getOrNull() ?: return@withContext false
        val card = VCards.read(text) ?: return@withContext false
        if (!contactSync.insert(card)) return@withContext false
        syncContacts()
        true
    }

    suspend fun addFiles(existing: List<PendingAttachment>, uris: List<Uri>): FileBatch =
        withContext(Dispatchers.IO) {
            var rejected = 0
            val accepted = uris.filter { uri ->
                val allowed = MmsMedia.accepts(context.contentResolver.getType(uri))
                if (!allowed) rejected += 1
                allowed
            }
            val batch = addAttachments(existing, accepted)
            FileBatch(batch.attachments, batch.skipped, rejected)
        }

    suspend fun addAttachments(existing: List<PendingAttachment>, uris: List<Uri>): AttachmentBatch =
        withContext(Dispatchers.IO) {
            val max = mmsBudget.maxBytes()
            val kept = existing.toMutableList()
            var used = existing.sumOf { File(it.path).length() }
            var skipped = 0
            uris.forEach { uri ->
                val staged = runCatching { attachments.stage(uri) }.getOrNull()
                if (staged == null) {
                    skipped += 1
                    return@forEach
                }
                val size = File(staged.path).length()
                if (MessageAttachments.fits(used, size, max)) {
                    kept += staged
                    used += size
                } else {
                    attachments.discard(staged)
                    skipped += 1
                }
            }
            AttachmentBatch(kept, skipped)
        }

    suspend fun copyAttachments(parts: List<PendingAttachment>): List<PendingAttachment> =
        withContext(Dispatchers.IO) { attachments.copy(parts) }

    suspend fun discardAttachment(attachment: PendingAttachment) = withContext(Dispatchers.IO) {
        attachments.discard(attachment)
    }

    suspend fun send(
        conversationId: Long,
        rawBody: String,
        media: List<PendingAttachment> = emptyList(),
    ) = withContext(Dispatchers.IO) {
        val body = rawBody.trim()
        if ((body.isEmpty() && media.isEmpty()) || body.length > MAX_BODY) return@withContext
        val conversation = store.getConversation(conversationId) ?: return@withContext
        val addresses = destinations(conversation)
        if (addresses.any { BlockedNumbers.isBlocked(context, it) }) return@withContext
        val sentAt = System.currentTimeMillis()
        val first = media.firstOrNull()
        val messageId = store.addMessage(
            message = MessageEntity(
                conversationId = conversationId,
                body = body,
                sentAt = sentAt,
                outgoing = true,
                status = MessageStatus.SENDING,
                seen = true,
                providerKey = null,
                mediaPath = first?.path,
                mediaMime = first?.mime,
                attachments = MessageAttachments.encode(media).ifBlank { null },
            ),
            countUnread = false,
        )
        if (!hasPermission(Manifest.permission.SEND_SMS)) {
            store.updateStatus(messageId, MessageStatus.FAILED)
            return@withContext
        }
        dispatch(messageId, destinations(conversation), body, media)
    }

    suspend fun schedule(
        conversationId: Long,
        rawBody: String,
        media: List<PendingAttachment> = emptyList(),
        sendAt: Long,
    ) = withContext(Dispatchers.IO) {
        val body = rawBody.trim()
        if (sendAt <= System.currentTimeMillis()) return@withContext
        if ((body.isEmpty() && media.isEmpty()) || body.length > MAX_BODY) return@withContext
        val conversation = store.getConversation(conversationId) ?: return@withContext
        val addresses = destinations(conversation)
        if (addresses.any { BlockedNumbers.isBlocked(context, it) }) return@withContext
        val messageId = store.addMessage(
            message = MessageEntity(
                conversationId = conversationId,
                body = body,
                sentAt = System.currentTimeMillis(),
                outgoing = true,
                status = MessageStatus.SCHEDULED,
                seen = true,
                providerKey = null,
                mediaPath = media.firstOrNull()?.path,
                mediaMime = media.firstOrNull()?.mime,
                attachments = MessageAttachments.encode(media).ifBlank { null },
                sendAt = sendAt,
            ),
            countUnread = false,
        )
        alarms.schedule(messageId, sendAt)
    }

    suspend fun sendScheduledNow(messageId: Long) = withContext(Dispatchers.IO) {
        alarms.cancel(messageId)
        val message = store.claimScheduledNow(messageId, System.currentTimeMillis()) ?: return@withContext
        val conversation = store.getConversation(message.conversationId) ?: run {
            store.updateStatus(messageId, MessageStatus.FAILED)
            return@withContext
        }
        val addresses = destinations(conversation)
        if (!hasPermission(Manifest.permission.SEND_SMS) || addresses.any { BlockedNumbers.isBlocked(context, it) }) {
            store.updateStatus(messageId, MessageStatus.FAILED)
            return@withContext
        }
        dispatch(message.id, addresses, message.body, message.mediaParts())
    }

    suspend fun reschedule(messageId: Long, sendAt: Long) = withContext(Dispatchers.IO) {
        if (sendAt <= System.currentTimeMillis()) return@withContext
        if (!store.reschedule(messageId, sendAt)) return@withContext
        alarms.schedule(messageId, sendAt)
    }

    /** Sends a scheduled message whose time has arrived, or leaves it scheduled when it cannot go out. */
    suspend fun sendIfDue(messageId: Long) = withContext(Dispatchers.IO) {
        val waiting = store.getMessage(messageId) ?: return@withContext
        if (waiting.status != MessageStatus.SCHEDULED) return@withContext
        val now = System.currentTimeMillis()
        if (waiting.sendAt > now) {
            alarms.schedule(messageId, waiting.sendAt)
            return@withContext
        }
        if (!canSendNow()) {
            alarms.schedule(messageId, now + ScheduledSend.RETRY_MS)
            return@withContext
        }
        val message = store.claimScheduled(messageId, now) ?: return@withContext
        val conversation = store.getConversation(message.conversationId) ?: run {
            store.updateStatus(messageId, MessageStatus.FAILED)
            return@withContext
        }
        val addresses = destinations(conversation)
        if (addresses.any { BlockedNumbers.isBlocked(context, it) }) {
            store.updateStatus(messageId, MessageStatus.FAILED)
            return@withContext
        }
        dispatch(message.id, addresses, message.body, message.mediaParts())
    }

    /** Sends anything already due and rearms alarms for the rest. Safe after process death or reboot. */
    suspend fun restoreScheduledSends() = withContext(Dispatchers.IO) {
        store.scheduledMessages().forEach { message ->
            sendIfDue(message.id)
        }
    }

    suspend fun cancelScheduled(messageId: Long) = withContext(Dispatchers.IO) {
        val removed = store.deleteScheduled(messageId) ?: return@withContext
        alarms.cancel(messageId)
        removed.mediaParts().forEach { attachments.discard(it) }
    }

    private fun canSendNow(): Boolean =
        hasPermission(Manifest.permission.SEND_SMS) && context.isDefaultSmsApp()

    /**
     * Sends the tapback text the other app understands, and keeps that text out of
     * the thread. Tapping the selected emoji again sends the removal phrase.
     */
    suspend fun react(conversationId: Long, messageId: Long, emoji: String) = withContext(Dispatchers.IO) {
        val target = store.getMessage(messageId) ?: return@withContext
        if (target.conversationId != conversationId || target.reactionOf != null) return@withContext
        val current = store.reactionFrom(messageId, SmsReactions.SELF)
        val action = if (current?.emoji == emoji) ReactionAction.REMOVE else ReactionAction.ADD
        val body = SmsReactions.outgoingText(
            emoji,
            target.body,
            action,
            SmsReactions.mediaNoun(target.body, target.mediaParts()),
        ) ?: return@withContext
        val conversation = store.getConversation(conversationId) ?: return@withContext
        val addresses = destinations(conversation)
        if (addresses.isEmpty() || addresses.any { BlockedNumbers.isBlocked(context, it) }) return@withContext
        val sentAt = System.currentTimeMillis()
        val hiddenId = store.addHiddenReaction(conversationId, body, sentAt, messageId)
        val source = SmsReactions.outgoingKey(hiddenId)
        if (action == ReactionAction.ADD) {
            store.saveReaction(messageId, SmsReactions.SELF, emoji, source, sentAt)
        } else {
            store.clearReaction(messageId, SmsReactions.SELF, emoji)
        }
        if (!hasPermission(Manifest.permission.SEND_SMS)) {
            store.updateStatus(hiddenId, MessageStatus.FAILED)
            store.revertOutgoingReaction(hiddenId)
            return@withContext
        }
        dispatch(hiddenId, addresses, body, emptyList())
    }

    suspend fun retry(messageId: Long) = withContext(Dispatchers.IO) {
        val message = store.getMessage(messageId) ?: return@withContext
        if (message.status != MessageStatus.FAILED) return@withContext
        val downloadUrl = message.providerKey?.removePrefix(DOWNLOAD_KEY_PREFIX)
            ?.takeIf { message.providerKey.startsWith(DOWNLOAD_KEY_PREFIX) }
        if (!message.outgoing && downloadUrl != null) {
            val conversation = store.getConversation(message.conversationId) ?: return@withContext
            store.updateStatus(messageId, MessageStatus.SENDING)
            val started = MmsDownload(context).enqueue(
                MmsNotice(location = downloadUrl, from = conversation.address, transactionId = null),
                existingMessageId = messageId,
            )
            if (!started) store.updateStatus(messageId, MessageStatus.FAILED)
            return@withContext
        }
        if (!message.outgoing) return@withContext
        val conversation = store.getConversation(message.conversationId) ?: return@withContext
        val addresses = destinations(conversation)
        if (addresses.any { BlockedNumbers.isBlocked(context, it) }) return@withContext
        store.updateStatus(messageId, MessageStatus.SENDING)
        dispatch(messageId, addresses, message.body, message.mediaParts())
    }

    private suspend fun destinations(conversation: ConversationEntity): List<String> {
        val members = store.memberAddresses(conversation.id)
        return members.ifEmpty { listOf(conversation.address) }
    }

    private suspend fun dispatch(
        messageId: Long,
        addresses: List<String>,
        body: String,
        media: List<PendingAttachment>,
    ) {
        if (addresses.isEmpty()) {
            store.updateStatus(messageId, MessageStatus.FAILED)
            return
        }
        val registered = rcs.isRegistered()
        val transport = MessageTransport.choose(registered, media.isNotEmpty(), addresses.size)
        try {
            when (transport) {
                MessageTransport.MMS -> mmsSender.send(
                    messageId,
                    addresses,
                    body,
                    media,
                )
                MessageTransport.RCS -> {
                    Log.i(TAG, "RCS is registered; no app send API, falling back to SMS")
                    smsSender.send(messageId, addresses.first(), body)
                }
                else -> smsSender.send(messageId, addresses.first(), body)
            }
        } catch (error: SecurityException) {
            Log.w(TAG, "Message send blocked", error)
            failSend(messageId)
        } catch (error: IllegalArgumentException) {
            Log.w(TAG, "Message send rejected", error)
            failSend(messageId)
        } catch (error: IOException) {
            Log.w(TAG, "Message send could not read the attachment", error)
            failSend(messageId)
        }
    }

    private suspend fun failSend(messageId: Long) {
        val message = store.getMessage(messageId)
        store.updateStatus(messageId, MessageStatus.FAILED)
        if (message?.reactionOf != null) store.revertOutgoingReaction(messageId)
    }

    suspend fun markDelivery(messageId: Long, sent: Boolean) = withContext(Dispatchers.IO) {
        val message = store.getMessage(messageId) ?: return@withContext
        store.updateStatus(messageId, if (sent) MessageStatus.SENT else MessageStatus.FAILED)
        if (!sent && message.reactionOf != null) store.revertOutgoingReaction(messageId)
        if (sent && message.providerKey == null) {
            val conversation = store.getConversation(message.conversationId) ?: return@withContext
            val grouped = store.memberAddresses(conversation.id).size > 1
            if (!grouped) {
                val key = smsSender.archiveSent(conversation.address, message.body, message.sentAt)
                if (key != null) store.attachProviderKey(messageId, key)
            }
        }
    }

    suspend fun logStoredMessages(conversationId: Long) {
        val stored = store.latestMessages(conversationId, limit = 20)
        stored.forEach { message ->
            val direction = if (message.outgoing) "out" else "in"
            val media = message.mediaMime ?: if (message.mediaPath.isNullOrBlank()) "no-media" else "media"
            Log.i(TAG, "Stored $direction id=${message.id} $media: ${message.body}")
        }
    }

    suspend fun acceptDeliveredSms(address: String, body: String, sentAt: Long) {
        if (BlockedNumbers.isBlocked(context, address)) {
            Log.i(TAG, "Ignored a text from a blocked number")
            return
        }
        Log.i(TAG, "Incoming SMS from $address: $body")
        val providerKey = withContext(Dispatchers.IO) {
            smsSender.archiveIncoming(address, body, sentAt)
        }
        ingestIncoming(address, body, sentAt, providerKey)
    }

    suspend fun acceptDeliveredMms(
        address: String,
        body: String,
        sentAt: Long,
        media: ByteArray?,
        mediaMime: String?,
        transactionId: String?,
        existingMessageId: Long = -1L,
        mediaParts: List<Pair<String, ByteArray>> = emptyList(),
    ) = withContext(Dispatchers.IO) {
        if (BlockedNumbers.isBlocked(context, address)) {
            Log.i(TAG, "Ignored a picture message from a blocked number")
            return@withContext
        }
        val incoming = mediaParts.filter { it.second.isNotEmpty() }.ifEmpty {
            if (media != null && media.isNotEmpty() && !mediaMime.isNullOrBlank()) {
                listOf(mediaMime to media)
            } else {
                emptyList()
            }
        }
        val bytes = incoming.sumOf { it.second.size }
        Log.i(TAG, "Incoming MMS from $address parts=${incoming.size} media=$bytes: $body")
        if (body.isBlank() && incoming.isEmpty()) return@withContext
        val stable = transactionId?.takeIf { it.isNotBlank() }?.let { "mms:$it" }
        val alreadyStored = stable?.let { store.messageIdForProviderKey(it) }
        if (alreadyStored != null && alreadyStored != existingMessageId) {
            if (existingMessageId > 0) store.updateStatus(existingMessageId, MessageStatus.FAILED)
            return@withContext
        }
        val providerKey = stable ?: mmsArchive.insertIncoming(address, body, sentAt, media, mediaMime, incoming)
        val stored = incoming.map { (mime, data) ->
            PendingAttachment(path = attachments.save(data, mime), mime = mime)
        }
        val first = stored.firstOrNull()
        val encoded = MessageAttachments.encode(stored).ifBlank { null }
        if (existingMessageId > 0) {
            val key = providerKey
            if (key == null) {
                store.updateStatus(existingMessageId, MessageStatus.FAILED)
                return@withContext
            }
            store.completeDownload(
                existingMessageId,
                body,
                sentAt,
                key,
                first?.path,
                first?.mime,
                encoded,
            )
            val conversationId = store.getMessage(existingMessageId)?.conversationId ?: return@withContext
            publishIncoming(conversationId)
            return@withContext
        }
        ingestIncoming(address, body, sentAt, providerKey, first?.path, first?.mime, encoded)
    }

    /**
     * Keeps a failed download visible. `downloadMultimediaMessage` only writes the PDU into a
     * cache file, so the content-location is stored on the message and used for the retry.
     */
    suspend fun recordMmsDownloadFailure(
        address: String,
        downloadUrl: String,
        existingMessageId: Long,
    ) = withContext(Dispatchers.IO) {
        Log.w(TAG, "MMS download kept for retry $downloadUrl")
        if (existingMessageId > 0) {
            store.updateStatus(existingMessageId, MessageStatus.FAILED)
            val conversationId = store.getMessage(existingMessageId)?.conversationId
            if (conversationId != null) publishIncoming(conversationId)
            return@withContext
        }
        if (PhoneNumbers.matchKey(address).isEmpty() || downloadUrl.isBlank()) return@withContext
        val providerKey = DOWNLOAD_KEY_PREFIX + downloadUrl
        val existing = store.messageIdForProviderKey(providerKey)
        if (existing != null) {
            store.updateStatus(existing, MessageStatus.FAILED)
            store.getMessage(existing)?.let { publishIncoming(it.conversationId) }
            return@withContext
        }
        val conversationId = store.openConversation(
            address = address,
            title = address,
            photoUri = null,
            lookupKey = null,
            manual = false,
        )
        val active = ActiveConversation.id.value == conversationId
        store.addMessage(
            message = MessageEntity(
                conversationId = conversationId,
                body = context.getString(R.string.mms_download_failed),
                sentAt = System.currentTimeMillis(),
                outgoing = false,
                status = MessageStatus.FAILED,
                seen = active,
                providerKey = providerKey,
            ),
            countUnread = !active,
        )
        publishIncoming(conversationId)
    }

    suspend fun ingestIncoming(
        address: String,
        body: String,
        sentAt: Long,
        providerKey: String?,
        mediaPath: String? = null,
        mediaMime: String? = null,
        attachments: String? = null,
    ) =
        withContext(Dispatchers.IO) {
            if (PhoneNumbers.matchKey(address).isEmpty()) return@withContext
            val conversationId = store.openConversation(
                address = address,
                title = address,
                photoUri = null,
                lookupKey = null,
                manual = false,
            )
            val active = ActiveConversation.id.value == conversationId
            val multimedia = mediaPath != null || attachments != null || providerKey?.startsWith("mms:") == true
            if (multimedia) {
                if (!providerKey.isNullOrBlank() && store.hasProviderKey(providerKey)) return@withContext
                store.addMessage(
                    message = MessageEntity(
                        conversationId = conversationId,
                        body = body,
                        sentAt = sentAt,
                        outgoing = false,
                        status = MessageStatus.RECEIVED,
                        seen = active,
                        providerKey = providerKey,
                        mediaPath = mediaPath,
                        mediaMime = mediaMime,
                        attachments = attachments,
                    ),
                    countUnread = true,
                )
            } else if (!providerKey.isNullOrBlank()) {
                store.importMessages(
                    listOf(
                        ImportedSms(
                            providerKey = providerKey,
                            address = address,
                            body = body,
                            sentAt = sentAt,
                            outgoing = false,
                            seen = active,
                            status = MessageStatus.RECEIVED,
                        ),
                    ),
                )
                store.refreshUnread(conversationId)
            } else {
                store.addMessage(
                    message = MessageEntity(
                        conversationId = conversationId,
                        body = body,
                        sentAt = sentAt,
                        outgoing = false,
                        status = MessageStatus.RECEIVED,
                        seen = active,
                        providerKey = null,
                    ),
                    countUnread = true,
                )
            }
            publishIncoming(conversationId)
        }

    private suspend fun publishIncoming(conversationId: Long) {
        val conversation = store.getConversation(conversationId) ?: return
        if (ActiveConversation.id.value == conversationId) {
            notifications.cancel(conversationId)
        } else {
            notifications.showIncoming(
                conversation = conversation,
                recent = store.latestMessages(conversationId, RECENT_FOR_NOTIFICATION),
                quickReplies = quickReplies.current(),
            )
        }
    }

    private fun ContactEntity.toPerson() = GroupPerson(
        matchKey = matchKey,
        address = phoneNumber,
        title = displayName.ifBlank { phoneNumber },
    )

    private fun hasPermission(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    data class AttachmentBatch(val attachments: List<PendingAttachment>, val skipped: Int)

    data class FileBatch(
        val attachments: List<PendingAttachment>,
        val skipped: Int,
        val rejected: Int,
    )

    private fun displayName(uri: Uri): String? = runCatching {
        val cursor = context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null,
        ) ?: return uri.lastPathSegment
        cursor.use {
            if (!it.moveToFirst()) return uri.lastPathSegment
            return it.getString(0) ?: uri.lastPathSegment
        }
    }.getOrElse { uri.lastPathSegment }

    private fun writeCard(draft: VCardDraft): PendingAttachment? {
        val card = draft.toCard()
        val empty = card.name.isBlank() && card.phones.isEmpty() && card.emails.isEmpty() &&
            card.addresses.isEmpty() && card.websites.isEmpty() && card.dates.isEmpty() && card.note.isBlank()
        if (empty) return null
        val path = attachments.save(VCards.write(card).toByteArray(Charsets.UTF_8), VCards.MIME)
        return PendingAttachment(path, VCards.MIME)
    }

    private suspend fun phonesFallback(lookupKey: String): VCardDraft? {
        val rows = store.phonesFor(lookupKey)
        if (rows.isEmpty()) return null
        val fields = ArrayList<VCardField>()
        val name = rows.first().displayName
        if (name.isNotBlank()) fields += VCardField("Name", VCardDetail.Name(name), selected = false)
        rows.forEachIndexed { index, row ->
            fields += VCardField(
                label = "Phone",
                detail = VCardDetail.Phone(row.phoneNumber, VCardKind.OTHER),
                selected = false,
                primary = index == 0,
            )
        }
        return VCardDraft(lookupKey, fields)
    }

    private companion object {
        const val TAG = "Steamboat"
        const val MAX_BODY = 5_000
        const val RECENT_FOR_NOTIFICATION = 8
        const val DOWNLOAD_KEY_PREFIX = "mms-download:"
    }
}
