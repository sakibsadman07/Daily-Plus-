package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ClockFont

val PlusJakartaFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.SemiBold),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

val SpaceGroteskFamily = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Medium),
    Font(R.font.space_grotesk, FontWeight.SemiBold),
    Font(R.font.space_grotesk, FontWeight.Bold)
)

val OutfitFamily = FontFamily(
    Font(R.font.outfit, FontWeight.Normal),
    Font(R.font.outfit, FontWeight.Medium),
    Font(R.font.outfit, FontWeight.SemiBold),
    Font(R.font.outfit, FontWeight.Bold)
)

fun clockFontFamilyFor(font: ClockFont): FontFamily = when (font) {
    ClockFont.JETBRAINS_MONO -> JetBrainsMonoFamily
    ClockFont.SPACE_GROTESK -> SpaceGroteskFamily
    ClockFont.OUTFIT -> OutfitFamily
    ClockFont.PLUS_JAKARTA -> PlusJakartaFamily
}

fun buildScaledTypography(scale: Float): Typography {
    fun s(v: Float) = (v * scale).sp
    return Typography(
        displayLarge = TextStyle(
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Bold,
            fontSize = s(48f),
            lineHeight = s(54f),
            letterSpacing = (-1.0).sp
        ),
        displayMedium = TextStyle(
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Bold,
            fontSize = s(36f),
            lineHeight = s(42f),
            letterSpacing = (-0.5).sp
        ),
        headlineLarge = TextStyle(
            fontFamily = PlusJakartaFamily,
            fontWeight = FontWeight.Bold,
            fontSize = s(26f),
            lineHeight = s(32f),
            letterSpacing = (-0.3).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = PlusJakartaFamily,
            fontWeight = FontWeight.Bold,
            fontSize = s(22f),
            lineHeight = s(28f),
            letterSpacing = (-0.2).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = PlusJakartaFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = s(18f),
            lineHeight = s(24f)
        ),
        titleLarge = TextStyle(
            fontFamily = PlusJakartaFamily,
            fontWeight = FontWeight.Bold,
            fontSize = s(19f),
            lineHeight = s(25f)
        ),
        titleMedium = TextStyle(
            fontFamily = PlusJakartaFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = s(15.5f),
            lineHeight = s(21f)
        ),
        titleSmall = TextStyle(
            fontFamily = PlusJakartaFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = s(13.5f),
            lineHeight = s(18f)
        ),
        bodyLarge = TextStyle(
            fontFamily = PlusJakartaFamily,
            fontWeight = FontWeight.Normal,
            fontSize = s(15f),
            lineHeight = s(22f)
        ),
        bodyMedium = TextStyle(
            fontFamily = PlusJakartaFamily,
            fontWeight = FontWeight.Normal,
            fontSize = s(13.5f),
            lineHeight = s(19f)
        ),
        bodySmall = TextStyle(
            fontFamily = PlusJakartaFamily,
            fontWeight = FontWeight.Normal,
            fontSize = s(12f),
            lineHeight = s(16f)
        ),
        labelLarge = TextStyle(
            fontFamily = PlusJakartaFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = s(13.5f),
            lineHeight = s(18f)
        ),
        labelMedium = TextStyle(
            fontFamily = PlusJakartaFamily,
            fontWeight = FontWeight.Medium,
            fontSize = s(11.5f),
            lineHeight = s(15f),
            letterSpacing = 0.2.sp
        ),
        labelSmall = TextStyle(
            fontFamily = PlusJakartaFamily,
            fontWeight = FontWeight.Medium,
            fontSize = s(10.5f),
            lineHeight = s(14f),
            letterSpacing = 0.4.sp
        )
    )
}
