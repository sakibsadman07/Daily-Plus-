package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.AppSettings
import com.example.data.ThemeMode
import com.example.util.DateTimeUtils
import com.example.util.LocalStrings
import com.example.util.stringsFor

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DailyPlusTheme(
    settings: AppSettings,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (settings.themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.AMOLED -> true
        ThemeMode.LIGHT -> false
        ThemeMode.AUTO -> systemDark
    }
    val isAmoled = settings.themeMode == ThemeMode.AMOLED

    val accent = remember(settings.accentColorHex) {
        DateTimeUtils.parseColorSafe(settings.accentColorHex, DefaultEmerald)
    }

    val colorScheme = remember(useDark, isAmoled, accent) {
        if (useDark) {
            val bg = if (isAmoled) AmoledBackground else DarkBackground
            val surf = if (isAmoled) AmoledSurface else DarkSurface
            val surfVar = if (isAmoled) AmoledSurfaceVariant else DarkSurfaceVariant
            val surfHigh = if (isAmoled) AmoledSurfaceHigh else DarkSurfaceHigh
            val outline = if (isAmoled) AmoledOutline else DarkOutline
            val outlineVar = if (isAmoled) AmoledOutlineVariant else DarkOutlineVariant
            darkColorScheme(
                primary = accent,
                onPrimary = onAccentFor(accent),
                primaryContainer = blendColors(surf, accent, 0.22f),
                onPrimaryContainer = blendColors(Color.White, accent, 0.35f),
                secondary = blendColors(accent, Color(0xFF38BDF8), 0.35f),
                onSecondary = onAccentFor(accent),
                secondaryContainer = blendColors(surf, accent, 0.14f),
                onSecondaryContainer = DarkOnSurface,
                tertiary = WarningAmber,
                onTertiary = Color(0xFF1A1200),
                background = bg,
                onBackground = DarkOnSurface,
                surface = surf,
                onSurface = DarkOnSurface,
                surfaceVariant = surfVar,
                onSurfaceVariant = DarkOnSurfaceVariant,
                surfaceContainerLowest = bg,
                surfaceContainerLow = surf,
                surfaceContainer = surf,
                surfaceContainerHigh = surfVar,
                surfaceContainerHighest = surfHigh,
                outline = outline,
                outlineVariant = outlineVar,
                error = DangerRed,
                onError = Color.White,
                errorContainer = Color(0xFF3B1316),
                onErrorContainer = Color(0xFFFCA5A5)
            )
        } else {
            lightColorScheme(
                primary = accent,
                onPrimary = onAccentFor(accent),
                primaryContainer = blendColors(Color.White, accent, 0.16f),
                onPrimaryContainer = blendColors(Color(0xFF0F172A), accent, 0.55f),
                secondary = blendColors(accent, Color(0xFF0284C7), 0.35f),
                onSecondary = Color.White,
                secondaryContainer = blendColors(Color.White, accent, 0.10f),
                onSecondaryContainer = LightOnSurface,
                tertiary = WarningAmber,
                onTertiary = Color.White,
                background = LightBackground,
                onBackground = LightOnSurface,
                surface = LightSurface,
                onSurface = LightOnSurface,
                surfaceVariant = LightSurfaceVariant,
                onSurfaceVariant = LightOnSurfaceVariant,
                surfaceContainerLowest = Color.White,
                surfaceContainerLow = Color(0xFFF9FAFB),
                surfaceContainer = LightSurface,
                surfaceContainerHigh = LightSurfaceVariant,
                surfaceContainerHighest = LightSurfaceHigh,
                outline = LightOutline,
                outlineVariant = LightOutlineVariant,
                error = DangerRed,
                onError = Color.White,
                errorContainer = Color(0xFFFEE2E2),
                onErrorContainer = Color(0xFF991B1B)
            )
        }
    }

    val typography = remember(settings.fontSize) {
        buildScaledTypography(settings.fontSize.scale)
    }

    val strings = remember(settings.language) {
        stringsFor(settings.language)
    }

    CompositionLocalProvider(LocalStrings provides strings) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = AppShapes,
            content = content
        )
    }
}
