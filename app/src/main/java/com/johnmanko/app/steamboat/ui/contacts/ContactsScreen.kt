package com.johnmanko.app.steamboat.ui.contacts

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.ContactsContract
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.ui.draw.clip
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.window.Dialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsRoute(
    mode: ContactsMode,
    conversationId: Long?,
    viewModel: ContactsViewModel,
    onBack: () -> Unit,
    onOpenThread: (Long) -> Unit,
    onLinked: () -> Unit,
    onCardPicked: (String) -> Unit = {},
    titleRes: Int? = null,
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
    val byName = mode == ContactsMode.SendCard || choosingRecipient
    var numberPicker by remember { mutableStateOf<List<ContactEntity>?>(null) }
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
                            titleRes ?: when (mode) {
                                ContactsMode.Link -> R.string.link_title
                                ContactsMode.Add -> R.string.add_person
                                ContactsMode.Forward -> R.string.forward
                                ContactsMode.NewMessage -> R.string.contacts_title
                                ContactsMode.SendCard -> R.string.send_contact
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
                    if (choosingRecipient && (viewModel.selected.isNotEmpty() || viewModel.added.isNotEmpty())) {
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
            val typedKey = typedNumber?.let(PhoneNumbers::matchKey).orEmpty()
            val typedBlocked = typedKey.isNotEmpty() && typedKey in viewModel.blockedKeys
            val shownContact = typedKey.isNotEmpty() && (0 until contacts.itemCount).any { index ->
                contacts[index]?.matchKey == typedKey
            }
            val alreadyChosen = typedKey.isNotEmpty() && (
                viewModel.added.any { it.matchKey == typedKey } ||
                    viewModel.selected.any { it.matchKey == typedKey }
                )
            if (choosingRecipient && typedNumber != null && typedBlocked) {
                BlockedSendNotice(
                    several = false,
                    onUnblock = { askUnblock(typedNumber) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
            if (choosingRecipient && typedNumber != null) {
                Button(
                    onClick = viewModel::addTypedNumber,
                    enabled = !typedBlocked && !shownContact && !viewModel.typedMatchesContact && !alreadyChosen,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) { Text(stringResource(R.string.add_recipient, formatPhone(typedNumber))) }
            }
            val pinned = choosingRecipient && (viewModel.added.isNotEmpty() || viewModel.selected.isNotEmpty())
            val refresh = contacts.loadState.refresh
            when {
                refresh is LoadState.Loading && contacts.itemCount == 0 && !pinned -> {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                contacts.itemCount == 0 && refresh is LoadState.NotLoading && !pinned && typedNumber == null -> {
                    Column(Modifier.padding(24.dp).weight(1f)) {
                        Text(stringResource(if (query.isBlank()) R.string.no_contacts else R.string.no_matches))
                        val typed = PhoneNumbers.newContactNumber(query)
                        if (choosingRecipient && typed != null && !typedBlocked) {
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
                        if (choosingRecipient) {
                            items(viewModel.added, key = { "added:${it.matchKey}" }) { number ->
                                SelectableRow(
                                    title = number.address,
                                    subtitle = null,
                                    avatarKey = number.matchKey,
                                    selected = true,
                                    onClick = { viewModel.removeAdded(number.matchKey) },
                                )
                            }
                            items(viewModel.selected, key = { "picked:${it.matchKey}" }) { contact ->
                                ContactRow(
                                    contact = contact,
                                    selected = true,
                                    blocked = false,
                                    onUnblock = {},
                                    onClick = { viewModel.toggle(contact) },
                                )
                            }
                            if (pinned) {
                                item(key = "contacts-header") {
                                    Text(
                                        text = stringResource(R.string.contacts_title),
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        if (contacts.itemCount == 0 && refresh is LoadState.NotLoading) {
                            item(key = "empty") {
                                Text(
                                    text = stringResource(if (query.isBlank()) R.string.no_contacts else R.string.no_matches),
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                )
                            }
                        }
                        items(
                            count = contacts.itemCount,
                            key = contacts.itemKey { "${it.lookupKey}:${it.matchKey}" },
                            contentType = contacts.itemContentType { "contact" },
                        ) { index ->
                            val contact = contacts[index] ?: return@items
                            if (!byName && choosingRecipient && viewModel.selected.any { it.matchKey == contact.matchKey }) {
                                return@items
                            }
                            val picked = viewModel.selected.any { it.matchKey == contact.matchKey }
                            val blocked = !byName && choosingRecipient && contact.matchKey in viewModel.blockedKeys
                            ContactRow(
                                contact = contact,
                                selected = picked && choosingRecipient && !byName,
                                blocked = blocked,
                                showNumber = !byName,
                                onUnblock = { askUnblock(contact.phoneNumber) },
                            ) {
                                when (mode) {
                                    ContactsMode.NewMessage, ContactsMode.Forward ->
                                        viewModel.loadPhones(contact.lookupKey) { phones ->
                                            if (phones.isNotEmpty()) numberPicker = phones
                                        }
                                    ContactsMode.Link -> {
                                        val id = conversationId ?: return@ContactRow
                                        viewModel.link(id, contact, onLinked)
                                    }
                                    ContactsMode.Add -> {
                                        val id = conversationId ?: return@ContactRow
                                        viewModel.add(id, contact, onOpenThread)
                                    }
                                    ContactsMode.SendCard -> onCardPicked(contact.lookupKey)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    val picking = numberPicker
    if (picking != null) {
        NumberPickerDialog(
            name = picking.first().displayName,
            phones = picking,
            selectedKeys = viewModel.selected.map { it.matchKey }.toSet(),
            blockedKeys = viewModel.blockedKeys,
            onDismiss = { numberPicker = null },
            onPick = { phone ->
                if (phone.matchKey in viewModel.blockedKeys) {
                    askUnblock(phone.phoneNumber)
                } else {
                    viewModel.toggle(phone)
                    numberPicker = null
                }
            },
            onUnblock = { askUnblock(it) },
        )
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
    showNumber: Boolean = true,
    onClick: () -> Unit,
) {
    val resources = LocalContext.current.resources
    val kind = if (showNumber) phoneKind(resources, contact.phoneType, contact.phoneLabel) else null
    SelectableRow(
        title = contact.displayName,
        subtitle = if (showNumber) formatPhone(contact.phoneNumber) else null,
        kind = kind,
        avatarKey = if (showNumber) contact.matchKey else contact.lookupKey,
        photoUri = contact.photoUri,
        phone = if (showNumber) contact.phoneNumber else "",
        selected = selected,
        blocked = blocked,
        onUnblock = onUnblock,
        onClick = onClick,
    )
}

@Composable
private fun SelectableRow(
    title: String,
    subtitle: String?,
    avatarKey: String,
    selected: Boolean,
    photoUri: String? = null,
    phone: String = "",
    onClick: () -> Unit,
    kind: PhoneKind? = null,
    blocked: Boolean = false,
    onUnblock: () -> Unit = {},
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
            PastelAvatar(title = title, key = avatarKey, size = 44.dp, photoUri = photoUri, phone = phone)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = subtitle,
                            modifier = Modifier.weight(1f, fill = false),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (kind != null) {
                            PhoneKindPill(kind)
                        }
                    }
                }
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

@Composable
private fun PhoneKindPill(kind: PhoneKind) {
    val color = MaterialTheme.colorScheme.onSecondaryContainer
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.padding(start = 8.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (kind.icon != null) {
                Icon(
                    imageVector = kind.icon,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .size(14.dp),
                    tint = color,
                )
            }
            Text(
                text = kind.label,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun NumberPickerDialog(
    name: String,
    phones: List<ContactEntity>,
    selectedKeys: Set<String>,
    blockedKeys: Set<String>,
    onDismiss: () -> Unit,
    onPick: (ContactEntity) -> Unit,
    onUnblock: (String) -> Unit,
) {
    val resources = LocalContext.current.resources
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.widthIn(min = 280.dp, max = 400.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = name,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Box(
                        modifier = Modifier
                            .padding(start = 12.dp)
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cancel),
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.choose_number),
                    modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column(
                    modifier = Modifier
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    phones.forEach { phone ->
                        val selected = phone.matchKey in selectedKeys
                        val blocked = phone.matchKey in blockedKeys
                        val kind = phoneKind(resources, phone.phoneType, phone.phoneLabel)
                        val shape = RoundedCornerShape(18.dp)
                        val tint = when {
                            blocked -> MaterialTheme.colorScheme.onSurfaceVariant
                            selected -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                    },
                                    shape = shape,
                                )
                                .background(
                                    MaterialTheme.colorScheme.primary.copy(alpha = if (selected) 0.16f else 0.08f),
                                )
                                .clickable {
                                    if (blocked) onUnblock(phone.phoneNumber) else onPick(phone)
                                }
                                .padding(start = 10.dp, top = 8.dp, bottom = 8.dp, end = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(tint.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = kind?.icon ?: Icons.Filled.Call,
                                    contentDescription = null,
                                    tint = tint,
                                )
                            }
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text(
                                    text = if (phone.phoneType >= 0) {
                                        ContactsContract.CommonDataKinds.Phone.getTypeLabel(
                                            resources,
                                            phone.phoneType,
                                            phone.phoneLabel,
                                        ).toString()
                                    } else {
                                        stringResource(R.string.contact_card)
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = formatPhone(phone.phoneNumber),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (blocked) {
                                IconButton(onClick = { onUnblock(phone.phoneNumber) }) {
                                    Icon(
                                        Icons.Filled.LockOpen,
                                        contentDescription = stringResource(R.string.unblock),
                                    )
                                }
                            } else if (selected) {
                                Icon(
                                    Icons.Filled.Check,
                                    contentDescription = stringResource(R.string.theme_selected),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
