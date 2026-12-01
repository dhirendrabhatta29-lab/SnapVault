package com.snapvault.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.snapvault.app.data.local.CalendarEventEntity
import com.snapvault.app.ui.components.MinimalScanToast
import com.snapvault.app.ui.screens.*
import com.snapvault.app.ui.theme.*
import com.snapvault.app.ui.viewmodel.SnapVaultViewModel
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource

private enum class NavTab(val contentDesc: String, val icon: ImageVector) {
    HOME("Home", Icons.Default.Home),
    RADAR("Radar", Icons.Default.Explore),
    LISTS("Lists", Icons.Default.Checklist),
    SCREENSHOTS("Gallery", Icons.Default.PhotoLibrary),
    CLEANER("Cleaner", Icons.Default.AutoFixHigh),
    LINKS("Links", Icons.Default.Link)
}

class MainActivity : ComponentActivity() {

    private val viewModel: SnapVaultViewModel by viewModels {
        SnapVaultViewModel.Factory((application as SnapVaultApp).repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingShareIntent(intent)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            SnapVaultTheme(
                themeStyle = uiState.themeStyle,
                darkMode = uiState.darkMode
            ) {
                SnapVaultRoot(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingShareIntent(intent)
    }

    private fun handleIncomingShareIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_SEND -> {
                val type = intent.type.orEmpty().lowercase()
                val streamUri = extractSingleStreamUri(intent)
                val sharedText = extractSharedText(intent)
                when {
                    type.startsWith("image/") -> {
                        if (streamUri != null) viewModel.ingestSharedImage(streamUri)
                    }
                    type.startsWith("text/") -> {
                        if (sharedText.isNotBlank()) viewModel.ingestSharedLink(sharedText)
                    }
                    else -> {
                        val resolvedMime = streamUri?.let { contentResolver.getType(it)?.lowercase() }.orEmpty()
                        when {
                            streamUri != null && (resolvedMime.startsWith("image/") || sharedText.isBlank()) -> {
                                viewModel.ingestSharedImage(streamUri)
                            }
                            sharedText.isNotBlank() -> {
                                viewModel.ingestSharedLink(sharedText)
                            }
                        }
                    }
                }
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val uris = extractMultipleStreamUris(intent)
                if (uris.isNotEmpty()) {
                    uris.forEach { uri -> viewModel.ingestSharedImage(uri) }
                } else {
                    val sharedText = extractSharedText(intent)
                    if (sharedText.isNotBlank()) {
                        viewModel.ingestSharedLink(sharedText)
                    }
                }
            }
        }
    }

    private fun extractSingleStreamUri(intent: Intent): Uri? {
        val extraUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }
        return extraUri ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
    }

    private fun extractMultipleStreamUris(intent: Intent): List<Uri> {
        val collected = LinkedHashSet<Uri>()
        val extraList: ArrayList<Uri>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM)
        }
        extraList?.let { collected.addAll(it) }
        intent.clipData?.let { clip ->
            for (i in 0 until clip.itemCount) {
                clip.getItemAt(i)?.uri?.let { collected.add(it) }
            }
        }
        return collected.toList()
    }

    private fun extractSharedText(intent: Intent): String {
        val extraText = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty().trim()
        val extraSubject = intent.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty().trim()
        val clipText = intent.clipData?.takeIf { it.itemCount > 0 }
            ?.getItemAt(0)?.coerceToText(this)?.toString().orEmpty().trim()
        val primary = extraText.ifBlank { clipText }
        return when {
            primary.isNotBlank() && extraSubject.isNotBlank() && !primary.contains(extraSubject) ->
                "$extraSubject\n$primary"
            primary.isNotBlank() -> primary
            else -> extraSubject
        }
    }
}

@Composable
private fun SnapVaultRoot(viewModel: SnapVaultViewModel) {
    val context = LocalContext.current
    val localView = LocalView.current
    var activeTab by remember { mutableStateOf(NavTab.HOME) }
    var showSettingsPage by remember { mutableStateOf(false) }
    var dockVisible by remember { mutableStateOf(true) }
    var activeHomePosterUrl by remember { mutableStateOf<String?>(null) }
    val hazeState = remember { HazeState() }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
        DisposableEffect(localView) {
            val activeDisplay = localView.display ?: runCatching { context.display }.getOrNull()
            val peakRefreshRate = activeDisplay?.supportedModes
                ?.maxOfOrNull { it.refreshRate }
                ?.takeIf { it > 60f }
                ?: 120f
            localView.requestedFrameRate = peakRefreshRate
            onDispose {
                localView.requestedFrameRate = View.REQUESTED_FRAME_RATE_CATEGORY_DEFAULT
            }
        }
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val screenshots by viewModel.screenshots.collectAsStateWithLifecycle()
    val cleanerQueue by viewModel.cleanerQueue.collectAsStateWithLifecycle()
    val movies by viewModel.movies.collectAsStateWithLifecycle()
    val listItems by viewModel.listItems.collectAsStateWithLifecycle()
    val calendarEvents by viewModel.calendarEvents.collectAsStateWithLifecycle()
    val savedLinks by viewModel.savedLinks.collectAsStateWithLifecycle()

    BackHandler(enabled = showSettingsPage) {
        showSettingsPage = false
    }

    // Runtime permissions for Screenshots (MediaStore) + Calendar
    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.scanAndAnalyzeScreenshots()
    }

    fun requestPermissionsAndScan() {
        val perms = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.READ_MEDIA_IMAGES)
            } else {
                add(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
            add(Manifest.permission.READ_CALENDAR)
            add(Manifest.permission.WRITE_CALENDAR)
        }.toTypedArray()
        permissionsLauncher.launch(perms)
    }

    // Runtime permissions for Calendar sync from ListsScreen
    var pendingCalendarSync by remember { mutableStateOf<CalendarEventEntity?>(null) }
    val calendarPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        val pending = pendingCalendarSync
        pendingCalendarSync = null
        if (pending != null) {
            viewModel.syncEventToCalendar(pending)
        }
    }

    fun requestCalendarAndSync(event: CalendarEventEntity) {
        if (viewModel.hasCalendarPermission()) {
            viewModel.syncEventToCalendar(event)
        } else {
            pendingCalendarSync = event
            calendarPermissionsLauncher.launch(
                arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
            )
        }
    }

    // Android 11+ scoped storage delete confirmation launcher
    val deleteLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        viewModel.onDeviceDeleteResult(approved = result.resultCode == Activity.RESULT_OK)
    }

    LaunchedEffect(uiState.pendingDelete) {
        val pending = uiState.pendingDelete ?: return@LaunchedEffect
        val req = IntentSenderRequest.Builder(pending.pendingIntent.intentSender).build()
        deleteLauncher.launch(req)
    }

    LaunchedEffect(activeTab, uiState.hasTmdbKey, movies.size) {
        if (activeTab == NavTab.RADAR && uiState.hasTmdbKey && movies.isNotEmpty()) {
            viewModel.refreshRadar(force = false)
        }
    }

    val dockNestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < -12f && dockVisible) {
                    dockVisible = false
                } else if (available.y > 12f && !dockVisible) {
                    dockVisible = true
                }
                return Offset.Zero
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Layer 0 (zIndex = 0f): Ambient theme backdrop + global dynamic movie artwork blur
        SnapVaultBackdrop(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = hazeState, zIndex = 0f)
        ) {
            val isDark = LocalIsDarkTheme.current
            val ambientPosterUrl = activeHomePosterUrl
                ?: movies.firstOrNull()?.let { it.posterUrl ?: it.backdropUrl }
            val vividColorFilter = remember {
                val matrix = ColorMatrix().apply { setToSaturation(1.30f) }
                val values = matrix.values
                // Subtle luminosity lift so blurred poster colors glow cleanly across every page
                values[0] *= 1.12f; values[1] *= 1.12f; values[2] *= 1.12f; values[4] += 10f
                values[5] *= 1.12f; values[6] *= 1.12f; values[7] *= 1.12f; values[9] += 10f
                values[10] *= 1.12f; values[11] *= 1.12f; values[12] *= 1.12f; values[14] += 10f
                ColorFilter.colorMatrix(matrix)
            }
            Crossfade(
                targetState = ambientPosterUrl,
                animationSpec = tween(durationMillis = 550),
                label = "globalAmbientBackdrop"
            ) { posterUrl ->
                if (!posterUrl.isNullOrBlank()) {
                    val ambientRequest = remember(context, posterUrl) {
                        ImageRequest.Builder(context)
                            .data(posterUrl)
                            .size(96)
                            .precision(Precision.INEXACT)
                            .allowRgb565(true)
                            .crossfade(false)
                            .build()
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { }
                    ) {
                        AsyncImage(
                            model = ambientRequest,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            colorFilter = vividColorFilter,
                            modifier = Modifier
                                .fillMaxSize()
                                .blur(
                                    radius = 32.dp,
                                    edgeTreatment = BlurredEdgeTreatment.Rectangle
                                )
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .drawWithCache {
                                    val scrimBrush = Brush.verticalGradient(
                                        colors = if (isDark) {
                                            listOf(
                                                Color(0xFF0A1020).copy(alpha = 0.16f),
                                                Color(0xFF080D1B).copy(alpha = 0.32f),
                                                Color(0xFF060A14).copy(alpha = 0.54f)
                                            )
                                        } else {
                                            listOf(
                                                Color.White.copy(alpha = 0.24f),
                                                Color(0xFFEAF3FC).copy(alpha = 0.40f),
                                                Color(0xFFEAF3FC).copy(alpha = 0.60f)
                                            )
                                        }
                                    )
                                    onDrawBehind {
                                        drawRect(brush = scrimBrush)
                                    }
                                }
                        )
                    }
                }
            }
        }

        // Layer 1: Active screen content (screens with internal blur pills manage their own hazeSource at zIndex = 1f)
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
            AnimatedContent(
                targetState = showSettingsPage,
                transitionSpec = {
                    if (targetState) {
                        (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 5 } +
                            fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { -it / 10 } +
                                fadeOut(tween(180)))
                    } else {
                        (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 10 } +
                            fadeIn(tween(200))) togetherWith
                            (slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 5 } +
                                fadeOut(tween(180)))
                    } using SizeTransform(clip = false)
                },
                label = "settingsTransition"
            ) { isSettings ->
                if (isSettings) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(state = hazeState, zIndex = 1f)
                    ) {
                        SettingsScreen(
                            initialGeminiKey = viewModel.getGeminiApiKey(),
                            initialTmdbKey = viewModel.getTmdbApiKey(),
                            geminiModel = uiState.geminiModel,
                            geminiStatus = uiState.geminiKeyStatus,
                            tmdbStatus = uiState.tmdbKeyStatus,
                            autoScanEnabled = uiState.autoScanEnabled,
                            autoScanIntervalMinutes = uiState.autoScanIntervalMinutes,
                            isScanning = uiState.isScanning,
                            availableFolders = uiState.availableFolders,
                            selectedFolders = uiState.selectedFolders,
                            themeStyle = uiState.themeStyle,
                            darkMode = uiState.darkMode,
                            onBack = { showSettingsPage = false },
                            onVerifyGemini = viewModel::verifyAndSaveGeminiKey,
                            onVerifyTmdb = viewModel::verifyAndSaveTmdbKey,
                            onSelectGeminiModel = viewModel::setGeminiModel,
                            onScanNow = ::requestPermissionsAndScan,
                            onOpenFolderPicker = viewModel::loadDeviceFolders,
                            onToggleFolder = viewModel::toggleScanFolder,
                            onUpdateAutoScan = { enabled, mins -> viewModel.updateAutoScan(context, enabled, mins) },
                            onSelectThemeStyle = viewModel::setThemeStyle,
                            onSelectDarkMode = viewModel::setDarkMode
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(dockNestedScrollConnection)
                            .statusBarsPadding()
                    ) {
                        AnimatedContent(
                            targetState = activeTab,
                            transitionSpec = {
                                val forward = targetState.ordinal >= initialState.ordinal
                                val enterSlide = slideInHorizontally(
                                    animationSpec = tween(240, easing = FastOutSlowInEasing)
                                ) { width -> if (forward) width / 12 else -width / 12 }
                                val exitSlide = slideOutHorizontally(
                                    animationSpec = tween(190, easing = FastOutSlowInEasing)
                                ) { width -> if (forward) -width / 12 else width / 12 }
                                (enterSlide + fadeIn(tween(220))) togetherWith
                                    (exitSlide + fadeOut(tween(160))) using
                                    SizeTransform(clip = false)
                            },
                            label = "tabTransition"
                        ) { tab ->
                            when (tab) {
                                NavTab.HOME -> Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .hazeSource(state = hazeState, zIndex = 1f)
                                ) {
                                    HomeScreen(
                                        movies = movies,
                                        hasGeminiKey = uiState.hasGeminiKey,
                                        selectedMovieDetails = uiState.selectedMovieDetails,
                                        isMovieDetailsLoading = uiState.isMovieDetailsLoading,
                                        movieDetailsError = uiState.movieDetailsError,
                                        onOpenSettings = { showSettingsPage = true },
                                        onToggleMovieWatched = viewModel::toggleMovieWatched,
                                        onDeleteMovie = viewModel::deleteMovie,
                                        onLoadMovieDetails = viewModel::loadMovieDetails,
                                        onClearMovieDetails = viewModel::clearMovieDetails,
                                        onHeroPosterChanged = { activeHomePosterUrl = it }
                                    )
                                }

                                NavTab.RADAR -> RadarScreen(
                                    items = uiState.radarItems,
                                    isLoading = uiState.isRadarLoading,
                                    errorMessage = uiState.radarError,
                                    hasTmdbKey = uiState.hasTmdbKey,
                                    hasLibraryMovies = movies.isNotEmpty(),
                                    hazeState = hazeState,
                                    onRefresh = { viewModel.refreshRadar(force = true) },
                                    onSaveToLibrary = viewModel::saveRadarRecommendation,
                                    onOpenSettings = { showSettingsPage = true }
                                )

                                NavTab.LISTS -> ListsScreen(
                                    listItems = listItems,
                                    calendarEvents = calendarEvents,
                                    screenshots = screenshots,
                                    savedLinks = savedLinks,
                                    hazeState = hazeState,
                                    onToggleListItem = viewModel::toggleListItem,
                                    onDeleteListItem = viewModel::deleteListItem,
                                    onAddManualListItem = viewModel::addManualListItem,
                                    onSyncCalendarEvent = ::requestCalendarAndSync,
                                    onDeleteCalendarEvent = viewModel::deleteCalendarEvent
                                )

                                NavTab.SCREENSHOTS -> Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .hazeSource(state = hazeState, zIndex = 1f)
                                ) {
                                    ScreenshotsScreen(
                                        screenshots = screenshots,
                                        onScanClick = ::requestPermissionsAndScan,
                                        onAnalyzeSingle = viewModel::analyzeSingleScreenshot,
                                        onDeleteFromTrash = viewModel::deleteScreenshotFromTrash,
                                        onClearAllTrashed = viewModel::clearAllTrashedScreenshots
                                    )
                                }

                                NavTab.CLEANER -> Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .hazeSource(state = hazeState, zIndex = 1f)
                                ) {
                                    CleanerScreen(
                                        queue = cleanerQueue,
                                        canUndo = uiState.lastKeptScreenshotId != null,
                                        onKeep = viewModel::swipeRightKeep,
                                        onDeleteFileKeepData = viewModel::swipeLeftDeleteFileKeepData,
                                        onUndo = viewModel::undoLastKeep,
                                        onScanClick = ::requestPermissionsAndScan
                                    )
                                }

                                NavTab.LINKS -> Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .hazeSource(state = hazeState, zIndex = 1f)
                                ) {
                                    LinksScreen(
                                        links = savedLinks,
                                        onAddLink = viewModel::ingestSharedLink,
                                        onDeleteLink = viewModel::deleteLink
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = !showSettingsPage,
            enter = fadeIn(tween(200)) + slideInVertically(tween(220)) { it / 2 },
            exit = fadeOut(tween(150)) + slideOutVertically(tween(160)) { it / 2 },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            SlimIconBottomDock(
                activeTab = activeTab,
                visible = dockVisible,
                hazeState = hazeState,
                onSelect = { tab ->
                    activeTab = tab
                    dockVisible = true
                }
            )
        }

        // Non-obtrusive floating capsule toast for scan & action status
        MinimalScanToast(
            message = uiState.statusMessage,
            onDismiss = viewModel::clearStatusMessage,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}

@Composable
private fun SlimIconBottomDock(
    activeTab: NavTab,
    visible: Boolean,
    hazeState: HazeState,
    onSelect: (NavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val density = LocalDensity.current
    val hiddenOffsetPx = remember(density) { with(density) { 104.dp.toPx() } }
    val translationYPx = animateFloatAsState(
        targetValue = if (visible) 0f else hiddenOffsetPx,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f),
        label = "dockOffset"
    )
    val isDockHidden by remember(hiddenOffsetPx) {
        derivedStateOf { translationYPx.value >= hiddenOffsetPx - 1f }
    }
    val dockBorder = remember(isDark) {
        BorderStroke(
            0.75.dp,
            if (isDark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.12f)
        )
    }
    val dockHazeStyle = remember {
        HazeStyle(
            backgroundColor = Color.Transparent,
            tints = emptyList(),
            blurRadius = 26.dp,
            noiseFactor = 0.05f
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 10.dp)
            .graphicsLayer {
                translationY = translationYPx.value
                alpha = if (isDockHidden) 0f else 1f
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = dockBorder,
            shadowElevation = 0.dp,
            modifier = Modifier
                .clip(CircleShape)
                .then(
                    if (!isDockHidden) {
                        Modifier.hazeEffect(state = hazeState, style = dockHazeStyle)
                    } else {
                        Modifier
                    }
                )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NavTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    Surface(
                        onClick = { onSelect(tab) },
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else Color.Transparent,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.contentDesc,
                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
