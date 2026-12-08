package com.johnmanko.app.steamboat.domain

enum class ReactionAction {
    ADD,
    REMOVE,
}

data class ParsedSmsReaction(
    val emoji: String,
    val quote: String,
    val action: ReactionAction,
)

data class ReactionCandidate(
    val id: Long,
    val body: String,
    val sentAt: Long,
)

/**
 * SMS has no reaction record. iPhones and Google Messages send a normal text
 * that names the reaction and quotes the earlier message.
 */
object SmsReactions {
    const val SELF = "self"
    const val MATCH_WINDOW = 20
    val picker = listOf("❤️", "👍", "👎", "😂", "‼️", "❓")

    fun outgoingKey(messageId: Long) = "outgoing:$messageId"

    /**
     * The six tapbacks use the short iPhone phrases. Any other single emoji uses
     * the iOS 18 wording, `Reacted 🔥 to "…"`.
     */
    fun outgoingText(emoji: String, body: String, action: ReactionAction): String? {
        val quote = body.replace(Regex("\\s+"), " ").trim()
        if (quote.isEmpty()) return null
        val shown = if (quote.length <= QUOTE_LIMIT) quote else quote.take(QUOTE_LIMIT - 1).trimEnd() + "…"
        val phrase = when (action) {
            ReactionAction.ADD -> additions.firstOrNull { it.second == emoji }?.first
            ReactionAction.REMOVE -> removals.firstOrNull { it.second == emoji }?.first
        }
        if (phrase != null) return "$phrase \"$shown\""
        if (!isEmoji(emoji)) return null
        val verb = if (action == ReactionAction.ADD) "Reacted" else "Removed"
        val link = if (action == ReactionAction.ADD) "to" else "from"
        return "$verb $emoji $link \"$shown\""
    }

    private const val QUOTE_LIMIT = 120

    private val additions = listOf(
        "Laughed at" to "😂",
        "Emphasized" to "‼️",
        "Questioned" to "❓",
        "Disliked" to "👎",
        "Loved" to "❤️",
        "Liked" to "👍",
    )

    private val removals = listOf(
        "Removed an exclamation from" to "‼️",
        "Removed a question mark from" to "❓",
        "Removed a dislike from" to "👎",
        "Removed a heart from" to "❤️",
        "Removed a laugh from" to "😂",
        "Removed a like from" to "👍",
    )

    private val quoted = """(?:"([\s\S]*)"|“([\s\S]*)”)"""
    private val additionPattern = phrasePattern(additions.map { it.first })
    private val removalPattern = phrasePattern(removals.map { it.first })
    private val explicitPattern = Regex(
        """^(Reacted|Removed) (.+?) (?:to|from) $quoted$""",
    )
    private val barePattern = Regex("""^(.+?) to $quoted$""")

    fun parse(body: String): ParsedSmsReaction? {
        val text = body.trim()
        if (text.isEmpty()) return null
        additionPattern.matchEntire(text)?.let { match ->
            return ParsedSmsReaction(
                emoji = additions.first { it.first == match.groupValues[1] }.second,
                quote = quotedText(match, 2),
                action = ReactionAction.ADD,
            )
        }
        removalPattern.matchEntire(text)?.let { match ->
            return ParsedSmsReaction(
                emoji = removals.first { it.first == match.groupValues[1] }.second,
                quote = quotedText(match, 2),
                action = ReactionAction.REMOVE,
            )
        }
        explicitPattern.matchEntire(text)?.let { match ->
            val emoji = match.groupValues[2].trim()
            if (!isEmoji(emoji)) return null
            return ParsedSmsReaction(
                emoji = emoji,
                quote = quotedText(match, 3),
                action = if (match.groupValues[1] == "Removed") ReactionAction.REMOVE else ReactionAction.ADD,
            )
        }
        barePattern.matchEntire(text)?.let { match ->
            val emoji = match.groupValues[1].trim()
            if (!isEmoji(emoji)) return null
            return ParsedSmsReaction(
                emoji = emoji,
                quote = quotedText(match, 2),
                action = ReactionAction.ADD,
            )
        }
        return null
    }

    /**
     * Only the [MATCH_WINDOW] newest messages before the reaction are eligible.
     * Exact body first, then a quote Apple shortened with an ellipsis, then a
     * quote that is only the start of the message. The most recent of those wins.
     */
    fun matchingMessage(candidates: List<ReactionCandidate>, quote: String): ReactionCandidate? {
        val trimmed = quote.trim()
        if (trimmed.isEmpty()) return null
        val recent = candidates
            .sortedWith(compareByDescending<ReactionCandidate> { it.sentAt }.thenByDescending { it.id })
            .take(MATCH_WINDOW)
        val eligible = recent.filter { quoteFits(it.body, trimmed) }
        return eligible.maxWithOrNull(
            compareBy<ReactionCandidate> { it.body == trimmed }
                .thenBy { it.sentAt }
                .thenBy { it.id },
        )
    }

    fun quoteFits(body: String, quote: String): Boolean {
        if (quote.isEmpty()) return false
        if (body == quote || body.startsWith(quote)) return true
        val stem = quote.removeSuffix("…").removeSuffix("...").trimEnd()
        return stem.isNotEmpty() && stem != quote && body.startsWith(stem)
    }

    private fun phrasePattern(phrases: List<String>): Regex {
        val alternatives = phrases.joinToString("|") { Regex.escape(it) }
        return Regex("""^($alternatives) $quoted$""")
    }

    private fun quotedText(match: MatchResult, index: Int): String =
        match.groups[index]?.value ?: match.groups[index + 1]?.value.orEmpty()

    private fun isEmoji(value: String): Boolean {
        if (value.isEmpty()) return false
        val points = value.codePoints().toArray()
        if (points.isEmpty()) return false
        return points.all { point ->
            point == 0xFE0F ||
                point == 0x200D ||
                point == 0x20E3 ||
                point in 0x1F3FB..0x1F3FF ||
                point == 0x2764 ||
                point == 0x203C ||
                point == 0x2049 ||
                point == 0x2753 ||
                point == 0x2757 ||
                point in 0x2600..0x27BF ||
                point in 0x1F000..0x1FAFF ||
                point in 0x2300..0x23FF
        }
    }
}
