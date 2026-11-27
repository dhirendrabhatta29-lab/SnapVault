package com.snapvault.app.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.snapvault.app.data.local.SnapCategory
import com.snapvault.app.ui.theme.snapCardBorder
import com.snapvault.app.ui.theme.snapCardColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SilentTrashAccessState(
    val isAllFilesGranted: Boolean,
    val isManageMediaGranted: Boolean,
    val supportsAllFiles: Boolean,
    val supportsManageMedia: Boolean
) {
    val isSilentTrashReady: Boolean
        get() = isAllFilesGranted || isManageMediaGranted
}

fun readSilentTrashAccessState(context: Context): SilentTrashAccessState {
    val supportsAllFiles = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
    val supportsManageMedia = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val allFiles = Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager()
    val manageMedia = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && MediaStore.canManageMedia(context)
    return SilentTrashAccessState(
        isAllFilesGranted = allFiles,
        isManageMediaGranted = manageMedia,
        supportsAllFiles = supportsAllFiles,
        supportsManageMedia = supportsManageMedia
    )
}

@Composable
fun rememberSilentTrashAccessState(): SilentTrashAccessState {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var state by remember { mutableStateOf(readSilentTrashAccessState(context)) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                state = readSilentTrashAccessState(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return state
}

fun openAllFilesAccessSettings(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
    val pkgUri = Uri.fromParts("package", context.packageName, null)
    val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, pkgUri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }.onFailure {
        val fallback = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(fallback) }
    }
}

fun openManageMediaSettings(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val pkgUri = Uri.fromParts("package", context.packageName, null)
    val intent = Intent(Settings.ACTION_REQUEST_MANAGE_MEDIA, pkgUri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }.onFailure {
        val fallback = Intent(Settings.ACTION_REQUEST_MANAGE_MEDIA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(fallback) }
    }
}

fun categoryColor(category: String): Color = when (category) {
    SnapCategory.MOVIES -> Color(0xFFEC4899)
    SnapCategory.SHOPPING -> Color(0xFF14B8A6)
    SnapCategory.CHATS -> Color(0xFF3B82F6)
    SnapCategory.TODOS -> Color(0xFFF59E0B)
    SnapCategory.EVENTS -> Color(0xFF8B5CF6)
    SnapCategory.LINKS -> Color(0xFF06B6D4)
    else -> Color(0xFF6B7280)
}

fun categoryLabel(category: String): String = when (category) {
    SnapCategory.MOVIES -> "Movies"
    SnapCategory.SHOPPING -> "Shopping"
    SnapCategory.CHATS -> "Chats"
    SnapCategory.TODOS -> "To-Dos"
    SnapCategory.EVENTS -> "Events"
    SnapCategory.LINKS -> "Links"
    else -> "Other"
}

fun formatDateTime(millis: Long): String {
    val fmt = SimpleDateFormat("EEE, MMM d • h:mm a", Locale.getDefault())
    return fmt.format(Date(millis))
}

fun formatShortDate(millis: Long): String {
    val fmt = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
    return fmt.format(Date(millis))
}

@Composable
fun CategoryBadge(category: String, modifier: Modifier = Modifier) {
    val color = categoryColor(category)
    Surface(
        color = color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
    ) {
        Text(
            text = categoryLabel(category),
            color = color,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Card(
        colors = snapCardColors(),
        border = snapCardBorder(),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(14.dp))
                FilledTonalButton(
                    onClick = onAction,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}
