package com.roadwatch.nativeapp.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Road Watch custom color palette — exact hex values from the web app's
 * CSS custom properties (src/styles/index.css + tailwind.config.ts).
 */
@Immutable
data class RoadWatchColors(
    // Backgrounds
    val page: Color,
    val surface: Color,
    val elevated: Color,

    // Borders
    val border: Color,
    val borderAccent: Color,

    // Text
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,

    // Brand & Semantic
    val primary: Color,
    val primaryDark: Color,
    val danger: Color,
    val warning: Color,
    val success: Color,
    val info: Color,
)

val LightRoadWatchColors = RoadWatchColors(
    page = Color(0xFFF8FAFC),           // Slate 50
    surface = Color(0xFFFFFFFF),         // White
    elevated = Color(0xFFF1F5F9),        // Slate 100

    border = Color(0x14000000),          // rgba(0,0,0,0.08)
    borderAccent = Color(0x4DF97316),    // rgba(249,115,22,0.3)

    textPrimary = Color(0xFF0F172A),     // Slate 900
    textSecondary = Color(0xFF475569),   // Slate 600
    textMuted = Color(0xFF94A3B8),       // Slate 400

    primary = Color(0xFFF97316),         // Orange 500
    primaryDark = Color(0xFFEA580C),     // Orange 600
    danger = Color(0xFFEF4444),          // Red 500
    warning = Color(0xFFF59E0B),         // Amber 500
    success = Color(0xFF22C55E),         // Green 500
    info = Color(0xFF3B82F6),            // Blue 500
)

val DarkRoadWatchColors = RoadWatchColors(
    page = Color(0xFF0A0F1E),            // Dark Navy
    surface = Color(0xFF111827),          // Gray 900
    elevated = Color(0xFF1F2937),         // Gray 800

    border = Color(0x14FFFFFF),           // rgba(255,255,255,0.08)
    borderAccent = Color(0x33F97316),     // rgba(249,115,22,0.2)

    textPrimary = Color(0xFFF9FAFB),     // Gray 50
    textSecondary = Color(0xFF9CA3AF),   // Gray 400
    textMuted = Color(0xFF6B7280),       // Gray 500

    primary = Color(0xFFF97316),         // Orange 500 (same in both modes)
    primaryDark = Color(0xFFEA580C),     // Orange 600
    danger = Color(0xFFEF4444),          // Red 500
    warning = Color(0xFFF59E0B),         // Amber 500
    success = Color(0xFF22C55E),         // Green 500
    info = Color(0xFF3B82F6),            // Blue 500
)

val LocalRoadWatchColors = staticCompositionLocalOf { LightRoadWatchColors }
