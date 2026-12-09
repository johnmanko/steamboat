package com.johnmanko.app.steamboat.domain

enum class ReactionAction {
    ADD,
    REMOVE,
}

data class ParsedSmsReaction(
    val emoji: String,
    val quote: String,
    val action: ReactionAction,
    val media: Boolean = false,
)

data class ReactionCandidate(
    val id: Long,
    val body: String,
    val sentAt: Long,
    val mediaQuote: String? = null,
)

/**
 * SMS has no reaction record. iPhones and Google Messages send a normal text
 * that names the reaction and quotes the earlier message.
 */
object SmsReactions {
    const val SELF = "self"
    val picker = listOf("❤️", "👍", "👎", "😂", "‼️", "❓")

    fun outgoingKey(messageId: Long) = "outgoing:$messageId"

    const val IMAGE = "an image"
    const val MOVIE = "a movie"
    const val AUDIO = "an audio message"

    /**
     * A message with no caption uses Apple's noun for that attachment:
     * `Liked an image`, `Liked a movie`, or `Liked an audio message`.
     * A mix of those kinds has no single noun.
     */
    fun mediaNoun(body: String, parts: List<PendingAttachment>): String? {
        if (body.isNotBlank() || parts.isEmpty()) return null
        return when {
            parts.all { it.mime.startsWith("image/") } -> IMAGE
            parts.all { it.isVideo } -> MOVIE
            parts.all { it.isAudio } -> AUDIO
            else -> null
        }
    }

    /**
     * The six tapbacks use the short iPhone phrases. Any other single emoji uses
     * the iOS 18 wording, `Reacted 🔥 to "…"`. A media message with no caption
     * uses `Liked an image`, `Liked a movie`, or `Liked an audio message`.
     */
    fun outgoingText(emoji: String, body: String, action: ReactionAction, media: String? = null): String? {
        if (!media.isNullOrBlank()) return mediaText(emoji, media, action)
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
    private val mediaNounGroup = "(" + listOf(AUDIO, MOVIE, IMAGE).joinToString("|") { Regex.escape(it) } + ")"
    private val additionPattern = phrasePattern(additions.map { it.first })
    private val removalPattern = phrasePattern(removals.map { it.first })
    private val mediaAdditionPattern = mediaPattern(additions.map { it.first })
    private val mediaRemovalPattern = mediaPattern(removals.map { it.first })
    private val mediaExplicitPattern = Regex("""^(Reacted|Removed) (.+?) (?:to|from) $mediaNounGroup$""")
    private val mediaBarePattern = Regex("""^(.+?) to $mediaNounGroup$""")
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
        mediaAdditionPattern.matchEntire(text)?.let { match ->
            return ParsedSmsReaction(
                emoji = additions.first { it.first == match.groupValues[1] }.second,
                quote = match.groupValues[2],
                action = ReactionAction.ADD,
                media = true,
            )
        }
        mediaRemovalPattern.matchEntire(text)?.let { match ->
            return ParsedSmsReaction(
                emoji = removals.first { it.first == match.groupValues[1] }.second,
                quote = match.groupValues[2],
                action = ReactionAction.REMOVE,
                media = true,
            )
        }
        mediaExplicitPattern.matchEntire(text)?.let { match ->
            val emoji = match.groupValues[2].trim()
            if (!isEmoji(emoji)) return null
            return ParsedSmsReaction(
                emoji = emoji,
                quote = match.groupValues[3],
                action = if (match.groupValues[1] == "Removed") ReactionAction.REMOVE else ReactionAction.ADD,
                media = true,
            )
        }
        mediaBarePattern.matchEntire(text)?.let { match ->
            val emoji = match.groupValues[1].trim()
            if (!isEmoji(emoji)) return null
            return ParsedSmsReaction(
                emoji = emoji,
                quote = match.groupValues[2],
                action = ReactionAction.ADD,
                media = true,
            )
        }
        return null
    }

    private fun mediaText(emoji: String, media: String, action: ReactionAction): String? {
        val phrase = when (action) {
            ReactionAction.ADD -> additions.firstOrNull { it.second == emoji }?.first
            ReactionAction.REMOVE -> removals.firstOrNull { it.second == emoji }?.first
        }
        if (phrase != null) return "$phrase $media"
        if (!isEmoji(emoji)) return null
        val verb = if (action == ReactionAction.ADD) "Reacted" else "Removed"
        val link = if (action == ReactionAction.ADD) "to" else "from"
        return "$verb $emoji $link $media"
    }

    /**
     * Exact body first, then a quote Apple shortened with an ellipsis, then a
     * quote that is only the start of the message. The most recent match wins.
     */
    fun matchingMessage(
        candidates: List<ReactionCandidate>,
        quote: String,
        media: Boolean = false,
    ): ReactionCandidate? {
        val trimmed = quote.trim()
        if (trimmed.isEmpty()) return null
        if (media) {
            return candidates
                .filter { it.mediaQuote == trimmed }
                .maxWithOrNull(compareBy<ReactionCandidate> { it.sentAt }.thenBy { it.id })
        }
        val eligible = candidates.filter { quoteFits(it.body, trimmed) }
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

    private fun phrasePattern(phrases: List<String>): Regex = tailPattern(phrases, quoted)

    private fun mediaPattern(phrases: List<String>): Regex = tailPattern(phrases, mediaNounGroup)

    private fun tailPattern(phrases: List<String>, tail: String): Regex {
        val alternatives = phrases.joinToString("|") { Regex.escape(it) }
        return Regex("""^($alternatives) $tail$""")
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
