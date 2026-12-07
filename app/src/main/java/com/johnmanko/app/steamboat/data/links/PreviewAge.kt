package com.johnmanko.app.steamboat.data.links

import java.time.Instant
import java.time.ZoneId

enum class PreviewAgeUnit {
    DAY,
    WEEK,
    MONTH,
    ;

    companion object {
        fun fromStored(value: String?): PreviewAgeUnit =
            entries.firstOrNull { it.name == value } ?: MONTH
    }
}

data class PreviewAge(
    val amount: Int,
    val unit: PreviewAgeUnit,
) {
    fun cutoffMillis(nowMillis: Long, zone: ZoneId = ZoneId.systemDefault()): Long {
        val now = Instant.ofEpochMilli(nowMillis).atZone(zone)
        val cutoff = when (unit) {
            PreviewAgeUnit.DAY -> now.minusDays(amount.toLong())
            PreviewAgeUnit.WEEK -> now.minusWeeks(amount.toLong())
            PreviewAgeUnit.MONTH -> now.minusMonths(amount.toLong())
        }
        return cutoff.toInstant().toEpochMilli()
    }
}

data class PreviewRetention(
    val enabled: Boolean = false,
    val amount: Int = 1,
    val unit: PreviewAgeUnit = PreviewAgeUnit.MONTH,
) {
    fun ageOrNull(): PreviewAge? =
        if (enabled && amount > 0) PreviewAge(amount.coerceIn(1, MAX_AMOUNT), unit) else null

    companion object {
        const val MAX_AMOUNT = 999
    }
}
