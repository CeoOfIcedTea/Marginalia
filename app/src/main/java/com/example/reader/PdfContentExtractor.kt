package com.example.reader

import android.content.Context
import android.net.Uri
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.interactive.action.PDActionGoTo
import com.tom_roush.pdfbox.pdmodel.interactive.action.PDActionURI
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationLink
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.destination.PDDestination
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.destination.PDNamedDestination
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.destination.PDPageDestination
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineNode
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import java.io.Closeable
import java.io.InputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * A single selectable word positioned in normalized [0..1] top-left page coordinates,
 * matching the exact rendered output of Android's PdfRenderer.
 */
data class PdfWordBox(
    val index: Int,
    val text: String,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val lineIndex: Int
)

/**
 * A clickable hyperlink region (external URL, mailto, or internal PDF page target)
 * positioned in normalized [0..1] top-left page coordinates.
 */
data class PdfLinkBox(
    val target: String,
    val isExternal: Boolean,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

/**
 * Word-level selection geometry and clickable links for one PDF page.
 * Lets the viewer render real PDF pages via PdfRenderer while supporting
 * native Adobe-style long-press word selection, dragging handles, Copy/Select All/Define,
 * and clickable hyperlinks directly on top of the actual PDF page.
 */
data class PdfPageGeometry(
    val pageIndex: Int,
    val pageWidthPt: Float,
    val pageHeightPt: Float,
    val words: List<PdfWordBox>,
    val links: List<PdfLinkBox>,
    val chapterTitle: String,
    val fullText: String,
    val detectedLanguage: LanguageDetectionResult = LanguageDetector.detectLanguage(fullText)
)

/**
 * Keeps a single PDFBox PDDocument open for fast, lazy per-page word/link geometry extraction
 * without slowing down initial PDF open or converting PDFs into plain text.
 */
class PdfGeometrySession(
    private val document: PDDocument,
    val chapterJumps: List<ChapterJump>,
    private val titleByPage: List<String>
) : Closeable {
    private val lock = Any()
    private val cache = ConcurrentHashMap<Int, PdfPageGeometry>()

    val pageCount: Int
        get() = document.numberOfPages

    fun getCachedPageGeometry(pageIndex: Int): PdfPageGeometry? = cache[pageIndex]

    fun getPageGeometry(pageIndex: Int): PdfPageGeometry? {
        cache[pageIndex]?.let { return it }
        synchronized(lock) {
            cache[pageIndex]?.let { return it }
            if (pageIndex < 0 || pageIndex >= document.numberOfPages) return null
            val geom = runCatching {
                PdfContentExtractor.extractPageGeometry(
                    doc = document,
                    pageIndex = pageIndex,
                    chapterTitle = titleByPage.getOrElse(pageIndex) { "" }
                )
            }.getOrNull()
            if (geom != null) {
                cache[pageIndex] = geom
            }
            return geom
        }
    }

    @Volatile
    private var cachedDocLanguage: LanguageDetectionResult? = null

    fun detectDocumentLanguage(): LanguageDetectionResult {
        cachedDocLanguage?.let { return it }
        val total = document.numberOfPages
        val samples = mutableListOf<String>()
        var p = 0
        while (p < total && samples.size < 6) {
            val geom = getPageGeometry(p)
            if (geom != null && geom.fullText.length >= 20) {
                samples.add(geom.fullText)
            }
            p++
        }
        val result = LanguageDetector.detectDocumentLanguage(samples)
        if (samples.isNotEmpty()) {
            cachedDocLanguage = result
        }
        return result
    }

    fun searchText(query: String, maxMatches: Int = 40): List<SearchMatch> {
        val q = LanguageDetector.cleanExtractedText(query).trim()
        val minChars = if (q.any { LanguageDetector.isArabicChar(it) || it.code in 0x4E00..0x9FFF || it.code in 0x3040..0x30FF || it.code in 0xAC00..0xD7AF }) 1 else 2
        if (q.length < minChars) return emptyList()
        val matches = mutableListOf<SearchMatch>()
        val total = document.numberOfPages
        for (pageIndex in 0 until total) {
            val geom = getPageGeometry(pageIndex) ?: continue
            val text = geom.fullText
            if (text.isEmpty()) continue
            var matchStart = text.indexOf(q, ignoreCase = true)
            var matchLen = q.length
            if (matchStart < 0) {
                val range = LanguageDetector.findNormalizedMatchRange(text, q)
                if (range != null) {
                    matchStart = range.first
                    matchLen = (range.last - range.first + 1).coerceAtLeast(1)
                }
            }
            if (matchStart >= 0) {
                val start = (matchStart - 35).coerceAtLeast(0)
                val end = (matchStart + matchLen + 65).coerceAtMost(text.length)
                val snippet = (if (start > 0) "…" else "") +
                    text.substring(start, end).replace('\n', ' ') +
                    (if (end < text.length) "…" else "")
                matches.add(SearchMatch(pageIndex, geom.chapterTitle.ifBlank { "Page ${pageIndex + 1}" }, snippet))
                if (matches.size >= maxMatches) break
            }
        }
        return matches
    }

    override fun close() {
        synchronized(lock) {
            runCatching { document.close() }
        }
    }
}

object PdfContentExtractor {
    private val initialized = AtomicBoolean(false)

    private fun ensureInit(context: Context) {
        if (initialized.compareAndSet(false, true)) {
            runCatching { PDFBoxResourceLoader.init(context.applicationContext) }
        }
    }

    fun openSession(context: Context, uri: Uri, fallbackTitle: String): PdfGeometrySession? {
        ensureInit(context)
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                openSessionFromStream(stream, fallbackTitle)
            }
        }.getOrNull()
    }

    internal fun openSessionFromStream(inputStream: InputStream, fallbackTitle: String): PdfGeometrySession {
        val doc = PDDocument.load(inputStream)
        val totalPages = doc.numberOfPages
        val chapterJumps = mutableListOf<ChapterJump>()
        val outline = runCatching { doc.documentCatalog?.documentOutline }.getOrNull()
        if (outline != null) {
            collectOutlineItems(doc, outline, chapterJumps, depth = 0)
        }
        val sortedJumps = chapterJumps
            .distinctBy { "${it.title}_${it.startPageIndex}" }
            .sortedBy { it.startPageIndex }

        val titleByPage = ArrayList<String>(totalPages)
        var activeTitle = fallbackTitle
        var jumpCursor = 0
        for (p in 0 until totalPages) {
            while (jumpCursor < sortedJumps.size && sortedJumps[jumpCursor].startPageIndex <= p) {
                activeTitle = sortedJumps[jumpCursor].title
                jumpCursor++
            }
            titleByPage.add(activeTitle)
        }

        val finalJumps = if (sortedJumps.isNotEmpty()) sortedJumps else emptyList()
        return PdfGeometrySession(doc, finalJumps, titleByPage)
    }

    internal fun extractPageGeometry(
        doc: PDDocument,
        pageIndex: Int,
        chapterTitle: String
    ): PdfPageGeometry {
        val page = doc.getPage(pageIndex)
        val cropBox = page.cropBox ?: page.mediaBox
        val mediaBox = page.mediaBox ?: cropBox
        val rotation = ((page.rotation % 360) + 360) % 360

        val isQuarterTurn = rotation == 90 || rotation == 270
        val rotCropW = (if (isQuarterTurn) cropBox.height else cropBox.width).coerceAtLeast(1f)
        val rotCropH = (if (isQuarterTurn) cropBox.width else cropBox.height).coerceAtLeast(1f)

        // Offset of cropBox inside mediaBox in rotated top-left coordinates
        val cropOffsetX = if (isQuarterTurn) 0f else (cropBox.lowerLeftX - mediaBox.lowerLeftX)
        val cropOffsetY = if (isQuarterTurn) 0f else (mediaBox.upperRightY - cropBox.upperRightY)

        // 1. Collect exact word bounding boxes in normalized [0..1] top-left page coords
        val rawWords = mutableListOf<PdfWordBox>()
        var currentLineIndex = 0
        var lastLineBaselineY = Float.NaN
        var lastLineHeight = 10f

        val wordStripper = object : PDFTextStripper() {
            init {
                sortByPosition = true
                startPage = pageIndex + 1
                endPage = pageIndex + 1
            }

            override fun writeString(text: String?, textPositions: MutableList<TextPosition>?) {
                if (textPositions.isNullOrEmpty()) return
                val wordClusters = mutableListOf<Pair<String, Float>>()
                var pendingLeadingCombining = ""
                var minX = Float.MAX_VALUE
                var maxX = -Float.MAX_VALUE
                var minY = Float.MAX_VALUE
                var maxY = -Float.MAX_VALUE
                var baselineY = Float.NaN
                var glyphH = 0f

                fun flushWord() {
                    if (wordClusters.isNotEmpty() && minX < maxX && minY < maxY) {
                        val rawJoined = buildString {
                            wordClusters.forEach { append(it.first) }
                        }
                        val containsRtl = rawJoined.any { LanguageDetector.isRtlChar(it) }
                        // If a PDF encodes an RTL word's TextPositions visually left-to-right (increasing x),
                        // reverse cluster order while keeping multi-char ligature clusters (e.g. "لا") intact
                        // so the extracted Arabic text is in true logical reading order.
                        val orderedText = if (containsRtl && wordClusters.size > 1) {
                            val firstBaseX = wordClusters.first().second
                            val lastBaseX = wordClusters.last().second
                            if (lastBaseX > firstBaseX + 0.5f) {
                                buildString {
                                    for (i in wordClusters.indices.reversed()) {
                                        val cluster = wordClusters[i].first
                                        append(
                                            if (cluster.length == 1) mirrorBracketChar(cluster[0]) else cluster
                                        )
                                    }
                                }
                            } else {
                                rawJoined
                            }
                        } else {
                            rawJoined
                        }
                        val wordText = LanguageDetector.cleanExtractedText(orderedText).trim()
                        if (wordText.isNotEmpty()) {
                            if (!lastLineBaselineY.isNaN() && !baselineY.isNaN()) {
                                val verticalGap = abs(baselineY - lastLineBaselineY)
                                val threshold = max(lastLineHeight, glyphH).coerceAtLeast(6f) * 0.55f
                                if (verticalGap > threshold) {
                                    currentLineIndex++
                                }
                            }
                            if (!baselineY.isNaN()) {
                                lastLineBaselineY = baselineY
                                lastLineHeight = glyphH.coerceAtLeast(6f)
                            }
                            val nLeft = ((minX - cropOffsetX) / rotCropW).coerceIn(0f, 1f)
                            val nTop = ((minY - cropOffsetY) / rotCropH).coerceIn(0f, 1f)
                            val nRight = ((maxX - cropOffsetX) / rotCropW).coerceIn(0f, 1f)
                            val nBottom = ((maxY - cropOffsetY) / rotCropH).coerceIn(0f, 1f)
                            if (nRight > nLeft && nBottom > nTop) {
                                rawWords.add(
                                    PdfWordBox(
                                        index = rawWords.size,
                                        text = wordText,
                                        left = nLeft,
                                        top = nTop,
                                        right = nRight,
                                        bottom = nBottom,
                                        lineIndex = currentLineIndex
                                    )
                                )
                            }
                        }
                    }
                    wordClusters.clear()
                    pendingLeadingCombining = ""
                    minX = Float.MAX_VALUE
                    maxX = -Float.MAX_VALUE
                    minY = Float.MAX_VALUE
                    maxY = -Float.MAX_VALUE
                    baselineY = Float.NaN
                    glyphH = 0f
                }

                for (pos in textPositions) {
                    val chStr = pos.unicode ?: continue
                    if (chStr.isEmpty() || chStr == "\u0000") {
                        flushWord()
                        continue
                    }
                    // Ignore pure BiDi/invisible formatting marks (RLM, LRM, ZWJ, ZWNJ, ALM, BOM)
                    // without breaking Arabic words apart.
                    val visibleStr = LanguageDetector.stripBidiAndInvisibleControls(chStr)
                    if (visibleStr.isEmpty()) continue

                    if (visibleStr.all { LanguageDetector.isUnicodeSpaceSeparator(it) }) {
                        flushWord()
                        continue
                    }
                    val normalizedCluster = LanguageDetector.normalizeUnicode(visibleStr)
                    val isPureCombining = normalizedCluster.isNotEmpty() &&
                        normalizedCluster.all { LanguageDetector.isCombiningMark(it) }

                    val x = pos.xDirAdj
                    val w = pos.widthDirAdj.coerceAtLeast(0.5f)
                    val h = pos.heightDir.coerceAtLeast(2f)
                    val yBase = pos.yDirAdj
                    val yTop = yBase - h * 1.05f
                    val yBot = yBase + h * 0.25f

                    if (isPureCombining) {
                        // Attach Arabic tashkeel / combining diacritics onto the base glyph cluster.
                        if (wordClusters.isNotEmpty()) {
                            val prev = wordClusters.last()
                            val markCenter = x + w * 0.5f
                            if (abs(markCenter - prev.second) <= max(h * 1.2f, 8f)) {
                                wordClusters[wordClusters.lastIndex] = (prev.first + normalizedCluster) to prev.second
                                minY = min(minY, yTop)
                                maxY = max(maxY, yBot)
                                continue
                            }
                        }
                        // If PDFBox placed the diacritic slightly ahead of its base glyph in visual X order,
                        // keep it buffered so it attaches cleanly onto the following Arabic base letter.
                        pendingLeadingCombining += normalizedCluster
                        continue
                    }

                    // Split words on genuine horizontal gaps in EITHER LTR or RTL direction.
                    // Arabic cursive fonts with non-connecting letters (ا د ذ ر ز و) have slightly wider
                    // internal glyph gaps, so use a slightly more forgiving threshold when Arabic is involved.
                    if (wordClusters.isNotEmpty() && maxX > -Float.MAX_VALUE) {
                        val horizontalGap = maxOf(0f, x - maxX, minX - (x + w))
                        val isArabicContext = normalizedCluster.any { LanguageDetector.isArabicChar(it) } ||
                            wordClusters.last().first.any { LanguageDetector.isArabicChar(it) }
                        val safeSpaceWidth = pos.widthOfSpace.takeIf { it > 0.5f && it < h * 3f } ?: (h * 0.65f)
                        val spaceThreshold = if (isArabicContext) {
                            max(safeSpaceWidth * 0.52f, h * 0.40f)
                        } else {
                            max(safeSpaceWidth * 0.45f, h * 0.28f)
                        }
                        val verticalLineJump = !baselineY.isNaN() && abs(yBase - baselineY) > h * 0.75f
                        if (horizontalGap > spaceThreshold || verticalLineJump) {
                            flushWord()
                        }
                    }

                    val combinedCluster = if (pendingLeadingCombining.isNotEmpty()) {
                        val merged = normalizedCluster + pendingLeadingCombining
                        pendingLeadingCombining = ""
                        merged
                    } else {
                        normalizedCluster
                    }
                    wordClusters.add(combinedCluster to (x + w * 0.5f))
                    minX = min(minX, x)
                    maxX = max(maxX, x + w)
                    minY = min(minY, yTop)
                    maxY = max(maxY, yBot)
                    baselineY = yBase
                    glyphH = max(glyphH, h)
                }
                flushWord()
            }
        }
        runCatching { wordStripper.getText(doc) }
        val orderedWords = reorderLineWordsForReadingOrder(rawWords)

        // 2. Collect embedded PDF link annotations (URI + internal GoTo destinations)
        val links = mutableListOf<PdfLinkBox>()
        val annotations = runCatching { page.annotations }.getOrNull().orEmpty()
        for (ann in annotations) {
            if (ann !is PDAnnotationLink) continue
            val target = resolveLinkTarget(doc, ann) ?: continue
            val rect = ann.rectangle ?: continue
            val box = mapPdfRectToNormalizedTopLeft(rect, cropBox, rotation) ?: continue
            val isExternal = isExternalTarget(target)
            links.add(
                PdfLinkBox(
                    target = if (isExternal) normalizeExternalTarget(target) else target,
                    isExternal = isExternal,
                    left = box.left,
                    top = box.top,
                    right = box.right,
                    bottom = box.bottom
                )
            )
        }

        // 3. Also detect plain-text hyperlinks (https://, http://, www., mailto:, email) right inside word boxes
        val detectedTextLinks = detectLinksInWordBoxes(orderedWords)
        for (dLink in detectedTextLinks) {
            val overlapsExisting = links.any { ex ->
                ex.left < dLink.right && dLink.left < ex.right && ex.top < dLink.bottom && dLink.top < ex.bottom
            }
            if (!overlapsExisting) {
                links.add(dLink)
            }
        }

        val fullText = buildFullTextFromWords(orderedWords)
        val detectedLanguage = LanguageDetector.detectLanguage(fullText)
        return PdfPageGeometry(
            pageIndex = pageIndex,
            pageWidthPt = rotCropW,
            pageHeightPt = rotCropH,
            words = orderedWords,
            links = links,
            chapterTitle = chapterTitle,
            fullText = fullText,
            detectedLanguage = detectedLanguage
        )
    }

    private fun mirrorBracketChar(ch: Char): Char = when (ch) {
        '(' -> ')'
        ')' -> '('
        '[' -> ']'
        ']' -> '['
        '{' -> '}'
        '}' -> '{'
        '<' -> '>'
        '>' -> '<'
        '«' -> '»'
        '»' -> '«'
        else -> ch
    }

    /**
     * PDFBox with sortByPosition = true emits words left-to-right even on Arabic/RTL lines.
     * Reorders words on RTL-dominant lines right-to-left while keeping contiguous embedded
     * LTR/numeric runs (such as "2024", "Chapter 3", or URLs) in natural left-to-right order.
     */
    internal fun reorderLineWordsForReadingOrder(words: List<PdfWordBox>): List<PdfWordBox> {
        if (words.size <= 1) return words
        val grouped = words.groupBy { it.lineIndex }
        val result = ArrayList<PdfWordBox>(words.size)

        for (lineWords in grouped.values) {
            if (lineWords.size <= 1) {
                val w = lineWords.first()
                result.add(w.copy(index = result.size))
                continue
            }
            var rtlLetters = 0
            var latinLetters = 0
            for (w in lineWords) {
                for (ch in w.text) {
                    if (!ch.isLetter()) continue
                    if (LanguageDetector.isRtlChar(ch)) rtlLetters++
                    else if (Character.UnicodeScript.of(ch.code) == Character.UnicodeScript.LATIN) latinLetters++
                }
            }
            val isRtlLine = rtlLetters >= 2 && rtlLetters >= latinLetters * 0.40f
            if (!isRtlLine) {
                for (w in lineWords) {
                    result.add(w.copy(index = result.size))
                }
                continue
            }

            // Sort rightmost to leftmost for the base RTL sentence direction
            val rtlSorted = lineWords.sortedByDescending { (it.left + it.right) * 0.5f }
            val reordered = ArrayList<PdfWordBox>(rtlSorted.size)
            var i = 0
            while (i < rtlSorted.size) {
                val w = rtlSorted[i]
                val hasRtl = w.text.any { LanguageDetector.isRtlChar(it) }
                val hasLatinOrDigit = w.text.any {
                    Character.UnicodeScript.of(it.code) == Character.UnicodeScript.LATIN || it.isDigit()
                }
                if (!hasRtl && hasLatinOrDigit) {
                    // Collect contiguous embedded LTR/numeric tokens and emit them left-to-right
                    val runStart = i
                    while (i < rtlSorted.size) {
                        val cw = rtlSorted[i]
                        val cwHasRtl = cw.text.any { LanguageDetector.isRtlChar(it) }
                        val cwHasLtrOrNum = cw.text.any {
                            Character.UnicodeScript.of(it.code) == Character.UnicodeScript.LATIN || it.isDigit()
                        }
                        if (!cwHasRtl && cwHasLtrOrNum) i++ else break
                    }
                    if (i - runStart > 1) {
                        for (k in (i - 1) downTo runStart) {
                            reordered.add(rtlSorted[k])
                        }
                    } else {
                        reordered.add(rtlSorted[runStart])
                    }
                } else {
                    reordered.add(w)
                    i++
                }
            }
            for (w in reordered) {
                result.add(w.copy(index = result.size))
            }
        }
        return result
    }

    internal data class NormalizedRect(
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float
    )

    internal fun mapPdfRectToNormalizedTopLeft(
        rect: PDRectangle,
        cropBox: PDRectangle,
        rotationDeg: Int
    ): NormalizedRect? {
        val cw = cropBox.width.coerceAtLeast(1f)
        val ch = cropBox.height.coerceAtLeast(1f)

        val rawLeft = ((rect.lowerLeftX - cropBox.lowerLeftX) / cw).coerceIn(0f, 1f)
        val rawRight = ((rect.upperRightX - cropBox.lowerLeftX) / cw).coerceIn(0f, 1f)
        val rawTop = (1f - (rect.upperRightY - cropBox.lowerLeftY) / ch).coerceIn(0f, 1f)
        val rawBottom = (1f - (rect.lowerLeftY - cropBox.lowerLeftY) / ch).coerceIn(0f, 1f)

        val (l, t, r, b) = when (((rotationDeg % 360) + 360) % 360) {
            90 -> arrayOf(1f - rawBottom, rawLeft, 1f - rawTop, rawRight)
            180 -> arrayOf(1f - rawRight, 1f - rawBottom, 1f - rawLeft, 1f - rawTop)
            270 -> arrayOf(rawTop, 1f - rawRight, rawBottom, 1f - rawLeft)
            else -> arrayOf(rawLeft, rawTop, rawRight, rawBottom)
        }
        return if (r > l && b > t) NormalizedRect(l, t, r, b) else null
    }

    internal fun detectLinksInWordBoxes(words: List<PdfWordBox>): List<PdfLinkBox> {
        val result = mutableListOf<PdfLinkBox>()
        val urlRegex = Regex("""(?:https?://|mailto:)[^\s<>"'\[\]{}]+""", RegexOption.IGNORE_CASE)
        val wwwRegex = Regex("""^www\.[A-Za-z0-9-]+(?:\.[A-Za-z0-9-]+)+(?:[/#?][^\s<>"'\[\]{}]*)?$""", RegexOption.IGNORE_CASE)
        val emailRegex = Regex("""^[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}$""")

        for (w in words) {
            val cleaned = trimTrailingPunctuation(w.text)
            if (cleaned.length < 4) continue
            val urlMatch = urlRegex.find(cleaned)
            val rawTarget = when {
                urlMatch != null -> trimTrailingPunctuation(urlMatch.value)
                wwwRegex.matches(cleaned) -> "https://$cleaned"
                emailRegex.matches(cleaned) -> "mailto:$cleaned"
                else -> null
            } ?: continue
            result.add(
                PdfLinkBox(
                    target = rawTarget,
                    isExternal = true,
                    left = w.left,
                    top = w.top,
                    right = w.right,
                    bottom = w.bottom
                )
            )
        }
        return result
    }

    private fun trimTrailingPunctuation(raw: String): String {
        var end = raw.length
        while (end > 0) {
            val ch = raw[end - 1]
            if (ch == '.' || ch == ',' || ch == ';' || ch == ':' || ch == '!' || ch == '?' ||
                ch == ')' || ch == ']' || ch == '}' || ch == '\'' || ch == '"' ||
                ch == '،' || ch == '؛' || ch == '؟' || ch == '»' || ch == '«' || ch == '。' || ch == '、'
            ) {
                if (ch == ')' && raw.substring(0, end).count { it == '(' } >= raw.substring(0, end).count { it == ')' }) {
                    break
                }
                end--
            } else {
                break
            }
        }
        return raw.substring(0, end)
    }

    internal fun isExternalTarget(target: String): Boolean {
        val lower = target.trim().lowercase()
        return lower.startsWith("http://") || lower.startsWith("https://") ||
            lower.startsWith("mailto:") || lower.startsWith("tel:") ||
            lower.startsWith("www.") ||
            Regex("""^[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}$""").matches(target.trim())
    }

    internal fun normalizeExternalTarget(target: String): String {
        val trimmed = target.trim()
        val lower = trimmed.lowercase()
        return when {
            lower.startsWith("http://") || lower.startsWith("https://") ||
                lower.startsWith("mailto:") || lower.startsWith("tel:") -> trimmed
            lower.startsWith("www.") -> "https://$trimmed"
            Regex("""^[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}$""").matches(trimmed) -> "mailto:$trimmed"
            else -> trimmed
        }
    }

    internal fun buildFullTextFromWords(words: List<PdfWordBox>): String {
        if (words.isEmpty()) return ""
        val sb = StringBuilder()
        var lastLine = words.first().lineIndex
        for (i in words.indices) {
            val w = words[i]
            if (i > 0) {
                if (w.lineIndex != lastLine) {
                    sb.append('\n')
                } else {
                    sb.append(' ')
                }
            }
            sb.append(w.text)
            lastLine = w.lineIndex
        }
        return sb.toString()
    }

    private fun collectOutlineItems(
        doc: PDDocument,
        node: PDOutlineNode,
        out: MutableList<ChapterJump>,
        depth: Int
    ) {
        if (depth > 3 || out.size >= 150) return
        var item: PDOutlineItem? = runCatching { node.firstChild }.getOrNull()
        while (item != null && out.size < 150) {
            val title = LanguageDetector.cleanExtractedText(item.title.orEmpty()).trim()
            val pageIdx = resolveOutlinePageIndex(doc, item)
            if (title.isNotBlank() && pageIdx != null && pageIdx in 0 until doc.numberOfPages) {
                val prefix = if (depth > 0) "  ".repeat(depth) else ""
                out.add(ChapterJump(title = "$prefix$title", startPageIndex = pageIdx))
            }
            if (item.hasChildren()) {
                collectOutlineItems(doc, item, out, depth + 1)
            }
            item = runCatching { item.nextSibling }.getOrNull()
        }
    }

    private fun resolveOutlinePageIndex(doc: PDDocument, item: PDOutlineItem): Int? {
        return runCatching {
            val dest = item.destination ?: (item.action as? PDActionGoTo)?.destination
            resolveDestinationPageIndex(doc, dest)
        }.getOrNull()
    }

    private fun resolveDestinationPageIndex(doc: PDDocument, rawDest: PDDestination?): Int? {
        if (rawDest == null) return null
        val dest: PDDestination = when (rawDest) {
            is PDNamedDestination -> runCatching {
                doc.documentCatalog?.findNamedDestinationPage(rawDest)
            }.getOrNull() ?: return null
            else -> rawDest
        }
        if (dest is PDPageDestination) {
            val page = dest.page
            if (page != null) {
                val idx = doc.pages.indexOf(page)
                if (idx >= 0) return idx
            }
            val pageNum = dest.pageNumber
            if (pageNum >= 0 && pageNum < doc.numberOfPages) return pageNum
        }
        return null
    }

    private fun resolveLinkTarget(doc: PDDocument, link: PDAnnotationLink): String? {
        val action = runCatching { link.action }.getOrNull()
        when (action) {
            is PDActionURI -> {
                val uri = action.uri?.trim()
                if (!uri.isNullOrBlank()) return uri
            }
            is PDActionGoTo -> {
                val idx = resolveDestinationPageIndex(doc, action.destination)
                if (idx != null) return "#${idx + 1}"
            }
        }
        val directDest = runCatching { link.destination }.getOrNull()
        val idx = resolveDestinationPageIndex(doc, directDest)
        if (idx != null) return "#${idx + 1}"
        return null
    }
}
