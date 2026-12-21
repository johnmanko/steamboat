package com.johnmanko.app.steamboat.ui.inbox

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.StickyNote2
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import kotlinx.coroutines.flow.first
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.paging.compose.itemKey
import com.johnmanko.app.steamboat.R
import com.johnmanko.app.steamboat.data.db.ConversationEntity
import com.johnmanko.app.steamboat.data.db.ConversationMemberEntity
import com.johnmanko.app.steamboat.data.prefs.NotificationPreferences
import com.johnmanko.app.steamboat.domain.AlertPolicy
import com.johnmanko.app.steamboat.domain.MessageAttachments
import com.johnmanko.app.steamboat.ui.notify.alertClueLabel
import com.johnmanko.app.steamboat.ui.notify.alertIcon
import com.johnmanko.app.steamboat.data.db.BlankMedia
import com.johnmanko.app.steamboat.data.db.MemberFace
import com.johnmanko.app.steamboat.data.db.MessageSearchHit
import com.johnmanko.app.steamboat.data.sms.isDefaultSmsApp
import com.johnmanko.app.steamboat.domain.PhoneNumbers
import com.johnmanko.app.steamboat.ui.block.BlockNumberDialog
import com.johnmanko.app.steamboat.ui.block.BlockRequest
import com.johnmanko.app.steamboat.ui.block.BlockTarget
import com.johnmanko.app.steamboat.ui.block.UnblockNumberDialog
import com.johnmanko.app.steamboat.ui.block.blockTargets
import com.johnmanko.app.steamboat.ui.components.GlassBar
import com.johnmanko.app.steamboat.ui.components.GroupAvatarRow
import com.johnmanko.app.steamboat.ui.components.LocalGlassLook
import com.johnmanko.app.steamboat.ui.components.PastelAvatar
import com.johnmanko.app.steamboat.ui.theme.LocalThemeWash
import com.johnmanko.app.steamboat.ui.theme.quieterOn
import com.johnmanko.app.steamboat.ui.theme.strongerOn
import com.johnmanko.app.steamboat.ui.theme.washContentColor
import com.johnmanko.app.steamboat.ui.theme.washTopBarColors
import com.johnmanko.app.steamboat.ui.format.formatConversationTime
import com.johnmanko.app.steamboat.ui.format.formatPhone
import com.johnmanko.app.steamboat.ui.format.searchPreview
import com.johnmanko.app.steamboat.ui.format.TextExcerpt
import androidx.compose.foundation.lazy.LazyColumn
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InboxRoute(
    viewModel: InboxViewModel,
    notificationSettings: NotificationPreferences,
    onOpenThread: (Long) -> Unit,
    onOpenMessage: (Long, Long) -> Unit,
    onNewMessage: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val conversations = viewModel.conversations.collectAsLazyPagingItems()
    val hits = viewModel.hits.collectAsLazyPagingItems()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val searchOpen by viewModel.searchOpen.collectAsStateWithLifecycle()
    val pinsOnly by viewModel.pinsOnly.collectAsStateWithLifecycle()
    val mediaOnly by viewModel.mediaOnly.collectAsStateWithLifecycle()
    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()
    val alerts by notificationSettings.overrides.collectAsStateWithLifecycle(emptyMap())
    val memberFaces by viewModel.memberFaces.collectAsStateWithLifecycle()
    val globalAlert by notificationSettings.global.collectAsStateWithLifecycle(AlertPolicy())
    val searchFocus = remember { FocusRequester() }
    var focusSearch by remember { mutableStateOf(false) }
    LaunchedEffect(focusSearch) {
        if (focusSearch) {
            searchFocus.requestFocus()
            focusSearch = false
        }
    }
    val context = LocalContext.current
    var recheckSetup by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val activity = remember(context) { context.findActivity() }
    // A freshly opened app starts before the activity is resumed. Returning from
    // another screen happens while the activity is already resumed, so the list
    // keeps the scroll position saved for that visit.
    var openAtTop by remember { mutableStateOf(activity.lifecycle.currentState != Lifecycle.State.RESUMED) }
    var pauseForSystem by remember { mutableStateOf(false) }
    DisposableEffect(activity) {
        // Adding an observer replays ON_START when the activity is already running.
        // Only a start that follows a stop means the app was opened again.
        var stopped = false
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) stopped = true
            if (event == Lifecycle.Event.ON_START && stopped) {
                stopped = false
                if (pauseForSystem) pauseForSystem = false else openAtTop = true
            }
        }
        activity.lifecycle.addObserver(observer)
        onDispose { activity.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(openAtTop) {
        if (!openAtTop) return@LaunchedEffect
        // Import first. Scrolling before the new row exists keeps the previous
        // top thread on screen and leaves the new one above the list.
        viewModel.importLatest()
        conversations.refresh()
        var stableTop = -1L
        var steady = 0
        for (attempt in 0 until 30) {
            snapshotFlow { conversations.loadState.refresh to conversations.peek(0)?.id }
                .first { (refresh, _) -> refresh !is LoadState.Loading }
            listState.scrollToItem(0)
            withFrameNanos { }
            val top = conversations.peek(0)?.id ?: -1L
            steady = if (top == stableTop && listState.firstVisibleItemIndex == 0) steady + 1 else 0
            stableTop = top
            if (steady >= 2) break
        }
        openAtTop = false
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                recheckSetup = !recheckSetup
                conversations.refresh()
                viewModel.reloadBlocked()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val missing = remember(recheckSetup) { missingPermissions(context) }
    val defaultSms = remember(recheckSetup) { context.isDefaultSmsApp() }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        recheckSetup = !recheckSetup
        viewModel.refresh()
    }
    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        recheckSetup = !recheckSetup
        viewModel.refresh()
    }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }
    var confirmDelete by remember { mutableStateOf(false) }
    var blockRequest by remember { mutableStateOf<BlockRequest?>(null) }
    var unblockRequest by remember { mutableStateOf<List<String>?>(null) }
    val scope = rememberCoroutineScope()
    val selecting = selectedIds.isNotEmpty()
    val selectedId = selectedIds.singleOrNull()
    var selectedFullyBlocked by remember(selectedId) { mutableStateOf(false) }
    var selectedAllPinned by remember(selectedIds) { mutableStateOf(false) }
    LaunchedEffect(selectedIds) {
        selectedAllPinned = selectedIds.isNotEmpty() && selectedIds.all { id ->
            viewModel.conversation(id)?.isPinned() == true
        }
    }
    LaunchedEffect(selectedId, viewModel.blockedKeys) {
        val id = selectedId
        if (id == null) {
            selectedFullyBlocked = false
            return@LaunchedEffect
        }
        val conversation = viewModel.conversation(id)
        val members = viewModel.members(id)
        selectedFullyBlocked = fullyBlocked(conversation, members, viewModel.blockedKeys)
    }
    BackHandler(enabled = selecting && !confirmDelete) {
        selectedIds = emptySet()
    }
    fun toggleSelected(id: Long) {
        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
    }

    val glass = LocalGlassLook.current
    var headerHeight by remember { mutableStateOf(0.dp) }
    val density = LocalDensity.current
    val inboxHeader: @Composable () -> Unit = {
            if (selecting) {
                SelectionBar(
                    count = selectedIds.size,
                    unblock = selectedFullyBlocked,
                    unfavorite = selectedAllPinned,
                    onExit = { selectedIds = emptySet() },
                    onPin = {
                        val ids = selectedIds
                        val unpin = selectedAllPinned
                        selectedIds = emptySet()
                        viewModel.setPinned(ids, pinned = !unpin)
                    },
                    onDelete = { confirmDelete = true },
                    onBlock = {
                        val id = selectedIds.singleOrNull() ?: return@SelectionBar
                        scope.launch {
                            val conversation = viewModel.conversation(id) ?: return@launch
                            val members = viewModel.members(id)
                            val targets = blockTargets(
                                title = conversation.title,
                                address = conversation.address,
                                members = members,
                            )
                            if (selectedFullyBlocked) {
                                val blocked = targets
                                    .map { it.address }
                                    .filter { PhoneNumbers.matchKey(it) in viewModel.blockedKeys }
                                if (blocked.isNotEmpty()) unblockRequest = blocked
                            } else if (targets.isNotEmpty()) {
                                blockRequest = BlockRequest(id, targets)
                            }
                        }
                    },
                )
            } else if (searchOpen) {
                SearchField(
                    query = query,
                    pinsOnly = pinsOnly,
                    mediaOnly = mediaOnly,
                    focusRequester = searchFocus,
                    onQuery = viewModel::onQuery,
                    onClose = viewModel::closeSearch,
                    onTogglePins = viewModel::togglePinsOnly,
                    onToggleMedia = viewModel::toggleMediaOnly,
                )
            } else {
                TopAppBar(
                    windowInsets = if (glass) WindowInsets(0, 0, 0, 0) else TopAppBarDefaults.windowInsets,
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painter = painterResource(R.drawable.ic_steamboat),
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp),
                            )
                            Text(stringResource(R.string.inbox_title))
                            Icon(
                                imageVector = alertIcon(globalAlert),
                                contentDescription = alertClueLabel(globalAlert),
                                modifier = Modifier
                                    .padding(start = 8.dp)
                                    .size(20.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            viewModel.openSearch()
                            focusSearch = true
                        }) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = stringResource(R.string.search),
                            )
                        }
                        IconButton(onClick = onOpenSettings) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = stringResource(R.string.settings),
                            )
                        }
                    },
                    colors = washTopBarColors(),
                )
            }
    }
    Scaffold(
        containerColor = Color.Transparent,
        contentColor = washContentColor(),
        topBar = {
            if (!glass) inboxHeader()
        },
        floatingActionButton = {
            if (!selecting) {
                FloatingActionButton(onClick = onNewMessage) {
                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.new_message))
                }
            }
        },
    ) { padding ->
        val showSetup = missing.isNotEmpty() || !defaultSms
        var bannerHeight by remember { mutableStateOf(0.dp) }
        Box(Modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier
                .fillMaxSize()
                .then(if (glass) Modifier else Modifier.padding(padding)),
        ) {
            Box(Modifier.fillMaxSize()) {
                val listTop = if (glass) {
                    headerHeight + if (showSetup) bannerHeight else 0.dp
                } else {
                    0.dp
                }
                val listBottom = 88.dp + if (glass) padding.calculateBottomPadding() else 0.dp
                if (query.isBlank() && !pinsOnly && !mediaOnly) {
                    ConversationList(
                        conversations = conversations,
                        listState = listState,
                        memberFaces = memberFaces,
                        alerts = alerts,
                        blockedKeys = viewModel.blockedKeys,
                        query = query,
                        selecting = selecting,
                        selectedIds = selectedIds,
                        onOpenThread = onOpenThread,
                        onToggle = ::toggleSelected,
                        onStartSelection = { selectedIds = selectedIds + it },
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = listTop, bottom = listBottom),
                    )
                } else {
                    MessageHitList(
                        hits = hits,
                        memberFaces = memberFaces,
                        query = query,
                        emptyMessage = emptySearchMessage(query, pinsOnly, mediaOnly),
                        onOpenMessage = onOpenMessage,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = listTop, bottom = listBottom),
                    )
                }
                if (showSetup) {
                    Box(
                        Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = if (glass) headerHeight else 0.dp)
                            .onSizeChanged { bannerHeight = with(density) { it.height.toDp() } },
                    ) {
                        SetupBanner(
                            needsPermissions = missing.isNotEmpty(),
                            needsDefault = !defaultSms,
                            onGrant = {
                                pauseForSystem = true
                                permissionLauncher.launch(missing.toTypedArray())
                            },
                            onMakeDefault = {
                                pauseForSystem = true
                                val roles = context.getSystemService(RoleManager::class.java)
                                roleLauncher.launch(roles.createRequestRoleIntent(RoleManager.ROLE_SMS))
                            },
                        )
                    }
                }
            }
        }
        if (glass) {
            GlassBar(
                Modifier
                    .align(Alignment.TopCenter)
                    .onSizeChanged { headerHeight = with(density) { it.height.toDp() } },
            ) {
                Box(Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
                    inboxHeader()
                }
            }
            GlassBar(
                Modifier.align(Alignment.BottomCenter),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .height(24.dp),
                )
            }
        }
        }
    }

    if (confirmDelete) {
        val many = selectedIds.size > 1
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = {
                Text(
                    stringResource(
                        if (many) R.string.delete_conversations_title else R.string.delete_conversation_title,
                    ),
                )
            },
            text = {
                Text(
                    stringResource(
                        if (many) R.string.delete_conversations_body else R.string.delete_conversation_body,
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val ids = selectedIds
                    confirmDelete = false
                    selectedIds = emptySet()
                    viewModel.deleteConversations(ids)
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    UnblockNumberDialog(
        addresses = unblockRequest,
        onDismiss = { unblockRequest = null },
        onConfirm = {
            val addresses = unblockRequest.orEmpty()
            unblockRequest = null
            viewModel.unblockNumbers(addresses) { unblocked ->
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
            val request = blockRequest ?: return@BlockNumberDialog
            val group = request.targets.size >= 2
            blockRequest = null
            viewModel.blockNumbers(addresses, request.conversationId, removeMessages, group) { blocked ->
                if (blocked && removeMessages && !group) selectedIds = emptySet()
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
            }
        },
    )
}

private fun emptySearchMessage(query: String, pinsOnly: Boolean, mediaOnly: Boolean): Int = when {
    query.isNotBlank() -> R.string.no_matches
    pinsOnly && !mediaOnly -> R.string.no_pinned_messages
    mediaOnly && !pinsOnly -> R.string.no_media
    else -> R.string.no_matches
}

@Composable
private fun SearchField(
    query: String,
    pinsOnly: Boolean,
    mediaOnly: Boolean,
    focusRequester: FocusRequester,
    onQuery: (String) -> Unit,
    onClose: () -> Unit,
    onTogglePins: () -> Unit,
    onToggleMedia: () -> Unit,
) {
    val glass = LocalGlassLook.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (glass) Modifier else Modifier.windowInsetsPadding(WindowInsets.statusBars))
            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQuery,
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester),
            placeholder = { Text(stringResource(R.string.search_messages)) },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            leadingIcon = {
                IconButton(onClick = onClose) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.close_search),
                    )
                }
            },
            trailingIcon = if (query.isEmpty()) {
                null
            } else {
                {
                    IconButton(onClick = { onQuery("") }) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = stringResource(R.string.clear_search),
                        )
                    }
                }
            },
        )
        FilterToggle(
            selected = pinsOnly,
            icon = Icons.Filled.PushPin,
            showLabel = R.string.show_pinned_messages,
            showingLabel = R.string.showing_pinned_messages,
            onClick = onTogglePins,
        )
        FilterToggle(
            selected = mediaOnly,
            icon = Icons.Filled.PermMedia,
            showLabel = R.string.show_media,
            showingLabel = R.string.showing_media,
            onClick = onToggleMedia,
        )
    }
}

@Composable
private fun FilterToggle(
    selected: Boolean,
    icon: ImageVector,
    showLabel: Int,
    showingLabel: Int,
    onClick: () -> Unit,
) {
    val content = MaterialTheme.colorScheme.onBackground
    val description = stringResource(if (selected) showingLabel else showLabel)
    IconButton(onClick = onClick) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawCircle(content)
                        drawContent()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = description,
                    tint = Color.Black,
                    modifier = Modifier.graphicsLayer(blendMode = BlendMode.DstOut),
                )
            }
        } else {
            Icon(
                imageVector = icon,
                contentDescription = description,
                tint = content,
            )
        }
    }
}

@Composable
private fun SetupBanner(
    needsPermissions: Boolean,
    needsDefault: Boolean,
    onGrant: () -> Unit,
    onMakeDefault: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.permissions_title),
                style = MaterialTheme.typography.titleMedium,
            )
            if (needsPermissions) {
                Text(stringResource(R.string.permissions_body), style = MaterialTheme.typography.bodyMedium)
                Button(onClick = onGrant) { Text(stringResource(R.string.grant_permissions)) }
            }
            if (needsDefault) {
                Text(stringResource(R.string.default_sms_body), style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(onClick = onMakeDefault) { Text(stringResource(R.string.make_default)) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectionBar(
    count: Int,
    unblock: Boolean,
    unfavorite: Boolean,
    onExit: () -> Unit,
    onPin: () -> Unit,
    onDelete: () -> Unit,
    onBlock: () -> Unit,
) {
    val glass = LocalGlassLook.current
    TopAppBar(
        windowInsets = if (glass) WindowInsets(0, 0, 0, 0) else TopAppBarDefaults.windowInsets,
        title = { Text(pluralStringResource(R.plurals.selected_count, count, count)) },
        navigationIcon = {
            IconButton(onClick = onExit) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.exit_selection),
                )
            }
        },
        actions = {
            IconButton(onClick = onPin) {
                Icon(
                    Icons.Filled.Star,
                    contentDescription = stringResource(if (unfavorite) R.string.unfavorite else R.string.favorite),
                )
            }
            IconButton(onClick = onBlock, enabled = count == 1) {
                Icon(
                    if (unblock) Icons.Filled.LockOpen else Icons.Filled.Block,
                    contentDescription = stringResource(if (unblock) R.string.unblock else R.string.block_number),
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = stringResource(R.string.delete),
                )
            }
        },
        colors = washTopBarColors(),
    )
}

@Composable
private fun ConversationList(
    conversations: LazyPagingItems<ConversationEntity>,
    listState: LazyListState,
    memberFaces: Map<Long, List<MemberFace>>,
    alerts: Map<Long, AlertPolicy>,
    blockedKeys: Set<String>,
    query: String,
    selecting: Boolean,
    selectedIds: Set<Long>,
    onOpenThread: (Long) -> Unit,
    onToggle: (Long) -> Unit,
    onStartSelection: (Long) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(bottom = 88.dp),
) {
    val refresh = conversations.loadState.refresh
    when {
        refresh is LoadState.Loading && conversations.itemCount == 0 -> {
            Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        refresh is LoadState.NotLoading && conversations.itemCount == 0 -> {
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = stringResource(if (query.isBlank()) R.string.no_messages else R.string.no_matches),
                    style = MaterialTheme.typography.titleMedium,
                )
                if (query.isBlank()) {
                    Text(
                        text = stringResource(R.string.no_messages_body),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }
        else -> {
            LazyColumn(
                state = listState,
                modifier = modifier.fillMaxSize(),
                contentPadding = contentPadding,
            ) {
                items(
                    count = conversations.itemCount,
                    key = conversations.itemKey { it.id },
                    contentType = conversations.itemContentType { "conversation" },
                ) { index ->
                    val conversation = conversations[index] ?: return@items
                    val picked = conversation.id in selectedIds
                    val previousPinned = if (index == 0) null else conversations.peek(index - 1)?.isPinned()
                    val nextPinned = if (index + 1 >= conversations.itemCount) {
                        null
                    } else {
                        conversations.peek(index + 1)?.isPinned()
                    }
                    val atEnd = index == conversations.itemCount - 1 &&
                        conversations.loadState.append.endOfPaginationReached
                    if (showFavoritesHeader(index, conversation.isPinned(), previousPinned)) {
                        FavoritesHeader()
                    }
                    ConversationRow(
                        conversation,
                        people = memberFaces[conversation.id].orEmpty(),
                        alert = alerts[conversation.id],
                        blocked = hasBlockedNumber(conversation, blockedKeys),
                        selected = picked,
                        onClick = {
                            if (selecting) onToggle(conversation.id) else onOpenThread(conversation.id)
                        },
                        onLongClick = { onStartSelection(conversation.id) },
                    )
                    if (showFavoritesDivider(conversation.isPinned(), nextPinned, atEnd)) {
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageHitList(
    hits: LazyPagingItems<MessageSearchHit>,
    memberFaces: Map<Long, List<MemberFace>>,
    query: String,
    emptyMessage: Int,
    onOpenMessage: (Long, Long) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(bottom = 88.dp),
) {
    val refresh = hits.loadState.refresh
    when {
        refresh is LoadState.Loading && hits.itemCount == 0 -> {
            Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        refresh is LoadState.NotLoading && hits.itemCount == 0 -> {
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = stringResource(emptyMessage),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
        else -> {
            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = contentPadding,
            ) {
                items(
                    count = hits.itemCount,
                    key = hits.itemKey { it.id },
                    contentType = hits.itemContentType { "hit" },
                ) { index ->
                    val hit = hits[index] ?: return@items
                    MessageHitRow(
                        hit,
                        query,
                        people = memberFaces[hit.conversationId].orEmpty(),
                        onClick = { onOpenMessage(hit.conversationId, hit.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageHitRow(
    hit: MessageSearchHit,
    query: String,
    people: List<MemberFace>,
    onClick: () -> Unit,
) {
    val yesterday = stringResource(R.string.yesterday)
    val ink = MaterialTheme.colorScheme.onSurface
    val wash = LocalThemeWash.current
    val surfaces = listOf(wash.top, wash.middle, wash.bottom)
    val nameColor = ink.strongerOn(wash.middle, surfaces)
    val quiet = ink.quieterOn(wash.middle, surfaces)
    val photo = stringResource(R.string.photo)
    val video = stringResource(R.string.video)
    val audio = stringResource(R.string.audio)
    val contact = stringResource(R.string.contact_card)
    val preview = remember(hit.body, hit.note, hit.mediaPath, hit.mediaMime, hit.attachments, query, photo, video, audio, contact) {
        val label = when (hit.blankMedia()) {
            BlankMedia.Photo -> photo
            BlankMedia.Video -> video
            BlankMedia.Audio -> audio
            BlankMedia.Contact -> contact
            null -> null
        }
        searchPreview(hit.body, hit.note, query, label)
    }
    val highlight = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val group = hit.matchKey.startsWith("g:")
        PastelAvatar(
            title = hit.title,
            key = hit.matchKey.ifBlank { hit.address },
            photoUri = if (group) null else hit.photoUri,
            phone = hit.address,
            glyph = when {
                group -> Icons.Filled.Groups
                !hit.linked -> Icons.Filled.Person
                else -> null
            },
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = hit.title.ifBlank { formatPhone(hit.address) },
                    modifier = Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.titleMedium,
                    color = nameColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (group) {
                    GroupAvatarRow(
                        people = people,
                        nameStyle = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }
            ExcerptLine(preview.message, quiet, highlight, nameColor, maxLines = if (preview.note == null) 2 else 1)
            preview.note?.let { note ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.StickyNote2,
                        contentDescription = stringResource(R.string.pin_note),
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .size(14.dp),
                        tint = quiet,
                    )
                    ExcerptLine(note, quiet, highlight, nameColor, maxLines = 1, modifier = Modifier.weight(1f))
                }
            }
        }
        Text(
            text = formatConversationTime(hit.sentAt, yesterday),
            style = MaterialTheme.typography.labelMedium,
            color = quiet,
        )
    }
}

@Composable
private fun ExcerptLine(
    excerpt: TextExcerpt,
    color: Color,
    highlight: Color,
    highlightInk: Color,
    maxLines: Int,
    modifier: Modifier = Modifier,
) {
    Text(
        text = buildAnnotatedString {
            append(excerpt.text)
            excerpt.highlights.forEach { range ->
                addStyle(
                    SpanStyle(background = highlight, color = highlightInk, fontWeight = FontWeight.SemiBold),
                    range.first,
                    range.last + 1,
                )
            }
        },
        modifier = modifier,
        style = MaterialTheme.typography.bodyMedium,
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun FavoritesHeader() {
    Row(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Filled.Star,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = stringResource(R.string.favorites),
            modifier = Modifier.padding(start = 8.dp),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun ConversationRow(
    conversation: ConversationEntity,
    people: List<MemberFace>,
    alert: AlertPolicy?,
    blocked: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val yesterday = stringResource(R.string.yesterday)
    val unreadLabel = stringResource(R.string.unread_count, conversation.unreadCount)
    val ink = MaterialTheme.colorScheme.onSurface
    val wash = LocalThemeWash.current
    val surfaces = listOf(wash.top, wash.middle, wash.bottom)
    val nameColor = ink.strongerOn(wash.middle, surfaces)
    val quiet = ink.quieterOn(wash.middle, surfaces)
    val highlight = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
    val group = people.size >= 2
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) highlight else Color.Transparent)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = stringResource(R.string.selected_mark),
                modifier = Modifier
                    .padding(end = 8.dp)
                    .size(24.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        PastelAvatar(
            title = conversation.title,
            key = conversation.matchKey.ifBlank { conversation.address },
            photoUri = if (group) null else conversation.photoUri,
            phone = conversation.address,
            glyph = when {
                group -> Icons.Filled.Groups
                conversation.contactLookupKey == null -> Icons.Filled.Person
                else -> null
            },
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = conversation.title.ifBlank { formatPhone(conversation.address) },
                    modifier = Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.titleMedium,
                    color = nameColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (group) {
                    GroupAvatarRow(
                        people = people,
                        nameStyle = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
                if (blocked) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.padding(start = 8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.blocked_pill),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }
            }
            val draft = conversation.hasDraft()
            Text(
                text = if (draft) {
                    stringResource(
                        R.string.draft_snippet,
                        conversation.draftBody.ifBlank { draftAttachmentLabel(conversation.draftAttachments) },
                    )
                } else {
                    conversation.snippet
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (draft) MaterialTheme.colorScheme.primary else quiet,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (conversation.isPinned()) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = stringResource(R.string.favorite),
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .size(16.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                if (alert != null) {
                    Icon(
                        imageVector = alertIcon(alert),
                        contentDescription = alertClueLabel(alert),
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .size(16.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                Text(
                    text = formatConversationTime(conversation.updatedAt, yesterday),
                    style = MaterialTheme.typography.labelMedium,
                    color = quiet,
                )
            }
            if (conversation.unreadCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .semantics { contentDescription = unreadLabel },
                ) {
                    Text(
                        text = if (conversation.unreadCount > 99) "99+" else conversation.unreadCount.toString(),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
}

private fun recipientKeys(
    conversation: ConversationEntity?,
    members: List<ConversationMemberEntity>,
): List<String> {
    if (members.size >= 2) return members.map { it.matchKey }.filter { it.isNotBlank() }
    val key = conversation?.matchKey
        ?.takeIf { it.isNotBlank() && !it.startsWith("g:") }
        ?: PhoneNumbers.matchKey(conversation?.address.orEmpty())
    return listOf(key).filter { it.isNotBlank() }
}

private fun fullyBlocked(
    conversation: ConversationEntity?,
    members: List<ConversationMemberEntity>,
    blocked: Set<String>,
): Boolean {
    val keys = recipientKeys(conversation, members)
    return keys.isNotEmpty() && keys.all { it in blocked }
}

private fun hasBlockedNumber(conversation: ConversationEntity, blocked: Set<String>): Boolean {
    val keys = if (conversation.matchKey.startsWith("g:")) {
        conversation.matchKey.removePrefix("g:").split(',')
    } else {
        listOf(conversation.matchKey)
    }
    return keys.any { it.isNotBlank() && it in blocked }
}

private fun Context.findActivity(): ComponentActivity {
    var current = this
    while (current is ContextWrapper) {
        if (current is ComponentActivity) return current
        current = current.baseContext
    }
    error("Inbox is not hosted by an activity")
}

@Composable
private fun draftAttachmentLabel(stored: String): String {
    val parts = MessageAttachments.decode(stored)
    return stringResource(
        when {
            parts.any { it.isVideo } -> R.string.video
            parts.any { it.isAudio } -> R.string.audio
            parts.any { it.isImage } -> R.string.photo
            parts.any { it.isCard } -> R.string.contact_card
            else -> R.string.photo
        },
    )
}

private fun missingPermissions(context: Context): List<String> {
    val wanted = buildList {
        add(Manifest.permission.READ_SMS)
        add(Manifest.permission.RECEIVE_SMS)
        add(Manifest.permission.SEND_SMS)
        add(Manifest.permission.READ_CONTACTS)
        add(Manifest.permission.WRITE_CONTACTS)
        if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
    }
    return wanted.filter {
        ContextCompat.checkSelfPermission(context, it) != android.content.pm.PackageManager.PERMISSION_GRANTED
    }
}
