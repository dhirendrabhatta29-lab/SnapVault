package com.snapvault.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.snapvault.app.data.local.ScreenshotEntity
import com.snapvault.app.ui.components.CategoryBadge
import com.snapvault.app.ui.components.EmptyStateCard
import com.snapvault.app.ui.components.openAllFilesAccessSettings
import com.snapvault.app.ui.components.openManageMediaSettings
import com.snapvault.app.ui.components.rememberSilentTrashAccessState
import com.snapvault.app.ui.theme.DeleteRed
import com.snapvault.app.ui.theme.KeepGreen
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Tinder-style screenshot cleaner:
 * - Swipe RIGHT to keep the screenshot in gallery.
 * - Swipe LEFT to delete the screenshot file from device storage while preserving
 *   all Gemini-extracted movies, shopping items, to-dos, and calendar events.
 */
@Composable
fun CleanerScreen(
    queue: List<ScreenshotEntity>,
    canUndo: Boolean,
    onKeep: (ScreenshotEntity) -> Unit,
    onDeleteFileKeepData: (ScreenshotEntity) -> Unit,
    onUndo: () -> Unit,
    onScanClick: () -> Unit
) {
    val context = LocalContext.current
    val trashAccess = rememberSilentTrashAccessState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Cleaner",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${queue.size} left to review",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (canUndo) {
                IconButton(onClick = onUndo) {
                    Icon(
                        Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "Undo last keep",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Reassurance + Silent Trash status banner
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Swipe left moves to Trash — extracted data stays saved.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (trashAccess.isSilentTrashReady) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = KeepGreen,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Silent Trash active — no confirmation popups",
                            style = MaterialTheme.typography.labelSmall,
                            color = KeepGreen,
                            fontWeight = FontWeight.Medium
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Grant access for zero-popup Trash:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        if (trashAccess.supportsManageMedia && !trashAccess.isManageMediaGranted) {
                            FilledTonalButton(
                                onClick = { openManageMediaSettings(context) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Text("Media Access", style = MaterialTheme.typography.labelSmall)
                            }
                        } else if (trashAccess.supportsAllFiles && !trashAccess.isAllFilesGranted) {
                            FilledTonalButton(
                                onClick = { openAllFilesAccessSettings(context) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Text("All Files Access", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        if (queue.isEmpty()) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                EmptyStateCard(
                    icon = Icons.Default.DoneAll,
                    title = "All caught up",
                    subtitle = "You've reviewed all screenshots. Pull down on Home or tap Scan anytime.",
                    actionLabel = "Scan for New Screenshots",
                    onAction = onScanClick
                )
            }
        } else {
            val topCard = queue.first()
            val nextCard = queue.getOrNull(1)

            var offsetX by remember(topCard.id) { mutableFloatStateOf(0f) }
            val animatedOffsetX by animateFloatAsState(targetValue = offsetX, label = "swipeX")
            val swipeThreshold = 260f

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                // Background preview card
                if (nextCard != null) {
                    SwipeScreenshotCard(
                        screenshot = nextCard,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp, vertical = 14.dp)
                            .graphicsLayer {
                                scaleX = 0.94f
                                scaleY = 0.94f
                                alpha = 0.65f
                            }
                    )
                }

                // Active draggable top card
                SwipeScreenshotCard(
                    screenshot = topCard,
                    swipeProgress = (animatedOffsetX / swipeThreshold).coerceIn(-1f, 1f),
                    modifier = Modifier
                        .fillMaxSize()
                        .offset { IntOffset(animatedOffsetX.roundToInt(), 0) }
                        .graphicsLayer {
                            rotationZ = (animatedOffsetX / 35f).coerceIn(-16f, 16f)
                        }
                        .pointerInput(topCard.id) {
                            detectDragGestures(
                                onDragEnd = {
                                    when {
                                        offsetX > swipeThreshold -> {
                                            offsetX = 0f
                                            onKeep(topCard)
                                        }
                                        offsetX < -swipeThreshold -> {
                                            offsetX = 0f
                                            onDeleteFileKeepData(topCard)
                                        }
                                        else -> offsetX = 0f
                                    }
                                },
                                onDragCancel = { offsetX = 0f },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    offsetX += dragAmount.x
                                }
                            )
                        }
                )
            }

            Spacer(Modifier.height(18.dp))

            // Action Buttons (Left = Delete file, Right = Keep)
            Row(
                horizontalArrangement = Arrangement.spacedBy(28.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { onDeleteFileKeepData(topCard) },
                    shape = CircleShape,
                    color = DeleteRed.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, DeleteRed.copy(alpha = 0.55f)),
                    modifier = Modifier.size(62.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = "Delete screenshot",
                            tint = DeleteRed,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Surface(
                    onClick = { onKeep(topCard) },
                    shape = CircleShape,
                    color = KeepGreen.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, KeepGreen.copy(alpha = 0.55f)),
                    modifier = Modifier.size(62.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Favorite,
                            contentDescription = "Keep screenshot",
                            tint = KeepGreen,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SwipeScreenshotCard(
    screenshot: ScreenshotEntity,
    modifier: Modifier = Modifier,
    swipeProgress: Float = 0f
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = screenshot.uriString,
                contentDescription = screenshot.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // KEEP / DELETE overlay stamps while swiping
            if (abs(swipeProgress) > 0.15f) {
                val isKeep = swipeProgress > 0f
                val stampColor = if (isKeep) KeepGreen else DeleteRed
                Surface(
                    color = stampColor.copy(alpha = 0.22f),
                    border = BorderStroke(3.dp, stampColor),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .align(if (isKeep) Alignment.TopStart else Alignment.TopEnd)
                        .padding(24.dp)
                ) {
                    Text(
                        text = if (isKeep) "KEEP" else "DELETE",
                        color = stampColor,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }

            // Bottom info bar
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.78f))
                    .padding(16.dp)
            ) {
                CategoryBadge(screenshot.category)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = screenshot.summary.ifBlank { screenshot.displayName },
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
