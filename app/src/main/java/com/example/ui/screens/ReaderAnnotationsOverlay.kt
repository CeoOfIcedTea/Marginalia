package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixOff
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AnnotationPalettes
import com.example.data.model.DrawingStroke
import com.example.data.model.MarkupTool
import com.example.data.model.NoteTextHighlightSpan
import com.example.data.model.StickyNote
import com.example.data.model.StrokePoint
import com.example.ui.components.BlurryGlassPanel
import com.example.ui.components.glassCardColor
import com.example.ui.components.glassSurface
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LoraFontFamily
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

private enum class StickyColorTarget { NOTE, TEXT, PEN, HIGHLIGHTER }
private enum class StickyNoteGestureTool { TEXT, PEN, HIGHLIGHTER, ERASER }

internal fun adjustNoteHighlightSpansForTextEdit(
    oldText: String,
    newText: String,
    spans: List<NoteTextHighlightSpan>
): List<NoteTextHighlightSpan> {
    if (spans.isEmpty() || oldText == newText) return spans
    var prefix = 0
    val minLen = minOf(oldText.length, newText.length)
    while (prefix < minLen && oldText[prefix] == newText[prefix]) {
        prefix++
    }
    var suffix = 0
    while (
        suffix < (minLen - prefix) &&
        oldText[oldText.length - 1 - suffix] == newText[newText.length - 1 - suffix]
    ) {
        suffix++
    }
    val oldChangeEnd = oldText.length - suffix
    val newChangeEnd = newText.length - suffix
    val delta = newText.length - oldText.length

    return spans.mapNotNull { span ->
        val s = span.start.coerceIn(0, oldText.length)
        val e = span.end.coerceIn(0, oldText.length)
        if (e <= s) return@mapNotNull null
        val (ns, ne) = when {
            e <= prefix -> s to e
            s >= oldChangeEnd -> (s + delta) to (e + delta)
            else -> {
                val mappedStart = if (s < prefix) s else newChangeEnd
                val mappedEnd = if (e > oldChangeEnd) e + delta else prefix
                mappedStart to mappedEnd
            }
        }
        val clampedStart = ns.coerceIn(0, newText.length)
        val clampedEnd = ne.coerceIn(0, newText.length)
        if (clampedEnd > clampedStart) span.copy(start = clampedStart, end = clampedEnd) else null
    }
}

internal fun applyOrToggleNoteTextHighlight(
    spans: List<NoteTextHighlightSpan>,
    start: Int,
    end: Int,
    colorArgb: Long,
    opacity: Float = 0.46f,
    clearOnly: Boolean = false
): List<NoteTextHighlightSpan> {
    val lo = minOf(start, end).coerceAtLeast(0)
    val hi = maxOf(start, end).coerceAtLeast(0)
    if (lo >= hi) return spans
    val safeOpacity = opacity.coerceIn(0.05f, 1f)

    val alreadySameColorCovered = !clearOnly && spans.any {
        it.colorArgb == colorArgb &&
            abs(it.opacity - safeOpacity) < 0.02f &&
            it.start <= lo &&
            it.end >= hi
    }
    val carved = buildList {
        for (span in spans) {
            if (span.end <= lo || span.start >= hi) {
                add(span)
            } else {
                if (span.start < lo) add(span.copy(end = lo))
                if (span.end > hi) add(span.copy(start = hi))
            }
        }
        if (!clearOnly && !alreadySameColorCovered) {
            add(NoteTextHighlightSpan(start = lo, end = hi, colorArgb = colorArgb, opacity = safeOpacity))
        }
    }.sortedBy { it.start }

    val merged = mutableListOf<NoteTextHighlightSpan>()
    for (span in carved) {
        if (span.end <= span.start) continue
        val prev = merged.lastOrNull()
        if (
            prev != null &&
            prev.colorArgb == span.colorArgb &&
            abs(prev.opacity - span.opacity) < 0.02f &&
            span.start <= prev.end
        ) {
            merged[merged.lastIndex] = prev.copy(end = maxOf(prev.end, span.end))
        } else {
            merged.add(span)
        }
    }
    return merged
}

internal fun buildHighlightedNoteAnnotatedString(
    text: String,
    spans: List<NoteTextHighlightSpan>
): AnnotatedString {
    if (text.isEmpty() || spans.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        for (span in spans) {
            val s = span.start.coerceIn(0, text.length)
            val e = span.end.coerceIn(0, text.length)
            if (e > s) {
                addStyle(
                    style = SpanStyle(background = Color(span.colorArgb).copy(alpha = span.opacity.coerceIn(0.05f, 1f))),
                    start = s,
                    end = e
                )
            }
        }
    }
}

private fun snapStraightEndpoint(
    start: StrokePoint,
    end: StrokePoint,
    widthPx: Float,
    heightPx: Float
): StrokePoint {
    val dxPx = abs((end.x - start.x) * widthPx)
    val dyPx = abs((end.y - start.y) * heightPx)
    return when {
        dxPx > 12f && dyPx < dxPx * 0.065f -> StrokePoint(end.x, start.y)
        dyPx > 12f && dxPx < dyPx * 0.065f -> StrokePoint(start.x, end.y)
        else -> end
    }
}

private fun StrokePoint.toScreenOffset(
    canvasWidthPx: Float,
    canvasHeightPx: Float,
    pageTransform: PdfViewportTransform?
): Offset {
    return if (pageTransform != null && pageTransform.renderedWidth > 1f && pageTransform.renderedHeight > 1f) {
        Offset(
            x = pageTransform.pageLeft + x * pageTransform.renderedWidth,
            y = pageTransform.pageTop + y * pageTransform.renderedHeight
        )
    } else {
        Offset(x * canvasWidthPx, y * canvasHeightPx)
    }
}

private fun Offset.toPageNormalizedPoint(
    canvasWidthPx: Float,
    canvasHeightPx: Float,
    pageTransform: PdfViewportTransform?
): StrokePoint {
    return if (pageTransform != null && pageTransform.renderedWidth > 1f && pageTransform.renderedHeight > 1f) {
        StrokePoint(
            x = ((x - pageTransform.pageLeft) / pageTransform.renderedWidth).coerceIn(0f, 1f),
            y = ((y - pageTransform.pageTop) / pageTransform.renderedHeight).coerceIn(0f, 1f)
        )
    } else {
        StrokePoint(
            x = (x / canvasWidthPx).coerceIn(0f, 1f),
            y = (y / canvasHeightPx).coerceIn(0f, 1f)
        )
    }
}

internal fun stickyCanvasPointFromPx(
    pos: Offset,
    scalePx: Float
): StrokePoint {
    val safeScale = scalePx.coerceAtLeast(0.5f)
    return StrokePoint(
        x = (pos.x / safeScale).coerceAtLeast(0f),
        y = (pos.y / safeScale).coerceAtLeast(0f)
    )
}

internal fun stickyStrokePointToPx(
    point: StrokePoint,
    isDpSpace: Boolean,
    scalePx: Float,
    legacyCanvasWidthPx: Float,
    legacyCanvasHeightPx: Float
): Offset {
    return if (isDpSpace) {
        Offset(point.x * scalePx, point.y * scalePx)
    } else {
        Offset(point.x * legacyCanvasWidthPx, point.y * legacyCanvasHeightPx)
    }
}

internal fun freezeLegacyNoteStrokesToDpSpace(
    strokes: List<DrawingStroke>,
    legacyCanvasWidthPx: Float,
    legacyCanvasHeightPx: Float,
    scalePx: Float
): List<DrawingStroke> {
    if (strokes.none { !it.isDpSpace } || legacyCanvasWidthPx <= 1f || legacyCanvasHeightPx <= 1f) {
        return strokes
    }
    val safeScale = scalePx.coerceAtLeast(0.5f)
    return strokes.map { stroke ->
        if (stroke.isDpSpace) {
            stroke
        } else {
            stroke.copy(
                isDpSpace = true,
                points = stroke.points.map { p ->
                    StrokePoint(
                        x = ((p.x * legacyCanvasWidthPx) / safeScale).coerceAtLeast(0f),
                        y = ((p.y * legacyCanvasHeightPx) / safeScale).coerceAtLeast(0f)
                    )
                }
            )
        }
    }
}

private fun DrawScope.drawSmoothStroke(
    stroke: DrawingStroke,
    densityFactor: Float,
    pageTransform: PdfViewportTransform? = null,
    pageZoomScale: Float = 1f,
    dpScalePx: Float? = null,
    legacyWidthPx: Float = 0f,
    legacyHeightPx: Float = 0f
) {
    if (stroke.points.isEmpty()) return
    val baseColor = Color(stroke.colorArgb)
    val drawColor = baseColor.copy(alpha = stroke.opacity.coerceIn(0.05f, 1f))
    val effectiveZoom = if (pageTransform != null) pageZoomScale.coerceAtLeast(1f) else 1f
    val widthPx = (stroke.widthDp * densityFactor * effectiveZoom).coerceAtLeast(2f)

    fun mapPoint(p: StrokePoint): Offset {
        return if (dpScalePx != null) {
            val fallbackW = legacyWidthPx.takeIf { it > 1f } ?: size.width
            val fallbackH = legacyHeightPx.takeIf { it > 1f } ?: size.height
            stickyStrokePointToPx(
                point = p,
                isDpSpace = stroke.isDpSpace,
                scalePx = dpScalePx,
                legacyCanvasWidthPx = fallbackW,
                legacyCanvasHeightPx = fallbackH
            )
        } else {
            p.toScreenOffset(size.width, size.height, pageTransform)
        }
    }

    if (stroke.points.size == 1) {
        drawCircle(
            color = drawColor,
            radius = widthPx / 2f,
            center = mapPoint(stroke.points.first())
        )
        return
    }

    if (stroke.isStraightLine && stroke.points.size >= 2) {
        drawLine(
            color = drawColor,
            start = mapPoint(stroke.points.first()),
            end = mapPoint(stroke.points.last()),
            strokeWidth = widthPx,
            cap = if (stroke.isHighlighter) StrokeCap.Square else StrokeCap.Round
        )
        return
    }

    val path = Path().apply {
        val first = mapPoint(stroke.points.first())
        moveTo(first.x, first.y)
        for (i in 1 until stroke.points.size) {
            val prev = mapPoint(stroke.points[i - 1])
            val curr = mapPoint(stroke.points[i])
            quadraticTo(prev.x, prev.y, (prev.x + curr.x) / 2f, (prev.y + curr.y) / 2f)
        }
        val last = mapPoint(stroke.points.last())
        lineTo(last.x, last.y)
    }

    drawPath(
        path = path,
        color = drawColor,
        style = Stroke(
            width = widthPx,
            cap = if (stroke.isHighlighter) StrokeCap.Square else StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
}

@Composable
fun PageMarkupOverlay(
    strokes: List<DrawingStroke>,
    activeTool: MarkupTool,
    penColorArgb: Long,
    penWidthDp: Float,
    penStraightMode: Boolean,
    penOpacity: Float = 1f,
    highlighterColorArgb: Long,
    highlighterWidthDp: Float,
    highlighterStraightMode: Boolean,
    highlighterOpacity: Float = 0.36f,
    onAddStroke: (DrawingStroke) -> Unit,
    onEraseStroke: (String) -> Unit,
    pageTransform: PdfViewportTransform? = null,
    pageZoomScale: Float = 1f,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val livePoints = remember { mutableStateListOf<StrokePoint>() }

    val latestTool by rememberUpdatedState(activeTool)
    val latestPenColor by rememberUpdatedState(penColorArgb)
    val latestPenWidth by rememberUpdatedState(penWidthDp)
    val latestPenStraight by rememberUpdatedState(penStraightMode)
    val latestPenOpacity by rememberUpdatedState(penOpacity)
    val latestHlColor by rememberUpdatedState(highlighterColorArgb)
    val latestHlWidth by rememberUpdatedState(highlighterWidthDp)
    val latestHlStraight by rememberUpdatedState(highlighterStraightMode)
    val latestHlOpacity by rememberUpdatedState(highlighterOpacity)
    val latestStrokes by rememberUpdatedState(strokes)
    val latestTransform by rememberUpdatedState(pageTransform)
    val latestZoomScale by rememberUpdatedState(pageZoomScale)
    val latestOnAdd by rememberUpdatedState(onAddStroke)
    val latestOnErase by rememberUpdatedState(onEraseStroke)

    val isDrawingActive = activeTool != MarkupTool.READ
    val isCurrentStraight = when (activeTool) {
        MarkupTool.PEN -> penStraightMode
        MarkupTool.HIGHLIGHTER -> highlighterStraightMode
        else -> false
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (isDrawingActive) {
                    Modifier.pointerInput(activeTool) {
                        val eraseRadiusPx = with(density) { 24.dp.toPx() }
                        detectDragGestures(
                            onDragStart = { start ->
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                if (latestTool == MarkupTool.ERASER) {
                                    findHitStrokeId(
                                        latestStrokes,
                                        start,
                                        w,
                                        h,
                                        eraseRadiusPx,
                                        latestTransform,
                                        latestZoomScale
                                    )?.let(latestOnErase)
                                } else {
                                    livePoints.clear()
                                    livePoints.add(start.toPageNormalizedPoint(w, h, latestTransform))
                                }
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                val pos = change.position
                                if (latestTool == MarkupTool.ERASER) {
                                    findHitStrokeId(
                                        latestStrokes,
                                        pos,
                                        w,
                                        h,
                                        eraseRadiusPx,
                                        latestTransform,
                                        latestZoomScale
                                    )?.let(latestOnErase)
                                } else {
                                    val pt = pos.toPageNormalizedPoint(w, h, latestTransform)
                                    val straight = if (latestTool == MarkupTool.HIGHLIGHTER) {
                                        latestHlStraight
                                    } else {
                                        latestPenStraight
                                    }
                                    if (straight && livePoints.isNotEmpty()) {
                                        val refW = latestTransform?.renderedWidth?.takeIf { it > 1f } ?: w
                                        val refH = latestTransform?.renderedHeight?.takeIf { it > 1f } ?: h
                                        val startPt = livePoints.first()
                                        val snapped = snapStraightEndpoint(startPt, pt, refW, refH)
                                        if (livePoints.size == 1) livePoints.add(snapped)
                                        else livePoints[1] = snapped
                                    } else {
                                        livePoints.add(pt)
                                    }
                                }
                            },
                            onDragEnd = {
                                if (latestTool != MarkupTool.ERASER && livePoints.isNotEmpty()) {
                                    val isHl = latestTool == MarkupTool.HIGHLIGHTER
                                    val straight = if (isHl) latestHlStraight else latestPenStraight
                                    latestOnAdd(
                                        DrawingStroke(
                                            points = livePoints.toList(),
                                            colorArgb = if (isHl) latestHlColor else latestPenColor,
                                            widthDp = if (isHl) latestHlWidth else latestPenWidth,
                                            isHighlighter = isHl,
                                            isStraightLine = straight && livePoints.size >= 2,
                                            opacity = (if (isHl) latestHlOpacity else latestPenOpacity).coerceIn(0.05f, 1f)
                                        )
                                    )
                                }
                                livePoints.clear()
                            },
                            onDragCancel = {
                                livePoints.clear()
                            }
                        )
                    }
                } else {
                    Modifier
                }
            )
    ) {
        val factor = density.density
        val activeTransform = pageTransform
        val drawAll: DrawScope.() -> Unit = {
            strokes.forEach { drawSmoothStroke(it, factor, activeTransform, pageZoomScale) }
            if (livePoints.isNotEmpty()) {
                val isHl = activeTool == MarkupTool.HIGHLIGHTER
                drawSmoothStroke(
                    DrawingStroke(
                        id = "live",
                        points = livePoints.toList(),
                        colorArgb = if (isHl) highlighterColorArgb else penColorArgb,
                        widthDp = if (isHl) highlighterWidthDp else penWidthDp,
                        isHighlighter = isHl,
                        isStraightLine = isCurrentStraight && livePoints.size >= 2,
                        opacity = (if (isHl) highlighterOpacity else penOpacity).coerceIn(0.05f, 1f)
                    ),
                    factor,
                    activeTransform,
                    pageZoomScale
                )
            }
        }
        if (activeTransform != null && activeTransform.renderedWidth > 1f && activeTransform.renderedHeight > 1f) {
            clipRect(
                left = activeTransform.pageLeft,
                top = activeTransform.pageTop,
                right = activeTransform.pageLeft + activeTransform.renderedWidth,
                bottom = activeTransform.pageTop + activeTransform.renderedHeight
            ) {
                drawAll()
            }
        } else {
            drawAll()
        }
    }
}

private fun distanceToSegmentPx(p: Offset, a: Offset, b: Offset): Float {
    val dx = b.x - a.x
    val dy = b.y - a.y
    val lenSq = dx * dx + dy * dy
    if (lenSq <= 0.0001f) return hypot(p.x - a.x, p.y - a.y)
    val t = (((p.x - a.x) * dx + (p.y - a.y) * dy) / lenSq).coerceIn(0f, 1f)
    return hypot(p.x - (a.x + t * dx), p.y - (a.y + t * dy))
}

private fun findHitStrokeId(
    strokes: List<DrawingStroke>,
    pos: Offset,
    widthPx: Float,
    heightPx: Float,
    radiusPx: Float,
    pageTransform: PdfViewportTransform? = null,
    pageZoomScale: Float = 1f,
    dpScalePx: Float? = null,
    legacyWidthPx: Float = 0f,
    legacyHeightPx: Float = 0f
): String? {
    val effectiveZoom = if (pageTransform != null) pageZoomScale.coerceAtLeast(1f) else 1f
    for (stroke in strokes.asReversed()) {
        val hitThreshold = radiusPx + stroke.widthDp * 1.4f * effectiveZoom
        fun mapPoint(p: StrokePoint): Offset {
            return if (dpScalePx != null) {
                val fallbackW = legacyWidthPx.takeIf { it > 1f } ?: widthPx
                val fallbackH = legacyHeightPx.takeIf { it > 1f } ?: heightPx
                stickyStrokePointToPx(
                    point = p,
                    isDpSpace = stroke.isDpSpace,
                    scalePx = dpScalePx,
                    legacyCanvasWidthPx = fallbackW,
                    legacyCanvasHeightPx = fallbackH
                )
            } else {
                p.toScreenOffset(widthPx, heightPx, pageTransform)
            }
        }
        if (stroke.isStraightLine && stroke.points.size >= 2) {
            val a = mapPoint(stroke.points.first())
            val b = mapPoint(stroke.points.last())
            if (distanceToSegmentPx(pos, a, b) <= hitThreshold) {
                return stroke.id
            }
            continue
        }
        for (p in stroke.points) {
            val sp = mapPoint(p)
            val dist = hypot(sp.x - pos.x, sp.y - pos.y)
            if (dist <= hitThreshold) {
                return stroke.id
            }
        }
    }
    return null
}

@Composable
fun StickyNotesOverlayLayer(
    notes: List<StickyNote>,
    onUpdateNote: (StickyNote) -> Unit,
    onDeleteNote: (String) -> Unit,
    pageTransform: PdfViewportTransform? = null,
    modifier: Modifier = Modifier
) {
    if (notes.isEmpty()) return
    val density = LocalDensity.current

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val parentWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val parentHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        notes.forEach { note ->
            StickyNoteCard(
                note = note,
                parentWidthPx = parentWidthPx,
                parentHeightPx = parentHeightPx,
                pageTransform = pageTransform,
                onUpdate = onUpdateNote,
                onDelete = { onDeleteNote(note.id) }
            )
        }
    }
}

@Composable
private fun StickyNoteCard(
    note: StickyNote,
    parentWidthPx: Float,
    parentHeightPx: Float,
    pageTransform: PdfViewportTransform?,
    onUpdate: (StickyNote) -> Unit,
    onDelete: () -> Unit
) {
    val density = LocalDensity.current
    val strings = LocalAppStrings.current
    val isAr = strings.language.isRtl
    val latestNote by rememberUpdatedState(note)
    val latestOnUpdate by rememberUpdatedState(onUpdate)
    val latestTransform by rememberUpdatedState(pageTransform)
    val latestParentW by rememberUpdatedState(parentWidthPx)
    val latestParentH by rememberUpdatedState(parentHeightPx)

    var showEditOptions by remember(note.id) { mutableStateOf(false) }
    var showPalette by remember(note.id) { mutableStateOf(false) }
    var activeTool by remember(note.id) {
        mutableStateOf(
            if (note.isDrawMode) StickyNoteGestureTool.PEN else StickyNoteGestureTool.TEXT
        )
    }
    var customColorTarget by remember(note.id) { mutableStateOf<StickyColorTarget?>(null) }
    val liveNotePoints = remember(note.id) { mutableStateListOf<StrokePoint>() }
    var textFieldValue by remember(note.id) {
        mutableStateOf(TextFieldValue(text = note.text))
    }

    LaunchedEffect(note.text) {
        if (textFieldValue.text != note.text) {
            val sel = textFieldValue.selection
            textFieldValue = textFieldValue.copy(
                text = note.text,
                selection = TextRange(
                    sel.start.coerceIn(0, note.text.length),
                    sel.end.coerceIn(0, note.text.length)
                )
            )
        }
    }

    var legacyCanvasWidthPx by remember(note.id) { mutableFloatStateOf(0f) }
    var legacyCanvasHeightPx by remember(note.id) { mutableFloatStateOf(0f) }
    val stickyDpScalePx = density.density * note.zoom
    val latestStickyDpScalePx by rememberUpdatedState(stickyDpScalePx)
    val latestTool by rememberUpdatedState(activeTool)
    val bgColor = Color(note.bgColorArgb)
    val isDarkBg = bgColor.luminance() < 0.35f
    val chromeTint = if (isDarkBg) Color(0xFFF3F3F3) else Color(0xFF2B241D)
    val subtleChrome = chromeTint.copy(alpha = 0.12f)
    val borderColor = chromeTint.copy(alpha = 0.22f)

    val offsetX = if (pageTransform != null && pageTransform.renderedWidth > 1f) {
        (pageTransform.pageLeft + note.xFrac * pageTransform.renderedWidth).roundToInt()
    } else {
        (note.xFrac * parentWidthPx).roundToInt()
            .coerceIn(0, (parentWidthPx - with(density) { 120.dp.toPx() }).roundToInt().coerceAtLeast(0))
    }
    val offsetY = if (pageTransform != null && pageTransform.renderedHeight > 1f) {
        (pageTransform.pageTop + note.yFrac * pageTransform.renderedHeight).roundToInt()
    } else {
        (note.yFrac * parentHeightPx).roundToInt()
            .coerceIn(0, (parentHeightPx - with(density) { 56.dp.toPx() }).roundToInt().coerceAtLeast(0))
    }

    if (note.isCollapsed) {
        val preview = when {
            note.title.isNotBlank() -> note.title.trim().take(28)
            note.text.isNotBlank() -> note.text.lineSequence().first().take(24)
            note.strokes.any { !it.isHighlighter } -> if (isAr) "رسوم (${note.strokes.size})" else "Drawing (${note.strokes.size})"
            note.strokes.isNotEmpty() -> if (isAr) "تظليلات (${note.strokes.size})" else "Highlights (${note.strokes.size})"
            else -> strings.stickyNoteTitle
        }
        val previewDotColor = when {
            note.text.isNotBlank() -> Color(note.textColorArgb)
            note.strokes.any { !it.isHighlighter } -> Color(note.penColorArgb)
            note.strokes.isNotEmpty() -> Color(note.highlighterColorArgb)
            else -> Color(note.textColorArgb)
        }
        Surface(
            color = bgColor.copy(alpha = note.noteOpacity.coerceIn(0.35f, 1f)),
            shape = RoundedCornerShape(20.dp),
            shadowElevation = 6.dp,
            modifier = Modifier
                .offset { IntOffset(offsetX, offsetY) }
                .border(1.dp, borderColor, RoundedCornerShape(20.dp))
                .pointerInput(note.id) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val cur = latestNote
                        val t = latestTransform
                        val refW = (t?.renderedWidth?.takeIf { it > 1f }) ?: latestParentW
                        val refH = (t?.renderedHeight?.takeIf { it > 1f }) ?: latestParentH
                        val nx = (cur.xFrac + dragAmount.x / refW).coerceIn(0f, 0.94f)
                        val ny = (cur.yFrac + dragAmount.y / refH).coerceIn(0.01f, 0.94f)
                        latestOnUpdate(cur.copy(xFrac = nx, yFrac = ny))
                    }
                }
                .clickable { onUpdate(note.copy(isCollapsed = false)) }
                .testTag("sticky_note_collapsed_${note.id}")
        ) {
            Row(
                modifier = Modifier
                    .padding(start = 12.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(previewDotColor)
                        .border(0.5.dp, borderColor, CircleShape)
                )
                Text(
                    text = preview,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = chromeTint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = Icons.Rounded.OpenInFull,
                    contentDescription = if (isAr) "توسيع الملاحظة اللاصقة" else "Expand sticky note",
                    tint = chromeTint.copy(alpha = 0.8f),
                    modifier = Modifier.size(15.dp)
                )
            }
        }
        return
    }

    val noteWidthDp = note.widthDp.coerceIn(190f, 380f).dp
    val baseHeightFloat = note.heightDp.coerceIn(180f, 460f)
    val isPenOrHlActive = showEditOptions &&
        (activeTool == StickyNoteGestureTool.PEN || activeTool == StickyNoteGestureTool.HIGHLIGHTER)
    val effectiveHeightDp = when {
        showEditOptions && showPalette -> maxOf(baseHeightFloat, 396f).dp
        isPenOrHlActive -> maxOf(baseHeightFloat, 312f).dp
        showEditOptions -> maxOf(baseHeightFloat, 224f).dp
        else -> baseHeightFloat.dp
    }
    val shape = RoundedCornerShape(14.dp)

    val selStart = minOf(textFieldValue.selection.start, textFieldValue.selection.end)
        .coerceIn(0, note.text.length)
    val selEnd = maxOf(textFieldValue.selection.start, textFieldValue.selection.end)
        .coerceIn(0, note.text.length)
    val hasTextSelection = selEnd > selStart
    val selectionHasHighlight = hasTextSelection && note.textHighlights.any {
        it.end > selStart && it.start < selEnd
    }

    Box(
        modifier = Modifier
            .offset { IntOffset(offsetX, offsetY) }
            .width(noteWidthDp)
            .height(effectiveHeightDp)
            .shadow(12.dp, shape)
            .clip(shape)
            .background(bgColor.copy(alpha = note.noteOpacity.coerceIn(0.15f, 1f)))
            .border(1.dp, borderColor, shape)
            .animateContentSize(animationSpec = spring(stiffness = 450f))
            // Two-finger pinch-to-zoom anywhere inside the sticky note
            .pointerInput(note.id) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.count { it.pressed }
                        if (pressed >= 2) {
                            val zoomChange = event.calculateZoom()
                            if (zoomChange != 1f) {
                                val cur = latestNote
                                val nextZoom = (cur.zoom * zoomChange).coerceIn(0.75f, 2.5f)
                                latestOnUpdate(cur.copy(zoom = nextZoom))
                                event.changes.forEach { it.consume() }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
            .testTag("sticky_note_expanded_${note.id}")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Draggable top header bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(subtleChrome)
                    .pointerInput(note.id) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val cur = latestNote
                            val t = latestTransform
                            val refW = (t?.renderedWidth?.takeIf { it > 1f }) ?: latestParentW
                            val refH = (t?.renderedHeight?.takeIf { it > 1f }) ?: latestParentH
                            val nx = (cur.xFrac + dragAmount.x / refW).coerceIn(0f, 0.94f)
                            val ny = (cur.yFrac + dragAmount.y / refH).coerceIn(0.01f, 0.94f)
                            latestOnUpdate(cur.copy(xFrac = nx, yFrac = ny))
                        }
                    }
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.DragIndicator,
                    contentDescription = if (isAr) "سحب الملاحظة اللاصقة" else "Drag sticky note",
                    tint = chromeTint.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 2.dp, end = 4.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (note.title.isEmpty()) {
                        Text(
                            text = if (isAr) "عنوان الملاحظة…" else "Note title…",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = chromeTint.copy(alpha = 0.48f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = note.title,
                        onValueChange = { next ->
                            onUpdate(note.copy(title = next.replace("\n", "").take(40)))
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = chromeTint.copy(alpha = 0.92f)
                        ),
                        cursorBrush = SolidColor(chromeTint),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .testTag("sticky_note_title_input_${note.id}")
                    )
                }
                if (note.zoom != 1f) {
                    Text(
                        text = "${(note.zoom * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = chromeTint,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(chromeTint.copy(alpha = 0.14f))
                            .clickable { onUpdate(note.copy(zoom = 1f)) }
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
                IconButton(
                    onClick = { onUpdate(note.copy(isCollapsed = true)) },
                    modifier = Modifier.testTag("sticky_note_collapse_${note.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.UnfoldLess,
                        contentDescription = if (isAr) "طي الملاحظة" else "Collapse sticky note",
                        tint = chromeTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = {
                        val next = !showEditOptions
                        showEditOptions = next
                        if (!next) showPalette = false
                    },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (showEditOptions) chromeTint.copy(alpha = 0.18f) else Color.Transparent)
                        .testTag("sticky_note_edit_options_${note.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = if (showEditOptions) {
                            if (isAr) "إخفاء أدوات التحرير" else "Hide editing options"
                        } else {
                            if (isAr) "إظهار أدوات التحرير" else "Show editing options"
                        },
                        tint = chromeTint.copy(alpha = if (showEditOptions) 1f else 0.85f),
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("sticky_note_delete_${note.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.stickyNoteDelete,
                        tint = chromeTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Unified editing options row (Text, Drawing, and Highlighting all together at once)
            AnimatedVisibility(visible = showEditOptions) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        StickyMiniToggle(
                            selected = activeTool == StickyNoteGestureTool.TEXT,
                            tint = chromeTint,
                            onClick = { activeTool = StickyNoteGestureTool.TEXT },
                            icon = Icons.Rounded.TextFields,
                            desc = if (isAr) "تحديد وتمرير النص" else "Select & scroll text",
                            testTag = "sticky_note_tool_text_${note.id}"
                        )
                        StickyMiniToggle(
                            selected = activeTool == StickyNoteGestureTool.PEN,
                            tint = chromeTint,
                            onClick = {
                                activeTool = if (activeTool == StickyNoteGestureTool.PEN) {
                                    StickyNoteGestureTool.TEXT
                                } else {
                                    StickyNoteGestureTool.PEN
                                }
                            },
                            icon = Icons.Rounded.Draw,
                            desc = if (isAr) "قلم الحبر" else "Draw ink pen",
                            testTag = "sticky_note_tool_pen_${note.id}"
                        )
                        StickyMiniToggle(
                            selected = activeTool == StickyNoteGestureTool.HIGHLIGHTER,
                            tint = chromeTint,
                            onClick = {
                                if (hasTextSelection) {
                                    val nextHighlights = applyOrToggleNoteTextHighlight(
                                        spans = note.textHighlights,
                                        start = selStart,
                                        end = selEnd,
                                        colorArgb = note.highlighterColorArgb,
                                        opacity = note.highlighterOpacity
                                    )
                                    onUpdate(note.copy(textHighlights = nextHighlights))
                                } else {
                                    activeTool = if (activeTool == StickyNoteGestureTool.HIGHLIGHTER) {
                                        StickyNoteGestureTool.TEXT
                                    } else {
                                        StickyNoteGestureTool.HIGHLIGHTER
                                    }
                                }
                            },
                            icon = Icons.Rounded.BorderColor,
                            desc = if (isAr) "تظليل النص والرسم" else "Highlight strokes & text",
                            testTag = "sticky_note_tool_highlighter_${note.id}"
                        )
                        StickyMiniToggle(
                            selected = activeTool == StickyNoteGestureTool.ERASER,
                            tint = chromeTint,
                            onClick = {
                                if (hasTextSelection && selectionHasHighlight) {
                                    val cleared = applyOrToggleNoteTextHighlight(
                                        spans = note.textHighlights,
                                        start = selStart,
                                        end = selEnd,
                                        colorArgb = note.highlighterColorArgb,
                                        clearOnly = true
                                    )
                                    onUpdate(note.copy(textHighlights = cleared))
                                } else {
                                    activeTool = if (activeTool == StickyNoteGestureTool.ERASER) {
                                        StickyNoteGestureTool.TEXT
                                    } else {
                                        StickyNoteGestureTool.ERASER
                                    }
                                }
                            },
                            icon = Icons.Rounded.AutoFixOff,
                            desc = if (isAr) "ممحاة الرسم والتظليل" else "Erase strokes or clear text highlight",
                            testTag = "sticky_note_tool_eraser_${note.id}"
                        )
                        StickyMiniToggle(
                            selected = note.isStraightDrawMode,
                            tint = chromeTint,
                            onClick = { onUpdate(note.copy(isStraightDrawMode = !note.isStraightDrawMode)) },
                            icon = if (note.isStraightDrawMode) Icons.Rounded.HorizontalRule else Icons.Rounded.Gesture,
                            desc = if (note.isStraightDrawMode) {
                                if (isAr) "نمط الخط المستقيم" else "Straight line mode"
                            } else {
                                if (isAr) "نمط الرسم الحر" else "Freehand stroke mode"
                            },
                            testTag = "sticky_note_straight_${note.id}"
                        )
                        if (note.strokes.isNotEmpty()) {
                            StickyMiniToggle(
                                selected = false,
                                tint = chromeTint,
                                onClick = { onUpdate(note.copy(strokes = note.strokes.dropLast(1))) },
                                icon = Icons.AutoMirrored.Rounded.Undo,
                                desc = if (isAr) "تراجع عن آخر خط" else "Undo note stroke",
                                testTag = "sticky_note_undo_${note.id}"
                            )
                        }
                        StickyMiniToggle(
                            selected = showPalette,
                            tint = chromeTint,
                            onClick = { showPalette = !showPalette },
                            icon = Icons.Rounded.Palette,
                            desc = if (isAr) "ألوان الورقة والنص والقلم والتظليل" else "Note, text, pen & highlight colors",
                            testTag = "sticky_note_palette_${note.id}"
                        )
                        StickyMiniToggle(
                            selected = false,
                            tint = chromeTint,
                            onClick = {
                                onUpdate(note.copy(zoom = (note.zoom - 0.15f).coerceAtLeast(0.75f)))
                            },
                            icon = Icons.Rounded.Remove,
                            desc = if (isAr) "تصغير الملاحظة" else "Zoom out note"
                        )
                        StickyMiniToggle(
                            selected = false,
                            tint = chromeTint,
                            onClick = {
                                onUpdate(note.copy(zoom = (note.zoom + 0.15f).coerceAtMost(2.5f)))
                            },
                            icon = Icons.Rounded.Add,
                            desc = if (isAr) "تكبير الملاحظة" else "Zoom in note"
                        )
                    }

                    if (!showPalette && isPenOrHlActive) {
                        val isHl = activeTool == StickyNoteGestureTool.HIGHLIGHTER
                        val colors = if (isHl) AnnotationPalettes.highlighterColors else AnnotationPalettes.penColors
                        val activeArgb = if (isHl) note.highlighterColorArgb else note.penColorArgb
                        val activeOpacity = if (isHl) note.highlighterOpacity else note.penOpacity
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(chromeTint.copy(alpha = 0.07f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                CustomColorTriggerButton(
                                    selectedArgb = activeArgb,
                                    presetColors = colors,
                                    ringColor = chromeTint,
                                    contentDescription = if (isHl) {
                                        if (isAr) "اختيار لون تظليل مخصّص" else "Pick custom highlight color"
                                    } else {
                                        if (isAr) "اختيار لون قلم مخصّص" else "Pick custom pen color"
                                    },
                                    testTag = if (isHl) "sticky_note_quick_custom_hl_${note.id}" else "sticky_note_quick_custom_pen_${note.id}",
                                    size = 22.dp,
                                    onClick = {
                                        customColorTarget = if (isHl) StickyColorTarget.HIGHLIGHTER else StickyColorTarget.PEN
                                    }
                                )
                                colors.forEach { argb ->
                                    val selected = argb == activeArgb
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .clickable {
                                                if (isHl) {
                                                    val updatedHighlights = if (hasTextSelection) {
                                                        applyOrToggleNoteTextHighlight(
                                                            spans = note.textHighlights,
                                                            start = selStart,
                                                            end = selEnd,
                                                            colorArgb = argb,
                                                            opacity = note.highlighterOpacity
                                                        )
                                                    } else {
                                                        note.textHighlights
                                                    }
                                                    onUpdate(
                                                        note.copy(
                                                            highlighterColorArgb = argb,
                                                            textHighlights = updatedHighlights
                                                        )
                                                    )
                                                } else {
                                                    onUpdate(note.copy(penColorArgb = argb))
                                                }
                                            }
                                            .padding(4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(Color(argb))
                                                .border(
                                                    width = if (selected) 2.dp else 1.dp,
                                                    color = if (selected) chromeTint else chromeTint.copy(alpha = 0.35f),
                                                    shape = CircleShape
                                                )
                                        )
                                    }
                                }
                            }
                            OpacitySliderRow(
                                label = strings.colorPickerOpacity,
                                value = activeOpacity,
                                valueRange = 0.10f..1f,
                                onValueChange = { nextAlpha ->
                                    onUpdate(
                                        if (isHl) note.copy(highlighterOpacity = nextAlpha)
                                        else note.copy(penOpacity = nextAlpha)
                                    )
                                },
                                tint = chromeTint,
                                accentColor = Color(activeArgb),
                                sliderTag = if (isHl) "sticky_note_quick_hl_opacity_${note.id}" else "sticky_note_quick_pen_opacity_${note.id}",
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                        }
                    }

                    if (showPalette) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 196.dp)
                                .verticalScroll(rememberScrollState())
                                .background(chromeTint.copy(alpha = 0.08f))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ColorSwatchRow(
                                label = if (isAr) "ورق" else "Note",
                                labelColor = chromeTint,
                                colors = AnnotationPalettes.noteBackgrounds,
                                selectedArgb = note.bgColorArgb,
                                onSelect = { onUpdate(note.copy(bgColorArgb = it)) },
                                onOpenCustomPicker = { customColorTarget = StickyColorTarget.NOTE },
                                customTag = "sticky_note_custom_bg_${note.id}"
                            )
                            OpacitySliderRow(
                                label = if (isAr) "شفافية الورق" else "Note Fade",
                                value = note.noteOpacity,
                                valueRange = 0.15f..1f,
                                onValueChange = { nextAlpha -> onUpdate(note.copy(noteOpacity = nextAlpha)) },
                                tint = chromeTint,
                                accentColor = chromeTint,
                                sliderTag = "sticky_note_opacity_slider_${note.id}"
                            )
                            ColorSwatchRow(
                                label = if (isAr) "نص" else "Text",
                                labelColor = chromeTint,
                                colors = AnnotationPalettes.noteTextColors,
                                selectedArgb = note.textColorArgb,
                                onSelect = { onUpdate(note.copy(textColorArgb = it)) },
                                onOpenCustomPicker = { customColorTarget = StickyColorTarget.TEXT },
                                customTag = "sticky_note_custom_text_${note.id}"
                            )
                            ColorSwatchRow(
                                label = strings.markupPen,
                                labelColor = chromeTint,
                                colors = AnnotationPalettes.penColors,
                                selectedArgb = note.penColorArgb,
                                onSelect = { onUpdate(note.copy(penColorArgb = it)) },
                                onOpenCustomPicker = { customColorTarget = StickyColorTarget.PEN },
                                customTag = "sticky_note_custom_pen_${note.id}"
                            )
                            OpacitySliderRow(
                                label = if (isAr) "شفافية القلم" else "Pen Fade",
                                value = note.penOpacity,
                                valueRange = 0.10f..1f,
                                onValueChange = { nextAlpha -> onUpdate(note.copy(penOpacity = nextAlpha)) },
                                tint = chromeTint,
                                accentColor = Color(note.penColorArgb),
                                sliderTag = "sticky_note_pen_opacity_slider_${note.id}"
                            )
                            ColorSwatchRow(
                                label = if (isAr) "تظليل" else "High",
                                labelColor = chromeTint,
                                colors = AnnotationPalettes.highlighterColors,
                                selectedArgb = note.highlighterColorArgb,
                                onSelect = { chosen ->
                                    val updatedHighlights = if (hasTextSelection) {
                                        applyOrToggleNoteTextHighlight(
                                            spans = note.textHighlights,
                                            start = selStart,
                                            end = selEnd,
                                            colorArgb = chosen,
                                            opacity = note.highlighterOpacity
                                        )
                                    } else {
                                        note.textHighlights
                                    }
                                    onUpdate(
                                        note.copy(
                                            highlighterColorArgb = chosen,
                                            textHighlights = updatedHighlights
                                        )
                                    )
                                },
                                onOpenCustomPicker = { customColorTarget = StickyColorTarget.HIGHLIGHTER },
                                customTag = "sticky_note_custom_hl_${note.id}"
                            )
                            OpacitySliderRow(
                                label = if (isAr) "شفافية التظليل" else "High Fade",
                                value = note.highlighterOpacity,
                                valueRange = 0.10f..1f,
                                onValueChange = { nextAlpha -> onUpdate(note.copy(highlighterOpacity = nextAlpha)) },
                                tint = chromeTint,
                                accentColor = Color(note.highlighterColorArgb),
                                sliderTag = "sticky_note_hl_opacity_slider_${note.id}"
                            )
                            if (activeTool == StickyNoteGestureTool.PEN || activeTool == StickyNoteGestureTool.HIGHLIGHTER) {
                                val isHl = activeTool == StickyNoteGestureTool.HIGHLIGHTER
                                val widths = if (isHl) listOf(10f, 16f, 24f) else listOf(2f, 3.8f, 6.5f)
                                val currentWidth = if (isHl) note.highlighterWidthDp else note.penWidthDp
                                val dotOpacity = if (isHl) note.highlighterOpacity else note.penOpacity
                                val dotColor = Color(if (isHl) note.highlighterColorArgb else note.penColorArgb)
                                    .copy(alpha = dotOpacity.coerceIn(0.10f, 1f))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (isAr) "السُّمك" else "Size",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = chromeTint.copy(alpha = 0.8f),
                                        modifier = Modifier.width(34.dp)
                                    )
                                    widths.forEach { w ->
                                        val selected = abs(w - currentWidth) < 0.6f
                                        val dotDp = if (isHl) (10f + w * 0.35f).dp else (6f + w * 1.4f).dp
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(CircleShape)
                                                .clickable {
                                                    onUpdate(
                                                        if (isHl) note.copy(highlighterWidthDp = w)
                                                        else note.copy(penWidthDp = w)
                                                    )
                                                }
                                                .padding(4.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .clip(CircleShape)
                                                    .background(if (selected) chromeTint.copy(alpha = 0.18f) else Color.Transparent),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(dotDp.coerceAtMost(20.dp))
                                                        .clip(CircleShape)
                                                        .background(dotColor)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = borderColor)

            // Unified content area: Highlighter strokes + Highlighted editable text + Ink pen drawings all together
            val scrollState = rememberScrollState()
            val highlightTransformation = remember(note.textHighlights) {
                VisualTransformation { raw ->
                    TransformedText(
                        buildHighlightedNoteAnnotatedString(raw.text, note.textHighlights),
                        OffsetMapping.Identity
                    )
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp))
                    .onSizeChanged { sz ->
                        if (legacyCanvasWidthPx <= 0f && sz.width > 0 && sz.height > 0) {
                            legacyCanvasWidthPx = sz.width.toFloat()
                            legacyCanvasHeightPx = sz.height.toFloat()
                        }
                    }
                    .then(
                        if (activeTool != StickyNoteGestureTool.TEXT) {
                            Modifier.pointerInput(note.id, activeTool) {
                                val touchSlop = viewConfiguration.touchSlop
                                val eraseRadiusPx = with(density) { 22.dp.toPx() }
                                awaitEachGesture {
                                    val down = awaitFirstDown(
                                        requireUnconsumed = false,
                                        pass = PointerEventPass.Initial
                                    )
                                    if (down.isConsumed) return@awaitEachGesture
                                    val startPos = down.position
                                    var movedPastSlop = false

                                    while (true) {
                                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                        val pressedCount = event.changes.count { it.pressed }
                                        if (pressedCount >= 2) {
                                            liveNotePoints.clear()
                                            break
                                        }
                                        val pointer = event.changes.firstOrNull { it.id == down.id }
                                            ?: event.changes.firstOrNull()
                                            ?: break

                                        if (!pointer.pressed) {
                                            if (movedPastSlop) {
                                                pointer.consume()
                                                val cur = latestNote
                                                if (latestTool != StickyNoteGestureTool.ERASER && liveNotePoints.isNotEmpty()) {
                                                    val isHl = latestTool == StickyNoteGestureTool.HIGHLIGHTER
                                                    val newStroke = DrawingStroke(
                                                        points = liveNotePoints.toList(),
                                                        colorArgb = if (isHl) cur.highlighterColorArgb else cur.penColorArgb,
                                                        widthDp = if (isHl) cur.highlighterWidthDp else cur.penWidthDp,
                                                        isHighlighter = isHl,
                                                        isStraightLine = cur.isStraightDrawMode && liveNotePoints.size >= 2,
                                                        isDpSpace = true,
                                                        opacity = (if (isHl) cur.highlighterOpacity else cur.penOpacity).coerceIn(0.05f, 1f)
                                                    )
                                                    latestOnUpdate(cur.copy(strokes = cur.strokes + newStroke))
                                                }
                                                liveNotePoints.clear()
                                            }
                                            break
                                        }

                                        val dist = hypot(
                                            pointer.position.x - startPos.x,
                                            pointer.position.y - startPos.y
                                        )
                                        if (!movedPastSlop && dist > touchSlop) {
                                            movedPastSlop = true
                                            val w = size.width.toFloat().coerceAtLeast(1f)
                                            val h = size.height.toFloat().coerceAtLeast(1f)
                                            val scalePx = latestStickyDpScalePx
                                            if (latestTool == StickyNoteGestureTool.ERASER) {
                                                findHitStrokeId(
                                                    strokes = latestNote.strokes,
                                                    pos = startPos,
                                                    widthPx = w,
                                                    heightPx = h,
                                                    radiusPx = eraseRadiusPx,
                                                    dpScalePx = scalePx,
                                                    legacyWidthPx = legacyCanvasWidthPx,
                                                    legacyHeightPx = legacyCanvasHeightPx
                                                )?.let { hitId ->
                                                    val cur = latestNote
                                                    latestOnUpdate(
                                                        cur.copy(strokes = cur.strokes.filterNot { it.id == hitId })
                                                    )
                                                }
                                            } else {
                                                liveNotePoints.clear()
                                                liveNotePoints.add(stickyCanvasPointFromPx(startPos, scalePx))
                                            }
                                        }

                                        if (movedPastSlop) {
                                            pointer.consume()
                                            val w = size.width.toFloat().coerceAtLeast(1f)
                                            val h = size.height.toFloat().coerceAtLeast(1f)
                                            val scalePx = latestStickyDpScalePx
                                            val pos = pointer.position
                                            if (latestTool == StickyNoteGestureTool.ERASER) {
                                                findHitStrokeId(
                                                    strokes = latestNote.strokes,
                                                    pos = pos,
                                                    widthPx = w,
                                                    heightPx = h,
                                                    radiusPx = eraseRadiusPx,
                                                    dpScalePx = scalePx,
                                                    legacyWidthPx = legacyCanvasWidthPx,
                                                    legacyHeightPx = legacyCanvasHeightPx
                                                )?.let { hitId ->
                                                    val cur = latestNote
                                                    latestOnUpdate(
                                                        cur.copy(strokes = cur.strokes.filterNot { it.id == hitId })
                                                    )
                                                }
                                            } else {
                                                val pt = stickyCanvasPointFromPx(pos, scalePx)
                                                if (latestNote.isStraightDrawMode && liveNotePoints.isNotEmpty()) {
                                                    val snapped = snapStraightEndpoint(
                                                        liveNotePoints.first(),
                                                        pt,
                                                        scalePx,
                                                        scalePx
                                                    )
                                                    if (liveNotePoints.size == 1) liveNotePoints.add(snapped)
                                                    else liveNotePoints[1] = snapped
                                                } else {
                                                    liveNotePoints.add(pt)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Modifier
                        }
                    )
            ) {
                val minTextHeight = (maxHeight - 16.dp).coerceAtLeast(64.dp)

                // Layer 1: Background Highlighter strokes (behind text so words stay sharp & fixed across resizes)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val factor = density.density * note.zoom
                    note.strokes.asSequence()
                        .filter { it.isHighlighter }
                        .forEach {
                            drawSmoothStroke(
                                stroke = it,
                                densityFactor = factor,
                                dpScalePx = factor,
                                legacyWidthPx = legacyCanvasWidthPx,
                                legacyHeightPx = legacyCanvasHeightPx
                            )
                        }
                    if (activeTool == StickyNoteGestureTool.HIGHLIGHTER && liveNotePoints.isNotEmpty()) {
                        drawSmoothStroke(
                            stroke = DrawingStroke(
                                id = "note_live_hl",
                                points = liveNotePoints.toList(),
                                colorArgb = note.highlighterColorArgb,
                                widthDp = note.highlighterWidthDp,
                                isHighlighter = true,
                                isStraightLine = note.isStraightDrawMode && liveNotePoints.size >= 2,
                                isDpSpace = true,
                                opacity = note.highlighterOpacity.coerceIn(0.05f, 1f)
                            ),
                            densityFactor = factor,
                            dpScalePx = factor
                        )
                    }
                }

                // Layer 2: Always-visible, always-editable text + text highlights
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    if (note.text.isEmpty() && note.strokes.isEmpty() && liveNotePoints.isEmpty()) {
                        Text(
                            text = if (isAr) "اكتب أو ارسم أو ظلّل هنا…" else "Type, draw, or highlight…",
                            style = TextStyle(
                                fontFamily = LoraFontFamily,
                                fontSize = (14f * note.zoom).sp,
                                color = Color(note.textColorArgb).copy(alpha = 0.45f)
                            )
                        )
                    }
                    BasicTextField(
                        value = textFieldValue,
                        onValueChange = { nextValue ->
                            val prevText = textFieldValue.text
                            textFieldValue = nextValue
                            if (nextValue.text != prevText) {
                                val adjustedHighlights = adjustNoteHighlightSpansForTextEdit(
                                    oldText = prevText,
                                    newText = nextValue.text,
                                    spans = latestNote.textHighlights
                                )
                                latestOnUpdate(
                                    latestNote.copy(
                                        text = nextValue.text,
                                        textHighlights = adjustedHighlights
                                    )
                                )
                            }
                        },
                        visualTransformation = highlightTransformation,
                        textStyle = TextStyle(
                            fontFamily = LoraFontFamily,
                            fontSize = (14f * note.zoom).sp,
                            lineHeight = (20f * note.zoom).sp,
                            color = Color(note.textColorArgb)
                        ),
                        cursorBrush = SolidColor(Color(note.textColorArgb)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = minTextHeight)
                            .testTag("sticky_note_text_input_${note.id}")
                    )
                }

                // Layer 3: Foreground Ink Pen strokes (rendered seamlessly at fixed scale across resizes)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val factor = density.density * note.zoom
                    note.strokes.asSequence()
                        .filter { !it.isHighlighter }
                        .forEach {
                            drawSmoothStroke(
                                stroke = it,
                                densityFactor = factor,
                                dpScalePx = factor,
                                legacyWidthPx = legacyCanvasWidthPx,
                                legacyHeightPx = legacyCanvasHeightPx
                            )
                        }
                    if (activeTool == StickyNoteGestureTool.PEN && liveNotePoints.isNotEmpty()) {
                        drawSmoothStroke(
                            stroke = DrawingStroke(
                                id = "note_live_pen",
                                points = liveNotePoints.toList(),
                                colorArgb = note.penColorArgb,
                                widthDp = note.penWidthDp,
                                isHighlighter = false,
                                isStraightLine = note.isStraightDrawMode && liveNotePoints.size >= 2,
                                isDpSpace = true,
                                opacity = note.penOpacity.coerceIn(0.05f, 1f)
                            ),
                            densityFactor = factor,
                            dpScalePx = factor
                        )
                    }
                }

                // Layer 4: Instant Highlight / Clear pill whenever text inside the note is selected
                if (hasTextSelection) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 8.dp, bottom = 6.dp, end = 40.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(bgColor.copy(alpha = 0.96f))
                                .border(1.dp, borderColor, CircleShape)
                                .clickable {
                                    val nextHighlights = applyOrToggleNoteTextHighlight(
                                        spans = note.textHighlights,
                                        start = selStart,
                                        end = selEnd,
                                        colorArgb = note.highlighterColorArgb,
                                        opacity = note.highlighterOpacity
                                    )
                                    onUpdate(note.copy(textHighlights = nextHighlights))
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                .testTag("sticky_note_highlight_selection_${note.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(Color(note.highlighterColorArgb).copy(alpha = note.highlighterOpacity.coerceIn(0.15f, 1f)))
                                    .border(0.5.dp, borderColor, CircleShape)
                            )
                            Text(
                                text = strings.highlightDialogApply,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = chromeTint
                            )
                        }
                        if (selectionHasHighlight) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .background(bgColor.copy(alpha = 0.96f))
                                    .border(1.dp, borderColor, CircleShape)
                                    .clickable {
                                        val cleared = applyOrToggleNoteTextHighlight(
                                            spans = note.textHighlights,
                                            start = selStart,
                                            end = selEnd,
                                            colorArgb = note.highlighterColorArgb,
                                            clearOnly = true
                                        )
                                        onUpdate(note.copy(textHighlights = cleared))
                                    }
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                                    .testTag("sticky_note_clear_highlight_${note.id}")
                            ) {
                                Text(
                                    text = strings.actionClear,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = chromeTint.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom-right corner resize handle
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(34.dp)
                .pointerInput(note.id) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val cur = latestNote
                        val dw = dragAmount.x / density.density
                        val dh = dragAmount.y / density.density
                        val frozenStrokes = freezeLegacyNoteStrokesToDpSpace(
                            strokes = cur.strokes,
                            legacyCanvasWidthPx = legacyCanvasWidthPx,
                            legacyCanvasHeightPx = legacyCanvasHeightPx,
                            scalePx = latestStickyDpScalePx
                        )
                        latestOnUpdate(
                            cur.copy(
                                widthDp = (cur.widthDp + dw).coerceIn(190f, 380f),
                                heightDp = (cur.heightDp + dh).coerceIn(180f, 460f),
                                strokes = frozenStrokes
                            )
                        )
                    }
                }
                .testTag("sticky_note_resize_${note.id}"),
            contentAlignment = Alignment.BottomEnd
        ) {
            Canvas(modifier = Modifier.size(16.dp).padding(3.dp)) {
                val c = chromeTint.copy(alpha = 0.48f)
                drawLine(c, Offset(size.width, 0f), Offset(0f, size.height), strokeWidth = 2f)
                drawLine(c, Offset(size.width, size.height * 0.48f), Offset(size.width * 0.48f, size.height), strokeWidth = 2f)
            }
        }
    }

    customColorTarget?.let { target ->
        val (title, initial) = when (target) {
            StickyColorTarget.NOTE -> (if (isAr) "لون مخصّص للملاحظة" else "Custom Note Color") to note.bgColorArgb
            StickyColorTarget.TEXT -> (if (isAr) "لون مخصّص للنص" else "Custom Text Color") to note.textColorArgb
            StickyColorTarget.PEN -> (if (isAr) "لون مخصّص للقلم" else "Custom Note Pen Color") to note.penColorArgb
            StickyColorTarget.HIGHLIGHTER -> (if (isAr) "لون مخصّص للتظليل" else "Custom Highlight Color") to note.highlighterColorArgb
        }
        CompositionLocalProvider(
            LocalLayoutDirection provides if (isAr) LayoutDirection.Rtl else LayoutDirection.Ltr
        ) {
            CustomColorPickerDialog(
                title = title,
                initialColorArgb = initial,
                onColorSelected = { chosen ->
                    val updated = when (target) {
                        StickyColorTarget.NOTE -> note.copy(bgColorArgb = chosen)
                        StickyColorTarget.TEXT -> note.copy(textColorArgb = chosen)
                        StickyColorTarget.PEN -> note.copy(penColorArgb = chosen)
                        StickyColorTarget.HIGHLIGHTER -> {
                            val nextHighlights = if (hasTextSelection) {
                                applyOrToggleNoteTextHighlight(
                                    spans = note.textHighlights,
                                    start = selStart,
                                    end = selEnd,
                                    colorArgb = chosen,
                                    opacity = note.highlighterOpacity
                                )
                            } else {
                                note.textHighlights
                            }
                            note.copy(
                                highlighterColorArgb = chosen,
                                textHighlights = nextHighlights
                            )
                        }
                    }
                    onUpdate(updated)
                },
                onDismiss = { customColorTarget = null }
            )
        }
    }
}

@Composable
private fun StickyMiniToggle(
    selected: Boolean,
    tint: Color,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    testTag: String? = null
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(28.dp)
            .clip(CircleShape)
            .background(if (selected) tint.copy(alpha = 0.22f) else Color.Transparent)
            .clickable(onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = desc,
            tint = tint.copy(alpha = if (selected) 1f else 0.72f),
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun ColorSwatchRow(
    label: String,
    labelColor: Color,
    colors: List<Long>,
    selectedArgb: Long,
    onSelect: (Long) -> Unit,
    onOpenCustomPicker: () -> Unit,
    customTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = labelColor.copy(alpha = 0.8f),
            modifier = Modifier.width(34.dp)
        )
        CustomColorTriggerButton(
            selectedArgb = selectedArgb,
            presetColors = colors,
            ringColor = labelColor,
            contentDescription = label,
            testTag = customTag,
            size = 22.dp,
            onClick = onOpenCustomPicker
        )
        colors.forEach { argb ->
            val selected = argb == selectedArgb
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable { onSelect(argb) }
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) labelColor else labelColor.copy(alpha = 0.35f),
                            shape = CircleShape
                        )
                )
            }
        }
    }
}

@Composable
internal fun OpacitySliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float> = 0.10f..1f,
    onValueChange: (Float) -> Unit,
    tint: Color,
    accentColor: Color,
    sliderTag: String,
    modifier: Modifier = Modifier
) {
    val clamped = value.coerceIn(valueRange.start, valueRange.endInclusive)
    val safeAccent = if (accentColor.luminance() > 0.92f || accentColor.luminance() < 0.08f) {
        tint
    } else {
        accentColor
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Opacity,
            contentDescription = label,
            tint = tint.copy(alpha = 0.8f),
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint.copy(alpha = 0.88f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Slider(
            value = clamped,
            onValueChange = { onValueChange(it.coerceIn(valueRange.start, valueRange.endInclusive)) },
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = safeAccent,
                activeTrackColor = safeAccent,
                inactiveTrackColor = tint.copy(alpha = 0.22f)
            ),
            modifier = Modifier
                .weight(1f)
                .testTag(sliderTag)
        )
        Text(
            text = "${(clamped * 100f).roundToInt()}%",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = tint,
            maxLines = 1
        )
    }
}

@Composable
fun MarkupToolbarDock(
    visible: Boolean,
    activeTool: MarkupTool,
    penColorArgb: Long,
    penWidthDp: Float,
    penStraightMode: Boolean,
    penOpacity: Float = 1f,
    highlighterColorArgb: Long,
    highlighterWidthDp: Float,
    highlighterStraightMode: Boolean,
    highlighterOpacity: Float = 0.36f,
    canUndo: Boolean,
    hasStrokes: Boolean,
    onSelectTool: (MarkupTool) -> Unit,
    onPenColorChange: (Long) -> Unit,
    onPenWidthChange: (Float) -> Unit,
    onPenStraightModeChange: (Boolean) -> Unit,
    onPenOpacityChange: (Float) -> Unit = {},
    onHighlighterColorChange: (Long) -> Unit,
    onHighlighterWidthChange: (Float) -> Unit,
    onHighlighterStraightModeChange: (Boolean) -> Unit,
    onHighlighterOpacityChange: (Float) -> Unit = {},
    onAddStickyNote: () -> Unit,
    onUndo: () -> Unit,
    onClearAll: () -> Unit,
    onDone: () -> Unit,
    backdropLayer: GraphicsLayer? = null,
    backdropOriginInRoot: Offset = Offset.Zero,
    modifier: Modifier = Modifier
) {
    var showCustomColorPicker by remember { mutableStateOf(false) }
    val strings = LocalAppStrings.current
    val isAr = strings.language.isRtl
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier
    ) {
        BlurryGlassPanel(
            backdropLayer = backdropLayer,
            backdropOriginInRoot = backdropOriginInRoot,
            shape = RoundedCornerShape(24.dp),
            blurRadius = 22.dp,
            elevation = 14.dp,
            topAlpha = 0.66f,
            bottomAlpha = 0.52f,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DockToolButton(
                        selected = activeTool == MarkupTool.READ,
                        icon = Icons.Rounded.NearMe,
                        desc = if (isAr) "تحديد وتمرير" else "Select & scroll",
                        tag = "markup_tool_select",
                        onClick = { onSelectTool(MarkupTool.READ) }
                    )
                    DockToolButton(
                        selected = activeTool == MarkupTool.PEN,
                        icon = Icons.Rounded.Draw,
                        desc = strings.markupPen,
                        tag = "markup_tool_pen",
                        onClick = { onSelectTool(MarkupTool.PEN) }
                    )
                    DockToolButton(
                        selected = activeTool == MarkupTool.HIGHLIGHTER,
                        icon = Icons.Rounded.BorderColor,
                        desc = strings.markupHighlighter,
                        tag = "markup_tool_highlighter",
                        onClick = { onSelectTool(MarkupTool.HIGHLIGHTER) }
                    )
                    DockToolButton(
                        selected = activeTool == MarkupTool.ERASER,
                        icon = Icons.Rounded.AutoFixOff,
                        desc = strings.markupEraser,
                        tag = "markup_tool_eraser",
                        onClick = { onSelectTool(MarkupTool.ERASER) }
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    DockToolButton(
                        selected = false,
                        icon = Icons.Rounded.StickyNote2,
                        desc = strings.toolsAddStickyNote,
                        tag = "markup_add_sticky_note",
                        onClick = onAddStickyNote
                    )
                    IconButton(
                        onClick = onUndo,
                        enabled = canUndo,
                        modifier = Modifier.testTag("markup_undo_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = strings.actionUndo,
                            tint = if (canUndo) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                        )
                    }
                    IconButton(
                        onClick = onClearAll,
                        enabled = hasStrokes,
                        modifier = Modifier.testTag("markup_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = strings.markupClearPage,
                            tint = if (hasStrokes) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                        )
                    }
                    IconButton(
                        onClick = onDone,
                        modifier = Modifier.testTag("markup_done_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = strings.markupDone,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (activeTool == MarkupTool.PEN || activeTool == MarkupTool.HIGHLIGHTER) {
                    val isHl = activeTool == MarkupTool.HIGHLIGHTER
                    val colors = if (isHl) AnnotationPalettes.highlighterColors else AnnotationPalettes.penColors
                    val activeColor = if (isHl) highlighterColorArgb else penColorArgb
                    val widths = if (isHl) AnnotationPalettes.highlighterWidthsDp else AnnotationPalettes.penWidthsDp
                    val activeWidth = if (isHl) highlighterWidthDp else penWidthDp
                    val isStraight = if (isHl) highlighterStraightMode else penStraightMode
                    val activeOpacity = if (isHl) highlighterOpacity else penOpacity

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        CustomColorTriggerButton(
                            selectedArgb = activeColor,
                            presetColors = colors,
                            ringColor = MaterialTheme.colorScheme.primary,
                            contentDescription = if (isHl) {
                                if (isAr) "اختيار لون تظليل مخصّص" else "Pick custom highlighter color"
                            } else {
                                if (isAr) "اختيار لون قلم مخصّص" else "Pick custom pen color"
                            },
                            testTag = if (isHl) "markup_custom_highlighter_color" else "markup_custom_pen_color",
                            size = 26.dp,
                            onClick = { showCustomColorPicker = true }
                        )
                        colors.forEach { argb ->
                            val selected = argb == activeColor
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable {
                                        if (isHl) onHighlighterColorChange(argb) else onPenColorChange(argb)
                                    }
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(Color(argb))
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                            shape = CircleShape
                                        )
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Freehand vs Straight toggle
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(glassCardColor(0.55f))
                                .padding(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StrokeShapeChip(
                                selected = !isStraight,
                                icon = Icons.Rounded.Gesture,
                                desc = if (isAr) "رسم حر" else "Freehand",
                                tag = if (isHl) "hl_mode_freehand" else "pen_mode_freehand",
                                onClick = {
                                    if (isHl) onHighlighterStraightModeChange(false)
                                    else onPenStraightModeChange(false)
                                }
                            )
                            StrokeShapeChip(
                                selected = isStraight,
                                icon = Icons.Rounded.HorizontalRule,
                                desc = if (isAr) "خط مستقيم" else "Straight line",
                                tag = if (isHl) "hl_mode_straight" else "pen_mode_straight",
                                onClick = {
                                    if (isHl) onHighlighterStraightModeChange(true)
                                    else onPenStraightModeChange(true)
                                }
                            )
                        }
                        widths.forEach { w ->
                            val selected = w == activeWidth
                            val dotSize = if (isHl) (10f + w * 0.35f).dp else (6f + w * 1.1f).dp
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable {
                                        if (isHl) onHighlighterWidthChange(w) else onPenWidthChange(w)
                                    }
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                            else Color.Transparent
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(dotSize.coerceAtMost(22.dp))
                                            .clip(CircleShape)
                                            .background(Color(activeColor).copy(alpha = activeOpacity.coerceIn(0.10f, 1f)))
                                    )
                                }
                            }
                        }
                    }

                    OpacitySliderRow(
                        label = strings.colorPickerOpacity,
                        value = activeOpacity,
                        valueRange = 0.10f..1f,
                        onValueChange = { nextAlpha ->
                            if (isHl) onHighlighterOpacityChange(nextAlpha) else onPenOpacityChange(nextAlpha)
                        },
                        tint = MaterialTheme.colorScheme.onSurface,
                        accentColor = MaterialTheme.colorScheme.primary,
                        sliderTag = if (isHl) "markup_highlighter_opacity_slider" else "markup_pen_opacity_slider",
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }
    }

    if (showCustomColorPicker && (activeTool == MarkupTool.PEN || activeTool == MarkupTool.HIGHLIGHTER)) {
        val isHl = activeTool == MarkupTool.HIGHLIGHTER
        CustomColorPickerDialog(
            title = if (isHl) {
                if (isAr) "لون تظليل مخصّص" else "Custom Highlighter Color"
            } else {
                if (isAr) "لون قلم مخصّص" else "Custom Pen Color"
            },
            initialColorArgb = if (isHl) highlighterColorArgb else penColorArgb,
            onColorSelected = { chosen ->
                if (isHl) onHighlighterColorChange(chosen) else onPenColorChange(chosen)
            },
            onDismiss = { showCustomColorPicker = false }
        )
    }
}

@Composable
private fun StrokeShapeChip(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    tag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(width = 34.dp, height = 28.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = desc,
            tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun DockToolButton(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        shape = CircleShape,
        modifier = Modifier.testTag(tag)
    ) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = icon,
                contentDescription = desc,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
