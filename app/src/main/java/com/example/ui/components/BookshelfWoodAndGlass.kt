package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

@Composable
fun ReadingRoomBackdrop(
    modifier: Modifier = Modifier
) {
    val bg = MaterialTheme.colorScheme.background
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    val baseBrush = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF0E0E11),
                Color(0xFF141418),
                Color(0xFF0B0B0D)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFEDF2F7),
                Color(0xFFF6F8FA),
                Color(0xFFE7EEF4)
            )
        )
    }

    val topGlow = if (isDark) Color(0x28FFFFFF) else Color(0x66B8CCE0)
    val midGlow = if (isDark) Color(0x1EE5E5EA) else Color(0x52D8C7B4)
    val bottomGlow = if (isDark) Color(0x18FFFFFF) else Color(0x55B9D1C7)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bg)
            .background(baseBrush)
    ) {
        // Multi-stop radial gradients create the same soft bokeh glow as a heavy Gaussian blur
        // without stalling RenderThread during the initial SurfaceSyncGroup frame transaction.
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = (-120).dp, y = (-100).dp)
                .size(420.dp)
                .background(
                    brush = Brush.radialGradient(
                        0f to topGlow,
                        0.38f to topGlow.copy(alpha = topGlow.alpha * 0.55f),
                        0.72f to topGlow.copy(alpha = topGlow.alpha * 0.16f),
                        1f to Color.Transparent
                    ),
                    shape = CircleShape
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = 130.dp, y = (-30).dp)
                .size(390.dp)
                .background(
                    brush = Brush.radialGradient(
                        0f to midGlow,
                        0.38f to midGlow.copy(alpha = midGlow.alpha * 0.55f),
                        0.72f to midGlow.copy(alpha = midGlow.alpha * 0.16f),
                        1f to Color.Transparent
                    ),
                    shape = CircleShape
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-95).dp, y = 115.dp)
                .size(440.dp)
                .background(
                    brush = Brush.radialGradient(
                        0f to bottomGlow,
                        0.38f to bottomGlow.copy(alpha = bottomGlow.alpha * 0.55f),
                        0.72f to bottomGlow.copy(alpha = bottomGlow.alpha * 0.16f),
                        1f to Color.Transparent
                    ),
                    shape = CircleShape
                )
        )
    }
}

@Composable
fun GlassBookshelfPlank(
    isDarkMode: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(20.dp)
    ) {
        val w = size.width
        val plankHeight = 12.dp.toPx()

        // Cast shadow underneath frosted shelf
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    if (isDarkMode) Color(0x52000000) else Color(0x221B2A3A),
                    Color.Transparent
                )
            ),
            topLeft = Offset(4.dp.toPx(), plankHeight),
            size = Size(w - 8.dp.toPx(), 6.dp.toPx()),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )

        // Multi-stop translucent frosted glass plank
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = if (isDarkMode) {
                    listOf(Color(0x3DFFFFFF), Color(0x1EFFFFFF))
                } else {
                    listOf(Color(0xD8FFFFFF), Color(0x9AE4ECF4))
                }
            ),
            topLeft = Offset(0f, 0f),
            size = Size(w, plankHeight),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        // Specular top bevel highlight
        drawLine(
            color = if (isDarkMode) Color(0x88FFFFFF) else Color(0xF5FFFFFF),
            start = Offset(2.dp.toPx(), 1.2.dp.toPx()),
            end = Offset(w - 2.dp.toPx(), 1.2.dp.toPx()),
            strokeWidth = 2.0f
        )
        // Crisp glass refraction bottom rim
        drawLine(
            color = if (isDarkMode) Color(0x3DFFFFFF) else Color(0x99B6C5D4),
            start = Offset(2.dp.toPx(), plankHeight - 1f),
            end = Offset(w - 2.dp.toPx(), plankHeight - 1f),
            strokeWidth = 1.4f
        )
    }
}
