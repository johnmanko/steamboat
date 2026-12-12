package com.johnmanko.app.steamboat.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.johnmanko.app.steamboat.ui.format.initials
import com.johnmanko.app.steamboat.ui.theme.LocalPastel
import com.johnmanko.app.steamboat.ui.theme.onContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PastelAvatar(
    title: String,
    key: String,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    photoUri: String? = null,
    phone: String = "",
    markStyle: TextStyle? = null,
    glyph: ImageVector? = null,
) {
    val palette = LocalPastel.current.avatars
    val color = palette[(key.hashCode().toUInt() % palette.size.toUInt()).toInt()]
    val context = LocalContext.current
    val photo = produceState<ImageBitmap?>(initialValue = null, photoUri) {
        val uri = photoUri?.takeIf { it.isNotBlank() }
        value = if (uri == null) {
            null
        } else {
            withContext(Dispatchers.IO) { loadContactPhoto(context, uri) }
        }
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color),
        contentAlignment = Alignment.Center,
    ) {
        val bitmap = photo.value
        when {
            bitmap != null -> Image(
                bitmap = bitmap,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            glyph != null -> Icon(
                imageVector = glyph,
                contentDescription = title,
                modifier = Modifier.size(size * 0.62f),
                tint = color.onContent(),
            )
            else -> Text(
                text = initials(title, phone),
                style = markStyle ?: MaterialTheme.typography.titleMedium,
                color = color.onContent(),
            )
        }
    }
}

private fun loadContactPhoto(context: android.content.Context, uri: String): ImageBitmap? = runCatching {
    context.contentResolver.openInputStream(Uri.parse(uri))?.use { stream ->
        val bytes = stream.readBytes()
        if (bytes.isEmpty()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        val edge = maxOf(bounds.outWidth, bounds.outHeight)
        while (edge / sample > 256) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.asImageBitmap()
    }
}.getOrNull()
