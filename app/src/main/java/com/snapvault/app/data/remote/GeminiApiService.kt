package com.snapvault.app.data.remote

import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Url
import java.util.concurrent.TimeUnit

interface GeminiApiService {
    @POST
    suspend fun generateContent(
        @Url fullUrl: String,
        @Header("x-goog-api-key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse

    @GET("v1beta/models")
    suspend fun listModels(
        @Header("x-goog-api-key") apiKey: String
    ): GeminiModelsResponse

    companion object {
        const val BASE_URL = "https://generativelanguage.googleapis.com/"

        // Ordered by Gemini 3.x priority with 2.5 legacy fallback
        val FALLBACK_MODELS = listOf(
            "gemini-3.8-flash",
            "gemini-3.6-flash",
            "gemini-3.5-flash-lite",
            "gemini-3.1-flash-lite",
            "gemini-2.5-flash-lite"
        )

        fun generateUrl(model: String): String {
            val clean = model.trim().removePrefix("models/")
            return "${BASE_URL}v1beta/models/$clean:generateContent"
        }

        fun extractErrorMessage(throwable: Throwable): String {
            if (throwable is HttpException) {
                val code = throwable.code()
                val rawBody = runCatching { throwable.response()?.errorBody()?.string() }.getOrNull()
                val parsedMsg = rawBody?.let {
                    runCatching {
                        Gson().fromJson(it, GeminiErrorEnvelope::class.java)?.error?.message
                    }.getOrNull()
                }
                return when {
                    !parsedMsg.isNullOrBlank() -> "HTTP $code: $parsedMsg"
                    code == 404 -> "HTTP 404: Model not found for this API key"
                    code == 400 || code == 401 || code == 403 -> "HTTP $code: Invalid or unauthorized API key"
                    else -> "HTTP $code"
                }
            }
            return throwable.localizedMessage ?: "Network error"
        }

        fun create(): GeminiApiService {
            val client = OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(GeminiApiService::class.java)
        }
    }
}

data class GeminiErrorEnvelope(
    val error: GeminiErrorDetail? = null
)

data class GeminiErrorDetail(
    val code: Int? = null,
    val message: String? = null,
    val status: String? = null
)

data class GeminiModelsResponse(
    val models: List<GeminiModelInfo>? = null
)

data class GeminiModelInfo(
    val name: String? = null,
    val supportedGenerationMethods: List<String>? = null
)

data class GeminiRequest(
    val contents: List<GeminiContent>,
    val generationConfig: GeminiGenerationConfig? = null
)

data class GeminiContent(
    val role: String = "user",
    val parts: List<GeminiPart>
)

data class GeminiPart(
    val text: String? = null,
    @SerializedName("inlineData") val inlineData: GeminiInlineData? = null
)

data class GeminiInlineData(
    val mimeType: String,
    val data: String
)

data class GeminiGenerationConfig(
    val responseMimeType: String? = "application/json",
    val responseSchema: Map<String, Any>? = null,
    val temperature: Double? = 0.2,
    val maxOutputTokens: Int? = null
)

data class GeminiResponse(
    val candidates: List<GeminiCandidate>? = null
)

data class GeminiCandidate(
    val content: GeminiCandidateContent? = null
)

data class GeminiCandidateContent(
    val parts: List<GeminiTextPart>? = null
)

data class GeminiTextPart(
    val text: String? = null
)

/**
 * Structured extraction payload returned by Gemini for every screenshot or shared link.
 */
data class ExtractedSnapData(
    val category: String = "OTHER",
    val summary: String = "",
    val extractedText: String = "",
    val tags: List<String> = emptyList(),
    val movies: List<ExtractedMovie> = emptyList(),
    val shoppingItems: List<ExtractedShoppingItem> = emptyList(),
    val todoItems: List<ExtractedTodoItem> = emptyList(),
    val calendarEvents: List<ExtractedEvent> = emptyList()
)

data class ExtractedMovie(
    val title: String = "",
    val year: String? = null,
    val mediaType: String? = null
)

data class ExtractedShoppingItem(
    val name: String = "",
    val priceHint: String? = null,
    val storeOrNotes: String? = null
)

data class ExtractedTodoItem(
    val task: String = "",
    val dueDateHint: String? = null
)

data class ExtractedEvent(
    val title: String = "",
    val startIso: String = "",
    val endIso: String? = null,
    val location: String? = null,
    val description: String? = null
)

object GeminiExtractionSchema {
    private val gson = Gson()

    fun buildPrompt(currentIsoDate: String, extraContext: String? = null): String {
        val contextBlock = if (!extraContext.isNullOrBlank()) {
            "\nAdditional shared link/text context:\n$extraContext\n"
        } else {
            ""
        }
        return """
            You are SnapVault, an AI assistant that organizes a user's Android screenshots and shared links (Instagram Reels, TikToks, chats, shopping pages, flyers, etc.).
            Current date/time reference: $currentIsoDate.
            $contextBlock
            Carefully read all visible text and visual clues. Then:
            1. Pick the single best category from: MOVIES, SHOPPING, CHATS, TODOS, EVENTS, LINKS, OTHER.
            2. Write a crisp 1-2 sentence summary of what this item is.
            3. Extract key visible text (OCR) and up to 5 short searchable tags.
            4. If any movies, TV series, or anime are mentioned or shown (e.g. from an Instagram Reel recommendation, poster, or chat), list each clean title, release year if known, and set `mediaType` to `MOVIE`, `SERIES`, or `ANIME` in `movies`.
            5. If any products/things to buy are shown, list them in `shoppingItems`.
            6. If any actionable tasks/reminders appear, list them in `todoItems`.
            7. If any dates, deadlines, appointments, concerts, releases, or meetings are detected, list them in `calendarEvents` using ISO-8601 format (`yyyy-MM-dd'T'HH:mm:ss`, e.g. `2026-12-05T19:00:00`). Resolve relative dates like "next Friday" using the current date reference.
            Return ONLY valid JSON matching the schema. Leave arrays empty if none apply.
        """.trimIndent()
    }

    fun schema(): Map<String, Any> = mapOf(
        "type" to "OBJECT",
        "properties" to mapOf(
            "category" to mapOf(
                "type" to "STRING",
                "enum" to listOf("MOVIES", "SHOPPING", "CHATS", "TODOS", "EVENTS", "LINKS", "OTHER")
            ),
            "summary" to mapOf("type" to "STRING"),
            "extractedText" to mapOf("type" to "STRING"),
            "tags" to mapOf(
                "type" to "ARRAY",
                "items" to mapOf("type" to "STRING")
            ),
            "movies" to mapOf(
                "type" to "ARRAY",
                "items" to mapOf(
                    "type" to "OBJECT",
                    "properties" to mapOf(
                        "title" to mapOf("type" to "STRING"),
                        "year" to mapOf("type" to "STRING", "nullable" to true),
                        "mediaType" to mapOf(
                            "type" to "STRING",
                            "enum" to listOf("MOVIE", "SERIES", "ANIME"),
                            "nullable" to true
                        )
                    ),
                    "required" to listOf("title")
                )
            ),
            "shoppingItems" to mapOf(
                "type" to "ARRAY",
                "items" to mapOf(
                    "type" to "OBJECT",
                    "properties" to mapOf(
                        "name" to mapOf("type" to "STRING"),
                        "priceHint" to mapOf("type" to "STRING", "nullable" to true),
                        "storeOrNotes" to mapOf("type" to "STRING", "nullable" to true)
                    ),
                    "required" to listOf("name")
                )
            ),
            "todoItems" to mapOf(
                "type" to "ARRAY",
                "items" to mapOf(
                    "type" to "OBJECT",
                    "properties" to mapOf(
                        "task" to mapOf("type" to "STRING"),
                        "dueDateHint" to mapOf("type" to "STRING", "nullable" to true)
                    ),
                    "required" to listOf("task")
                )
            ),
            "calendarEvents" to mapOf(
                "type" to "ARRAY",
                "items" to mapOf(
                    "type" to "OBJECT",
                    "properties" to mapOf(
                        "title" to mapOf("type" to "STRING"),
                        "startIso" to mapOf("type" to "STRING"),
                        "endIso" to mapOf("type" to "STRING", "nullable" to true),
                        "location" to mapOf("type" to "STRING", "nullable" to true),
                        "description" to mapOf("type" to "STRING", "nullable" to true)
                    ),
                    "required" to listOf("title", "startIso")
                )
            )
        ),
        "required" to listOf("category", "summary", "extractedText", "tags", "movies", "shoppingItems", "todoItems", "calendarEvents")
    )

    fun parseResponse(response: GeminiResponse): ExtractedSnapData {
        val raw = response.candidates
            ?.firstOrNull()
            ?.content
            ?.parts
            ?.firstOrNull()
            ?.text
            ?.trim()
            .orEmpty()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        return if (raw.isBlank()) {
            ExtractedSnapData()
        } else {
            runCatching { gson.fromJson(raw, ExtractedSnapData::class.java) }
                .getOrElse { ExtractedSnapData(summary = raw.take(240)) }
        }
    }
}
