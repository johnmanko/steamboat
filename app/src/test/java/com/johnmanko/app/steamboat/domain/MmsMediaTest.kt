package com.johnmanko.app.steamboat.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MmsMediaTest {
    @Test
    fun commonMessageTypesAreAccepted() {
        assertTrue(MmsMedia.accepts("image/jpeg"))
        assertTrue(MmsMedia.accepts("image/jpg"))
        assertTrue(MmsMedia.accepts("image/png"))
        assertTrue(MmsMedia.accepts("video/mp4"))
        assertTrue(MmsMedia.accepts("video/3gpp"))
        assertTrue(MmsMedia.accepts("video/ogg"))
        assertTrue(MmsMedia.accepts("video/webm"))
        assertTrue(MmsMedia.accepts("video/theora"))
        assertTrue(MmsMedia.accepts("audio/mpeg"))
        assertTrue(MmsMedia.accepts("audio/mp3"))
        assertTrue(MmsMedia.accepts("audio/ogg"))
        assertTrue(MmsMedia.accepts("audio/amr"))
        assertTrue(MmsMedia.accepts("application/ogg"))
        assertTrue(MmsMedia.accepts("text/x-vcard"))
        assertTrue(MmsMedia.accepts("text/vcard"))
    }

    @Test
    fun otherFilesAreRefused() {
        assertFalse(MmsMedia.accepts(null))
        assertFalse(MmsMedia.accepts(""))
        assertFalse(MmsMedia.accepts("application/pdf"))
        assertFalse(MmsMedia.accepts("image/heic"))
        assertFalse(MmsMedia.accepts("audio/flac"))
        assertFalse(MmsMedia.accepts("text/plain"))
        assertFalse(MmsMedia.accepts("application/zip"))
    }
}
