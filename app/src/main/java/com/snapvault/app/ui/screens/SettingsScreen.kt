package com.snapvault.app.ui.screens

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.snapvault.app.data.local.AppDarkMode
import com.snapvault.app.data.local.AppThemeStyle
import com.snapvault.app.ui.components.hasGlobalDeletePermission
import com.snapvault.app.ui.components.launchGlobalDeletePermissionSettings
import com.snapvault.app.ui.components.snapBlurBorder
import com.snapvault.app.ui.components.snapBlurStyle
import com.snapvault.app.ui.theme.*
import com.snapvault.app.ui.viewmodel.KeyStatusUi
import com.snapvault.app.ui.viewmodel.VerificationStatus
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect

private val GEMINI_MODEL_OPTIONS = listOf(
    "gemini-3.5-flash-lite",
    "gemini-2.5-flash-lite",
    "gemini-2.5-flash",
    "gemini-2.5-pro",
    "gemini-2.0-flash"
)

private fun hasInstagramSessionCookie(): Boolean = runCatching {
    CookieManager.getInstance()
        .getCookie("https://www.instagram.com")
        .orEmpty()
        .contains("sessionid=")
}.getOrDefault(false)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    initialGeminiKey: String,
    initialTmdbKey: String,
    geminiModel: String,
    geminiStatus: KeyStatusUi,
    tmdbStatus: KeyStatusUi,
    autoScanEnabled: Boolean,
    autoScanIntervalMinutes: Long,
    isScanning: Boolean,
    availableFolders: List<String>,
    selectedFolders: Set<String>,
    themeStyle: AppThemeStyle,
    darkMode: AppDarkMode,
    hazeState: HazeState,
    onBack: () -> Unit,
    onVerifyGemini: (String) -> Unit,
    onVerifyTmdb: (String) -> Unit,
    onSelectGeminiModel: (String) -> Unit,
    onScanNow: () -> Unit,
    onOpenFolderPicker: () -> Unit,
    onToggleFolder: (String) -> Unit,
    onUpdateAutoScan: (Boolean, Long) -> Unit,
    onSelectThemeStyle: (AppThemeStyle) -> Unit,
    onSelectDarkMode: (AppDarkMode) -> Unit
) {
    var geminiKey by remember { mutableStateOf(initialGeminiKey) }
    var tmdbKey by remember { mutableStateOf(initialTmdbKey) }
    var showGeminiKey by remember { mutableStateOf(false) }
    var showTmdbKey by remember { mutableStateOf(false) }

    var modelDropdownExpanded by remember { mutableStateOf(false) }
    var showCustomModelInput by remember { mutableStateOf(geminiModel !in GEMINI_MODEL_OPTIONS) }
    var customModelDraft by remember(geminiModel) { mutableStateOf(geminiModel) }

    var showFolderSheet by remember { mutableStateOf(false) }
    var folderQuery by remember { mutableStateOf("") }
    var showInstagramLoginDialog by remember { mutableStateOf(false) }
    var isInstagramConnected by remember { mutableStateOf(hasInstagramSessionCookie()) }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasSilentDelete by remember { mutableStateOf(hasGlobalDeletePermission(context)) }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasSilentDelete = hasGlobalDeletePermission(context)
                isInstagramConnected = hasInstagramSessionCookie()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val intervalOptions = listOf(15L to "15m", 60L to "1h", 360L to "6h")
    val blurStyle = snapBlurStyle()
    val darkControlBg = snapDarkControlSurfaceColor()
    val darkMenuBg = snapMenuSurfaceColor()
    val controlBorder = snapBlurBorder()

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    Box(
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .size(40.dp)
                            .clip(CircleShape)
                            .hazeEffect(state = hazeState, style = blurStyle)
                            .border(controlBorder, CircleShape)
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // --- 1. API KEYS & COMPACT MODEL DROPDOWN ---
            item {
                Text(
                    text = "API Keys & Gemini Model",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Card(
                    colors = snapCardColors(),
                    border = snapCardBorder(),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Google Gemini API", fontWeight = FontWeight.SemiBold)
                            VerificationPill(geminiStatus)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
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
                                modifier = Modifier.weight(1f)
                            )

                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .hazeEffect(state = hazeState, style = blurStyle)
                                    .border(controlBorder, CircleShape)
                                    .clickable(enabled = geminiStatus.status != VerificationStatus.CHECKING) {
                                        onVerifyGemini(geminiKey)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (geminiStatus.status == VerificationStatus.CHECKING) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    Icon(
                                        when (geminiStatus.status) {
                                            VerificationStatus.VERIFIED -> Icons.Default.Check
                                            VerificationStatus.FAILED -> Icons.Default.Refresh
                                            else -> Icons.Default.VerifiedUser
                                        },
                                        contentDescription = "Save & Verify Gemini Key",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        Text(
                            text = geminiStatus.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = statusDetailColor(geminiStatus.status)
                        )

                        ExposedDropdownMenuBox(
                            expanded = modelDropdownExpanded,
                            onExpandedChange = { modelDropdownExpanded = !modelDropdownExpanded }
                        ) {
                            OutlinedTextField(
                                value = if (showCustomModelInput) "Custom ($geminiModel)" else geminiModel,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Gemini Model") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = modelDropdownExpanded) },
                                singleLine = true,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(
                                expanded = modelDropdownExpanded,
                                onDismissRequest = { modelDropdownExpanded = false },
                                containerColor = darkMenuBg
                            ) {
                                GEMINI_MODEL_OPTIONS.forEach { modelOption ->
                                    DropdownMenuItem(
                                        text = { Text(modelOption) },
                                        trailingIcon = {
                                            if (!showCustomModelInput && geminiModel == modelOption) {
                                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                            }
                                        },
                                        onClick = {
                                            showCustomModelInput = false
                                            modelDropdownExpanded = false
                                            onSelectGeminiModel(modelOption)
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Custom model...") },
                                    onClick = {
                                        showCustomModelInput = true
                                        modelDropdownExpanded = false
                                    }
                                )
                            }
                        }

                        if (showCustomModelInput) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = customModelDraft,
                                    onValueChange = { customModelDraft = it },
                                    label = { Text("Custom model ID") },
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .hazeEffect(state = hazeState, style = blurStyle)
                                        .border(controlBorder, CircleShape)
                                        .clickable { onSelectGeminiModel(customModelDraft) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = "Apply custom model",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("TMDb Movie API", fontWeight = FontWeight.SemiBold)
                            VerificationPill(tmdbStatus)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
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
                                modifier = Modifier.weight(1f)
                            )

                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .hazeEffect(state = hazeState, style = blurStyle)
                                    .border(controlBorder, CircleShape)
                                    .clickable(enabled = tmdbStatus.status != VerificationStatus.CHECKING) {
                                        onVerifyTmdb(tmdbKey)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (tmdbStatus.status == VerificationStatus.CHECKING) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(
                                        when (tmdbStatus.status) {
                                            VerificationStatus.VERIFIED -> Icons.Default.Check
                                            VerificationStatus.FAILED -> Icons.Default.Refresh
                                            else -> Icons.Default.VerifiedUser
                                        },
                                        contentDescription = "Save & Verify TMDb Key",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        Text(
                            text = tmdbStatus.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = statusDetailColor(tmdbStatus.status)
                        )
                    }
                }
            }

            // --- 2. INSTAGRAM & LINK ANALYZERS ---
            item {
                Text(
                    text = "Instagram & Link Analyzers",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Card(
                    colors = snapCardColors(),
                    border = snapCardBorder(),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Instagram WebView Sign-In row
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .hazeEffect(state = hazeState, style = blurStyle)
                                .border(controlBorder, RoundedCornerShape(14.dp))
                                .clickable { showInstagramLoginDialog = true }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Login,
                                    contentDescription = null,
                                    tint = if (isInstagramConnected) KeepGreen else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Sign in to Instagram (for Reels)",
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (isInstagramConnected) {
                                            "Signed in • Reel captions, posters & visual frames unlocked"
                                        } else {
                                            "Sign in once so SnapVault can read login-walled Reels"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isInstagramConnected) KeepGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusBadgePill(
                                    label = if (isInstagramConnected) "Connected" else "Sign in",
                                    active = isInstagramConnected
                                )
                            }
                        }

                        // YouTube & TikTok Link Analyzers row
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .hazeEffect(state = hazeState, style = blurStyle)
                                .border(controlBorder, RoundedCornerShape(14.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SmartDisplay,
                                    contentDescription = null,
                                    tint = KeepGreen,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "YouTube & TikTok Link Analyzers",
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Built-in oEmbed, short-link resolver (vt/vm/youtu.be) & Gemini visual analysis",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusBadgePill(label = "Active", active = true)
                            }
                        }
                    }
                }
            }

            // --- 3. FOLDERS TO SCAN & AUTO-SCAN ---
            item {
                Text(
                    text = "Scanning & Folders",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Card(
                    colors = snapCardColors(),
                    border = snapCardBorder(),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val previewNames = selectedFolders.sorted().take(2).joinToString(", ")
                        val extraSuffix = if (selectedFolders.size > 2) " +${selectedFolders.size - 2}" else ""
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .hazeEffect(state = hazeState, style = blurStyle)
                                .border(controlBorder, RoundedCornerShape(14.dp))
                                .clickable {
                                    onOpenFolderPicker()
                                    showFolderSheet = true
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Folders to Scan", fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "${selectedFolders.size} selected ($previewNames$extraSuffix)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    Icons.Default.ChevronRight,
                                    contentDescription = "Choose folders",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clip(CircleShape)
                                .hazeEffect(state = hazeState, style = blurStyle)
                                .border(controlBorder, CircleShape)
                                .clickable(enabled = !isScanning, onClick = onScanNow),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                if (isScanning) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Scanning Screenshots...", fontWeight = FontWeight.SemiBold)
                                } else {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Scan New Screenshots Now", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .hazeEffect(state = hazeState, style = blurStyle)
                                .border(controlBorder, RoundedCornerShape(14.dp))
                                .clickable { launchGlobalDeletePermissionSettings(context) }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Silent File Deletion", fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = if (hasSilentDelete) {
                                            "Enabled • Cleaner deletes without confirmation popups"
                                        } else {
                                            "Tap to allow global media delete without prompts"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (hasSilentDelete) KeepGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = if (hasSilentDelete) Icons.Default.CheckCircle else Icons.Default.ChevronRight,
                                    contentDescription = "Manage silent delete permission",
                                    tint = if (hasSilentDelete) KeepGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Auto-Scan via WorkManager", fontWeight = FontWeight.SemiBold)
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
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                intervalOptions.forEachIndexed { index, (mins, label) ->
                                    SegmentedButton(
                                        selected = autoScanIntervalMinutes == mins,
                                        onClick = { onUpdateAutoScan(true, mins) },
                                        shape = SegmentedButtonDefaults.itemShape(index, intervalOptions.size),
                                        colors = SegmentedButtonDefaults.colors(
                                            inactiveContainerColor = darkControlBg
                                        )
                                    ) {
                                        Text("Every $label", maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // --- 4. APPEARANCE & THEMING ---
            item {
                Text(
                    text = "Appearance & Theme",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Card(
                    colors = snapCardColors(),
                    border = snapCardBorder(),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Visual Style",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        AppThemeStyle.entries.forEach { style ->
                            ThemeStyleOptionCard(
                                style = style,
                                selected = themeStyle == style,
                                onClick = { onSelectThemeStyle(style) }
                            )
                        }

                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Color Mode",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            AppDarkMode.entries.forEachIndexed { index, mode ->
                                SegmentedButton(
                                    selected = darkMode == mode,
                                    onClick = { onSelectDarkMode(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(index, AppDarkMode.entries.size),
                                    colors = SegmentedButtonDefaults.colors(
                                        inactiveContainerColor = darkControlBg
                                    )
                                ) {
                                    Text(mode.label, maxLines = 1)
                                }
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
                isInstagramConnected = hasInstagramSessionCookie()
                showInstagramLoginDialog = false
            }
        )
    }

    if (showFolderSheet) {
        val sortedFilteredFolders = remember(availableFolders, selectedFolders, folderQuery) {
            val q = folderQuery.trim().lowercase()
            availableFolders
                .filter { q.isBlank() || it.lowercase().contains(q) }
                .sortedWith(
                    compareByDescending<String> { it in selectedFolders }
                        .thenByDescending { it.equals("Screenshots", ignoreCase = true) }
                        .thenBy { it.lowercase() }
                )
        }

        ModalBottomSheet(
            onDismissRequest = { showFolderSheet = false },
            containerColor = darkMenuBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Folders to Scan",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${selectedFolders.size} selected",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                OutlinedTextField(
                    value = folderQuery,
                    onValueChange = { folderQuery = it },
                    placeholder = { Text("Search folders...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (folderQuery.isNotBlank()) {
                            IconButton(onClick = { folderQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                ) {
                    items(sortedFilteredFolders, key = { it }) { folder ->
                        val checked = folder in selectedFolders
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onToggleFolder(folder) }
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { onToggleFolder(folder) }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = folder,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusBadgePill(label: String, active: Boolean) {
    val bg = if (active) KeepGreen.copy(alpha = 0.22f) else snapDarkControlSurfaceColor()
    val fg = if (active) KeepGreen else MaterialTheme.colorScheme.onSurface
    val border = if (active) BorderStroke(0.75.dp, KeepGreen.copy(alpha = 0.45f)) else snapBlurBorder()
    Surface(
        color = bg,
        shape = RoundedCornerShape(999.dp),
        border = border
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (active) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = fg, modifier = Modifier.size(13.dp))
            }
            Text(
                text = label,
                color = fg,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun VerificationPill(status: KeyStatusUi) {
    val (bg, fg, label, icon) = when (status.status) {
        VerificationStatus.VERIFIED -> Quad(
            KeepGreen.copy(alpha = 0.20f), KeepGreen, "Verified", Icons.Default.CheckCircle
        )
        VerificationStatus.CHECKING -> Quad(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
            MaterialTheme.colorScheme.primary,
            "Checking",
            Icons.Default.Sync
        )
        VerificationStatus.FAILED -> Quad(
            DeleteRed.copy(alpha = 0.20f), DeleteRed, "Not Verified", Icons.Default.ErrorOutline
        )
        VerificationStatus.UNVERIFIED -> Quad(
            snapDarkControlSurfaceColor(),
            MaterialTheme.colorScheme.onSurfaceVariant,
            "Not Verified",
            Icons.Default.HelpOutline
        )
    }

    Surface(color = bg, shape = RoundedCornerShape(999.dp)) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
            Text(label, color = fg, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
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
    val swatchBrush = when (style) {
        AppThemeStyle.MATERIAL_EXPRESSIVE -> Brush.linearGradient(
            listOf(Color(0xFF8B5CF6), Color(0xFFEC4899), Color(0xFF14B8A6))
        )
        AppThemeStyle.LIQUID_GLASS -> Brush.linearGradient(
            listOf(Color(0xFF38BDF8), Color(0xFFC4B5FD), Color(0xFF99F6E4))
        )
        AppThemeStyle.CLASSIC -> Brush.linearGradient(
            listOf(Color(0xFF4F46E5), Color(0xFF6366F1))
        )
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        } else {
            snapDarkControlSurfaceColor()
        },
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(
            width = if (selected) 2.dp else 0.75.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(swatchBrush)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(style.label, fontWeight = FontWeight.SemiBold)
                Text(
                    text = style.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selected) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary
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
    var isConnected by remember { mutableStateOf(hasInstagramSessionCookie()) }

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
            containerColor = snapMenuSurfaceColor(),
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = snapMenuSurfaceColor(),
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                        navigationIconContentColor = MaterialTheme.colorScheme.onSurface
                    ),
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
                                    color = KeepGreen.copy(alpha = 0.20f),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = "Connected",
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
                                "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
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

                            override fun doUpdateVisitedHistory(
                                view: WebView?,
                                url: String?,
                                isReload: Boolean
                            ) {
                                super.doUpdateVisitedHistory(view, url, isReload)
                                val cm = CookieManager.getInstance()
                                cm.flush()
                                if (cm.getCookie("https://www.instagram.com").orEmpty().contains("sessionid=")) {
                                    isConnected = true
                                }
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                val cm = CookieManager.getInstance()
                                cm.flush()
                                if (cm.getCookie("https://www.instagram.com").orEmpty().contains("sessionid=")) {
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
