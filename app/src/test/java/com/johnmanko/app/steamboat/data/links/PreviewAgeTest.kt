package com.johnmanko.app.steamboat.data.links

import java.time.Instant
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class PreviewAgeTest {
    private val now = Instant.parse("2026-06-15T12:00:00Z").toEpochMilli()

    @Test
    fun daysWeeksAndMonthsCountBackFromTheFetchTime() {
        assertCutoff(PreviewAge(1, PreviewAgeUnit.DAY), "2026-06-14T12:00:00Z")
        assertCutoff(PreviewAge(4, PreviewAgeUnit.DAY), "2026-06-11T12:00:00Z")
        assertCutoff(PreviewAge(1, PreviewAgeUnit.WEEK), "2026-06-08T12:00:00Z")
        assertCutoff(PreviewAge(7, PreviewAgeUnit.WEEK), "2026-04-27T12:00:00Z")
        assertCutoff(PreviewAge(1, PreviewAgeUnit.MONTH), "2026-05-15T12:00:00Z")
        assertCutoff(PreviewAge(12, PreviewAgeUnit.MONTH), "2025-06-15T12:00:00Z")
    }

    @Test
    fun retentionIsOffUntilTheUserTurnsItOn() {
        assertEquals(null, PreviewRetention().ageOrNull())
        assertEquals(
            PreviewAge(4, PreviewAgeUnit.DAY),
            PreviewRetention(enabled = true, amount = 4, unit = PreviewAgeUnit.DAY).ageOrNull(),
        )
    }

    private fun assertCutoff(age: PreviewAge, expected: String) {
        assertEquals(Instant.parse(expected).toEpochMilli(), age.cutoffMillis(now, ZoneOffset.UTC))
    }
}
