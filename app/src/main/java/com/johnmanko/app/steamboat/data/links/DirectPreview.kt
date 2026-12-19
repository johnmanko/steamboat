package com.johnmanko.app.steamboat.data.links

import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/** A preview that is requested as soon as the link is shown. */
sealed class SilentPreview {
    data class OEmbed(val endpoint: String) : SilentPreview()
    data class OpenGraph(val page: String) : SilentPreview()
}

fun silentPreview(url: String): SilentPreview? {
    youtubeOEmbedUrl(url)?.let { return SilentPreview.OEmbed(it) }
    xOEmbedUrl(url)?.let { return SilentPreview.OEmbed(it) }
    rumbleOEmbedUrl(url)?.let { return SilentPreview.OEmbed(it) }
    if (isOpenGraphHost(url)) return SilentPreview.OpenGraph(url)
    return null
}

fun isSilentPreview(url: String): Boolean = silentPreview(url) != null

fun xOEmbedUrl(url: String): String? {
    val status = xStatusUrl(url) ?: return null
    return "https://api.twitter.com/1/statuses/oembed.json?omit_script=true&url=${encode(status)}"
}

fun rumbleOEmbedUrl(url: String): String? {
    val uri = httpUri(url) ?: return null
    if (uri.host?.lowercase()?.removePrefix("www.") != "rumble.com") return null
    val path = uri.path.orEmpty()
    val video = path.startsWith("/v") && path.length > 2 && path[2].isLetterOrDigit()
    val embed = path.startsWith("/embed/") && path.removePrefix("/embed/").isNotEmpty()
    if (!video && !embed) return null
    return "https://rumble.com/api/Media/oembed.json?url=${encode(url.substringBefore('#'))}"
}

private fun xStatusUrl(url: String): String? {
    val uri = httpUri(url) ?: return null
    val host = uri.host?.lowercase()?.removePrefix("www.") ?: return null
    val path = uri.path.orEmpty()
    val web = Regex("""^/i/web/status/(\d+)""").find(path)
    if (web != null && host in xHosts) {
        return "https://x.com/i/web/status/${web.groupValues[1]}"
    }
    val status = Regex("""^/([^/]+)/status/(\d+)""").find(path) ?: return null
    if (host !in xHosts || status.groupValues[1] == "i") return null
    val site = if (host.endsWith("twitter.com")) "https://twitter.com" else "https://x.com"
    return "$site/${status.groupValues[1]}/status/${status.groupValues[2]}"
}

private val xHosts = setOf("x.com", "twitter.com", "mobile.x.com", "mobile.twitter.com")

private val openGraphHosts = setOf(
    "gab.com",
    "facebook.com",
    "m.facebook.com",
    "web.facebook.com",
    "mbasic.facebook.com",
    "fb.com",
    "fb.watch",
    "instagram.com",
    "m.instagram.com",
    "instagr.am",
)

private fun isOpenGraphHost(url: String): Boolean {
    val uri = httpUri(url) ?: return false
    val host = uri.host?.lowercase()?.removePrefix("www.") ?: return false
    return host in openGraphHosts
}

private fun httpUri(url: String): URI? {
    val uri = runCatching { URI(url) }.getOrNull() ?: return null
    val scheme = uri.scheme?.lowercase()
    if (scheme != "http" && scheme != "https") return null
    return uri
}

private fun encode(value: String): String = URLEncoder.encode(value, StandardCharsets.UTF_8)
