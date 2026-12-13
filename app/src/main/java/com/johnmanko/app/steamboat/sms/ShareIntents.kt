package com.johnmanko.app.steamboat.sms

import android.content.Intent
import android.net.Uri
import androidx.core.content.IntentCompat
import com.johnmanko.app.steamboat.domain.MmsMedia
import com.johnmanko.app.steamboat.domain.VCards

object ShareIntents {
    fun isShare(intent: Intent?): Boolean {
        if (intent?.action != Intent.ACTION_SEND) return false
        if (SmsIntents.recipient(intent) != null) return false
        if (stream(intent) != null) return true
        val type = intent.type?.substringBefore(';')?.trim()?.lowercase().orEmpty()
        return type.startsWith("image/") ||
            type.startsWith("video/") ||
            type.startsWith("audio/") ||
            VCards.isCard(type)
    }

    fun stream(intent: Intent): Uri? {
        IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)?.let { return it }
        val clip = intent.clipData ?: return null
        for (index in 0 until clip.itemCount) {
            clip.getItemAt(index).uri?.let { return it }
        }
        return null
    }

    /**
     * The type the other app declared, then the content resolver, then the file name.
     * A resolver type outside the MMS list is refused instead of relabeled.
     */
    fun mime(intentType: String?, resolverType: String?, displayName: String?): String? {
        MmsMedia.normalize(resolverType)?.takeIf(MmsMedia::accepts)?.let { return it }
        MmsMedia.normalize(intentType)?.takeIf(MmsMedia::accepts)?.let { return it }
        val name = displayName?.lowercase().orEmpty()
        val declared = intentType?.substringBefore(';')?.trim()?.lowercase().orEmpty()
        if (VCards.isCard(declared) || name.endsWith(".vcf") || name.endsWith(".vcard")) return VCards.MIME
        val resolver = resolverType?.substringBefore(';')?.trim()?.lowercase().orEmpty()
        if (resolver.isNotEmpty() && !resolver.endsWith("/*") && resolver != "application/octet-stream") {
            return null
        }
        return when {
            declared.startsWith("image/") && name.endsWith(".png") -> "image/png"
            declared.startsWith("image/") && name.endsWith(".gif") -> "image/gif"
            declared.startsWith("image/") && name.endsWith(".webp") -> "image/webp"
            declared.startsWith("image/") -> "image/jpeg"
            declared.startsWith("video/") && name.endsWith(".3gp") -> "video/3gpp"
            declared.startsWith("video/") && name.endsWith(".webm") -> "video/webm"
            declared.startsWith("video/") -> "video/mp4"
            declared.startsWith("audio/") && name.endsWith(".wav") -> "audio/wav"
            declared.startsWith("audio/") && name.endsWith(".aac") -> "audio/aac"
            declared.startsWith("audio/") && (name.endsWith(".m4a") || name.endsWith(".mp4")) -> "audio/mp4"
            declared.startsWith("audio/") && name.endsWith(".ogg") -> "audio/ogg"
            declared.startsWith("audio/") && name.endsWith(".amr") -> "audio/amr"
            declared.startsWith("audio/") -> "audio/mpeg"
            else -> null
        }
    }
}
