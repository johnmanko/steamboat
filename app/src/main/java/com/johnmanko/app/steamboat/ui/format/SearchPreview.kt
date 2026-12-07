package com.johnmanko.app.steamboat.ui.format

data class SearchPreview(
    val message: TextExcerpt,
    val note: TextExcerpt?,
)

/** One search row: the message text and, when present, its note. */
fun searchPreview(body: String, note: String, query: String, mediaLabel: String? = null): SearchPreview {
    val messageText = body.ifBlank { mediaLabel.orEmpty() }
    val trimmed = note.trim()
    return SearchPreview(
        message = textExcerpt(messageText, query),
        note = if (trimmed.isEmpty()) null else textExcerpt(trimmed, query),
    )
}
