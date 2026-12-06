package com.johnmanko.app.steamboat.data.sample

import android.content.Context

/** Creative Commons clip used to exercise audio send, receive, and sample data. */
object SampleAudio {
    const val ASSET = "sample/Dalek_Voice.ogg"
    const val MIME = "audio/ogg"
    const val INCOMING_KEY = "sample:audio:in"
    const val OUTGOING_KEY = "sample:audio:out"

    fun read(context: Context): ByteArray? = runCatching {
        context.assets.open(ASSET).use { it.readBytes() }
    }.getOrNull()?.takeIf { it.isNotEmpty() }
}
