package com.johnmanko.app.steamboat.data.links

import com.johnmanko.app.steamboat.ui.format.SocialPreview
import com.johnmanko.app.steamboat.ui.format.parseSocialPreview
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LinkPreviewClient {
    private val cache = ConcurrentHashMap<String, SocialPreview?>()

    fun peek(url: String): SocialPreview? = cache[url]

    suspend fun load(url: String): SocialPreview? = withContext(Dispatchers.IO) {
        if (cache.containsKey(url)) return@withContext cache[url]
        val preview = runCatching { fetch(url) }.getOrNull()
        cache[url] = preview
        preview
    }

    private fun fetch(url: String): SocialPreview? {
        val scheme = URI(url).scheme?.lowercase()
        if (scheme != "http" && scheme != "https") return null
        val connection = (URI(url).toURL().openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 6_000
            readTimeout = 6_000
            setRequestProperty("User-Agent", "Steamboat")
            setRequestProperty("Accept", "text/html")
        }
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
            parseSocialPreview(buffer.toString(Charsets.UTF_8.name()))
        }
    }

    private companion object {
        const val MAX_BYTES = 128 * 1024
    }
}
