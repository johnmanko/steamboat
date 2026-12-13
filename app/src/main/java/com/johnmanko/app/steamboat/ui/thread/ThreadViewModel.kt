package com.johnmanko.app.steamboat.ui.thread

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.cachedIn
import com.johnmanko.app.steamboat.data.db.MessageReactionEntity
import com.johnmanko.app.steamboat.data.repo.MessagingRepository
import com.johnmanko.app.steamboat.di.ComposerDraft
import com.johnmanko.app.steamboat.di.OpenRequestBus
import com.johnmanko.app.steamboat.domain.MessageAttachments
import com.johnmanko.app.steamboat.domain.PendingAttachment
import com.johnmanko.app.steamboat.domain.VCardDraft
import com.johnmanko.app.steamboat.domain.VCardField
import com.johnmanko.app.steamboat.domain.PhoneNumbers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CardEditor(
    val path: String?,
    val fields: List<VCardField>,
    val lookupKey: String?,
)

class ThreadViewModel(
    private val conversationId: Long,
    private val repository: MessagingRepository,
    private val navigator: OpenRequestBus,
) : ViewModel() {
    val conversation = repository.observeConversation(conversationId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val members = repository.observeMembers(conversationId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val memberFaces = repository.observeMemberFaces(conversationId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val messages = repository.messages(conversationId).cachedIn(viewModelScope)
    val pinnedMessages = repository.observePinnedMessages(conversationId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val reactions = repository.observeReactions(conversationId)
        .map { rows -> rows.groupBy { it.messageId } }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            emptyMap<Long, List<MessageReactionEntity>>(),
        )
    var composer by mutableStateOf("")
        private set
    var attachments by mutableStateOf<List<PendingAttachment>>(emptyList())
        private set
    var cardEditor by mutableStateOf<CardEditor?>(null)
        private set
    var imagesLeftOff by mutableStateOf(0)
        private set
    var filesRejected by mutableStateOf(0)
        private set
    var knownContact by mutableStateOf(false)
        private set
    var contactSaved by mutableStateOf<Boolean?>(null)
        private set
    var blockedAddresses by mutableStateOf<List<String>>(emptyList())
        private set
    private var draftSave: Job? = null
    private var draftRestored = false
    var keyboardRequest by mutableIntStateOf(0)
        private set

    init {
        viewModelScope.launch {
            navigator.composeRequests.collect { id ->
                if (id == conversationId) keyboardRequest += 1
            }
        }
        viewModelScope.launch {
            navigator.contactCards.collect { (id, lookupKey) ->
                if (id == conversationId) beginContactCard(lookupKey)
            }
        }
        navigator.takeDraft(conversationId)?.let {
            draftRestored = true
            prefill(it)
        }
        viewModelScope.launch {
            navigator.conversationId.collect { requested ->
                if (requested == conversationId) {
                    navigator.takeDraft(conversationId)?.let { applyDraft(it.text) }
                }
            }
        }
        viewModelScope.launch {
            navigator.draftReady.collect { id ->
                if (id == conversationId) navigator.takeDraft(id)?.let(::prefill)
            }
        }
        viewModelScope.launch {
            combine(conversation, members) { current, people ->
                if (people.size >= 2) {
                    people.map { it.address }.filter { it.isNotBlank() }
                } else {
                    listOfNotNull(current?.address).filter { it.isNotBlank() }
                }
            }.collect { addresses ->
                applyBlocked(addresses)
            }
        }
        viewModelScope.launch { repository.markRead(conversationId) }
        viewModelScope.launch {
            conversation.collect { current ->
                if (draftRestored || current == null) return@collect
                draftRestored = true
                if (composer.isNotEmpty() || attachments.isNotEmpty()) return@collect
                if (!current.hasDraft()) return@collect
                composer = current.draftBody
                attachments = MessageAttachments.decode(current.draftAttachments)
            }
        }
        viewModelScope.launch { repository.logStoredMessages(conversationId) }
        viewModelScope.launch {
            conversation.collect { current ->
                val key = current?.matchKey.orEmpty()
                knownContact = repository.hasContact(key)
            }
        }
    }

    fun saveContact(name: String) {
        viewModelScope.launch {
            contactSaved = repository.addContact(conversationId, name)
        }
    }

    fun clearContactSaved() {
        contactSaved = null
    }

    fun setPinned(pinned: Boolean) {
        viewModelScope.launch { repository.setPinned(conversationId, pinned) }
    }

    fun onComposerChange(value: String) {
        composer = value
        if (!draftRestored) {
            if (value.isBlank() && attachments.isEmpty()) return
            draftRestored = true
        }
        scheduleDraftSave()
    }

    fun useReply(phrase: String) {
        composer = phrase
        scheduleDraftSave()
    }

    fun applyDraft(text: String) {
        if (composer.isBlank()) composer = text
    }

    fun prefill(draft: ComposerDraft) {
        val previous = attachments
        composer = draft.text
        attachments = draft.media
        scheduleDraftSave()
        if (previous.isEmpty()) return
        viewModelScope.launch { previous.forEach { repository.discardAttachment(it) } }
    }

    fun clearImagesLeftOff() {
        imagesLeftOff = 0
    }

    fun clearFilesRejected() {
        filesRejected = 0
    }

    fun beginContactCard(lookupKey: String) {
        if (lookupKey.isBlank()) return
        viewModelScope.launch {
            val draft = repository.newContactCard(lookupKey) ?: return@launch
            if (draft.fields.isEmpty()) return@launch
            cardEditor = CardEditor(path = null, fields = draft.fields, lookupKey = draft.lookupKey)
        }
    }

    fun editContactCard(path: String) {
        viewModelScope.launch {
            val draft = repository.editContactCard(path) ?: return@launch
            cardEditor = CardEditor(path = path, fields = draft.fields, lookupKey = draft.lookupKey)
        }
    }

    fun dismissCardEditor() {
        cardEditor = null
    }

    fun confirmCardEditor(fields: List<VCardField>) {
        val editor = cardEditor ?: return
        val draft = VCardDraft(editor.lookupKey, fields)
        val replacing = editor.path
        cardEditor = null
        viewModelScope.launch {
            if (replacing == null) {
                val before = attachments.size
                val batch = repository.attachContactCard(attachments, draft)
                attachments = batch.attachments
                if (batch.skipped > 0) imagesLeftOff += 1
                if (batch.attachments.size != before) scheduleDraftSave()
            } else {
                val updated = repository.replaceContactCard(replacing, draft) ?: return@launch
                attachments = attachments.map { if (it.path == replacing) updated else it }
                scheduleDraftSave()
            }
        }
    }

    fun saveContactCard(path: String, onFinished: (Boolean) -> Unit) {
        viewModelScope.launch {
            onFinished(repository.saveContactCard(path))
        }
    }

    fun attachFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val before = attachments.size
            val batch = repository.addFiles(attachments, uris)
            attachments = batch.attachments
            if (batch.skipped > 0) imagesLeftOff += 1
            if (batch.rejected > 0) filesRejected += batch.rejected
            if (batch.attachments.size != before) scheduleDraftSave()
        }
    }

    fun attach(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val batch = repository.addAttachments(attachments, uris)
            attachments = batch.attachments
            if (batch.skipped > 0) imagesLeftOff += 1
            scheduleDraftSave()
        }
    }

    /** A pasted message keeps every image, including a set that is already over the send limit. */
    fun attachPasted(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val staged = uris.mapNotNull { uri ->
                runCatching { repository.stageAttachment(uri) }.getOrNull()
            }
            if (staged.isNotEmpty()) attachments = attachments + staged
            scheduleDraftSave()
        }
    }

    fun removeAttachment(path: String) {
        val current = attachments.find { it.path == path } ?: return
        attachments = attachments.filterNot { it.path == path }
        scheduleDraftSave()
        viewModelScope.launch { repository.discardAttachment(current) }
    }

    fun refreshBlocked() {
        viewModelScope.launch { applyBlocked(recipientAddresses()) }
    }

    fun unblockRecipients(onFinished: (Boolean) -> Unit) {
        viewModelScope.launch {
            val targets = blockedAddresses.toList()
            val unblocked = targets.isNotEmpty() && targets.all { repository.unblockNumber(it) }
            applyBlocked(recipientAddresses())
            onFinished(unblocked)
        }
    }

    private suspend fun applyBlocked(addresses: List<String>) {
        val keys = repository.blockedMatchKeys()
        blockedAddresses = addresses.filter { PhoneNumbers.matchKey(it) in keys }
    }

    private fun recipientAddresses(): List<String> {
        val people = members.value
        val current = conversation.value
        return if (people.size >= 2) {
            people.map { it.address }.filter { it.isNotBlank() }
        } else {
            listOfNotNull(current?.address).filter { it.isNotBlank() }
        }
    }

    fun send() {
        if (blockedAddresses.isNotEmpty()) return
        val body = composer
        val pending = attachments
        if (body.isBlank() && pending.isEmpty()) return
        draftSave?.cancel()
        composer = ""
        attachments = emptyList()
        viewModelScope.launch {
            repository.clearDraft(conversationId)
            repository.send(conversationId, body, pending)
        }
    }

    fun schedule(sendAt: Long) {
        if (blockedAddresses.isNotEmpty()) return
        val body = composer
        val pending = attachments
        if (body.isBlank() && pending.isEmpty()) return
        draftSave?.cancel()
        composer = ""
        attachments = emptyList()
        viewModelScope.launch {
            repository.clearDraft(conversationId)
            repository.schedule(conversationId, body, pending, sendAt)
        }
    }

    fun cancelScheduled(messageId: Long) {
        viewModelScope.launch { repository.cancelScheduled(messageId) }
    }

    fun reschedule(messageId: Long, sendAt: Long) {
        viewModelScope.launch { repository.reschedule(messageId, sendAt) }
    }

    fun sendScheduledNow(messageId: Long) {
        viewModelScope.launch { repository.sendScheduledNow(messageId) }
    }

    override fun onCleared() {
        draftSave?.cancel()
        if (!draftRestored && composer.isBlank() && attachments.isEmpty()) return
        val body = composer
        val media = attachments.toList()
        kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
            if (body.isBlank() && media.isEmpty()) repository.clearDraft(conversationId)
            else repository.saveDraft(conversationId, body, media)
        }
    }

    private fun scheduleDraftSave() {
        draftSave?.cancel()
        val body = composer
        val media = attachments.toList()
        draftSave = viewModelScope.launch {
            delay(250)
            if (body.isBlank() && media.isEmpty()) repository.clearDraft(conversationId)
            else repository.saveDraft(conversationId, body, media)
        }
    }

    fun react(messageId: Long, emoji: String) {
        if (blockedAddresses.isNotEmpty()) return
        viewModelScope.launch { repository.react(conversationId, messageId, emoji) }
    }

    fun retry(messageId: Long) {
        viewModelScope.launch { repository.retry(messageId) }
    }

    fun setMessagePinned(messageId: Long, pinned: Boolean, note: String? = null) {
        viewModelScope.launch { repository.setMessagePinned(messageId, pinned, note) }
    }

    fun setMessageNote(messageId: Long, note: String) {
        viewModelScope.launch { repository.setMessageNote(messageId, note) }
    }

    fun unlink() {
        viewModelScope.launch { repository.unlinkContact(conversationId) }
    }

    fun removePerson(matchKey: String, onOpened: (Long) -> Unit) {
        viewModelScope.launch {
            val opened = repository.removePerson(conversationId, matchKey)
            if (opened != conversationId) onOpened(opened)
        }
    }

    fun setGroupName(name: String) {
        viewModelScope.launch { repository.setGroupName(conversationId, name) }
    }

    fun blockNumbers(
        addresses: List<String>,
        removeMessages: Boolean,
        group: Boolean,
        onFinished: (Boolean) -> Unit,
    ) {
        viewModelScope.launch {
            val blocked = repository.blockNumbers(addresses, conversationId, removeMessages, group)
            applyBlocked(recipientAddresses())
            onFinished(blocked)
        }
    }

    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteConversation(conversationId)
            onDeleted()
        }
    }
}

@Composable
fun threadViewModel(
    conversationId: Long,
    repository: MessagingRepository,
    navigator: OpenRequestBus,
): ThreadViewModel = viewModel(
    key = "thread-$conversationId",
    factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ThreadViewModel(conversationId, repository, navigator) as T
    },
)
