package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

// Dark (Obsidian Slate) surfaces
val DarkBackground = Color(0xFF0B0E14)
val DarkSurface = Color(0xFF11161F)
val DarkSurfaceVariant = Color(0xFF1A2230)
val DarkSurfaceHigh = Color(0xFF212B3B)
val DarkOutline = Color(0xFF2B3648)
val DarkOutlineVariant = Color(0xFF1E2634)
val DarkOnSurface = Color(0xFFF1F5F9)
val DarkOnSurfaceVariant = Color(0xFF94A3B8)

// AMOLED True Black surfaces
val AmoledBackground = Color(0xFF000000)
val AmoledSurface = Color(0xFF080A0E)
val AmoledSurfaceVariant = Color(0xFF11151C)
val AmoledSurfaceHigh = Color(0xFF181E28)
val AmoledOutline = Color(0xFF232B38)
val AmoledOutlineVariant = Color(0xFF151B24)

// Clean Light surfaces
val LightBackground = Color(0xFFF4F6F9)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFEAEFF5)
val LightSurfaceHigh = Color(0xFFE2E8F0)
val LightOutline = Color(0xFFCBD5E1)
val LightOutlineVariant = Color(0xFFE2E8F0)
val LightOnSurface = Color(0xFF0F172A)
val LightOnSurfaceVariant = Color(0xFF475569)

// Semantic tokens
val DefaultEmerald = Color(0xFF10B981)
val DangerRed = Color(0xFFEF4444)
val WarningAmber = Color(0xFFF59E0B)

fun onAccentFor(accent: Color): Color {
    return if (accent.luminance() > 0.45f) Color(0xFF061016) else Color(0xFFFFFFFF)
}

fun blendColors(base: Color, overlay: Color, ratio: Float): Color {
    val r = ratio.coerceIn(0f, 1f)
    return Color(
        red = base.red * (1f - r) + overlay.red * r,
        green = base.green * (1f - r) + overlay.green * r,
        blue = base.blue * (1f - r) + overlay.blue * r,
        alpha = 1f
    )
}
