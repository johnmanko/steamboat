package com.johnmanko.app.steamboat.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.StickyNote2
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.johnmanko.app.steamboat.R
import com.johnmanko.app.steamboat.data.db.MessageEntity
import com.johnmanko.app.steamboat.data.links.LinkPreviewStore
import com.johnmanko.app.steamboat.data.links.showPreviewDisabledNotice
import com.johnmanko.app.steamboat.data.prefs.LinkPreviewMode
import com.johnmanko.app.steamboat.data.prefs.LinkTapAction
import com.johnmanko.app.steamboat.domain.MessageStatus
import com.johnmanko.app.steamboat.ui.format.formatMessageTime
import com.johnmanko.app.steamboat.ui.format.textLinks
import com.johnmanko.app.steamboat.ui.theme.LocalPastel
import com.johnmanko.app.steamboat.ui.theme.LocalThemeWash
import com.johnmanko.app.steamboat.ui.theme.reversed

private val OutgoingShape = RoundedCornerShape(18.dp, 18.dp, 6.dp, 18.dp)
private val IncomingShape = RoundedCornerShape(18.dp, 18.dp, 18.dp, 6.dp)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MessageBubble(
    message: MessageEntity,
    onActions: () -> Unit,
    reactions: List<String> = emptyList(),
    onReactions: () -> Unit = {},
    senderName: String? = null,
    highlighted: Boolean = false,
    linkPreviewMode: LinkPreviewMode = LinkPreviewMode.NEVER,
    linkTap: LinkTapAction = LinkTapAction.OPEN,
    linkPreviews: LinkPreviewStore? = null,
    onOpenNote: () -> Unit = {},
    onOpenLinkPreviewSettings: () -> Unit = {},
    onSaveContact: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val pastel = LocalPastel.current
    val yesterday = stringResource(R.string.yesterday)
    val context = LocalContext.current
    var pendingLink by remember(message.id) { mutableStateOf<String?>(null) }
    val copied = stringResource(R.string.copied)
    val handleLink = { url: String ->
        when (linkTap) {
            LinkTapAction.OPEN -> openLink(context, url)
            LinkTapAction.COPY -> {
                copyLink(context, url)
                Toast.makeText(context, copied, Toast.LENGTH_SHORT).show()
            }
            LinkTapAction.ASK -> pendingLink = url
        }
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = if (message.outgoing) Arrangement.End else Arrangement.Start,
    ) {
        val shape = if (message.outgoing) OutgoingShape else IncomingShape
        val base = if (message.outgoing) pastel.outgoing else pastel.incoming
        val scheme = MaterialTheme.colorScheme
        val pinned = message.isPinned()
        val mark = if (pinned) scheme.primary else null
        val ink = if (pinned) {
            scheme.onBackground
        } else if (message.outgoing) {
            pastel.onOutgoing
        } else {
            pastel.onIncoming
        }
        val outline = when {
            highlighted -> scheme.primary
            mark != null -> mark
            else -> null
        }
        var audioWide by remember(message.id) { mutableStateOf(false) }
        val media = message.mediaParts()
        val noted = message.hasPinNote()
        Surface(
            modifier = Modifier
                .then(if (audioWide) Modifier.fillMaxWidth() else Modifier)
                .then(if (outline == null) Modifier else Modifier.border(2.dp, outline, shape)),
            shape = shape,
            color = if (pinned) Color.Transparent else base,
            shadowElevation = 3.dp,
            tonalElevation = 0.dp,
        ) {
            Column(
                modifier = Modifier
                    .then(if (audioWide) Modifier.fillMaxWidth() else Modifier.widthIn(max = 280.dp))
                    .then(
                        if (pinned) Modifier.background(LocalThemeWash.current.reversed()) else Modifier,
                    )
                    .combinedClickable(
                        interactionSource = null,
                        indication = null,
                        onClick = {},
                        onLongClick = onActions,
                    )
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (!senderName.isNullOrBlank()) {
                    Text(
                        text = senderName,
                        style = MaterialTheme.typography.labelLarge,
                        color = ink,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
                val cards = media.filter { it.isCard }
                val images = media.filter { !it.isVideo && !it.isAudio && !it.isCard }
                val videos = media.filter { it.isVideo }
                cards.forEach { part ->
                    MessageMedia(
                        path = part.path,
                        mime = part.mime,
                        tint = ink,
                        onLongClick = onActions,
                        onSave = if (message.outgoing) null else ({ onSaveContact(part.path) }),
                    )
                }
                media.filter { it.isAudio }.forEach { part ->
                    MessageMedia(
                        path = part.path,
                        mime = part.mime,
                        tint = ink,
                        onLongClick = onActions,
                        onAudioExpanded = { open -> audioWide = open },
                    )
                }
                videos.forEach { part ->
                    MessageMedia(
                        path = part.path,
                        mime = part.mime,
                        tint = ink,
                        onLongClick = onActions,
                    )
                }
                if (images.size >= 2) {
                    ImageCollage(
                        images,
                        onLongClick = onActions,
                    )
                } else {
                    images.forEach { part ->
                        MessageMedia(
                            path = part.path,
                            mime = part.mime,
                            onLongClick = onActions,
                        )
                    }
                }
                if (message.body.isNotBlank()) {
                    MessageBody(message.body, ink, handleLink)
                    val links = textLinks(message.body)
                    if (links.isNotEmpty() && linkPreviews != null) {
                        val saved by linkPreviews.observe(message.id)
                            .collectAsStateWithLifecycle(emptyList())
                        links.forEach { link ->
                            LinkPreviewSlot(
                                messageId = message.id,
                                url = link.url,
                                mode = linkPreviewMode,
                                saved = saved.firstOrNull { it.url == link.url },
                                store = linkPreviews,
                                showHost = links.size > 1,
                                onOpen = { handleLink(link.url) },
                                onLongClick = onActions,
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                            )
                        }
                        if (showPreviewDisabledNotice(linkPreviewMode, links.map { it.url }, saved.map { it.url }.toSet())) {
                            PreviewToast(
                                text = stringResource(R.string.link_preview_disabled),
                                onClick = onOpenLinkPreviewSettings,
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                            )
                        }
                    }
                }
                if (noted) {
                    PreviewToast(
                        text = message.pinNote,
                        onClick = onOpenNote,
                        leadingIcon = Icons.AutoMirrored.Filled.StickyNote2,
                        maxLines = 2,
                        onLongClick = onActions,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                }
                Row(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (reactions.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onReactions)
                                .padding(end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            reactions.distinct().forEach { emoji ->
                                Text(
                                    text = emoji,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.padding(end = 2.dp),
                                )
                            }
                        }
                    }
                    if (mark != null) {
                        Icon(
                            imageVector = Icons.Filled.PushPin,
                            contentDescription = stringResource(R.string.pinned),
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .size(14.dp),
                            tint = mark,
                        )
                    }
                    if (message.status == MessageStatus.SCHEDULED) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .size(14.dp),
                            tint = ink.copy(alpha = 0.72f),
                        )
                    }
                    Text(
                        text = statusLine(message, yesterday),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (pinned) ink else ink.copy(alpha = 0.72f),
                    )
                }
            }
        }
        pendingLink?.let { url ->
            LinkActionOverlay(
                onOpen = {
                    pendingLink = null
                    openLink(context, url)
                },
                onCopy = {
                    pendingLink = null
                    copyLink(context, url)
                    Toast.makeText(context, copied, Toast.LENGTH_SHORT).show()
                },
                onDismiss = { pendingLink = null },
            )
        }
    }
}

@Composable
private fun LinkActionOverlay(
    onOpen: () -> Unit,
    onCopy: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OverlayChoice(Icons.AutoMirrored.Filled.OpenInNew, stringResource(R.string.link_tap_open), onOpen)
            OverlayChoice(Icons.Filled.ContentCopy, stringResource(R.string.link_tap_copy), onCopy)
        }
    }
}

@Composable
private fun OverlayChoice(icon: ImageVector, label: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp,
        modifier = Modifier.size(width = 148.dp, height = 168.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onClick)
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(42.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = label,
                modifier = Modifier.padding(top = 12.dp),
                style = MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun MessageBody(body: String, color: Color, onLink: (String) -> Unit) {
    val currentLink = rememberUpdatedState(onLink)
    val annotated = remember(body, color) {
        val links = textLinks(body)
        buildAnnotatedString {
            if (links.isEmpty()) {
                append(body)
                return@buildAnnotatedString
            }
            val linkStyle = TextLinkStyles(
                style = SpanStyle(color = color, textDecoration = TextDecoration.Underline),
            )
            var cursor = 0
            for (link in links) {
                val url = link.url
                append(body.substring(cursor, link.start))
                pushLink(
                    LinkAnnotation.Url(
                        url = url,
                        styles = linkStyle,
                        linkInteractionListener = { currentLink.value(url) },
                    ),
                )
                append(body.substring(link.start, link.endExclusive))
                pop()
                cursor = link.endExclusive
            }
            if (cursor < body.length) append(body.substring(cursor))
        }
    }
    Text(
        text = annotated,
        style = MaterialTheme.typography.bodyLarge,
        color = color,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

private fun openLink(context: android.content.Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url))
    runCatching { context.startActivity(intent) }
}

private fun copyLink(context: android.content.Context, url: String) {
    val clip = ClipData.newPlainText("link", url)
    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
}

@Composable
private fun statusLine(message: MessageEntity, yesterday: String): String {
    val time = formatMessageTime(message.sentAt, yesterday)
    return when {
        message.outgoing && message.status == MessageStatus.SENDING ->
            stringResource(R.string.sending)
        !message.outgoing && message.status == MessageStatus.SENDING ->
            stringResource(R.string.downloading)
        message.outgoing && message.status == MessageStatus.SCHEDULED ->
            stringResource(
                R.string.scheduled_for,
                formatMessageTime(message.sendAt, yesterday),
            )
        message.outgoing && message.status == MessageStatus.FAILED ->
            stringResource(R.string.not_sent)
        !message.outgoing && message.status == MessageStatus.FAILED ->
            stringResource(R.string.mms_download_failed)
        else -> time
    }
}
