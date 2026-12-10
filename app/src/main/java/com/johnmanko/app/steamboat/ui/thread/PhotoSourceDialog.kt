package com.johnmanko.app.steamboat.ui.thread

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.johnmanko.app.steamboat.R

@Composable
internal fun PhotoSourceDialog(
    onGallery: () -> Unit,
    onCamera: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(12.dp)
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Column(
                    modifier = Modifier.padding(start = 20.dp, top = 8.dp, end = 8.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.photo_source_title),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = onDismiss) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = stringResource(R.string.cancel),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SourceTile(
                            label = stringResource(R.string.photo_source_gallery),
                            onClick = onGallery,
                            modifier = Modifier.weight(1f),
                            art = { GalleryArt() },
                        )
                        SourceTile(
                            label = stringResource(R.string.photo_source_camera),
                            onClick = onCamera,
                            modifier = Modifier.weight(1f),
                            art = { CameraArt() },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SourceTile(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    art: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(108.dp),
            contentAlignment = Alignment.Center,
        ) {
            art()
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun GalleryArt() {
    Box(Modifier.size(128.dp, 96.dp), contentAlignment = Alignment.Center) {
        PhotoFrame(
            modifier = Modifier
                .offset(x = (-22).dp, y = 8.dp)
                .rotate(-12f),
            sky = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.85f),
            hill = MaterialTheme.colorScheme.tertiary,
        )
        PhotoFrame(
            modifier = Modifier
                .offset(x = 22.dp, y = (-6).dp)
                .rotate(10f),
            sky = MaterialTheme.colorScheme.secondary.copy(alpha = 0.9f),
            hill = MaterialTheme.colorScheme.secondary,
        )
        PhotoFrame(
            modifier = Modifier.offset(y = 2.dp),
            sky = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
            hill = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun PhotoFrame(modifier: Modifier, sky: androidx.compose.ui.graphics.Color, hill: androidx.compose.ui.graphics.Color) {
    val sun = MaterialTheme.colorScheme.surfaceBright
    Canvas(
        modifier
            .size(width = 64.dp, height = 50.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceBright),
    ) {
        drawRect(sky)
        drawCircle(sun, radius = size.minDimension * 0.12f, center = Offset(size.width * 0.74f, size.height * 0.28f))
        val ground = Path().apply {
            moveTo(0f, size.height * 0.62f)
            quadraticTo(size.width * 0.35f, size.height * 0.38f, size.width * 0.55f, size.height * 0.66f)
            quadraticTo(size.width * 0.78f, size.height * 0.9f, size.width, size.height * 0.58f)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(ground, hill)
    }
}

@Composable
private fun CameraArt() {
    val body = MaterialTheme.colorScheme.onSurface
    val lens = MaterialTheme.colorScheme.primary
    val glass = MaterialTheme.colorScheme.surface
    val flash = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
    Box(Modifier.size(120.dp, 96.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .offset(y = 8.dp)
                .size(width = 40.dp, height = 16.dp)
                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                .background(body),
        )
        Box(
            Modifier
                .size(width = 104.dp, height = 72.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(body),
        )
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-22).dp, y = 22.dp)
                .size(10.dp)
                .clip(CircleShape)
                .background(flash),
        )
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(lens),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(glass),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(lens.copy(alpha = 0.7f)),
                )
            }
        }
    }
}
