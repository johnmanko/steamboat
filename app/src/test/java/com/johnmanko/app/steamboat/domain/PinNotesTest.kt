package com.johnmanko.app.steamboat.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class PinNotesTest {
    @Test
    fun aPinnedMessageKeepsATrimmedNote() {
        assertEquals("bring the thermos", storedPinNote(pinned = true, note = "  bring the thermos  "))
    }

    @Test
    fun unpinningClearsTheNote() {
        assertEquals("", storedPinNote(pinned = false, note = "bring the thermos"))
    }
}
