package com.johnmanko.app.steamboat.ui.components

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.StickyNote2
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.johnmanko.app.steamboat.R
import com.johnmanko.app.steamboat.data.db.MessageEntity
import com.johnmanko.app.steamboat.data.links.LinkPreviewClient
import com.johnmanko.app.steamboat.data.prefs.LinkPreviewMode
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
    senderName: String? = null,
    highlighted: Boolean = false,
    linkPreviewMode: LinkPreviewMode = LinkPreviewMode.NEVER,
    linkPreviews: LinkPreviewClient? = null,
    onOpenNote: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val pastel = LocalPastel.current
    val yesterday = stringResource(R.string.yesterday)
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
        var chooser by remember(message.id) { mutableStateOf(false) }
        var mediaRequest by remember(message.id) { mutableIntStateOf(0) }
        val media = message.mediaParts()
        val noted = message.hasPinNote()
        val visual = media.any { !it.isAudio }
        val onBubbleTap = {
            when {
                noted && visual -> chooser = true
                noted -> onOpenNote()
                else -> onActions()
            }
        }
        val onMediaTap: (() -> Unit)? = if (noted && visual) {
            { chooser = true }
        } else {
            null
        }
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
                        onClick = onBubbleTap,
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
                val images = media.filter { !it.isVideo && !it.isAudio }
                val videos = media.filter { it.isVideo }
                media.filter { it.isAudio }.forEach { part ->
                    MessageMedia(
                        path = part.path,
                        mime = part.mime,
                        tint = ink,
                        onLongClick = onActions,
                        onAudioExpanded = { open -> audioWide = open },
                    )
                }
                videos.forEachIndexed { index, part ->
                    MessageMedia(
                        path = part.path,
                        mime = part.mime,
                        tint = ink,
                        onLongClick = onActions,
                        onTap = onMediaTap,
                        openRequest = if (index == 0) mediaRequest else 0,
                    )
                }
                if (images.size >= 2) {
                    ImageCollage(
                        images,
                        onLongClick = onActions,
                        onTap = onMediaTap,
                        openRequest = if (videos.isEmpty()) mediaRequest else 0,
                    )
                } else {
                    images.forEachIndexed { index, part ->
                        MessageMedia(
                            path = part.path,
                            mime = part.mime,
                            onLongClick = onActions,
                            onTap = onMediaTap,
                            openRequest = if (videos.isEmpty() && index == 0) mediaRequest else 0,
                        )
                    }
                }
                if (message.body.isNotBlank()) {
                    MessageBody(message.body, ink)
                    val previewUrl = textLinks(message.body).firstOrNull()?.url
                    if (previewUrl != null && linkPreviews != null) {
                        LinkPreviewSlot(
                            url = previewUrl,
                            mode = linkPreviewMode,
                            client = linkPreviews,
                            tint = ink,
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (mark != null) {
                        Icon(
                            imageVector = Icons.Filled.PushPin,
                            contentDescription = stringResource(R.string.pinned),
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .size(14.dp),
                            tint = mark,
                        )
                        if (noted) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.StickyNote2,
                                contentDescription = stringResource(R.string.pin_note),
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .size(14.dp),
                                tint = mark,
                            )
                        }
                    }
                    Text(
                        text = statusLine(message, yesterday),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (pinned) ink else ink.copy(alpha = 0.72f),
                    )
                }
            }
        }
        if (chooser) {
            MediaOrNoteOverlay(
                onMedia = {
                    chooser = false
                    mediaRequest += 1
                },
                onNote = {
                    chooser = false
                    onOpenNote()
                },
                onDismiss = { chooser = false },
            )
        }
    }
}

@Composable
private fun MediaOrNoteOverlay(
    onMedia: () -> Unit,
    onNote: () -> Unit,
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
            OverlayChoice(Icons.Filled.Image, stringResource(R.string.view_media), onMedia)
            OverlayChoice(Icons.AutoMirrored.Filled.StickyNote2, stringResource(R.string.view_note), onNote)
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
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
private fun MessageBody(body: String, color: Color) {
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
                append(body.substring(cursor, link.start))
                pushLink(LinkAnnotation.Url(url = link.url, styles = linkStyle))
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

@Composable
private fun statusLine(message: MessageEntity, yesterday: String): String {
    val time = formatMessageTime(message.sentAt, yesterday)
    return when {
        message.outgoing && message.status == MessageStatus.SENDING ->
            stringResource(R.string.sending)
        !message.outgoing && message.status == MessageStatus.SENDING ->
            stringResource(R.string.downloading)
        message.outgoing && message.status == MessageStatus.FAILED ->
            stringResource(R.string.not_sent)
        !message.outgoing && message.status == MessageStatus.FAILED ->
            stringResource(R.string.mms_download_failed)
        else -> time
    }
}
