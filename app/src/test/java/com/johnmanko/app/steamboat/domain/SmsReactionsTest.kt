package com.johnmanko.app.steamboat.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SmsReactionsTest {
    @Test
    fun classicTapbacksBecomeEmoji() {
        assertEquals(ParsedSmsReaction("👍", "See you at 5", ReactionAction.ADD), SmsReactions.parse("Liked \"See you at 5\""))
        assertEquals(ParsedSmsReaction("❤️", "See you at 5", ReactionAction.ADD), SmsReactions.parse("Loved \"See you at 5\""))
        assertEquals(ParsedSmsReaction("👎", "See you at 5", ReactionAction.ADD), SmsReactions.parse("Disliked \"See you at 5\""))
        assertEquals(ParsedSmsReaction("😂", "See you at 5", ReactionAction.ADD), SmsReactions.parse("Laughed at \"See you at 5\""))
        assertEquals(ParsedSmsReaction("‼️", "See you at 5", ReactionAction.ADD), SmsReactions.parse("Emphasized \"See you at 5\""))
        assertEquals(ParsedSmsReaction("❓", "See you at 5", ReactionAction.ADD), SmsReactions.parse("Questioned \"See you at 5\""))
    }

    @Test
    fun removingALikeClearsThatEmoji() {
        assertEquals(
            ParsedSmsReaction("👍", "See you at 5", ReactionAction.REMOVE),
            SmsReactions.parse("Removed a like from \"See you at 5\""),
        )
    }

    @Test
    fun emojiInTheTextIsKept() {
        assertEquals(
            ParsedSmsReaction("🔥", "See you at 5", ReactionAction.ADD),
            SmsReactions.parse("Reacted 🔥 to \"See you at 5\""),
        )
        assertEquals(
            ParsedSmsReaction("👍", "See you at 5", ReactionAction.ADD),
            SmsReactions.parse("👍 to \"See you at 5\""),
        )
    }

    @Test
    fun curlyQuotesAndAMissingQuoteStayPlain() {
        assertEquals(
            ParsedSmsReaction("👍", "See you at 5", ReactionAction.ADD),
            SmsReactions.parse("Liked “See you at 5”"),
        )
        assertNull(SmsReactions.parse("Liked an image"))
        assertNull(SmsReactions.parse("See you at 5"))
    }

    @Test
    fun theMostRecentExactMessageWins() {
        val older = ReactionCandidate(1L, "OK", 10L)
        val newer = ReactionCandidate(2L, "OK", 20L)
        assertEquals(newer, SmsReactions.matchingMessage(listOf(older, newer), "OK"))
    }

    @Test
    fun aShortenedQuoteMatchesTheFullMessage() {
        val message = ReactionCandidate(4L, "Saved you the last one.", 30L)
        assertEquals(message, SmsReactions.matchingMessage(listOf(message), "Saved you the last…"))
        assertEquals(message, SmsReactions.matchingMessage(listOf(message), "Saved you"))
    }

    @Test
    fun anOutgoingTapbackRoundTrips() {
        val text = SmsReactions.outgoingText("👍", "See you at 5", ReactionAction.ADD)
        assertEquals("Liked \"See you at 5\"", text)
        assertEquals(ParsedSmsReaction("👍", "See you at 5", ReactionAction.ADD), SmsReactions.parse(text!!))
        assertEquals(
            "Removed a heart from \"See you at 5\"",
            SmsReactions.outgoingText("❤️", "See you at 5", ReactionAction.REMOVE),
        )
        assertNull(SmsReactions.outgoingText("👍", "   ", ReactionAction.ADD))
        val custom = SmsReactions.outgoingText("🔥", "See you at 5", ReactionAction.ADD)
        assertEquals("Reacted 🔥 to \"See you at 5\"", custom)
        assertEquals(ParsedSmsReaction("🔥", "See you at 5", ReactionAction.ADD), SmsReactions.parse(custom!!))
        assertEquals(
            "Removed 🔥 from \"See you at 5\"",
            SmsReactions.outgoingText("🔥", "See you at 5", ReactionAction.REMOVE),
        )
        assertNull(SmsReactions.outgoingText("nope", "See you at 5", ReactionAction.ADD))
    }

    @Test
    fun aLongQuoteIsShortenedWithAnEllipsis() {
        val body = "a".repeat(140)
        val text = SmsReactions.outgoingText("😂", body, ReactionAction.ADD)
        assertEquals("Laughed at \"${"a".repeat(119)}…\"", text)
    }

    @Test
    fun anUnknownQuoteMatchesNothing() {
        val message = ReactionCandidate(4L, "Saved you the last one.", 30L)
        assertNull(SmsReactions.matchingMessage(listOf(message), "no such message"))
    }
}
