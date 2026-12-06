package com.johnmanko.app.steamboat.data.media

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import com.johnmanko.app.steamboat.domain.PendingAttachment
import java.io.File

/** Copies message images and videos into the phone's media library. */
object PhoneGallery {
    fun save(context: Context, items: List<PendingAttachment>): Int {
        var saved = 0
        items.forEachIndexed { index, item ->
            when {
                item.mime.startsWith("image/") -> if (writeImage(context, item, index)) saved += 1
                item.mime.startsWith("video/") -> if (writeVideo(context, item, index)) saved += 1
            }
        }
        return saved
    }

    private fun writeImage(context: Context, image: PendingAttachment, index: Int): Boolean {
        val name = "Steamboat-${System.currentTimeMillis()}-$index.${imageExtension(image.mime)}"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, image.mime)
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Steamboat")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        return write(
            context = context,
            file = File(image.path),
            collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            values = values,
            pendingKey = MediaStore.Images.Media.IS_PENDING,
        )
    }

    private fun writeVideo(context: Context, video: PendingAttachment, index: Int): Boolean {
        val name = "Steamboat-${System.currentTimeMillis()}-$index.${videoExtension(video.mime)}"
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, name)
            put(MediaStore.Video.Media.MIME_TYPE, video.mime)
            put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/Steamboat")
            put(MediaStore.Video.Media.IS_PENDING, 1)
        }
        return write(
            context = context,
            file = File(video.path),
            collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            values = values,
            pendingKey = MediaStore.Video.Media.IS_PENDING,
        )
    }

    private fun write(
        context: Context,
        file: File,
        collection: Uri,
        values: ContentValues,
        pendingKey: String,
    ): Boolean {
        if (!file.isFile) return false
        val uri = context.contentResolver.insert(collection, values) ?: return false
        val copied = runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                file.inputStream().use { it.copyTo(out) }
            } != null
        }.getOrDefault(false)
        if (!copied) {
            context.contentResolver.delete(uri, null, null)
            return false
        }
        values.clear()
        values.put(pendingKey, 0)
        context.contentResolver.update(uri, values, null, null)
        return true
    }

    private fun imageExtension(mime: String): String = when (mime) {
        "image/png" -> "png"
        "image/gif" -> "gif"
        "image/webp" -> "webp"
        else -> "jpg"
    }

    private fun videoExtension(mime: String): String = when (mime) {
        "video/ogg" -> "ogv"
        "video/webm" -> "webm"
        "video/3gpp", "video/3gpp2" -> "3gp"
        else -> "mp4"
    }
}
