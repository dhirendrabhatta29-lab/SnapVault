package com.snapvault.app.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.provider.Settings
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.snapvault.app.data.local.AppDarkMode
import com.snapvault.app.data.local.AppThemeStyle
import com.snapvault.app.ui.components.formatDateTime
import com.snapvault.app.ui.components.openAllFilesAccessSettings
import com.snapvault.app.ui.components.openManageMediaSettings
import com.snapvault.app.ui.components.rememberSilentTrashAccessState
import com.snapvault.app.ui.theme.*
import com.snapvault.app.ui.viewmodel.KeyStatusUi
import com.snapvault.app.ui.viewmodel.VerificationStatus

private data class GeminiModelPreset(
    val id: String,
    val note: String
)

private val GEMINI_MODEL_PRESETS = listOf(
    GeminiModelPreset("gemini-3.8-flash", "Best quality"),
    GeminiModelPreset("gemini-3.6-flash", "Balanced"),
    GeminiModelPreset("gemini-3.5-flash-lite", "Fast & high volume"),
    GeminiModelPreset("gemini-3.1-flash-lite", "Lightweight"),
    GeminiModelPreset("gemini-2.5-flash-lite", "Legacy fallback")
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    initialGeminiKey: String,
    initialTmdbKey: String,
    selectedGeminiModel: String,
    geminiStatus: KeyStatusUi,
    tmdbStatus: KeyStatusUi,
    autoScanEnabled: Boolean,
    autoScanIntervalMinutes: Long,
    themeStyle: AppThemeStyle,
    darkMode: AppDarkMode,
    isScanning: Boolean,
    scanFolders: Set<String>,
    availableFolders: List<String>,
    lastBackgroundSyncMillis: Long,
    lastBackgroundSyncStatus: String,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onScanNew: () -> Unit,
    onImportPhotos: () -> Unit,
    onRescanAll: () -> Unit,
    onLoadFolders: () -> Unit,
    onToggleScanFolder: (String) -> Unit,
    onVerifyGemini: (String) -> Unit,
    onSelectGeminiModel: (String) -> Unit,
    onVerifyTmdb: (String) -> Unit,
    onUpdateAutoScan: (Boolean, Long) -> Unit,
    onTestBackgroundSync: () -> Unit,
    onSelectThemeStyle: (AppThemeStyle) -> Unit,
    onSelectDarkMode: (AppDarkMode) -> Unit
) {
    val context = LocalContext.current
    val trashAccess = rememberSilentTrashAccessState()

    LaunchedEffect(Unit) {
        onLoadFolders()
    }

    var geminiKey by remember { mutableStateOf(initialGeminiKey) }
    var tmdbKey by remember { mutableStateOf(initialTmdbKey) }
    var showGeminiKey by remember { mutableStateOf(false) }
    var showTmdbKey by remember { mutableStateOf(false) }
    var showInstagramLoginDialog by remember { mutableStateOf(false) }

    val isPreset = remember(selectedGeminiModel) {
        GEMINI_MODEL_PRESETS.any { it.id == selectedGeminiModel }
    }
    var useCustomModel by remember(selectedGeminiModel) { mutableStateOf(!isPreset) }
    var customModelInput by remember(selectedGeminiModel) {
        mutableStateOf(if (isPreset) "" else selectedGeminiModel)
    }

    var showRescanDialog by remember { mutableStateOf(false) }

    val intervalOptions = listOf(15L to "15m", 60L to "1h", 360L to "6h")
    val dividerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Settings",
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            // --- 1. LIBRARY & ACTIONS ---
            item {
                SectionHeader(title = "Library & Actions")
                Card(
                    colors = snapCardColors(),
                    border = snapCardBorder(),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingsActionRow(
                            icon = Icons.Default.Refresh,
                            title = "Scan New Screenshots",
                            subtitle = if (isScanning) "Scanning library..." else "Detect & analyze recent screenshots",
                            enabled = !isScanning,
                            trailing = {
                                if (isScanning) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                }
                            },
                            onClick = onScanNew
                        )

                        HorizontalDivider(thickness = 0.5.dp, color = dividerColor)

                        SettingsActionRow(
                            icon = Icons.Default.AddPhotoAlternate,
                            title = "Import Photos from Device",
                            subtitle = "Pick camera photos, posters, or receipts",
                            enabled = !isScanning,
                            onClick = onImportPhotos
                        )

                        HorizontalDivider(thickness = 0.5.dp, color = dividerColor)

                        SettingsActionRow(
                            icon = Icons.Default.AutoAwesome,
                            title = "Rescan All Active Items",
                            subtitle = "Re-analyze using $selectedGeminiModel",
                            enabled = !isScanning,
                            onClick = { showRescanDialog = true }
                        )

                        HorizontalDivider(thickness = 0.5.dp, color = dividerColor)

                        SettingsActionRow(
                            icon = Icons.AutoMirrored.Filled.Login,
                            title = "Sign in to Instagram (for Reels)",
                            subtitle = "Optional one-time login so shared Reels can read full captions & frames",
                            onClick = { showInstagramLoginDialog = true }
                        )
                    }
                }
            }

            // --- 1b. FOLDERS TO SCAN ---
            item {
                SectionHeader(title = "Folders to Scan")
                Card(
                    colors = snapCardColors(),
                    border = snapCardBorder(),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Selected: ${scanFolders.size} folder${if (scanFolders.size == 1) "" else "s"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = onLoadFolders,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text("Refresh Folders", style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            availableFolders.forEach { folder ->
                                val selected = folder in scanFolders
                                FilterChip(
                                    selected = selected,
                                    onClick = { onToggleScanFolder(folder) },
                                    leadingIcon = if (selected) {
                                        {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null,
                                    label = { Text(folder, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                )
                            }
                        }
                    }
                }
            }

            // --- 2. API KEYS & VERIFICATION ---
            item {
                SectionHeader(title = "API Keys & Verification")
                Card(
                    colors = snapCardColors(),
                    border = snapCardBorder(),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Google Gemini API",
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                VerificationPill(
                                    status = geminiStatus,
                                    verifiedLabel = "Verified • $selectedGeminiModel"
                                )
                            }
                            OutlinedTextField(
                                value = geminiKey,
                                onValueChange = { geminiKey = it },
                                label = { Text("Gemini API Key") },
                                singleLine = true,
                                visualTransformation = if (showGeminiKey) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showGeminiKey = !showGeminiKey }) {
                                        Icon(
                                            if (showGeminiKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = "Toggle visibility"
                                        )
                                    }
                                },
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Gemini Model",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    GEMINI_MODEL_PRESETS.forEach { preset ->
                                        val selected = !useCustomModel && selectedGeminiModel == preset.id
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                useCustomModel = false
                                                onSelectGeminiModel(preset.id)
                                            },
                                            label = {
                                                Text(
                                                    text = "${preset.id} (${preset.note})",
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        )
                                    }
                                    FilterChip(
                                        selected = useCustomModel,
                                        onClick = { useCustomModel = true },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.Edit,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = { Text("Custom") }
                                    )
                                }

                                if (useCustomModel) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = customModelInput,
                                            onValueChange = { customModelInput = it },
                                            label = { Text("Custom model ID") },
                                            placeholder = { Text("e.g. gemini-3.8-flash") },
                                            singleLine = true,
                                            shape = MaterialTheme.shapes.medium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        FilledTonalButton(
                                            onClick = {
                                                if (customModelInput.isNotBlank()) {
                                                    onSelectGeminiModel(customModelInput.trim())
                                                }
                                            },
                                            enabled = customModelInput.isNotBlank()
                                        ) {
                                            Text("Use")
                                        }
                                    }
                                }
                            }

                            Text(
                                text = geminiStatus.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = statusDetailColor(geminiStatus.status)
                            )
                            Button(
                                onClick = {
                                    if (useCustomModel && customModelInput.isNotBlank()) {
                                        onSelectGeminiModel(customModelInput.trim())
                                    }
                                    onVerifyGemini(geminiKey)
                                },
                                enabled = geminiStatus.status != VerificationStatus.CHECKING,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                            ) {
                                if (geminiStatus.status == VerificationStatus.CHECKING) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Verifying Gemini Key...")
                                } else {
                                    Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Save & Verify Gemini Key")
                                }
                            }
                        }

                        HorizontalDivider(thickness = 0.5.dp, color = dividerColor)

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "TMDb Movie API",
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                VerificationPill(tmdbStatus)
                            }
                            OutlinedTextField(
                                value = tmdbKey,
                                onValueChange = { tmdbKey = it },
                                label = { Text("TMDb v3 Key or Read Access Token") },
                                singleLine = true,
                                visualTransformation = if (showTmdbKey) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showTmdbKey = !showTmdbKey }) {
                                        Icon(
                                            if (showTmdbKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = "Toggle visibility"
                                        )
                                    }
                                },
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = tmdbStatus.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = statusDetailColor(tmdbStatus.status)
                            )
                            FilledTonalButton(
                                onClick = { onVerifyTmdb(tmdbKey) },
                                enabled = tmdbStatus.status != VerificationStatus.CHECKING,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                            ) {
                                if (tmdbStatus.status == VerificationStatus.CHECKING) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Verifying TMDb Key...")
                                } else {
                                    Icon(Icons.Default.MovieFilter, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Save & Verify TMDb Key")
                                }
                            }
                        }

                        HorizontalDivider(thickness = 0.5.dp, color = dividerColor)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(
                                    text = "Built-in Keyless APIs",
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "AniList (Anime), TMDb TV (Series), and TikTok / YouTube oEmbed are active with no extra keys required.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = KeepGreen.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "Active",
                                    color = KeepGreen,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // --- 3. SILENT TRASH & MEDIA ACCESS ---
            item {
                SectionHeader(title = "Silent Trash & Media Access")
                Card(
                    colors = snapCardColors(),
                    border = snapCardBorder(),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(
                                    text = "Zero-Popup Move to Trash",
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Swipe-left in Cleaner moves images to Android Trash instead of deleting permanently.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = if (trashAccess.isSilentTrashReady) KeepGreen.copy(alpha = 0.14f)
                                else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = if (trashAccess.isSilentTrashReady) "Silent Active" else "Prompting",
                                    color = if (trashAccess.isSilentTrashReady) KeepGreen
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        if (trashAccess.supportsManageMedia) {
                            HorizontalDivider(thickness = 0.5.dp, color = dividerColor)
                            PermissionActionRow(
                                title = "Media Management Access",
                                subtitle = "Move media to Trash without confirmation dialogs (Android 12+)",
                                granted = trashAccess.isManageMediaGranted,
                                buttonLabel = if (trashAccess.isManageMediaGranted) "Granted" else "Allow",
                                onClick = { openManageMediaSettings(context) }
                            )
                        }

                        if (trashAccess.supportsAllFiles) {
                            HorizontalDivider(thickness = 0.5.dp, color = dividerColor)
                            PermissionActionRow(
                                title = "All Files Access",
                                subtitle = "Fallback storage access for silent Trash (Android 11+)",
                                granted = trashAccess.isAllFilesGranted,
                                buttonLabel = if (trashAccess.isAllFilesGranted) "Granted" else "Allow",
                                onClick = { openAllFilesAccessSettings(context) }
                            )
                        }
                    }
                }
            }

            // --- 4. APPEARANCE & THEME ---
            item {
                SectionHeader(title = "Appearance & Theme")
                Card(
                    colors = snapCardColors(),
                    border = snapCardBorder(),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Visual Style",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        AppThemeStyle.entries.forEach { style ->
                            ThemeStyleOptionCard(
                                style = style,
                                selected = themeStyle == style,
                                onClick = { onSelectThemeStyle(style) }
                            )
                        }

                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Color Mode",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            AppDarkMode.entries.forEachIndexed { index, mode ->
                                SegmentedButton(
                                    selected = darkMode == mode,
                                    onClick = { onSelectDarkMode(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = AppDarkMode.entries.size,
                                        baseShape = RoundedCornerShape(12.dp)
                                    ),
                                    border = SegmentedButtonDefaults.borderStroke(
                                        color = dividerColor,
                                        width = 0.5.dp
                                    ),
                                    colors = SegmentedButtonDefaults.colors(
                                        activeContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        activeContentColor = MaterialTheme.colorScheme.onSurface,
                                        inactiveContainerColor = Color.Transparent,
                                        inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                ) {
                                    Text(mode.label, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            // --- 5. BACKGROUND AUTO-SCAN ---
            item {
                SectionHeader(title = "Background Auto-Scan")
                Card(
                    colors = snapCardColors(),
                    border = snapCardBorder(),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "Auto-Scan via WorkManager",
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Silently sort new screenshots when online and battery isn't low.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = autoScanEnabled,
                                onCheckedChange = { onUpdateAutoScan(it, autoScanIntervalMinutes) }
                            )
                        }

                        if (autoScanEnabled) {
                            HorizontalDivider(thickness = 0.5.dp, color = dividerColor)
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                intervalOptions.forEachIndexed { index, (mins, label) ->
                                    SegmentedButton(
                                        selected = autoScanIntervalMinutes == mins,
                                        onClick = { onUpdateAutoScan(true, mins) },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = index,
                                            count = intervalOptions.size,
                                            baseShape = RoundedCornerShape(12.dp)
                                        ),
                                        border = SegmentedButtonDefaults.borderStroke(
                                            color = dividerColor,
                                            width = 0.5.dp
                                        ),
                                        colors = SegmentedButtonDefaults.colors(
                                            activeContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            activeContentColor = MaterialTheme.colorScheme.onSurface,
                                            inactiveContainerColor = Color.Transparent,
                                            inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    ) {
                                        Text("Every $label", maxLines = 1)
                                    }
                                }
                            }
                        }

                        HorizontalDivider(thickness = 0.5.dp, color = dividerColor)

                        val syncLabel = if (lastBackgroundSyncMillis > 0L) {
                            "Last sync: ${formatDateTime(lastBackgroundSyncMillis)} • $lastBackgroundSyncStatus"
                        } else {
                            "Last sync: $lastBackgroundSyncStatus"
                        }
                        Text(
                            text = syncLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onTestBackgroundSync,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Test Sync Now", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.BatterySaver, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Battery Settings", maxLines = 1)
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showInstagramLoginDialog) {
        InstagramLoginDialog(
            onDismiss = {
                CookieManager.getInstance().flush()
                showInstagramLoginDialog = false
            }
        )
    }

    if (showRescanDialog) {
        AlertDialog(
            onDismissRequest = { showRescanDialog = false },
            icon = { Icon(Icons.Default.Refresh, contentDescription = null) },
            title = { Text("Rescan All Items?") },
            text = {
                Text("This will reset analysis status on all active screenshots and photos and re-analyze them using \"$selectedGeminiModel\" and your TMDb key.")
            },
            confirmButton = {
                Button(onClick = {
                    showRescanDialog = false
                    onRescanAll()
                }) {
                    Text("Rescan All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRescanDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 8.dp, start = 2.dp)
    )
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (trailing != null) {
            trailing()
        } else {
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun PermissionActionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    buttonLabel: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        FilledTonalButton(
            onClick = onClick,
            shape = RoundedCornerShape(999.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            modifier = Modifier.defaultMinSize(minWidth = 84.dp, minHeight = 36.dp),
            colors = if (granted) {
                ButtonDefaults.filledTonalButtonColors(
                    containerColor = KeepGreen.copy(alpha = 0.14f),
                    contentColor = KeepGreen
                )
            } else {
                ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            }
        ) {
            if (granted) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(buttonLabel, maxLines = 1, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun VerificationPill(
    status: KeyStatusUi,
    verifiedLabel: String = "Verified"
) {
    val (bg, fg, label, icon) = when (status.status) {
        VerificationStatus.VERIFIED -> Quad(
            KeepGreen.copy(alpha = 0.14f), KeepGreen, verifiedLabel, Icons.Default.CheckCircle
        )
        VerificationStatus.CHECKING -> Quad(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            "Checking",
            Icons.Default.Sync
        )
        VerificationStatus.FAILED -> Quad(
            DeleteRed.copy(alpha = 0.14f), DeleteRed, "Not Verified", Icons.Default.ErrorOutline
        )
        VerificationStatus.UNVERIFIED -> Quad(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            "Not Verified",
            Icons.AutoMirrored.Filled.HelpOutline
        )
    }

    Surface(color = bg, shape = RoundedCornerShape(999.dp)) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
            Text(
                text = label,
                color = fg,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun statusDetailColor(status: VerificationStatus): Color = when (status) {
    VerificationStatus.VERIFIED -> KeepGreen
    VerificationStatus.FAILED -> DeleteRed
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
private fun ThemeStyleOptionCard(
    style: AppThemeStyle,
    selected: Boolean,
    onClick: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current

    val (previewBg, previewCard, previewAccent) = when (style) {
        AppThemeStyle.MATERIAL_EXPRESSIVE -> if (isDark) {
            Triple(
                Brush.linearGradient(listOf(Color(0xFF0E0E12), Color(0xFF1A1A24))),
                Color(0xFF23232E),
                Color(0xFFC4B5FD)
            )
        } else {
            Triple(
                Brush.linearGradient(listOf(Color(0xFFFAFAFC), Color(0xFFF0F0F5))),
                Color.White,
                Color(0xFF5B4BDB)
            )
        }

        AppThemeStyle.LIQUID_GLASS -> if (isDark) {
            Triple(
                Brush.linearGradient(listOf(Color(0xFF090D16), Color(0xFF0E1320))),
                Color.White.copy(alpha = 0.12f),
                Color(0xFF93C5FD)
            )
        } else {
            Triple(
                Brush.linearGradient(listOf(Color(0xFFEEF3FA), Color(0xFFF5F2FA))),
                Color.White.copy(alpha = 0.78f),
                Color(0xFF2563EB)
            )
        }

        AppThemeStyle.CLASSIC -> if (isDark) {
            Triple(
                Brush.linearGradient(listOf(Color(0xFF0E1015), Color(0xFF161920))),
                Color(0xFF20242E),
                Color(0xFFA5B4FC)
            )
        } else {
            Triple(
                Brush.linearGradient(listOf(Color(0xFFF9FAFB), Color(0xFFF1F3F7))),
                Color.White,
                Color(0xFF4F46E5)
            )
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
        } else {
            Color.Transparent
        },
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(
            width = if (selected) 1.dp else 0.5.dp,
            color = if (selected) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 48.dp, height = 38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(previewBg)
                    .padding(5.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(previewCard)
                    )
                    Box(
                        modifier = Modifier
                            .width(20.dp)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(previewAccent)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = style.label,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = style.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selected) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InstagramLoginDialog(onDismiss: () -> Unit) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isConnected by remember {
        mutableStateOf(
            CookieManager.getInstance()
                .getCookie("https://www.instagram.com")
                .orEmpty()
                .contains("sessionid=")
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            CookieManager.getInstance().flush()
            webViewRef?.stopLoading()
            webViewRef?.destroy()
            webViewRef = null
        }
    }

    Dialog(
        onDismissRequest = {
            CookieManager.getInstance().flush()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Sign in to Instagram",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isConnected) {
                                Surface(
                                    color = KeepGreen.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = "Connected ✓",
                                        color = KeepGreen,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                CookieManager.getInstance().flush()
                                onDismiss()
                            }
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    },
                    actions = {
                        IconButton(onClick = { webViewRef?.reload() }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reload")
                        }
                        TextButton(
                            onClick = {
                                CookieManager.getInstance().flush()
                                onDismiss()
                            }
                        ) {
                            Text("Done", fontWeight = FontWeight.SemiBold)
                        }
                    }
                )
            }
        ) { innerPadding ->
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        val cookieManager = CookieManager.getInstance()
                        cookieManager.setAcceptCookie(true)
                        cookieManager.setAcceptThirdPartyCookies(this, true)
                        @Suppress("DEPRECATION")
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            databaseEnabled = true
                            loadsImagesAutomatically = true
                            javaScriptCanOpenWindowsAutomatically = true
                            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                            userAgentString =
                                "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.6778.135 Mobile Safari/537.36"
                        }
                        webChromeClient = WebChromeClient()
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val scheme = request?.url?.scheme?.lowercase()
                                return scheme != "http" && scheme != "https"
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                val cm = CookieManager.getInstance()
                                cm.flush()
                                val cookies = cm.getCookie("https://www.instagram.com").orEmpty()
                                if (cookies.contains("sessionid=")) {
                                    isConnected = true
                                }
                            }
                        }
                        loadUrl("https://www.instagram.com/accounts/login/")
                        webViewRef = this
                    }
                }
            )
        }
    }
}
