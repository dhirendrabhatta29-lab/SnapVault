package com.snapvault.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.snapvault.app.data.local.AppThemeStyle
import com.snapvault.app.ui.screens.*
import com.snapvault.app.ui.theme.*
import com.snapvault.app.ui.viewmodel.SnapVaultViewModel

private enum class NavTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Default.Home),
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
                val isDark = LocalIsDarkTheme.current
                DisposableEffect(isDark) {
                    enableEdgeToEdge(
                        statusBarStyle = if (isDark) {
                            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(
                                android.graphics.Color.TRANSPARENT,
                                android.graphics.Color.TRANSPARENT
                            )
                        },
                        navigationBarStyle = if (isDark) {
                            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(
                                android.graphics.Color.TRANSPARENT,
                                android.graphics.Color.TRANSPARENT
                            )
                        }
                    )
                    onDispose {}
                }

                SnapVaultBackdrop {
                    SnapVaultRoot(viewModel = viewModel)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingShareIntent(intent)
    }

    private fun handleIncomingShareIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND) return
        val type = intent.type ?: return
        when {
            type == "text/plain" -> {
                val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
                if (sharedText.isNotBlank()) {
                    viewModel.ingestSharedLink(sharedText)
                }
            }
            type.startsWith("image/") -> {
                val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                if (uri != null) {
                    viewModel.ingestSharedImage(uri)
                }
            }
        }
    }
}

@Composable
private fun SnapVaultRoot(viewModel: SnapVaultViewModel) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(NavTab.HOME) }
    var showSettingsPage by remember { mutableStateOf(false) }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val screenshots by viewModel.screenshots.collectAsStateWithLifecycle()
    val cleanerQueue by viewModel.cleanerQueue.collectAsStateWithLifecycle()
    val movies by viewModel.movies.collectAsStateWithLifecycle()
    val listItems by viewModel.listItems.collectAsStateWithLifecycle()
    val calendarEvents by viewModel.calendarEvents.collectAsStateWithLifecycle()
    val savedLinks by viewModel.savedLinks.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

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
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                add(Manifest.permission.READ_MEDIA_IMAGES)
                add(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.READ_MEDIA_IMAGES)
            } else {
                add(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
            add(Manifest.permission.READ_CALENDAR)
            add(Manifest.permission.WRITE_CALENDAR)
        }.toTypedArray()
        permissionsLauncher.launch(perms)
    }

    // Multi-image Photo Picker (imports any camera photos, posters, receipts, downloads)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach { uri ->
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
            }
            viewModel.ingestPickedPhotos(uris)
        }
    }

    fun openPhotoPicker() {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    // Android 11+ scoped storage trash confirmation launcher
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

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusMessage()
    }

    if (showSettingsPage) {
        SettingsScreen(
            initialGeminiKey = viewModel.getGeminiApiKey(),
            initialTmdbKey = viewModel.getTmdbApiKey(),
            selectedGeminiModel = uiState.geminiModel,
            geminiStatus = uiState.geminiKeyStatus,
            tmdbStatus = uiState.tmdbKeyStatus,
            autoScanEnabled = uiState.autoScanEnabled,
            autoScanIntervalMinutes = uiState.autoScanIntervalMinutes,
            themeStyle = uiState.themeStyle,
            darkMode = uiState.darkMode,
            isScanning = uiState.isScanning,
            snackbarHostState = snackbarHostState,
            onBack = { showSettingsPage = false },
            onVerifyGemini = viewModel::verifyAndSaveGeminiKey,
            onSelectGeminiModel = viewModel::selectGeminiModel,
            onVerifyTmdb = viewModel::verifyAndSaveTmdbKey,
            onUpdateAutoScan = { enabled, mins -> viewModel.updateAutoScan(context, enabled, mins) },
            onSelectThemeStyle = viewModel::setThemeStyle,
            onSelectDarkMode = viewModel::setDarkMode,
            onRescanAll = viewModel::rescanAllScreenshots
        )
        return
    }

    val themeStyle = LocalAppThemeStyle.current
    val isDark = LocalIsDarkTheme.current

    val navItemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            when (themeStyle) {
                AppThemeStyle.LIQUID_GLASS -> {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.80f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        border = snapCardBorder(),
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        NavigationBar(
                            containerColor = Color.Transparent,
                            tonalElevation = 0.dp,
                            modifier = Modifier.clip(RoundedCornerShape(999.dp))
                        ) {
                            NavTab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = activeTab == tab,
                                    onClick = { activeTab = tab },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label, maxLines = 1) },
                                    colors = navItemColors
                                )
                            }
                        }
                    }
                }

                AppThemeStyle.MATERIAL_EXPRESSIVE -> {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.92f else 0.96f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.22f else 0.14f)
                        ),
                        shadowElevation = 10.dp,
                        tonalElevation = 3.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        NavigationBar(
                            containerColor = Color.Transparent,
                            tonalElevation = 0.dp,
                            modifier = Modifier.clip(RoundedCornerShape(999.dp))
                        ) {
                            NavTab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = activeTab == tab,
                                    onClick = { activeTab = tab },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label, maxLines = 1) },
                                    colors = navItemColors
                                )
                            }
                        }
                    }
                }

                AppThemeStyle.CLASSIC -> {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ) {
                        NavTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = navItemColors
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (activeTab) {
                NavTab.HOME -> HomeScreen(
                    movies = movies,
                    listItems = listItems,
                    calendarEvents = calendarEvents,
                    isScanning = uiState.isScanning,
                    hasGeminiKey = uiState.hasGeminiKey,
                    onScanClick = ::requestPermissionsAndScan,
                    onAddPhotosClick = ::openPhotoPicker,
                    onRescanAllClick = viewModel::rescanAllScreenshots,
                    onOpenSettings = { showSettingsPage = true },
                    onToggleMovieWatched = viewModel::toggleMovieWatched,
                    onDeleteMovie = viewModel::deleteMovie,
                    onToggleListItem = viewModel::toggleListItem,
                    onDeleteListItem = viewModel::deleteListItem,
                    onAddManualListItem = viewModel::addManualListItem,
                    onSyncCalendarEvent = viewModel::syncEventToCalendar,
                    onDeleteCalendarEvent = viewModel::deleteCalendarEvent
                )

                NavTab.SCREENSHOTS -> ScreenshotsScreen(
                    screenshots = screenshots,
                    onScanClick = ::requestPermissionsAndScan,
                    onAddPhotosClick = ::openPhotoPicker,
                    onAnalyzeSingle = viewModel::analyzeSingleScreenshot
                )

                NavTab.CLEANER -> CleanerScreen(
                    queue = cleanerQueue,
                    canUndo = uiState.lastKeptScreenshotId != null,
                    onKeep = viewModel::swipeRightKeep,
                    onDeleteFileKeepData = viewModel::swipeLeftDeleteFileKeepData,
                    onUndo = viewModel::undoLastKeep,
                    onScanClick = ::requestPermissionsAndScan
                )

                NavTab.LINKS -> LinksScreen(
                    links = savedLinks,
                    onAddLink = viewModel::ingestSharedLink,
                    onDeleteLink = viewModel::deleteLink
                )
            }
        }
    }
}
