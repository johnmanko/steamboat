package com.johnmanko.app.steamboat.ui.thread

import android.Manifest
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.OpenMultipleDocuments
import androidx.activity.result.contract.ActivityResultContracts.PickMultipleVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.activity.result.contract.ActivityResultContracts.TakePicture
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContactPage
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Quickreply
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.paging.compose.itemKey
import com.johnmanko.app.steamboat.R
import com.johnmanko.app.steamboat.domain.MmsMedia
import com.johnmanko.app.steamboat.data.db.ConversationMemberEntity
import com.johnmanko.app.steamboat.data.db.MemberFace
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
import com.johnmanko.app.steamboat.data.prefs.MenuBarPreferences
import com.johnmanko.app.steamboat.data.prefs.MenuBarSize
import com.johnmanko.app.steamboat.data.prefs.NotificationPreferences
import com.johnmanko.app.steamboat.data.prefs.QuickReplies
import com.johnmanko.app.steamboat.notify.NotificationCenter
import com.johnmanko.app.steamboat.ui.notify.alertClueLabel
import com.johnmanko.app.steamboat.ui.notify.alertIcon
import com.johnmanko.app.steamboat.ui.settings.ThreadNotificationDialog
import com.johnmanko.app.steamboat.domain.Groups
import com.johnmanko.app.steamboat.domain.MessageStatus
import com.johnmanko.app.steamboat.domain.mapLink
import com.johnmanko.app.steamboat.location.currentCoordinates
import com.johnmanko.app.steamboat.notify.ActiveConversation
import com.johnmanko.app.steamboat.domain.PendingAttachment
import com.johnmanko.app.steamboat.ui.components.GlassBar
import com.johnmanko.app.steamboat.ui.components.LocalGlassLook
import com.johnmanko.app.steamboat.ui.components.MessageBubble
import com.johnmanko.app.steamboat.ui.components.MessageMenuBar
import com.johnmanko.app.steamboat.ui.components.MessageMedia
import com.johnmanko.app.steamboat.ui.theme.washContentColor
import com.johnmanko.app.steamboat.ui.theme.washTopBarColors
import com.johnmanko.app.steamboat.ui.block.BlockedSendNotice
import com.johnmanko.app.steamboat.ui.block.BlockNumberDialog
import com.johnmanko.app.steamboat.ui.block.UnblockNumberDialog
import com.johnmanko.app.steamboat.ui.block.BlockRequest
import com.johnmanko.app.steamboat.ui.block.blockTargets
import com.johnmanko.app.steamboat.ui.components.GroupAvatarRow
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
    menuBar: MenuBarPreferences,
    notifications: NotificationCenter,
    onBack: () -> Unit,
    onLinkContact: (Long) -> Unit,
    onAddPerson: () -> Unit,
    onOpenThread: (Long) -> Unit,
    onForward: (String, List<PendingAttachment>) -> Unit,
    onAttachContact: () -> Unit = {},
    onOpenLinkPreviewSettings: () -> Unit = {},
) {
    val conversation by viewModel.conversation.collectAsStateWithLifecycle()
    val members by viewModel.members.collectAsStateWithLifecycle()
    val memberFaces by viewModel.memberFaces.collectAsStateWithLifecycle()
    val phrases by quickReplies.phrases.collectAsStateWithLifecycle(emptyList())
    val locationSettings by location.settings.collectAsStateWithLifecycle(LocationSettings())
    val linkPreviewMode by linkPreviews.mode.collectAsStateWithLifecycle(LinkPreviewMode.NEVER)
    val linkTap by linkPreviews.tap.collectAsStateWithLifecycle(LinkTapAction.OPEN)
    val alerts by notificationSettings.overrides.collectAsStateWithLifecycle(emptyMap())
    val menuBarSize by menuBar.size.collectAsStateWithLifecycle(MenuBarSize.SMALL)
    val threadAlert = alerts[conversationId]
    val messages = viewModel.messages.collectAsLazyPagingItems()
    val pinnedMessages by viewModel.pinnedMessages.collectAsStateWithLifecycle()
    val reactions by viewModel.reactions.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    var listHeight by remember { mutableIntStateOf(0) }
    var menuOpen by remember { mutableStateOf(false) }
    var reactionBar by remember { mutableStateOf<MessageEntity?>(null) }
    var rescheduleMessage by remember { mutableStateOf<MessageEntity?>(null) }
    var confirmCancelScheduled by remember { mutableStateOf<Long?>(null) }
    var confirmSendScheduled by remember { mutableStateOf<Long?>(null) }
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
    var cardToSave by remember { mutableStateOf<String?>(null) }
    fun saveCard(path: String) {
        viewModel.saveContactCard(path) { saved ->
            Toast.makeText(
                context,
                if (saved) R.string.contact_saved else R.string.contact_not_saved,
                Toast.LENGTH_LONG,
            ).show()
        }
    }
    val writeCard = rememberLauncherForActivityResult(RequestPermission()) { granted ->
        val path = cardToSave
        cardToSave = null
        if (granted && path != null) saveCard(path)
        else Toast.makeText(context, R.string.contact_not_saved, Toast.LENGTH_LONG).show()
    }
    LaunchedEffect(viewModel.contactSaved) {
        val saved = viewModel.contactSaved ?: return@LaunchedEffect
        if (!saved) Toast.makeText(context, R.string.contact_not_saved, Toast.LENGTH_LONG).show()
        viewModel.clearContactSaved()
    }
    var peopleOpen by remember { mutableStateOf(false) }
    var groupNameOpen by remember { mutableStateOf(false) }
    var groupNameDraft by remember { mutableStateOf("") }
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
    val glassLook = LocalGlassLook.current
    LaunchedEffect(messages.itemCount, listHeight, glassLook) {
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

    val glass = LocalGlassLook.current
    val threadTopBar: @Composable () -> Unit = {
            TopAppBar(
                windowInsets = if (glass) WindowInsets(0, 0, 0, 0) else TopAppBarDefaults.windowInsets,
                colors = washTopBarColors(),
                title = {
                    val title = conversation?.title?.ifBlank { null }
                        ?: conversation?.address?.let(::formatPhone)
                        ?: ""
                    val address = conversation?.address?.let(::formatPhone).orEmpty()
                    val subtitle = if (group) stringResource(R.string.people_count, members.size) else address
                    val nameStyle = LocalTextStyle.current
                    Row(
                        modifier = Modifier.clickable { peopleOpen = true },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (!group && conversation != null) {
                            PastelAvatar(
                                title = title,
                                key = conversation?.matchKey ?: address,
                                size = 36.dp,
                                photoUri = conversation?.photoUri,
                                phone = conversation?.address.orEmpty(),
                                glyph = if (conversation?.contactLookupKey == null) {
                                    Icons.Filled.Person
                                } else {
                                    null
                                },
                            )
                        }
                        Column(Modifier.padding(start = if (group) 0.dp else 10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = title,
                                    modifier = Modifier.weight(1f, fill = false),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (group) {
                                    GroupAvatarRow(
                                        people = memberFaces,
                                        nameStyle = nameStyle,
                                        modifier = Modifier.padding(start = 6.dp),
                                    )
                                }
                            }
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
                            text = { Text(stringResource(if (pinned) R.string.unfavorite else R.string.favorite)) },
                            leadingIcon = { Icon(Icons.Filled.Star, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                viewModel.setPinned(!pinned)
                            },
                        )
                        if (group) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.group_name)) },
                                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    groupNameDraft = conversation?.groupName.orEmpty()
                                    groupNameOpen = true
                                },
                            )
                        }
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
            if (!glass) threadTopBar()
        },
    ) { padding ->
        val density = LocalDensity.current
        var headerHeight by remember { mutableStateOf(0.dp) }
        var pinHeight by remember { mutableStateOf(0.dp) }
        var footerHeight by remember { mutableStateOf(0.dp) }
        var sourceOpen by remember { mutableStateOf(false) }
        val pickFiles = rememberLauncherForActivityResult(OpenMultipleDocuments()) { uris ->
            viewModel.attachFiles(uris)
        }
        val pickGallery = rememberLauncherForActivityResult(PickMultipleVisualMedia()) { uris ->
            if (uris.isNotEmpty()) viewModel.attach(uris)
        }
        val takePicture = rememberLauncherForActivityResult(TakePicture()) { saved ->
            val file = takePendingCapture(context, saved)
            if (file != null) {
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
                viewModel.attach(listOf(uri))
            }
        }
        LaunchedEffect(glass, pinnedMessages.isEmpty()) {
            if (!glass || pinnedMessages.isEmpty()) pinHeight = 0.dp
        }
        LaunchedEffect(glass, footerHeight, headerHeight, pinHeight, messages.itemCount) {
            if (!glass || footerHeight == 0.dp || messages.itemCount == 0) return@LaunchedEffect
            if (focusMessageId > 0L || listState.firstVisibleItemIndex > 2) return@LaunchedEffect
            listState.revealLatest()
        }
        Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .then(if (glass) Modifier else Modifier.padding(padding))
                .then(
                    if (glass) {
                        Modifier
                    } else {
                        Modifier.windowInsetsPadding(
                            WindowInsets.ime.union(WindowInsets.navigationBars).only(WindowInsetsSides.Bottom),
                        )
                    },
                ),
        ) {
            if (!glass && pinnedMessages.isNotEmpty()) {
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
                        contentPadding = if (glass) {
                            PaddingValues(
                                start = 12.dp,
                                // reverseLayout uses bottom padding as the visual bottom.
                                top = 12.dp + headerHeight + pinHeight,
                                end = 12.dp,
                                bottom = 8.dp + footerHeight,
                            )
                        } else {
                            PaddingValues(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 4.dp)
                        },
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
                                onSaveContact = { path ->
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.WRITE_CONTACTS,
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) saveCard(path)
                                    else {
                                        cardToSave = path
                                        writeCard.launch(Manifest.permission.WRITE_CONTACTS)
                                    }
                                },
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
            if (!glass) {
            Composer(
                text = viewModel.composer,
                requestFocus = requestComposerFocus,
                focusNonce = viewModel.keyboardRequest,
                attachments = viewModel.attachments,
                phrases = phrases,
                location = locationSettings,
                onText = viewModel::onComposerChange,
                onAttach = { sourceOpen = true },
                onAttachFile = { pickFiles.launch(MmsMedia.types) },
                onAttachContact = onAttachContact,
                onEditCard = viewModel::editContactCard,
                onPickReply = viewModel::useReply,
                onRemoveAttachment = viewModel::removeAttachment,
                onPasteImages = viewModel::attachPasted,
                onSend = viewModel::send,
                onSchedule = viewModel::schedule,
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
            }
            if (sourceOpen) {
                PhotoSourceDialog(
                    onGallery = {
                        sourceOpen = false
                        pickGallery.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
                    },
                    onCamera = {
                        sourceOpen = false
                        openCamera(context, takePicture)
                    },
                    onDismiss = { sourceOpen = false },
                )
            }
        }
        if (glass) {
            GlassBar(
                Modifier
                    .align(Alignment.TopCenter)
                    .onSizeChanged { headerHeight = with(density) { it.height.toDp() } },
            ) {
                Box(Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
                    threadTopBar()
                }
            }
        }
        if (glass && pinnedMessages.isNotEmpty()) {
            val shown = pinShown.coerceIn(0, pinnedMessages.lastIndex)
            GlassBar(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = headerHeight)
                    .onSizeChanged { pinHeight = with(density) { it.height.toDp() } },
            ) {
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
        }
        if (glass) {
            GlassBar(
                Modifier
                    .align(Alignment.BottomCenter)
                    .onSizeChanged { footerHeight = with(density) { it.height.toDp() } },
            ) {
                Box(
                    Modifier.windowInsetsPadding(
                        WindowInsets.ime.union(WindowInsets.navigationBars).only(WindowInsetsSides.Bottom),
                    ),
                ) {
                Composer(
                    text = viewModel.composer,
                    requestFocus = requestComposerFocus,
                    focusNonce = viewModel.keyboardRequest,
                    attachments = viewModel.attachments,
                    phrases = phrases,
                    location = locationSettings,
                    onText = viewModel::onComposerChange,
                    onAttach = { sourceOpen = true },
                    onAttachFile = { pickFiles.launch(MmsMedia.types) },
                    onAttachContact = onAttachContact,
                    onEditCard = viewModel::editContactCard,
                    onPickReply = viewModel::useReply,
                    onRemoveAttachment = viewModel::removeAttachment,
                    onPasteImages = viewModel::attachPasted,
                    onSend = viewModel::send,
                    onSchedule = viewModel::schedule,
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
                }
            }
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

    confirmSendScheduled?.let { messageId ->
        AlertDialog(
            onDismissRequest = { confirmSendScheduled = null },
            title = { Text(stringResource(R.string.send_scheduled_title)) },
            text = { Text(stringResource(R.string.send_scheduled_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmSendScheduled = null
                    viewModel.sendScheduledNow(messageId)
                }) { Text(stringResource(R.string.send)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmSendScheduled = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    confirmCancelScheduled?.let { messageId ->
        AlertDialog(
            onDismissRequest = { confirmCancelScheduled = null },
            title = { Text(stringResource(R.string.delete_scheduled_title)) },
            text = { Text(stringResource(R.string.delete_scheduled_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmCancelScheduled = null
                    viewModel.cancelScheduled(messageId)
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmCancelScheduled = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    rescheduleMessage?.let { waiting ->
        ScheduleMessageDialog(
            initialSendAt = waiting.sendAt,
            onDismiss = { rescheduleMessage = null },
            onSchedule = { sendAt ->
                viewModel.reschedule(waiting.id, sendAt)
                rescheduleMessage = null
            },
        )
    }

    if (groupNameOpen) {
        GroupNameDialog(
            initial = groupNameDraft,
            onDismiss = { groupNameOpen = false },
            onSave = { name ->
                groupNameOpen = false
                viewModel.setGroupName(name)
            },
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
                        val parts = pendingBar.mediaParts().filter { !it.isVideo && !it.isAudio }
                        val copied = copyMessage(context, body, parts)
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
                    onCancelScheduled = {
                        confirmCancelScheduled = pendingBar.id
                        reactionBar = null
                    },
                    onReschedule = {
                        rescheduleMessage = pendingBar
                        reactionBar = null
                    },
                    onSendScheduledNow = {
                        confirmSendScheduled = pendingBar.id
                        reactionBar = null
                    },
                    size = menuBarSize,
                )
                if (emojiKeyboard) {
                    val onPicked = { emoji: String ->
                        val id = pendingBar.id
                        reactionBar = null
                        viewModel.react(id, emoji)
                    }
                    val pickerBackground = MaterialTheme.colorScheme.surface.toArgb()
                    AndroidView(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(320.dp),
                        factory = { viewContext ->
                            EmojiPickerView(viewContext).apply {
                                setBackgroundColor(pickerBackground)
                            }
                        },
                        update = { picker ->
                            picker.setBackgroundColor(pickerBackground)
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
        val shown = if (group && memberFaces.isNotEmpty()) {
            memberFaces
        } else if (group) {
            members.map { member ->
                MemberFace(
                    member.conversationId,
                    member.matchKey,
                    member.address,
                    member.title,
                    null,
                    linked = member.title.any { it.isLetter() },
                )
            }
        } else {
            listOf(
                MemberFace(
                    conversationId = conversationId,
                    matchKey = conversation?.matchKey.orEmpty(),
                    address = conversation?.address.orEmpty(),
                    title = conversation?.title?.ifBlank { null }
                        ?: conversation?.address?.let(::formatPhone).orEmpty(),
                    photoUri = conversation?.photoUri,
                    linked = conversation?.contactLookupKey != null,
                ),
            )
        }
        PeopleDialog(
            people = shown,
            canRemove = group,
            onDismiss = { peopleOpen = false },
            onAdd = {
                peopleOpen = false
                onAddPerson()
            },
            onRemove = { key ->
                peopleOpen = false
                viewModel.removePerson(key, onOpenThread)
            },
        )
    }
    val editor = viewModel.cardEditor
    if (editor != null) {
        VCardEditorDialog(
            fields = editor.fields,
            editing = editor.path != null,
            onDismiss = viewModel::dismissCardEditor,
            onConfirm = viewModel::confirmCardEditor,
        )
    }
}

@Composable
private fun GroupNameDialog(
    initial: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var name by remember(initial) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.group_name_title)) },
        text = {
            Column {
                Text(
                    stringResource(R.string.group_name_body),
                    modifier = Modifier.padding(bottom = 12.dp),
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(Groups.NAME_MAX) },
                    label = { Text(stringResource(R.string.group_name_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name) }) { Text(stringResource(R.string.pin_note_save)) }
        },
        dismissButton = {
            Row {
                if (initial.isNotBlank()) {
                    TextButton(onClick = { onSave("") }) { Text(stringResource(R.string.group_name_clear)) }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            }
        },
    )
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
        message.mediaParts().any { it.isImage } -> stringResource(R.string.photo)
        message.mediaParts().any { it.isCard } -> stringResource(R.string.contact_card)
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
    people: List<MemberFace>,
    canRemove: Boolean,
    onDismiss: () -> Unit,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.widthIn(min = 280.dp, max = 400.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.conversation_people),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        if (people.size >= 2) {
                            Text(
                                text = stringResource(R.string.people_count, people.size),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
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
                if (people.size >= 2) {
                    Text(
                        text = stringResource(R.string.group_membership_note),
                        modifier = Modifier.padding(top = 8.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Column(
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    people.forEach { person ->
                        PersonRow(
                            person = person,
                            canRemove = canRemove,
                            onRemove = { onRemove(person.matchKey) },
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onAdd)
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PersonAdd,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Text(
                        text = stringResource(R.string.add_person),
                        modifier = Modifier.padding(start = 12.dp),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun PersonRow(
    person: MemberFace,
    canRemove: Boolean,
    onRemove: () -> Unit,
) {
    val phone = formatPhone(person.address)
    val name = person.title.ifBlank { phone }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
            .padding(start = 10.dp, top = 8.dp, bottom = 8.dp, end = if (canRemove) 0.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PastelAvatar(
            title = name,
            key = person.matchKey.ifBlank { person.address },
            size = 44.dp,
            photoUri = person.photoUri,
            phone = person.address,
            glyph = if (person.linked) null else Icons.Filled.Person,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (phone.isNotBlank() && phone != name) {
                Text(
                    text = phone,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (canRemove) {
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.remove_person),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Composer(
    text: String,
    requestFocus: Boolean,
    focusNonce: Int = 0,
    attachments: List<PendingAttachment>,
    phrases: List<String>,
    location: LocationSettings,
    onText: (String) -> Unit,
    onAttach: () -> Unit,
    onAttachFile: () -> Unit,
    onAttachContact: () -> Unit,
    onEditCard: (String) -> Unit,
    onPasteImages: (List<Uri>) -> Unit,
    onPickReply: (String) -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onSend: () -> Unit,
    onSchedule: (Long) -> Unit,
    sendingBlocked: Boolean,
    severalBlocked: Boolean,
    onUnblock: () -> Unit,
    onAddContact: (() -> Unit)? = null,
    onLinkContact: (() -> Unit)? = null,
) {
    var repliesOpen by remember { mutableStateOf(false) }
    var scheduleOpen by remember { mutableStateOf(false) }
    val context = LocalContext.current
    if (scheduleOpen) {
        ScheduleMessageDialog(
            onDismiss = { scheduleOpen = false },
            onSchedule = { sendAt ->
                scheduleOpen = false
                onSchedule(sendAt)
                if (!canScheduleExactAlarms(context)) requestExactAlarm(context)
            },
        )
    }
    val field = remember { TextFieldState(text) }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val view = LocalView.current
    LaunchedEffect(requestFocus, focusNonce) {
        if (!requestFocus && focusNonce == 0) return@LaunchedEffect
        val input = view.context.getSystemService(InputMethodManager::class.java)
        repeat(20) {
            if (view.hasWindowFocus()) {
                val attached = runCatching { focusRequester.requestFocus() }.isSuccess
                if (attached) {
                    keyboard?.show()
                    input?.showSoftInput(view, InputMethodManager.SHOW_IMPLICIT)
                    return@LaunchedEffect
                }
            }
            delay(50)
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
                        MessageMedia(
                            path = item.path,
                            mime = item.mime,
                            compact = true,
                            onEdit = if (item.isCard) {
                                { onEditCard(item.path) }
                            } else {
                                null
                            },
                        )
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
            IconButton(onClick = onAttachContact) {
                Icon(
                    Icons.Filled.ContactPage,
                    contentDescription = stringResource(R.string.attach_contact),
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
            val canSend = !sendingBlocked && (text.isNotBlank() || attachments.isNotEmpty())
            IconButton(
                onClick = { scheduleOpen = true },
                enabled = canSend,
            ) {
                Icon(
                    Icons.Filled.Schedule,
                    contentDescription = stringResource(R.string.schedule_send),
                )
            }
            IconButton(
                onClick = onSend,
                enabled = canSend,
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

private fun copyMessage(context: Context, body: String, parts: List<PendingAttachment>): Boolean {
    val cardText = parts.filter { it.isCard }.mapNotNull { part ->
        runCatching { File(part.path).readText() }.getOrNull()?.takeIf { it.isNotBlank() }
    }
    val text = listOfNotNull(body.takeIf { it.isNotBlank() }).plus(cardText).joinToString("\n").ifBlank { null }
    val uris = parts.filter { it.isImage }.mapNotNull { part ->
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

private fun openCamera(context: Context, takePicture: ActivityResultLauncher<Uri>) {
    val directory = File(context.cacheDir, "mms").apply { mkdirs() }
    val file = File(directory, "capture-${System.currentTimeMillis()}.jpg")
    if (!file.createNewFile()) {
        Toast.makeText(context, R.string.camera_unavailable, Toast.LENGTH_LONG).show()
        return
    }
    File(directory, "pending-capture.txt").writeText(file.absolutePath)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    val opened = runCatching { takePicture.launch(uri) }.isSuccess
    if (!opened) {
        file.delete()
        File(directory, "pending-capture.txt").delete()
        Toast.makeText(context, R.string.camera_unavailable, Toast.LENGTH_LONG).show()
    }
}

private fun takePendingCapture(context: Context, saved: Boolean): File? {
    val directory = File(context.cacheDir, "mms")
    val marker = File(directory, "pending-capture.txt")
    val path = marker.takeIf { it.isFile }?.readText()?.trim().orEmpty()
    marker.delete()
    val file = path.takeIf { it.isNotEmpty() }?.let(::File)
    if (saved && file != null && file.isFile) return file
    file?.delete()
    return null
}

private fun locationGranted(context: Context): Boolean {
    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
    return fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED
}
