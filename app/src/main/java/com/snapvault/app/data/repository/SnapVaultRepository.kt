package com.snapvault.app.data.repository

import android.app.PendingIntent
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.snapvault.app.data.local.*
import com.snapvault.app.data.remote.*
import kotlinx.coroutines.flow.Flow
import retrofit2.HttpException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

data class KeyVerificationResult(
    val verified: Boolean,
    val message: String,
    val resolvedModel: String? = null
)

class SnapVaultRepository(
    context: Context,
    private val db: SnapVaultDatabase,
    val apiKeyStore: ApiKeyStore,
    private val geminiApi: GeminiApiService,
    private val tmdbApi: TmdbApiService,
    private val aniListApi: AniListApiService,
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

    suspend fun listDeviceImageFolders(): List<String> = mediaScanner.listDeviceImageFolders()

    /**
     * Scans configured device image folders into Room and runs Gemini analysis on newly discovered ones.
     */
    suspend fun syncAndAnalyzeScreenshots(maxToAnalyze: Int = 12): Result<Int> = runCatching {
        val deviceItems = mediaScanner.scanScreenshots(selectedFolders = apiKeyStore.getScanFolders())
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

        val pendingShots = db.screenshotDao().getUnanalyzed().take(maxToAnalyze)
        var analyzedCount = 0
        for (shot in pendingShots) {
            if (analyzeScreenshotInternal(shot, geminiKey)) {
                analyzedCount++
            }
        }

        val pendingLinks = db.savedLinkDao().getUnanalyzed().take(maxToAnalyze)
        for (link in pendingLinks) {
            val synced = runCatching { analyzeSavedLinkInternal(link, geminiKey) }.isSuccess
            if (synced) analyzedCount++
        }
        analyzedCount
    }

    suspend fun rescanAllScreenshots(maxToAnalyze: Int = 50): Result<Int> = runCatching {
        db.screenshotDao().resetAllAnalysisStatus()
        db.savedLinkDao().resetAllAnalysisStatus()
        syncAndAnalyzeScreenshots(maxToAnalyze).getOrThrow()
    }

    suspend fun analyzeSingleScreenshot(screenshot: ScreenshotEntity): Result<Unit> = runCatching {
        val geminiKey = apiKeyStore.getGeminiApiKey()
        require(geminiKey.isNotBlank()) { "Add your Gemini API key in Settings first." }
        analyzeScreenshotInternal(screenshot, geminiKey)
    }

    suspend fun ingestPickedPhotos(uris: List<Uri>): Result<Int> = runCatching {
        val geminiKey = apiKeyStore.getGeminiApiKey()
        var importedCount = 0
        for (uri in uris) {
            val uriString = uri.toString()
            if (db.screenshotDao().findByUri(uriString) != null) continue

            val displayName = queryDisplayName(uri)
                ?.takeIf { it.isNotBlank() }
                ?: "Photo_${System.currentTimeMillis()}.jpg"

            val entity = ScreenshotEntity(
                uriString = uriString,
                displayName = displayName,
                dateAddedMillis = System.currentTimeMillis()
            )
            val id = db.screenshotDao().insert(entity)
            val inserted = entity.copy(id = id)

            if (geminiKey.isNotBlank()) {
                if (analyzeScreenshotInternal(inserted, geminiKey)) {
                    importedCount++
                }
            } else {
                importedCount++
            }
        }
        importedCount
    }

    private fun queryDisplayName(uri: Uri): String? = runCatching {
        appContext.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index) else null
            } else null
        }
    }.getOrNull()

    suspend fun ingestSharedImage(imageUri: Uri): Result<Unit> = runCatching {
        val uriString = imageUri.toString()
        val existing = db.screenshotDao().findByUri(uriString)
        val shot = existing ?: run {
            val entity = ScreenshotEntity(
                uriString = uriString,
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
            extracted.movies.forEach { add("${it.mediaType ?: "Movie"}: ${it.title}") }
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
            sourceLabel = updated.title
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
            sourceLabel = shot.displayName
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
        sourceLabel: String
    ) {
        val tmdbKey = apiKeyStore.getTmdbApiKey()
        val (tmdbApiKey, tmdbBearer) = if (tmdbKey.isNotBlank()) TmdbApiService.splitAuth(tmdbKey) else (null to null)

        // 1. Movies, Series & Anime -> route to AniList or TMDb Search + Details
        for (m in extracted.movies) {
            val cleanTitle = m.title.trim()
            if (cleanTitle.isBlank()) continue
            if (db.movieDao().findByTitle(cleanTitle) != null) continue

            val normalizedType = when (m.mediaType?.uppercase()) {
                MediaType.ANIME -> MediaType.ANIME
                MediaType.SERIES, "TV", "TV_SHOW", "SHOW" -> MediaType.SERIES
                else -> MediaType.MOVIE
            }

            val enriched: MovieEntity = when (normalizedType) {
                MediaType.ANIME -> enrichAnime(
                    cleanTitle = cleanTitle,
                    yearHint = m.year,
                    tmdbKey = tmdbKey,
                    tmdbApiKey = tmdbApiKey,
                    tmdbBearer = tmdbBearer,
                    sourceType = sourceType,
                    sourceLabel = sourceLabel
                )
                MediaType.SERIES -> enrichSeries(
                    cleanTitle = cleanTitle,
                    yearHint = m.year,
                    tmdbKey = tmdbKey,
                    tmdbApiKey = tmdbApiKey,
                    tmdbBearer = tmdbBearer,
                    sourceType = sourceType,
                    sourceLabel = sourceLabel
                )
                else -> enrichMovie(
                    cleanTitle = cleanTitle,
                    yearHint = m.year,
                    tmdbKey = tmdbKey,
                    tmdbApiKey = tmdbApiKey,
                    tmdbBearer = tmdbBearer,
                    sourceType = sourceType,
                    sourceLabel = sourceLabel
                )
            }

            if (enriched.title != cleanTitle && db.movieDao().findByTitle(enriched.title) != null) {
                continue
            }
            db.movieDao().insert(enriched)
        }

        // 2. Shopping items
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

    private suspend fun enrichAnime(
        cleanTitle: String,
        yearHint: String?,
        tmdbKey: String,
        tmdbApiKey: String?,
        tmdbBearer: String?,
        sourceType: String,
        sourceLabel: String
    ): MovieEntity {
        val aniListMedia = runCatching {
            aniListApi.query(AniListApiService.buildSearchRequest(cleanTitle)).data?.Media
        }.getOrNull()

        if (aniListMedia != null) {
            val resolvedTitle = aniListMedia.displayTitle().ifBlank { cleanTitle }
            val runtimeStr = aniListMedia.episodes?.takeIf { it > 0 }?.let { "$it eps" }.orEmpty()
            return MovieEntity(
                tmdbId = aniListMedia.id,
                title = resolvedTitle,
                mediaType = MediaType.ANIME,
                year = aniListMedia.seasonYear?.toString() ?: yearHint.orEmpty(),
                overview = aniListMedia.cleanOverview(),
                posterUrl = aniListMedia.coverImage?.extraLarge ?: aniListMedia.coverImage?.large,
                backdropUrl = aniListMedia.bannerImage,
                rating = aniListMedia.ratingOutOfTen(),
                genresCsv = aniListMedia.genres.orEmpty().joinToString(" • "),
                runtimeOrEpisodes = runtimeStr,
                status = aniListMedia.status.orEmpty(),
                tagline = aniListMedia.studioName(),
                externalUrl = aniListMedia.siteUrl.orEmpty(),
                sourceType = sourceType,
                sourceLabel = sourceLabel
            )
        }

        // Fallback to TMDb TV search if AniList had no match
        return enrichSeries(
            cleanTitle = cleanTitle,
            yearHint = yearHint,
            tmdbKey = tmdbKey,
            tmdbApiKey = tmdbApiKey,
            tmdbBearer = tmdbBearer,
            sourceType = sourceType,
            sourceLabel = sourceLabel,
            overrideMediaType = MediaType.ANIME
        )
    }

    private suspend fun enrichSeries(
        cleanTitle: String,
        yearHint: String?,
        tmdbKey: String,
        tmdbApiKey: String?,
        tmdbBearer: String?,
        sourceType: String,
        sourceLabel: String,
        overrideMediaType: String = MediaType.SERIES
    ): MovieEntity {
        val tvMatch = if (tmdbKey.isNotBlank()) {
            runCatching {
                tmdbApi.searchTv(
                    query = cleanTitle,
                    apiKey = tmdbApiKey,
                    bearer = tmdbBearer,
                    year = yearHint?.take(4)
                ).results.firstOrNull()
            }.getOrNull()
        } else null

        val details = if (tvMatch != null && tmdbKey.isNotBlank()) {
            runCatching {
                tmdbApi.getTvDetails(
                    seriesId = tvMatch.id,
                    apiKey = tmdbApiKey,
                    bearer = tmdbBearer
                )
            }.getOrNull()
        } else null

        val seasonsEps = details?.let {
            listOfNotNull(
                it.numberOfSeasons?.takeIf { s -> s > 0 }?.let { s -> "${s}S" },
                it.numberOfEpisodes?.takeIf { e -> e > 0 }?.let { e -> "${e}E" }
            ).joinToString(" ")
        }.orEmpty()

        return MovieEntity(
            tmdbId = tvMatch?.id,
            title = tvMatch?.name ?: cleanTitle,
            mediaType = overrideMediaType,
            year = tvMatch?.releaseYear()?.ifBlank { yearHint.orEmpty() } ?: yearHint.orEmpty(),
            overview = tvMatch?.overview.orEmpty(),
            posterUrl = tvMatch?.fullPosterUrl(),
            backdropUrl = tvMatch?.fullBackdropUrl(),
            rating = tvMatch?.voteAverage ?: 0.0,
            genresCsv = details?.genres.orEmpty().joinToString(" • ") { it.name },
            runtimeOrEpisodes = seasonsEps,
            status = details?.status.orEmpty(),
            tagline = details?.tagline.orEmpty(),
            externalUrl = tvMatch?.id?.let { "https://www.themoviedb.org/tv/$it" }.orEmpty(),
            sourceType = sourceType,
            sourceLabel = sourceLabel
        )
    }

    private suspend fun enrichMovie(
        cleanTitle: String,
        yearHint: String?,
        tmdbKey: String,
        tmdbApiKey: String?,
        tmdbBearer: String?,
        sourceType: String,
        sourceLabel: String
    ): MovieEntity {
        val movieMatch = if (tmdbKey.isNotBlank()) {
            runCatching {
                tmdbApi.searchMovies(
                    query = cleanTitle,
                    apiKey = tmdbApiKey,
                    bearer = tmdbBearer,
                    year = yearHint?.take(4)
                ).results.firstOrNull()
            }.getOrNull()
        } else null

        val details = if (movieMatch != null && tmdbKey.isNotBlank()) {
            runCatching {
                tmdbApi.getMovieDetails(
                    movieId = movieMatch.id,
                    apiKey = tmdbApiKey,
                    bearer = tmdbBearer
                )
            }.getOrNull()
        } else null

        val runtimeStr = details?.runtime?.takeIf { it > 0 }?.let { "${it}m" }.orEmpty()

        return MovieEntity(
            tmdbId = movieMatch?.id,
            title = movieMatch?.title ?: cleanTitle,
            mediaType = MediaType.MOVIE,
            year = movieMatch?.releaseYear()?.ifBlank { yearHint.orEmpty() } ?: yearHint.orEmpty(),
            overview = movieMatch?.overview.orEmpty(),
            posterUrl = movieMatch?.fullPosterUrl(),
            backdropUrl = movieMatch?.fullBackdropUrl(),
            rating = movieMatch?.voteAverage ?: 0.0,
            genresCsv = details?.genres.orEmpty().joinToString(" • ") { it.name },
            runtimeOrEpisodes = runtimeStr,
            status = details?.status.orEmpty(),
            tagline = details?.tagline.orEmpty(),
            externalUrl = movieMatch?.id?.let { "https://www.themoviedb.org/movie/$it" }.orEmpty(),
            sourceType = sourceType,
            sourceLabel = sourceLabel
        )
    }

    // --- Cleaner actions ---

    suspend fun keepScreenshot(id: Long) = db.screenshotDao().markKept(id)

    fun prepareDeviceDeleteIntent(uriString: String): PendingIntent? =
        mediaScanner.trashScreenshot(uriString)

    suspend fun confirmFileDeletedKeepData(id: Long) =
        db.screenshotDao().markFileDeletedKeepData(id)

    suspend fun undoKeep(id: Long) = db.screenshotDao().undoCleanerReview(id)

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
    suspend fun deleteListItem(id: Long) = db.listItemDao().deleteById(id)

    suspend fun syncEventToCalendar(event: CalendarEventEntity) {
        val deviceId = calendarHelper.insertEventDirectly(event)
        if (deviceId != null) {
            db.calendarEventDao().markSynced(event.id, deviceId)
        } else {
            val intent = calendarHelper.buildInsertCalendarIntent(event)
            appContext.startActivity(intent)
            db.calendarEventDao().markSynced(event.id, null)
        }
    }

    suspend fun deleteCalendarEvent(id: Long) = db.calendarEventDao().deleteById(id)
    suspend fun deleteLink(id: Long) = db.savedLinkDao().deleteById(id)
}
