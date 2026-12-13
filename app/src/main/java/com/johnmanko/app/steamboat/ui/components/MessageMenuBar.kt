package com.johnmanko.app.steamboat.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.StickyNote2
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.johnmanko.app.steamboat.R
import com.johnmanko.app.steamboat.data.db.MessageEntity
import com.johnmanko.app.steamboat.data.prefs.MenuBarSize
import com.johnmanko.app.steamboat.domain.MessageStatus
import com.johnmanko.app.steamboat.domain.SmsReactions

data class MenuBarMetrics(
    val icon: Dp,
    val button: Dp,
    val emojiScale: Float,
    val corner: Dp,
)

fun MenuBarSize.metrics(): MenuBarMetrics = when (this) {
    MenuBarSize.SMALL -> MenuBarMetrics(18.dp, 32.dp, 1f, 24.dp)
    MenuBarSize.MEDIUM -> MenuBarMetrics(27.dp, 48.dp, 1.5f, 28.dp)
    MenuBarSize.LARGE -> MenuBarMetrics(36.dp, 64.dp, 2f, 36.dp)
}

/** Vertical space the bar occupies, including its inner padding. */
fun MenuBarSize.barHeight(): Dp = metrics().button + MenuBarVerticalPadding * 2

private val MenuBarVerticalPadding = 4.dp

@Composable
fun MessageMenuBar(
    message: MessageEntity,
    selectedEmoji: String?,
    onReact: (String) -> Unit,
    onForward: () -> Unit,
    onPin: () -> Unit,
    onNote: () -> Unit,
    onCopy: () -> Unit,
    onRetry: () -> Unit,
    onCancelScheduled: () -> Unit = {},
    onReschedule: () -> Unit = {},
    onSendScheduledNow: () -> Unit = {},
    onMoreEmojis: () -> Unit,
    modifier: Modifier = Modifier,
    size: MenuBarSize = MenuBarSize.SMALL,
    interactive: Boolean = true,
) {
    val metrics = size.metrics()
    val parts = message.mediaParts()
    val images = parts.filter { !it.isVideo && !it.isAudio && !it.isCard }
    val canCopy = message.body.isNotBlank() || images.isNotEmpty() || parts.any { it.isCard }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(metrics.corner),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp, vertical = MenuBarVerticalPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val emojiStyle = MaterialTheme.typography.titleMedium.copy(
                fontSize = MaterialTheme.typography.titleMedium.fontSize * metrics.emojiScale,
            )
            val scheduled = message.status == MessageStatus.SCHEDULED
            val canReact = !scheduled && (
                message.body.isNotBlank() ||
                    SmsReactions.mediaNoun(message.body, message.mediaParts()) != null
                )
            if (canReact) {
                reactionChoices.forEach { (emoji, label) ->
                    val description = stringResource(label)
                    Box(
                        modifier = Modifier
                            .size(metrics.button)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (selectedEmoji == emoji) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                } else {
                                    Color.Transparent
                                },
                            )
                            .semantics { contentDescription = description }
                            .menuClick(interactive) { onReact(emoji) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text = emoji, style = emojiStyle)
                    }
                }
                val more = stringResource(R.string.reaction_more)
                Box(
                    modifier = Modifier
                        .size(metrics.button)
                        .clip(RoundedCornerShape(50))
                        .semantics { contentDescription = more }
                        .menuClick(interactive, onMoreEmojis),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = "+", style = emojiStyle)
                }
                Box(
                    Modifier
                        .padding(horizontal = 4.dp)
                        .width(1.dp)
                        .height(metrics.icon)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)),
                )
            }
            if (scheduled) {
                MenuIcon(
                    Icons.Filled.EditCalendar,
                    stringResource(R.string.schedule_edit),
                    metrics,
                    interactive,
                    onReschedule,
                )
                MenuIcon(
                    Icons.AutoMirrored.Filled.Send,
                    stringResource(R.string.send_scheduled),
                    metrics,
                    interactive,
                    onSendScheduledNow,
                )
                MenuIcon(
                    Icons.Filled.Delete,
                    stringResource(R.string.delete_scheduled),
                    metrics,
                    interactive,
                    onCancelScheduled,
                )
                Box(
                    Modifier
                        .padding(horizontal = 4.dp)
                        .width(1.dp)
                        .height(metrics.icon)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)),
                )
            }
            if (message.status == MessageStatus.FAILED) {
                MenuIcon(Icons.Filled.Refresh, stringResource(R.string.retry), metrics, interactive, onRetry)
            }
            MenuIcon(Icons.AutoMirrored.Filled.Forward, stringResource(R.string.forward), metrics, interactive, onForward)
            if (!scheduled) {
                MenuIcon(
                    Icons.Filled.PushPin,
                    stringResource(if (message.isPinned()) R.string.unpin else R.string.pin),
                    metrics,
                    interactive,
                    onPin,
                )
                MenuIcon(
                    Icons.AutoMirrored.Filled.StickyNote2,
                    stringResource(if (message.hasPinNote()) R.string.pin_note else R.string.add_note),
                    metrics,
                    interactive,
                    onNote,
                )
            }
            if (canCopy) {
                MenuIcon(Icons.Filled.ContentCopy, stringResource(R.string.copy_message), metrics, interactive, onCopy)
            }
        }
    }
}

private fun Modifier.menuClick(enabled: Boolean, onClick: () -> Unit): Modifier =
    if (enabled) clickable(onClick = onClick) else this

@Composable
private fun MenuIcon(
    icon: ImageVector,
    label: String,
    metrics: MenuBarMetrics,
    interactive: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(metrics.button)
            .clip(RoundedCornerShape(50))
            .semantics { contentDescription = label }
            .menuClick(interactive, onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(metrics.icon))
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
