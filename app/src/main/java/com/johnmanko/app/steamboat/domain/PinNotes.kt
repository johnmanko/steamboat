package com.johnmanko.app.steamboat.domain

/** A note exists only while the message stays pinned. Unpinning clears it. */
fun storedPinNote(pinned: Boolean, note: String): String = if (pinned) note.trim() else ""
