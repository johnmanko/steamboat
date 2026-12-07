package com.johnmanko.app.steamboat.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.johnmanko.app.steamboat.data.links.LinkPreviewClient
import com.johnmanko.app.steamboat.data.prefs.LinkPreviewMode
import com.johnmanko.app.steamboat.ui.format.SocialPreview
import java.net.HttpURLConnection
import java.net.URI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun LinkPreviewSlot(
    url: String,
    mode: LinkPreviewMode,
    client: LinkPreviewClient,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    if (mode == LinkPreviewMode.NEVER) return
    var preview by remember(url) { mutableStateOf(client.peek(url)) }
    var requested by remember(url, mode) { mutableStateOf(mode == LinkPreviewMode.ALWAYS || preview != null) }
    LaunchedEffect(url, requested) {
        if (requested) preview = client.load(url)
    }
    if (!requested) {
        TextButton(onClick = { requested = true }, modifier = modifier) {
            Text(stringResource(R.string.link_preview_show), color = tint)
        }
        return
    }
    val card = preview ?: return
    SocialPreviewCard(card, modifier)
}

@Composable
private fun SocialPreviewCard(preview: SocialPreview, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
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
