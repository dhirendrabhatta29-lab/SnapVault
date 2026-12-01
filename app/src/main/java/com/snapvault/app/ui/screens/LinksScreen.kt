package com.snapvault.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.snapvault.app.data.local.LinkPlatform
import com.snapvault.app.data.local.SavedLinkEntity
import com.snapvault.app.ui.components.CategoryBadge
import com.snapvault.app.ui.components.EmptyStateCard
import com.snapvault.app.ui.components.formatShortDate
import com.snapvault.app.ui.components.snapBlurBorder
import com.snapvault.app.ui.components.snapBlurStyle
import com.snapvault.app.ui.theme.snapCardBorder
import com.snapvault.app.ui.theme.snapCardColors
import com.snapvault.app.ui.theme.snapDarkControlSurfaceColor
import com.snapvault.app.ui.theme.snapMenuSurfaceColor
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource

@Composable
fun LinksScreen(
    links: List<SavedLinkEntity>,
    hazeState: HazeState,
    syncingLinkId: Long? = null,
    onAddLink: (String) -> Unit,
    onSyncLink: (SavedLinkEntity) -> Unit,
    onDeleteLink: (Long) -> Unit
) {
    val context = LocalContext.current
    var selectedPlatform by remember { mutableStateOf<String?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val platforms = listOf(
        LinkPlatform.INSTAGRAM to "Instagram",
        LinkPlatform.TIKTOK to "TikTok",
        LinkPlatform.YOUTUBE to "YouTube",
        LinkPlatform.X to "X",
        LinkPlatform.WEB to "Web"
    )

    val filtered = remember(links, selectedPlatform) {
        if (selectedPlatform == null) links else links.filter { it.platform == selectedPlatform }
    }

    val topContentPadding = 124.dp

    Box(modifier = Modifier.fillMaxSize()) {
        // Scrollable links pass beneath the darker live-blurred header pills and bottom dock
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = hazeState, zIndex = 1f)
        ) {
            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = topContentPadding, start = 16.dp, end = 16.dp, bottom = 96.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyStateCard(
                        icon = Icons.Default.Link,
                        title = "No saved links yet",
                        subtitle = "Share Instagram Reels, TikToks, YouTube videos, or web URLs directly to SnapVault — or tap + Add to paste one.",
                        actionLabel = "Paste a Link",
                        onAction = { showAddDialog = true }
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = topContentPadding,
                        bottom = 96.dp
                    ),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filtered, key = { it.id }) { link ->
                        SavedLinkCard(
                            link = link,
                            isSyncing = syncingLinkId == link.id,
                            onOpen = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link.url)))
                                }
                            },
                            onSync = { onSyncLink(link) },
                            onDelete = { onDeleteLink(link.id) }
                        )
                    }
                }
            }
        }

        // Floating Header + Single-Layer Darker Live-Blur Pills
        val blurStyle = snapBlurStyle()
        val blurBorder = snapBlurBorder()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Links",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Box(
                    modifier = Modifier
                        .height(38.dp)
                        .clip(CircleShape)
                        .hazeEffect(state = hazeState, style = blurStyle)
                        .border(blurBorder, CircleShape)
                        .clickable { showAddDialog = true }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.AddLink,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Add",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    LinksBlurFilterChip(
                        label = "All (${links.size})",
                        selected = selectedPlatform == null,
                        hazeState = hazeState,
                        onClick = { selectedPlatform = null }
                    )
                }
                items(platforms) { (key, label) ->
                    val count = links.count { it.platform == key }
                    LinksBlurFilterChip(
                        label = if (count > 0) "$label ($count)" else label,
                        selected = selectedPlatform == key,
                        hazeState = hazeState,
                        onClick = { selectedPlatform = if (selectedPlatform == key) null else key }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        var rawInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = snapMenuSurfaceColor(),
            title = { Text("Save Link to Data Pool") },
            text = {
                OutlinedTextField(
                    value = rawInput,
                    onValueChange = { rawInput = it },
                    label = { Text("Paste Reel, TikTok, YouTube, or web link") },
                    placeholder = { Text("https://www.instagram.com/reel/...") },
                    minLines = 2
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddLink(rawInput)
                        showAddDialog = false
                    },
                    enabled = rawInput.isNotBlank()
                ) { Text("Save & Analyze") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun LinksBlurFilterChip(
    label: String,
    selected: Boolean,
    hazeState: HazeState,
    onClick: () -> Unit
) {
    val blurStyle = snapBlurStyle()
    val blurBorder = snapBlurBorder()
    Box(
        modifier = Modifier
            .height(36.dp)
            .clip(CircleShape)
            .hazeEffect(state = hazeState, style = blurStyle)
            .then(
                if (selected) {
                    Modifier.background(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                        CircleShape
                    )
                } else {
                    Modifier
                }
            )
            .border(blurBorder, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
            },
            maxLines = 1
        )
    }
}

@Composable
private fun SavedLinkCard(
    link: SavedLinkEntity,
    isSyncing: Boolean,
    onOpen: () -> Unit,
    onSync: () -> Unit,
    onDelete: () -> Unit
) {
    val controlBg = snapDarkControlSurfaceColor()
    val controlBorder = snapBlurBorder()

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = snapCardColors(),
        border = snapCardBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    if (!link.thumbnailUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = link.thumbnailUrl,
                            contentDescription = link.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            Icons.Default.PlayCircleOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CategoryBadge(link.category)
                        Text(
                            text = "${link.platform} • ${formatShortDate(link.addedAtMillis)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = link.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (link.aiSummary.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = link.aiSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (link.extractedHighlightsCsv.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = link.extractedHighlightsCsv,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
            )
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(CircleShape)
                        .background(controlBg, CircleShape)
                        .border(controlBorder, CircleShape)
                        .clickable(enabled = !isSyncing, onClick = onSync)
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Analyzing...",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        } else {
                            Icon(
                                imageVector = if (link.isAnalyzed) Icons.Default.Refresh else Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (link.isAnalyzed) "Re-analyze" else "Analyze Now",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(controlBg, CircleShape)
                        .border(controlBorder, CircleShape)
                        .clickable(onClick = onDelete),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        contentDescription = "Delete link",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
