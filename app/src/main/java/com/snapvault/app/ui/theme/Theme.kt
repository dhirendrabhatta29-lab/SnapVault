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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.snapvault.app.data.local.AppDarkMode
import com.snapvault.app.data.local.AppThemeStyle

val KeepGreen = Color(0xFF22C55E)
val DeleteRed = Color(0xFFEF4444)
val AmberStar = Color(0xFFF59E0B)

val LocalAppThemeStyle = staticCompositionLocalOf { AppThemeStyle.MATERIAL_EXPRESSIVE }
val LocalIsDarkTheme = staticCompositionLocalOf { true }

// --- Material 3 Expressive Palettes (vibrant plum, violet-berry & warm coral-teal accents) ---
private val ExpressiveDark = darkColorScheme(
    primary = Color(0xFFD0BCFF),
    onPrimary = Color(0xFF331B6B),
    primaryContainer = Color(0xFF4F328E),
    onPrimaryContainer = Color(0xFFEDE0FF),
    secondary = Color(0xFFFFB2C7),
    onSecondary = Color(0xFF5A112F),
    secondaryContainer = Color(0xFF772947),
    onSecondaryContainer = Color(0xFFFFD9E3),
    tertiary = Color(0xFF6EE7B7),
    background = Color(0xFF12101A),
    surface = Color(0xFF1A1726),
    surfaceVariant = Color(0xFF272238),
    onBackground = Color(0xFFF5F2FA),
    onSurface = Color(0xFFF5F2FA),
    onSurfaceVariant = Color(0xFFC4BDD6)
)

private val ExpressiveLight = lightColorScheme(
    primary = Color(0xFF6A38D4),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEADDFF),
    onPrimaryContainer = Color(0xFF25005A),
    secondary = Color(0xFFCE3B74),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFD9E3),
    onSecondaryContainer = Color(0xFF3E001E),
    tertiary = Color(0xFF0D9488),
    background = Color(0xFFFAF7FF),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFF1EBF9),
    onBackground = Color(0xFF1B1726),
    onSurface = Color(0xFF1B1726),
    onSurfaceVariant = Color(0xFF534B66)
)

// --- Liquid Glass Palettes (Apple-inspired translucent frost + luminous cyan/ice-blue) ---
private val LiquidGlassDark = darkColorScheme(
    primary = Color(0xFF7DD3FC),
    onPrimary = Color(0xFF062538),
    primaryContainer = Color(0x4D38BDF8),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = Color(0xFFC4B5FD),
    onSecondary = Color(0xFF1F1240),
    tertiary = Color(0xFF5EEAD4),
    background = Color(0xFF070B14),
    surface = Color(0xFF111A2E),
    surfaceVariant = Color(0xFF1B2742),
    onBackground = Color(0xFFF8FAFC),
    onSurface = Color(0xFFF8FAFC),
    onSurfaceVariant = Color(0xFFCBD5E1)
)

private val LiquidGlassLight = lightColorScheme(
    primary = Color(0xFF0284C7),
    onPrimary = Color.White,
    primaryContainer = Color(0x66BAE6FD),
    onPrimaryContainer = Color(0xFF082F49),
    secondary = Color(0xFF7C3AED),
    onSecondary = Color.White,
    tertiary = Color(0xFF0D9488),
    background = Color(0xFFEAF2FB),
    surface = Color(0xFFF3F8FE),
    surfaceVariant = Color(0xFFE2ECF8),
    onBackground = Color(0xFF0F172A),
    onSurface = Color(0xFF0F172A),
    onSurfaceVariant = Color(0xFF334155)
)

// --- Classic Clean Palettes ---
private val ClassicDark = darkColorScheme(
    primary = Color(0xFF818CF8),
    onPrimary = Color(0xFF111322),
    primaryContainer = Color(0xFF282B54),
    onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = Color(0xFFA78BFA),
    tertiary = Color(0xFF14B8A6),
    background = Color(0xFF0E1016),
    surface = Color(0xFF151822),
    surfaceVariant = Color(0xFF1E2230),
    onBackground = Color(0xFFF3F4F6),
    onSurface = Color(0xFFF3F4F6),
    onSurfaceVariant = Color(0xFF9CA3AF)
)

private val ClassicLight = lightColorScheme(
    primary = Color(0xFF4F46E5),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E7FF),
    onPrimaryContainer = Color(0xFF1E1B4B),
    secondary = Color(0xFF7C3AED),
    tertiary = Color(0xFF0D9488),
    background = Color(0xFFF8F9FC),
    surface = Color.White,
    surfaceVariant = Color(0xFFEEF0F7),
    onBackground = Color(0xFF111827),
    onSurface = Color(0xFF111827),
    onSurfaceVariant = Color(0xFF4B5563)
)

private val ExpressiveShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

private val LiquidGlassShapes = Shapes(
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(30.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

private val ClassicShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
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
            shapes = shapes,
            content = content
        )
    }
}

/**
 * Ambient backdrop that renders an Apple Liquid Glass luminous aurora gradient when
 * Liquid Glass is active, a subtle expressive tonal wash in Material 3 Expressive,
 * or a crisp solid surface in Classic mode.
 */
@Composable
fun SnapVaultBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val style = LocalAppThemeStyle.current
    val isDark = LocalIsDarkTheme.current
    val primaryColor = MaterialTheme.colorScheme.primary

    val baseColor = when (style) {
        AppThemeStyle.LIQUID_GLASS -> if (isDark) Color(0xFF060A14) else Color(0xFFEAF3FC)
        AppThemeStyle.MATERIAL_EXPRESSIVE -> if (isDark) Color(0xFF100C1A) else Color(0xFFFAF6FF)
        AppThemeStyle.CLASSIC -> MaterialTheme.colorScheme.background
    }

    val auroraModifier = modifier
        .background(baseColor)
        .drawWithCache {
            val w = size.width
            val h = size.height
            val circles: List<Triple<Brush, Offset, Float>> = when (style) {
                AppThemeStyle.LIQUID_GLASS -> {
                    if (isDark) {
                        listOf(
                            Triple(
                                Brush.radialGradient(
                                    colors = listOf(Color(0x5C38BDF8), Color.Transparent),
                                    center = Offset(w * 0.14f, h * 0.10f),
                                    radius = w * 0.92f
                                ),
                                Offset(w * 0.14f, h * 0.10f),
                                w * 0.92f
                            ),
                            Triple(
                                Brush.radialGradient(
                                    colors = listOf(Color(0x54818CF8), Color.Transparent),
                                    center = Offset(w * 0.90f, h * 0.42f),
                                    radius = w * 0.95f
                                ),
                                Offset(w * 0.90f, h * 0.42f),
                                w * 0.95f
                            ),
                            Triple(
                                Brush.radialGradient(
                                    colors = listOf(Color(0x472DD4BF), Color.Transparent),
                                    center = Offset(w * 0.16f, h * 0.80f),
                                    radius = w * 0.90f
                                ),
                                Offset(w * 0.16f, h * 0.80f),
                                w * 0.90f
                            ),
                            Triple(
                                Brush.radialGradient(
                                    colors = listOf(Color(0x36C084FC), Color.Transparent),
                                    center = Offset(w * 0.82f, h * 0.92f),
                                    radius = w * 0.78f
                                ),
                                Offset(w * 0.82f, h * 0.92f),
                                w * 0.78f
                            )
                        )
                    } else {
                        listOf(
                            Triple(
                                Brush.radialGradient(
                                    colors = listOf(Color(0x737DD3FC), Color.Transparent),
                                    center = Offset(w * 0.12f, h * 0.10f),
                                    radius = w * 0.90f
                                ),
                                Offset(w * 0.12f, h * 0.10f),
                                w * 0.90f
                            ),
                            Triple(
                                Brush.radialGradient(
                                    colors = listOf(Color(0x66C4B5FD), Color.Transparent),
                                    center = Offset(w * 0.88f, h * 0.46f),
                                    radius = w * 0.95f
                                ),
                                Offset(w * 0.88f, h * 0.46f),
                                w * 0.95f
                            ),
                            Triple(
                                Brush.radialGradient(
                                    colors = listOf(Color(0x5E99F6E4), Color.Transparent),
                                    center = Offset(w * 0.20f, h * 0.84f),
                                    radius = w * 0.85f
                                ),
                                Offset(w * 0.20f, h * 0.84f),
                                w * 0.85f
                            )
                        )
                    }
                }

                AppThemeStyle.MATERIAL_EXPRESSIVE -> {
                    val alphaTop = if (isDark) 0.34f else 0.28f
                    val alphaMid = if (isDark) 0.28f else 0.22f
                    val alphaBot = if (isDark) 0.22f else 0.18f
                    listOf(
                        Triple(
                            Brush.radialGradient(
                                colors = listOf(Color(0xFF8B5CF6).copy(alpha = alphaTop), Color.Transparent),
                                center = Offset(w * 0.16f, h * 0.10f),
                                radius = w * 0.92f
                            ),
                            Offset(w * 0.16f, h * 0.10f),
                            w * 0.92f
                        ),
                        Triple(
                            Brush.radialGradient(
                                colors = listOf(Color(0xFFEC4899).copy(alpha = alphaMid), Color.Transparent),
                                center = Offset(w * 0.88f, h * 0.46f),
                                radius = w * 0.92f
                            ),
                            Offset(w * 0.88f, h * 0.46f),
                            w * 0.92f
                        ),
                        Triple(
                            Brush.radialGradient(
                                colors = listOf(Color(0xFF14B8A6).copy(alpha = alphaBot), Color.Transparent),
                                center = Offset(w * 0.18f, h * 0.86f),
                                radius = w * 0.85f
                            ),
                            Offset(w * 0.18f, h * 0.86f),
                            w * 0.85f
                        )
                    )
                }

                AppThemeStyle.CLASSIC -> {
                    listOf(
                        Triple(
                            Brush.radialGradient(
                                colors = listOf(
                                    primaryColor.copy(alpha = if (isDark) 0.18f else 0.12f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.82f, h * 0.08f),
                                radius = w * 0.90f
                            ),
                            Offset(w * 0.82f, h * 0.08f),
                            w * 0.90f
                        )
                    )
                }
            }
            onDrawBehind {
                circles.forEach { (brush, center, radius) ->
                    drawCircle(brush = brush, center = center, radius = radius)
                }
            }
        }

    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
        Box(modifier = auroraModifier.fillMaxSize(), content = content)
    }
}

/**
 * Helper returning adaptive card container colors & specular glass borders for the active theme.
 */
@Composable
fun snapCardColors(): CardColors {
    val style = LocalAppThemeStyle.current
    val isDark = LocalIsDarkTheme.current
    val contentColor = MaterialTheme.colorScheme.onSurface
    return when (style) {
        AppThemeStyle.LIQUID_GLASS -> CardDefaults.cardColors(
            containerColor = if (isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.68f),
            contentColor = contentColor
        )
        AppThemeStyle.MATERIAL_EXPRESSIVE -> CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
            contentColor = contentColor
        )
        AppThemeStyle.CLASSIC -> CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            contentColor = contentColor
        )
    }
}

@Composable
fun snapCardBorder(): BorderStroke? {
    val style = LocalAppThemeStyle.current
    val isDark = LocalIsDarkTheme.current
    return when (style) {
        AppThemeStyle.LIQUID_GLASS -> BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = if (isDark) {
                    listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.08f))
                } else {
                    listOf(Color.White.copy(alpha = 0.95f), Color.White.copy(alpha = 0.35f))
                }
            )
        )
        AppThemeStyle.MATERIAL_EXPRESSIVE -> BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
        )
        AppThemeStyle.CLASSIC -> null
    }
}
