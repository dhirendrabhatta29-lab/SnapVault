package com.snapvault.app.ui.viewmodel

import android.app.PendingIntent
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.work.WorkManager
import com.snapvault.app.data.local.*
import com.snapvault.app.data.repository.SnapVaultRepository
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
    val syncingLinkId: Long? = null,
    val scanFolders: Set<String> = setOf("Screenshots"),
    val availableFolders: List<String> = listOf("Screenshots"),
    val lastBackgroundSyncMillis: Long = 0L,
    val lastBackgroundSyncStatus: String = "Never run yet"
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

    private fun buildInitialState(): SnapVaultUiState {
        val hasGemini = repo.apiKeyStore.getGeminiApiKey().isNotBlank()
        val hasTmdb = repo.apiKeyStore.getTmdbApiKey().isNotBlank()
        val model = repo.apiKeyStore.getGeminiModel()
        val geminiVerified = hasGemini && repo.apiKeyStore.isGeminiVerified()
        val tmdbVerified = hasTmdb && repo.apiKeyStore.isTmdbVerified()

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
            scanFolders = repo.apiKeyStore.getScanFolders(),
            availableFolders = repo.apiKeyStore.getScanFolders().toList().sorted(),
            lastBackgroundSyncMillis = repo.apiKeyStore.getLastBackgroundSyncMillis(),
            lastBackgroundSyncStatus = repo.apiKeyStore.getLastBackgroundSyncStatus()
        )
    }

    fun refreshDeviceFolders() {
        viewModelScope.launch {
            val folders = repo.listDeviceImageFolders()
            val saved = repo.apiKeyStore.getScanFolders()
            _uiState.update {
                it.copy(
                    availableFolders = (folders + saved).distinct().sorted(),
                    scanFolders = saved
                )
            }
        }
    }

    fun toggleScanFolder(folder: String) {
        val current = _uiState.value.scanFolders.toMutableSet()
        if (folder in current) {
            if (current.size <= 1) {
                _uiState.update { it.copy(statusMessage = "Keep at least one folder selected.") }
                return
            }
            current.remove(folder)
        } else {
            current.add(folder)
        }
        repo.apiKeyStore.setScanFolders(current)
        _uiState.update { it.copy(scanFolders = current) }
    }

    fun refreshBackgroundSyncInfo() {
        _uiState.update {
            it.copy(
                lastBackgroundSyncMillis = repo.apiKeyStore.getLastBackgroundSyncMillis(),
                lastBackgroundSyncStatus = repo.apiKeyStore.getLastBackgroundSyncStatus()
            )
        }
    }

    fun testBackgroundSyncNow(context: Context) {
        AutoScanScheduler.runNow(context)
        _uiState.update { it.copy(statusMessage = "Background sync triggered via WorkManager...") }
        viewModelScope.launch {
            val wm = WorkManager.getInstance(context.applicationContext)
            wm.getWorkInfosForUniqueWorkFlow("snapvault_one_off_test_scan")
                .takeWhile { infos ->
                    val state = infos.firstOrNull()?.state
                    state == null || !state.isFinished
                }
                .collect()
            refreshBackgroundSyncInfo()
            _uiState.update {
                it.copy(statusMessage = "Background sync: ${repo.apiKeyStore.getLastBackgroundSyncStatus()}")
            }
        }
    }

    fun getGeminiApiKey(): String = repo.apiKeyStore.getGeminiApiKey()
    fun getTmdbApiKey(): String = repo.apiKeyStore.getTmdbApiKey()

    fun selectGeminiModel(model: String) {
        val clean = model.trim()
        if (clean.isBlank()) return
        val changed = clean != _uiState.value.geminiModel
        repo.apiKeyStore.setGeminiModel(clean)
        if (changed && repo.apiKeyStore.isGeminiVerified()) {
            repo.apiKeyStore.setGeminiVerified(false)
        }
        _uiState.update { state ->
            val updatedStatus = if (changed && state.geminiKeyStatus.status == VerificationStatus.VERIFIED) {
                KeyStatusUi(VerificationStatus.UNVERIFIED, "Selected $clean — tap Save & Verify to test")
            } else {
                state.geminiKeyStatus
            }
            state.copy(
                geminiModel = clean,
                geminiKeyStatus = updatedStatus
            )
        }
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
            _uiState.update { it.copy(isScanning = true, statusMessage = "Syncing screenshots & links...") }
            val result = repo.syncAndAnalyzeScreenshots()
            result.fold(
                onSuccess = { count ->
                    val activeModel = repo.apiKeyStore.getGeminiModel()
                    val msg = when {
                        repo.apiKeyStore.getGeminiApiKey().isBlank() ->
                            "Gallery & links synced. Open Settings to add & verify your Gemini API key."
                        count == 0 -> "Screenshots & links synced. Everything is up to date!"
                        else -> "Analyzed $count item${if (count == 1) "" else "s"} using $activeModel."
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

    fun rescanAllScreenshots() {
        if (_uiState.value.isScanning) return
        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true, statusMessage = "Re-analyzing all active items with Gemini...") }
            repo.rescanAllScreenshots().fold(
                onSuccess = { count ->
                    val activeModel = repo.apiKeyStore.getGeminiModel()
                    val msg = when {
                        repo.apiKeyStore.getGeminiApiKey().isBlank() ->
                            "Add & verify your Gemini API key in Settings first."
                        count == 0 -> "No active screenshots or photos to rescan."
                        else -> "Re-analyzed $count item${if (count == 1) "" else "s"} using $activeModel."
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
                            statusMessage = "Rescan failed: ${err.localizedMessage ?: "Unknown error"}"
                        )
                    }
                }
            )
        }
    }

    fun ingestPickedPhotos(uris: List<Uri>) {
        if (uris.isEmpty() || _uiState.value.isScanning) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isScanning = true,
                    statusMessage = "Importing ${uris.size} photo${if (uris.size == 1) "" else "s"}..."
                )
            }
            repo.ingestPickedPhotos(uris).fold(
                onSuccess = { count ->
                    val hasKey = repo.apiKeyStore.getGeminiApiKey().isNotBlank()
                    val msg = when {
                        count == 0 -> "Selected photos are already in SnapVault."
                        !hasKey -> "Imported $count photo${if (count == 1) "" else "s"}. Add Gemini API key in Settings to analyze."
                        else -> "Imported & analyzed $count photo${if (count == 1) "" else "s"}."
                    }
                    _uiState.update {
                        it.copy(
                            isScanning = false,
                            geminiModel = repo.apiKeyStore.getGeminiModel(),
                            statusMessage = msg
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isScanning = false,
                            statusMessage = "Photo import failed: ${err.localizedMessage ?: "Unknown error"}"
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
                    _uiState.update { it.copy(isScanning = false, statusMessage = "Screenshot analyzed!") }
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
            _uiState.update { it.copy(isScanning = true, statusMessage = "Analyzing shared link...") }
            repo.ingestSharedLink(rawText).fold(
                onSuccess = { link ->
                    _uiState.update {
                        it.copy(isScanning = false, statusMessage = "Saved \"${link.title}\" to Links & data pool.")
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
            _uiState.update { it.copy(isScanning = true, statusMessage = "Analyzing shared image...") }
            repo.ingestSharedImage(uri).fold(
                onSuccess = {
                    _uiState.update { it.copy(isScanning = false, statusMessage = "Shared image added to SnapVault.") }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isScanning = false, statusMessage = "Image import failed: ${err.localizedMessage}") }
                }
            )
        }
    }

    // --- Cleaner swipe actions ---

    fun swipeRightKeep(screenshot: ScreenshotEntity) {
        viewModelScope.launch {
            repo.keepScreenshot(screenshot.id)
            _uiState.update { it.copy(lastKeptScreenshotId = screenshot.id) }
        }
    }

    fun swipeLeftDeleteFileKeepData(screenshot: ScreenshotEntity) {
        viewModelScope.launch {
            val pendingIntent = repo.prepareDeviceDeleteIntent(screenshot.uriString)
            if (pendingIntent != null) {
                _uiState.update {
                    it.copy(pendingDelete = PendingDeleteRequest(screenshot.id, pendingIntent))
                }
            } else {
                repo.confirmFileDeletedKeepData(screenshot.id)
                _uiState.update {
                    it.copy(statusMessage = "Moved to Trash. Extracted movies & lists are still saved!")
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
                    it.copy(statusMessage = "Moved to Trash. Extracted data stays saved in SnapVault!")
                }
            }
        }
    }

    fun undoLastKeep() {
        val id = _uiState.value.lastKeptScreenshotId ?: return
        viewModelScope.launch {
            repo.undoKeep(id)
            _uiState.update { it.copy(lastKeptScreenshotId = null, statusMessage = "Restored last screenshot to cleaner.") }
        }
    }

    // --- Movies, Lists, Calendar, Links ---

    fun toggleMovieWatched(movie: MovieEntity) = viewModelScope.launch {
        repo.toggleMovieWatched(movie.id, !movie.isWatched)
    }

    fun deleteMovie(id: Long) = viewModelScope.launch { repo.deleteMovie(id) }

    fun addManualListItem(listType: String, title: String, hint: String) = viewModelScope.launch {
        repo.addManualListItem(listType, title, hint)
    }

    fun toggleListItem(item: ListItemEntity) = viewModelScope.launch {
        repo.toggleListItem(item.id, !item.isCompleted)
    }

    fun deleteListItem(id: Long) = viewModelScope.launch { repo.deleteListItem(id) }

    fun syncEventToCalendar(event: CalendarEventEntity) = viewModelScope.launch {
        repo.syncEventToCalendar(event)
        _uiState.update { it.copy(statusMessage = "Added \"${event.title}\" to your calendar.") }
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
                            statusMessage = "Synced \"${updated.title}\"!"
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            syncingLinkId = null,
                            statusMessage = err.localizedMessage ?: "Link sync failed"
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
