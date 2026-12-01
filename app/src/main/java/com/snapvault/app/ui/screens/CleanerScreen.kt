package com.snapvault.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.snapvault.app.data.local.ScreenshotEntity
import com.snapvault.app.ui.components.CategoryBadge
import com.snapvault.app.ui.components.EmptyStateCard
import com.snapvault.app.ui.components.hasGlobalDeletePermission
import com.snapvault.app.ui.components.launchGlobalDeletePermissionSettings
import com.snapvault.app.ui.components.snapBlurBorder
import com.snapvault.app.ui.components.snapBlurStyle
import com.snapvault.app.ui.theme.DeleteRed
import com.snapvault.app.ui.theme.KeepGreen
import com.snapvault.app.ui.theme.snapCardBorder
import com.snapvault.app.ui.theme.snapCardColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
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
    hazeState: HazeState,
    onKeep: (ScreenshotEntity) -> Unit,
    onDeleteFileKeepData: (ScreenshotEntity) -> Unit,
    onUndo: () -> Unit,
    onScanClick: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val blurStyle = snapBlurStyle()
    val blurBorder = snapBlurBorder()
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 78.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Screenshot Cleaner",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${queue.size} left to review",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (canUndo) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .hazeEffect(state = hazeState, style = blurStyle)
                        .border(blurBorder, CircleShape)
                        .clickable(onClick = onUndo),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Undo, contentDescription = "Undo last keep", modifier = Modifier.size(20.dp))
                }
            }
        }

        if (queue.isNotEmpty() && !hasSilentDelete) {
            Spacer(Modifier.height(10.dp))
            Card(
                colors = snapCardColors(),
                border = snapCardBorder(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AdminPanelSettings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Allow global media access to delete without prompts",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .height(32.dp)
                            .clip(CircleShape)
                            .hazeEffect(state = hazeState, style = blurStyle)
                            .border(blurBorder, CircleShape)
                            .clickable { launchGlobalDeletePermissionSettings(context) }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Allow",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        if (queue.isEmpty()) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                EmptyStateCard(
                    icon = Icons.Default.DoneAll,
                    title = "All caught up!",
                    subtitle = "You've cleaned through all your screenshots. Tap Scan anytime to check for new ones.",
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
                    .fillMaxWidth()
                    .hazeSource(state = hazeState, zIndex = 1f),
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

            // Action Buttons (Left = Delete file, Right = Keep) with live darker backdrop blur
            Row(
                horizontalArrangement = Arrangement.spacedBy(32.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .hazeEffect(state = hazeState, style = blurStyle)
                        .background(DeleteRed.copy(alpha = 0.08f), CircleShape)
                        .border(BorderStroke(1.5.dp, DeleteRed.copy(alpha = 0.80f)), CircleShape)
                        .clickable { onDeleteFileKeepData(topCard) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        contentDescription = "Delete screenshot",
                        tint = DeleteRed,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .hazeEffect(state = hazeState, style = blurStyle)
                        .background(KeepGreen.copy(alpha = 0.08f), CircleShape)
                        .border(BorderStroke(1.5.dp, KeepGreen.copy(alpha = 0.80f)), CircleShape)
                        .clickable { onKeep(topCard) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Favorite,
                        contentDescription = "Keep screenshot",
                        tint = KeepGreen,
                        modifier = Modifier.size(32.dp)
                    )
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
