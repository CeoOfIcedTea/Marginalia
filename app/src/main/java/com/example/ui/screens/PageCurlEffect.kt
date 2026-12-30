package com.example.ui.screens

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.TargetedFlingBehavior
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.zIndex
import com.example.data.model.PageFlipStyle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

internal data class PageCurlGeometry(
    val thetaDeg: Float,
    val radius: Float,
    val uTangent: Float,
    val uPageMin: Float,
    val uPageMax: Float,
    val vExtent: Float
)

internal fun computeCurlTiltDegrees(pivotYFraction: Float): Float {
    val clampedY = pivotYFraction.coerceIn(0.15f, 0.85f)
    // Gentle organic tilt: dragging lower half lifts bottom-right corner first (+angle),
    // dragging upper half lifts top-right corner first (-angle).
    val centered = clampedY - 0.44f
    return (centered * 22f).coerceIn(-11f, 11f)
}

internal fun computePageCurlGeometry(
    width: Float,
    height: Float,
    progress: Float,
    thetaDeg: Float
): PageCurlGeometry {
    val p = progress.coerceIn(0f, 1f)
    val thetaRad = (thetaDeg * (PI / 180.0)).toFloat()
    val cosT = cos(thetaRad)
    val sinT = sin(thetaRad)
    val halfH = height * 0.5f

    val u00 = -halfH * sinT
    val u10 = width * cosT - halfH * sinT
    val u01 = halfH * sinT
    val u11 = width * cosT + halfH * sinT
    val uPageMin = minOf(u00, u10, u01, u11)
    val uPageMax = maxOf(u00, u10, u01, u11)

    val vExtent = width * abs(sinT) + height * abs(cosT) + 96f

    val baseRadius = (min(width, height) * 0.135f).coerceIn(36f, 150f)
    val archFactor = sin(PI * p).toFloat().coerceAtLeast(0f)
    val radius = baseRadius * (0.40f + 0.60f * archFactor)

    val shadowTailMargin = baseRadius * 0.65f + 24f
    val uStart = uPageMax
    val uEnd = uPageMin - baseRadius - shadowTailMargin
    val uTangent = uStart + (uEnd - uStart) * p

    return PageCurlGeometry(
        thetaDeg = thetaDeg,
        radius = radius,
        uTangent = uTangent,
        uPageMin = uPageMin,
        uPageMax = uPageMax,
        vExtent = vExtent
    )
}

internal fun curlCylinderScreenU(uTangent: Float, radius: Float, phi: Float): Float {
    return uTangent + radius * sin(phi)
}

internal fun curlTailScreenU(uTangent: Float, radius: Float, s: Float): Float {
    val piR = PI.toFloat() * radius
    return 2f * uTangent + piR - s
}

internal fun Modifier.trackCurlTouchPivotY(
    enabled: Boolean,
    onPivotYChanged: (Float) -> Unit
): Modifier = if (!enabled) {
    this
} else {
    this.pointerInput(enabled) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val firstDown = event.changes.firstOrNull { it.pressed && !it.previousPressed }
                if (firstDown != null && size.height > 0) {
                    val frac = (firstDown.position.y / size.height.toFloat()).coerceIn(0.15f, 0.85f)
                    onPivotYChanged(frac)
                }
            }
        }
    }
}

@Composable
internal fun rememberReaderFlingBehavior(
    pagerState: PagerState,
    style: PageFlipStyle
): TargetedFlingBehavior {
    return if (style == PageFlipStyle.PAGE_CURL_3D) {
        PagerDefaults.flingBehavior(
            state = pagerState,
            snapAnimationSpec = spring(
                dampingRatio = 0.92f,
                stiffness = 260f
            )
        )
    } else {
        PagerDefaults.flingBehavior(state = pagerState)
    }
}

private val CurlTurnEasing = CubicBezierEasing(0.22f, 0.61f, 0.36f, 1.0f)

internal suspend fun animateReaderPageTurn(
    pagerState: PagerState,
    targetSpread: Int,
    enabled: Boolean,
    style: PageFlipStyle
) {
    val safeTarget = targetSpread.coerceIn(0, (pagerState.pageCount - 1).coerceAtLeast(0))
    when {
        !enabled || style == PageFlipStyle.INSTANT -> pagerState.scrollToPage(safeTarget)
        style == PageFlipStyle.PAGE_CURL_3D -> pagerState.animateScrollToPage(
            page = safeTarget,
            animationSpec = tween(durationMillis = 480, easing = CurlTurnEasing)
        )
        else -> pagerState.animateScrollToPage(safeTarget)
    }
}

@Composable
internal fun Modifier.pageCurl3DEffect(
    pagerState: PagerState,
    pageIndex: Int,
    enabled: Boolean,
    paperBg: Color,
    curlPivotYFraction: Float
): Modifier {
    if (!enabled) return this
    val pageLayer = rememberGraphicsLayer()
    val pageOffsetRaw = (pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction
    val clamped = pageOffsetRaw.coerceIn(-1f, 1f)
    val hasNextPage = pageIndex < pagerState.pageCount - 1
    val hasPrevPage = pageIndex > 0

    // Keep stationary pages untouched when resting flat so text selection & vector crispness are 100% native.
    val isTopCurling = hasNextPage && clamped > 0.002f
    val isBottomRevealing = hasPrevPage && clamped < -0.002f

    if (!isTopCurling && !isBottomRevealing) {
        return this
    }

    val z = if (isTopCurling) 2f else 1f
    val thetaDeg = computeCurlTiltDegrees(curlPivotYFraction)

    return this
        .zIndex(z)
        .graphicsLayer {
            // Pin both pages in place horizontally so the top sheet peels cleanly off the bottom sheet.
            translationX = size.width * clamped
            if (isBottomRevealing) {
                val revealProgress = (1f - abs(clamped)).coerceIn(0f, 1f)
                val depthScale = 0.988f + 0.012f * revealProgress
                scaleX = depthScale
                scaleY = depthScale
            }
        }
        .drawWithContent {
            if (isBottomRevealing) {
                drawContent()
                val remainingCover = abs(clamped).coerceIn(0f, 1f)
                if (remainingCover > 0.01f) {
                    drawRect(color = Color.Black.copy(alpha = 0.08f * remainingCover))
                }
                return@drawWithContent
            }

            // Record live page vector/bitmap content into GPU RenderNode GraphicsLayer once per frame
            pageLayer.record {
                this@drawWithContent.drawContent()
            }

            drawRealistic3DPageCurl(
                pageLayer = pageLayer,
                width = size.width,
                height = size.height,
                progress = clamped.coerceIn(0f, 1f),
                thetaDeg = thetaDeg,
                paperBg = paperBg
            )
        }
}

private fun DrawScope.drawRealistic3DPageCurl(
    pageLayer: GraphicsLayer,
    width: Float,
    height: Float,
    progress: Float,
    thetaDeg: Float,
    paperBg: Color
) {
    if (width <= 1f || height <= 1f) return

    val geom = computePageCurlGeometry(
        width = width,
        height = height,
        progress = progress,
        thetaDeg = thetaDeg
    )
    val radius = geom.radius
    val uTangent = geom.uTangent
    val uPageMin = geom.uPageMin
    val uPageMax = geom.uPageMax
    val centerY = height * 0.5f
    val vTop = centerY - geom.vExtent
    val vBottom = centerY + geom.vExtent

    val isLightPaper = paperBg.luminance() >= 0.4f
    val paperBackColor = if (isLightPaper) {
        lerp(paperBg, Color(0xFFE7DFD1), 0.28f)
    } else {
        lerp(paperBg, Color(0xFF2E323B), 0.48f)
    }
    val edgeFade = (sin(PI * progress).toFloat().coerceAtLeast(0f) * 1.4f).coerceIn(0.25f, 1f)
    val piF = PI.toFloat()
    val halfPiF = (PI * 0.5).toFloat()

    // Rotate canvas into the fold-aligned (u, v) frame around (0, centerY)
    withTransform({
        rotate(degrees = geom.thetaDeg, pivot = Offset(0f, centerY))
    }) {
        // 1. Cast shadow falling onto the revealed next page underneath (to the right of the curl ridge)
        val ridgeU = uTangent + radius
        val castShadowWidth = (radius * 2.2f).coerceAtLeast(48f)
        val shadowAlpha = (0.36f * edgeFade).coerceIn(0f, 0.36f)
        val shadowStart = ridgeU - radius * 0.2f
        val shadowEnd = ridgeU + castShadowWidth
        if (shadowEnd > uPageMin && shadowStart < uPageMax + castShadowWidth) {
            clipRect(
                left = max(shadowStart, uPageMin - castShadowWidth),
                top = vTop,
                right = min(shadowEnd, uPageMax + castShadowWidth),
                bottom = vBottom
            ) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        0.0f to Color.Black.copy(alpha = shadowAlpha),
                        0.28f to Color.Black.copy(alpha = shadowAlpha * 0.55f),
                        0.68f to Color.Black.copy(alpha = shadowAlpha * 0.16f),
                        1.0f to Color.Transparent,
                        startX = shadowStart,
                        endX = shadowEnd
                    ),
                    topLeft = Offset(shadowStart, vTop),
                    size = Size(castShadowWidth + radius * 0.2f, vBottom - vTop)
                )
            }
        }

        // 2. Region 1: Flat uncurled page section (u <= uTangent)
        if (uTangent > uPageMin) {
            val flatRight = min(uTangent + 0.75f, uPageMax + 2f)
            clipRect(
                left = uPageMin - 4f,
                top = vTop,
                right = flatRight,
                bottom = vBottom
            ) {
                withTransform({
                    rotate(degrees = -geom.thetaDeg, pivot = Offset(0f, centerY))
                }) {
                    drawRect(color = paperBg, topLeft = Offset.Zero, size = Size(width, height))
                    drawLayer(pageLayer)
                }
            }
        }

        // 3. Soft drop shadows cast underneath the turned-over back flap onto the flat sheet / revealed page
        val tailStartS = uTangent + piF * radius
        val leftMostTailU = if (tailStartS < uPageMax) {
            curlTailScreenU(uTangent, radius, uPageMax)
        } else {
            uTangent
        }
        val creaseShadowWidth = (radius * 0.85f).coerceAtLeast(20f)
        val creaseLeft = uTangent - creaseShadowWidth
        clipRect(
            left = max(creaseLeft, uPageMin - creaseShadowWidth),
            top = vTop,
            right = uTangent + 2f,
            bottom = vBottom
        ) {
            drawRect(
                brush = Brush.horizontalGradient(
                    0.0f to Color.Transparent,
                    0.65f to Color.Black.copy(alpha = 0.10f * edgeFade),
                    1.0f to Color.Black.copy(alpha = 0.26f * edgeFade),
                    startX = creaseLeft,
                    endX = uTangent
                ),
                topLeft = Offset(creaseLeft, vTop),
                size = Size(creaseShadowWidth + 2f, vBottom - vTop)
            )
        }
        if (tailStartS < uPageMax) {
            val outerEdgeShadowW = (radius * 0.55f).coerceAtLeast(16f)
            val shadowLeft = leftMostTailU - outerEdgeShadowW
            if (leftMostTailU > uPageMin - outerEdgeShadowW) {
                clipRect(
                    left = max(shadowLeft, uPageMin - outerEdgeShadowW),
                    top = vTop,
                    right = leftMostTailU + 4f,
                    bottom = vBottom
                ) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            0.0f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.22f * edgeFade),
                            startX = shadowLeft,
                            endX = leftMostTailU
                        ),
                        topLeft = Offset(shadowLeft, vTop),
                        size = Size(outerEdgeShadowW + 4f, vBottom - vTop)
                    )
                }
            }
        }

        // 4. Region 2: Front half of the 3D cylinder (phi: 0 -> pi/2), curving upward toward the viewer
        val frontSteps = 14
        for (i in 0 until frontSteps) {
            val phi0 = (i.toFloat() / frontSteps) * halfPiF
            val phi1 = ((i + 1).toFloat() / frontSteps) * halfPiF
            val phiMid = (phi0 + phi1) * 0.5f

            val s0 = uTangent + radius * phi0
            val s1 = uTangent + radius * phi1
            if (s1 <= uPageMin || s0 >= uPageMax) continue

            val x0 = curlCylinderScreenU(uTangent, radius, phi0)
            val x1 = curlCylinderScreenU(uTangent, radius, phi1)
            val stripW = x1 - x0
            if (stripW <= 0.05f) continue

            val scaleXStrip = (stripW / (s1 - s0)).coerceAtLeast(0.01f)
            val perspLift = 1f - cos(phiMid)
            val scaleYStrip = 1f + 0.028f * perspLift

            clipRect(
                left = x0 - 0.65f,
                top = vTop,
                right = x1 + 0.65f,
                bottom = vBottom
            ) {
                withTransform({
                    translate(left = x0, top = 0f)
                    scale(scaleX = scaleXStrip, scaleY = scaleYStrip, pivot = Offset(0f, centerY))
                    translate(left = -s0, top = 0f)
                    rotate(degrees = -geom.thetaDeg, pivot = Offset(0f, centerY))
                }) {
                    drawRect(color = paperBg, topLeft = Offset.Zero, size = Size(width, height))
                    drawLayer(pageLayer)

                    // Subtle curved specular sheen near 25 deg and darkening approaching the 90 deg lip
                    val sheen = sin(phiMid * 2f).coerceAtLeast(0f) * if (isLightPaper) 0.08f else 0.06f
                    val lipShade = (1f - cos(phiMid)).let { it * it } * 0.24f
                    if (sheen > 0.005f) {
                        drawRect(
                            color = Color.White.copy(alpha = sheen * edgeFade),
                            topLeft = Offset.Zero,
                            size = Size(width, height)
                        )
                    }
                    if (lipShade > 0.005f) {
                        drawRect(
                            color = Color.Black.copy(alpha = lipShade * edgeFade),
                            topLeft = Offset.Zero,
                            size = Size(width, height)
                        )
                    }
                }
            }
        }

        // 5. Region 3: Back half of the 3D cylinder (phi: pi/2 -> pi), showing curved paper back & highlight
        val backSteps = 12
        for (i in 0 until backSteps) {
            val phi0 = halfPiF + (i.toFloat() / backSteps) * halfPiF
            val phi1 = halfPiF + ((i + 1).toFloat() / backSteps) * halfPiF
            val phiMid = (phi0 + phi1) * 0.5f

            val s0 = uTangent + radius * phi0
            val s1 = uTangent + radius * phi1
            if (s1 <= uPageMin || s0 >= uPageMax) continue

            val x0 = curlCylinderScreenU(uTangent, radius, phi0)
            val x1 = curlCylinderScreenU(uTangent, radius, phi1) // Note: x1 < x0
            val stripW = x0 - x1
            if (stripW <= 0.05f) continue

            val scaleXStrip = (x1 - x0) / (s1 - s0) // Negative: mirrors page onto the back of the sheet
            val perspLift = 1f - cos(phiMid) // 1f -> 2f across the back arch
            val scaleYStrip = 1f + 0.028f * perspLift

            clipRect(
                left = x1 - 0.65f,
                top = vTop,
                right = x0 + 0.65f,
                bottom = vBottom
            ) {
                withTransform({
                    translate(left = x0, top = 0f)
                    scale(scaleX = scaleXStrip, scaleY = scaleYStrip, pivot = Offset(0f, centerY))
                    translate(left = -s0, top = 0f)
                    rotate(degrees = -geom.thetaDeg, pivot = Offset(0f, centerY))
                }) {
                    drawRect(color = paperBg, topLeft = Offset.Zero, size = Size(width, height))
                    drawLayer(pageLayer)
                    // Translucent paper backing over mirrored page content (~14% bleed-through)
                    drawRect(
                        color = paperBackColor.copy(alpha = 0.86f),
                        topLeft = Offset.Zero,
                        size = Size(width, height)
                    )

                    // Cylindrical 3D shading: shadow at lip -> bright specular crest -> shadow in crease
                    val normPhi = ((phiMid - halfPiF) / halfPiF).coerceIn(0f, 1f)
                    val crestHighlight = sin(normPhi * piF).let { it * it }
                    val highlightAlpha = crestHighlight * (if (isLightPaper) 0.42f else 0.17f) * edgeFade
                    val creaseDark = ((1f - sin(normPhi * piF)) * 0.22f * edgeFade).coerceIn(0f, 0.24f)
                    if (highlightAlpha > 0.005f) {
                        drawRect(
                            color = Color.White.copy(alpha = highlightAlpha),
                            topLeft = Offset.Zero,
                            size = Size(width, height)
                        )
                    }
                    if (creaseDark > 0.005f) {
                        drawRect(
                            color = Color.Black.copy(alpha = creaseDark),
                            topLeft = Offset.Zero,
                            size = Size(width, height)
                        )
                    }
                }
            }
        }

        // 6. Region 4: Turned-over flat back flap (s >= uTangent + pi * R), gliding left above the page
        if (tailStartS < uPageMax) {
            val s0 = max(tailStartS, uPageMin)
            val s1 = uPageMax
            if (s1 > s0) {
                val x0 = curlTailScreenU(uTangent, radius, s0)
                val x1 = curlTailScreenU(uTangent, radius, s1) // x1 < x0
                val scaleYTail = 1f + 0.056f
                clipRect(
                    left = x1 - 0.65f,
                    top = vTop,
                    right = x0 + 0.65f,
                    bottom = vBottom
                ) {
                    withTransform({
                        translate(left = x0, top = 0f)
                        scale(scaleX = -1f, scaleY = scaleYTail, pivot = Offset(0f, centerY))
                        translate(left = -s0, top = 0f)
                        rotate(degrees = -geom.thetaDeg, pivot = Offset(0f, centerY))
                    }) {
                        drawRect(color = paperBg, topLeft = Offset.Zero, size = Size(width, height))
                        drawLayer(pageLayer)
                        drawRect(
                            color = paperBackColor.copy(alpha = 0.87f),
                            topLeft = Offset.Zero,
                            size = Size(width, height)
                        )
                        // Subtle directional sheen fading left from the cylinder crest
                        drawRect(
                            brush = Brush.horizontalGradient(
                                0.0f to Color.Black.copy(alpha = 0.04f * edgeFade),
                                1.0f to Color.Black.copy(alpha = 0.14f * edgeFade)
                            ),
                            topLeft = Offset.Zero,
                            size = Size(width, height)
                        )
                    }
                }
            }
        }
    }
}
