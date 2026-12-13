package com.johnmanko.app.steamboat.domain

/**
 * Media types a multimedia message can carry. The file picker offers this list,
 * and anything outside it is refused.
 */
object MmsMedia {
    val types: Array<String> = arrayOf(
        "image/jpeg",
        "image/png",
        "image/gif",
        "image/webp",
        "image/bmp",
        "image/vnd.wap.wbmp",
        "video/mp4",
        "video/3gpp",
        "video/3gpp2",
        "video/h263",
        "video/ogg",
        "video/webm",
        "audio/amr",
        "audio/amr-wb",
        "audio/aac",
        "audio/mp4",
        "audio/mpeg",
        "audio/3gpp",
        "audio/ogg",
        "audio/wav",
        "audio/midi",
        "audio/qcelp",
        "audio/evrc",
        "text/x-vcard",
        "text/vcard",
    )

    private val allowed = types.toSet()

    fun accepts(mime: String?): Boolean = normalize(mime) in allowed

    fun normalize(mime: String?): String? {
        val raw = mime?.substringBefore(';')?.trim()?.lowercase()?.ifBlank { null } ?: return null
        return when (raw) {
            "image/jpg", "image/pjpeg" -> "image/jpeg"
            "image/x-ms-bmp", "image/x-bmp" -> "image/bmp"
            "audio/mp3", "audio/x-mp3", "audio/mpeg3", "audio/x-mpeg", "audio/x-mpeg3", "audio/mpg" -> "audio/mpeg"
            "audio/m4a", "audio/x-m4a" -> "audio/mp4"
            "audio/x-wav", "audio/wave" -> "audio/wav"
            "audio/x-midi", "audio/mid", "audio/sp-midi" -> "audio/midi"
            "application/ogg" -> "audio/ogg"
            "video/theora", "video/x-theora" -> "video/ogg"
            "video/m4v" -> "video/mp4"
            "text/vcard", "text/x-vcard" -> "text/x-vcard"
            else -> raw
        }
    }
}
