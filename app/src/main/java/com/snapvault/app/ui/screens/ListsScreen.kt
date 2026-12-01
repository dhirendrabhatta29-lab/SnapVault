package com.snapvault.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.snapvault.app.data.local.CalendarEventEntity
import com.snapvault.app.data.local.ListItemEntity
import com.snapvault.app.data.local.ListType
import com.snapvault.app.data.local.SavedLinkEntity
import com.snapvault.app.data.local.ScreenshotEntity
import com.snapvault.app.ui.components.EmptyStateCard
import com.snapvault.app.ui.components.formatDateTime
import com.snapvault.app.ui.components.snapBlurBorder
import com.snapvault.app.ui.components.snapBlurStyle
import com.snapvault.app.ui.theme.KeepGreen
import com.snapvault.app.ui.theme.snapCardBorder
import com.snapvault.app.ui.theme.snapCardColors
import com.snapvault.app.ui.theme.snapDarkControlSurfaceColor
import com.snapvault.app.ui.theme.snapDarkTonalButtonColors
import com.snapvault.app.ui.theme.snapMenuSurfaceColor
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource

@Composable
fun ListsScreen(
    listItems: List<ListItemEntity>,
    calendarEvents: List<CalendarEventEntity>,
    screenshots: List<ScreenshotEntity> = emptyList(),
    savedLinks: List<SavedLinkEntity> = emptyList(),
    hazeState: HazeState,
    onToggleListItem: (ListItemEntity) -> Unit,
    onDeleteListItem: (Long) -> Unit,
    onAddManualListItem: (String, String, String) -> Unit,
    onSyncCalendarEvent: (CalendarEventEntity) -> Unit,
    onDeleteCalendarEvent: (Long) -> Unit
) {
    var activeListTab by remember { mutableIntStateOf(0) } // 0 = Shopping, 1 = To-Dos, 2 = Calendar Events
    var showAddDialog by remember { mutableStateOf(false) }
    var previewShoppingItem by remember { mutableStateOf<Pair<ListItemEntity, String>?>(null) }

    val shoppingItems = remember(listItems) { listItems.filter { it.listType == ListType.SHOPPING } }
    val todoItems = remember(listItems) { listItems.filter { it.listType == ListType.TODO } }

    val screenshotImageByName = remember(screenshots) {
        screenshots
            .filter { !it.isFileDeleted }
            .associate { it.displayName to it.uriString }
    }
    val linkImageByTitle = remember(savedLinks) {
        savedLinks
            .filter { !it.thumbnailUrl.isNullOrBlank() }
            .associate { it.title to it.thumbnailUrl }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Scrollable list passes beneath both the top blur controls and the bottom nav pill
        AnimatedContent(
            targetState = activeListTab,
            transitionSpec = {
                val forward = targetState >= initialState
                (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { width ->
                    if (forward) width / 12 else -width / 12
                } + fadeIn(tween(200))) togetherWith
                    (slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) { width ->
                        if (forward) -width / 12 else width / 12
                    } + fadeOut(tween(150))) using
                    SizeTransform(clip = false)
            },
            label = "listsSubTabTransition"
        ) { currentTab ->
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 132.dp, bottom = 96.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = hazeState, zIndex = 1f)
            ) {
                when (currentTab) {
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
                            items(shoppingItems, key = { "shop_${it.id}" }) { item ->
                                val resolvedImage = item.imageUrl?.takeIf { it.isNotBlank() }
                                    ?: when (item.sourceType) {
                                        "SCREENSHOT" -> screenshotImageByName[item.sourceLabel]
                                        "LINK" -> linkImageByTitle[item.sourceLabel]
                                        else -> null
                                    }
                                ShoppingShowcaseCard(
                                    item = item,
                                    imageModel = resolvedImage,
                                    onDelete = { onDeleteListItem(item.id) },
                                    onPreviewImage = { url -> previewShoppingItem = item to url }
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
                            items(todoItems, key = { "todo_${it.id}" }) { item ->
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
                            items(calendarEvents, key = { "event_${it.id}" }) { event ->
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
        }

        // Floating Header + Single-Layer Live-Blur Pills (matching the bottom navigation pill)
        val blurStyle = snapBlurStyle()
        val blurBorder = snapBlurBorder()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Lists & Events",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                if (activeListTab != 2) {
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
                                Icons.Default.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Add",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            val tabs = listOf(
                "Shopping (${shoppingItems.size})",
                "To-Dos (${todoItems.size})",
                "Events (${calendarEvents.size})"
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .hazeEffect(state = hazeState, style = blurStyle)
                    .border(blurBorder, CircleShape)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEachIndexed { index, label ->
                        val selected = activeListTab == index
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(CircleShape)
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
                                .clickable { activeListTab = index }
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    previewShoppingItem?.let { (item, imageUrl) ->
        Dialog(onDismissRequest = { previewShoppingItem = null }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = snapMenuSurfaceColor(),
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                border = snapBlurBorder(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    val meta = listOf(item.priceOrDueHint, item.details)
                        .filter { it.isNotBlank() }
                        .joinToString(" • ")
                    if (meta.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { previewShoppingItem = null }) {
                            Text("Close")
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var hint by remember { mutableStateOf("") }
        val targetType = if (activeListTab == 0) ListType.SHOPPING else ListType.TODO

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = snapMenuSurfaceColor(),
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

@Composable
private fun ShoppingShowcaseCard(
    item: ListItemEntity,
    imageModel: String?,
    onDelete: () -> Unit,
    onPreviewImage: (String) -> Unit
) {
    var loadFailed by remember(imageModel) { mutableStateOf(false) }
    val hasValidImage = !imageModel.isNullOrBlank() && !loadFailed

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = snapCardColors(),
        border = snapCardBorder(),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Prominent product preview image on the left
            Box(
                modifier = Modifier
                    .size(112.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                    .then(
                        if (!imageModel.isNullOrBlank() && !loadFailed) {
                            Modifier.clickable { onPreviewImage(imageModel) }
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (hasValidImage) {
                    AsyncImage(
                        model = imageModel,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        onError = { loadFailed = true },
                        onSuccess = { loadFailed = false },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShoppingBag,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = "Product",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.width(14.dp))

            // Right side: Title + top-right completion circle & delete + price pill + details
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 112.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDelete),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Delete",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    if (item.priceOrDueHint.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = item.priceOrDueHint,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (item.details.isNotBlank()) {
                        Text(
                            text = item.details,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val sourceFooter = when (item.sourceType) {
                        "SCREENSHOT" -> "From screenshot"
                        "LINK" -> "From shared link"
                        else -> "Added manually"
                    }
                    Text(
                        text = sourceFooter,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        maxLines = 1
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
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = snapDarkControlSurfaceColor()
                    ),
                    border = snapBlurBorder(),
                    label = { Text("Synced") },
                    leadingIcon = { Icon(Icons.Default.Check, contentDescription = null, tint = KeepGreen, modifier = Modifier.size(16.dp)) }
                )
            } else {
                FilledTonalButton(
                    onClick = onSync,
                    colors = snapDarkTonalButtonColors(),
                    border = snapBlurBorder()
                ) {
                    Text("Add")
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Close, contentDescription = "Delete", modifier = Modifier.size(18.dp))
            }
        }
    }
}
