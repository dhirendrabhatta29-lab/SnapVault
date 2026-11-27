package com.snapvault.app.ui.screens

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
import com.snapvault.app.data.local.AppDarkMode
import com.snapvault.app.data.local.AppThemeStyle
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
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onVerifyGemini: (String) -> Unit,
    onSelectGeminiModel: (String) -> Unit,
    onVerifyTmdb: (String) -> Unit,
    onUpdateAutoScan: (Boolean, Long) -> Unit,
    onSelectThemeStyle: (AppThemeStyle) -> Unit,
    onSelectDarkMode: (AppDarkMode) -> Unit,
    onRescanAll: () -> Unit
) {
    val context = LocalContext.current
    val trashAccess = rememberSilentTrashAccessState()

    var geminiKey by remember { mutableStateOf(initialGeminiKey) }
    var tmdbKey by remember { mutableStateOf(initialTmdbKey) }
    var showGeminiKey by remember { mutableStateOf(false) }
    var showTmdbKey by remember { mutableStateOf(false) }

    val isPreset = remember(selectedGeminiModel) {
        GEMINI_MODEL_PRESETS.any { it.id == selectedGeminiModel }
    }
    var useCustomModel by remember(selectedGeminiModel) { mutableStateOf(!isPreset) }
    var customModelInput by remember(selectedGeminiModel) {
        mutableStateOf(if (isPreset) "" else selectedGeminiModel)
    }

    var showRescanDialog by remember { mutableStateOf(false) }

    val intervalOptions = listOf(15L to "15m", 60L to "1h", 360L to "6h")

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Settings",
                        fontWeight = FontWeight.Bold,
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
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // --- 1. API KEYS & LIVE VERIFICATION ---
            item {
                SectionHeader(
                    icon = Icons.Default.Key,
                    title = "API Keys & Verification"
                )
                Card(
                    colors = snapCardColors(),
                    border = snapCardBorder(),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Gemini Key + Model Selector
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Google Gemini API",
                                    fontWeight = FontWeight.SemiBold,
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

                            // Gemini 3.x Model Selector
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Gemini Model",
                                    style = MaterialTheme.typography.labelLarge,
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
                                    .height(48.dp)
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

                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))

                        // TMDb Key
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "TMDb Movie API",
                                    fontWeight = FontWeight.SemiBold,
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
                                    .height(48.dp)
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
                    }
                }
            }

            // --- 2. SILENT MOVE-TO-TRASH & STORAGE PERMISSIONS ---
            item {
                SectionHeader(
                    icon = Icons.Default.DeleteSweep,
                    title = "Silent Trash & Media Access"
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(
                                    text = "Zero-Popup Move to Trash",
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Swipe-left in Cleaner moves images to Android Trash instead of permanently deleting them.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = if (trashAccess.isSilentTrashReady) KeepGreen.copy(alpha = 0.18f)
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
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
                            PermissionActionRow(
                                title = "Media Management Access",
                                subtitle = "Allows moving media to Trash without confirmation dialogs (Android 12+)",
                                granted = trashAccess.isManageMediaGranted,
                                buttonLabel = if (trashAccess.isManageMediaGranted) "Granted" else "Allow",
                                onClick = { openManageMediaSettings(context) }
                            )
                        }

                        if (trashAccess.supportsAllFiles) {
                            PermissionActionRow(
                                title = "All Files Access",
                                subtitle = "Fallback storage management access for silent Trash (Android 11+)",
                                granted = trashAccess.isAllFilesGranted,
                                buttonLabel = if (trashAccess.isAllFilesGranted) "Granted" else "Allow",
                                onClick = { openAllFilesAccessSettings(context) }
                            )
                        }
                    }
                }
            }

            // --- 3. LIBRARY RE-ANALYSIS (RESCAN ALL) ---
            item {
                SectionHeader(
                    icon = Icons.Default.Refresh,
                    title = "Library & Re-Analysis"
                )
                Card(
                    colors = snapCardColors(),
                    border = snapCardBorder(),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Rescan All Active Items",
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Re-analyze all non-trashed screenshots and imported photos using \"$selectedGeminiModel\" and your current TMDb key.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FilledTonalButton(
                            onClick = { showRescanDialog = true },
                            enabled = !isScanning,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            if (isScanning) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("Rescanning...")
                            } else {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Rescan All")
                            }
                        }
                    }
                }
            }

            // --- 4. APPEARANCE & THEMING ---
            item {
                SectionHeader(
                    icon = Icons.Default.Palette,
                    title = "Appearance & Theme"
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
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = AppDarkMode.entries.size,
                                        baseShape = RoundedCornerShape(14.dp)
                                    ),
                                    border = SegmentedButtonDefaults.borderStroke(
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f),
                                        width = 1.dp
                                    ),
                                    colors = SegmentedButtonDefaults.colors(
                                        activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        inactiveContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
                                        inactiveContentColor = MaterialTheme.colorScheme.onSurface
                                    )
                                ) {
                                    Text(mode.label, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            // --- 5. BACKGROUND AUTO-SCAN (WORKMANAGER) ---
            item {
                SectionHeader(
                    icon = Icons.Default.Schedule,
                    title = "Background Auto-Scan"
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "Auto-Scan via WorkManager",
                                    fontWeight = FontWeight.SemiBold,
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
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                intervalOptions.forEachIndexed { index, (mins, label) ->
                                    SegmentedButton(
                                        selected = autoScanIntervalMinutes == mins,
                                        onClick = { onUpdateAutoScan(true, mins) },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = index,
                                            count = intervalOptions.size,
                                            baseShape = RoundedCornerShape(14.dp)
                                        ),
                                        border = SegmentedButtonDefaults.borderStroke(
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f),
                                            width = 1.dp
                                        ),
                                        colors = SegmentedButtonDefaults.colors(
                                            activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            inactiveContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
                                            inactiveContentColor = MaterialTheme.colorScheme.onSurface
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

            item { Spacer(Modifier.height(24.dp)) }
        }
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
private fun SectionHeader(
    icon: ImageVector,
    title: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(bottom = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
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
                fontWeight = FontWeight.SemiBold,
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
            modifier = Modifier.defaultMinSize(minWidth = 88.dp, minHeight = 36.dp),
            colors = if (granted) {
                ButtonDefaults.filledTonalButtonColors(
                    containerColor = KeepGreen.copy(alpha = 0.18f),
                    contentColor = KeepGreen
                )
            } else {
                ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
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
            KeepGreen.copy(alpha = 0.18f), KeepGreen, verifiedLabel, Icons.Default.CheckCircle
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
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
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
                fontWeight = FontWeight.SemiBold,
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

    // Mini live UI preview palette for each theme style
    val (previewBg, previewCard, previewAccent) = when (style) {
        AppThemeStyle.MATERIAL_EXPRESSIVE -> if (isDark) {
            Triple(
                Brush.linearGradient(listOf(Color(0xFF151026), Color(0xFF231538))),
                Color(0xFF2D2247),
                Color(0xFFCBB6FF)
            )
        } else {
            Triple(
                Brush.linearGradient(listOf(Color(0xFFF7F0FF), Color(0xFFFFEEF6))),
                Color.White,
                Color(0xFF6A38D4)
            )
        }

        AppThemeStyle.LIQUID_GLASS -> if (isDark) {
            Triple(
                Brush.linearGradient(listOf(Color(0xFF071529), Color(0xFF131135))),
                Color.White.copy(alpha = 0.18f),
                Color(0xFF7DD3FC)
            )
        } else {
            Triple(
                Brush.linearGradient(listOf(Color(0xFFD8ECFF), Color(0xFFE7DEFF))),
                Color.White.copy(alpha = 0.78f),
                Color(0xFF0284C7)
            )
        }

        AppThemeStyle.CLASSIC -> if (isDark) {
            Triple(
                Brush.linearGradient(listOf(Color(0xFF0E1016), Color(0xFF151822))),
                Color(0xFF1E2230),
                Color(0xFF818CF8)
            )
        } else {
            Triple(
                Brush.linearGradient(listOf(Color(0xFFF8F9FC), Color(0xFFEEF0F7))),
                Color.White,
                Color(0xFF4F46E5)
            )
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.50f else 0.70f)
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.48f else 0.65f)
        },
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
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
            // Mini live UI preview swatch
            Box(
                modifier = Modifier
                    .size(width = 52.dp, height = 42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(previewBg)
                    .padding(6.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(previewCard)
                    )
                    Box(
                        modifier = Modifier
                            .width(22.dp)
                            .height(7.dp)
                            .clip(CircleShape)
                            .background(previewAccent)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = style.label,
                    fontWeight = FontWeight.SemiBold,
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
                    Icons.Default.CheckCircle,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
