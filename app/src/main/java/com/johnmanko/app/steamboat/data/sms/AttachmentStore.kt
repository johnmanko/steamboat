package com.johnmanko.app.steamboat.data.sms

import android.content.Context
import android.net.Uri
import com.johnmanko.app.steamboat.domain.MmsMedia
import com.johnmanko.app.steamboat.domain.PendingAttachment
import java.io.File
import java.util.UUID

class AttachmentStore(private val context: Context) {
    fun stage(uri: Uri, mime: String? = null): PendingAttachment {
        val declared = MmsMedia.normalize(mime)?.takeIf(MmsMedia::accepts)
        val resolved = declared
            ?: MmsMedia.normalize(context.contentResolver.getType(uri))?.takeIf(MmsMedia::accepts)
            ?: if (mime == null) "image/jpeg" else throw IllegalArgumentException(mime)
        val dir = File(context.filesDir, "media").apply { mkdirs() }
        val file = File(dir, "${UUID.randomUUID()}.${extension(resolved)}")
        context.contentResolver.openInputStream(uri).use { input ->
            requireNotNull(input) { "Could not read the selected file" }
            file.outputStream().use { input.copyTo(it) }
        }
        return PendingAttachment(path = file.absolutePath, mime = resolved)
    }

    fun save(bytes: ByteArray, mime: String?): String {
        val type = mime ?: "image/jpeg"
        val dir = File(context.filesDir, "media").apply { mkdirs() }
        val file = File(dir, "${UUID.randomUUID()}.${extension(type)}")
        file.writeBytes(bytes)
        return file.absolutePath
    }

    fun copy(parts: List<PendingAttachment>): List<PendingAttachment> {
        if (parts.isEmpty()) return emptyList()
        val dir = File(context.filesDir, "media").apply { mkdirs() }
        return parts.mapNotNull { part ->
            val source = File(part.path)
            if (!source.isFile) return@mapNotNull null
            val ext = source.extension.ifBlank { extension(part.mime) }
            val dest = File(dir, "${UUID.randomUUID()}.$ext")
            source.copyTo(dest, overwrite = false)
            part.copy(path = dest.absolutePath)
        }
    }

    fun discard(attachment: PendingAttachment) {
        File(attachment.path).delete()
    }

    private fun extension(mime: String): String = when {
        mime == "video/ogg" -> "ogv"
        mime == "video/webm" -> "webm"
        mime.startsWith("video/") -> "mp4"
        mime == "audio/mpeg" || mime == "audio/mp3" -> "mp3"
        mime == "audio/mp4" || mime == "audio/m4a" -> "m4a"
        mime == "audio/wav" || mime == "audio/x-wav" -> "wav"
        mime == "audio/aac" -> "aac"
        mime == "audio/3gpp" -> "3gp"
        mime.startsWith("audio/") -> "ogg"
        mime == "text/x-vcard" || mime == "text/vcard" -> "vcf"
        mime == "image/png" -> "png"
        mime == "image/gif" -> "gif"
        mime == "image/webp" -> "webp"
        else -> "jpg"
    }
}
