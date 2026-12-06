package com.johnmanko.app.steamboat.ui.format

import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import org.junit.Assert.assertEquals
import org.junit.Test

class MessageTimeTest {
    private val zone = ZoneId.of("America/New_York")
    private val today = LocalDate.of(2026, 6, 15)

    @Test
    fun aMessageFromThisYearOmitsTheYear() {
        val sent = today.minusMonths(2).atTime(9, 4).atZone(zone).toInstant().toEpochMilli()
        val day = DateTimeFormatter.ofPattern("MMM d").format(today.minusMonths(2))
        assertEquals("$day 9:04 AM", formatMessageTime(sent, "Yesterday", today, zone))
        assertEquals(day, formatConversationTime(sent, "Yesterday", today, zone))
    }

    @Test
    fun aMessageFromAPreviousYearIncludesThatYear() {
        val date = LocalDate.of(2024, 3, 2)
        val sent = date.atTime(15, 5).atZone(zone).toInstant().toEpochMilli()
        val day = DateTimeFormatter.ofPattern("MMM d, yyyy").format(date)
        assertEquals("$day 3:05 PM", formatMessageTime(sent, "Yesterday", today, zone))
        assertEquals(day, formatConversationTime(sent, "Yesterday", today, zone))
    }
}
