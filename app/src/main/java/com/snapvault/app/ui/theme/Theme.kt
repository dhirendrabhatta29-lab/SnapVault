package com.snapvault.app.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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

// --- Material 3 Expressive Palettes ---
private val ExpressiveDark = darkColorScheme(
    primary = Color(0xFFCBB6FF),
    onPrimary = Color(0xFF220E4F),
    primaryContainer = Color(0xFF3E2775),
    onPrimaryContainer = Color(0xFFF1E8FF),
    secondary = Color(0xFFF48FB1),
    onSecondary = Color(0xFF4A0E26),
    secondaryContainer = Color(0xFF4A213C),
    onSecondaryContainer = Color(0xFFFFD8E8),
    tertiary = Color(0xFF6EE7B7),
    background = Color(0xFF0F0D18),
    surface = Color(0xFF171425),
    surfaceVariant = Color(0xFF211C33),
    onBackground = Color(0xFFF6F3FF),
    onSurface = Color(0xFFF6F3FF),
    onSurfaceVariant = Color(0xFFB7AECB)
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

// --- Liquid Glass Palettes (Translucent frost + luminous cyan/ice-blue) ---
private val LiquidGlassDark = darkColorScheme(
    primary = Color(0xFF7DD3FC),
    onPrimary = Color(0xFF062538),
    primaryContainer = Color(0x4D38BDF8),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = Color(0xFFC4B5FD),
    onSecondary = Color(0xFF1E1045),
    tertiary = Color(0xFF5EEAD4),
    background = Color(0xFF070B14),
    surface = Color(0xFF101829),
    surfaceVariant = Color(0xFF182238),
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
    surface = Color(0xFFF5F9FF),
    surfaceVariant = Color(0xFFE1ECF9),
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
    onSecondary = Color(0xFF1E1338),
    tertiary = Color(0xFF14B8A6),
    background = Color(0xFF0E1016),
    surface = Color(0xFF151822),
    surfaceVariant = Color(0xFF1E2230),
    onBackground = Color(0xFFF3F4F6),
    onSurface = Color(0xFFF3F4F6),
    onSurfaceVariant = Color(0xFFA1A8B8)
)

private val ClassicLight = lightColorScheme(
    primary = Color(0xFF4F46E5),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E7FF),
    onPrimaryContainer = Color(0xFF1E1B4B),
    secondary = Color(0xFF7C3AED),
    onSecondary = Color.White,
    tertiary = Color(0xFF0D9488),
    background = Color(0xFFF8F9FC),
    surface = Color.White,
    surfaceVariant = Color(0xFFEEF0F7),
    onBackground = Color(0xFF111827),
    onSurface = Color(0xFF111827),
    onSurfaceVariant = Color(0xFF4B5563)
)

private val SnapVaultTypography = Typography(
    headlineMedium = TextStyle(
        fontSize = 28.sp,
        lineHeight = 34.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.5).sp
    ),
    titleLarge = TextStyle(
        fontSize = 21.sp,
        lineHeight = 27.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.25).sp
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
        lineHeight = 17.sp,
        letterSpacing = 0.15.sp
    )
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
            typography = SnapVaultTypography,
            shapes = shapes,
            content = content
        )
    }
}

/**
 * Ambient backdrop that renders soft radial glow orbs and ensures
 * LocalContentColor defaults to MaterialTheme.colorScheme.onBackground.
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
                listOf(Color(0xFF06101F), Color(0xFF100E28), Color(0xFF051822))
            } else {
                listOf(Color(0xFFDCEEFF), Color(0xFFEEE6FF), Color(0xFFD9F7F4))
            }
            modifier.background(
                Brush.linearGradient(
                    colors = colors,
                    start = Offset(0f, 0f),
                    end = Offset(1200f, 2200f)
                )
            )
        }

        AppThemeStyle.MATERIAL_EXPRESSIVE -> {
            val colors = if (isDark) {
                listOf(Color(0xFF120F20), Color(0xFF0F0D18), Color(0xFF161022))
            } else {
                listOf(Color(0xFFFBF7FF), Color(0xFFFFF5FA), Color(0xFFF4F7FF))
            }
            modifier.background(Brush.verticalGradient(colors))
        }

        AppThemeStyle.CLASSIC -> modifier.background(MaterialTheme.colorScheme.background)
    }

    Box(modifier = bgModifier.fillMaxSize()) {
        if (style != AppThemeStyle.CLASSIC) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                when (style) {
                    AppThemeStyle.LIQUID_GLASS -> {
                        val orb1 = if (isDark) Color(0xFF38BDF8).copy(alpha = 0.22f) else Color(0xFF38BDF8).copy(alpha = 0.22f)
                        val orb2 = if (isDark) Color(0xFF818CF8).copy(alpha = 0.20f) else Color(0xFFA78BFA).copy(alpha = 0.18f)
                        val orb3 = if (isDark) Color(0xFF2DD4BF).copy(alpha = 0.16f) else Color(0xFF2DD4BF).copy(alpha = 0.16f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(orb1, Color.Transparent),
                                center = Offset(w * 0.15f, h * 0.12f),
                                radius = w * 0.65f
                            ),
                            center = Offset(w * 0.15f, h * 0.12f),
                            radius = w * 0.65f
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(orb2, Color.Transparent),
                                center = Offset(w * 0.88f, h * 0.36f),
                                radius = w * 0.58f
                            ),
                            center = Offset(w * 0.88f, h * 0.36f),
                            radius = w * 0.58f
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(orb3, Color.Transparent),
                                center = Offset(w * 0.28f, h * 0.84f),
                                radius = w * 0.62f
                            ),
                            center = Offset(w * 0.28f, h * 0.84f),
                            radius = w * 0.62f
                        )
                    }

                    AppThemeStyle.MATERIAL_EXPRESSIVE -> {
                        val orb1 = if (isDark) Color(0xFF8B5CF6).copy(alpha = 0.18f) else Color(0xFF8B5CF6).copy(alpha = 0.09f)
                        val orb2 = if (isDark) Color(0xFFEC4899).copy(alpha = 0.12f) else Color(0xFFEC4899).copy(alpha = 0.07f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(orb1, Color.Transparent),
                                center = Offset(w * 0.12f, h * 0.10f),
                                radius = w * 0.62f
                            ),
                            center = Offset(w * 0.12f, h * 0.10f),
                            radius = w * 0.62f
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(orb2, Color.Transparent),
                                center = Offset(w * 0.90f, h * 0.78f),
                                radius = w * 0.55f
                            ),
                            center = Offset(w * 0.90f, h * 0.78f),
                            radius = w * 0.55f
                        )
                    }

                    else -> Unit
                }
            }
        }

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
            containerColor = if (isDark) Color.White.copy(alpha = 0.11f) else Color.White.copy(alpha = 0.72f),
            contentColor = onSurf
        )
        AppThemeStyle.MATERIAL_EXPRESSIVE -> CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.78f else 0.76f),
            contentColor = onSurf
        )
        AppThemeStyle.CLASSIC -> CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.65f else 0.55f),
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
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = if (isDark) {
                    listOf(Color.White.copy(alpha = 0.36f), Color.White.copy(alpha = 0.09f))
                } else {
                    listOf(Color.White.copy(alpha = 0.95f), Color.White.copy(alpha = 0.35f))
                }
            )
        )
        AppThemeStyle.MATERIAL_EXPRESSIVE -> BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.18f else 0.14f)
        )
        AppThemeStyle.CLASSIC -> BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
        )
    }
}
