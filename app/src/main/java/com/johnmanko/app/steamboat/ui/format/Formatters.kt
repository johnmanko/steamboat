package com.johnmanko.app.steamboat.ui.format

import com.johnmanko.app.steamboat.domain.PhoneNumbers
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a")
private val dayFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d")
private val yearFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy")

fun formatPhone(raw: String): String = PhoneNumbers.display(raw)

fun formatConversationTime(
    epochMillis: Long,
    yesterdayLabel: String,
    today: LocalDate = LocalDate.now(ZoneId.systemDefault()),
    zone: ZoneId = ZoneId.systemDefault(),
): String {
    if (epochMillis <= 0L) return ""
    val time = Instant.ofEpochMilli(epochMillis).atZone(zone)
    val date = time.toLocalDate()
    return when {
        date == today -> timeFormatter.format(time)
        date == today.minusDays(1) -> yesterdayLabel
        date.year == today.year -> dayFormatter.format(date)
        else -> yearFormatter.format(date)
    }
}

fun formatMessageTime(
    epochMillis: Long,
    yesterdayLabel: String,
    today: LocalDate = LocalDate.now(ZoneId.systemDefault()),
    zone: ZoneId = ZoneId.systemDefault(),
): String {
    if (epochMillis <= 0L) return ""
    val time = Instant.ofEpochMilli(epochMillis).atZone(zone)
    val date = time.toLocalDate()
    val clock = timeFormatter.format(time)
    return when {
        date == today -> clock
        date == today.minusDays(1) -> "$yesterdayLabel $clock"
        date.year == today.year -> "${dayFormatter.format(date)} $clock"
        else -> "${yearFormatter.format(date)} $clock"
    }
}

fun initials(title: String, phone: String = ""): String {
    val parts = alphanumericParts(title)
    val titleIsPhone = title.none { it.isLetter() } && digitRun(title).length >= 2
    if (!titleIsPhone && parts.isNotEmpty()) {
        val letters = when (parts.size) {
            1 -> parts[0].take(2)
            else -> "${parts[0].first()}${parts[1].first()}"
        }
        return letters.uppercase(Locale.getDefault())
    }
    val digits = digitRun(phone).ifEmpty { digitRun(title) }
    return when {
        digits.length >= 2 -> digits.takeLast(2)
        digits.length == 1 -> digits
        else -> "?"
    }
}

private fun alphanumericParts(title: String): List<String> =
    title.trim().split(Regex("\\s+")).map { word ->
        word.filter { it.isLetterOrDigit() }
    }.filter { it.isNotEmpty() }

private fun digitRun(raw: String): String = raw.filter { it.isDigit() }
