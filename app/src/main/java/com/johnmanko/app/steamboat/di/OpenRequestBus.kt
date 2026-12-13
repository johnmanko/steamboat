package com.johnmanko.app.steamboat.di

import com.johnmanko.app.steamboat.domain.PendingAttachment
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

data class ComposerDraft(
    val text: String = "",
    val media: List<PendingAttachment> = emptyList(),
    /** True when these files belong to this draft and should be deleted if it is abandoned. */
    val owned: Boolean = false,
)

class OpenRequestBus {
    private val drafts = ConcurrentHashMap<Long, ComposerDraft>()
    private val _conversationId = MutableStateFlow<Long?>(null)
    val conversationId: StateFlow<Long?> = _conversationId.asStateFlow()
    private val _draftReady = MutableSharedFlow<Long>(extraBufferCapacity = 1)
    val draftReady: SharedFlow<Long> = _draftReady.asSharedFlow()
    private val _composeRequests = MutableSharedFlow<Long>(extraBufferCapacity = 1)
    val composeRequests: SharedFlow<Long> = _composeRequests.asSharedFlow()
    private val _shareNonce = MutableStateFlow(0)
    val shareNonce: StateFlow<Int> = _shareNonce.asStateFlow()
    private val _contactCards = MutableSharedFlow<Pair<Long, String>>(extraBufferCapacity = 1)
    val contactCards: SharedFlow<Pair<Long, String>> = _contactCards.asSharedFlow()
    private var forward: ComposerDraft? = null
    private var composeOnOpen = false

    fun open(id: Long, draft: String?, compose: Boolean = false) {
        if (!draft.isNullOrBlank()) drafts[id] = ComposerDraft(text = draft)
        composeOnOpen = compose
        if (compose) _composeRequests.tryEmit(id)
        _conversationId.value = null
        _conversationId.value = id
    }

    fun takeCompose(): Boolean {
        val compose = composeOnOpen
        composeOnOpen = false
        return compose
    }

    fun stageForward(text: String, media: List<PendingAttachment>) {
        forward = ComposerDraft(text = text, media = media)
    }

    /** A file shared in from another app. The user still picks who receives it. */
    fun stageShare(media: List<PendingAttachment>) {
        if (media.isEmpty()) return
        forward = ComposerDraft(media = media, owned = true)
        _shareNonce.value += 1
    }

    fun stageContactCard(conversationId: Long, lookupKey: String) {
        _contactCards.tryEmit(conversationId to lookupKey)
    }

    fun takeForward(): ComposerDraft {
        val current = forward ?: ComposerDraft()
        forward = null
        return current
    }

    /** Puts a forwarded message on a conversation that is about to open. */
    fun stageDraft(id: Long, draft: ComposerDraft) {
        if (draft.text.isBlank() && draft.media.isEmpty()) return
        drafts[id] = draft
        _draftReady.tryEmit(id)
    }

    fun consume() {
        _conversationId.value = null
    }

    fun takeDraft(id: Long): ComposerDraft? = drafts.remove(id)
}
