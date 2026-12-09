package com.johnmanko.app.steamboat.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext

internal class AboutGraphic(
    val width: Float,
    val height: Float,
    val path: Path,
)

/** Full-width header in the About text color, fading toward transparent. */
@Composable
fun AboutHeader(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val ink = MaterialTheme.colorScheme.onBackground
    val graphic = remember { loadAboutGraphic(context) }
    Canvas(
        modifier
            .fillMaxWidth()
            .aspectRatio(graphic.width / graphic.height),
    ) {
        val drawPath = Path().apply {
            addPath(graphic.path)
            transform(
                Matrix().apply {
                    scale(size.width / graphic.width, size.height / graphic.height)
                },
            )
        }
        drawPath(
            drawPath,
            brush = Brush.linearGradient(
                listOf(ink, ink.copy(alpha = 0.72f), ink.copy(alpha = 0.38f)),
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            ),
        )
    }
}

internal fun loadAboutGraphic(context: android.content.Context): AboutGraphic =
    loadSvgGraphic(context, "about_header.svg")

internal fun loadSvgGraphic(context: android.content.Context, asset: String): AboutGraphic =
    context.assets.open(asset).bufferedReader().use { it.readText() }.let(::parseAboutSvg)

private fun parseAboutSvg(svg: String): AboutGraphic {
    val box = Regex("""viewBox="[\d.]+ [\d.]+ ([\d.]+) ([\d.]+)"""").find(svg)
        ?: error("about_header.svg has no viewBox")
    val data = Regex("""\bd="([^"]*)"""").find(svg)?.groupValues?.get(1)
        ?: error("about_header.svg has no path")
    return AboutGraphic(
        width = box.groupValues[1].toFloat(),
        height = box.groupValues[2].toFloat(),
        path = PathParser().parsePathString(data).toPath(),
    )
}
