package com.johnmanko.app.steamboat.domain

data class MessagePinState(
    val pinnedAt: Long,
    val note: String,
)

/**
 * Pin and note are stored separately. A null [replacementNote] leaves the current note in place.
 * A provided note is saved whether or not the message stays pinned.
 */
fun updatedPinState(
    pinnedAt: Long,
    note: String,
    pinned: Boolean,
    replacementNote: String?,
    now: Long,
): MessagePinState {
    val nextPinnedAt = when {
        !pinned -> 0L
        pinnedAt > 0L -> pinnedAt
        else -> now
    }
    return MessagePinState(nextPinnedAt, replacementNote?.trim() ?: note)
}
