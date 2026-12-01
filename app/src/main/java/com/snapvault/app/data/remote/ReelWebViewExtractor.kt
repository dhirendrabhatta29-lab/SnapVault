package com.snapvault.app.data.remote

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.Base64
import android.view.View
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import com.snapvault.app.data.local.LinkPlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

data class DeepLinkContent(
    val url: String,
    val title: String,
    val captionText: String,
    val thumbnailUrl: String?,
    val visualSnapshotBase64: String?,
    val platform: String
)

class ReelWebViewExtractor(private val context: Context) {
    private val http = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
    private val gson = Gson()

    suspend fun extractDeepContent(
        url: String,
        platform: String,
        fallbackPreview: LinkPreviewMetadata
    ): DeepLinkContent {
        // Tier 1: Official oEmbed for TikTok & YouTube (instant, rich caption + thumbnail)
        val oEmbed = fetchOEmbed(url, platform)
        if (oEmbed != null && oEmbed.title.isNotBlank()) {
            val resolvedThumb = oEmbed.thumbnailUrl ?: fallbackPreview.thumbnailUrl
            val thumbBase64 = resolvedThumb?.let { downloadImageAsBase64(it) }
            val caption = listOfNotNull(
                oEmbed.authorName?.takeIf { it.isNotBlank() }?.let { "Creator: $it" },
                oEmbed.title.takeIf { it.isNotBlank() },
                fallbackPreview.description.takeIf {
                    it.isNotBlank() && !it.equals(oEmbed.title, ignoreCase = true)
                }
            ).distinct().joinToString("\n")

            return DeepLinkContent(
                url = url,
                title = oEmbed.title,
                captionText = caption,
                thumbnailUrl = resolvedThumb,
                visualSnapshotBase64 = thumbBase64,
                platform = platform
            )
        }

        // Tier 2: Offscreen WebView DOM + visual snapshot for Instagram Reels & JS-heavy pages
        val webResult = withTimeoutOrNull(12_000L) {
            extractViaOffscreenWebView(url)
        }

        val ignoredTitles = setOf(
            "instagram",
            "log in • instagram",
            "login • instagram",
            "tiktok - make your day",
            "youtube"
        )
        val bestTitle = webResult?.title
            ?.takeIf { it.isNotBlank() && it.trim().lowercase() !in ignoredTitles }
            ?: fallbackPreview.title
        val bestCaption = webResult?.caption?.takeIf { it.isNotBlank() }
            ?: fallbackPreview.description
        val bestThumbUrl = webResult?.ogImage ?: fallbackPreview.thumbnailUrl
        val bestImageBase64 = bestThumbUrl?.let { downloadImageAsBase64(it) }
            ?: webResult?.snapshotBase64

        return DeepLinkContent(
            url = url,
            title = bestTitle,
            captionText = bestCaption,
            thumbnailUrl = bestThumbUrl,
            visualSnapshotBase64 = bestImageBase64,
            platform = platform
        )
    }

    private data class OEmbedResponse(
        val title: String = "",
        @SerializedName("author_name") val authorName: String? = null,
        @SerializedName("thumbnail_url") val thumbnailUrl: String? = null
    )

    private fun resolveFinalUrl(url: String): String {
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
                )
                .build()
            http.newCall(req).execute().use { res ->
                res.request.url.toString()
            }
        }.getOrDefault(url)
    }

    private suspend fun fetchOEmbed(url: String, platform: String): OEmbedResponse? =
        withContext(Dispatchers.IO) {
            val canonicalUrl = when (platform) {
                LinkPlatform.TIKTOK -> {
                    val lower = url.lowercase()
                    if ("vt.tiktok.com" in lower || "vm.tiktok.com" in lower || "tiktok.com/t/" in lower) {
                        resolveFinalUrl(url)
                    } else {
                        url
                    }
                }
                LinkPlatform.YOUTUBE -> {
                    val lower = url.lowercase()
                    if ("youtu.be/" in lower || "/shorts/" in lower) {
                        resolveFinalUrl(url)
                    } else {
                        url
                    }
                }
                else -> return@withContext null
            }
            val encoded = URLEncoder.encode(canonicalUrl, "UTF-8")
            val endpoint = when (platform) {
                LinkPlatform.TIKTOK -> "https://www.tiktok.com/oembed?url=$encoded"
                LinkPlatform.YOUTUBE -> "https://www.youtube.com/oembed?url=$encoded&format=json"
                else -> return@withContext null
            }
            runCatching {
                val req = Request.Builder()
                    .url(endpoint)
                    .header(
                        "User-Agent",
                        "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
                    )
                    .build()
                http.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) return@use null
                    val body = res.body?.string().orEmpty()
                    gson.fromJson(body, OEmbedResponse::class.java)
                }
            }.getOrNull()
        }

    private suspend fun downloadImageAsBase64(imageUrl: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url(imageUrl)
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
                )
                .build()
            http.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@use null
                val bytes = res.body?.bytes() ?: return@use null
                Base64.encodeToString(bytes, Base64.NO_WRAP)
            }
        }.getOrNull()
    }

    private data class WebExtraction(
        val title: String,
        val caption: String,
        val ogImage: String?,
        val snapshotBase64: String?
    )

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun extractViaOffscreenWebView(url: String): WebExtraction? =
        withContext(Dispatchers.Main) {
            val webView = WebView(context.applicationContext)
            try {
                val cookieManager = CookieManager.getInstance()
                cookieManager.setAcceptCookie(true)
                cookieManager.setAcceptThirdPartyCookies(webView, true)
                webView.settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    loadsImagesAutomatically = true
                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    userAgentString =
                        "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
                }

                val width = 540
                val height = 960
                webView.measure(
                    View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
                )
                webView.layout(0, 0, width, height)

                suspendCancellableCoroutine<Unit> { cont ->
                    webView.webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, loadedUrl: String?) {
                            if (cont.isActive) cont.resume(Unit)
                        }
                    }
                    webView.loadUrl(url)
                }

                // Allow JS caption/poster hydration
                delay(2_200L)

                val js = """
                    (function() {
                      var ogTitle = document.querySelector('meta[property="og:title"]')?.content || document.title || '';
                      var ogDesc = document.querySelector('meta[property="og:description"]')?.content || document.querySelector('meta[name="description"]')?.content || '';
                      var ogImg = document.querySelector('meta[property="og:image"]')?.content || document.querySelector('video')?.poster || '';
                      var bodyText = (document.body?.innerText || '').replace(/\s+/g, ' ').trim().slice(0, 1200);
                      return JSON.stringify({ title: ogTitle, desc: ogDesc, img: ogImg, body: bodyText });
                    })();
                """.trimIndent()

                val rawJson = suspendCancellableCoroutine<String> { cont ->
                    webView.evaluateJavascript(js) { value ->
                        if (cont.isActive) cont.resume(value.orEmpty())
                    }
                }

                val unescaped = runCatching { gson.fromJson(rawJson, String::class.java) }.getOrDefault(rawJson)
                val parsed = runCatching { gson.fromJson(unescaped, Map::class.java) }.getOrNull()

                val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                webView.draw(canvas)
                val out = ByteArrayOutputStream()
                bmp.compress(Bitmap.CompressFormat.JPEG, 78, out)
                bmp.recycle()
                val snapBase64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)

                val title = (parsed?.get("title") as? String).orEmpty()
                val desc = (parsed?.get("desc") as? String).orEmpty()
                val body = (parsed?.get("body") as? String).orEmpty()
                val img = (parsed?.get("img") as? String)?.takeIf { it.startsWith("http") }

                WebExtraction(
                    title = title,
                    caption = listOf(desc, body).filter { it.isNotBlank() }.distinct().joinToString("\n"),
                    ogImage = img,
                    snapshotBase64 = snapBase64
                )
            } catch (_: Throwable) {
                null
            } finally {
                webView.stopLoading()
                webView.destroy()
            }
        }
}
