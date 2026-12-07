package com.johnmanko.app.steamboat.ui.format

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SearchPreviewTest {
    @Test
    fun aNoteMatchStillShowsTheMessageAndTheNoteTogether() {
        val preview = searchPreview(
            body = "See you at the dock",
            note = "bring the thermos",
            query = "thermos",
        )
        assertEquals("See you at the dock", preview.message.text)
        assertEquals(emptyList<IntRange>(), preview.message.highlights)
        assertEquals("bring the thermos", preview.note?.text)
        assertEquals(listOf(10 until 17), preview.note?.highlights)
    }

    @Test
    fun aMessageMatchKeepsTheNoteInTheSamePreview() {
        val preview = searchPreview(
            body = "See you at the dock",
            note = "bring the thermos",
            query = "dock",
        )
        assertEquals(listOf(15 until 19), preview.message.highlights)
        assertEquals("bring the thermos", preview.note?.text)
        assertEquals(emptyList<IntRange>(), preview.note?.highlights)
    }

    @Test
    fun aMessageWithoutANoteHasNoNoteLine() {
        val preview = searchPreview(body = "See you at the dock", note = "  ", query = "dock")
        assertNull(preview.note)
    }
}
