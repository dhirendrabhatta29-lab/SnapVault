package com.snapvault.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.snapvault.app.data.repository.RadarRecommendation
import com.snapvault.app.ui.components.EmptyStateCard
import com.snapvault.app.ui.components.snapBlurBorder
import com.snapvault.app.ui.components.snapBlurStyle
import com.snapvault.app.ui.theme.AmberStar
import com.snapvault.app.ui.theme.snapCardBorder
import com.snapvault.app.ui.theme.snapCardColors
import com.snapvault.app.ui.theme.snapDarkControlSurfaceColor
import com.snapvault.app.ui.theme.snapMenuSurfaceColor
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RadarScreen(
    items: List<RadarRecommendation>,
    isLoading: Boolean,
    errorMessage: String?,
    hasTmdbKey: Boolean,
    hasLibraryMovies: Boolean,
    hazeState: HazeState,
    onRefresh: () -> Unit,
    onSaveToLibrary: (RadarRecommendation) -> Unit,
    onOpenSettings: () -> Unit
) {
    var selectedGenre by remember { mutableStateOf<String?>(null) }
    var activeDetail by remember { mutableStateOf<RadarRecommendation?>(null) }

    val genreGroups = remember(items) {
        val grouped = linkedMapOf<String, MutableList<RadarRecommendation>>()
        items.forEach { rec ->
            rec.genres.forEach { genre ->
                grouped.getOrPut(genre) { mutableListOf() }.add(rec)
            }
        }
        grouped.entries
            .sortedWith(compareByDescending<Map.Entry<String, MutableList<RadarRecommendation>>> { it.value.size }.thenBy { it.key })
            .map { it.key to it.value.toList() }
    }

    val availableGenres = remember(genreGroups) { genreGroups.map { it.first } }

    LaunchedEffect(availableGenres) {
        if (selectedGenre != null && selectedGenre !in availableGenres) {
            selectedGenre = null
        }
    }

    val topContentPadding = if (availableGenres.isNotEmpty()) 124.dp else 72.dp

    PullToRefreshBox(
        isRefreshing = isLoading,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Scrollable movie recommendations pass behind the live-blurred genre pills and bottom dock
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = hazeState, zIndex = 1f)
            ) {
                when {
                    !hasTmdbKey -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = topContentPadding, start = 16.dp, end = 16.dp, bottom = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            EmptyStateCard(
                                icon = Icons.Default.Explore,
                                title = "Connect TMDb to unlock Radar",
                                subtitle = "Add & verify your TMDb key in Settings to discover similar movies and series sorted by genre.",
                                actionLabel = "Open Settings",
                                onAction = onOpenSettings
                            )
                        }
                    }

                    !hasLibraryMovies -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = topContentPadding, start = 16.dp, end = 16.dp, bottom = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            EmptyStateCard(
                                icon = Icons.Default.MovieFilter,
                                title = "Your Radar needs a seed",
                                subtitle = "Save or scan at least one movie or show first — Radar will surface similar titles grouped by genre."
                            )
                        }
                    }

                    isLoading && items.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator()
                                Text(
                                    text = "Scanning TMDb for similar titles...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    items.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = topContentPadding, start = 16.dp, end = 16.dp, bottom = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            EmptyStateCard(
                                icon = Icons.Default.Explore,
                                title = "Nothing on Radar yet",
                                subtitle = errorMessage ?: "Pull down or tap refresh to sample fresh recommendations from your library.",
                                actionLabel = "Refresh Radar",
                                onAction = onRefresh
                            )
                        }
                    }

                    selectedGenre == null -> {
                        LazyColumn(
                            contentPadding = PaddingValues(top = topContentPadding, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(20.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(genreGroups, key = { it.first }) { (genre, recs) ->
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = genre,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${recs.size} titles",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        items(recs, key = { "${genre}_${it.mediaType}_${it.tmdbId}" }) { rec ->
                                            RadarPosterCard(
                                                item = rec,
                                                onClick = { activeDetail = rec },
                                                onQuickAdd = { onSaveToLibrary(rec) },
                                                modifier = Modifier
                                                    .width(136.dp)
                                                    .height(204.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        val filtered = remember(items, selectedGenre) {
                            items.filter { selectedGenre in it.genres }
                        }
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topContentPadding, bottom = 96.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filtered, key = { "${it.mediaType}_${it.tmdbId}" }) { rec ->
                                RadarPosterCard(
                                    item = rec,
                                    onClick = { activeDetail = rec },
                                    onQuickAdd = { onSaveToLibrary(rec) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(0.667f)
                                )
                            }
                        }
                    }
                }
            }

            // Floating Header + Live-Blur Genre Filter Pills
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
                        text = "Radar",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    val blurStyle = snapBlurStyle()
                    val blurBorder = snapBlurBorder()
                    val refreshEnabled = !isLoading && hasTmdbKey && hasLibraryMovies
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .hazeEffect(state = hazeState, style = blurStyle)
                            .border(blurBorder, CircleShape)
                            .clickable(enabled = refreshEnabled, onClick = onRefresh),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription = "Refresh Radar",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                if (availableGenres.isNotEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            BlurGenreChip(
                                label = "All",
                                selected = selectedGenre == null,
                                hazeState = hazeState,
                                onClick = { selectedGenre = null }
                            )
                        }
                        items(availableGenres) { genre ->
                            BlurGenreChip(
                                label = genre,
                                selected = selectedGenre == genre,
                                hazeState = hazeState,
                                onClick = { selectedGenre = if (selectedGenre == genre) null else genre }
                            )
                        }
                    }
                }
            }
        }
    }

    activeDetail?.let { rec ->
        ModalBottomSheet(
            onDismissRequest = { activeDetail = null },
            containerColor = snapMenuSurfaceColor()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(
                        modifier = Modifier
                            .width(108.dp)
                            .height(162.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!rec.posterUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = rec.posterUrl,
                                contentDescription = rec.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Default.Movie, contentDescription = null, modifier = Modifier.size(36.dp))
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = rec.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (rec.year.isNotBlank()) {
                                Text(rec.year, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (rec.rating > 0.0) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = AmberStar, modifier = Modifier.size(16.dp))
                                Text(String.format(Locale.US, "%.1f", rec.rating), fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = rec.genres.joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Similar to ${rec.basedOnTitle}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (rec.overview.isNotBlank()) {
                    Text(
                        text = rec.overview,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Button(
                    onClick = {
                        onSaveToLibrary(rec)
                        activeDetail = null
                    },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = snapDarkControlSurfaceColor(),
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    border = snapBlurBorder(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Save to Library")
                }
            }
        }
    }
}

@Composable
private fun BlurGenreChip(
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
private fun RadarPosterCard(
    item: RadarRecommendation,
    onClick: () -> Unit,
    onQuickAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = snapCardColors(),
        border = snapCardBorder(),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (!item.posterUrl.isNullOrBlank()) {
                AsyncImage(
                    model = item.posterUrl,
                    contentDescription = item.title,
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
                    Icon(Icons.Default.Movie, contentDescription = null, modifier = Modifier.size(36.dp))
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

            // Rating pill top-right
            if (item.rating > 0.0) {
                Surface(
                    color = Color(0xFF040710).copy(alpha = 0.80f),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = AmberStar, modifier = Modifier.size(11.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f", item.rating),
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Compact 1-tap '+' save button top-left
            Surface(
                onClick = onQuickAdd,
                shape = CircleShape,
                color = Color(0xFF040710).copy(alpha = 0.80f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .size(30.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "Save ${item.title}",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
            ) {
                Text(
                    text = item.title,
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.year.isNotBlank()) {
                    Text(
                        text = item.year,
                        color = Color.White.copy(alpha = 0.75f),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}
