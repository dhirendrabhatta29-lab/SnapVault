package com.snapvault.app.ui.viewmodel

import android.app.PendingIntent
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.snapvault.app.data.local.*
import com.snapvault.app.data.repository.CalendarSyncResult
import com.snapvault.app.data.repository.RadarRecommendation
import com.snapvault.app.data.repository.SnapVaultRepository
import com.snapvault.app.data.repository.TmdbRichMovieDetails
import com.snapvault.app.data.worker.AutoScanScheduler
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class PendingDeleteRequest(
    val screenshotId: Long,
    val pendingIntent: PendingIntent
)

enum class VerificationStatus {
    UNVERIFIED,
    CHECKING,
    VERIFIED,
    FAILED
}

data class KeyStatusUi(
    val status: VerificationStatus = VerificationStatus.UNVERIFIED,
    val detail: String = "Not verified"
)

data class SnapVaultUiState(
    val isScanning: Boolean = false,
    val statusMessage: String? = null,
    val pendingDelete: PendingDeleteRequest? = null,
    val lastKeptScreenshotId: Long? = null,
    val hasGeminiKey: Boolean = false,
    val hasTmdbKey: Boolean = false,
    val geminiModel: String = ApiKeyStore.DEFAULT_GEMINI_MODEL,
    val geminiKeyStatus: KeyStatusUi = KeyStatusUi(),
    val tmdbKeyStatus: KeyStatusUi = KeyStatusUi(),
    val autoScanEnabled: Boolean = true,
    val autoScanIntervalMinutes: Long = 60L,
    val themeStyle: AppThemeStyle = AppThemeStyle.MATERIAL_EXPRESSIVE,
    val darkMode: AppDarkMode = AppDarkMode.SYSTEM,
    val availableFolders: List<String> = listOf(ApiKeyStore.DEFAULT_SCAN_FOLDER),
    val selectedFolders: Set<String> = setOf(ApiKeyStore.DEFAULT_SCAN_FOLDER),
    val radarItems: List<RadarRecommendation> = emptyList(),
    val isRadarLoading: Boolean = false,
    val radarError: String? = null,
    val selectedMovieDetails: TmdbRichMovieDetails? = null,
    val isMovieDetailsLoading: Boolean = false,
    val movieDetailsError: String? = null,
    val syncingLinkId: Long? = null
)

class SnapVaultViewModel(private val repo: SnapVaultRepository) : ViewModel() {

    val screenshots: StateFlow<List<ScreenshotEntity>> = repo.allScreenshots
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cleanerQueue: StateFlow<List<ScreenshotEntity>> = repo.cleanerQueue
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val movies: StateFlow<List<MovieEntity>> = repo.movies
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val listItems: StateFlow<List<ListItemEntity>> = repo.listItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val calendarEvents: StateFlow<List<CalendarEventEntity>> = repo.calendarEvents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedLinks: StateFlow<List<SavedLinkEntity>> = repo.savedLinks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiState = MutableStateFlow(buildInitialState())
    val uiState: StateFlow<SnapVaultUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repo.backfillShoppingImages()
        }
    }

    private fun buildInitialState(): SnapVaultUiState {
        val hasGemini = repo.apiKeyStore.getGeminiApiKey().isNotBlank()
        val hasTmdb = repo.apiKeyStore.getTmdbApiKey().isNotBlank()
        val model = repo.apiKeyStore.getGeminiModel()
        val geminiVerified = hasGemini && repo.apiKeyStore.isGeminiVerified()
        val tmdbVerified = hasTmdb && repo.apiKeyStore.isTmdbVerified()
        val savedFolders = repo.apiKeyStore.getSelectedFolders()

        return SnapVaultUiState(
            hasGeminiKey = hasGemini,
            hasTmdbKey = hasTmdb,
            geminiModel = model,
            geminiKeyStatus = if (geminiVerified) {
                KeyStatusUi(VerificationStatus.VERIFIED, "Verified • Model: $model")
            } else {
                KeyStatusUi(VerificationStatus.UNVERIFIED, if (hasGemini) "Not verified yet" else "No key saved")
            },
            tmdbKeyStatus = if (tmdbVerified) {
                KeyStatusUi(VerificationStatus.VERIFIED, "Verified • TMDb connected")
            } else {
                KeyStatusUi(VerificationStatus.UNVERIFIED, if (hasTmdb) "Not verified yet" else "No key saved")
            },
            autoScanEnabled = repo.apiKeyStore.isAutoScanEnabled(),
            autoScanIntervalMinutes = repo.apiKeyStore.getAutoScanIntervalMinutes(),
            themeStyle = repo.apiKeyStore.getThemeStyle(),
            darkMode = repo.apiKeyStore.getDarkMode(),
            availableFolders = savedFolders.toList().sorted(),
            selectedFolders = savedFolders
        )
    }

    fun getGeminiApiKey(): String = repo.apiKeyStore.getGeminiApiKey()
    fun getTmdbApiKey(): String = repo.apiKeyStore.getTmdbApiKey()

    fun setGeminiModel(model: String) {
        val clean = model.trim()
        if (clean.isBlank()) return
        repo.apiKeyStore.setGeminiModel(clean)
        _uiState.update { state ->
            val updatedDetail = if (state.geminiKeyStatus.status == VerificationStatus.VERIFIED) {
                "Verified • Model: $clean"
            } else {
                state.geminiKeyStatus.detail
            }
            state.copy(
                geminiModel = clean,
                geminiKeyStatus = state.geminiKeyStatus.copy(detail = updatedDetail)
            )
        }
    }

    fun loadDeviceFolders() {
        viewModelScope.launch {
            val discovered = repo.listDeviceImageFolders()
            val selected = repo.apiKeyStore.getSelectedFolders()
            val merged = (discovered + selected).distinct()
            _uiState.update {
                it.copy(availableFolders = merged, selectedFolders = selected)
            }
        }
    }

    fun toggleScanFolder(folder: String) {
        val current = _uiState.value.selectedFolders.toMutableSet()
        if (folder in current) {
            if (current.size > 1) current.remove(folder)
        } else {
            current.add(folder)
        }
        repo.apiKeyStore.setSelectedFolders(current)
        _uiState.update { it.copy(selectedFolders = current) }
    }

    fun verifyAndSaveGeminiKey(rawKey: String) {
        viewModelScope.launch {
            repo.apiKeyStore.saveGeminiKey(rawKey)
            _uiState.update {
                it.copy(
                    hasGeminiKey = rawKey.isNotBlank(),
                    geminiKeyStatus = KeyStatusUi(VerificationStatus.CHECKING, "Verifying with Gemini API...")
                )
            }
            val result = repo.verifyGeminiKey(rawKey)
            _uiState.update {
                it.copy(
                    hasGeminiKey = repo.apiKeyStore.getGeminiApiKey().isNotBlank(),
                    geminiModel = result.resolvedModel ?: repo.apiKeyStore.getGeminiModel(),
                    geminiKeyStatus = KeyStatusUi(
                        status = if (result.verified) VerificationStatus.VERIFIED else VerificationStatus.FAILED,
                        detail = result.message
                    )
                )
            }
        }
    }

    fun verifyAndSaveTmdbKey(rawKey: String) {
        viewModelScope.launch {
            repo.apiKeyStore.saveTmdbKey(rawKey)
            _uiState.update {
                it.copy(
                    hasTmdbKey = rawKey.isNotBlank(),
                    tmdbKeyStatus = KeyStatusUi(VerificationStatus.CHECKING, "Verifying with TMDb...")
                )
            }
            val result = repo.verifyTmdbKey(rawKey)
            _uiState.update {
                it.copy(
                    hasTmdbKey = repo.apiKeyStore.getTmdbApiKey().isNotBlank(),
                    tmdbKeyStatus = KeyStatusUi(
                        status = if (result.verified) VerificationStatus.VERIFIED else VerificationStatus.FAILED,
                        detail = result.message
                    )
                )
            }
        }
    }

    fun updateAutoScan(context: Context, enabled: Boolean, intervalMinutes: Long) {
        repo.apiKeyStore.saveAutoScan(enabled, intervalMinutes)
        AutoScanScheduler.updateSchedule(context, enabled, intervalMinutes)
        _uiState.update {
            it.copy(
                autoScanEnabled = enabled,
                autoScanIntervalMinutes = intervalMinutes
            )
        }
    }

    fun setThemeStyle(style: AppThemeStyle) {
        repo.apiKeyStore.setThemeStyle(style)
        _uiState.update { it.copy(themeStyle = style) }
    }

    fun setDarkMode(mode: AppDarkMode) {
        repo.apiKeyStore.setDarkMode(mode)
        _uiState.update { it.copy(darkMode = mode) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun scanAndAnalyzeScreenshots() {
        if (_uiState.value.isScanning) return
        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true) }
            val result = repo.syncAndAnalyzeScreenshots()
            repo.backfillShoppingImages()
            result.fold(
                onSuccess = { count ->
                    val activeModel = repo.apiKeyStore.getGeminiModel()
                    val msg = when {
                        repo.apiKeyStore.getGeminiApiKey().isBlank() ->
                            "Gallery synced • Add Gemini key in Settings"
                        count == 0 -> "Screenshots synced • Up to date"
                        else -> "Analyzed $count screenshot${if (count == 1) "" else "s"} ($activeModel)"
                    }
                    _uiState.update {
                        it.copy(
                            isScanning = false,
                            geminiModel = activeModel,
                            statusMessage = msg
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isScanning = false,
                            statusMessage = "Scan failed: ${err.localizedMessage ?: "Unknown error"}"
                        )
                    }
                }
            )
        }
    }

    fun analyzeSingleScreenshot(screenshot: ScreenshotEntity) {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true) }
            repo.analyzeSingleScreenshot(screenshot).fold(
                onSuccess = {
                    _uiState.update { it.copy(isScanning = false, statusMessage = "Screenshot analyzed") }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isScanning = false, statusMessage = err.localizedMessage ?: "Analysis failed") }
                }
            )
        }
    }

    fun ingestSharedLink(rawText: String) {
        if (rawText.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true) }
            repo.ingestSharedLink(rawText).fold(
                onSuccess = { link ->
                    _uiState.update {
                        it.copy(isScanning = false, statusMessage = "Saved \"${link.title}\"")
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isScanning = false, statusMessage = "Could not save link: ${err.localizedMessage}")
                    }
                }
            )
        }
    }

    fun ingestSharedImage(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true) }
            repo.ingestSharedImage(uri).fold(
                onSuccess = {
                    _uiState.update { it.copy(isScanning = false, statusMessage = "Shared image added") }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isScanning = false, statusMessage = "Import failed: ${err.localizedMessage}") }
                }
            )
        }
    }

    // --- Cleaner & Trash actions ---

    fun swipeRightKeep(screenshot: ScreenshotEntity) {
        viewModelScope.launch {
            repo.keepScreenshot(screenshot.id)
            _uiState.update { it.copy(lastKeptScreenshotId = screenshot.id) }
        }
    }

    fun swipeLeftDeleteFileKeepData(screenshot: ScreenshotEntity) {
        viewModelScope.launch {
            repo.ensureShoppingImagesCachedForScreenshot(screenshot)
            val pendingIntent = repo.prepareDeviceDeleteIntent(screenshot.uriString)
            if (pendingIntent != null) {
                _uiState.update {
                    it.copy(pendingDelete = PendingDeleteRequest(screenshot.id, pendingIntent))
                }
            } else {
                repo.confirmFileDeletedKeepData(screenshot.id)
                _uiState.update {
                    it.copy(statusMessage = "Deleted file • Extracted data kept")
                }
            }
        }
    }

    fun onDeviceDeleteResult(approved: Boolean) {
        val pending = _uiState.value.pendingDelete ?: return
        _uiState.update { it.copy(pendingDelete = null) }
        if (approved) {
            viewModelScope.launch {
                repo.confirmFileDeletedKeepData(pending.screenshotId)
                _uiState.update {
                    it.copy(statusMessage = "Deleted file • Extracted data kept")
                }
            }
        }
    }

    fun undoLastKeep() {
        val id = _uiState.value.lastKeptScreenshotId ?: return
        viewModelScope.launch {
            repo.undoKeep(id)
            _uiState.update { it.copy(lastKeptScreenshotId = null, statusMessage = "Restored to cleaner") }
        }
    }

    fun deleteScreenshotFromTrash(id: Long) = viewModelScope.launch {
        repo.deleteScreenshotById(id)
        _uiState.update { it.copy(statusMessage = "Removed trashed log") }
    }

    fun clearAllTrashedScreenshots() = viewModelScope.launch {
        repo.clearAllTrashedScreenshots()
        _uiState.update { it.copy(statusMessage = "Cleared all trashed logs") }
    }

    // --- Radar discovery ---

    fun refreshRadar(force: Boolean = false) {
        val state = _uiState.value
        if (state.isRadarLoading) return
        if (!force && state.radarItems.isNotEmpty()) return

        val library = movies.value
        if (library.isEmpty()) {
            _uiState.update { it.copy(radarItems = emptyList(), radarError = null, isRadarLoading = false) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isRadarLoading = true, radarError = null) }
            repo.fetchRadarRecommendations(library).fold(
                onSuccess = { items ->
                    _uiState.update {
                        it.copy(
                            radarItems = items,
                            isRadarLoading = false,
                            radarError = if (items.isEmpty()) "No fresh recommendations found yet — tap refresh to try other titles." else null
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isRadarLoading = false,
                            radarError = err.localizedMessage ?: "Failed to load Radar recommendations"
                        )
                    }
                }
            )
        }
    }

    fun saveRadarRecommendation(rec: RadarRecommendation) {
        viewModelScope.launch {
            repo.saveRadarRecommendation(rec).fold(
                onSuccess = { added ->
                    _uiState.update { state ->
                        state.copy(
                            radarItems = state.radarItems.filterNot { it.tmdbId == rec.tmdbId && it.mediaType == rec.mediaType },
                            statusMessage = if (added) "Added \"${rec.title}\" to Library" else "\"${rec.title}\" already in Library"
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(statusMessage = err.localizedMessage ?: "Could not add title")
                    }
                }
            )
        }
    }

    // --- Movies, Lists, Calendar, Links ---

    fun toggleMovieWatched(movie: MovieEntity) = viewModelScope.launch {
        repo.toggleMovieWatched(movie.id, !movie.isWatched)
    }

    fun deleteMovie(id: Long) = viewModelScope.launch { repo.deleteMovie(id) }

    fun loadMovieDetails(movie: MovieEntity) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    selectedMovieDetails = null,
                    isMovieDetailsLoading = true,
                    movieDetailsError = null
                )
            }
            repo.fetchTmdbDetailsForMovie(movie).fold(
                onSuccess = { details ->
                    _uiState.update {
                        it.copy(
                            selectedMovieDetails = details,
                            isMovieDetailsLoading = false,
                            movieDetailsError = null
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isMovieDetailsLoading = false,
                            movieDetailsError = err.localizedMessage ?: "Failed to load TMDb details"
                        )
                    }
                }
            )
        }
    }

    fun clearMovieDetails() {
        _uiState.update {
            it.copy(
                selectedMovieDetails = null,
                isMovieDetailsLoading = false,
                movieDetailsError = null
            )
        }
    }

    fun addManualListItem(listType: String, title: String, hint: String) = viewModelScope.launch {
        repo.addManualListItem(listType, title, hint)
    }

    fun toggleListItem(item: ListItemEntity) = viewModelScope.launch {
        repo.toggleListItem(item.id, !item.isCompleted)
    }

    fun deleteListItem(id: Long) = viewModelScope.launch { repo.deleteListItem(id) }

    fun hasCalendarPermission(): Boolean = repo.calendarHelper.hasCalendarWritePermission()

    fun syncEventToCalendar(event: CalendarEventEntity) = viewModelScope.launch {
        val msg = when (repo.syncEventToCalendar(event)) {
            CalendarSyncResult.DIRECT_SYNCED -> "Added \"${event.title}\" to device calendar"
            CalendarSyncResult.OPENED_CALENDAR_APP -> "Opened Calendar app for \"${event.title}\""
            CalendarSyncResult.FAILED -> "No Calendar app available to save event"
        }
        _uiState.update { it.copy(statusMessage = msg) }
    }

    fun deleteCalendarEvent(id: Long) = viewModelScope.launch { repo.deleteCalendarEvent(id) }
    fun deleteLink(id: Long) = viewModelScope.launch { repo.deleteLink(id) }

    fun syncLink(link: SavedLinkEntity) {
        if (_uiState.value.syncingLinkId != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(syncingLinkId = link.id) }
            repo.analyzeSingleLink(link).fold(
                onSuccess = { updated ->
                    _uiState.update {
                        it.copy(
                            syncingLinkId = null,
                            statusMessage = "Analyzed \"${updated.title}\""
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            syncingLinkId = null,
                            statusMessage = err.localizedMessage ?: "Link analysis failed"
                        )
                    }
                }
            )
        }
    }

    class Factory(private val repo: SnapVaultRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = SnapVaultViewModel(repo) as T
    }
}
