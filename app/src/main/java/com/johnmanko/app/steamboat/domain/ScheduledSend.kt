package com.johnmanko.app.steamboat.domain

import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

object ScheduledSend {
    const val RETRY_MS = 15 * 60 * 1000L

    /** Combines a date-picker day (UTC midnight) with a clock time in [zone]. */
    fun at(dateUtcMillis: Long, hour: Int, minute: Int, zone: ZoneId = ZoneId.systemDefault()): Long {
        val date = Instant.ofEpochMilli(dateUtcMillis).atZone(ZoneOffset.UTC).toLocalDate()
        return date.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()
    }

    fun future(
        dateUtcMillis: Long,
        hour: Int,
        minute: Int,
        now: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Long? = at(dateUtcMillis, hour, minute, zone).takeIf { it > now }
}
