package com.snapvault.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.snapvault.app.data.local.*
import com.snapvault.app.ui.components.formatDateTime
import com.snapvault.app.ui.theme.*
import java.util.Locale

private enum class HomeTab(val label: String, val mediaType: String? = null) {
    ALL("All"),
    MOVIES("Movies", MediaType.MOVIE),
    SERIES("Series", MediaType.SERIES),
    ANIME("Anime", MediaType.ANIME),
    SHOPPING("Shopping"),
    TODOS("To-Dos"),
    EVENTS("Events");

    val isMediaTab: Boolean
        get() = this == ALL || this == MOVIES || this == SERIES || this == ANIME
}

private data class SelectedMediaItem(
    val id: Long,
    val sharedKey: String
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun HomeScreen(
    movies: List<MovieEntity>,
    listItems: List<ListItemEntity>,
    calendarEvents: List<CalendarEventEntity>,
    isScanning: Boolean,
    hasGeminiKey: Boolean,
    onScanClick: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleMovieWatched: (MovieEntity) -> Unit,
    onDeleteMovie: (Long) -> Unit,
    onToggleListItem: (ListItemEntity) -> Unit,
    onDeleteListItem: (Long) -> Unit,
    onAddManualListItem: (String, String, String) -> Unit,
    onSyncCalendarEvent: (CalendarEventEntity) -> Unit,
    onDeleteCalendarEvent: (Long) -> Unit,
    onAddPhotosClick: (() -> Unit)? = null,
    onRescanAllClick: (() -> Unit)? = null
) {
    var selectedItem by remember { mutableStateOf<SelectedMediaItem?>(null) }
    var activeTab by remember { mutableStateOf(HomeTab.ALL) }
    var showAddDialog by remember { mutableStateOf(false) }

    val shoppingItems = remember(listItems) { listItems.filter { it.listType == ListType.SHOPPING } }
    val todoItems = remember(listItems) { listItems.filter { it.listType == ListType.TODO } }

    val filteredLibrary = remember(movies, activeTab) {
        val type = activeTab.mediaType
        if (type == null) movies else movies.filter { it.mediaType == type }
    }

    // Fresh shuffle every time HomeScreen opens (strictly unwatched for Watch Next)
    val movieIdsKey = remember(movies) { movies.map { it.id }.sorted() }
    val shuffledIds = remember(movieIdsKey) { movies.map { it.id }.shuffled() }
    val featuredMovies = remember(filteredLibrary, shuffledIds) {
        val byId = filteredLibrary.filter { !it.isWatched }.associateBy { it.id }
        shuffledIds.mapNotNull { byId[it] }.take(5)
    }
    val alphabeticalLibrary = remember(filteredLibrary) {
        filteredLibrary.sortedBy { it.title.lowercase(Locale.US) }
    }

    SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = selectedItem,
            contentKey = { it?.id },
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "mediaDetailTransition"
        ) { currentSelected ->
            val selectedMovie = currentSelected?.let { sel -> movies.find { it.id == sel.id } }

            if (currentSelected != null && selectedMovie != null) {
                MediaDetailScreen(
                    movie = selectedMovie,
                    sharedKey = currentSelected.sharedKey,
                    animatedVisibilityScope = this,
                    onBack = { selectedItem = null },
                    onToggleWatched = { onToggleMovieWatched(selectedMovie) },
                    onDelete = { onDeleteMovie(selectedMovie.id) }
                )
            } else {
                PullToRefreshBox(
                    isRefreshing = isScanning,
                    onRefresh = onScanClick,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Minimal Top Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SnapVault",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1
                            )

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (activeTab == HomeTab.SHOPPING || activeTab == HomeTab.TODOS) {
                                    IconButton(onClick = { showAddDialog = true }) {
                                        Icon(
                                            Icons.Default.Add,
                                            contentDescription = "Add item",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                IconButton(onClick = onScanClick, enabled = !isScanning) {
                                    if (isScanning) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    } else {
                                        Icon(
                                            Icons.Default.Refresh,
                                            contentDescription = "Scan screenshots",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Box {
                                    IconButton(onClick = onOpenSettings) {
                                        Icon(
                                            Icons.Default.Settings,
                                            contentDescription = "Settings",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (!hasGeminiKey) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(top = 10.dp, end = 10.dp)
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary)
                                        )
                                    }
                                }
                            }
                        }

                        // Unified Top Pill Bar: All, Movies, Series, Anime, Shopping, To-Dos, Events
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                        ) {
                            item {
                                MinimalListTab(HomeTab.ALL.label, movies.size, activeTab == HomeTab.ALL) {
                                    activeTab = HomeTab.ALL
                                }
                            }
                            item {
                                val count = movies.count { it.mediaType == MediaType.MOVIE }
                                MinimalListTab(HomeTab.MOVIES.label, count, activeTab == HomeTab.MOVIES) {
                                    activeTab = HomeTab.MOVIES
                                }
                            }
                            item {
                                val count = movies.count { it.mediaType == MediaType.SERIES }
                                MinimalListTab(HomeTab.SERIES.label, count, activeTab == HomeTab.SERIES) {
                                    activeTab = HomeTab.SERIES
                                }
                            }
                            item {
                                val count = movies.count { it.mediaType == MediaType.ANIME }
                                MinimalListTab(HomeTab.ANIME.label, count, activeTab == HomeTab.ANIME) {
                                    activeTab = HomeTab.ANIME
                                }
                            }
                            item {
                                MinimalListTab(HomeTab.SHOPPING.label, shoppingItems.size, activeTab == HomeTab.SHOPPING) {
                                    activeTab = HomeTab.SHOPPING
                                }
                            }
                            item {
                                MinimalListTab(HomeTab.TODOS.label, todoItems.size, activeTab == HomeTab.TODOS) {
                                    activeTab = HomeTab.TODOS
                                }
                            }
                            item {
                                MinimalListTab(HomeTab.EVENTS.label, calendarEvents.size, activeTab == HomeTab.EVENTS) {
                                    activeTab = HomeTab.EVENTS
                                }
                            }
                        }

                        // FULL-HEIGHT CONTENT AREA
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            when {
                                activeTab.isMediaTab -> {
                                    if (filteredLibrary.isEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 24.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Movie,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                                    modifier = Modifier.size(34.dp)
                                                )
                                                Text(
                                                    text = when (activeTab) {
                                                        HomeTab.SERIES -> "No series yet"
                                                        HomeTab.ANIME -> "No anime yet"
                                                        else -> "No movies yet"
                                                    },
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onBackground
                                                )
                                                Text(
                                                    text = "Movies, series, and anime spotted in your screenshots and reels will appear here.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    } else {
                                        LazyVerticalGrid(
                                            columns = GridCells.Fixed(3),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp),
                                            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp),
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            // Unwatched-only Shuffling Spotlight Section
                                            if (featuredMovies.isNotEmpty()) {
                                                item(span = { GridItemSpan(maxLineSpan) }) {
                                                    Column(modifier = Modifier.fillMaxWidth()) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.SpaceBetween
                                                        ) {
                                                            Text(
                                                                text = "Watch Next",
                                                                style = MaterialTheme.typography.titleMedium,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = MaterialTheme.colorScheme.onBackground
                                                            )
                                                            Text(
                                                                text = "${filteredLibrary.count { !it.isWatched }} unwatched",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                        Spacer(Modifier.height(10.dp))
                                                        LazyRow(
                                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                            modifier = Modifier.fillMaxWidth()
                                                        ) {
                                                            items(featuredMovies, key = { "featured_${it.id}" }) { movie ->
                                                                val key = "hero_${movie.id}"
                                                                BigMovieHeroCard(
                                                                    movie = movie,
                                                                    sharedKey = key,
                                                                    sharedTransitionScope = this@SharedTransitionLayout,
                                                                    animatedVisibilityScope = this@AnimatedContent,
                                                                    onClick = { selectedItem = SelectedMediaItem(movie.id, key) }
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }

                                            // Alphabetical Library Grid Below
                                            item(span = { GridItemSpan(maxLineSpan) }) {
                                                Text(
                                                    text = when (activeTab) {
                                                        HomeTab.SERIES -> "All Series"
                                                        HomeTab.ANIME -> "All Anime"
                                                        else -> "All Movies"
                                                    },
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(top = 6.dp)
                                                )
                                            }

                                            items(alphabeticalLibrary, key = { "grid_${it.id}" }) { movie ->
                                                val key = "tile_${movie.id}"
                                                MoviePosterTile(
                                                    movie = movie,
                                                    sharedKey = key,
                                                    sharedTransitionScope = this@SharedTransitionLayout,
                                                    animatedVisibilityScope = this@AnimatedContent,
                                                    onClick = { selectedItem = SelectedMediaItem(movie.id, key) }
                                                )
                                            }
                                        }
                                    }
                                }

                                activeTab == HomeTab.SHOPPING -> {
                                    FullScreenChecklist(
                                        items = shoppingItems,
                                        emptyTitle = "Shopping list is empty",
                                        emptySubtitle = "Products from your screenshots & reels or items you add with + will appear here.",
                                        onToggle = onToggleListItem,
                                        onDelete = onDeleteListItem
                                    )
                                }

                                activeTab == HomeTab.TODOS -> {
                                    FullScreenChecklist(
                                        items = todoItems,
                                        emptyTitle = "No to-dos yet",
                                        emptySubtitle = "Tasks and reminders from screenshots or items added with + will appear here.",
                                        onToggle = onToggleListItem,
                                        onDelete = onDeleteListItem
                                    )
                                }

                                activeTab == HomeTab.EVENTS -> {
                                    FullScreenEventsList(
                                        events = calendarEvents,
                                        onSync = onSyncCalendarEvent,
                                        onDelete = onDeleteCalendarEvent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Add Manual List Item Dialog
    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var hint by remember { mutableStateOf("") }
        val targetType = if (activeTab == HomeTab.SHOPPING) ListType.SHOPPING else ListType.TODO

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
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun BigMovieHeroCard(
    movie: MovieEntity,
    sharedKey: String,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = snapCardColors(),
        border = snapCardBorder(),
        modifier = Modifier
            .width(186.dp)
            .height(266.dp)
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val imageUrl = movie.posterUrl ?: movie.backdropUrl
            with(sharedTransitionScope) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .sharedElement(
                            state = rememberSharedContentState(key = sharedKey),
                            animatedVisibilityScope = animatedVisibilityScope
                        )
                ) {
                    if (!imageUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = imageUrl,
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
                            Icon(
                                Icons.Default.Movie,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.90f)))
                    )
            )

            if (movie.rating > 0.0) {
                Surface(
                    color = Color.Black.copy(alpha = 0.68f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = AmberStar, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f", movie.rating),
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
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
                        .padding(10.dp)
                        .size(22.dp)
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
            ) {
                Text(
                    text = movie.title,
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (movie.year.isNotBlank()) {
                    Text(
                        text = movie.year,
                        color = Color.White.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun MoviePosterTile(
    movie: MovieEntity,
    sharedKey: String,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = snapCardColors(),
        border = snapCardBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(2f / 3f)
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            with(sharedTransitionScope) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .sharedElement(
                            state = rememberSharedContentState(key = sharedKey),
                            animatedVisibilityScope = animatedVisibilityScope
                        )
                ) {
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
                            Icon(
                                Icons.Default.Movie,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.86f)))
                    )
            )

            if (movie.rating > 0.0) {
                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = AmberStar, modifier = Modifier.size(10.dp))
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
                        .padding(6.dp)
                        .size(18.dp)
                )
            }

            Text(
                text = movie.title,
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
            )
        }
    }
}

@Composable
private fun MinimalListTab(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent,
        shape = RoundedCornerShape(999.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = if (count > 0) "$label ($count)" else label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun FullScreenChecklist(
    items: List<ListItemEntity>,
    emptyTitle: String,
    emptySubtitle: String,
    onToggle: (ListItemEntity) -> Unit,
    onDelete: (Long) -> Unit
) {
    if (items.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Checklist,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.size(34.dp)
                )
                Text(
                    text = emptyTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = emptySubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    } else {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(items, key = { it.id }) { item ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onToggle(item) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = item.isCompleted,
                            onCheckedChange = { onToggle(item) },
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (item.priceOrDueHint.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = item.priceOrDueHint,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(onClick = { onDelete(item.id) }, modifier = Modifier.size(32.dp)) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Delete",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FullScreenEventsList(
    events: List<CalendarEventEntity>,
    onSync: (CalendarEventEntity) -> Unit,
    onDelete: (Long) -> Unit
) {
    if (events.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.size(34.dp)
                )
                Text(
                    text = "No events yet",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Dates, concerts, deadlines, and releases spotted in screenshots will appear here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    } else {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(events, key = { it.id }) { event ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = event.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = formatDateTime(event.startTimeMillis),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        if (event.isSyncedToCalendar) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = "Synced",
                                tint = KeepGreen,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            TextButton(
                                onClick = { onSync(event) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Text("Sync", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        IconButton(onClick = { onDelete(event.id) }, modifier = Modifier.size(32.dp)) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Delete",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
