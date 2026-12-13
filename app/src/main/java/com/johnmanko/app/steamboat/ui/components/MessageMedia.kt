package com.johnmanko.app.steamboat.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.widget.Toast
import android.widget.VideoView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.johnmanko.app.steamboat.R
import com.johnmanko.app.steamboat.data.media.PhoneGallery
import com.johnmanko.app.steamboat.domain.PendingAttachment
import com.johnmanko.app.steamboat.domain.VCards
import java.io.File
import java.nio.ByteOrder
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MessageMedia(
    path: String,
    mime: String?,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    tint: Color = Color.Unspecified,
    onLongClick: (() -> Unit)? = null,
    onAudioExpanded: ((Boolean) -> Unit)? = null,
    onTap: (() -> Unit)? = null,
    openRequest: Int = 0,
    onSave: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
) {
    if (VCards.isCard(mime)) {
        ContactCard(
            path = path,
            compact = compact,
            onLongClick = onLongClick,
            onClick = onEdit,
            onSave = onSave,
            modifier = modifier,
        )
        return
    }
    if (mime?.startsWith("audio/") == true) {
        AudioClip(
            path = path,
            tint = if (tint == Color.Unspecified) MaterialTheme.colorScheme.onBackground else tint,
            expandable = onAudioExpanded != null,
            onExpanded = onAudioExpanded ?: {},
            onLongClick = onLongClick,
            modifier = modifier,
        )
        return
    }
    val video = mime?.startsWith("video/") == true
    var bitmap by remember(path) { mutableStateOf<Bitmap?>(null) }
    var open by remember(path) { mutableStateOf(false) }
    LaunchedEffect(openRequest) {
        if (openRequest > 0) open = true
    }
    LaunchedEffect(path, video) {
        bitmap = withContext(Dispatchers.IO) {
            if (video) videoFrame(path) else decodeSampled(path, 900)
        }
    }
    val frame = if (compact) Modifier.size(88.dp) else Modifier.fillMaxWidth().height(180.dp)
    Box(
        modifier = modifier
            .then(frame)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.18f))
            .then(
                if (onLongClick == null && onTap == null) {
                    Modifier.clickable { open = true }
                } else {
                    Modifier.pointerInput(onLongClick, onTap) {
                        detectTapGestures(
                            onTap = { if (onTap != null) onTap() else open = true },
                            onLongPress = { onLongClick?.invoke() },
                        )
                    }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        bitmap?.let { frame ->
            Image(
                bitmap = frame.asImageBitmap(),
                contentDescription = stringResource(if (video) R.string.video else R.string.photo),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (video) {
            Surface(shape = RoundedCornerShape(20.dp), color = Color.Black.copy(alpha = 0.45f)) {
                Icon(
                    Icons.Filled.PlayArrow,
                    contentDescription = stringResource(R.string.play_video),
                    tint = Color.White,
                    modifier = Modifier.size(36.dp),
                )
            }
        }
    }
    if (open) {
        if (video) {
            MediaViewer(
                path = path,
                mime = checkNotNull(mime),
                onDismiss = { open = false },
            )
        } else {
            ImageViewerDialog(
                image = PendingAttachment(path = path, mime = mime ?: "image/jpeg"),
                onDismiss = { open = false },
            )
        }
    }
}

@Composable
private fun AudioClip(
    path: String,
    tint: Color,
    expandable: Boolean,
    onExpanded: (Boolean) -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    var playing by remember(path) { mutableStateOf(false) }
    var prepared by remember(path) { mutableStateOf(false) }
    var progress by remember(path) { mutableStateOf(0f) }
    var peaks by remember(path) { mutableStateOf(FloatArray(0)) }
    val player = remember(path) { MediaPlayer() }
    DisposableEffect(path) {
        player.setOnCompletionListener {
            runCatching { player.seekTo(0) }
            progress = 0f
            playing = false
        }
        onDispose { runCatching { player.release() } }
    }
    LaunchedEffect(playing) { onExpanded(playing) }
    LaunchedEffect(playing) {
        while (playing && isActive) {
            val length = runCatching { player.duration }.getOrDefault(0)
            val position = runCatching { player.currentPosition }.getOrDefault(0)
            progress = if (length > 0) position.toFloat() / length else 0f
            delay(32)
        }
    }
    LaunchedEffect(path, playing) {
        if (playing && expandable && peaks.isEmpty()) {
            peaks = withContext(Dispatchers.IO) { audioPeaks(path) }
        }
    }
    val play = {
        runCatching {
            if (!prepared) {
                player.setDataSource(path)
                player.prepare()
                prepared = true
            }
            player.start()
            playing = true
        }
    }
    val stop = {
        runCatching {
            if (prepared) {
                if (player.isPlaying) player.pause()
                player.seekTo(0)
            }
        }
        progress = 0f
        playing = false
    }
    if (playing && expandable) {
        Column(modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Stop,
                    contentDescription = stringResource(R.string.stop_audio),
                    tint = tint,
                    modifier = Modifier
                        .size(28.dp)
                        .clickable(onClick = stop),
                )
                PlayLine(
                    progress = progress,
                    color = tint,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 10.dp)
                        .height(8.dp),
                )
            }
            Waveform(
                peaks = peaks,
                progress = progress,
                color = tint,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .height(56.dp),
            )
        }
    } else {
        Row(
            modifier = modifier
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black.copy(alpha = 0.18f))
                .then(
                    if (onLongClick == null) {
                        Modifier.clickable { if (playing) stop() else play() }
                    } else {
                        Modifier.pointerInput(onLongClick, playing, prepared) {
                            detectTapGestures(
                                onTap = { if (playing) stop() else play() },
                                onLongPress = { onLongClick() },
                            )
                        }
                    },
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = stringResource(if (playing) R.string.pause_audio else R.string.play_audio),
                tint = tint,
                modifier = Modifier.size(28.dp),
            )
            Text(
                text = stringResource(R.string.audio),
                style = MaterialTheme.typography.bodyMedium,
                color = tint,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}

@Composable
internal fun PlayLine(progress: Float, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val radius = size.height / 2f
        drawRoundRect(color.copy(alpha = 0.28f), cornerRadius = CornerRadius(radius, radius))
        val played = (size.width * progress.coerceIn(0f, 1f)).coerceAtLeast(radius * 2)
        drawRoundRect(
            color = color,
            size = Size(played, size.height),
            cornerRadius = CornerRadius(radius, radius),
        )
    }
}

@Composable
internal fun Waveform(peaks: FloatArray, progress: Float, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val count = if (peaks.isEmpty()) 48 else peaks.size
        val gap = 3.dp.toPx()
        val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(1f)
        val playedUntil = progress.coerceIn(0f, 1f) * count
        val center = size.height / 2f
        repeat(count) { index ->
            val peak = if (peaks.isEmpty()) 0.2f else peaks[index]
            val barHeight = (peak.coerceIn(0.08f, 1f) * size.height).coerceAtLeast(3.dp.toPx())
            val left = index * (barWidth + gap)
            drawRoundRect(
                color = if (index < playedUntil) color else color.copy(alpha = 0.28f),
                topLeft = Offset(left, center - barHeight / 2f),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}

private fun audioPeaks(path: String, buckets: Int = 56): FloatArray =
    audioPeaks(buckets) { it.setDataSource(path) }

internal fun audioPeaks(context: Context, uri: Uri, buckets: Int = 56): FloatArray =
    audioPeaks(buckets) { it.setDataSource(context, uri, null) }

private fun audioPeaks(buckets: Int, open: (MediaExtractor) -> Unit): FloatArray {
    val quiet = FloatArray(buckets) { 0.2f }
    val extractor = MediaExtractor()
    var codec: MediaCodec? = null
    return try {
        open(extractor)
        val track = (0 until extractor.trackCount).firstOrNull { index ->
            extractor.getTrackFormat(index).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
        } ?: return quiet
        extractor.selectTrack(track)
        val format = extractor.getTrackFormat(track)
        val mime = format.getString(MediaFormat.KEY_MIME) ?: return quiet
        val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) format.getLong(MediaFormat.KEY_DURATION) else 0L
        codec = MediaCodec.createDecoderByType(mime)
        codec.configure(format, null, null, 0)
        codec.start()
        val peaks = FloatArray(buckets)
        val info = MediaCodec.BufferInfo()
        var inputDone = false
        var outputDone = false
        var stalled = 0
        var steps = 0
        while (!outputDone && stalled < 40 && steps++ < 800) {
            if (!inputDone) {
                val inIndex = codec.dequeueInputBuffer(10_000)
                if (inIndex >= 0) {
                    val buffer = codec.getInputBuffer(inIndex)
                    val sample = if (buffer == null) -1 else extractor.readSampleData(buffer, 0)
                    if (sample < 0) {
                        codec.queueInputBuffer(inIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        inputDone = true
                    } else {
                        codec.queueInputBuffer(inIndex, 0, sample, extractor.sampleTime, 0)
                        extractor.advance()
                    }
                }
            }
            when (val outIndex = codec.dequeueOutputBuffer(info, 10_000)) {
                MediaCodec.INFO_TRY_AGAIN_LATER -> if (inputDone) stalled += 1
                MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> Unit
                else -> if (outIndex >= 0) {
                    stalled = 0
                    val buffer = codec.getOutputBuffer(outIndex)
                    if (buffer != null && info.size > 1) {
                        buffer.position(info.offset)
                        buffer.limit(info.offset + info.size)
                        buffer.order(ByteOrder.LITTLE_ENDIAN)
                        var max = 0
                        while (buffer.remaining() >= 2) {
                            val sample = buffer.short.toInt()
                            val amplitude = if (sample == Short.MIN_VALUE.toInt()) 32768 else abs(sample)
                            if (amplitude > max) max = amplitude
                        }
                        val span = if (durationUs > 0L) durationUs else 1L
                        val bucket = ((info.presentationTimeUs.coerceAtLeast(0).toDouble() / span) * buckets)
                            .toInt()
                            .coerceIn(0, buckets - 1)
                        val level = max / 32768f
                        if (level > peaks[bucket]) peaks[bucket] = level
                    }
                    codec.releaseOutputBuffer(outIndex, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outputDone = true
                }
            }
        }
        val loudest = peaks.maxOrNull()?.takeIf { it > 0f } ?: return quiet
        FloatArray(buckets) { index -> (peaks[index] / loudest).coerceAtLeast(0.08f) }
    } catch (_: Exception) {
        quiet
    } finally {
        runCatching { codec?.stop() }
        runCatching { codec?.release() }
        extractor.release()
    }
}

@Composable
private fun MediaViewer(path: String, mime: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val saved = stringResource(R.string.video_saved)
    val failed = stringResource(R.string.video_not_saved)
    var playing by remember(path) { mutableStateOf(false) }
    var ended by remember(path) { mutableStateOf(false) }
    var scrubbing by remember(path) { mutableStateOf(false) }
    var position by remember(path) { mutableIntStateOf(0) }
    var duration by remember(path) { mutableIntStateOf(0) }
    var video by remember(path) { mutableStateOf<VideoView?>(null) }
    var engine by remember(path) { mutableStateOf<MediaPlayer?>(null) }
    val playingNow = rememberUpdatedState(playing)
    val endedNow = rememberUpdatedState(ended)
    val durationNow = rememberUpdatedState(duration)
    val videoNow = rememberUpdatedState(video)
    val engineNow = rememberUpdatedState(engine)
    val dismiss = {
        video?.stopPlayback()
        onDismiss()
    }
    LaunchedEffect(playing, scrubbing) {
        while (isActive && playing && !scrubbing) {
            val player = video
            if (player != null) {
                position = player.currentPosition
                val length = player.duration
                if (length > 0) duration = length
            }
            delay(32)
        }
    }
    Dialog(
        onDismissRequest = dismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { viewContext ->
                            VideoView(viewContext).apply {
                                setVideoURI(Uri.fromFile(File(path)))
                                setOnPreparedListener {
                                    engine = it
                                    duration = it.duration.coerceAtLeast(0)
                                    position = 0
                                    ended = false
                                    it.start()
                                    playing = true
                                }
                                setOnCompletionListener {
                                    if (scrubbing) return@setOnCompletionListener
                                    val length = it.duration
                                    if (length > 0) {
                                        duration = length
                                        position = length
                                    }
                                    playing = false
                                    ended = true
                                }
                                video = this
                            }
                        },
                        onRelease = {
                            engine = null
                            it.stopPlayback()
                            video = null
                        },
                    )
                    if (!playing && !scrubbing) {
                        Surface(
                            modifier = Modifier.align(Alignment.Center),
                            shape = RoundedCornerShape(28.dp),
                            color = Color.Black.copy(alpha = 0.45f),
                        ) {
                            Icon(
                                Icons.Filled.PlayArrow,
                                contentDescription = stringResource(R.string.play_video),
                                tint = Color.White,
                                modifier = Modifier.size(56.dp),
                            )
                        }
                    }
                    Box(
                        Modifier
                            .fillMaxSize()
                            .pointerInput(path) {
                                val slop = viewConfiguration.touchSlop
                                awaitEachGesture {
                                    val down = awaitFirstDown()
                                    val view = videoNow.value
                                    val wasPlaying = playingNow.value
                                    val origin = view?.currentPosition ?: 0
                                    val downAt = android.os.SystemClock.uptimeMillis()
                                    var landed = origin
                                    var dragged = false
                                    if (wasPlaying) {
                                        view?.pause()
                                        playing = false
                                        scrubbing = true
                                        position = origin
                                    }
                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == down.id }
                                            if (change == null) break
                                            if (change.changedToUpIgnoreConsumed()) {
                                                val quick = !dragged &&
                                                    android.os.SystemClock.uptimeMillis() - downAt < 250
                                                if (dragged || (wasPlaying && !quick)) {
                                                    engineNow.value?.let { mp ->
                                                        runCatching {
                                                            mp.seekTo(landed.toLong(), MediaPlayer.SEEK_CLOSEST)
                                                        }
                                                    }
                                                    view?.start()
                                                    ended = false
                                                    playing = true
                                                } else if (!wasPlaying) {
                                                    val player = videoNow.value ?: break
                                                    if (endedNow.value) {
                                                        player.seekTo(0)
                                                        position = 0
                                                    }
                                                    ended = false
                                                    player.start()
                                                    playing = true
                                                } else {
                                                    playing = false
                                                }
                                                break
                                            }
                                            val travel = change.position.x - down.position.x
                                            if (!dragged && abs(travel) > slop) {
                                                if (wasPlaying) view?.pause()
                                                scrubbing = true
                                                ended = false
                                                dragged = true
                                            }
                                            if (dragged) {
                                                change.consume()
                                                val span = durationNow.value
                                                val width = size.width.toFloat().coerceAtLeast(1f)
                                                if (span > 0) {
                                                    val next = (origin + (travel / width * span).toInt()).coerceIn(0, span)
                                                    landed = next
                                                    position = next
                                                    engineNow.value?.let { mp ->
                                                        runCatching {
                                                            mp.seekTo(next.toLong(), MediaPlayer.SEEK_CLOSEST)
                                                        }
                                                    } ?: view?.seekTo(next)
                                                }
                                            }
                                        }
                                    } finally {
                                        scrubbing = false
                                    }
                                }
                            },
                    )
                }
                PlayLine(
                    progress = if (duration > 0) position.toFloat() / duration else 0f,
                    color = Color.White,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                        .height(8.dp),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .background(Color.Black.copy(alpha = 0.45f)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = dismiss) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = stringResource(R.string.close_media),
                        tint = Color.White,
                    )
                }
                Box(Modifier.weight(1f))
                TextButton(
                    onClick = {
                        scope.launch {
                            val count = withContext(Dispatchers.IO) {
                                PhoneGallery.save(
                                    context,
                                    listOf(PendingAttachment(path = path, mime = mime)),
                                )
                            }
                            Toast.makeText(
                                context,
                                if (count > 0) saved else failed,
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    },
                ) {
                    Text(stringResource(R.string.save_image), color = Color.White)
                }
            }
        }
    }
}

private fun decodeSampled(path: String, maxEdge: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / sample > maxEdge || bounds.outHeight / sample > maxEdge) sample *= 2
    return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
}

private fun videoFrame(path: String): Bitmap? = runCatching {
    MediaMetadataRetriever().use { retriever ->
        retriever.setDataSource(path)
        retriever.getFrameAtTime(0)
    }
}.getOrNull()
