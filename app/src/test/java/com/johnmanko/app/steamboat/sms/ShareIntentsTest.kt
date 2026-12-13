package com.johnmanko.app.steamboat.sms

import com.johnmanko.app.steamboat.domain.VCards
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ShareIntentsTest {
    @Test
    fun resolverTypeWinsWhenTheMessageCanCarryIt() {
        assertEquals("image/jpeg", ShareIntents.mime("image/*", "image/jpeg", "photo.jpg"))
        assertEquals("audio/mpeg", ShareIntents.mime("audio/*", "audio/mp3", "song.mp3"))
        assertEquals(VCards.MIME, ShareIntents.mime("text/vcard", "text/x-vcard", "person.vcf"))
    }

    @Test
    fun aRefusedResolverTypeIsNotRelabeled() {
        assertNull(ShareIntents.mime("image/*", "image/heic", "photo.heic"))
        assertNull(ShareIntents.mime("*/*", "application/pdf", "notes.pdf"))
    }

    @Test
    fun aMissingResolverTypeUsesTheDeclaredKindAndTheFileName() {
        assertEquals("image/png", ShareIntents.mime("image/*", null, "shot.png"))
        assertEquals("video/mp4", ShareIntents.mime("video/*", "application/octet-stream", "clip.mov"))
        assertEquals("audio/ogg", ShareIntents.mime("audio/*", null, "voice.ogg"))
        assertEquals(VCards.MIME, ShareIntents.mime(null, null, "person.vcf"))
        assertEquals(VCards.MIME, ShareIntents.mime("text/x-vcard", null, null))
    }
}
