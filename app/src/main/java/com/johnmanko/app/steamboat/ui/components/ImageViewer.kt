package com.johnmanko.app.steamboat.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.johnmanko.app.steamboat.R
import com.johnmanko.app.steamboat.data.media.PhoneGallery
import com.johnmanko.app.steamboat.domain.PendingAttachment
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Full-screen photo used for a single image and for one picture opened from a collage. */
@Composable
fun ImageViewerDialog(image: PendingAttachment, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false,
        ),
    ) {
        ImageViewer(image = image, onDismiss = onDismiss)
    }
}

@Composable
private fun ImageViewer(image: PendingAttachment, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val saved = stringResource(R.string.images_saved)
    val failed = stringResource(R.string.images_not_saved)
    val copied = stringResource(R.string.copied)
    val copyFailed = stringResource(R.string.copy_message_failed)
    var bitmap by remember(image.path) { mutableStateOf<Bitmap?>(null) }
    val zoom = remember(image.path) { ZoomState() }
    var viewSize by remember { mutableStateOf(IntSize.Zero) }
    LaunchedEffect(image.path) {
        bitmap = withContext(Dispatchers.IO) { decodeForZoom(image.path) }
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onSizeChanged { viewSize = it },
    ) {
        bitmap?.let { frame ->
            ZoomablePhoto(
                bitmap = frame,
                zoom = zoom,
                gestures = true,
                modifier = Modifier.fillMaxSize(),
            )
        }
        FrostedBar(bitmap = bitmap, zoom = zoom, viewSize = viewSize) {
            IconButton(onClick = onDismiss) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = stringResource(R.string.close_media),
                    tint = Color.White,
                )
            }
            Box(Modifier.weight(1f))
            TextButton(
                onClick = {
                    val ok = copyPreview(context, image)
                    Toast.makeText(context, if (ok) copied else copyFailed, Toast.LENGTH_SHORT).show()
                },
            ) {
                Text(stringResource(R.string.copy), color = Color.White)
            }
            TextButton(
                onClick = {
                    scope.launch {
                        val count = withContext(Dispatchers.IO) {
                            PhoneGallery.save(context, listOf(image))
                        }
                        Toast.makeText(context, if (count > 0) saved else failed, Toast.LENGTH_SHORT).show()
                    }
                },
            ) {
                Text(stringResource(R.string.save_image), color = Color.White)
            }
        }
    }
}

@Composable
private fun FrostedBar(
    bitmap: Bitmap?,
    zoom: ZoomState,
    viewSize: IntSize,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    val density = LocalDensity.current
    Box(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        Box(
            Modifier
                .matchParentSize()
                .clipToBounds()
                .then(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && bitmap != null) {
                        Modifier.blur(20.dp, BlurredEdgeTreatment.Rectangle)
                    } else {
                        Modifier
                    },
                ),
        ) {
            if (bitmap != null && viewSize != IntSize.Zero) {
                ZoomablePhoto(
                    bitmap = bitmap,
                    zoom = zoom,
                    gestures = false,
                    modifier = with(density) {
                        Modifier.requiredSize(viewSize.width.toDp(), viewSize.height.toDp())
                    },
                )
            }
            Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.45f)))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

@Composable
private fun ZoomablePhoto(
    bitmap: Bitmap,
    zoom: ZoomState,
    gestures: Boolean,
    modifier: Modifier = Modifier,
) {
    var box by remember { mutableStateOf(IntSize.Zero) }
    Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = stringResource(R.string.photo),
        contentScale = ContentScale.Fit,
        modifier = modifier
            .onSizeChanged { box = it }
            .then(
                if (gestures) {
                    Modifier.pointerInput(box, bitmap.width, bitmap.height) {
                        if (box == IntSize.Zero) return@pointerInput
                        detectTransformGestures { centroid, pan, gestureZoom, _ ->
                            val old = zoom.scale
                            val next = (old * gestureZoom).coerceIn(1f, 4f)
                            val fitted = fittedSize(box, bitmap.width, bitmap.height)
                            val nextOffset = if (next <= 1f) {
                                Offset.Zero
                            } else {
                                val focus = centroid - Offset(box.width / 2f, box.height / 2f)
                                (zoom.offset + focus) * (next / old) - focus + pan
                            }
                            zoom.scale = next
                            zoom.offset = clampOffset(nextOffset, fitted, next)
                        }
                    }
                } else {
                    Modifier
                },
            )
            .graphicsLayer {
                scaleX = zoom.scale
                scaleY = zoom.scale
                translationX = zoom.offset.x
                translationY = zoom.offset.y
            },
    )
}

private class ZoomState {
    var scale by mutableFloatStateOf(1f)
    var offset by mutableStateOf(Offset.Zero)
}

private fun fittedSize(box: IntSize, imageWidth: Int, imageHeight: Int): Size {
    if (box.width == 0 || box.height == 0 || imageWidth == 0 || imageHeight == 0) {
        return Size.Zero
    }
    val boxRatio = box.width.toFloat() / box.height
    val imageRatio = imageWidth.toFloat() / imageHeight
    return if (imageRatio > boxRatio) {
        Size(box.width.toFloat(), box.width / imageRatio)
    } else {
        Size(box.height * imageRatio, box.height.toFloat())
    }
}

private fun clampOffset(offset: Offset, fitted: Size, scale: Float): Offset {
    val maxX = fitted.width * (scale - 1f) / 2f
    val maxY = fitted.height * (scale - 1f) / 2f
    return Offset(offset.x.coerceIn(-maxX, maxX), offset.y.coerceIn(-maxY, maxY))
}

private fun copyPreview(context: Context, image: PendingAttachment): Boolean {
    val file = File(image.path)
    if (!file.isFile) return false
    val uri = runCatching {
        FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    }.getOrNull() ?: return false
    val clip = ClipData.newUri(context.contentResolver, "image", uri)
    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
    return true
}

private fun decodeForZoom(path: String): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val pixels = bounds.outWidth.toLong() * bounds.outHeight
    val maxPixels = 2048L * 2048L
    var sample = 1
    while (pixels / (sample.toLong() * sample) > maxPixels) sample *= 2
    return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
}
