package com.snapvault.app.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.snapvault.app.data.local.SnapCategory
import com.snapvault.app.ui.theme.LocalIsDarkTheme
import com.snapvault.app.ui.theme.snapCardBorder
import com.snapvault.app.ui.theme.snapCardColors
import com.snapvault.app.ui.theme.snapDarkTonalButtonColors
import com.snapvault.app.ui.theme.snapMenuSurfaceColor
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun snapBlurStyle(): HazeStyle {
    val isDark = LocalIsDarkTheme.current
    val tintColor = if (isDark) {
        Color.Black.copy(alpha = 0.28f)
    } else {
        Color.Black.copy(alpha = 0.14f)
    }
    val fallbackColor = if (isDark) {
        Color.Black.copy(alpha = 0.44f)
    } else {
        Color.Black.copy(alpha = 0.22f)
    }
    return HazeStyle(
        backgroundColor = Color.Transparent,
        tint = HazeTint(tintColor),
        blurRadius = 24.dp,
        noiseFactor = 0.04f,
        fallbackTint = HazeTint(fallbackColor)
    )
}

@Composable
fun snapBlurBorder(): BorderStroke {
    val isDark = LocalIsDarkTheme.current
    return BorderStroke(
        0.75.dp,
        if (isDark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.14f)
    )
}

fun hasGlobalDeletePermission(context: Context): Boolean = when {
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
        MediaStore.canManageMedia(context) || Environment.isExternalStorageManager()
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.R ->
        Environment.isExternalStorageManager()
    else -> true
}

fun launchGlobalDeletePermissionSettings(context: Context) {
    val pkgUri = Uri.parse("package:${context.packageName}")
    val candidates = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            add(Intent(Settings.ACTION_REQUEST_MANAGE_MEDIA, pkgUri))
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            add(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, pkgUri))
            add(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
        }
        add(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri))
    }
    for (intent in candidates) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val launched = runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (launched) break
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
fun MinimalScanToast(
    message: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null
) {
    LaunchedEffect(message) {
        if (!message.isNullOrBlank()) {
            delay(2500L)
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
        modifier = modifier
            .statusBarsPadding()
            .padding(top = 10.dp, start = 20.dp, end = 20.dp)
    ) {
        val blurStyle = snapBlurStyle()
        Surface(
            onClick = onDismiss,
            shape = CircleShape,
            color = if (hazeState != null) Color.Transparent else snapMenuSurfaceColor(),
            border = snapBlurBorder(),
            shadowElevation = if (hazeState != null) 0.dp else 6.dp,
            modifier = if (hazeState != null) {
                Modifier
                    .clip(CircleShape)
                    .hazeEffect(state = hazeState, style = blurStyle)
            } else {
                Modifier
            }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = message.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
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
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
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
                    colors = snapDarkTonalButtonColors()
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}
