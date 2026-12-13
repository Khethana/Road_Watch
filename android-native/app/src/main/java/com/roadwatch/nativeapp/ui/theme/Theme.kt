package com.roadwatch.nativeapp.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

/**
 * Material 3 color schemes mapped to Road Watch brand colors.
 * These integrate with MaterialTheme for standard M3 components.
 * For custom semantic colors (danger, warning, etc.), use LocalRoadWatchColors.
 */
private val RoadWatchLightColorScheme = lightColorScheme(
    primary = Color(0xFFF97316),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFF7ED),      // Orange 50 equivalent
    onPrimaryContainer = Color(0xFF7C2D12),    // Orange 900

    secondary = Color(0xFFF1F5F9),             // elevated
    onSecondary = Color(0xFF0F172A),           // textPrimary
    secondaryContainer = Color(0xFFF1F5F9),
    onSecondaryContainer = Color(0xFF475569),

    background = Color(0xFFF8FAFC),            // page
    onBackground = Color(0xFF0F172A),          // textPrimary

    surface = Color(0xFFFFFFFF),               // surface
    onSurface = Color(0xFF0F172A),             // textPrimary
    surfaceVariant = Color(0xFFF1F5F9),        // elevated
    onSurfaceVariant = Color(0xFF475569),      // textSecondary

    error = Color(0xFFEF4444),                 // danger
    onError = Color.White,

    outline = Color(0x14000000),               // border
    outlineVariant = Color(0x14000000),
)

private val RoadWatchDarkColorScheme = darkColorScheme(
    primary = Color(0xFFF97316),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF431407),
    onPrimaryContainer = Color(0xFFFED7AA),

    secondary = Color(0xFF1F2937),             // elevated
    onSecondary = Color(0xFFF9FAFB),
    secondaryContainer = Color(0xFF1F2937),
    onSecondaryContainer = Color(0xFF9CA3AF),

    background = Color(0xFF0A0F1E),            // page
    onBackground = Color(0xFFF9FAFB),          // textPrimary

    surface = Color(0xFF111827),               // surface
    onSurface = Color(0xFFF9FAFB),             // textPrimary
    surfaceVariant = Color(0xFF1F2937),        // elevated
    onSurfaceVariant = Color(0xFF9CA3AF),      // textSecondary

    error = Color(0xFFEF4444),
    onError = Color.White,

    outline = Color(0x14FFFFFF),               // border
    outlineVariant = Color(0x14FFFFFF),
)

@Composable
fun RoadWatchTheme(
    isDark: Boolean,
    content: @Composable () -> Unit
) {
    val colorScheme = if (isDark) RoadWatchDarkColorScheme else RoadWatchLightColorScheme
    val roadWatchColors = if (isDark) DarkRoadWatchColors else LightRoadWatchColors

    CompositionLocalProvider(LocalRoadWatchColors provides roadWatchColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RoadWatchTypography,
            content = content
        )
    }
}

/**
 * Convenience accessor for Road Watch semantic colors from any composable.
 * Usage: RoadWatchTheme.colors.primary, RoadWatchTheme.colors.danger, etc.
 */
object RoadWatchTheme {
    val colors: RoadWatchColors
        @Composable
        get() = LocalRoadWatchColors.current
}
