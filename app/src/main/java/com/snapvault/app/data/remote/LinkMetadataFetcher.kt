package com.snapvault.app.data.remote

import com.snapvault.app.data.local.LinkPlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class LinkPreviewMetadata(
    val url: String,
    val title: String,
    val description: String,
    val thumbnailUrl: String?,
    val platform: String
)

/**
 * Extracts platform type and lightweight OpenGraph metadata (og:title, og:description, og:image)
 * when the user shares an Instagram Reel, TikTok, YouTube video, or web link into SnapVault.
 */
class LinkMetadataFetcher {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun detectPlatform(url: String): String {
        val lower = url.lowercase()
        return when {
            "instagram.com" in lower || "instagr.am" in lower -> LinkPlatform.INSTAGRAM
            "tiktok.com" in lower -> LinkPlatform.TIKTOK
            "youtube.com" in lower || "youtu.be" in lower -> LinkPlatform.YOUTUBE
            "twitter.com" in lower || "x.com" in lower -> LinkPlatform.X
            else -> LinkPlatform.WEB
        }
    }

    fun extractFirstUrl(rawSharedText: String): String? {
        val regex = Regex("""https?://[^\s]+""", RegexOption.IGNORE_CASE)
        return regex.find(rawSharedText)?.value?.trimEnd('.', ',', ')', ']')
    }

    suspend fun fetchMetadata(url: String, fallbackText: String = ""): LinkPreviewMetadata =
        withContext(Dispatchers.IO) {
            val platform = detectPlatform(url)
            var ogTitle = ""
            var ogDesc = ""
            var ogImage: String? = null

            runCatching {
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 Chrome/130.0 Mobile Safari/537.36")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val html = response.body?.string()?.take(60_000).orEmpty()
                        ogTitle = extractMeta(html, "og:title")
                            ?: extractHtmlTitle(html)
                            ?: ""
                        ogDesc = extractMeta(html, "og:description")
                            ?: extractMeta(html, "description")
                            ?: ""
                        ogImage = extractMeta(html, "og:image")
                    }
                }
            }

            val cleanTitle = ogTitle.ifBlank {
                fallbackText.replace(url, "").trim().take(80).ifBlank {
                    when (platform) {
                        LinkPlatform.INSTAGRAM -> "Instagram Reel / Post"
                        LinkPlatform.TIKTOK -> "TikTok Video"
                        LinkPlatform.YOUTUBE -> "YouTube Video"
                        LinkPlatform.X -> "X Post"
                        else -> url.removePrefix("https://").removePrefix("http://").take(60)
                    }
                }
            }

            LinkPreviewMetadata(
                url = url,
                title = decodeHtmlEntities(cleanTitle),
                description = decodeHtmlEntities(ogDesc.ifBlank { fallbackText.replace(url, "").trim() }),
                thumbnailUrl = ogImage,
                platform = platform
            )
        }

    private fun extractMeta(html: String, key: String): String? {
        val patterns = listOf(
            Regex("""<meta[^>]+(?:property|name)=["']$key["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
            Regex("""<meta[^>]+content=["']([^"']+)["'][^>]+(?:property|name)=["']$key["']""", RegexOption.IGNORE_CASE)
        )
        for (pattern in patterns) {
            val match = pattern.find(html)?.groupValues?.getOrNull(1)?.trim()
            if (!match.isNullOrBlank()) return match
        }
        return null
    }

    private fun extractHtmlTitle(html: String): String? {
        return Regex("""<title[^>]*>([^<]+)</title>""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)?.trim()
    }

    private fun decodeHtmlEntities(input: String): String {
        return input
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
    }
}
