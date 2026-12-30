package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import com.example.data.model.ReaderPaperTheme

private val LightGlassColorScheme = lightColorScheme(
    primary = GlassLightPrimary,
    onPrimary = GlassLightOnPrimary,
    primaryContainer = Color(0xFFDCE6F0),
    onPrimaryContainer = GlassLightInk,
    secondary = GlassLightSecondary,
    onSecondary = Color.White,
    secondaryContainer = GlassLightSurfaceVariant,
    onSecondaryContainer = GlassLightInk,
    tertiary = GlassLightTertiary,
    onTertiary = Color.White,
    background = GlassLightBackground,
    onBackground = GlassLightInk,
    surface = GlassLightSurface,
    onSurface = GlassLightInk,
    surfaceVariant = GlassLightSurfaceVariant,
    onSurfaceVariant = GlassLightMuted,
    surfaceContainerLow = Color(0xFFF3F6F9),
    surfaceContainer = Color(0xFFF8FAFC),
    surfaceContainerHigh = GlassLightElevated,
    outline = GlassLightOutline,
    outlineVariant = Color(0xFFE3E8EE)
)

private val DarkGlassColorScheme = darkColorScheme(
    primary = GlassDarkPrimary,
    onPrimary = GlassDarkOnPrimary,
    primaryContainer = Color(0xFF2C2C32),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = GlassDarkSecondary,
    onSecondary = Color(0xFF111113),
    secondaryContainer = Color(0xFF323238),
    onSecondaryContainer = Color(0xFFFFFFFF),
    tertiary = GlassDarkTertiary,
    onTertiary = Color(0xFF111113),
    background = GlassDarkBackground,
    onBackground = GlassDarkInk,
    surface = GlassDarkSurface,
    onSurface = GlassDarkInk,
    surfaceVariant = GlassDarkSurfaceVariant,
    onSurfaceVariant = GlassDarkMuted,
    surfaceContainerLow = Color(0xFF1D1D21),
    surfaceContainer = Color(0xFF222227),
    surfaceContainerHigh = GlassDarkElevated,
    surfaceTint = Color(0xFFFFFFFF),
    outline = GlassDarkOutline,
    outlineVariant = Color(0xFF2B2B30)
)

private val ReaderParchmentColorScheme = lightColorScheme(
    primary = Color(0xFF5D4026),
    onPrimary = Color(0xFFFFFBF5),
    primaryContainer = Color(0xFFEAD9C0),
    onPrimaryContainer = Color(0xFF2B2219),
    secondary = Color(0xFF6B5B47),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEAE0D0),
    onSecondaryContainer = Color(0xFF2B2219),
    tertiary = Color(0xFF7D5836),
    onTertiary = Color.White,
    background = Color(0xFFF7F2E7),
    onBackground = Color(0xFF261D14),
    surface = Color(0xFFFAF6EE),
    onSurface = Color(0xFF261D14),
    surfaceVariant = Color(0xFFEDE4D4),
    onSurfaceVariant = Color(0xFF665645),
    surfaceContainerLow = Color(0xFFF5EFE3),
    surfaceContainer = Color(0xFFF9F4EA),
    surfaceContainerHigh = Color(0xFFFDFBF6),
    outline = Color(0xFFD6C8B4),
    outlineVariant = Color(0xFFE6DCCB)
)

private val ReaderSepiaColorScheme = lightColorScheme(
    primary = Color(0xFF6C3E18),
    onPrimary = Color(0xFFFFF8EE),
    primaryContainer = Color(0xFFE2C6A0),
    onPrimaryContainer = Color(0xFF2D1D0E),
    secondary = Color(0xFF6B5138),
    onSecondary = Color(0xFFFFF8EE),
    secondaryContainer = Color(0xFFE1CBA9),
    onSecondaryContainer = Color(0xFF2D1D0E),
    tertiary = Color(0xFF7C4D27),
    onTertiary = Color(0xFFFFF8EE),
    background = Color(0xFFEEDDC2),
    onBackground = Color(0xFF2D1D0E),
    surface = Color(0xFFF3E6CE),
    onSurface = Color(0xFF2D1D0E),
    surfaceVariant = Color(0xFFE3CEAC),
    onSurfaceVariant = Color(0xFF664F38),
    surfaceContainerLow = Color(0xFFEDE0C7),
    surfaceContainer = Color(0xFFF2E5CC),
    surfaceContainerHigh = Color(0xFFF8EEDC),
    outline = Color(0xFFCBB18B),
    outlineVariant = Color(0xFFDFCAA8)
)

private val ReaderCharcoalNightColorScheme = darkColorScheme(
    primary = Color(0xFFE8EEF5),
    onPrimary = Color(0xFF12151A),
    primaryContainer = Color(0xFF313845),
    onPrimaryContainer = Color(0xFFF4F7FA),
    secondary = Color(0xFFC6D0DC),
    onSecondary = Color(0xFF12151A),
    secondaryContainer = Color(0xFF2B313C),
    onSecondaryContainer = Color(0xFFEFF2F6),
    tertiary = Color(0xFFD3DCE8),
    onTertiary = Color(0xFF12151A),
    background = Color(0xFF16181C),
    onBackground = Color(0xFFEFF2F6),
    surface = Color(0xFF1B1E24),
    onSurface = Color(0xFFEFF2F6),
    surfaceVariant = Color(0xFF2A2F38),
    onSurfaceVariant = Color(0xFFA2ACB8),
    surfaceContainerLow = Color(0xFF1E2128),
    surfaceContainer = Color(0xFF22262E),
    surfaceContainerHigh = Color(0xFF272C35),
    surfaceTint = Color.Transparent,
    outline = Color(0xFF3B414D),
    outlineVariant = Color(0xFF2E333D)
)

private val ReaderAmoledColorScheme = darkColorScheme(
    primary = Color(0xFFF2F2F5),
    onPrimary = Color(0xFF09090B),
    primaryContainer = Color(0xFF26262C),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFFD0D0D6),
    onSecondary = Color(0xFF09090B),
    secondaryContainer = Color(0xFF1F1F24),
    onSecondaryContainer = Color(0xFFF2F2F5),
    tertiary = Color(0xFFE0E0E6),
    onTertiary = Color(0xFF09090B),
    background = Color(0xFF000000),
    onBackground = Color(0xFFECECEF),
    surface = Color(0xFF09090B),
    onSurface = Color(0xFFECECEF),
    surfaceVariant = Color(0xFF1C1C20),
    onSurfaceVariant = Color(0xFF9A9AA3),
    surfaceContainerLow = Color(0xFF0E0E11),
    surfaceContainer = Color(0xFF121216),
    surfaceContainerHigh = Color(0xFF18181D),
    surfaceTint = Color.Transparent,
    outline = Color(0xFF2E2E35),
    outlineVariant = Color(0xFF212127)
)

private val ReaderEInkLightColorScheme = lightColorScheme(
    primary = Color(0xFF1C1C1C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDADADA),
    onPrimaryContainer = Color(0xFF141414),
    secondary = Color(0xFF4A4A4A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE2E2E2),
    onSecondaryContainer = Color(0xFF141414),
    tertiary = Color(0xFF3A3A3A),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFEFEFEF),
    onBackground = Color(0xFF141414),
    surface = Color(0xFFF6F6F6),
    onSurface = Color(0xFF141414),
    surfaceVariant = Color(0xFFE2E2E2),
    onSurfaceVariant = Color(0xFF5A5A5A),
    surfaceContainerLow = Color(0xFFEFEFEF),
    surfaceContainer = Color(0xFFF5F5F5),
    surfaceContainerHigh = Color(0xFFFCFCFC),
    outline = Color(0xFFBDBDBD),
    outlineVariant = Color(0xFFD8D8D8)
)

private val ReaderEInkDarkColorScheme = darkColorScheme(
    primary = Color(0xFFF0F0F0),
    onPrimary = Color(0xFF121212),
    primaryContainer = Color(0xFF333333),
    onPrimaryContainer = Color(0xFFF5F5F5),
    secondary = Color(0xFFD2D2D2),
    onSecondary = Color(0xFF121212),
    secondaryContainer = Color(0xFF2B2B2B),
    onSecondaryContainer = Color(0xFFECECEC),
    tertiary = Color(0xFFDFDFDF),
    onTertiary = Color(0xFF121212),
    background = Color(0xFF121212),
    onBackground = Color(0xFFECECEC),
    surface = Color(0xFF181818),
    onSurface = Color(0xFFECECEC),
    surfaceVariant = Color(0xFF2C2C2C),
    onSurfaceVariant = Color(0xFFA6A6A6),
    surfaceContainerLow = Color(0xFF1C1C1C),
    surfaceContainer = Color(0xFF212121),
    surfaceContainerHigh = Color(0xFF262626),
    surfaceTint = Color.Transparent,
    outline = Color(0xFF444444),
    outlineVariant = Color(0xFF303030)
)

fun readerColorScheme(
    paperTheme: ReaderPaperTheme,
    eInkGrayscale: Boolean
): ColorScheme {
    val isDarkPaper = paperTheme == ReaderPaperTheme.CHARCOAL_NIGHT ||
        paperTheme == ReaderPaperTheme.AMOLED_BLACK
    if (eInkGrayscale) {
        return if (isDarkPaper) ReaderEInkDarkColorScheme else ReaderEInkLightColorScheme
    }
    return when (paperTheme) {
        ReaderPaperTheme.CRISP_DAY -> LightGlassColorScheme
        ReaderPaperTheme.CREAM_PARCHMENT -> ReaderParchmentColorScheme
        ReaderPaperTheme.WARM_SEPIA -> ReaderSepiaColorScheme
        ReaderPaperTheme.CHARCOAL_NIGHT -> ReaderCharcoalNightColorScheme
        ReaderPaperTheme.AMOLED_BLACK -> ReaderAmoledColorScheme
    }
}

fun mainMenuColorScheme(isDarkMode: Boolean): ColorScheme {
    return if (isDarkMode) DarkGlassColorScheme else LightGlassColorScheme
}

@Composable
fun MarginaliaTheme(
    isDarkMode: Boolean = false,
    availableWidthDp: Float? = null,
    availableHeightDp: Float? = null,
    content: @Composable () -> Unit
) {
    val configuration = LocalConfiguration.current
    val widthDp = availableWidthDp ?: configuration.screenWidthDp.toFloat()
    val heightDp = availableHeightDp ?: configuration.screenHeightDp.toFloat()
    val uiTextScale = remember(widthDp, heightDp) {
        computeUiTextScale(widthDp, heightDp)
    }
    val adaptiveTypography = remember(uiTextScale) {
        createMarginaliaTypography(uiTextScale)
    }
    val colorScheme = mainMenuColorScheme(isDarkMode)

    CompositionLocalProvider(LocalUiTextScale provides uiTextScale) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = adaptiveTypography
        ) {
            CompositionLocalProvider(
                LocalContentColor provides colorScheme.onSurface,
                content = content
            )
        }
    }
}
