package com.johnmanko.app.steamboat.ui.thread

import android.Manifest
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.OpenMultipleDocuments
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.content.contentReceiver
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.StickyNote2
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Quickreply
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.paging.compose.itemKey
import com.johnmanko.app.steamboat.R
import com.johnmanko.app.steamboat.domain.MmsMedia
import com.johnmanko.app.steamboat.data.db.ConversationMemberEntity
import com.johnmanko.app.steamboat.data.db.ConversationEntity
import com.johnmanko.app.steamboat.data.db.MessageEntity
import com.johnmanko.app.steamboat.data.db.MessageReactionEntity
import com.johnmanko.app.steamboat.domain.SmsReactions
import androidx.emoji2.emojipicker.EmojiPickerView
import com.johnmanko.app.steamboat.data.links.LinkPreviewStore
import com.johnmanko.app.steamboat.data.prefs.LinkPreviewMode
import com.johnmanko.app.steamboat.data.prefs.LinkTapAction
import com.johnmanko.app.steamboat.data.prefs.LinkPreviewPreferences
import com.johnmanko.app.steamboat.data.prefs.LocationPreferences
import com.johnmanko.app.steamboat.data.prefs.LocationSettings
import com.johnmanko.app.steamboat.data.prefs.NotificationPreferences
import com.johnmanko.app.steamboat.data.prefs.QuickReplies
import com.johnmanko.app.steamboat.notify.NotificationCenter
import com.johnmanko.app.steamboat.ui.notify.alertClueLabel
import com.johnmanko.app.steamboat.ui.notify.alertIcon
import com.johnmanko.app.steamboat.ui.settings.ThreadNotificationDialog
import com.johnmanko.app.steamboat.domain.MessageStatus
import com.johnmanko.app.steamboat.domain.mapLink
import com.johnmanko.app.steamboat.location.currentCoordinates
import com.johnmanko.app.steamboat.notify.ActiveConversation
import com.johnmanko.app.steamboat.domain.PendingAttachment
import com.johnmanko.app.steamboat.ui.components.MessageBubble
import com.johnmanko.app.steamboat.ui.components.MessageMedia
import com.johnmanko.app.steamboat.ui.theme.washContentColor
import com.johnmanko.app.steamboat.ui.theme.washTopBarColors
import com.johnmanko.app.steamboat.ui.block.BlockedSendNotice
import com.johnmanko.app.steamboat.ui.block.BlockNumberDialog
import com.johnmanko.app.steamboat.ui.block.UnblockNumberDialog
import com.johnmanko.app.steamboat.ui.block.BlockRequest
import com.johnmanko.app.steamboat.ui.block.blockTargets
import com.johnmanko.app.steamboat.ui.components.PastelAvatar
import com.johnmanko.app.steamboat.ui.format.formatPhone
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThreadRoute(
    conversationId: Long,
    focusMessageId: Long = -1L,
    requestComposerFocus: Boolean = false,
    viewModel: ThreadViewModel,
    quickReplies: QuickReplies,
    location: LocationPreferences,
    linkPreviews: LinkPreviewPreferences,
    linkPreviewStore: LinkPreviewStore,
    notificationSettings: NotificationPreferences,
    notifications: NotificationCenter,
    onBack: () -> Unit,
    onLinkContact: (Long) -> Unit,
    onAddPerson: () -> Unit,
    onForward: (String, List<PendingAttachment>) -> Unit,
    onOpenLinkPreviewSettings: () -> Unit = {},
) {
    val conversation by viewModel.conversation.collectAsStateWithLifecycle()
    val members by viewModel.members.collectAsStateWithLifecycle()
    val phrases by quickReplies.phrases.collectAsStateWithLifecycle(emptyList())
    val locationSettings by location.settings.collectAsStateWithLifecycle(LocationSettings())
    val linkPreviewMode by linkPreviews.mode.collectAsStateWithLifecycle(LinkPreviewMode.NEVER)
    val linkTap by linkPreviews.tap.collectAsStateWithLifecycle(LinkTapAction.OPEN)
    val alerts by notificationSettings.overrides.collectAsStateWithLifecycle(emptyMap())
    val threadAlert = alerts[conversationId]
    val messages = viewModel.messages.collectAsLazyPagingItems()
    val pinnedMessages by viewModel.pinnedMessages.collectAsStateWithLifecycle()
    val reactions by viewModel.reactions.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    var listHeight by remember { mutableIntStateOf(0) }
    var menuOpen by remember { mutableStateOf(false) }
    var reactionBar by remember { mutableStateOf<MessageEntity?>(null) }
    val barAnchors = remember { mutableStateMapOf<Long, Rect>() }
    var reactionDetail by remember { mutableStateOf<MessageEntity?>(null) }
    var pinComposer by remember { mutableStateOf<MessageEntity?>(null) }
    var noteMessage by remember { mutableStateOf<MessageEntity?>(null) }
    var unpinMessage by remember { mutableStateOf<MessageEntity?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var blockRequest by remember { mutableStateOf<BlockRequest?>(null) }
    var unblockRequest by remember { mutableStateOf<List<String>?>(null) }
    var addContactOpen by remember { mutableStateOf(false) }
    var contactName by remember { mutableStateOf("") }
    val context = LocalContext.current
    val writeContacts = rememberLauncherForActivityResult(RequestPermission()) { granted ->
        if (granted) viewModel.saveContact(contactName)
        else Toast.makeText(context, R.string.contact_not_saved, Toast.LENGTH_LONG).show()
    }
    LaunchedEffect(viewModel.contactSaved) {
        val saved = viewModel.contactSaved ?: return@LaunchedEffect
        if (!saved) Toast.makeText(context, R.string.contact_not_saved, Toast.LENGTH_LONG).show()
        viewModel.clearContactSaved()
    }
    var peopleOpen by remember { mutableStateOf(false) }
    var notificationsOpen by remember { mutableStateOf(false) }
    val group = members.size >= 2

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                messages.refresh()
                viewModel.refreshBlocked()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    DisposableEffect(conversationId) {
        ActiveConversation.id.value = conversationId
        onDispose {
            if (ActiveConversation.id.value == conversationId) ActiveConversation.id.value = null
        }
    }
    LaunchedEffect(messages.itemCount, listHeight) {
        if (focusMessageId > 0L || messages.itemCount == 0) return@LaunchedEffect
        if (listState.firstVisibleItemIndex > 2) return@LaunchedEffect
        listState.revealLatest()
    }
    var placedFocus by remember(focusMessageId) { mutableStateOf(false) }
    var jumpToId by remember { mutableStateOf(0L) }
    var jumpToken by remember { mutableIntStateOf(0) }
    var jumpPlaced by remember(jumpToken) { mutableStateOf(false) }
    var pinShown by remember { mutableIntStateOf(0) }
    LaunchedEffect(pinnedMessages.size) {
        if (pinShown >= pinnedMessages.size) pinShown = 0
    }
    LaunchedEffect(focusMessageId, messages.itemCount, messages.loadState.append) {
        if (focusMessageId <= 0L || placedFocus) return@LaunchedEffect
        val count = messages.itemCount
        val index = (0 until count).firstOrNull { messages.peek(it)?.id == focusMessageId }
        val append = messages.loadState.append
        when {
            index != null -> {
                listState.animateScrollToItem(index)
                placedFocus = true
            }
            count > 0 && append is LoadState.NotLoading && !append.endOfPaginationReached ->
                listState.scrollToItem(count - 1)
        }
    }
    LaunchedEffect(jumpToken, messages.itemCount, messages.loadState.append) {
        if (jumpToken == 0 || jumpToId <= 0L || jumpPlaced) return@LaunchedEffect
        val count = messages.itemCount
        val index = (0 until count).firstOrNull { messages.peek(it)?.id == jumpToId }
        val append = messages.loadState.append
        when {
            index != null -> {
                listState.animateScrollToItem(index)
                jumpPlaced = true
            }
            count > 0 && append is LoadState.NotLoading && !append.endOfPaginationReached ->
                listState.scrollToItem(count - 1)
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = washContentColor(),
        // The top bar handles the status bar. The bottom inset is applied below
        // as the larger of the navigation bar and the keyboard, so the keyboard
        // does not leave the navigation-bar gap above it.
        contentWindowInsets = WindowInsets.systemBars.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
        ),
        topBar = {
            TopAppBar(
                colors = washTopBarColors(),
                title = {
                    val title = conversation?.title?.ifBlank { null }
                        ?: conversation?.address?.let(::formatPhone)
                        ?: ""
                    val address = conversation?.address?.let(::formatPhone).orEmpty()
                    val subtitle = if (group) stringResource(R.string.people_count, members.size) else address
                    Row(
                        modifier = Modifier.clickable { peopleOpen = true },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (conversation != null) {
                            PastelAvatar(
                                title = title,
                                key = conversation?.matchKey ?: address,
                                size = 36.dp,
                                photoUri = conversation?.photoUri,
                                phone = conversation?.address.orEmpty(),
                            )
                        }
                        Column(Modifier.padding(start = 10.dp)) {
                            Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (group || (subtitle.isNotBlank() && subtitle != title)) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (threadAlert != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = alertIcon(threadAlert),
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = alertClueLabel(threadAlert),
                                        modifier = Modifier.padding(start = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.more))
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        val pinned = conversation?.isPinned() == true
                        DropdownMenuItem(
                            text = { Text(stringResource(if (pinned) R.string.unpin else R.string.pin)) },
                            leadingIcon = { Icon(Icons.Filled.PushPin, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                viewModel.setPinned(!pinned)
                            },
                        )
                        val linked = conversation?.contactLookupKey != null
                        val canName = !group && conversation != null && !linked && !viewModel.knownContact
                        if (canName) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.add_contact)) },
                                leadingIcon = { Icon(Icons.Filled.PersonAdd, contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    contactName = ""
                                    addContactOpen = true
                                },
                            )
                        }
                        if (!group) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        stringResource(
                                            if (linked) R.string.change_contact else R.string.link_contact,
                                        ),
                                    )
                                },
                                leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    onLinkContact(conversationId)
                                },
                            )
                            if (linked || conversation?.contactLinkedManually == true) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.unlink_contact)) },
                                    leadingIcon = { Icon(Icons.Filled.LinkOff, contentDescription = null) },
                                    onClick = {
                                        menuOpen = false
                                        viewModel.unlink()
                                    },
                                )
                            }
                        }
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.notifications_title)) },
                            onClick = {
                                menuOpen = false
                                notificationsOpen = true
                            },
                        )
                        val fullyBlocked = viewModel.blockedAddresses.isNotEmpty() &&
                            viewModel.blockedAddresses.size == (if (group) members.size else 1)
                        DropdownMenuItem(
                            text = {
                                Text(stringResource(if (fullyBlocked) R.string.unblock else R.string.block_number))
                            },
                            onClick = {
                                menuOpen = false
                                if (fullyBlocked) {
                                    unblockRequest = viewModel.blockedAddresses
                                    return@DropdownMenuItem
                                }
                                val current = conversation ?: return@DropdownMenuItem
                                val targets = blockTargets(current.title, current.address, members)
                                if (targets.isNotEmpty()) blockRequest = BlockRequest(conversationId, targets)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.delete_conversation)) },
                            onClick = {
                                menuOpen = false
                                confirmDelete = true
                            },
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .windowInsetsPadding(
                    WindowInsets.ime.union(WindowInsets.navigationBars).only(WindowInsetsSides.Bottom),
                ),
        ) {
            if (pinnedMessages.isNotEmpty()) {
                val shown = pinShown.coerceIn(0, pinnedMessages.lastIndex)
                PinnedMessageBar(
                    message = pinnedMessages[shown],
                    position = shown + 1,
                    count = pinnedMessages.size,
                    onClick = {
                        jumpToId = pinnedMessages[shown].id
                        jumpToken += 1
                        if (pinnedMessages.size > 1) pinShown = (shown + 1) % pinnedMessages.size
                    },
                )
            }
            when {
                messages.loadState.refresh is LoadState.Loading && messages.itemCount == 0 -> {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                else -> {
                    LazyColumn(
                        state = listState,
                        reverseLayout = true,
                        modifier = Modifier
                            .weight(1f)
                            .onSizeChanged { listHeight = it.height },
                        contentPadding = PaddingValues(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 4.dp),
                    ) {
                        items(
                            count = messages.itemCount,
                            key = messages.itemKey { it.id },
                            contentType = messages.itemContentType { "message" },
                        ) { index ->
                            val message = messages[index] ?: return@items
                            val rows = reactions[message.id].orEmpty()
                            MessageBubble(
                                message = message,
                                reactions = rows.distinctBy { it.emoji }.map { it.emoji },
                                onReactions = { if (rows.isNotEmpty()) reactionDetail = message },
                                onActions = { reactionBar = message },
                                senderName = senderName(message, members),
                                highlighted = message.id == focusMessageId,
                                linkPreviewMode = linkPreviewMode,
                                linkTap = linkTap,
                                linkPreviews = linkPreviewStore,
                                onOpenNote = { noteMessage = message },
                                onOpenLinkPreviewSettings = onOpenLinkPreviewSettings,
                                modifier = Modifier
                                    .padding(top = 8.dp)
                                    .onGloballyPositioned { coordinates ->
                                        barAnchors[message.id] = coordinates.boundsInWindow()
                                    },
                            )
                        }
                        if (messages.loadState.append is LoadState.Loading) {
                            item(key = "older") {
                                Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator()
                                }
                            }
                        }
                    }
                }
            }
            val context = LocalContext.current
            LaunchedEffect(viewModel.imagesLeftOff) {
                if (viewModel.imagesLeftOff > 0) {
                    Toast.makeText(context, R.string.images_left_off, Toast.LENGTH_LONG).show()
                    viewModel.clearImagesLeftOff()
                }
            }
            LaunchedEffect(viewModel.filesRejected) {
                if (viewModel.filesRejected > 0) {
                    Toast.makeText(context, R.string.file_not_supported, Toast.LENGTH_LONG).show()
                    viewModel.clearFilesRejected()
                }
            }
            var chooserOpen by remember { mutableStateOf(false) }
            val pickFiles = rememberLauncherForActivityResult(OpenMultipleDocuments()) { uris ->
                viewModel.attachFiles(uris)
            }
            val photoAccess = rememberLauncherForActivityResult(RequestMultiplePermissions()) { grants ->
                if (grants.values.any { it }) {
                    chooserOpen = true
                } else {
                    Toast.makeText(context, R.string.photo_access_needed, Toast.LENGTH_LONG).show()
                }
            }
            Composer(
                text = viewModel.composer,
                requestFocus = requestComposerFocus,
                attachments = viewModel.attachments,
                phrases = phrases,
                location = locationSettings,
                onText = viewModel::onComposerChange,
                onAttach = {
                    if (canReadPhotos(context)) chooserOpen = true
                    else photoAccess.launch(photoPermissions())
                },
                onAttachFile = { pickFiles.launch(MmsMedia.types) },
                onPickReply = viewModel::useReply,
                onRemoveAttachment = viewModel::removeAttachment,
                onPasteImages = viewModel::attachPasted,
                onSend = viewModel::send,
                sendingBlocked = viewModel.blockedAddresses.isNotEmpty(),
                severalBlocked = viewModel.blockedAddresses.size > 1,
                onUnblock = { unblockRequest = viewModel.blockedAddresses },
                onAddContact = if (
                    !group &&
                    conversation?.contactLookupKey == null &&
                    !viewModel.knownContact
                ) {
                    {
                        contactName = ""
                        addContactOpen = true
                    }
                } else {
                    null
                },
                onLinkContact = if (
                    !group &&
                    conversation?.contactLookupKey == null &&
                    !viewModel.knownContact
                ) {
                    { onLinkContact(conversationId) }
                } else {
                    null
                },
            )
            if (chooserOpen) {
                ImageChooser(
                    usedBytes = viewModel.attachments.sumOf { java.io.File(it.path).length() },
                    onDismiss = { chooserOpen = false },
                    onAdd = { uris ->
                        chooserOpen = false
                        viewModel.attach(uris)
                    },
                )
            }
        }
    }

    if (notificationsOpen) {
        ThreadNotificationDialog(
            conversationId = conversationId,
            title = conversation?.title?.ifBlank { null } ?: conversation?.address.orEmpty(),
            preferences = notificationSettings,
            notifications = notifications,
            onDismiss = { notificationsOpen = false },
        )
    }

    if (addContactOpen) {
        val number = conversation?.address?.let(::formatPhone).orEmpty()
        AlertDialog(
            onDismissRequest = { addContactOpen = false },
            title = { Text(stringResource(R.string.add_contact)) },
            text = {
                Column {
                    if (number.isNotBlank()) {
                        Text(number, modifier = Modifier.padding(bottom = 12.dp))
                    }
                    OutlinedTextField(
                        value = contactName,
                        onValueChange = { contactName = it },
                        label = { Text(stringResource(R.string.add_contact_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    addContactOpen = false
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.WRITE_CONTACTS,
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) viewModel.saveContact(contactName) else writeContacts.launch(Manifest.permission.WRITE_CONTACTS)
                }) { Text(stringResource(R.string.add_contact)) }
            },
            dismissButton = {
                TextButton(onClick = { addContactOpen = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    val pendingReactions = reactionDetail
    if (pendingReactions != null) {
        val people = reactions[pendingReactions.id].orEmpty().sortedBy { it.createdAt }
        AlertDialog(
            onDismissRequest = { reactionDetail = null },
            title = { Text(stringResource(R.string.reactions)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    people.forEach { reaction ->
                        val name = if (reaction.senderKey == SmsReactions.SELF) {
                            stringResource(R.string.you)
                        } else {
                            reactionName(reaction, members, conversation)
                        }
                        Text(text = stringResource(R.string.reaction_by, name, reaction.emoji))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { reactionDetail = null }) { Text(stringResource(R.string.ok)) }
            },
        )
    }

    val pendingBar = reactionBar
    val anchor = pendingBar?.let { barAnchors[it.id] }
    if (pendingBar != null && anchor != null) {
        val mine = reactions[pendingBar.id].orEmpty()
            .firstOrNull { it.senderKey == SmsReactions.SELF }
            ?.emoji
        val rows = reactions[pendingBar.id].orEmpty()
        Dialog(
            onDismissRequest = { reactionBar = null },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
        ) {
            val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
            SideEffect { dialogWindow?.setDimAmount(0f) }
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val maxWidth = constraints.maxWidth
                val maxHeight = constraints.maxHeight
                var barSize by remember { mutableStateOf(IntSize.Zero) }
                var emojiKeyboard by remember { mutableStateOf(false) }
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.28f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { reactionBar = null },
                )
                val density = LocalDensity.current
                Box(
                    Modifier
                        .offset { IntOffset(anchor.left.toInt(), anchor.top.toInt()) }
                        .width(with(density) { anchor.width.toDp() }),
                ) {
                    MessageBubble(
                        message = pendingBar,
                        reactions = rows.distinctBy { it.emoji }.map { it.emoji },
                        senderName = senderName(pendingBar, members),
                        linkPreviewMode = linkPreviewMode,
                        linkTap = linkTap,
                        linkPreviews = linkPreviewStore,
                        onActions = {},
                    )
                }
                MessageMenuBar(
                    message = pendingBar,
                    selectedEmoji = mine,
                    modifier = Modifier
                        .onSizeChanged { barSize = it }
                        .offset {
                            val left = (anchor.center.x - barSize.width / 2f)
                                .toInt()
                                .coerceIn(12, (maxWidth - barSize.width - 12).coerceAtLeast(12))
                            val above = anchor.top - barSize.height - 12
                            val top = if (above > 48) above.toInt() else (anchor.bottom + 12).toInt()
                                .coerceAtMost((maxHeight - barSize.height - 12).coerceAtLeast(12))
                            IntOffset(left, top)
                        },
                    onReact = { emoji ->
                        val id = pendingBar.id
                        reactionBar = null
                        viewModel.react(id, emoji)
                    },
                    onMoreEmojis = { emojiKeyboard = true },
                    onForward = {
                        val body = pendingBar.body
                        val media = pendingBar.mediaParts()
                        reactionBar = null
                        onForward(body, media)
                    },
                    onPin = {
                        val message = pendingBar
                        reactionBar = null
                        when {
                            !message.isPinned() -> pinComposer = message
                            message.hasPinNote() -> unpinMessage = message
                            else -> viewModel.setMessagePinned(message.id, false)
                        }
                    },
                    onNote = {
                        noteMessage = pendingBar
                        reactionBar = null
                    },
                    onCopy = {
                        val body = pendingBar.body
                        val images = pendingBar.mediaParts().filter { !it.isVideo && !it.isAudio }
                        val copied = copyMessage(context, body, images)
                        reactionBar = null
                        Toast.makeText(
                            context,
                            if (copied) R.string.copied else R.string.copy_message_failed,
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                    onRetry = {
                        val id = pendingBar.id
                        reactionBar = null
                        viewModel.retry(id)
                    },
                )
                if (emojiKeyboard) {
                    val onPicked = { emoji: String ->
                        val id = pendingBar.id
                        reactionBar = null
                        viewModel.react(id, emoji)
                    }
                    AndroidView(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(320.dp),
                        factory = { viewContext -> EmojiPickerView(viewContext) },
                        update = { picker ->
                            picker.setOnEmojiPickedListener { item -> onPicked(item.emoji) }
                        },
                    )
                }
            }
        }
    }

    pinComposer?.let { message ->
        PinNoteDialog(
            title = stringResource(R.string.pin_note_title),
            body = stringResource(R.string.pin_note_body),
            initial = message.pinNote,
            confirmLabel = stringResource(R.string.pin),
            onDismiss = { pinComposer = null },
            onConfirm = { note ->
                pinComposer = null
                viewModel.setMessagePinned(message.id, true, note)
            },
        )
    }

    noteMessage?.let { message ->
        PinNoteDialog(
            title = stringResource(if (message.hasPinNote()) R.string.pin_note else R.string.add_note),
            body = null,
            initial = message.pinNote,
            confirmLabel = stringResource(R.string.pin_note_save),
            removeLabel = stringResource(R.string.pin_note_remove),
            onDismiss = { noteMessage = null },
            onConfirm = { note ->
                noteMessage = null
                viewModel.setMessageNote(message.id, note)
            },
            onRemove = {
                noteMessage = null
                viewModel.setMessageNote(message.id, "")
            },
        )
    }

    unpinMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { unpinMessage = null },
            title = { Text(stringResource(R.string.unpin_note_title)) },
            text = { Text(stringResource(R.string.unpin_note_body)) },
            confirmButton = {
                TextButton(onClick = {
                    unpinMessage = null
                    viewModel.setMessagePinned(message.id, pinned = false, note = "")
                }) { Text(stringResource(R.string.pin_note_remove)) }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        unpinMessage = null
                        viewModel.setMessagePinned(message.id, pinned = false)
                    }) { Text(stringResource(R.string.keep_note)) }
                    TextButton(onClick = { unpinMessage = null }) { Text(stringResource(R.string.cancel)) }
                }
            },
        )
    }

    UnblockNumberDialog(
        addresses = unblockRequest,
        onDismiss = { unblockRequest = null },
        onConfirm = {
            unblockRequest = null
            viewModel.unblockRecipients { unblocked ->
                Toast.makeText(
                    context,
                    if (unblocked) R.string.number_unblocked else R.string.block_unavailable,
                    Toast.LENGTH_SHORT,
                ).show()
            }
        },
    )

    BlockNumberDialog(
        request = blockRequest,
        onDismiss = { blockRequest = null },
        onConfirm = { addresses, removeMessages ->
            val group = (blockRequest?.targets?.size ?: 0) >= 2
            blockRequest = null
            viewModel.blockNumbers(addresses, removeMessages, group) { blocked ->
                Toast.makeText(
                    context,
                    if (!blocked) {
                        R.string.block_unavailable
                    } else if (addresses.size > 1) {
                        R.string.numbers_blocked
                    } else {
                        R.string.number_blocked
                    },
                    Toast.LENGTH_SHORT,
                ).show()
                if (blocked && removeMessages && !group) onBack()
            }
        },
    )

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_conversation_title)) },
            text = { Text(stringResource(R.string.delete_conversation_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    viewModel.delete(onBack)
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    if (peopleOpen) {
        val shown = if (group) {
            members
        } else {
            listOf(
                ConversationMemberEntity(
                    conversationId = conversationId,
                    matchKey = conversation?.matchKey.orEmpty(),
                    address = conversation?.address.orEmpty(),
                    title = conversation?.title?.ifBlank { null }
                        ?: conversation?.address?.let(::formatPhone).orEmpty(),
                ),
            )
        }
        PeopleDialog(
            people = shown,
            canRemove = group && members.size > 2,
            onDismiss = { peopleOpen = false },
            onAdd = {
                peopleOpen = false
                onAddPerson()
            },
            onRemove = viewModel::removePerson,
        )
    }
}

@Composable
private fun PinNoteDialog(
    title: String,
    body: String?,
    initial: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    removeLabel: String? = null,
    onRemove: (() -> Unit)? = null,
) {
    var note by remember(initial) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                if (!body.isNullOrBlank()) {
                    Text(body, modifier = Modifier.padding(bottom = 12.dp))
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.pin_note_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(note) }) { Text(confirmLabel) }
        },
        dismissButton = {
            Row {
                if (removeLabel != null && onRemove != null && initial.isNotBlank()) {
                    TextButton(onClick = onRemove) { Text(removeLabel) }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            }
        },
    )
}

@Composable
private fun PinnedMessageBar(
    message: MessageEntity,
    position: Int,
    count: Int,
    onClick: () -> Unit,
) {
    val snippet = when {
        message.body.isNotBlank() -> message.body
        message.mediaParts().any { it.isVideo } -> stringResource(R.string.video)
        message.mediaParts().any { it.isAudio } -> stringResource(R.string.audio)
        message.mediaParts().isNotEmpty() || !message.mediaPath.isNullOrBlank() -> stringResource(R.string.photo)
        else -> stringResource(R.string.pinned)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Filled.PushPin,
            contentDescription = stringResource(R.string.pinned),
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = snippet,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (count > 1) {
            Text(
                text = stringResource(R.string.pinned_position, position, count),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MessageMenuBar(
    message: MessageEntity,
    selectedEmoji: String?,
    onReact: (String) -> Unit,
    onForward: () -> Unit,
    onPin: () -> Unit,
    onNote: () -> Unit,
    onCopy: () -> Unit,
    onRetry: () -> Unit,
    onMoreEmojis: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val images = message.mediaParts().filter { !it.isVideo && !it.isAudio }
    val canCopy = message.body.isNotBlank() || images.isNotEmpty()
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (message.body.isNotBlank()) {
                reactionChoices.forEach { (emoji, label) ->
                    val description = stringResource(label)
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (selectedEmoji == emoji) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                } else {
                                    Color.Transparent
                                },
                            )
                            .semantics { contentDescription = description }
                            .clickable { onReact(emoji) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text = emoji, style = MaterialTheme.typography.titleMedium)
                    }
                }
                val more = stringResource(R.string.reaction_more)
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(50))
                        .semantics { contentDescription = more }
                        .clickable(onClick = onMoreEmojis),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = "+", style = MaterialTheme.typography.titleMedium)
                }
                Box(
                    Modifier
                        .padding(horizontal = 4.dp)
                        .width(1.dp)
                        .height(18.dp)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)),
                )
            }
            if (message.status == MessageStatus.FAILED) {
                MenuIcon(Icons.Filled.Refresh, stringResource(R.string.retry), onRetry)
            }
            MenuIcon(Icons.AutoMirrored.Filled.Forward, stringResource(R.string.forward), onForward)
            MenuIcon(
                Icons.Filled.PushPin,
                stringResource(if (message.isPinned()) R.string.unpin else R.string.pin),
                onPin,
            )
            MenuIcon(
                Icons.AutoMirrored.Filled.StickyNote2,
                stringResource(if (message.hasPinNote()) R.string.pin_note else R.string.add_note),
                onNote,
            )
            if (canCopy) {
                MenuIcon(Icons.Filled.ContentCopy, stringResource(R.string.copy_message), onCopy)
            }
        }
    }
}

@Composable
private fun MenuIcon(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(50))
            .semantics { contentDescription = label }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
    }
}

private val reactionChoices = listOf(
    "❤️" to R.string.reaction_love,
    "👍" to R.string.reaction_like,
    "👎" to R.string.reaction_dislike,
    "😂" to R.string.reaction_laugh,
    "‼️" to R.string.reaction_emphasize,
    "❓" to R.string.reaction_question,
)

private fun reactionName(
    reaction: MessageReactionEntity,
    members: List<ConversationMemberEntity>,
    conversation: ConversationEntity?,
): String {
    members.firstOrNull { it.matchKey == reaction.senderKey }?.title
        ?.takeIf { it.isNotBlank() }
        ?.let { return it }
    val current = conversation
    if (current != null && current.matchKey == reaction.senderKey) {
        return current.title.ifBlank { current.address }
    }
    return reaction.senderKey
}

private fun senderName(
    message: MessageEntity,
    members: List<ConversationMemberEntity>,
): String? {
    if (message.outgoing || members.size < 2) return null
    val key = message.senderMatchKey ?: return null
    val title = members.firstOrNull { it.matchKey == key }?.title ?: return null
    return title.substringBefore(' ').ifBlank { title }
}

@Composable
private fun PeopleDialog(
    people: List<ConversationMemberEntity>,
    canRemove: Boolean,
    onDismiss: () -> Unit,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.conversation_people)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                people.forEach { person ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = person.title,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (canRemove) {
                            IconButton(onClick = { onRemove(person.matchKey) }) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.remove_person),
                                )
                            }
                        }
                    }
                }
                TextButton(onClick = onAdd) { Text(stringResource(R.string.add_person)) }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Composer(
    text: String,
    requestFocus: Boolean,
    attachments: List<PendingAttachment>,
    phrases: List<String>,
    location: LocationSettings,
    onText: (String) -> Unit,
    onAttach: () -> Unit,
    onAttachFile: () -> Unit,
    onPasteImages: (List<Uri>) -> Unit,
    onPickReply: (String) -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onSend: () -> Unit,
    sendingBlocked: Boolean,
    severalBlocked: Boolean,
    onUnblock: () -> Unit,
    onAddContact: (() -> Unit)? = null,
    onLinkContact: (() -> Unit)? = null,
) {
    var repliesOpen by remember { mutableStateOf(false) }
    val field = remember { TextFieldState(text) }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(requestFocus) {
        if (!requestFocus) return@LaunchedEffect
        repeat(2) {
            val attached = runCatching { focusRequester.requestFocus() }.isSuccess
            if (attached) {
                keyboard?.show()
                return@LaunchedEffect
            }
            withFrameNanos { }
        }
    }
    LaunchedEffect(field) {
        snapshotFlow { field.text.toString() }.collect(onText)
    }
    LaunchedEffect(text) {
        if (field.text.toString() != text) {
            field.edit {
                replace(0, length, text)
                selection = TextRange(text.length)
            }
        }
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    fun insert(snippet: String) {
        field.edit {
            replace(selection.min, selection.max, snippet)
        }
    }
    fun pasteMessage() {
        val clip = context.getSystemService(ClipboardManager::class.java).primaryClip ?: return
        val parts = (0 until clip.itemCount).map { clip.getItemAt(it) }
        val message = parts.mapNotNull { item ->
            item.text?.toString()?.takeIf { it.isNotEmpty() }
        }.joinToString("\n")
        val images = parts.mapNotNull { it.uri }
        if (message.isEmpty() && images.isEmpty()) return
        if (message.isNotEmpty()) insert(message)
        if (images.isNotEmpty()) onPasteImages(images)
    }
    fun placeLocation() {
        scope.launch {
            val coordinates = currentCoordinates(context)
            if (coordinates == null) {
                Toast.makeText(context, R.string.location_unavailable, Toast.LENGTH_SHORT).show()
            } else {
                insert(mapLink(location.provider, coordinates.first, coordinates.second))
            }
        }
    }
    val locationPermission = rememberLauncherForActivityResult(RequestMultiplePermissions()) {
        if (locationGranted(context)) placeLocation()
        else Toast.makeText(context, R.string.location_permission_needed, Toast.LENGTH_SHORT).show()
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
        if (attachments.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(attachments, key = { it.path }) { item ->
                    Box {
                        MessageMedia(path = item.path, mime = item.mime, compact = true)
                        IconButton(
                            onClick = { onRemoveAttachment(item.path) },
                            modifier = Modifier.align(Alignment.TopEnd).size(32.dp),
                        ) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = stringResource(R.string.remove_attachment),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onAttach) {
                Icon(
                    Icons.Filled.AddPhotoAlternate,
                    contentDescription = stringResource(R.string.attach_media),
                )
            }
            IconButton(onClick = onAttachFile) {
                Icon(
                    Icons.Filled.AttachFile,
                    contentDescription = stringResource(R.string.attach_file),
                )
            }
            Box {
                IconButton(onClick = { repliesOpen = true }) {
                    Icon(
                        Icons.Filled.Quickreply,
                        contentDescription = stringResource(R.string.quick_replies),
                    )
                }
                DropdownMenu(expanded = repliesOpen, onDismissRequest = { repliesOpen = false }) {
                    if (phrases.isEmpty()) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.quick_replies_empty)) },
                            onClick = { repliesOpen = false },
                            enabled = false,
                        )
                    } else {
                        phrases.forEach { phrase ->
                            DropdownMenuItem(
                                text = { Text(phrase) },
                                onClick = {
                                    repliesOpen = false
                                    onPickReply(phrase)
                                },
                            )
                        }
                    }
                }
            }
            if (location.enabled) {
                IconButton(onClick = {
                    if (locationGranted(context)) placeLocation()
                    else locationPermission.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                        ),
                    )
                }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_map_pin),
                        contentDescription = stringResource(R.string.share_location),
                    )
                }
            }
        }
        if (sendingBlocked) {
            BlockedSendNotice(
                several = severalBlocked,
                onUnblock = onUnblock,
                onAddContact = onAddContact,
                onLink = onLinkContact,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
        Row(verticalAlignment = Alignment.Bottom) {
            OutlinedTextField(
                state = field,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
                    .contentReceiver {
                        pasteMessage()
                        null
                    },
                placeholder = { Text(stringResource(R.string.message_hint)) },
                shape = RoundedCornerShape(24.dp),
                lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 5),
            )
            IconButton(
                onClick = onSend,
                enabled = !sendingBlocked && (text.isNotBlank() || attachments.isNotEmpty()),
                modifier = Modifier.padding(start = 4.dp),
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = stringResource(R.string.send))
            }
        }
    }
}

/**
 * The reversed list's newest row is item 0. [scrollToItem] lines that row's top
 * up with the bottom of the viewport, which leaves the bubble under the composer.
 * Nudge it back up until the whole row sits inside the list.
 */
private suspend fun LazyListState.revealLatest() {
    scrollToItem(0)
    withFrameNanos { }
    repeat(2) {
        val info = layoutInfo
        val item = info.visibleItemsInfo.firstOrNull { it.index == 0 } ?: return
        val pastEnd = item.offset + item.size - info.viewportEndOffset
        val beforeStart = info.viewportStartOffset - item.offset
        val delta = when {
            pastEnd > 1 -> pastEnd.toFloat()
            beforeStart > 1 -> -beforeStart.toFloat()
            else -> return
        }
        scroll { scrollBy(delta) }
        withFrameNanos { }
    }
}

private fun copyMessage(context: Context, body: String, images: List<PendingAttachment>): Boolean {
    val text = body.takeIf { it.isNotBlank() }
    val uris = images.mapNotNull { part ->
        val file = File(part.path)
        if (!file.isFile) return@mapNotNull null
        runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        }.getOrNull()
    }
    if (text == null && uris.isEmpty()) return false
    val types = buildList {
        if (text != null) add(ClipDescription.MIMETYPE_TEXT_PLAIN)
        if (uris.isNotEmpty()) add("image/*")
    }.toTypedArray()
    val first = if (text != null) ClipData.Item(text) else ClipData.Item(uris.first())
    val clip = ClipData(ClipDescription("message", types), first)
    val rest = if (text != null) uris else uris.drop(1)
    rest.forEach { uri -> clip.addItem(ClipData.Item(uri)) }
    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
    return true
}

private fun canReadPhotos(context: Context): Boolean {
    val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        listOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
        )
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        listOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
    } else {
        listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }
    return permissions.any { permission ->
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }
}

private fun photoPermissions(): Array<String> = when {
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
        Manifest.permission.READ_MEDIA_IMAGES,
        Manifest.permission.READ_MEDIA_VIDEO,
        Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
    )
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
        Manifest.permission.READ_MEDIA_IMAGES,
        Manifest.permission.READ_MEDIA_VIDEO,
    )
    else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
}

private fun locationGranted(context: Context): Boolean {
    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
    return fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED
}
