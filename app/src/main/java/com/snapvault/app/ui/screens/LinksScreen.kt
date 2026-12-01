package com.snapvault.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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

@Composable
fun LinksScreen(
    links: List<SavedLinkEntity>,
    onAddLink: (String) -> Unit,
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

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = 68.dp)
            ) {
                Icon(Icons.Default.AddLink, contentDescription = "Add Link")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Links & Saved Stuff",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Share Instagram Reels, TikToks, or any URL directly to SnapVault",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(12.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedPlatform == null,
                        onClick = { selectedPlatform = null },
                        label = { Text("All (${links.size})") }
                    )
                }
                items(platforms) { (key, label) ->
                    FilterChip(
                        selected = selectedPlatform == key,
                        onClick = { selectedPlatform = if (selectedPlatform == key) null else key },
                        label = { Text(label) }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            if (filtered.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.Link,
                    title = "No saved links yet",
                    subtitle = "Tap Share in Instagram, TikTok, or your browser and pick SnapVault — or tap + to paste a link manually.",
                    actionLabel = "Paste a Link",
                    onAction = { showAddDialog = true }
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 84.dp)
                ) {
                    items(filtered, key = { it.id }) { link ->
                        SavedLinkCard(
                            link = link,
                            onOpen = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link.url)))
                                }
                            },
                            onDelete = { onDeleteLink(link.id) }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var rawInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Save Link to Data Pool") },
            text = {
                OutlinedTextField(
                    value = rawInput,
                    onValueChange = { rawInput = it },
                    label = { Text("Paste Reel, TikTok, or web link") },
                    placeholder = { Text("https://www.instagram.com/reel/...") },
                    minLines = 2
                )
            },
            confirmButton = {
                Button(onClick = {
                    onAddLink(rawInput)
                    showAddDialog = false
                }) { Text("Save & Analyze") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SavedLinkCard(
    link: SavedLinkEntity,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface),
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
                    Icon(Icons.Default.PlayCircleOutline, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = link.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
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

            IconButton(onClick = onDelete) {
                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete link", modifier = Modifier.size(20.dp))
            }
        }
    }
}
