package com.johnmanko.app.steamboat.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.johnmanko.app.steamboat.data.prefs.WatermarkFit
import com.johnmanko.app.steamboat.data.themes.ResolvedWatermark
import com.johnmanko.app.steamboat.ui.settings.loadSvgGraphic
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun WatermarkLayer(
    picture: ResolvedWatermark,
    fit: WatermarkFit,
    alpha: Float,
    modifier: Modifier = Modifier,
    color: Color,
    contain: Boolean = false,
) {
    val context = LocalContext.current
    val asset = (picture as? ResolvedWatermark.Asset)?.asset
    val graphic = remember(asset) {
        if (asset != null && asset.endsWith(".svg", ignoreCase = true)) {
            runCatching { loadSvgGraphic(context, asset) }.getOrNull()
        } else {
            null
        }
    }
    var image by remember(picture) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(picture) {
        image = withContext(Dispatchers.IO) {
            when (picture) {
                ResolvedWatermark.None -> null
                is ResolvedWatermark.File -> decodeWatermarkFile(picture.path)
                is ResolvedWatermark.Asset -> {
                    if (picture.asset.endsWith(".svg", ignoreCase = true)) {
                        null
                    } else {
                        decodeWatermarkAsset(context, picture.asset)
                    }
                }
            }
        }
    }
    Canvas(modifier) {
        val bitmap = image
        val drawn = graphic
        when {
            bitmap != null -> drawFittedImage(bitmap, fit, alpha, contain)
            drawn != null -> drawFittedGraphic(drawn, fit, color.copy(alpha = alpha), contain)
        }
    }
}

private fun DrawScope.drawFittedImage(
    image: ImageBitmap,
    fit: WatermarkFit,
    alpha: Float,
    contain: Boolean,
) {
    val frame = fitted(image.width.toFloat(), image.height.toFloat(), size, fit, contain)
    drawImage(
        image = image,
        dstOffset = IntOffset(frame.left.roundToInt(), frame.top.roundToInt()),
        dstSize = IntSize(
            frame.width.roundToInt().coerceAtLeast(1),
            frame.height.roundToInt().coerceAtLeast(1),
        ),
        alpha = alpha,
    )
}

private fun DrawScope.drawFittedGraphic(
    graphic: com.johnmanko.app.steamboat.ui.settings.AboutGraphic,
    fit: WatermarkFit,
    color: Color,
    contain: Boolean,
) {
    val frame = fitted(graphic.width, graphic.height, size, fit, contain)
    val scaleX = frame.width / graphic.width
    val scaleY = frame.height / graphic.height
    translate(frame.left, frame.top) {
        scale(scaleX, scaleY, pivot = Offset.Zero) {
            drawPath(graphic.path, color)
        }
    }
}

private data class Frame(val left: Float, val top: Float, val width: Float, val height: Float)

private fun fitted(
    srcWidth: Float,
    srcHeight: Float,
    dst: Size,
    fit: WatermarkFit,
    contain: Boolean,
): Frame {
    if (srcWidth <= 0f || srcHeight <= 0f) return Frame(0f, 0f, dst.width, dst.height)
    val (width, height) = when {
        contain -> {
            val scale = min(dst.width / srcWidth, dst.height / srcHeight)
            srcWidth * scale to srcHeight * scale
        }
        fit == WatermarkFit.NONE -> srcWidth to srcHeight
        fit == WatermarkFit.FIT_WIDTH -> {
            val scale = dst.width / srcWidth
            dst.width to srcHeight * scale
        }
        fit == WatermarkFit.FIT_HEIGHT -> {
            val scale = dst.height / srcHeight
            srcWidth * scale to dst.height
        }
        else -> dst.width to dst.height
    }
    return Frame(
        left = (dst.width - width) / 2f,
        top = (dst.height - height) / 2f,
        width = width,
        height = height,
    )
}

private fun decodeWatermarkAsset(context: android.content.Context, asset: String): ImageBitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.assets.open(asset).use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val options = BitmapFactory.Options().apply { inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight) }
    return context.assets.open(asset).use { BitmapFactory.decodeStream(it, null, options) }?.asImageBitmap()
}

private fun decodeWatermarkFile(path: String): ImageBitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val options = BitmapFactory.Options().apply { inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight) }
    return BitmapFactory.decodeFile(path, options)?.asImageBitmap()
}

private fun sampleSize(width: Int, height: Int): Int {
    var sample = 1
    while (width / sample > MAX_EDGE || height / sample > MAX_EDGE) sample *= 2
    return sample
}

private const val MAX_EDGE = 4096
