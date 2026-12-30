package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.example.R

val PlayfairDisplayFontFamily = FontFamily(
    Font(R.font.playfair_display, FontWeight.Normal),
    Font(R.font.playfair_display, FontWeight.SemiBold),
    Font(R.font.playfair_display, FontWeight.Bold)
)

val LoraFontFamily = FontFamily(
    Font(R.font.lora, FontWeight.Normal),
    Font(R.font.lora, FontWeight.Medium),
    Font(R.font.lora, FontWeight.SemiBold)
)

val PlusJakartaSansFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val JetBrainsMonoFontFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium)
)

val LocalUiTextScale = staticCompositionLocalOf { 1f }

fun computeUiTextScale(availableWidthDp: Float, availableHeightDp: Float): Float {
    val safeWidth = availableWidthDp.coerceAtLeast(240f)
    val safeHeight = availableHeightDp.coerceAtLeast(320f)
    val shortestEdgeDp = minOf(safeWidth, safeHeight)
    val effectiveDp = (shortestEdgeDp * 0.72f) + (safeWidth * 0.28f)
    return when {
        effectiveDp <= 320f -> 0.88f
        effectiveDp < 412f -> {
            val t = (effectiveDp - 320f) / (412f - 320f)
            0.88f + t * (1.00f - 0.88f)
        }
        effectiveDp < 600f -> {
            val t = (effectiveDp - 412f) / (600f - 412f)
            1.00f + t * (1.10f - 1.00f)
        }
        effectiveDp < 840f -> {
            val t = (effectiveDp - 600f) / (840f - 600f)
            1.10f + t * (1.18f - 1.10f)
        }
        else -> 1.18f
    }.coerceIn(0.86f, 1.20f)
}

@Composable
fun adaptiveSp(baseSp: Float): TextUnit = (baseSp * LocalUiTextScale.current).sp

fun createMarginaliaTypography(uiScale: Float = 1f): Typography {
    val displayScale = (uiScale * if (uiScale > 1f) 1.03f else 1f).coerceIn(0.86f, 1.24f)
    val bodyScale = uiScale.coerceIn(0.88f, 1.20f)
    val labelScale = uiScale.coerceIn(0.90f, 1.16f)

    return Typography(
        displaySmall = TextStyle(
            fontFamily = PlayfairDisplayFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (32f * displayScale).sp,
            lineHeight = (38f * displayScale).sp,
            letterSpacing = (-0.25f * displayScale).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = PlayfairDisplayFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (26f * displayScale).sp,
            lineHeight = (32f * displayScale).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = LoraFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (21f * displayScale).sp,
            lineHeight = (28f * displayScale).sp
        ),
        titleLarge = TextStyle(
            fontFamily = LoraFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (19f * bodyScale).sp,
            lineHeight = (25f * bodyScale).sp
        ),
        titleMedium = TextStyle(
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (16f * bodyScale).sp,
            lineHeight = (22f * bodyScale).sp
        ),
        titleSmall = TextStyle(
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (14f * bodyScale).sp,
            lineHeight = (20f * bodyScale).sp
        ),
        bodyLarge = TextStyle(
            fontFamily = LoraFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (16f * bodyScale).sp,
            lineHeight = (24f * bodyScale).sp
        ),
        bodyMedium = TextStyle(
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (14f * bodyScale).sp,
            lineHeight = (20f * bodyScale).sp
        ),
        bodySmall = TextStyle(
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (12f * labelScale).sp,
            lineHeight = (16f * labelScale).sp
        ),
        labelLarge = TextStyle(
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (14f * labelScale).sp,
            lineHeight = (20f * labelScale).sp
        ),
        labelMedium = TextStyle(
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (12f * labelScale).sp,
            lineHeight = (16f * labelScale).sp
        ),
        labelSmall = TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (11f * labelScale).sp,
            lineHeight = (14f * labelScale).sp
        )
    )
}

val MarginaliaTypography = createMarginaliaTypography(1f)
