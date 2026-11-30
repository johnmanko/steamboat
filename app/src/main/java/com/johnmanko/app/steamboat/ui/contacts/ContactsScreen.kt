package com.johnmanko.app.steamboat.ui.contacts

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.ContactsContract
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.paging.compose.itemKey
import com.johnmanko.app.steamboat.R
import com.johnmanko.app.steamboat.data.db.ContactEntity
import com.johnmanko.app.steamboat.ui.block.BlockedSendNotice
import com.johnmanko.app.steamboat.ui.block.UnblockNumberDialog
import com.johnmanko.app.steamboat.ui.components.PastelAvatar
import com.johnmanko.app.steamboat.ui.theme.washContentColor
import com.johnmanko.app.steamboat.ui.theme.washTopBarColors
import com.johnmanko.app.steamboat.domain.PhoneNumbers
import com.johnmanko.app.steamboat.ui.format.formatPhone
import androidx.compose.foundation.layout.Row

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsRoute(
    mode: ContactsMode,
    conversationId: Long?,
    viewModel: ContactsViewModel,
    onBack: () -> Unit,
    onOpenThread: (Long) -> Unit,
    onLinked: () -> Unit,
) {
    val contacts = viewModel.contacts.collectAsLazyPagingItems()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    val granted = remember(tick) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        tick += 1
        viewModel.refresh()
    }
    val addInContacts = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        viewModel.refresh()
    }
    fun addTypedNumber(number: String) {
        val intent = Intent(ContactsContract.Intents.Insert.ACTION).apply {
            type = ContactsContract.RawContacts.CONTENT_TYPE
            putExtra(ContactsContract.Intents.Insert.PHONE, formatPhone(number))
        }
        try {
            addInContacts.launch(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, R.string.contact_not_saved, Toast.LENGTH_LONG).show()
        }
    }
    LaunchedEffect(granted) {
        if (granted) viewModel.refresh()
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.reloadBlocked()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val choosingRecipient = mode == ContactsMode.NewMessage || mode == ContactsMode.Forward
    var unblockRequest by remember { mutableStateOf<List<String>?>(null) }
    fun askUnblock(number: String) {
        unblockRequest = listOf(number)
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = washContentColor(),
        topBar = {
            TopAppBar(
                colors = washTopBarColors(),
                title = {
                    Text(
                        stringResource(
                            when (mode) {
                                ContactsMode.Link -> R.string.link_title
                                ContactsMode.Add -> R.string.add_person
                                ContactsMode.Forward -> R.string.forward
                                ContactsMode.NewMessage -> R.string.contacts_title
                            },
                        ),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    if (choosingRecipient && viewModel.selected.isNotEmpty()) {
                        TextButton(onClick = { viewModel.startSelected(onOpenThread) }) {
                            Text(stringResource(R.string.message_selected))
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (!granted) {
                Column(Modifier.padding(24.dp)) {
                    Text(stringResource(R.string.contacts_permission_body))
                    Button(
                        onClick = { launcher.launch(Manifest.permission.READ_CONTACTS) },
                        modifier = Modifier.padding(top = 12.dp),
                    ) { Text(stringResource(R.string.allow_contacts)) }
                }
                return@Column
            }
            TextField(
                value = query,
                onValueChange = viewModel::onQuery,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text(stringResource(R.string.search)) },
                singleLine = true,
            )
            val typedNumber = viewModel.messageNumber
            val typedBlocked = typedNumber != null &&
                PhoneNumbers.matchKey(typedNumber) in viewModel.blockedKeys
            if (choosingRecipient && viewModel.selected.isEmpty() && typedNumber != null) {
                if (typedBlocked) {
                    BlockedSendNotice(
                        several = false,
                        onUnblock = { askUnblock(typedNumber) },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                } else {
                    Button(
                        onClick = { viewModel.messageTypedNumber(typedNumber, onOpenThread) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                    ) { Text(stringResource(R.string.message_number, formatPhone(typedNumber))) }
                }
            }
            when {
                contacts.loadState.refresh is LoadState.Loading && contacts.itemCount == 0 -> {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                contacts.itemCount == 0 && contacts.loadState.refresh is LoadState.NotLoading -> {
                    Column(Modifier.padding(24.dp).weight(1f)) {
                        Text(stringResource(if (query.isBlank()) R.string.no_contacts else R.string.no_matches))
                        val typed = PhoneNumbers.newContactNumber(query)
                        if (choosingRecipient && typed != null) {
                            Button(
                                onClick = { addTypedNumber(typed) },
                                modifier = Modifier.padding(top = 12.dp),
                            ) { Text(stringResource(R.string.add_number, formatPhone(typed))) }
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 24.dp),
                    ) {
                        items(
                            count = contacts.itemCount,
                            key = contacts.itemKey { "${it.lookupKey}:${it.matchKey}" },
                            contentType = contacts.itemContentType { "contact" },
                        ) { index ->
                            val contact = contacts[index] ?: return@items
                            val picked = viewModel.selected.any { it.matchKey == contact.matchKey }
                            val blocked = choosingRecipient && contact.matchKey in viewModel.blockedKeys
                            ContactRow(
                                contact = contact,
                                selected = picked && choosingRecipient,
                                blocked = blocked,
                                onUnblock = { askUnblock(contact.phoneNumber) },
                            ) {
                                when (mode) {
                                    ContactsMode.NewMessage, ContactsMode.Forward -> viewModel.toggle(contact)
                                    ContactsMode.Link -> {
                                        val id = conversationId ?: return@ContactRow
                                        viewModel.link(id, contact, onLinked)
                                    }
                                    ContactsMode.Add -> {
                                        val id = conversationId ?: return@ContactRow
                                        viewModel.add(id, contact, onOpenThread)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    UnblockNumberDialog(
        addresses = unblockRequest,
        onDismiss = { unblockRequest = null },
        onConfirm = {
            val number = unblockRequest?.firstOrNull()
            unblockRequest = null
            if (number == null) return@UnblockNumberDialog
            viewModel.unblock(number) { unblocked ->
                Toast.makeText(
                    context,
                    if (unblocked) R.string.number_unblocked else R.string.block_unavailable,
                    Toast.LENGTH_SHORT,
                ).show()
            }
        },
    )
}

@Composable
private fun ContactRow(
    contact: ContactEntity,
    selected: Boolean,
    blocked: Boolean,
    onUnblock: () -> Unit,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (blocked) Modifier else Modifier.clickable(onClick = onClick))
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f).alpha(if (blocked) 0.38f else 1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PastelAvatar(title = contact.displayName, key = contact.matchKey, size = 44.dp)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(
                    text = contact.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = formatPhone(contact.phoneNumber),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (blocked) {
            IconButton(onClick = onUnblock) {
                Icon(
                    Icons.Filled.LockOpen,
                    contentDescription = stringResource(R.string.unblock),
                )
            }
        } else if (selected) {
            Icon(
                Icons.Filled.Check,
                contentDescription = null,
                modifier = Modifier.padding(start = 8.dp).size(22.dp),
            )
        }
    }
}
