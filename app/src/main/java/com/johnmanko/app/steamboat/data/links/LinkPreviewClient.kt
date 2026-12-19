package com.johnmanko.app.steamboat.data.links

import com.johnmanko.app.steamboat.ui.format.SocialPreview
import com.johnmanko.app.steamboat.ui.format.parseOpenGraph
import com.johnmanko.app.steamboat.ui.format.parseSocialPreview
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LinkPreviewClient {
    private val found = ConcurrentHashMap<String, SocialPreview>()
    private val empty = ConcurrentHashMap.newKeySet<String>()
    private val inflight = ConcurrentHashMap<String, CompletableDeferred<SocialPreview?>>()

    /**
     * Downloads [url] at most once per process. Returns null when the page has no card.
     * Throws when the request fails, so the caller can try again later.
     */
    suspend fun fetch(url: String): SocialPreview? = withContext(Dispatchers.IO) {
        found[url]?.let { return@withContext it }
        if (url in empty) return@withContext null
        val gate = CompletableDeferred<SocialPreview?>()
        val existing = inflight.putIfAbsent(url, gate)
        if (existing != null) return@withContext existing.await()
        try {
            val preview = download(url)
            if (preview == null) empty.add(url) else found[url] = preview
            gate.complete(preview)
            preview
        } catch (error: Throwable) {
            gate.completeExceptionally(error)
            throw error
        } finally {
            inflight.remove(url, gate)
        }
    }

    private fun download(url: String): SocialPreview? {
        when (val preview = silentPreview(url)) {
            is SilentPreview.OEmbed -> {
                val body = read(preview.endpoint, "application/json", missing = null) ?: return null
                return parseOEmbed(body)
            }
            is SilentPreview.OpenGraph -> {
                val body = read(preview.page, "text/html", missing = null) ?: return null
                return parseOpenGraph(body)
            }
            null -> Unit
        }
        val scheme = URI(url).scheme?.lowercase()
        if (scheme != "http" && scheme != "https") return null
        val body = read(url, "text/html", missing = { code -> throw IOException("HTTP $code") }) ?: return null
        return parseSocialPreview(body)
    }

    private fun read(url: String, accept: String, missing: ((Int) -> String?)?): String? {
        val connection = (URI(url).toURL().openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 6_000
            readTimeout = 6_000
            setRequestProperty("User-Agent", "Steamboat")
            setRequestProperty("Accept", accept)
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) return missing?.invoke(code)
            return connection.inputStream.use { input ->
                val buffer = ByteArrayOutputStream()
                val chunk = ByteArray(4096)
                var total = 0
                while (total < MAX_BYTES) {
                    val read = input.read(chunk)
                    if (read < 0) break
                    buffer.write(chunk, 0, read)
                    total += read
                }
                buffer.toString(Charsets.UTF_8.name())
            }
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val MAX_BYTES = 128 * 1024
    }
}
