package com.snapvault.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.snapvault.app.data.local.ScreenshotEntity
import com.snapvault.app.data.local.SnapCategory
import com.snapvault.app.ui.components.CategoryBadge
import com.snapvault.app.ui.components.EmptyStateCard
import com.snapvault.app.ui.components.categoryLabel
import com.snapvault.app.ui.components.formatShortDate
import com.snapvault.app.ui.theme.snapCardBorder
import com.snapvault.app.ui.theme.snapCardColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenshotsScreen(
    screenshots: List<ScreenshotEntity>,
    onScanClick: () -> Unit,
    onAnalyzeSingle: (ScreenshotEntity) -> Unit,
    onDeleteFromTrash: (Long) -> Unit,
    onClearAllTrashed: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var activeDetail by remember { mutableStateOf<ScreenshotEntity?>(null) }
    var showTrashedFolder by remember { mutableStateOf(false) }

    val activeScreenshots = remember(screenshots) {
        screenshots.filter { !it.isFileDeleted }
    }
    val allTrashed = remember(screenshots) {
        screenshots.filter { it.isFileDeleted }
    }

    val filtered = remember(activeScreenshots, searchQuery, selectedCategory) {
        activeScreenshots.filter { shot ->
            val matchesCategory = selectedCategory == null || shot.category == selectedCategory
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isBlank() ||
                shot.summary.lowercase().contains(q) ||
                shot.extractedText.lowercase().contains(q) ||
                shot.tagsCsv.lowercase().contains(q) ||
                shot.displayName.lowercase().contains(q)
            matchesCategory && matchesQuery
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Screenshots Gallery",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            if (allTrashed.isNotEmpty()) {
                Surface(
                    onClick = { showTrashedFolder = true },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = "Trashed",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "${allTrashed.size}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search text inside screenshots, movies, chats...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(10.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text("All (${activeScreenshots.size})") }
                )
            }
            items(SnapCategory.all) { cat ->
                val count = activeScreenshots.count { it.category == cat }
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                    label = { Text("${categoryLabel(cat)} ($count)") }
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        if (filtered.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Default.PhotoLibrary,
                title = "No screenshots found",
                subtitle = "Grant media access and tap Scan to import your device screenshots and sort them with Gemini.",
                actionLabel = "Scan Device Screenshots",
                onAction = onScanClick
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 92.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.id }) { shot ->
                    ScreenshotGalleryCard(
                        screenshot = shot,
                        onClick = { activeDetail = shot }
                    )
                }
            }
        }
    }

    // Active screenshot detail sheet
    activeDetail?.let { shot ->
        ModalBottomSheet(onDismissRequest = { activeDetail = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryBadge(shot.category)
                    Text(
                        text = formatShortDate(shot.dateAddedMillis),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                AsyncImage(
                    model = shot.uriString,
                    contentDescription = shot.displayName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )

                if (shot.summary.isNotBlank()) {
                    Text("Gemini Summary", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(shot.summary, style = MaterialTheme.typography.bodyMedium)
                }

                if (shot.extractedText.isNotBlank()) {
                    Text("Extracted Text", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = shot.extractedText.take(400),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                FilledTonalButton(
                    onClick = {
                        onAnalyzeSingle(shot)
                        activeDetail = null
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (shot.isAnalyzed) "Re-analyze with Gemini" else "Analyze with Gemini")
                }
            }
        }
    }

    // Trashed Logs ModalBottomSheet
    if (showTrashedFolder) {
        ModalBottomSheet(onDismissRequest = { showTrashedFolder = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Trashed (${allTrashed.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (allTrashed.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                onClearAllTrashed()
                                showTrashedFolder = false
                            }
                        ) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Clear All")
                        }
                    }
                }

                Text(
                    text = "Removes trashed screenshot logs only — your saved movies & lists stay intact",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (allTrashed.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Default.DeleteOutline,
                        title = "Trash is empty",
                        subtitle = "Deleted screenshot logs from Cleaner appear here."
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.heightIn(max = 420.dp)
                    ) {
                        items(allTrashed, key = { it.id }) { shot ->
                            Card(
                                colors = snapCardColors(),
                                border = snapCardBorder(),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CategoryBadge(shot.category)
                                            Text(
                                                text = formatShortDate(shot.dateAddedMillis),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = shot.summary.ifBlank { shot.displayName },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (shot.extractedText.isNotBlank()) {
                                            Text(
                                                text = shot.extractedText.take(120),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    IconButton(onClick = { onDeleteFromTrash(shot.id) }) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = "Delete log permanently",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScreenshotGalleryCard(
    screenshot: ScreenshotEntity,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = screenshot.uriString,
                contentDescription = screenshot.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            ) {
                CategoryBadge(screenshot.category)
            }

            if (screenshot.summary.isNotBlank()) {
                Surface(
                    color = Color.Black.copy(alpha = 0.72f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                ) {
                    Text(
                        text = screenshot.summary,
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
        }
    }
}
