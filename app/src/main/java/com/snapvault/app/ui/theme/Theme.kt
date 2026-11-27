package com.snapvault.app.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snapvault.app.data.local.AppDarkMode
import com.snapvault.app.data.local.AppThemeStyle

val KeepGreen = Color(0xFF22C55E)
val DeleteRed = Color(0xFFEF4444)
val AmberStar = Color(0xFFF59E0B)

val LocalAppThemeStyle = staticCompositionLocalOf { AppThemeStyle.MATERIAL_EXPRESSIVE }
val LocalIsDarkTheme = staticCompositionLocalOf { true }

// --- Material 3 Expressive Palettes (Refined & Quiet) ---
private val ExpressiveDark = darkColorScheme(
    primary = Color(0xFFC4B5FD),
    onPrimary = Color(0xFF1A1333),
    primaryContainer = Color(0xFF2B2542),
    onPrimaryContainer = Color(0xFFEDE9FE),
    secondary = Color(0xFFA78BFA),
    onSecondary = Color(0xFF191130),
    secondaryContainer = Color(0xFF282338),
    onSecondaryContainer = Color(0xFFE4E0F5),
    tertiary = Color(0xFF6EE7B7),
    background = Color(0xFF0E0E12),
    surface = Color(0xFF17171E),
    surfaceVariant = Color(0xFF22222C),
    onBackground = Color(0xFFF4F4F7),
    onSurface = Color(0xFFF4F4F7),
    onSurfaceVariant = Color(0xFF9C9CA8)
)

private val ExpressiveLight = lightColorScheme(
    primary = Color(0xFF5B4BDB),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFECEAFD),
    onPrimaryContainer = Color(0xFF1E1756),
    secondary = Color(0xFF7C6AE6),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF1EFF9),
    onSecondaryContainer = Color(0xFF261E54),
    tertiary = Color(0xFF0D9488),
    background = Color(0xFFFAFAFC),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFF0F0F5),
    onBackground = Color(0xFF141418),
    onSurface = Color(0xFF141418),
    onSurfaceVariant = Color(0xFF62626E)
)

// --- Liquid Glass Palettes (Airy frosted surfaces) ---
private val LiquidGlassDark = darkColorScheme(
    primary = Color(0xFF93C5FD),
    onPrimary = Color(0xFF0A1E36),
    primaryContainer = Color(0x2E93C5FD),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = Color(0xFFC4B5FD),
    onSecondary = Color(0xFF1C1338),
    tertiary = Color(0xFF5EEAD4),
    background = Color(0xFF090D16),
    surface = Color(0xFF121826),
    surfaceVariant = Color(0xFF1B2336),
    onBackground = Color(0xFFF4F6FA),
    onSurface = Color(0xFFF4F6FA),
    onSurfaceVariant = Color(0xFFA8B3C5)
)

private val LiquidGlassLight = lightColorScheme(
    primary = Color(0xFF2563EB),
    onPrimary = Color.White,
    primaryContainer = Color(0x2E60A5FA),
    onPrimaryContainer = Color(0xFF0F294D),
    secondary = Color(0xFF6D28D9),
    onSecondary = Color.White,
    tertiary = Color(0xFF0D9488),
    background = Color(0xFFEEF3FA),
    surface = Color(0xFFF8FBFF),
    surfaceVariant = Color(0xFFE5ECF6),
    onBackground = Color(0xFF101828),
    onSurface = Color(0xFF101828),
    onSurfaceVariant = Color(0xFF526075)
)

// --- Classic Clean Palettes ---
private val ClassicDark = darkColorScheme(
    primary = Color(0xFFA5B4FC),
    onPrimary = Color(0xFF111322),
    primaryContainer = Color(0xFF25283D),
    onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = Color(0xFFA78BFA),
    onSecondary = Color(0xFF1E1338),
    tertiary = Color(0xFF14B8A6),
    background = Color(0xFF0E1015),
    surface = Color(0xFF161920),
    surfaceVariant = Color(0xFF20242E),
    onBackground = Color(0xFFF3F4F6),
    onSurface = Color(0xFFF3F4F6),
    onSurfaceVariant = Color(0xFF9CA3AF)
)

private val ClassicLight = lightColorScheme(
    primary = Color(0xFF4F46E5),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE8EAFC),
    onPrimaryContainer = Color(0xFF1E1B4B),
    secondary = Color(0xFF7C3AED),
    onSecondary = Color.White,
    tertiary = Color(0xFF0D9488),
    background = Color(0xFFF9FAFB),
    surface = Color.White,
    surfaceVariant = Color(0xFFF1F3F7),
    onBackground = Color(0xFF111827),
    onSurface = Color(0xFF111827),
    onSurfaceVariant = Color(0xFF6B7280)
)

private val SnapVaultTypography = Typography(
    headlineMedium = TextStyle(
        fontSize = 26.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.sp
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    bodySmall = TextStyle(
        fontSize = 12.5.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp
    )
)

private val ExpressiveShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

private val LiquidGlassShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private val ClassicShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun SnapVaultTheme(
    themeStyle: AppThemeStyle = AppThemeStyle.MATERIAL_EXPRESSIVE,
    darkMode: AppDarkMode = AppDarkMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (darkMode) {
        AppDarkMode.SYSTEM -> isSystemInDarkTheme()
        AppDarkMode.DARK -> true
        AppDarkMode.LIGHT -> false
    }

    val colorScheme = when (themeStyle) {
        AppThemeStyle.MATERIAL_EXPRESSIVE -> if (isDark) ExpressiveDark else ExpressiveLight
        AppThemeStyle.LIQUID_GLASS -> if (isDark) LiquidGlassDark else LiquidGlassLight
        AppThemeStyle.CLASSIC -> if (isDark) ClassicDark else ClassicLight
    }

    val shapes = when (themeStyle) {
        AppThemeStyle.MATERIAL_EXPRESSIVE -> ExpressiveShapes
        AppThemeStyle.LIQUID_GLASS -> LiquidGlassShapes
        AppThemeStyle.CLASSIC -> ClassicShapes
    }

    CompositionLocalProvider(
        LocalAppThemeStyle provides themeStyle,
        LocalIsDarkTheme provides isDark
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SnapVaultTypography,
            shapes = shapes,
            content = content
        )
    }
}

/**
 * Calm, understated backdrop that ensures LocalContentColor defaults to onBackground.
 */
@Composable
fun SnapVaultBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val style = LocalAppThemeStyle.current
    val isDark = LocalIsDarkTheme.current

    val bgModifier = when (style) {
        AppThemeStyle.LIQUID_GLASS -> {
            val colors = if (isDark) {
                listOf(Color(0xFF090D16), Color(0xFF0E1320), Color(0xFF0A111C))
            } else {
                listOf(Color(0xFFEEF3FA), Color(0xFFF5F2FA), Color(0xFFEDF6F8))
            }
            modifier.background(
                Brush.linearGradient(
                    colors = colors,
                    start = Offset(0f, 0f),
                    end = Offset(1100f, 2000f)
                )
            )
        }

        AppThemeStyle.MATERIAL_EXPRESSIVE,
        AppThemeStyle.CLASSIC -> modifier.background(MaterialTheme.colorScheme.background)
    }

    Box(modifier = bgModifier.fillMaxSize()) {
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onBackground
        ) {
            content()
        }
    }
}

/**
 * Helper returning adaptive card container colors & high-contrast contentColor for all theme styles.
 */
@Composable
fun snapCardColors(): CardColors {
    val style = LocalAppThemeStyle.current
    val isDark = LocalIsDarkTheme.current
    val onSurf = MaterialTheme.colorScheme.onSurface
    return when (style) {
        AppThemeStyle.LIQUID_GLASS -> CardDefaults.cardColors(
            containerColor = if (isDark) Color.White.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.72f),
            contentColor = onSurf
        )
        AppThemeStyle.MATERIAL_EXPRESSIVE -> CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = onSurf
        )
        AppThemeStyle.CLASSIC -> CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = onSurf
        )
    }
}

@Composable
fun snapCardBorder(): BorderStroke? {
    val style = LocalAppThemeStyle.current
    val isDark = LocalIsDarkTheme.current
    return when (style) {
        AppThemeStyle.LIQUID_GLASS -> BorderStroke(
            width = 0.75.dp,
            brush = Brush.linearGradient(
                colors = if (isDark) {
                    listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.06f))
                } else {
                    listOf(Color.White.copy(alpha = 0.90f), Color.White.copy(alpha = 0.40f))
                }
            )
        )
        AppThemeStyle.MATERIAL_EXPRESSIVE,
        AppThemeStyle.CLASSIC -> BorderStroke(
            width = 0.5.dp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
        )
    }
}
