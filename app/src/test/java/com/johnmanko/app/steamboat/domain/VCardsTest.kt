package com.johnmanko.app.steamboat.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VCardsTest {
    @Test
    fun aCardKeepsTheNameAndEveryNumber() {
        val written = VCards.write(
            VCard(
                name = "Priya Shah",
                phones = listOf(
                    VCardPhone("(555) 010-1001", VCardKind.CELL),
                    VCardPhone("(555) 010-1002", VCardKind.HOME),
                ),
            ),
        )
        val card = VCards.read(written)
        assertEquals("Priya Shah", card?.name)
        assertEquals(listOf("(555) 010-1001", "(555) 010-1002"), card?.phones?.map { it.number })
        assertEquals(listOf(VCardKind.CELL, VCardKind.HOME), card?.phones?.map { it.kind })
    }

    @Test
    fun anOlderCardAndAFoldedNameStillRead() {
        val text = """
            BEGIN:VCARD
            VERSION:2.1
            N:Shah;Priya;;;
            FN:Priya Shah
            TEL;CELL:5550101001
            TEL;HOME:5550101002
            END:VCARD
        """.trimIndent()
        val card = VCards.read(text)
        assertEquals("Priya Shah", card?.name)
        assertEquals(2, card?.phones?.size)
        assertEquals(VCardKind.CELL, card?.phones?.first()?.kind)

        val folded = "BEGIN:VCARD\r\nFN:Priya \r\n Shah\r\nTEL:5550101001\r\nEND:VCARD\r\n"
        assertEquals("Priya Shah", VCards.read(folded)?.name)
    }

    @Test
    fun aCommaInTheNameRoundTrips() {
        val card = VCards.read(VCards.write(VCard("Shah, Priya", listOf(VCardPhone("5550101001")))))
        assertEquals("Shah, Priya", card?.name)
        assertEquals("5550101001", card?.phones?.single()?.number)
    }

    @Test
    fun aRicherCardRoundTripsAndRemembersWhoItCameFrom() {
        val written = VCards.write(
            VCard(
                name = "Jonah Ellis",
                phones = listOf(VCardPhone("5550101002", VCardKind.WORK)),
                emails = listOf(VCardLabeled("jonah@example.com", VCardKind.WORK)),
                addresses = listOf(VCardLabeled("1 Dock Street", VCardKind.WORK)),
                websites = listOf("https://example.com"),
                dates = listOf(VCardDate("1990-04-02", VCardOccasion.BIRTHDAY)),
                note = "Pier 4",
                lookupKey = "lookup-jonah",
            ),
        )
        val card = VCards.read(written)
        assertEquals("Jonah Ellis", card?.name)
        assertEquals("jonah@example.com", card?.emails?.single()?.value)
        assertEquals("1 Dock Street", card?.addresses?.single()?.value)
        assertEquals("https://example.com", card?.websites?.single())
        assertEquals(VCardOccasion.BIRTHDAY, card?.dates?.single()?.occasion)
        assertEquals("Pier 4", card?.note)
        assertEquals("lookup-jonah", card?.lookupKey)
    }

    @Test
    fun aNewCardSelectsOnlyTheNameAndPrimaryNumber() {
        val draft = VCardDraft(
            lookupKey = "abc",
            fields = listOf(
                VCardField("Name", VCardDetail.Name("Jonah Ellis"), selected = false),
                VCardField("Mobile", VCardDetail.Phone("5550101002", VCardKind.CELL), selected = false, primary = true),
                VCardField("Work", VCardDetail.Phone("5550101999", VCardKind.WORK), selected = false),
                VCardField("Email", VCardDetail.Email("j@example.com", VCardKind.WORK), selected = false),
            ),
        ).withDefaults()
        assertEquals(listOf(true, true, false, false), draft.fields.map { it.selected })
        val card = draft.toCard()
        assertEquals("Jonah Ellis", card.name)
        assertEquals(1, card.phones.size)
        assertTrue(card.emails.isEmpty())
        val nameOnly = draft.copy(
            fields = draft.fields.map { field ->
                if (field.detail is VCardDetail.Phone) field.copy(selected = false) else field
            },
        )
        assertEquals("Jonah Ellis", nameOnly.toCard().name)
        assertTrue(nameOnly.toCard().phones.isEmpty())
    }

    @Test
    fun editingKeepsANumberThatWasTurnedOn() {
        val source = VCardDraft(
            lookupKey = "abc",
            fields = listOf(
                VCardField("Name", VCardDetail.Name("Jonah Ellis"), selected = false),
                VCardField("Mobile", VCardDetail.Phone("(555) 010-1002", VCardKind.CELL), selected = false, primary = true),
                VCardField("Work", VCardDetail.Phone("5550101999", VCardKind.WORK), selected = false),
            ),
        )
        val current = VCard(
            name = "Jonah Ellis",
            phones = listOf(VCardPhone("5550101999", VCardKind.WORK)),
            lookupKey = "abc",
        )
        val edited = source.matching(current)
        assertEquals(listOf(true, false, true), edited.fields.map { it.selected })
    }

    @Test
    fun emptyTextIsNotACard() {
        assertNull(VCards.read(""))
        assertNull(VCards.read("BEGIN:VCARD\r\nEND:VCARD\r\n"))
        assertTrue(VCards.isCard("text/x-vcard; charset=utf-8"))
        assertTrue(VCards.isCard("text/vcard"))
    }
}
