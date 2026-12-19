package com.johnmanko.app.steamboat.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.johnmanko.app.steamboat.R
import com.johnmanko.app.steamboat.data.db.LinkPreviewEntity
import com.johnmanko.app.steamboat.data.links.LinkPreviewStore
import com.johnmanko.app.steamboat.data.links.isSilentPreview
import com.johnmanko.app.steamboat.data.links.isYouTubeVideo
import com.johnmanko.app.steamboat.data.links.toSocialPreview
import com.johnmanko.app.steamboat.data.prefs.LinkPreviewMode
import com.johnmanko.app.steamboat.ui.format.SocialPreview
import java.net.HttpURLConnection
import java.net.URI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun LinkPreviewSlot(
    messageId: Long,
    url: String,
    mode: LinkPreviewMode,
    saved: LinkPreviewEntity?,
    store: LinkPreviewStore,
    showHost: Boolean,
    onOpen: () -> Unit,
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val card = saved?.toSocialPreview()
    val silent = remember(url) { isSilentPreview(url) }
    val youtube = remember(url) { isYouTubeVideo(url) }
    val retryYouTube = saved != null && youtube
    if (card != null) {
        SocialPreviewCard(card, onOpen, onLongClick, modifier)
        return
    }
    if ((saved != null && !retryYouTube) || (!silent && mode == LinkPreviewMode.NEVER)) return
    var requested by remember(messageId, url) { mutableStateOf(false) }
    val fetch = silent || retryYouTube || mode == LinkPreviewMode.ALWAYS || requested
    LaunchedEffect(messageId, url, fetch) {
        if (fetch) store.ensure(messageId, url)
    }
    if (!fetch) {
        val host = remember(url) { previewHost(url) }
        PreviewToast(
            text = if (showHost) {
                stringResource(R.string.link_preview_show_host, host)
            } else {
                stringResource(R.string.link_preview_show)
            },
            onClick = { requested = true },
            modifier = modifier,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PreviewToast(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    maxLines: Int = Int.MAX_VALUE,
    onLongClick: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small
    Row(
        modifier = modifier
            .shadow(2.dp, shape)
            .clip(shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .background(scheme.primaryContainer)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier
                    .padding(end = 8.dp)
                    .size(16.dp),
                tint = scheme.onPrimaryContainer,
            )
        }
        Text(
            text = text,
            color = scheme.onPrimaryContainer,
            style = MaterialTheme.typography.bodySmall,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun previewHost(url: String): String =
    runCatching { URI(url).host }.getOrNull()?.removePrefix("www.").orEmpty().ifEmpty { url }

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SocialPreviewCard(
    preview: SocialPreview,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .background(Color.Black.copy(alpha = 0.08f)),
    ) {
        preview.imageUrl?.let { imageUrl ->
            val bitmap by produceState<ImageBitmap?>(null, imageUrl) {
                value = withContext(Dispatchers.IO) { loadPreviewImage(imageUrl) }
            }
            bitmap?.let { image ->
                Image(
                    bitmap = image,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                )
            }
        }
        Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            if (preview.title.isNotBlank()) {
                Text(
                    text = preview.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (preview.description.isNotBlank()) {
                Text(
                    text = preview.description,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun loadPreviewImage(url: String): ImageBitmap? = runCatching {
    val scheme = URI(url).scheme?.lowercase()
    if (scheme != "http" && scheme != "https") return null
    val connection = (URI(url).toURL().openConnection() as HttpURLConnection).apply {
        instanceFollowRedirects = true
        connectTimeout = 6_000
        readTimeout = 6_000
        setRequestProperty("User-Agent", "Steamboat")
    }
    connection.inputStream.use { stream ->
        BitmapFactory.decodeStream(stream)?.asImageBitmap()
    }
}.getOrNull()
