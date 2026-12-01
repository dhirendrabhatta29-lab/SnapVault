package com.snapvault.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.snapvault.app.data.local.AppDarkMode
import com.snapvault.app.data.local.AppThemeStyle
import com.snapvault.app.ui.components.hasGlobalDeletePermission
import com.snapvault.app.ui.components.launchGlobalDeletePermissionSettings
import com.snapvault.app.ui.theme.*
import com.snapvault.app.ui.viewmodel.KeyStatusUi
import com.snapvault.app.ui.viewmodel.VerificationStatus

private val GEMINI_MODEL_OPTIONS = listOf(
    "gemini-3.5-flash-lite",
    "gemini-2.5-flash-lite",
    "gemini-2.5-flash",
    "gemini-2.5-pro",
    "gemini-2.0-flash"
)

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

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasSilentDelete by remember { mutableStateOf(hasGlobalDeletePermission(context)) }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasSilentDelete = hasGlobalDeletePermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val intervalOptions = listOf(15L to "15m", 60L to "1h", 360L to "6h")

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
                        // Gemini Key + inline Verify button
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

                            FilledIconButton(
                                onClick = { onVerifyGemini(geminiKey) },
                                enabled = geminiStatus.status != VerificationStatus.CHECKING,
                                modifier = Modifier.size(48.dp)
                            ) {
                                if (geminiStatus.status == VerificationStatus.CHECKING) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Icon(
                                        when (geminiStatus.status) {
                                            VerificationStatus.VERIFIED -> Icons.Default.Check
                                            VerificationStatus.FAILED -> Icons.Default.Refresh
                                            else -> Icons.Default.VerifiedUser
                                        },
                                        contentDescription = "Save & Verify Gemini Key"
                                    )
                                }
                            }
                        }

                        Text(
                            text = geminiStatus.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = statusDetailColor(geminiStatus.status)
                        )

                        // Compact ExposedDropdownMenuBox for Gemini Model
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
                                onDismissRequest = { modelDropdownExpanded = false }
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
                                FilledTonalIconButton(
                                    onClick = { onSelectGeminiModel(customModelDraft) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = "Apply custom model")
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                        // TMDb Key + inline Verify button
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

                            FilledTonalIconButton(
                                onClick = { onVerifyTmdb(tmdbKey) },
                                enabled = tmdbStatus.status != VerificationStatus.CHECKING,
                                modifier = Modifier.size(48.dp)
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
                                        contentDescription = "Save & Verify TMDb Key"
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

            // --- 2. FOLDERS TO SCAN & AUTO-SCAN ---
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
                        // Single clean clickable row for Folders to Scan
                        val previewNames = selectedFolders.sorted().take(2).joinToString(", ")
                        val extraSuffix = if (selectedFolders.size > 2) " +${selectedFolders.size - 2}" else ""
                        Surface(
                            onClick = {
                                onOpenFolderPicker()
                                showFolderSheet = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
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

                        // Manual Scan button (moved from Home to Settings)
                        FilledTonalButton(
                            onClick = onScanNow,
                            enabled = !isScanning,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isScanning) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("Scanning Screenshots...")
                            } else {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Scan New Screenshots Now")
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                        // Global permission for silent file deletion in Cleaner
                        Surface(
                            onClick = { launchGlobalDeletePermissionSettings(context) },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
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
                                        shape = SegmentedButtonDefaults.itemShape(index, intervalOptions.size)
                                    ) {
                                        Text("Every $label", maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // --- 3. APPEARANCE & THEMING ---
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
                                    shape = SegmentedButtonDefaults.itemShape(index, AppDarkMode.entries.size)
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

    // Searchable Folders to Scan ModalBottomSheet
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

        ModalBottomSheet(onDismissRequest = { showFolderSheet = false }) {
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
private fun VerificationPill(status: KeyStatusUi) {
    val (bg, fg, label, icon) = when (status.status) {
        VerificationStatus.VERIFIED -> Quad(
            KeepGreen.copy(alpha = 0.18f), KeepGreen, "Verified", Icons.Default.CheckCircle
        )
        VerificationStatus.CHECKING -> Quad(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
            MaterialTheme.colorScheme.primary,
            "Checking",
            Icons.Default.Sync
        )
        VerificationStatus.FAILED -> Quad(
            DeleteRed.copy(alpha = 0.18f), DeleteRed, "Not Verified", Icons.Default.ErrorOutline
        )
        VerificationStatus.UNVERIFIED -> Quad(
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f),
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
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.35f)
        },
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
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
