package com.snapvault.app.ui.screens

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.snapvault.app.data.local.MovieEntity
import com.snapvault.app.data.repository.TmdbRichMovieDetails
import com.snapvault.app.ui.components.EmptyStateCard
import com.snapvault.app.ui.components.snapBlurBorder
import com.snapvault.app.ui.components.snapBlurStyle
import com.snapvault.app.ui.theme.*
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import java.util.Locale
import kotlin.math.abs
import kotlin.random.Random

private val WatchNextCardShape = RoundedCornerShape(24.dp)
private val PosterCardShape = RoundedCornerShape(18.dp)
private val PagerRatingBg = Color.Black.copy(alpha = 0.56f)
private val GridRatingBg = Color.Black.copy(alpha = 0.58f)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    movies: List<MovieEntity>,
    hasGeminiKey: Boolean,
    hazeState: HazeState,
    selectedMovieDetails: TmdbRichMovieDetails? = null,
    isMovieDetailsLoading: Boolean = false,
    movieDetailsError: String? = null,
    onOpenSettings: () -> Unit,
    onToggleMovieWatched: (MovieEntity) -> Unit,
    onDeleteMovie: (Long) -> Unit,
    onLoadMovieDetails: (MovieEntity) -> Unit = {},
    onClearMovieDetails: () -> Unit = {},
    onHeroPosterChanged: (String?) -> Unit = {}
) {
    val context = LocalContext.current
    val cardColors = snapCardColors()
    val cardContainerColor = cardColors.containerColor
    val cardBorder = snapCardBorder()
    val placeholderBgColor = MaterialTheme.colorScheme.surfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val inactiveDotColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
    val gridState = rememberLazyGridState()

    var selectedMovie by remember { mutableStateOf<MovieEntity?>(null) }
    val onSelectMovie = remember { { movie: MovieEntity -> selectedMovie = movie } }

    LaunchedEffect(selectedMovie?.id) {
        val current = selectedMovie
        if (current != null) {
            onLoadMovieDetails(current)
        } else {
            onClearMovieDetails()
        }
    }

    var shuffleSeed by remember { mutableIntStateOf(0) }
    val baseShuffleSeed = remember { System.nanoTime() }
    var isShuffling by remember { mutableStateOf(false) }

    LaunchedEffect(isShuffling) {
        if (isShuffling) {
            delay(220)
            isShuffling = false
        }
    }

    val watchNextItems = remember(movies, shuffleSeed) {
        movies.filter { !it.isWatched }
            .shuffled(Random(baseShuffleSeed + shuffleSeed))
            .take(8)
    }

    LaunchedEffect(watchNextItems, movies) {
        if (watchNextItems.isEmpty()) {
            onHeroPosterChanged(movies.firstOrNull()?.let { it.posterUrl ?: it.backdropUrl })
        }
    }

    val blurStyle = snapBlurStyle()
    val blurBorder = snapBlurBorder()

    Box(modifier = Modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = isShuffling,
            onRefresh = {
                isShuffling = true
                shuffleSeed++
            },
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = hazeState, zIndex = 1f)
        ) {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Minimal Header: "SnapVault" on left (with clearance for floating live-blur Settings button)
                item(
                    key = "header",
                    contentType = "header",
                    span = { GridItemSpan(maxLineSpan) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 2.dp, end = 52.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SnapVault",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }

            if (!hasGeminiKey) {
                item(
                    key = "api_banner",
                    contentType = "api_banner",
                    span = { GridItemSpan(maxLineSpan) }
                ) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        border = cardBorder,
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenSettings() }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Key, contentDescription = null)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Connect & Verify API Keys",
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "Open Settings to verify Gemini & TMDb keys and scan screenshots.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }

            // Cinejoy-inspired Watch Next Hero Pager
            if (watchNextItems.isNotEmpty()) {
                item(
                    key = "watch_next",
                    contentType = "watch_next_pager",
                    span = { GridItemSpan(maxLineSpan) }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Watch Next",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )

                        CinejoyWatchNextPager(
                            movies = watchNextItems,
                            context = context,
                            cardContainerColor = cardContainerColor,
                            cardBorder = cardBorder,
                            placeholderBgColor = placeholderBgColor,
                            activeDotColor = primaryColor,
                            inactiveDotColor = inactiveDotColor,
                            onSelect = onSelectMovie,
                            onActivePosterChanged = onHeroPosterChanged
                        )
                    }
                }
            }

            // All Movies Header
            item(
                key = "all_movies_header",
                contentType = "section_header",
                span = { GridItemSpan(maxLineSpan) }
            ) {
                Text(
                    text = "All Movies (${movies.size})",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (movies.isEmpty()) {
                item(
                    key = "empty_state",
                    contentType = "empty_state",
                    span = { GridItemSpan(maxLineSpan) }
                ) {
                    EmptyStateCard(
                        icon = Icons.Default.Movie,
                        title = "No movies collected yet",
                        subtitle = "Screenshot a recommendation or share a Reel — or run a scan from Settings to build your library."
                    )
                }
            } else {
                items(
                    items = movies,
                    key = { it.id },
                    contentType = { "movie_poster" }
                ) { movie ->
                    MovieGridPosterCard(
                        movie = movie,
                        context = context,
                        cardContainerColor = cardContainerColor,
                        cardBorder = cardBorder,
                        placeholderBgColor = placeholderBgColor,
                        onSelect = onSelectMovie
                    )
                }
            }
        }
        }

        // Floating live-blurred Settings pill synced with the background & scrolling posters
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 12.dp, end = 16.dp)
                .size(40.dp)
                .clip(CircleShape)
                .hazeEffect(state = hazeState, style = blurStyle)
                .border(blurBorder, CircleShape)
                .clickable(onClick = onOpenSettings),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = "Settings",
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(21.dp)
            )
        }
    }

    // TMDb Movie / TV Detail Bottom Sheet (Synopsis, Cast, Crew & Metadata — no Gemini extraction metadata)
    selectedMovie?.let { movie ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val details = selectedMovieDetails
        val displayTitle = details?.title ?: movie.title
        val displayYear = details?.year?.ifBlank { movie.year } ?: movie.year
        val displayRating = details?.rating?.takeIf { it > 0.0 } ?: movie.rating
        val displayRuntime = details?.runtimeLabel?.ifBlank { movie.runtimeOrEpisodes } ?: movie.runtimeOrEpisodes
        val displayGenres = details?.genresLabel?.ifBlank { movie.genresCsv } ?: movie.genresCsv
        val displayOverview = details?.overview?.ifBlank { movie.overview } ?: movie.overview
        val displayPoster = details?.posterUrl ?: movie.posterUrl
        val displayBackdrop = details?.backdropUrl ?: movie.backdropUrl

        ModalBottomSheet(
            onDismissRequest = {
                selectedMovie = null
                onClearMovieDetails()
            },
            sheetState = sheetState,
            containerColor = snapMenuSurfaceColor()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp)
            ) {
                if (!displayBackdrop.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(164.dp)
                            .clip(RoundedCornerShape(18.dp))
                    ) {
                        val backdropRequest = remember(displayBackdrop, context) {
                            ImageRequest.Builder(context)
                                .data(displayBackdrop)
                                .size(780, 440)
                                .precision(Precision.INEXACT)
                                .allowRgb565(true)
                                .build()
                        }
                        AsyncImage(
                            model = backdropRequest,
                            contentDescription = displayTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .drawWithCache {
                                    val scrim = Brush.verticalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                                    )
                                    onDrawWithContent {
                                        drawContent()
                                        drawRect(brush = scrim)
                                    }
                                }
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(
                        modifier = Modifier
                            .width(104.dp)
                            .height(154.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(placeholderBgColor),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!displayPoster.isNullOrBlank()) {
                            val posterRequest = remember(displayPoster, context) {
                                ImageRequest.Builder(context)
                                    .data(displayPoster)
                                    .size(340, 510)
                                    .precision(Precision.INEXACT)
                                    .allowRgb565(true)
                                    .build()
                            }
                            AsyncImage(
                                model = posterRequest,
                                contentDescription = displayTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Default.Movie, contentDescription = null, modifier = Modifier.size(36.dp))
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        if (details != null && details.tagline.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = details.tagline,
                                style = MaterialTheme.typography.bodySmall,
                                fontStyle = FontStyle.Italic,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (displayYear.isNotBlank()) {
                                Text(displayYear, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (displayRuntime.isNotBlank()) {
                                Text("• $displayRuntime", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (displayRating > 0.0) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = AmberStar, modifier = Modifier.size(16.dp))
                                Text(String.format(Locale.US, "%.1f", displayRating), fontWeight = FontWeight.SemiBold)
                            }
                        }
                        if (displayGenres.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = displayGenres,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!details?.status.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = details?.status.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = {
                                    onToggleMovieWatched(movie)
                                    selectedMovie = movie.copy(isWatched = !movie.isWatched)
                                },
                                colors = snapDarkTonalButtonColors(),
                                border = com.snapvault.app.ui.components.snapBlurBorder()
                            ) {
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
                                onClearMovieDetails()
                            }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Remove movie")
                            }
                        }
                    }
                }

                if (!details?.directorOrCreator.isNullOrBlank()) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = if (movie.mediaType == "tv") "Created by ${details?.directorOrCreator}" else "Directed by ${details?.directorOrCreator}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(Modifier.height(14.dp))
                Text("Synopsis", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = displayOverview.ifBlank {
                        movieDetailsError ?: "No TMDb synopsis available yet."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(18.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Cast", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    if (isMovieDetailsLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    }
                }
                Spacer(Modifier.height(8.dp))

                val cast = details?.cast.orEmpty()
                when {
                    cast.isNotEmpty() -> {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(
                                items = cast,
                                key = { "${it.id}_${it.name}" },
                                contentType = { "cast_member" }
                            ) { member ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.width(80.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(66.dp)
                                            .clip(CircleShape)
                                            .background(placeholderBgColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (!member.profileUrl.isNullOrBlank()) {
                                            val profileRequest = remember(member.profileUrl, context) {
                                                ImageRequest.Builder(context)
                                                    .data(member.profileUrl)
                                                    .size(160)
                                                    .precision(Precision.INEXACT)
                                                    .allowRgb565(true)
                                                    .build()
                                            }
                                            AsyncImage(
                                                model = profileRequest,
                                                contentDescription = member.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(
                                                Icons.Default.Person,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = member.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (member.character.isNotBlank()) {
                                        Text(
                                            text = member.character,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    isMovieDetailsLoading -> {
                        Text(
                            text = "Fetching cast & credits from TMDb...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    !movieDetailsError.isNullOrBlank() -> {
                        Text(
                            text = movieDetailsError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    else -> {
                        Text(
                            text = "No cast information available on TMDb.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CinejoyWatchNextPager(
    movies: List<MovieEntity>,
    context: Context,
    cardContainerColor: Color,
    cardBorder: BorderStroke?,
    placeholderBgColor: Color,
    activeDotColor: Color,
    inactiveDotColor: Color,
    onSelect: (MovieEntity) -> Unit,
    onActivePosterChanged: (String?) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { movies.size })

    LaunchedEffect(movies, pagerState) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .collect { page ->
                val active = movies.getOrNull(page)
                onActivePosterChanged(active?.posterUrl ?: active?.backdropUrl)
            }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            contentPadding = PaddingValues(horizontal = 4.dp),
            pageSpacing = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(430.dp)
        ) { page ->
            val movie = movies[page]
            val imageModel = movie.posterUrl ?: movie.backdropUrl
            val ratingText = remember(movie.rating) {
                if (movie.rating > 0.0) String.format(Locale.US, "%.1f", movie.rating) else ""
            }
            val metaLine = remember(movie.year, movie.genresCsv, movie.runtimeOrEpisodes) {
                listOfNotNull(
                    movie.year.takeIf { it.isNotBlank() },
                    movie.genresCsv.split("•").firstOrNull()?.trim()?.takeIf { it.isNotBlank() },
                    movie.runtimeOrEpisodes.takeIf { it.isNotBlank() }
                ).joinToString(" • ")
            }
            val imageRequest = remember(imageModel, context) {
                imageModel?.takeIf { it.isNotBlank() }?.let { url ->
                    ImageRequest.Builder(context)
                        .data(url)
                        .size(720, 1080)
                        .precision(Precision.INEXACT)
                        .allowRgb565(true)
                        .memoryCacheKey(url)
                        .placeholderMemoryCacheKey(url)
                        .crossfade(false)
                        .build()
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                            .coerceIn(-1f, 1f)
                        val cardScale = 1f - (abs(pageOffset) * 0.05f)
                        scaleX = cardScale
                        scaleY = cardScale
                    }
                    .clip(WatchNextCardShape)
                    .background(cardContainerColor)
                    .then(if (cardBorder != null) Modifier.border(cardBorder, WatchNextCardShape) else Modifier)
                    .clickable { onSelect(movie) }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val scrimHeight = 210.dp.toPx().coerceAtMost(size.height)
                            val topY = size.height - scrimHeight
                            val scrimBrush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.72f),
                                    Color.Black.copy(alpha = 0.94f)
                                ),
                                startY = topY,
                                endY = size.height
                            )
                            val topLeft = Offset(0f, topY)
                            val rectSize = Size(size.width, scrimHeight)
                            onDrawWithContent {
                                drawContent()
                                drawRect(brush = scrimBrush, topLeft = topLeft, size = rectSize)
                            }
                        }
                ) {
                    if (imageRequest != null) {
                        AsyncImage(
                            model = imageRequest,
                            contentDescription = movie.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(placeholderBgColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Movie, contentDescription = null, modifier = Modifier.size(56.dp))
                        }
                    }
                }

                // Top-right rating pill
                if (ratingText.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(14.dp)
                            .background(PagerRatingBg, CircleShape)
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = AmberStar, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = ratingText,
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Bottom cinematic metadata block
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (metaLine.isNotBlank()) {
                        Text(
                            text = metaLine,
                            color = Color.White.copy(alpha = 0.78f),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = movie.title,
                        color = Color.White,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (movie.overview.isNotBlank()) {
                        Text(
                            text = movie.overview,
                            color = Color.White.copy(alpha = 0.75f),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Minimal pager dot indicators isolated to avoid recomposing HorizontalPager on page change
        if (movies.size > 1) {
            WatchNextPagerDots(
                pageCount = movies.size,
                pagerState = pagerState,
                activeColor = activeDotColor,
                inactiveColor = inactiveDotColor
            )
        }
    }
}

@Composable
private fun WatchNextPagerDots(
    pageCount: Int,
    pagerState: PagerState,
    activeColor: Color,
    inactiveColor: Color
) {
    val currentPage = pagerState.currentPage
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(pageCount) { idx ->
            val active = currentPage == idx
            Box(
                modifier = Modifier
                    .padding(horizontal = 3.dp)
                    .height(5.dp)
                    .width(if (active) 18.dp else 5.dp)
                    .clip(CircleShape)
                    .background(if (active) activeColor else inactiveColor)
            )
        }
    }
}

@Composable
private fun MovieGridPosterCard(
    movie: MovieEntity,
    context: Context,
    cardContainerColor: Color,
    cardBorder: BorderStroke?,
    placeholderBgColor: Color,
    onSelect: (MovieEntity) -> Unit
) {
    val ratingText = remember(movie.rating) {
        if (movie.rating > 0.0) String.format(Locale.US, "%.1f", movie.rating) else ""
    }
    val imageRequest = remember(movie.posterUrl, context) {
        movie.posterUrl?.takeIf { it.isNotBlank() }?.let { url ->
            ImageRequest.Builder(context)
                .data(url)
                .size(360, 540)
                .precision(Precision.INEXACT)
                .allowRgb565(true)
                .memoryCacheKey(url)
                .placeholderMemoryCacheKey(url)
                .crossfade(false)
                .build()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.67f)
            .clip(PosterCardShape)
            .background(cardContainerColor)
            .then(if (cardBorder != null) Modifier.border(cardBorder, PosterCardShape) else Modifier)
            .clickable { onSelect(movie) }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val scrimHeight = 96.dp.toPx().coerceAtMost(size.height)
                    val topY = size.height - scrimHeight
                    val scrimBrush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.90f)),
                        startY = topY,
                        endY = size.height
                    )
                    val topLeft = Offset(0f, topY)
                    val rectSize = Size(size.width, scrimHeight)
                    onDrawWithContent {
                        drawContent()
                        drawRect(brush = scrimBrush, topLeft = topLeft, size = rectSize)
                    }
                }
        ) {
            if (imageRequest != null) {
                AsyncImage(
                    model = imageRequest,
                    contentDescription = movie.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(placeholderBgColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Movie, contentDescription = null, modifier = Modifier.size(44.dp))
                }
            }
        }

        if (ratingText.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .background(GridRatingBg, CircleShape)
                    .padding(horizontal = 7.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Star, contentDescription = null, tint = AmberStar, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(3.dp))
                Text(
                    text = ratingText,
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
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
