package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.reader.PdfLinkBox
import com.example.reader.PdfPageGeometry
import com.example.reader.PdfWordBox
import com.example.ui.components.glassSurface
import com.example.ui.i18n.LocalAppStrings
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Exact viewport math shared between PdfRenderer matrix tile rendering,
 * word selection highlights, and clickable hyperlink hit-testing.
 */
data class PdfViewportTransform(
    val pageLeft: Float,
    val pageTop: Float,
    val renderedWidth: Float,
    val renderedHeight: Float
) {
    fun toScreenRect(normLeft: Float, normTop: Float, normRight: Float, normBottom: Float): Rect {
        return Rect(
            left = pageLeft + normLeft * renderedWidth,
            top = pageTop + normTop * renderedHeight,
            right = pageLeft + normRight * renderedWidth,
            bottom = pageTop + normBottom * renderedHeight
        )
    }

    fun toNormalizedPoint(screenOffset: Offset): Offset? {
        if (renderedWidth <= 0f || renderedHeight <= 0f) return null
        val nx = (screenOffset.x - pageLeft) / renderedWidth
        val ny = (screenOffset.y - pageTop) / renderedHeight
        if (nx < -0.02f || nx > 1.02f || ny < -0.02f || ny > 1.02f) return null
        return Offset(nx.coerceIn(0f, 1f), ny.coerceIn(0f, 1f))
    }

    fun toNormalizedPointClamped(screenOffset: Offset): Offset? {
        if (renderedWidth <= 0f || renderedHeight <= 0f) return null
        val nx = ((screenOffset.x - pageLeft) / renderedWidth).coerceIn(0f, 1f)
        val ny = ((screenOffset.y - pageTop) / renderedHeight).coerceIn(0f, 1f)
        return Offset(nx, ny)
    }

    companion object {
        fun compute(
            viewportWidth: Float,
            viewportHeight: Float,
            pageWidthPt: Float,
            pageHeightPt: Float,
            scale: Float,
            offsetX: Float,
            offsetY: Float
        ): PdfViewportTransform {
            val safePageW = pageWidthPt.coerceAtLeast(1f)
            val safePageH = pageHeightPt.coerceAtLeast(1f)
            val fitScale = min(viewportWidth / safePageW, viewportHeight / safePageH)
            val baseLeft = (viewportWidth - safePageW * fitScale) / 2f
            val baseTop = (viewportHeight - safePageH * fitScale) / 2f
            val centerX = viewportWidth / 2f
            val centerY = viewportHeight / 2f
            val pageLeft = centerX + (baseLeft - centerX) * scale + offsetX
            val pageTop = centerY + (baseTop - centerY) * scale + offsetY
            return PdfViewportTransform(
                pageLeft = pageLeft,
                pageTop = pageTop,
                renderedWidth = safePageW * fitScale * scale,
                renderedHeight = safePageH * fitScale * scale
            )
        }

        fun clampOffset(
            viewportWidth: Float,
            viewportHeight: Float,
            pageWidthPt: Float,
            pageHeightPt: Float,
            scale: Float,
            rawOffsetX: Float,
            rawOffsetY: Float
        ): Offset {
            if (scale <= 1.02f || viewportWidth <= 0f || viewportHeight <= 0f) return Offset.Zero
            val safePageW = pageWidthPt.coerceAtLeast(1f)
            val safePageH = pageHeightPt.coerceAtLeast(1f)
            val fitScale = min(viewportWidth / safePageW, viewportHeight / safePageH)
            val scaledW = safePageW * fitScale * scale
            val scaledH = safePageH * fitScale * scale
            val maxX = max(0f, (scaledW - viewportWidth) / 2f + viewportWidth * 0.08f)
            val maxY = max(0f, (scaledH - viewportHeight) / 2f + viewportHeight * 0.08f)
            return Offset(
                x = rawOffsetX.coerceIn(-maxX, maxX),
                y = rawOffsetY.coerceIn(-maxY, maxY)
            )
        }
    }
}

internal fun findPdfWordAtNormalizedPoint(
    words: List<PdfWordBox>,
    normPoint: Offset,
    padX: Float = 0.012f,
    padY: Float = 0.010f
): PdfWordBox? {
    if (words.isEmpty()) return null
    // Exact box hit first
    words.firstOrNull { w ->
        normPoint.x in w.left..w.right && normPoint.y in w.top..w.bottom
    }?.let { return it }

    // Generous touch slop hit (nearest center)
    return words.filter { w ->
        normPoint.x in (w.left - padX)..(w.right + padX) &&
            normPoint.y in (w.top - padY)..(w.bottom + padY)
    }.minByOrNull { w ->
        val cx = (w.left + w.right) / 2f
        val cy = (w.top + w.bottom) / 2f
        val dx = normPoint.x - cx
        val dy = normPoint.y - cy
        dx * dx + dy * dy
    }
}

internal fun findNearestPdfWordForHandle(
    words: List<PdfWordBox>,
    normPoint: Offset
): PdfWordBox? {
    if (words.isEmpty()) return null
    // Prefer words on the same vertical band
    val sameLine = words.filter { normPoint.y in (it.top - 0.018f)..(it.bottom + 0.018f) }
    val candidates = if (sameLine.isNotEmpty()) sameLine else words
    return candidates.minByOrNull { w ->
        val cx = (w.left + w.right) / 2f
        val cy = (w.top + w.bottom) / 2f
        abs(normPoint.y - cy) * 4f + abs(normPoint.x - cx)
    }
}

internal fun findPdfLinkAtNormalizedPoint(
    links: List<PdfLinkBox>,
    normPoint: Offset,
    pad: Float = 0.008f
): PdfLinkBox? {
    return links.firstOrNull { link ->
        normPoint.x in (link.left - pad)..(link.right + pad) &&
            normPoint.y in (link.top - pad)..(link.bottom + pad)
    }
}

internal fun extractPdfSelectedText(
    words: List<PdfWordBox>,
    range: IntRange
): String {
    if (words.isEmpty() || range.isEmpty()) return ""
    val start = range.first.coerceIn(0, words.lastIndex)
    val end = range.last.coerceIn(0, words.lastIndex)
    val lo = min(start, end)
    val hi = max(start, end)
    val sb = StringBuilder()
    var prevLine = words[lo].lineIndex
    for (i in lo..hi) {
        val w = words[i]
        if (i > lo) {
            sb.append(if (w.lineIndex != prevLine) "\n" else " ")
        }
        sb.append(w.text)
        prevLine = w.lineIndex
    }
    return sb.toString().trim()
}

internal fun findPdfSearchWordIndices(
    words: List<PdfWordBox>,
    query: String
): List<IntRange> {
    val trimmed = com.example.reader.LanguageDetector.normalizeUnicode(query).trim()
    val hasShortScript = trimmed.any {
        com.example.reader.LanguageDetector.isArabicChar(it) ||
            Character.UnicodeScript.of(it.code) == Character.UnicodeScript.HAN ||
            Character.UnicodeScript.of(it.code) == Character.UnicodeScript.HIRAGANA ||
            Character.UnicodeScript.of(it.code) == Character.UnicodeScript.KATAKANA ||
            Character.UnicodeScript.of(it.code) == Character.UnicodeScript.HANGUL
    }
    if ((trimmed.length < 2 && !hasShortScript) || trimmed.isEmpty() || words.isEmpty()) return emptyList()

    fun searchOnText(wordTextMapper: (PdfWordBox) -> String, needle: String): List<IntRange> {
        if (needle.isEmpty()) return emptyList()
        val sb = StringBuilder()
        val spans = ArrayList<Triple<Int, Int, Int>>(words.size)
        var lastLine = words.first().lineIndex
        for (i in words.indices) {
            val w = words[i]
            if (i > 0) {
                sb.append(if (w.lineIndex != lastLine) '\n' else ' ')
            }
            val start = sb.length
            sb.append(wordTextMapper(w))
            val end = sb.length
            spans.add(Triple(start, end, i))
            lastLine = w.lineIndex
        }

        val fullText = sb.toString()
        val ranges = mutableListOf<IntRange>()
        var searchFrom = 0
        while (searchFrom < fullText.length) {
            val idx = fullText.indexOf(needle, startIndex = searchFrom, ignoreCase = true)
            if (idx < 0) break
            val matchEnd = idx + needle.length
            var firstWord = Int.MAX_VALUE
            var lastWord = -1
            for ((wStart, wEnd, wordIdx) in spans) {
                if (wEnd > idx && wStart < matchEnd) {
                    if (wordIdx < firstWord) firstWord = wordIdx
                    if (wordIdx > lastWord) lastWord = wordIdx
                } else if (wStart >= matchEnd) {
                    break
                }
            }
            if (lastWord >= firstWord) {
                ranges.add(firstWord..lastWord)
            }
            searchFrom = matchEnd.coerceAtLeast(idx + 1)
        }
        return ranges
    }

    val directMatches = searchOnText(
        wordTextMapper = { com.example.reader.LanguageDetector.normalizeUnicode(it.text) },
        needle = trimmed
    )
    if (directMatches.isNotEmpty()) return directMatches

    val foldedNeedle = com.example.reader.LanguageDetector.normalizeForSearch(trimmed)
    return searchOnText(
        wordTextMapper = { com.example.reader.LanguageDetector.normalizeForSearch(it.text) },
        needle = foldedNeedle
    )
}

internal fun mergeLineHighlightRects(
    words: List<PdfWordBox>,
    range: IntRange,
    transform: PdfViewportTransform
): List<Rect> {
    if (words.isEmpty() || range.isEmpty()) return emptyList()
    val lo = min(range.first, range.last).coerceIn(0, words.lastIndex)
    val hi = max(range.first, range.last).coerceIn(0, words.lastIndex)
    val rects = mutableListOf<Rect>()
    var curLine = words[lo].lineIndex
    var l = words[lo].left
    var t = words[lo].top
    var r = words[lo].right
    var b = words[lo].bottom

    for (i in (lo + 1)..hi) {
        val w = words[i]
        if (w.lineIndex == curLine) {
            l = min(l, w.left)
            t = min(t, w.top)
            r = max(r, w.right)
            b = max(b, w.bottom)
        } else {
            rects.add(transform.toScreenRect(l, t, r, b))
            curLine = w.lineIndex
            l = w.left; t = w.top; r = w.right; b = w.bottom
        }
    }
    rects.add(transform.toScreenRect(l, t, r, b))
    return rects
}

@Composable
fun PdfSearchHighlightOverlay(
    geometry: PdfPageGeometry,
    viewportSize: IntSize,
    transform: PdfViewportTransform,
    searchQuery: String,
    modifier: Modifier = Modifier
) {
    if (viewportSize.width <= 0 || viewportSize.height <= 0 || geometry.words.isEmpty() || searchQuery.isBlank()) return
    val ranges = findPdfSearchWordIndices(geometry.words, searchQuery)
    if (ranges.isEmpty()) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val padPx = 2.5.dp.toPx()
        val radius = 3.5.dp.toPx()
        val fillYellow = Color(0xFFFFEB3B).copy(alpha = 0.54f)
        val borderAmber = Color(0xFFF59E0B).copy(alpha = 0.80f)
        val borderStroke = Stroke(width = 1.dp.toPx())

        for (range in ranges) {
            val lineRects = mergeLineHighlightRects(geometry.words, range, transform)
            for (rect in lineRects) {
                val topLeft = Offset(rect.left - padPx, rect.top - padPx)
                val boxSize = Size(rect.width + padPx * 2f, rect.height + padPx * 2f)
                val cr = CornerRadius(radius, radius)
                drawRoundRect(
                    color = fillYellow,
                    topLeft = topLeft,
                    size = boxSize,
                    cornerRadius = cr
                )
                drawRoundRect(
                    color = borderAmber,
                    topLeft = topLeft,
                    size = boxSize,
                    cornerRadius = cr,
                    style = borderStroke
                )
            }
        }
    }
}

@Composable
fun PdfSelectionAndPopupOverlay(
    geometry: PdfPageGeometry,
    viewportSize: IntSize,
    transform: PdfViewportTransform,
    selectedRange: IntRange,
    onUpdateRange: (IntRange) -> Unit,
    onSelectAll: () -> Unit,
    onCopy: () -> Unit,
    onDefine: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (viewportSize.width <= 0 || viewportSize.height <= 0 || geometry.words.isEmpty()) return
    val density = LocalDensity.current
    val strings = LocalAppStrings.current
    val scheme = MaterialTheme.colorScheme
    val isDarkPaper = scheme.surface.luminance() < 0.5f
    val handleColor = if (isDarkPaper) Color(0xFF60A5FA) else Color(0xFF2563EB)
    val highlightColor = if (isDarkPaper) Color(0xFF3B82F6).copy(alpha = 0.34f) else Color(0xFF2563EB).copy(alpha = 0.26f)
    val handleBorderColor = scheme.surface
    val lineRects = mergeLineHighlightRects(geometry.words, selectedRange, transform)
    if (lineRects.isEmpty()) return

    val lo = min(selectedRange.first, selectedRange.last).coerceIn(0, geometry.words.lastIndex)
    val hi = max(selectedRange.first, selectedRange.last).coerceIn(0, geometry.words.lastIndex)
    val startWordRect = transform.toScreenRect(
        geometry.words[lo].left,
        geometry.words[lo].top,
        geometry.words[lo].right,
        geometry.words[lo].bottom
    )
    val endWordRect = transform.toScreenRect(
        geometry.words[hi].left,
        geometry.words[hi].top,
        geometry.words[hi].right,
        geometry.words[hi].bottom
    )

    val latestGeometry by rememberUpdatedState(geometry)
    val latestTransform by rememberUpdatedState(transform)
    val latestRange by rememberUpdatedState(selectedRange)
    val latestOnUpdateRange by rememberUpdatedState(onUpdateRange)
    val latestStartRect by rememberUpdatedState(startWordRect)
    val latestEndRect by rememberUpdatedState(endWordRect)

    Box(modifier = modifier.fillMaxSize()) {
        // 1. In-place translucent paper-tone adaptive selection highlight over the PDF words
        Canvas(modifier = Modifier.fillMaxSize()) {
            val padPx = 2.dp.toPx()
            val radius = 3.dp.toPx()
            for (rect in lineRects) {
                drawRoundRect(
                    color = highlightColor,
                    topLeft = Offset(rect.left - padPx, rect.top - padPx),
                    size = Size(rect.width + padPx * 2f, rect.height + padPx * 2f),
                    cornerRadius = CornerRadius(radius, radius)
                )
            }
            // Start caret line
            drawLine(
                color = handleColor,
                start = Offset(startWordRect.left, startWordRect.top),
                end = Offset(startWordRect.left, startWordRect.bottom),
                strokeWidth = 2.2.dp.toPx()
            )
            // End caret line
            drawLine(
                color = handleColor,
                start = Offset(endWordRect.right, endWordRect.top),
                end = Offset(endWordRect.right, endWordRect.bottom),
                strokeWidth = 2.2.dp.toPx()
            )
        }

        // 2. Draggable teardrop START handle (immediate down consume + stable key so drag never cancels)
        val handleSizeDp = 56.dp
        val handleTipOffsetX = with(density) { (handleSizeDp / 2f).roundToPx() }
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (startWordRect.left - handleTipOffsetX).roundToInt(),
                        y = startWordRect.bottom.roundToInt() - 4
                    )
                }
                .size(handleSizeDp)
                .pointerInput(geometry.pageIndex, "start_handle") {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        val anchorWordIndex = max(latestRange.first, latestRange.last)
                            .coerceIn(0, latestGeometry.words.lastIndex)
                        var currentAnchor = Offset(latestStartRect.left, latestStartRect.center.y)

                        while (true) {
                            val event = awaitPointerEvent()
                            val pointer = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                                ?: break
                            if (!pointer.pressed) {
                                pointer.consume()
                                break
                            }
                            val delta = pointer.positionChange()
                            pointer.consume()
                            if (delta != Offset.Zero) {
                                currentAnchor += delta
                                val norm = latestTransform.toNormalizedPointClamped(currentAnchor) ?: continue
                                val word = findNearestPdfWordForHandle(latestGeometry.words, norm) ?: continue
                                val newLo = min(word.index, anchorWordIndex)
                                val newHi = max(word.index, anchorWordIndex)
                                latestOnUpdateRange(newLo..newHi)
                            }
                        }
                    }
                }
                .zIndex(5f)
                .testTag("pdf_selection_start_handle"),
            contentAlignment = Alignment.TopCenter
        ) {
            Canvas(modifier = Modifier.size(20.dp)) {
                val path = Path().apply {
                    moveTo(size.width, 0f)
                    lineTo(size.width * 0.4f, 0f)
                    cubicTo(0f, 0f, 0f, size.height, size.width * 0.55f, size.height)
                    cubicTo(size.width, size.height, size.width, size.height * 0.45f, size.width, 0f)
                    close()
                }
                drawPath(path, color = handleColor)
                drawPath(path, color = handleBorderColor.copy(alpha = 0.85f), style = Stroke(width = 1.4.dp.toPx()))
            }
        }

        // 3. Draggable teardrop END handle
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (endWordRect.right - handleTipOffsetX).roundToInt(),
                        y = endWordRect.bottom.roundToInt() - 4
                    )
                }
                .size(handleSizeDp)
                .pointerInput(geometry.pageIndex, "end_handle") {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        val anchorWordIndex = min(latestRange.first, latestRange.last)
                            .coerceIn(0, latestGeometry.words.lastIndex)
                        var currentAnchor = Offset(latestEndRect.right, latestEndRect.center.y)

                        while (true) {
                            val event = awaitPointerEvent()
                            val pointer = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                                ?: break
                            if (!pointer.pressed) {
                                pointer.consume()
                                break
                            }
                            val delta = pointer.positionChange()
                            pointer.consume()
                            if (delta != Offset.Zero) {
                                currentAnchor += delta
                                val norm = latestTransform.toNormalizedPointClamped(currentAnchor) ?: continue
                                val word = findNearestPdfWordForHandle(latestGeometry.words, norm) ?: continue
                                val newLo = min(anchorWordIndex, word.index)
                                val newHi = max(anchorWordIndex, word.index)
                                latestOnUpdateRange(newLo..newHi)
                            }
                        }
                    }
                }
                .zIndex(5f)
                .testTag("pdf_selection_end_handle"),
            contentAlignment = Alignment.TopCenter
        ) {
            Canvas(modifier = Modifier.size(20.dp)) {
                val path = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(size.width * 0.6f, 0f)
                    cubicTo(size.width, 0f, size.width, size.height, size.width * 0.45f, size.height)
                    cubicTo(0f, size.height, 0f, size.height * 0.45f, 0f, 0f)
                    close()
                }
                drawPath(path, color = handleColor)
                drawPath(path, color = handleBorderColor.copy(alpha = 0.85f), style = Stroke(width = 1.4.dp.toPx()))
            }
        }

        // 4. Floating modern frosted-glass 3-option popup matching reader paper tone
        val topMost = lineRects.minOf { it.top }
        val bottomMost = lineRects.maxOf { it.bottom }
        val midX = (lineRects.first().left + lineRects.last().right) / 2f
        val popupEstWidthPx = with(density) { 294.dp.roundToPx() }
        val popupEstHeightPx = with(density) { 54.dp.roundToPx() }
        val marginPx = with(density) { 12.dp.roundToPx() }
        val topSafePx = with(density) { 78.dp.roundToPx() }
        val bottomSafePx = with(density) { 76.dp.roundToPx() }

        val targetY = if (topMost - popupEstHeightPx - marginPx >= topSafePx) {
            (topMost - popupEstHeightPx - marginPx).roundToInt()
        } else {
            (bottomMost + with(density) { 28.dp.roundToPx() })
                .roundToInt()
                .coerceAtMost((viewportSize.height - popupEstHeightPx - bottomSafePx).coerceAtLeast(topSafePx))
        }
        val targetX = (midX - popupEstWidthPx / 2f)
            .roundToInt()
            .coerceIn(marginPx, (viewportSize.width - popupEstWidthPx - marginPx).coerceAtLeast(marginPx))

        val popupShape = RoundedCornerShape(26.dp)
        Box(
            modifier = Modifier
                .offset { IntOffset(targetX, targetY) }
                .zIndex(7f)
                .glassSurface(
                    shape = popupShape,
                    elevation = 16.dp,
                    topAlpha = 0.78f,
                    bottomAlpha = 0.62f
                )
                .testTag("pdf_selection_popup")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                PopupActionButton(
                    label = strings.actionSelectAll,
                    icon = Icons.Rounded.SelectAll,
                    onClick = onSelectAll,
                    testTag = "pdf_popup_select_all"
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(22.dp)
                        .background(scheme.outlineVariant.copy(alpha = 0.55f))
                )
                PopupActionButton(
                    label = strings.actionCopy,
                    icon = Icons.Rounded.ContentCopy,
                    onClick = onCopy,
                    testTag = "pdf_popup_copy"
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(22.dp)
                        .background(scheme.outlineVariant.copy(alpha = 0.55f))
                )
                PopupActionButton(
                    label = strings.actionDefine,
                    icon = Icons.Rounded.MenuBook,
                    accent = true,
                    onClick = onDefine,
                    testTag = "pdf_popup_define"
                )
            }
        }
    }
}

@Composable
private fun PopupActionButton(
    label: String,
    icon: ImageVector,
    accent: Boolean = false,
    onClick: () -> Unit,
    testTag: String
) {
    val contentTint = if (accent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentTint,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (accent) FontWeight.Bold else FontWeight.Medium
            ),
            color = contentTint,
            maxLines = 1
        )
    }
}
