package com.johnmanko.app.steamboat.ui.format

data class SocialPreview(
    val title: String,
    val description: String,
    val imageUrl: String?,
)

private val metaTag = Regex("""<meta\b[^>]*>""", RegexOption.IGNORE_CASE)
private val titleTag = Regex("""<title[^>]*>(.*?)</title>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
private val attribute = Regex("""([A-Za-z_:][-A-Za-z0-9_:.]*)\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s"'=<>`]+))""")

/** Reads a card from Open Graph or Twitter tags. A bare page title is not enough. */
fun parseOpenGraph(html: String): SocialPreview? {
    val title = metaContent(html, "og:title") ?: metaContent(html, "twitter:title")
    val description = metaContent(html, "og:description") ?: metaContent(html, "twitter:description")
    val image = metaContent(html, "og:image") ?: metaContent(html, "twitter:image")
    val cleanTitle = title?.takeIf { it.isNotEmpty() }
    val cleanDescription = description?.takeIf { it.isNotEmpty() }
    if (cleanTitle == null && cleanDescription == null) return null
    return SocialPreview(
        title = cleanTitle.orEmpty(),
        description = cleanDescription.orEmpty(),
        imageUrl = image?.takeIf { it.startsWith("http://") || it.startsWith("https://") },
    )
}

/** Reads a social card from Open Graph, Twitter, or the page title. */
fun parseSocialPreview(html: String): SocialPreview? {
    val title = metaContent(html, "og:title")
        ?: metaContent(html, "twitter:title")
        ?: titleTag.find(html)?.groupValues?.get(1)?.let(::decodeHtml)?.trim()?.lineSequence()?.firstOrNull()
    val description = metaContent(html, "og:description")
        ?: metaContent(html, "twitter:description")
        ?: metaContent(html, "description")
    val image = metaContent(html, "og:image") ?: metaContent(html, "twitter:image")
    val cleanTitle = title?.takeIf { it.isNotEmpty() }
    val cleanDescription = description?.takeIf { it.isNotEmpty() }
    if (cleanTitle == null && cleanDescription == null) return null
    return SocialPreview(
        title = cleanTitle.orEmpty(),
        description = cleanDescription.orEmpty(),
        imageUrl = image?.takeIf { it.startsWith("http://") || it.startsWith("https://") },
    )
}

private fun metaContent(html: String, key: String): String? {
    for (match in metaTag.findAll(html)) {
        val attrs = attributes(match.value)
        val name = attrs["property"] ?: attrs["name"] ?: continue
        if (!name.equals(key, ignoreCase = true)) continue
        return attrs["content"]?.takeIf { it.isNotEmpty() }
    }
    return null
}

private fun attributes(tag: String): Map<String, String> {
    val values = LinkedHashMap<String, String>()
    for (match in attribute.findAll(tag)) {
        val raw = match.groupValues.drop(2).firstOrNull { it.isNotEmpty() }.orEmpty()
        values[match.groupValues[1].lowercase()] = decodeHtml(raw).trim()
    }
    return values
}

private val numericEntity = Regex("""&#(x?[0-9a-fA-F]+);""")

private fun decodeHtml(value: String): String {
    val named = value
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&amp;", "&")
    return numericEntity.replace(named) { match ->
        val body = match.groupValues[1]
        val code = if (body.startsWith("x", ignoreCase = true)) body.drop(1).toInt(16) else body.toInt()
        if (code in 0..0x10FFFF) Character.toChars(code).concatToString() else match.value
    }
}
