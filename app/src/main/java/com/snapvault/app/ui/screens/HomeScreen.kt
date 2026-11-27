package com.snapvault.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.snapvault.app.data.local.*
import com.snapvault.app.ui.components.EmptyStateCard
import com.snapvault.app.ui.components.formatDateTime
import com.snapvault.app.ui.theme.*
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    movies: List<MovieEntity>,
    listItems: List<ListItemEntity>,
    calendarEvents: List<CalendarEventEntity>,
    isScanning: Boolean,
    hasGeminiKey: Boolean,
    onScanClick: () -> Unit,
    onAddPhotosClick: () -> Unit,
    onRescanAllClick: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleMovieWatched: (MovieEntity) -> Unit,
    onDeleteMovie: (Long) -> Unit,
    onToggleListItem: (ListItemEntity) -> Unit,
    onDeleteListItem: (Long) -> Unit,
    onAddManualListItem: (String, String, String) -> Unit,
    onSyncCalendarEvent: (CalendarEventEntity) -> Unit,
    onDeleteCalendarEvent: (Long) -> Unit
) {
    var selectedMovie by remember { mutableStateOf<MovieEntity?>(null) }
    var activeListTab by remember { mutableIntStateOf(0) } // 0 = Shopping, 1 = To-Dos, 2 = Calendar Events
    var showAddDialog by remember { mutableStateOf(false) }
    var showRescanDialog by remember { mutableStateOf(false) }

    val shoppingItems = remember(listItems) { listItems.filter { it.listType == ListType.SHOPPING } }
    val todoItems = remember(listItems) { listItems.filter { it.listType == ListType.TODO } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Row + Quick-Stats Pills + Action Controls
        item {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.secondary
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Column {
                            Text(
                                text = "SnapVault",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1
                            )
                            Text(
                                text = "Screenshots & links, organized by Gemini",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    FilledTonalIconButton(
                        onClick = onOpenSettings,
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f),
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                }

                // Compact 3-pill quick-stats row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickStatPill(
                        icon = Icons.Default.Movie,
                        label = "${movies.size} Movies",
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                    QuickStatPill(
                        icon = Icons.Default.Checklist,
                        label = "${listItems.size} Lists",
                        accent = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f)
                    )
                    QuickStatPill(
                        icon = Icons.Default.Event,
                        label = "${calendarEvents.size} Events",
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Full-width expressive primary Scan button
                Button(
                    onClick = onScanClick,
                    enabled = !isScanning,
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Scanning Screenshots...",
                            maxLines = 1,
                            softWrap = false,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Scan New Screenshots",
                            maxLines = 1,
                            softWrap = false,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Balanced 2-column secondary actions: Add Photos + Rescan All
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onAddPhotosClick,
                        enabled = !isScanning,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Photos", maxLines = 1, softWrap = false)
                    }

                    OutlinedButton(
                        onClick = { showRescanDialog = true },
                        enabled = !isScanning,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.onBackground
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Rescan All", maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        if (!hasGeminiKey) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    border = snapCardBorder(),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenSettings() }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Key, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Connect & Verify API Keys",
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                "Open Settings to verify your Gemini & TMDb keys and choose your theme.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }

        // Movie Library Section (TMDb-enriched)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Movie Library (${movies.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Powered by TMDb",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(10.dp))

            if (movies.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.Movie,
                    title = "No movies collected yet",
                    subtitle = "Screenshot a movie recommendation on Instagram Reels or share a TikTok link — Gemini will extract it and TMDb will pull the poster & details here."
                )
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(movies, key = { it.id }) { movie ->
                        MoviePosterCard(
                            movie = movie,
                            onClick = { selectedMovie = movie }
                        )
                    }
                }
            }
        }

        // Extracted Lists & Calendar Events Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Extracted Lists",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (activeListTab != 2) {
                    TextButton(onClick = { showAddDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Item")
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val tabs = listOf(
                    "Shopping (${shoppingItems.size})",
                    "To-Dos (${todoItems.size})",
                    "Events (${calendarEvents.size})"
                )
                tabs.forEachIndexed { index, label ->
                    SegmentedButton(
                        selected = activeListTab == index,
                        onClick = { activeListTab = index },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = tabs.size,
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
                        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        when (activeListTab) {
            0 -> {
                if (shoppingItems.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.ShoppingBag,
                            title = "Shopping list is empty",
                            subtitle = "Products spotted in your screenshots or shared links will appear here."
                        )
                    }
                } else {
                    items(shoppingItems, key = { it.id }) { item ->
                        ChecklistRow(
                            item = item,
                            onToggle = { onToggleListItem(item) },
                            onDelete = { onDeleteListItem(item.id) }
                        )
                    }
                }
            }

            1 -> {
                if (todoItems.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.CheckCircleOutline,
                            title = "No to-dos detected yet",
                            subtitle = "Actionable reminders and tasks from chats or screenshots show up here."
                        )
                    }
                } else {
                    items(todoItems, key = { it.id }) { item ->
                        ChecklistRow(
                            item = item,
                            onToggle = { onToggleListItem(item) },
                            onDelete = { onDeleteListItem(item.id) }
                        )
                    }
                }
            }

            2 -> {
                if (calendarEvents.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.Event,
                            title = "No dates or events detected",
                            subtitle = "When Gemini spots a date, concert, release, or meeting in a screenshot, you can sync it straight to your device calendar."
                        )
                    }
                } else {
                    items(calendarEvents, key = { it.id }) { event ->
                        CalendarEventRow(
                            event = event,
                            onSync = { onSyncCalendarEvent(event) },
                            onDelete = { onDeleteCalendarEvent(event.id) }
                        )
                    }
                }
            }
        }
    }

    // Movie Detail Bottom Sheet
    selectedMovie?.let { movie ->
        ModalBottomSheet(onDismissRequest = { selectedMovie = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(
                        modifier = Modifier
                            .width(108.dp)
                            .height(160.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!movie.posterUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = movie.posterUrl,
                                contentDescription = movie.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Default.Movie, contentDescription = null, modifier = Modifier.size(36.dp))
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = movie.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (movie.year.isNotBlank()) {
                                Text(movie.year, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (movie.rating > 0.0) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = AmberStar, modifier = Modifier.size(16.dp))
                                Text(String.format(Locale.US, "%.1f", movie.rating), fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "From ${movie.sourceType.lowercase()}: ${movie.sourceLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(onClick = {
                                onToggleMovieWatched(movie)
                                selectedMovie = movie.copy(isWatched = !movie.isWatched)
                            }) {
                                Icon(
                                    if (movie.isWatched) Icons.Default.CheckCircle else Icons.Default.Visibility,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (movie.isWatched) "Watched" else "Mark Watched")
                            }
                            IconButton(onClick = {
                                onDeleteMovie(movie.id)
                                selectedMovie = null
                            }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Remove movie")
                            }
                        }
                    }
                }

                if (movie.overview.isNotBlank()) {
                    Spacer(Modifier.height(16.dp))
                    Text("Overview", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = movie.overview,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    // Add Manual List Item Dialog
    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var hint by remember { mutableStateOf("") }
        val targetType = if (activeListTab == 0) ListType.SHOPPING else ListType.TODO

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(if (targetType == ListType.SHOPPING) "Add Shopping Item" else "Add To-Do") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Item") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = hint,
                        onValueChange = { hint = it },
                        label = { Text(if (targetType == ListType.SHOPPING) "Price / Store (optional)" else "Due date (optional)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddManualListItem(targetType, title, hint)
                    showAddDialog = false
                }) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showRescanDialog) {
        AlertDialog(
            onDismissRequest = { showRescanDialog = false },
            icon = { Icon(Icons.Default.Refresh, contentDescription = null) },
            title = { Text("Rescan All Items?") },
            text = {
                Text("This will reset analysis status on all active screenshots and photos and re-analyze them using your current Gemini model and TMDb key.")
            },
            confirmButton = {
                Button(onClick = {
                    showRescanDialog = false
                    onRescanAllClick()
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
private fun MoviePosterCard(movie: MovieEntity, onClick: () -> Unit) {
    Card(
        shape = MaterialTheme.shapes.large,
        border = snapCardBorder(),
        modifier = Modifier
            .width(132.dp)
            .height(210.dp)
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (!movie.posterUrl.isNullOrBlank()) {
                AsyncImage(
                    model = movie.posterUrl,
                    contentDescription = movie.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Movie, contentDescription = null, modifier = Modifier.size(40.dp))
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f)))
                    )
            )

            if (movie.rating > 0.0) {
                Surface(
                    color = Color.Black.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = AmberStar, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f", movie.rating),
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            if (movie.isWatched) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Watched",
                    tint = KeepGreen,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .size(20.dp)
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
            ) {
                Text(
                    text = movie.title,
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (movie.year.isNotBlank()) {
                    Text(
                        text = movie.year,
                        color = Color.White.copy(alpha = 0.75f),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}

@Composable
private fun ChecklistRow(
    item: ListItemEntity,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = snapCardColors(),
        border = snapCardBorder(),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = item.isCompleted, onCheckedChange = { onToggle() })
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyLarge,
                    textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                )
                val meta = listOf(item.priceOrDueHint, item.details).filter { it.isNotBlank() }.joinToString(" • ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Close, contentDescription = "Delete", modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun CalendarEventRow(
    event: CalendarEventEntity,
    onSync: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = snapCardColors(),
        border = snapCardBorder(),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(event.title, fontWeight = FontWeight.SemiBold)
                Text(
                    text = formatDateTime(event.startTimeMillis),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (event.location.isNotBlank()) {
                    Text(
                        text = event.location,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (event.isSyncedToCalendar) {
                AssistChip(
                    onClick = {},
                    label = { Text("Synced") },
                    leadingIcon = { Icon(Icons.Default.Check, contentDescription = null, tint = KeepGreen, modifier = Modifier.size(16.dp)) }
                )
            } else {
                FilledTonalButton(onClick = onSync) {
                    Text("Add")
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun QuickStatPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.60f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = snapCardBorder(),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
