package com.johnmanko.app.steamboat.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class PinNotesTest {
    @Test
    fun pinningKeepsATrimmedNote() {
        val state = updatedPinState(
            pinnedAt = 0L,
            note = "",
            pinned = true,
            replacementNote = "  bring the thermos  ",
            now = 50L,
        )
        assertEquals(MessagePinState(pinnedAt = 50L, note = "bring the thermos"), state)
    }

    @Test
    fun unpinningKeepsTheNoteUnlessItIsCleared() {
        val kept = updatedPinState(
            pinnedAt = 50L,
            note = "bring the thermos",
            pinned = false,
            replacementNote = null,
            now = 80L,
        )
        assertEquals(MessagePinState(pinnedAt = 0L, note = "bring the thermos"), kept)

        val cleared = updatedPinState(
            pinnedAt = 50L,
            note = "bring the thermos",
            pinned = false,
            replacementNote = "",
            now = 80L,
        )
        assertEquals(MessagePinState(pinnedAt = 0L, note = ""), cleared)
    }

    @Test
    fun aNoteCanBeSavedWithoutPinning() {
        val state = updatedPinState(
            pinnedAt = 0L,
            note = "",
            pinned = false,
            replacementNote = "call tomorrow",
            now = 10L,
        )
        assertEquals(MessagePinState(pinnedAt = 0L, note = "call tomorrow"), state)
    }

    @Test
    fun pinningAgainKeepsTheOriginalTimeAndAnExistingNote() {
        val state = updatedPinState(
            pinnedAt = 50L,
            note = "call tomorrow",
            pinned = true,
            replacementNote = null,
            now = 90L,
        )
        assertEquals(MessagePinState(pinnedAt = 50L, note = "call tomorrow"), state)
    }
}
