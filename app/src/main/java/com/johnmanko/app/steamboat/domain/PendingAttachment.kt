package com.johnmanko.app.steamboat.domain

data class PendingAttachment(
    val path: String,
    val mime: String,
) {
    val isImage: Boolean get() = mime.startsWith("image/")
    val isVideo: Boolean get() = mime.startsWith("video/")
    val isAudio: Boolean get() = mime.startsWith("audio/")
    val isCard: Boolean get() = VCards.isCard(mime)
}
