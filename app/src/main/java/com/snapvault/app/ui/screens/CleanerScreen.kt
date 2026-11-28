package com.snapvault.app.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.snapvault.app.data.local.ScreenshotEntity
import com.snapvault.app.ui.components.CategoryBadge
import com.snapvault.app.ui.theme.DeleteRed
import com.snapvault.app.ui.theme.KeepGreen
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CleanerScreen(
    queue: List<ScreenshotEntity>,
    canUndo: Boolean,
    onKeep: (ScreenshotEntity) -> Unit,
    onDeleteFileKeepData: (ScreenshotEntity) -> Unit,
    onUndo: () -> Unit,
    onScanClick: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var peekInfoShot by remember { mutableStateOf<ScreenshotEntity?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Minimal 1-line header (no info banners!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Cleaner",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (queue.isNotEmpty()) {
                    Text(
                        text = "${queue.size} left",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (canUndo) {
                IconButton(onClick = onUndo) {
                    Icon(
                        Icons.Default.Undo,
                        contentDescription = "Undo",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        if (queue.isEmpty()) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.DoneAll,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = "All caught up",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(onClick = onScanClick) { Text("Scan for new screenshots") }
                }
            }
        } else {
            val topCard = queue.first()
            val nextCard = queue.getOrNull(1)

            var rawOffsetX by remember(topCard.id) { mutableFloatStateOf(0f) }
            var crossedThreshold by remember(topCard.id) { mutableStateOf(false) }
            val animatedX by animateFloatAsState(
                targetValue = rawOffsetX,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "cleanerSwipeX"
            )
            val threshold = 240f
            val progress = (animatedX / threshold).coerceIn(-1f, 1f)

            // Immersive full-height card stack
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                if (nextCard != null) {
                    ImmersiveScreenshotCard(
                        screenshot = nextCard,
                        onPeekInfo = {},
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp)
                            .graphicsLayer {
                                val scale = 0.94f + (abs(progress) * 0.05f)
                                scaleX = scale
                                scaleY = scale
                                alpha = 0.55f + (abs(progress) * 0.35f)
                            }
                    )
                }

                ImmersiveScreenshotCard(
                    screenshot = topCard,
                    swipeProgress = progress,
                    onPeekInfo = { peekInfoShot = topCard },
                    modifier = Modifier
                        .fillMaxSize()
                        .offset { IntOffset(animatedX.roundToInt(), (abs(animatedX) * 0.04f).roundToInt()) }
                        .graphicsLayer {
                            rotationZ = (animatedX / 34f).coerceIn(-14f, 14f)
                        }
                        .pointerInput(topCard.id) {
                            detectDragGestures(
                                onDragEnd = {
                                    when {
                                        rawOffsetX > threshold -> {
                                            rawOffsetX = 0f
                                            onKeep(topCard)
                                        }
                                        rawOffsetX < -threshold -> {
                                            rawOffsetX = 0f
                                            onDeleteFileKeepData(topCard)
                                        }
                                        else -> rawOffsetX = 0f
                                    }
                                    crossedThreshold = false
                                },
                                onDragCancel = {
                                    rawOffsetX = 0f
                                    crossedThreshold = false
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    rawOffsetX += dragAmount.x
                                    val nowCrossed = abs(rawOffsetX) > threshold
                                    if (nowCrossed && !crossedThreshold) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    crossedThreshold = nowCrossed
                                }
                            )
                        }
                )
            }

            Spacer(Modifier.height(14.dp))

            // Clean compact Trash / Keep controls
            Row(
                horizontalArrangement = Arrangement.spacedBy(36.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onDeleteFileKeepData(topCard)
                    },
                    shape = CircleShape,
                    color = DeleteRed.copy(alpha = 0.14f),
                    border = BorderStroke(1.5.dp, DeleteRed.copy(alpha = 0.7f)),
                    modifier = Modifier.size(60.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Trash", tint = DeleteRed, modifier = Modifier.size(28.dp))
                    }
                }

                Surface(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onKeep(topCard)
                    },
                    shape = CircleShape,
                    color = KeepGreen.copy(alpha = 0.14f),
                    border = BorderStroke(1.5.dp, KeepGreen.copy(alpha = 0.7f)),
                    modifier = Modifier.size(60.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Favorite, contentDescription = "Keep", tint = KeepGreen, modifier = Modifier.size(28.dp))
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }

    // Optional non-blocking peek sheet for Gemini's extracted summary
    peekInfoShot?.let { shot ->
        ModalBottomSheet(onDismissRequest = { peekInfoShot = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CategoryBadge(shot.category)
                Text(
                    text = shot.summary.ifBlank { shot.displayName },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (shot.extractedText.isNotBlank()) {
                    Text(
                        text = shot.extractedText.take(350),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ImmersiveScreenshotCard(
    screenshot: ScreenshotEntity,
    modifier: Modifier = Modifier,
    swipeProgress: Float = 0f,
    onPeekInfo: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Black),
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Unobstructed full screenshot — ContentScale.Fit ensures zero text is ever cropped or covered
            AsyncImage(
                model = screenshot.uriString,
                contentDescription = screenshot.displayName,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )

            // Subtle directional edge-glow tint while dragging (show, don't tell!)
            if (abs(swipeProgress) > 0.06f) {
                val isKeep = swipeProgress > 0f
                val glowColor = (if (isKeep) KeepGreen else DeleteRed).copy(alpha = abs(swipeProgress) * 0.34f)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = if (isKeep) listOf(Color.Transparent, glowColor)
                                else listOf(glowColor, Color.Transparent)
                            )
                        )
                )
            }

            // Tiny non-blocking top bar: category pill on left, optional info peek on right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryBadge(screenshot.category)
                if (screenshot.summary.isNotBlank()) {
                    Surface(
                        onClick = onPeekInfo,
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.52f),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Info,
                                contentDescription = "View AI summary",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Crisp floating icon stamp only when actively swiping
            if (abs(swipeProgress) > 0.28f) {
                val isKeep = swipeProgress > 0f
                val stampColor = if (isKeep) KeepGreen else DeleteRed
                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    border = BorderStroke(2.dp, stampColor),
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(76.dp)
                        .graphicsLayer { alpha = ((abs(swipeProgress) - 0.25f) * 1.5f).coerceIn(0f, 1f) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isKeep) Icons.Default.Favorite else Icons.Default.DeleteOutline,
                            contentDescription = null,
                            tint = stampColor,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
            }
        }
    }
}
