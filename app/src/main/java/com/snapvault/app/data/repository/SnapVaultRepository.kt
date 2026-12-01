package com.snapvault.app.data.repository

import android.app.PendingIntent
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.snapvault.app.data.local.*
import com.snapvault.app.data.remote.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

data class KeyVerificationResult(
    val verified: Boolean,
    val message: String,
    val resolvedModel: String? = null
)

data class RadarRecommendation(
    val tmdbId: Int,
    val mediaType: String,
    val title: String,
    val year: String,
    val overview: String,
    val posterUrl: String?,
    val backdropUrl: String?,
    val rating: Double,
    val genres: List<String>,
    val basedOnTitle: String
)

data class TmdbCastMember(
    val id: Int,
    val name: String,
    val character: String,
    val profileUrl: String?
)

data class TmdbRichMovieDetails(
    val title: String,
    val tagline: String,
    val overview: String,
    val year: String,
    val runtimeLabel: String,
    val genresLabel: String,
    val rating: Double,
    val status: String,
    val directorOrCreator: String,
    val cast: List<TmdbCastMember>,
    val backdropUrl: String?,
    val posterUrl: String?
)

enum class CalendarSyncResult {
    DIRECT_SYNCED,
    OPENED_CALENDAR_APP,
    FAILED
}

class SnapVaultRepository(
    context: Context,
    private val db: SnapVaultDatabase,
    val apiKeyStore: ApiKeyStore,
    private val geminiApi: GeminiApiService,
    private val tmdbApi: TmdbApiService,
    private val linkFetcher: LinkMetadataFetcher,
    private val reelExtractor: ReelWebViewExtractor,
    private val mediaScanner: MediaStoreScanner,
    val calendarHelper: CalendarHelper
) {
    private val appContext = context.applicationContext

    val allScreenshots: Flow<List<ScreenshotEntity>> = db.screenshotDao().observeAll()
    val cleanerQueue: Flow<List<ScreenshotEntity>> = db.screenshotDao().observeCleanerQueue()
    val movies: Flow<List<MovieEntity>> = db.movieDao().observeAll()
    val listItems: Flow<List<ListItemEntity>> = db.listItemDao().observeAll()
    val calendarEvents: Flow<List<CalendarEventEntity>> = db.calendarEventDao().observeAll()
    val savedLinks: Flow<List<SavedLinkEntity>> = db.savedLinkDao().observeAll()

    /**
     * Verifies the Gemini API key by testing actual generateContent access and automatically
     * discovering a working Flash model for the user's key (preventing HTTP 404s).
     */
    suspend fun verifyGeminiKey(rawKey: String): KeyVerificationResult {
        val key = rawKey.trim()
        if (key.isBlank()) {
            apiKeyStore.setGeminiVerified(false)
            return KeyVerificationResult(false, "Enter a Gemini API key first")
        }

        // 1. Build prioritized list of candidate models (saved -> known Flash -> dynamically listed)
        val candidates = linkedSetOf<String>()
        candidates += apiKeyStore.getGeminiModel()
        candidates += GeminiApiService.FALLBACK_MODELS

        val listedResult = runCatching { geminiApi.listModels(apiKey = key) }
        listedResult.onFailure { err ->
            if (err is HttpException && (err.code() == 400 || err.code() == 401 || err.code() == 403)) {
                apiKeyStore.setGeminiVerified(false)
                return KeyVerificationResult(false, GeminiApiService.extractErrorMessage(err))
            }
        }
        listedResult.getOrNull()?.models.orEmpty()
            .filter { info ->
                val methods = info.supportedGenerationMethods.orEmpty()
                val name = info.name.orEmpty().lowercase()
                "generateContent" in methods && "flash" in name && "tts" !in name && "image" !in name
            }
            .sortedByDescending { it.name.orEmpty() }
            .forEach { info ->
                info.name?.removePrefix("models/")?.let { candidates += it }
            }

        // 2. Test generateContent with a tiny ping until a model succeeds
        val pingRequest = GeminiRequest(
            contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = "Reply OK")))),
            generationConfig = GeminiGenerationConfig(
                responseMimeType = "text/plain",
                responseSchema = null,
                temperature = 0.0,
                maxOutputTokens = 8
            )
        )

        var lastError = "No compatible Gemini Flash model responded"
        for (model in candidates.take(8)) {
            val attempt = runCatching {
                geminiApi.generateContent(
                    fullUrl = GeminiApiService.generateUrl(model),
                    apiKey = key,
                    request = pingRequest
                )
            }
            if (attempt.isSuccess) {
                apiKeyStore.saveGeminiKey(key)
                apiKeyStore.setGeminiVerified(true, model)
                return KeyVerificationResult(
                    verified = true,
                    message = "Verified • Active model: $model",
                    resolvedModel = model
                )
            } else {
                val err = attempt.exceptionOrNull()!!
                lastError = GeminiApiService.extractErrorMessage(err)
                // Stop immediately on auth errors (no point retrying other models)
                if (err is HttpException && (err.code() == 400 || err.code() == 401 || err.code() == 403)) {
                    break
                }
            }
        }

        apiKeyStore.setGeminiVerified(false)
        return KeyVerificationResult(false, lastError)
    }

    /**
     * Verifies the TMDb credential (supports both v3 API Key and v4 Read Access Token).
     */
    suspend fun verifyTmdbKey(rawKey: String): KeyVerificationResult {
        val key = rawKey.trim()
        if (key.isBlank()) {
            apiKeyStore.setTmdbVerified(false)
            return KeyVerificationResult(false, "Enter a TMDb API key or Read Access Token")
        }

        val (apiKey, bearer) = TmdbApiService.splitAuth(key)
        return runCatching {
            val res = tmdbApi.validateKey(apiKey = apiKey, bearer = bearer)
            if (res.success) {
                apiKeyStore.saveTmdbKey(key)
                apiKeyStore.setTmdbVerified(true)
                KeyVerificationResult(true, "Verified • TMDb connected")
            } else {
                apiKeyStore.setTmdbVerified(false)
                KeyVerificationResult(false, res.statusMessage ?: "TMDb rejected key")
            }
        }.getOrElse { err ->
            apiKeyStore.setTmdbVerified(false)
            val msg = if (err is HttpException) "HTTP ${err.code()}: Invalid TMDb key" else (err.localizedMessage ?: "Network error")
            KeyVerificationResult(false, msg)
        }
    }

    /**
     * Calls Gemini generateContent using the active model, automatically falling back
     * to other active Flash models if Google returns HTTP 404 on a deprecated model.
     */
    private suspend fun executeGeminiWithFallback(apiKey: String, request: GeminiRequest): GeminiResponse {
        val modelsToTry = linkedSetOf<String>().apply {
            add(apiKeyStore.getGeminiModel())
            addAll(GeminiApiService.FALLBACK_MODELS)
        }

        var lastException: Throwable? = null
        for (model in modelsToTry) {
            try {
                val response = geminiApi.generateContent(
                    fullUrl = GeminiApiService.generateUrl(model),
                    apiKey = apiKey,
                    request = request
                )
                if (model != apiKeyStore.getGeminiModel()) {
                    apiKeyStore.setGeminiModel(model)
                }
                return response
            } catch (e: HttpException) {
                lastException = e
                if (e.code() == 404) {
                    continue // try next model
                }
                throw IllegalStateException(GeminiApiService.extractErrorMessage(e), e)
            }
        }
        throw IllegalStateException(
            lastException?.let { GeminiApiService.extractErrorMessage(it) }
                ?: "No working Gemini model found. Verify your key in Settings."
        )
    }

    /**
     * Scans device screenshots folder into Room and runs Gemini analysis on newly discovered ones.
     */
    suspend fun syncAndAnalyzeScreenshots(maxToAnalyze: Int = 12): Result<Int> = runCatching {
        val deviceItems = mediaScanner.scanScreenshots(apiKeyStore.getSelectedFolders())
        for (item in deviceItems) {
            val existing = db.screenshotDao().findByMediaStoreId(item.mediaStoreId)
            if (existing == null) {
                db.screenshotDao().insert(
                    ScreenshotEntity(
                        mediaStoreId = item.mediaStoreId,
                        uriString = item.uri.toString(),
                        displayName = item.displayName,
                        dateAddedMillis = item.dateAddedMillis
                    )
                )
            }
        }

        val geminiKey = apiKeyStore.getGeminiApiKey()
        if (geminiKey.isBlank()) {
            return Result.success(0)
        }

        val pending = db.screenshotDao().getUnanalyzed().take(maxToAnalyze)
        var analyzedCount = 0
        for (shot in pending) {
            if (analyzeScreenshotInternal(shot, geminiKey)) {
                analyzedCount++
            }
        }
        analyzedCount
    }

    suspend fun analyzeSingleScreenshot(screenshot: ScreenshotEntity): Result<Unit> = runCatching {
        val geminiKey = apiKeyStore.getGeminiApiKey()
        require(geminiKey.isNotBlank()) { "Add your Gemini API key in Settings first." }
        analyzeScreenshotInternal(screenshot, geminiKey)
    }

    suspend fun ingestSharedImage(imageUri: Uri): Result<Unit> = runCatching {
        val persistedUriString = copySharedImageLocally(imageUri) ?: imageUri.toString()
        val existing = db.screenshotDao().findByUri(persistedUriString)
        val shot = existing ?: run {
            val entity = ScreenshotEntity(
                uriString = persistedUriString,
                displayName = "Shared_${System.currentTimeMillis()}.jpg",
                dateAddedMillis = System.currentTimeMillis()
            )
            val id = db.screenshotDao().insert(entity)
            entity.copy(id = id)
        }
        val geminiKey = apiKeyStore.getGeminiApiKey()
        if (geminiKey.isNotBlank()) {
            analyzeScreenshotInternal(shot, geminiKey)
        }
    }

    private fun copySharedImageLocally(imageUri: Uri): String? = runCatching {
        val dir = java.io.File(appContext.filesDir, "shared_imports").apply { mkdirs() }
        val uniqueSuffix = java.util.UUID.randomUUID().toString().take(6)
        val outFile = java.io.File(dir, "shared_${System.currentTimeMillis()}_$uniqueSuffix.jpg")
        appContext.contentResolver.openInputStream(imageUri)?.use { input ->
            outFile.outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: return null
        Uri.fromFile(outFile).toString()
    }.getOrNull()

    /**
     * Adds a shared link (Instagram Reel, TikTok, YouTube, etc.) to the Links Vault AND
     * runs Gemini + TMDb extraction so movies/shopping/todos/events join the unified data pool.
     */
    suspend fun ingestSharedLink(rawText: String): Result<SavedLinkEntity> = runCatching {
        val url = linkFetcher.extractFirstUrl(rawText) ?: rawText.trim()
        val existing = db.savedLinkDao().findByUrl(url)
        if (existing != null && existing.isAnalyzed) return@runCatching existing

        val preview = linkFetcher.fetchMetadata(url, rawText)
        val initial = existing ?: run {
            val entity = SavedLinkEntity(
                url = preview.url,
                title = preview.title,
                description = preview.description,
                thumbnailUrl = preview.thumbnailUrl,
                platform = preview.platform
            )
            val id = db.savedLinkDao().insert(entity)
            entity.copy(id = id)
        }

        val geminiKey = apiKeyStore.getGeminiApiKey()
        if (geminiKey.isBlank()) return@runCatching initial

        analyzeSavedLinkInternal(initial, geminiKey, rawText)
    }

    suspend fun analyzeSingleLink(link: SavedLinkEntity): Result<SavedLinkEntity> = runCatching {
        val geminiKey = apiKeyStore.getGeminiApiKey()
        require(geminiKey.isNotBlank()) { "Add your Gemini API key in Settings first." }
        analyzeSavedLinkInternal(link, geminiKey, forceRefreshMetadata = true)
    }

    private suspend fun analyzeSavedLinkInternal(
        link: SavedLinkEntity,
        geminiKey: String,
        rawText: String = "",
        forceRefreshMetadata: Boolean = false
    ): SavedLinkEntity {
        val basePreview = if (forceRefreshMetadata || link.thumbnailUrl.isNullOrBlank() || link.description.isBlank()) {
            runCatching { linkFetcher.fetchMetadata(link.url, rawText) }.getOrElse {
                LinkPreviewMetadata(
                    url = link.url,
                    title = link.title,
                    description = link.description,
                    thumbnailUrl = link.thumbnailUrl,
                    platform = link.platform
                )
            }
        } else {
            LinkPreviewMetadata(
                url = link.url,
                title = link.title,
                description = link.description,
                thumbnailUrl = link.thumbnailUrl,
                platform = link.platform
            )
        }

        val deep = runCatching {
            reelExtractor.extractDeepContent(link.url, link.platform, basePreview)
        }.getOrElse {
            DeepLinkContent(
                url = link.url,
                title = basePreview.title,
                captionText = basePreview.description,
                thumbnailUrl = basePreview.thumbnailUrl,
                visualSnapshotBase64 = null,
                platform = link.platform
            )
        }

        val title = deep.title.takeIf { it.isNotBlank() } ?: link.title
        val description = deep.captionText.takeIf { it.isNotBlank() } ?: link.description
        val thumbnailUrl = deep.thumbnailUrl ?: link.thumbnailUrl

        val contextText = buildString {
            appendLine("Platform: ${link.platform}")
            appendLine("URL: ${link.url}")
            appendLine("Title: $title")
            if (description.isNotBlank()) appendLine("Caption/Page Text: $description")
            if (rawText.isNotBlank() && rawText != link.url) appendLine("Shared text: $rawText")
        }

        val extracted = callGeminiTextOnly(geminiKey, contextText, deep.visualSnapshotBase64)
        val highlights = buildList {
            extracted.movies.forEach { add("Movie: ${it.title}") }
            extracted.shoppingItems.forEach { add("Buy: ${it.name}") }
            extracted.todoItems.forEach { add("To-Do: ${it.task}") }
            extracted.calendarEvents.forEach { add("Event: ${it.title}") }
        }

        val updated = link.copy(
            title = title,
            description = description.take(500),
            thumbnailUrl = thumbnailUrl,
            category = extracted.category,
            aiSummary = extracted.summary,
            extractedHighlightsCsv = highlights.joinToString(" • "),
            isAnalyzed = true
        )
        db.savedLinkDao().update(updated)
        persistExtractedDataPool(
            extracted = extracted,
            sourceType = "LINK",
            sourceLabel = updated.title,
            sourceImageUrl = updated.thumbnailUrl
        )
        return updated
    }

    private suspend fun analyzeScreenshotInternal(shot: ScreenshotEntity, geminiKey: String): Boolean {
        val base64 = mediaScanner.encodeImageToBase64(shot.uriString) ?: return false
        val nowIso = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)

        val request = GeminiRequest(
            contents = listOf(
                GeminiContent(
                    parts = listOf(
                        GeminiPart(text = GeminiExtractionSchema.buildPrompt(nowIso)),
                        GeminiPart(inlineData = GeminiInlineData(mimeType = "image/jpeg", data = base64))
                    )
                )
            ),
            generationConfig = GeminiGenerationConfig(
                responseMimeType = "application/json",
                responseSchema = GeminiExtractionSchema.schema()
            )
        )

        val response = executeGeminiWithFallback(geminiKey, request)
        val extracted = GeminiExtractionSchema.parseResponse(response)

        db.screenshotDao().update(
            shot.copy(
                category = extracted.category,
                summary = extracted.summary,
                extractedText = extracted.extractedText,
                tagsCsv = extracted.tags.joinToString(","),
                isAnalyzed = true
            )
        )

        persistExtractedDataPool(
            extracted = extracted,
            sourceType = "SCREENSHOT",
            sourceLabel = shot.displayName,
            sourceImageUrl = shot.uriString
        )
        return true
    }

    private suspend fun callGeminiTextOnly(
        geminiKey: String,
        contextText: String,
        visualSnapshotBase64: String? = null
    ): ExtractedSnapData {
        val nowIso = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
        val parts = buildList {
            add(GeminiPart(text = GeminiExtractionSchema.buildPrompt(nowIso, contextText)))
            if (!visualSnapshotBase64.isNullOrBlank()) {
                add(GeminiPart(inlineData = GeminiInlineData(mimeType = "image/jpeg", data = visualSnapshotBase64)))
            }
        }
        val request = GeminiRequest(
            contents = listOf(GeminiContent(parts = parts)),
            generationConfig = GeminiGenerationConfig(
                responseMimeType = "application/json",
                responseSchema = GeminiExtractionSchema.schema()
            )
        )
        val response = executeGeminiWithFallback(geminiKey, request)
        return GeminiExtractionSchema.parseResponse(response)
    }

    private suspend fun persistExtractedDataPool(
        extracted: ExtractedSnapData,
        sourceType: String,
        sourceLabel: String,
        sourceImageUrl: String? = null
    ) {
        val tmdbKey = apiKeyStore.getTmdbApiKey()
        val (tmdbApiKey, tmdbBearer) = if (tmdbKey.isNotBlank()) TmdbApiService.splitAuth(tmdbKey) else (null to null)

        // 1. Movies / TV Series -> enrich with TMDb poster, overview, rating, genres, release year
        for (m in extracted.movies) {
            val cleanTitle = m.title.trim()
            if (cleanTitle.isBlank()) continue
            if (db.movieDao().findByTitle(cleanTitle) != null) continue

            val tmdbMovie = if (tmdbKey.isNotBlank()) {
                runCatching {
                    tmdbApi.searchMovies(
                        query = cleanTitle,
                        apiKey = tmdbApiKey,
                        bearer = tmdbBearer,
                        year = m.year?.take(4)
                    ).results.firstOrNull()
                }.getOrNull()
            } else null

            val tmdbTv = if (tmdbMovie == null && tmdbKey.isNotBlank()) {
                runCatching {
                    tmdbApi.searchTv(
                        query = cleanTitle,
                        apiKey = tmdbApiKey,
                        bearer = tmdbBearer,
                        year = m.year?.take(4)
                    ).results.firstOrNull()
                }.getOrNull()
            } else null

            val entity = when {
                tmdbMovie != null -> MovieEntity(
                    tmdbId = tmdbMovie.id,
                    mediaType = "movie",
                    title = tmdbMovie.title,
                    year = tmdbMovie.releaseYear().ifBlank { m.year.orEmpty() },
                    overview = tmdbMovie.overview.orEmpty(),
                    posterUrl = tmdbMovie.fullPosterUrl(),
                    backdropUrl = tmdbMovie.fullBackdropUrl(),
                    rating = tmdbMovie.voteAverage,
                    genresCsv = TmdbGenreMapper.csvFor(tmdbMovie.genreIds),
                    sourceType = sourceType,
                    sourceLabel = sourceLabel
                )
                tmdbTv != null -> MovieEntity(
                    tmdbId = tmdbTv.id,
                    mediaType = "tv",
                    title = tmdbTv.name,
                    year = tmdbTv.releaseYear().ifBlank { m.year.orEmpty() },
                    overview = tmdbTv.overview.orEmpty(),
                    posterUrl = tmdbTv.fullPosterUrl(),
                    backdropUrl = tmdbTv.fullBackdropUrl(),
                    rating = tmdbTv.voteAverage,
                    genresCsv = TmdbGenreMapper.csvFor(tmdbTv.genreIds),
                    sourceType = sourceType,
                    sourceLabel = sourceLabel
                )
                else -> MovieEntity(
                    tmdbId = null,
                    mediaType = "movie",
                    title = cleanTitle,
                    year = m.year.orEmpty(),
                    sourceType = sourceType,
                    sourceLabel = sourceLabel
                )
            }
            db.movieDao().insert(entity)
        }

        // 2. Shopping items (cache product image locally so it survives screenshot deletion)
        val cachedShoppingImg = if (extracted.shoppingItems.isNotEmpty()) {
            cacheShoppingImageLocally(sourceImageUrl) ?: sourceImageUrl
        } else {
            sourceImageUrl
        }
        for (s in extracted.shoppingItems) {
            val name = s.name.trim()
            if (name.isBlank()) continue
            if (db.listItemDao().findDuplicate(ListType.SHOPPING, name) != null) continue
            db.listItemDao().insert(
                ListItemEntity(
                    listType = ListType.SHOPPING,
                    title = name,
                    details = s.storeOrNotes.orEmpty(),
                    priceOrDueHint = s.priceHint.orEmpty(),
                    imageUrl = cachedShoppingImg,
                    sourceType = sourceType,
                    sourceLabel = sourceLabel
                )
            )
        }

        // 3. To-Do items
        for (t in extracted.todoItems) {
            val task = t.task.trim()
            if (task.isBlank()) continue
            if (db.listItemDao().findDuplicate(ListType.TODO, task) != null) continue
            db.listItemDao().insert(
                ListItemEntity(
                    listType = ListType.TODO,
                    title = task,
                    priceOrDueHint = t.dueDateHint.orEmpty(),
                    sourceType = sourceType,
                    sourceLabel = sourceLabel
                )
            )
        }

        // 4. Calendar events (auto-syncs directly if permission already granted)
        for (e in extracted.calendarEvents) {
            val title = e.title.trim()
            val startMillis = CalendarHelper.parseIsoToMillis(e.startIso) ?: continue
            if (title.isBlank()) continue
            if (db.calendarEventDao().findDuplicate(title, startMillis) != null) continue

            val endMillis = CalendarHelper.parseIsoToMillis(e.endIso)
                ?: (startMillis + 60L * 60L * 1000L)

            val entity = CalendarEventEntity(
                title = title,
                description = e.description.orEmpty(),
                location = e.location.orEmpty(),
                startTimeMillis = startMillis,
                endTimeMillis = endMillis,
                sourceType = sourceType,
                sourceLabel = sourceLabel
            )
            val rowId = db.calendarEventDao().insert(entity)

            if (calendarHelper.hasCalendarWritePermission()) {
                val deviceId = calendarHelper.insertEventDirectly(entity)
                if (deviceId != null) {
                    db.calendarEventDao().markSynced(rowId, deviceId)
                }
            }
        }
    }

    // --- Cleaner actions ---

    suspend fun keepScreenshot(id: Long) = db.screenshotDao().markKept(id)

    fun prepareDeviceDeleteIntent(uriString: String): PendingIntent? =
        mediaScanner.createDeleteRequestOrDeleteDirectly(uriString)

    suspend fun confirmFileDeletedKeepData(id: Long) =
        db.screenshotDao().markFileDeletedKeepData(id)

    suspend fun undoKeep(id: Long) = db.screenshotDao().undoCleanerReview(id)

    suspend fun deleteScreenshotById(id: Long) = db.screenshotDao().deleteById(id)

    suspend fun clearAllTrashedScreenshots() = db.screenshotDao().clearAllTrashed()

    suspend fun listDeviceImageFolders(): List<String> = mediaScanner.listImageFolders()

    // --- Radar discovery (TMDb recommendations) ---

    suspend fun fetchRadarRecommendations(library: List<MovieEntity>): Result<List<RadarRecommendation>> = runCatching {
        val tmdbKey = apiKeyStore.getTmdbApiKey()
        require(tmdbKey.isNotBlank()) { "Add and verify your TMDb key in Settings to use Radar." }
        require(library.isNotEmpty()) { "Save at least one movie or show first to seed Radar." }

        val (apiKey, bearer) = TmdbApiService.splitAuth(tmdbKey)
        val savedTmdbIds = library.mapNotNull { it.tmdbId }.toSet()
        val savedTitles = library.map { it.title.trim().lowercase() }.toSet()

        val seeds = library.shuffled().take(5)

        val fetchedLists = coroutineScope {
            seeds.map { seed ->
                async {
                    var resolvedId = seed.tmdbId
                    var mediaType = seed.mediaType

                    if (resolvedId == null) {
                        val movieHit = runCatching {
                            tmdbApi.searchMovies(
                                query = seed.title,
                                apiKey = apiKey,
                                bearer = bearer,
                                year = seed.year.take(4).ifBlank { null }
                            ).results.firstOrNull()
                        }.getOrNull()
                        if (movieHit != null) {
                            resolvedId = movieHit.id
                            mediaType = "movie"
                        } else {
                            val tvHit = runCatching {
                                tmdbApi.searchTv(
                                    query = seed.title,
                                    apiKey = apiKey,
                                    bearer = bearer
                                ).results.firstOrNull()
                            }.getOrNull()
                            if (tvHit != null) {
                                resolvedId = tvHit.id
                                mediaType = "tv"
                            }
                        }
                    }

                    if (resolvedId == null) return@async emptyList<RadarRecommendation>()

                    if (mediaType.equals("tv", ignoreCase = true)) {
                        runCatching {
                            tmdbApi.getTvRecommendations(
                                seriesId = resolvedId,
                                apiKey = apiKey,
                                bearer = bearer
                            ).results.map { dto ->
                                RadarRecommendation(
                                    tmdbId = dto.id,
                                    mediaType = "tv",
                                    title = dto.name,
                                    year = dto.releaseYear(),
                                    overview = dto.overview.orEmpty(),
                                    posterUrl = dto.fullPosterUrl(),
                                    backdropUrl = dto.fullBackdropUrl(),
                                    rating = dto.voteAverage,
                                    genres = dto.genres().ifEmpty { listOf("Series") },
                                    basedOnTitle = seed.title
                                )
                            }
                        }.getOrDefault(emptyList())
                    } else {
                        runCatching {
                            tmdbApi.getMovieRecommendations(
                                movieId = resolvedId,
                                apiKey = apiKey,
                                bearer = bearer
                            ).results.map { dto ->
                                RadarRecommendation(
                                    tmdbId = dto.id,
                                    mediaType = "movie",
                                    title = dto.title,
                                    year = dto.releaseYear(),
                                    overview = dto.overview.orEmpty(),
                                    posterUrl = dto.fullPosterUrl(),
                                    backdropUrl = dto.fullBackdropUrl(),
                                    rating = dto.voteAverage,
                                    genres = dto.genres().ifEmpty { listOf("Featured") },
                                    basedOnTitle = seed.title
                                )
                            }
                        }.getOrDefault(emptyList())
                    }
                }
            }.awaitAll()
        }

        fetchedLists
            .flatten()
            .filter { rec ->
                rec.tmdbId !in savedTmdbIds &&
                    rec.title.trim().lowercase() !in savedTitles &&
                    !rec.posterUrl.isNullOrBlank()
            }
            .distinctBy { "${it.mediaType}_${it.tmdbId}" }
            .sortedByDescending { it.rating }
    }

    suspend fun saveRadarRecommendation(rec: RadarRecommendation): Result<Boolean> = runCatching {
        if (db.movieDao().findByTitle(rec.title) != null) return@runCatching false
        db.movieDao().insert(
            MovieEntity(
                tmdbId = rec.tmdbId,
                mediaType = rec.mediaType,
                title = rec.title,
                year = rec.year,
                overview = rec.overview,
                posterUrl = rec.posterUrl,
                backdropUrl = rec.backdropUrl,
                rating = rec.rating,
                genresCsv = rec.genres.joinToString(" • "),
                sourceType = "RADAR",
                sourceLabel = "Based on ${rec.basedOnTitle}"
            )
        )
        true
    }

    suspend fun fetchTmdbDetailsForMovie(movie: MovieEntity): Result<TmdbRichMovieDetails> = runCatching {
        val tmdbKey = apiKeyStore.getTmdbApiKey()
        require(tmdbKey.isNotBlank()) { "Add & verify your TMDb API key in Settings to load synopsis & cast." }
        val (apiKey, bearer) = TmdbApiService.splitAuth(tmdbKey)

        var resolvedId = movie.tmdbId
        var resolvedMediaType = movie.mediaType

        if (resolvedId == null) {
            val movieHit = runCatching {
                tmdbApi.searchMovies(
                    query = movie.title,
                    apiKey = apiKey,
                    bearer = bearer,
                    year = movie.year.take(4).ifBlank { null }
                ).results.firstOrNull()
            }.getOrNull()
            if (movieHit != null) {
                resolvedId = movieHit.id
                resolvedMediaType = "movie"
            } else {
                val tvHit = runCatching {
                    tmdbApi.searchTv(
                        query = movie.title,
                        apiKey = apiKey,
                        bearer = bearer,
                        year = movie.year.take(4).ifBlank { null }
                    ).results.firstOrNull()
                }.getOrNull()
                if (tvHit != null) {
                    resolvedId = tvHit.id
                    resolvedMediaType = "tv"
                }
            }
        }

        val id = resolvedId ?: error("No matching TMDb entry found for \"${movie.title}\".")

        if (resolvedMediaType == "tv") {
            val tv = tmdbApi.getTvDetails(seriesId = id, apiKey = apiKey, bearer = bearer)
            val seasonsText = tv.numberOfSeasons?.let { "$it Season${if (it == 1) "" else "s"}" }
            val episodesText = tv.numberOfEpisodes?.let { "$it Ep${if (it == 1) "" else "s"}" }
            val runtimeLabel = listOfNotNull(seasonsText, episodesText).joinToString(" • ")
            val creator = tv.createdBy.joinToString(", ") { it.name }.ifBlank {
                tv.credits?.crew?.firstOrNull { it.job == "Executive Producer" || it.job == "Director" }?.name.orEmpty()
            }
            val cast = tv.credits?.cast.orEmpty()
                .take(12)
                .map {
                    TmdbCastMember(
                        id = it.id,
                        name = it.name,
                        character = it.character.orEmpty(),
                        profileUrl = it.fullProfileUrl()
                    )
                }
            TmdbRichMovieDetails(
                title = tv.name.ifBlank { movie.title },
                tagline = tv.tagline.orEmpty(),
                overview = tv.overview.orEmpty().ifBlank { movie.overview },
                year = tv.firstAirDate?.take(4).orEmpty().ifBlank { movie.year },
                runtimeLabel = runtimeLabel.ifBlank { movie.runtimeOrEpisodes },
                genresLabel = tv.genres.joinToString(" • ") { it.name }.ifBlank { movie.genresCsv },
                rating = if (tv.voteAverage > 0.0) tv.voteAverage else movie.rating,
                status = tv.status.orEmpty(),
                directorOrCreator = creator,
                cast = cast,
                backdropUrl = tv.fullBackdropUrl() ?: movie.backdropUrl,
                posterUrl = tv.fullPosterUrl() ?: movie.posterUrl
            )
        } else {
            val details = tmdbApi.getMovieDetails(movieId = id, apiKey = apiKey, bearer = bearer)
            val runtimeLabel = details.runtime?.takeIf { it > 0 }?.let { mins ->
                val h = mins / 60
                val m = mins % 60
                if (h > 0) "${h}h ${m}m" else "${m}m"
            }.orEmpty()
            val director = details.credits?.crew.orEmpty()
                .filter { it.job.equals("Director", ignoreCase = true) }
                .joinToString(", ") { it.name }
            val cast = details.credits?.cast.orEmpty()
                .take(12)
                .map {
                    TmdbCastMember(
                        id = it.id,
                        name = it.name,
                        character = it.character.orEmpty(),
                        profileUrl = it.fullProfileUrl()
                    )
                }
            TmdbRichMovieDetails(
                title = details.title.ifBlank { movie.title },
                tagline = details.tagline.orEmpty(),
                overview = details.overview.orEmpty().ifBlank { movie.overview },
                year = details.releaseDate?.take(4).orEmpty().ifBlank { movie.year },
                runtimeLabel = runtimeLabel.ifBlank { movie.runtimeOrEpisodes },
                genresLabel = details.genres.joinToString(" • ") { it.name }.ifBlank { movie.genresCsv },
                rating = if (details.voteAverage > 0.0) details.voteAverage else movie.rating,
                status = details.status.orEmpty(),
                directorOrCreator = director,
                cast = cast,
                backdropUrl = details.fullBackdropUrl() ?: movie.backdropUrl,
                posterUrl = details.fullPosterUrl() ?: movie.posterUrl
            )
        }
    }

    // --- List, Movie, Link, Calendar mutations ---

    suspend fun toggleMovieWatched(id: Long, watched: Boolean) = db.movieDao().setWatched(id, watched)
    suspend fun deleteMovie(id: Long) = db.movieDao().deleteById(id)

    suspend fun addManualListItem(listType: String, title: String, hint: String) {
        if (title.isBlank()) return
        db.listItemDao().insert(
            ListItemEntity(
                listType = listType,
                title = title.trim(),
                priceOrDueHint = hint.trim(),
                sourceType = "MANUAL",
                sourceLabel = "Added manually"
            )
        )
    }

    suspend fun toggleListItem(id: Long, completed: Boolean) = db.listItemDao().setCompleted(id, completed)

    suspend fun deleteListItem(id: Long) {
        val existing = db.listItemDao().findById(id)
        db.listItemDao().deleteById(id)
        val img = existing?.imageUrl
        if (!img.isNullOrBlank() && isCachedShoppingImageUri(img)) {
            if (db.listItemDao().countByImageUrl(img, id) == 0) {
                Uri.parse(img).path?.let { runCatching { File(it).delete() } }
            }
        }
    }

    /**
     * Ensures all shopping items have a persistent cached copy in `filesDir/shopping_images`
     * so deleting device screenshots in Cleaner never breaks shopping product pictures.
     */
    suspend fun backfillShoppingImages() = withContext(Dispatchers.IO) {
        val items = db.listItemDao().getByType(ListType.SHOPPING)
        for (item in items) {
            val current = item.imageUrl?.takeIf { it.isNotBlank() }
            if (current != null && isCachedShoppingImageUri(current)) continue

            val rawSource = current ?: when (item.sourceType) {
                "SCREENSHOT" -> db.screenshotDao().findByDisplayName(item.sourceLabel)
                    ?.takeIf { !it.isFileDeleted }
                    ?.uriString
                "LINK" -> db.savedLinkDao().findByTitle(item.sourceLabel)?.thumbnailUrl
                else -> null
            }
            if (rawSource.isNullOrBlank()) continue

            val cached = cacheShoppingImageLocally(rawSource)
            if (!cached.isNullOrBlank() && cached != item.imageUrl) {
                db.listItemDao().updateImageUrl(item.id, cached)
            }
        }
    }

    /**
     * Caches any shopping images tied to [screenshot] before its MediaStore file is removed.
     */
    suspend fun ensureShoppingImagesCachedForScreenshot(screenshot: ScreenshotEntity) =
        withContext(Dispatchers.IO) {
            val items = db.listItemDao().getByType(ListType.SHOPPING)
            val matching = items.filter { item ->
                val img = item.imageUrl.orEmpty()
                (!isCachedShoppingImageUri(img)) && (
                    img == screenshot.uriString ||
                        (item.sourceType == "SCREENSHOT" && item.sourceLabel == screenshot.displayName)
                    )
            }
            if (matching.isEmpty()) return@withContext
            val cached = cacheShoppingImageLocally(screenshot.uriString) ?: return@withContext
            matching.forEach { item ->
                db.listItemDao().updateImageUrl(item.id, cached)
            }
        }

    private fun shoppingCacheDir(): File =
        File(appContext.filesDir, "shopping_images").apply { mkdirs() }

    private fun isCachedShoppingImageUri(uriString: String): Boolean {
        if (!uriString.startsWith("file://")) return false
        val path = Uri.parse(uriString).path ?: return false
        val cachePrefix = shoppingCacheDir().absolutePath
        return path.startsWith(cachePrefix) && File(path).exists()
    }

    private suspend fun cacheShoppingImageLocally(sourceUrl: String?): String? =
        withContext(Dispatchers.IO) {
            val raw = sourceUrl?.trim()?.takeIf { it.isNotBlank() } ?: return@withContext null
            if (isCachedShoppingImageUri(raw)) return@withContext raw

            val hash = MessageDigest.getInstance("SHA-256")
                .digest(raw.toByteArray())
                .joinToString("") { "%02x".format(it) }
                .take(20)
            val outFile = File(shoppingCacheDir(), "shop_$hash.jpg")
            if (outFile.exists() && outFile.length() > 0L) {
                return@withContext Uri.fromFile(outFile).toString()
            }

            runCatching {
                val bytes: ByteArray? = if (raw.startsWith("http://", ignoreCase = true) ||
                    raw.startsWith("https://", ignoreCase = true)
                ) {
                    val conn = (URL(raw).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 10_000
                        readTimeout = 10_000
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", "Mozilla/5.0")
                    }
                    try {
                        if (conn.responseCode in 200..299) {
                            conn.inputStream.use { it.readBytes() }
                        } else null
                    } finally {
                        conn.disconnect()
                    }
                } else {
                    val uri = Uri.parse(raw)
                    appContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                }

                if (bytes == null || bytes.isEmpty()) return@runCatching null

                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
                var sampleSize = 1
                while (maxDim / sampleSize > 1080) {
                    sampleSize *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
                if (bitmap != null) {
                    outFile.outputStream().use { out ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 86, out)
                    }
                    bitmap.recycle()
                } else {
                    outFile.writeBytes(bytes)
                }
                if (outFile.exists() && outFile.length() > 0L) {
                    Uri.fromFile(outFile).toString()
                } else null
            }.getOrNull()
        }

    suspend fun syncEventToCalendar(event: CalendarEventEntity): CalendarSyncResult {
        val deviceId = calendarHelper.insertEventDirectly(event)
        if (deviceId != null) {
            db.calendarEventDao().markSynced(event.id, deviceId)
            return CalendarSyncResult.DIRECT_SYNCED
        }
        val intent = calendarHelper.buildInsertCalendarIntent(event)
        val launched = runCatching {
            appContext.startActivity(intent)
            true
        }.getOrDefault(false)
        if (launched) {
            db.calendarEventDao().markSynced(event.id, null)
            return CalendarSyncResult.OPENED_CALENDAR_APP
        }
        return CalendarSyncResult.FAILED
    }

    suspend fun deleteCalendarEvent(id: Long) = db.calendarEventDao().deleteById(id)
    suspend fun deleteLink(id: Long) = db.savedLinkDao().deleteById(id)
}
