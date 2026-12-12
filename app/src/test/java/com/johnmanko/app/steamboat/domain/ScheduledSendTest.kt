package com.johnmanko.app.steamboat.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class ScheduledSendTest {
    private val zone = ZoneId.of("America/New_York")

    @Test
    fun combinesUtcDateWithLocalClock() {
        val day = LocalDate.of(2026, 12, 25).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val at = ScheduledSend.at(day, 15, 30, zone)
        val local = java.time.Instant.ofEpochMilli(at).atZone(zone)
        assertEquals(2026, local.year)
        assertEquals(12, local.monthValue)
        assertEquals(25, local.dayOfMonth)
        assertEquals(15, local.hour)
        assertEquals(30, local.minute)
    }

    @Test
    fun futureRejectsATimeThatAlreadyPassed() {
        val day = LocalDate.of(2026, 12, 11).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val now = ScheduledSend.at(day, 16, 0, zone)
        assertNull(ScheduledSend.future(day, 15, 0, now, zone))
        assertEquals(ScheduledSend.at(day, 16, 5, zone), ScheduledSend.future(day, 16, 5, now, zone))
    }
}
