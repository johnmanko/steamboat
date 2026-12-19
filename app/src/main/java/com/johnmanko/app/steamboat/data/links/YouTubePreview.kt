package com.johnmanko.app.steamboat.data.links

import com.johnmanko.app.steamboat.ui.format.SocialPreview
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

private val videoId = Regex("""[A-Za-z0-9_-]{11}""")

/** The oEmbed request for a YouTube video, or null when [url] is not one. */
fun youtubeOEmbedUrl(url: String): String? {
    val watch = youtubeWatchUrl(url) ?: return null
    val encoded = URLEncoder.encode(watch, StandardCharsets.UTF_8)
    return "https://www.youtube.com/oembed?url=$encoded&format=json"
}

fun isYouTubeVideo(url: String): Boolean = youtubeOEmbedUrl(url) != null

/** Reads a title, author, thumbnail, or the first paragraph of embed HTML. */
fun parseOEmbed(json: String): SocialPreview? {
    val title = jsonString(json, "title")?.takeIf { it.isNotEmpty() }
    val author = jsonString(json, "author_name").orEmpty()
    val image = jsonString(json, "thumbnail_url")?.takeIf { it.startsWith("https://") }
    val text = jsonString(json, "html")?.let(::firstParagraph).orEmpty()
    val cardTitle = title ?: author.takeIf { it.isNotEmpty() } ?: text.takeIf { it.isNotEmpty() } ?: return null
    val description = if (title != null) author.ifEmpty { text } else text
    return SocialPreview(title = cardTitle, description = description, imageUrl = image)
}

/** Reads the title, channel, and thumbnail from a YouTube oEmbed document. */
fun parseYouTubeOEmbed(json: String): SocialPreview? {
    if (jsonString(json, "title").isNullOrEmpty()) return null
    return parseOEmbed(json)
}

private val paragraph = Regex("""<p\b[^>]*>(.*?)</p>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
private val tags = Regex("""<[^>]+>""")

private fun firstParagraph(html: String): String {
    val inner = paragraph.find(html)?.groupValues?.get(1) ?: return ""
    return tags.replace(inner, "")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&amp;", "&")
        .trim()
}

private fun youtubeWatchUrl(url: String): String? {
    val uri = runCatching { URI(url) }.getOrNull() ?: return null
    if (uri.scheme?.lowercase() != "http" && uri.scheme?.lowercase() != "https") return null
    val host = uri.host?.lowercase()?.removePrefix("www.") ?: return null
    val path = uri.path.orEmpty()
    val id = when (host) {
        "youtu.be" -> path.substringAfter('/').substringBefore('/')
        "youtube.com", "m.youtube.com", "music.youtube.com", "youtube-nocookie.com" -> when {
            path == "/watch" -> queryParam(uri, "v")
            path.startsWith("/shorts/") -> path.removePrefix("/shorts/").substringBefore('/')
            path.startsWith("/embed/") -> path.removePrefix("/embed/").substringBefore('/')
            path.startsWith("/live/") -> path.removePrefix("/live/").substringBefore('/')
            path.startsWith("/v/") -> path.removePrefix("/v/").substringBefore('/')
            else -> null
        }
        else -> null
    }
    val video = id?.takeIf { videoId.matches(it) } ?: return null
    return "https://www.youtube.com/watch?v=$video"
}

private fun queryParam(uri: URI, name: String): String? =
    uri.rawQuery?.split('&')?.firstNotNullOfOrNull { part ->
        val split = part.split('=', limit = 2)
        if (split.size == 2 && split[0] == name) split[1] else null
    }

private val jsonField = Regex(""""([A-Za-z0-9_]+)"\s*:\s*"((?:\\.|[^"\\])*)"""")

private fun jsonString(json: String, key: String): String? =
    jsonField.findAll(json).firstOrNull { it.groupValues[1] == key }?.let { unescapeJson(it.groupValues[2]) }

private fun unescapeJson(value: String): String {
    val out = StringBuilder()
    var index = 0
    while (index < value.length) {
        val char = value[index]
        if (char != '\\' || index + 1 >= value.length) {
            out.append(char)
            index++
            continue
        }
        when (val next = value[index + 1]) {
            '"', '\\', '/' -> {
                out.append(next)
                index += 2
            }
            'n' -> {
                out.append('\n')
                index += 2
            }
            'u' -> if (index + 6 <= value.length) {
                val code = value.substring(index + 2, index + 6).toIntOrNull(16)
                if (code != null) out.append(code.toChar())
                index += 6
            } else {
                index++
            }
            else -> {
                out.append(next)
                index += 2
            }
        }
    }
    return out.toString()
}
