package com.example.ui.components

import android.os.Build
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableChipColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun isGlassDarkTheme(): Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f

@Composable
fun glassFillBrush(
    topAlpha: Float = 0.78f,
    bottomAlpha: Float = 0.62f
): Brush {
    val isDark = isGlassDarkTheme()
    val scheme = MaterialTheme.colorScheme
    return if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                scheme.surfaceContainerHigh.copy(alpha = topAlpha),
                scheme.surface.copy(alpha = bottomAlpha)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                scheme.surfaceContainerHigh.copy(alpha = topAlpha),
                scheme.surfaceVariant.copy(alpha = (bottomAlpha + 0.06f).coerceAtMost(0.92f))
            )
        )
    }
}

@Composable
fun glassBorderBrush(): Brush {
    val isDark = isGlassDarkTheme()
    val scheme = MaterialTheme.colorScheme
    val highlight = if (isDark) {
        scheme.onSurface.copy(alpha = 0.28f)
    } else {
        scheme.surfaceContainerHigh.copy(alpha = 0.92f)
    }
    val edgeAccent = scheme.outline.copy(alpha = if (isDark) 0.44f else 0.56f)
    val bottomEdge = if (isDark) {
        scheme.primary.copy(alpha = 0.16f)
    } else {
        scheme.primary.copy(alpha = 0.18f)
    }
    return Brush.linearGradient(
        colors = listOf(highlight, edgeAccent, bottomEdge)
    )
}

/**
 * Applies a multi-stop translucent frosted glass fill, specular bevel border, and soft elevation
 * shadow to any panel, header, card, popup, or floating dock.
 */
fun Modifier.glassSurface(
    shape: Shape,
    elevation: Dp = 12.dp,
    topAlpha: Float = 0.78f,
    bottomAlpha: Float = 0.62f,
    borderWidth: Dp = 1.dp
): Modifier = composed {
    val isDark = isGlassDarkTheme()
    val scheme = MaterialTheme.colorScheme
    val ambient = if (isDark) Color.Black.copy(alpha = 0.58f) else scheme.onSurface.copy(alpha = 0.16f)
    this
        .shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = ambient,
            spotColor = ambient,
            clip = false
        )
        .clip(shape)
        .background(brush = glassFillBrush(topAlpha = topAlpha, bottomAlpha = bottomAlpha), shape = shape)
        .border(width = borderWidth, brush = glassBorderBrush(), shape = shape)
}

@Composable
fun glassSheetContainerColor(): Color {
    val scheme = MaterialTheme.colorScheme
    return scheme.surface.copy(alpha = if (isGlassDarkTheme()) 0.78f else 0.80f)
}

@Composable
fun glassDialogContainerColor(): Color {
    val scheme = MaterialTheme.colorScheme
    return scheme.surfaceContainerHigh.copy(alpha = if (isGlassDarkTheme()) 0.82f else 0.84f)
}

@Composable
fun glassScrimColor(): Color {
    val scheme = MaterialTheme.colorScheme
    return if (isGlassDarkTheme()) {
        Color.Black.copy(alpha = 0.44f)
    } else {
        scheme.onBackground.copy(alpha = 0.18f)
    }
}

@Composable
fun glassCardColor(alpha: Float = 0.50f): Color {
    val scheme = MaterialTheme.colorScheme
    return if (isGlassDarkTheme()) {
        scheme.surfaceContainerHigh.copy(alpha = alpha)
    } else {
        scheme.surfaceContainerHigh.copy(alpha = (alpha + 0.16f).coerceAtMost(0.84f))
    }
}

@Composable
fun glassFilterChipColors(): SelectableChipColors {
    val isDark = isGlassDarkTheme()
    val scheme = MaterialTheme.colorScheme
    return FilterChipDefaults.filterChipColors(
        containerColor = scheme.surfaceVariant.copy(alpha = if (isDark) 0.54f else 0.68f),
        labelColor = scheme.onSurface,
        iconColor = scheme.primary,
        selectedContainerColor = scheme.primary.copy(alpha = if (isDark) 0.90f else 0.88f),
        selectedLabelColor = scheme.onPrimary,
        selectedLeadingIconColor = scheme.onPrimary
    )
}

/**
 * Records the wrapped content into a reusable [GraphicsLayer] so sibling toolbars and floating
 * docks can display a live blurred frosted-glass slice of the exact book page beneath them.
 */
fun Modifier.recordBackdropLayer(layer: GraphicsLayer): Modifier =
    this.drawWithContent {
        if (size.width >= 1f && size.height >= 1f) {
            layer.record {
                this@drawWithContent.drawContent()
            }
            drawLayer(layer)
        } else {
            drawContent()
        }
    }

/**
 * A modern frosted-glass container that renders a live blurred backdrop slice on Android 12+
 * (API 31+) when [backdropLayer] is supplied, layered beneath a paper-tone adaptive translucent
 * gradient tint and specular bevel border.
 */
@Composable
fun BlurryGlassPanel(
    backdropLayer: GraphicsLayer?,
    shape: Shape,
    modifier: Modifier = Modifier,
    backdropOriginInRoot: Offset = Offset.Zero,
    blurRadius: Dp = 12.dp,
    elevation: Dp = 14.dp,
    topAlpha: Float = 0.66f,
    bottomAlpha: Float = 0.52f,
    borderWidth: Dp = 1.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = isGlassDarkTheme()
    val scheme = MaterialTheme.colorScheme
    val hasRealBlur = backdropLayer != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val effectiveBlur = blurRadius.coerceAtMost(12.dp)
    val ambient = if (isDark) Color.Black.copy(alpha = 0.58f) else scheme.onSurface.copy(alpha = 0.16f)
    // Store origin in a plain FloatArray so layout updates never trigger an extra recomposition pass.
    val panelOrigin = remember { floatArrayOf(0f, 0f) }

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                val p = coords.positionInRoot()
                panelOrigin[0] = p.x
                panelOrigin[1] = p.y
            }
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = ambient,
                spotColor = ambient,
                clip = false
            )
            .clip(shape)
    ) {
        if (hasRealBlur && backdropLayer != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .blur(effectiveBlur, BlurredEdgeTreatment.Rectangle)
                    .drawBehind {
                        if (backdropLayer.size.width > 0 && backdropLayer.size.height > 0) {
                            translate(
                                left = -(panelOrigin[0] - backdropOriginInRoot.x),
                                top = -(panelOrigin[1] - backdropOriginInRoot.y)
                            ) {
                                drawLayer(backdropLayer)
                            }
                        }
                    }
            )
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    brush = glassFillBrush(
                        topAlpha = if (hasRealBlur) topAlpha else (topAlpha + 0.14f).coerceAtMost(0.88f),
                        bottomAlpha = if (hasRealBlur) bottomAlpha else (bottomAlpha + 0.14f).coerceAtMost(0.76f)
                    ),
                    shape = shape
                )
                .border(width = borderWidth, brush = glassBorderBrush(), shape = shape)
        )
        content()
    }
}

/**
 * Smoothly blurs the underlying canvas (bookshelf or book page) whenever a modal sheet,
 * dictionary drawer, or dialog is open on Android 12+ (API 31+).
 */
fun Modifier.modalBlurBackdrop(
    isBlurred: Boolean,
    radius: Dp = 12.dp
): Modifier = composed {
    val cappedRadius = radius.coerceAtMost(12.dp)
    val animatedRadius by animateDpAsState(
        targetValue = if (isBlurred) cappedRadius else 0.dp,
        animationSpec = tween(durationMillis = 200),
        label = "modal_backdrop_blur"
    )
    if (animatedRadius > 0.5.dp && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        this.blur(animatedRadius, BlurredEdgeTreatment.Rectangle)
    } else {
        this
    }
}
