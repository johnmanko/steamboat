package com.johnmanko.app.steamboat.ui.inbox

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.Composable
import androidx.paging.cachedIn
import com.johnmanko.app.steamboat.data.db.ConversationMemberEntity
import com.johnmanko.app.steamboat.data.repo.MessagingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class InboxViewModel(private val repository: MessagingRepository) : ViewModel() {
    val query = MutableStateFlow("")
    private val _searchOpen = MutableStateFlow(false)
    val searchOpen = _searchOpen.asStateFlow()
    private val _pinsOnly = MutableStateFlow(false)
    val pinsOnly = _pinsOnly.asStateFlow()
    private val _mediaOnly = MutableStateFlow(false)
    val mediaOnly = _mediaOnly.asStateFlow()
    val conversations = repository.conversations(query).cachedIn(viewModelScope)
    val memberFaces = repository.observeAllMemberFaces()
        .map { faces -> faces.groupBy { it.conversationId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())
    val hits = repository.messageHits(query, _pinsOnly, _mediaOnly).cachedIn(viewModelScope)
    private val _refreshing = MutableStateFlow(false)
    val refreshing = _refreshing.asStateFlow()
    var blockedKeys by mutableStateOf(emptySet<String>())
        private set

    init {
        reloadBlocked()
    }

    fun onQuery(value: String) {
        query.value = value
    }

    fun openSearch() {
        _searchOpen.value = true
    }

    fun closeSearch() {
        _searchOpen.value = false
        query.value = ""
        _pinsOnly.value = false
        _mediaOnly.value = false
    }

    fun togglePinsOnly() {
        _pinsOnly.value = !_pinsOnly.value
    }

    fun toggleMediaOnly() {
        _mediaOnly.value = !_mediaOnly.value
    }

    fun refresh() {
        viewModelScope.launch {
            _refreshing.value = true
            try {
                importLatest()
            } finally {
                _refreshing.value = false
            }
        }
    }

    /** Copies texts that arrived while the app was away, before the list pins to the top. */
    suspend fun importLatest() {
        repository.syncContacts()
        repository.importSms()
    }

    suspend fun members(conversationId: Long): List<ConversationMemberEntity> =
        repository.conversationMembers(conversationId)

    suspend fun conversation(conversationId: Long) = repository.getConversation(conversationId)

    fun reloadBlocked() {
        viewModelScope.launch {
            blockedKeys = repository.blockedMatchKeys()
        }
    }

    fun blockNumbers(
        addresses: List<String>,
        conversationId: Long,
        removeMessages: Boolean,
        group: Boolean,
        onFinished: (Boolean) -> Unit,
    ) {
        viewModelScope.launch {
            val blocked = repository.blockNumbers(addresses, conversationId, removeMessages, group)
            blockedKeys = repository.blockedMatchKeys()
            onFinished(blocked)
        }
    }

    fun unblockNumbers(addresses: List<String>, onFinished: (Boolean) -> Unit) {
        viewModelScope.launch {
            val unblocked = addresses.isNotEmpty() && addresses.all { repository.unblockNumber(it) }
            blockedKeys = repository.blockedMatchKeys()
            onFinished(unblocked)
        }
    }

    fun setPinned(ids: Collection<Long>, pinned: Boolean) {
        viewModelScope.launch {
            ids.forEach { repository.setPinned(it, pinned) }
        }
    }

    fun deleteConversations(ids: Collection<Long>) {
        viewModelScope.launch {
            ids.forEach { repository.deleteConversation(it) }
        }
    }
}

@Composable
fun inboxViewModel(repository: MessagingRepository): InboxViewModel = viewModel(
    factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = InboxViewModel(repository) as T
    },
)
