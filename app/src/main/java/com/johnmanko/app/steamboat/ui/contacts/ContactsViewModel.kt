package com.johnmanko.app.steamboat.ui.contacts

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.cachedIn
import com.johnmanko.app.steamboat.data.db.ContactEntity
import com.johnmanko.app.steamboat.data.repo.MessagingRepository
import com.johnmanko.app.steamboat.domain.PhoneNumbers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

data class AddedNumber(val matchKey: String, val address: String)

enum class ContactsMode { NewMessage, Link, Add, Forward, SendCard }

class ContactsViewModel(
    private val repository: MessagingRepository,
    people: Boolean = false,
) : ViewModel() {
    val query = MutableStateFlow("")
    val contacts = repository.contacts(query, people).cachedIn(viewModelScope)
    var selected by mutableStateOf(emptyList<ContactEntity>())
        private set
    var messageNumber by mutableStateOf<String?>(null)
        private set
    var added by mutableStateOf(emptyList<AddedNumber>())
        private set
    /** True when the typed number belongs to a contact. */
    var typedMatchesContact by mutableStateOf(false)
        private set
    var blockedKeys by mutableStateOf(emptySet<String>())
        private set
    private var matchGeneration = 0

    init {
        reloadBlocked()
    }

    fun onQuery(value: String) {
        query.value = value
        val number = PhoneNumbers.newContactNumber(value)
        messageNumber = number
        val key = number?.let(PhoneNumbers::matchKey).orEmpty()
        val generation = ++matchGeneration
        if (key.isEmpty()) {
            typedMatchesContact = false
            return
        }
        viewModelScope.launch {
            val matches = repository.hasContact(key)
            if (generation == matchGeneration) typedMatchesContact = matches
        }
    }

    fun addTypedNumber() {
        val raw = messageNumber ?: return
        val key = PhoneNumbers.matchKey(raw)
        if (key.isEmpty() || key in blockedKeys || typedMatchesContact) return
        if (added.none { it.matchKey == key } && selected.none { it.matchKey == key }) {
            added = added + AddedNumber(key, PhoneNumbers.display(raw))
        }
    }

    fun removeAdded(matchKey: String) {
        added = added.filterNot { it.matchKey == matchKey }
    }

    fun loadPhones(lookupKey: String, onReady: (List<ContactEntity>) -> Unit) {
        viewModelScope.launch { onReady(repository.contactPhones(lookupKey)) }
    }

    fun toggle(contact: ContactEntity) {
        if (contact.matchKey in blockedKeys) return
        selected = if (selected.any { it.matchKey == contact.matchKey }) {
            selected.filterNot { it.matchKey == contact.matchKey }
        } else {
            selected + contact
        }
    }

    fun startSelected(onReady: (Long) -> Unit) {
        val people = selected
        val numbers = added.map { it.address }
        if (people.isEmpty() && numbers.isEmpty()) return
        viewModelScope.launch {
            val id = repository.openRecipients(people, numbers)
            if (id > 0L) onReady(id)
        }
    }

    fun add(conversationId: Long, contact: ContactEntity, onReady: (Long) -> Unit) {
        viewModelScope.launch {
            onReady(repository.addPerson(conversationId, contact))
        }
    }

    fun refresh() {
        viewModelScope.launch {
            repository.syncContacts()
            val number = PhoneNumbers.newContactNumber(query.value)
            messageNumber = number
            val key = number?.let(PhoneNumbers::matchKey).orEmpty()
            val generation = matchGeneration
            val matches = key.isNotEmpty() && repository.hasContact(key)
            if (generation == matchGeneration) typedMatchesContact = matches
            blockedKeys = repository.blockedMatchKeys()
        }
    }

    fun reloadBlocked() {
        viewModelScope.launch {
            blockedKeys = repository.blockedMatchKeys()
        }
    }

    fun unblock(number: String, onFinished: (Boolean) -> Unit) {
        viewModelScope.launch {
            val unblocked = repository.unblockNumber(number)
            if (unblocked) blockedKeys = blockedKeys - PhoneNumbers.matchKey(number)
            onFinished(unblocked)
        }
    }

    fun start(contact: ContactEntity, onReady: (Long) -> Unit) {
        viewModelScope.launch {
            onReady(repository.openConversation(contact))
        }
    }

    fun link(conversationId: Long, contact: ContactEntity, onReady: () -> Unit) {
        viewModelScope.launch {
            repository.linkContact(conversationId, contact)
            onReady()
        }
    }
}

@Composable
fun contactsViewModel(repository: MessagingRepository, people: Boolean = false): ContactsViewModel = viewModel(
    factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ContactsViewModel(repository, people) as T
    },
)
