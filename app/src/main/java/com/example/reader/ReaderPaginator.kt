package com.example.reader

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.text.TextPaint
import com.example.data.model.BookEntity
import com.example.data.model.BookFormat
import com.example.data.model.ReaderMarginSize
import com.example.data.model.ReaderSettings
import com.example.data.scanner.DocumentTextExtractors
import com.example.data.scanner.EpubChapter
import com.example.data.scanner.EpubParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.Closeable
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class DocumentContentType(val badge: String) {
    TEXT("Text"),
    IMAGES("Images"),
    PDF("PDF")
}

data class TextPage(
    val pageIndex: Int,
    val chapterTitle: String,
    val content: String
)

data class ChapterJump(
    val title: String,
    val startPageIndex: Int,
    val href: String? = null,
    val anchors: List<String> = emptyList()
)

data class SearchMatch(
    val pageIndex: Int,
    val chapterTitle: String,
    val snippet: String
)

class ActiveBookDocument(
    val book: BookEntity,
    private val context: Context
) : Closeable {

    private val renderMutex = Mutex()
    private var pdfDescriptor: ParcelFileDescriptor? = null
    private var pdfRenderer: PdfRenderer? = null
    private var pdfGeometrySession: PdfGeometrySession? = null
    private var chapters: List<EpubChapter> = emptyList()
    private var currentTextPages: List<TextPage> = emptyList()
    private var imagePagePayloads: List<ByteArray> = emptyList()
    private var fallbackBinaryBytes: ByteArray = ByteArray(0)

    var detectedContentType: DocumentContentType = DocumentContentType.TEXT
        private set

    var totalPages: Int = book.safeTotalPages
        private set

    var chapterJumps: List<ChapterJump> = emptyList()
        private set

    var documentLanguage: LanguageDetectionResult = LanguageDetectionResult(SupportedLanguage.ENGLISH, 0f)
        private set

    val isPdfDocument: Boolean
        get() = pdfRenderer != null

    val isVisualDocument: Boolean
        get() = detectedContentType == DocumentContentType.PDF || detectedContentType == DocumentContentType.IMAGES

    suspend fun open(settings: ReaderSettings): List<TextPage> = withContext(Dispatchers.IO) {
        val uri = Uri.parse(book.uriString)
        val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull()

        when (book.format) {
            BookFormat.PDF -> openPdfOrFallback(uri, settings)
            BookFormat.IMAGE -> {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: throw IllegalStateException("Cannot open image file")
                imagePagePayloads = listOf(bytes)
                detectedContentType = DocumentContentType.IMAGES
                totalPages = 1
                chapterJumps = emptyList()
                currentTextPages = emptyList()
                emptyList()
            }
            BookFormat.CBZ -> openArchiveOrFallback(uri, settings)
            BookFormat.EPUB -> openEpubWithTextOrImageDetection(uri, settings)
            BookFormat.DOCX -> openDocxWithTextOrImageDetection(uri, settings)
            else -> openUniversalDocument(uri, mime, settings)
        }
    }

    private fun openPdfOrFallback(uri: Uri, settings: ReaderSettings): List<TextPage> {
        val pfd = runCatching { context.contentResolver.openFileDescriptor(uri, "r") }.getOrNull()
        if (pfd != null) {
            val renderer = runCatching { PdfRenderer(pfd) }.getOrNull()
            if (renderer != null) {
                pdfDescriptor = pfd
                pdfRenderer = renderer
                detectedContentType = DocumentContentType.PDF
                totalPages = max(1, renderer.pageCount)
                currentTextPages = emptyList()

                // Attach lazy PDFBox session for exact word selection boxes, hyperlinks, outline & search
                val session = PdfContentExtractor.openSession(context, uri, book.title)
                pdfGeometrySession = session
                chapterJumps = session?.chapterJumps ?: emptyList()
                return emptyList()
            } else {
                runCatching { pfd.close() }
            }
        }
        return openUniversalDocument(uri, "application/pdf", settings)
    }

    suspend fun getPdfPageGeometry(pageIndex: Int): PdfPageGeometry? = withContext(Dispatchers.IO) {
        pdfGeometrySession?.getPageGeometry(pageIndex)
    }

    fun getCachedPdfPageText(pageIndex: Int): String {
        return pdfGeometrySession?.getCachedPageGeometry(pageIndex)?.fullText.orEmpty()
    }

    suspend fun detectDocumentLanguage(): LanguageDetectionResult = withContext(Dispatchers.IO) {
        val session = pdfGeometrySession
        if (session != null) {
            val detected = session.detectDocumentLanguage()
            documentLanguage = detected
            detected
        } else {
            documentLanguage
        }
    }

    private fun openArchiveOrFallback(uri: Uri, settings: ReaderSettings): List<TextPage> {
        val images = context.contentResolver.openInputStream(uri)?.use { stream ->
            DocumentTextExtractors.extractZipImagePages(stream)
        }.orEmpty()

        if (images.isNotEmpty()) {
            imagePagePayloads = images
            detectedContentType = DocumentContentType.IMAGES
            totalPages = images.size
            chapterJumps = emptyList()
            currentTextPages = emptyList()
            return emptyList()
        }

        // Fallback: maybe ZIP contains HTML/EPUB/text documents
        return openEpubWithTextOrImageDetection(uri, settings)
    }

    private fun openEpubWithTextOrImageDetection(uri: Uri, settings: ReaderSettings): List<TextPage> {
        val parsed = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                EpubParser.parseFullContent(stream)
            }
        }.getOrNull()

        if (parsed != null) {
            val totalChars = parsed.chapters.sumOf { ch -> ch.paragraphs.sumOf { it.length } }
            if (totalChars < 80 && parsed.imagePages.isNotEmpty()) {
                // Scanned / manga / image-only EPUB
                imagePagePayloads = parsed.imagePages
                detectedContentType = DocumentContentType.IMAGES
                totalPages = parsed.imagePages.size
                chapterJumps = emptyList()
                currentTextPages = emptyList()
                return emptyList()
            }
            if (parsed.chapters.isNotEmpty()) {
                detectedContentType = DocumentContentType.TEXT
                chapters = parsed.chapters
                documentLanguage = LanguageDetector.detectDocumentLanguage(
                    samples = parsed.chapters.take(4).map { it.paragraphs.take(6).joinToString(" ") },
                    metadataLanguageTag = parsed.language,
                    isRtlMetadata = parsed.isRtl
                )
                val pages = paginateChapters(chapters, settings)
                totalPages = max(1, pages.size)
                currentTextPages = pages
                return pages
            }
        }

        return openUniversalDocument(uri, null, settings)
    }

    private fun openDocxWithTextOrImageDetection(uri: Uri, settings: ReaderSettings): List<TextPage> {
        val parsedChapters = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                DocumentTextExtractors.extractDocxChapters(stream, book.title)
            }
        }.getOrNull().orEmpty()

        if (parsedChapters.isNotEmpty()) {
            detectedContentType = DocumentContentType.TEXT
            chapters = parsedChapters
            documentLanguage = LanguageDetector.detectDocumentLanguage(
                samples = parsedChapters.take(4).map { it.paragraphs.take(6).joinToString(" ") }
            )
            val pages = paginateChapters(chapters, settings)
            totalPages = max(1, pages.size)
            currentTextPages = pages
            return pages
        }

        // Check word/media/* inside DOCX for scanned pages / embedded images
        val images = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                DocumentTextExtractors.extractZipImagePages(stream)
            }
        }.getOrNull().orEmpty()

        if (images.isNotEmpty()) {
            imagePagePayloads = images
            detectedContentType = DocumentContentType.IMAGES
            totalPages = images.size
            chapterJumps = emptyList()
            currentTextPages = emptyList()
            return emptyList()
        }

        return openUniversalDocument(uri, null, settings)
    }

    private fun openUniversalDocument(uri: Uri, mimeType: String?, settings: ReaderSettings): List<TextPage> {
        val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
            stream.readBytes()
        } ?: throw IllegalStateException("Cannot open document file")

        val sniffed = DocumentTextExtractors.sniffFormat(bytes.take(512).toByteArray(), book.fileName, mimeType)

        // If magic bytes say it's an image file (even if named .bin or .dat), render directly as image
        if (sniffed == BookFormat.IMAGE) {
            imagePagePayloads = listOf(bytes)
            detectedContentType = DocumentContentType.IMAGES
            totalPages = 1
            chapterJumps = emptyList()
            currentTextPages = emptyList()
            return emptyList()
        }

        val extractedChapters = when (book.format) {
            BookFormat.RTF -> {
                val paras = DocumentTextExtractors.extractRtfParagraphs(bytes)
                if (paras.isNotEmpty()) listOf(EpubChapter(book.title, paras)) else emptyList()
            }
            BookFormat.MD -> {
                DocumentTextExtractors.extractMarkdownChapters(
                    DocumentTextExtractors.decodeBytesWithSmartCharset(bytes),
                    book.title
                )
            }
            BookFormat.HTML, BookFormat.FB2 -> {
                DocumentTextExtractors.extractHtmlOrFb2Chapters(
                    DocumentTextExtractors.decodeBytesWithSmartCharset(bytes),
                    book.title
                )
            }
            else -> {
                val paras = DocumentTextExtractors.extractUniversalReadableText(bytes)
                if (paras.isNotEmpty()) listOf(EpubChapter(book.title, paras)) else emptyList()
            }
        }

        val totalChars = extractedChapters.sumOf { ch -> ch.paragraphs.sumOf { it.length } }
        if (extractedChapters.isNotEmpty() && totalChars > 0) {
            detectedContentType = DocumentContentType.TEXT
            chapters = extractedChapters
            documentLanguage = LanguageDetector.detectDocumentLanguage(
                samples = extractedChapters.take(4).map { it.paragraphs.take(6).joinToString(" ") }
            )
            val pages = paginateChapters(chapters, settings)
            totalPages = max(1, pages.size)
            currentTextPages = pages
            return pages
        }

        // No readable text found -> try carving embedded images (JPEG/PNG)
        val carvedImages = DocumentTextExtractors.extractEmbeddedImages(bytes)
        if (carvedImages.isNotEmpty()) {
            imagePagePayloads = carvedImages
            detectedContentType = DocumentContentType.IMAGES
            totalPages = carvedImages.size
            chapterJumps = emptyList()
            currentTextPages = emptyList()
            return emptyList()
        }

        // Final universal fallback: render raw file slices as visual bitmap sheets so ANY file opens cleanly
        fallbackBinaryBytes = bytes
        detectedContentType = DocumentContentType.IMAGES
        val bytesPerSheet = 512
        totalPages = max(1, (bytes.size + bytesPerSheet - 1) / bytesPerSheet).coerceAtMost(80)
        chapterJumps = emptyList()
        currentTextPages = emptyList()
        return emptyList()
    }

    fun repaginateText(settings: ReaderSettings): List<TextPage> {
        if (isVisualDocument) return emptyList()
        val pages = paginateChapters(chapters, settings)
        totalPages = max(1, pages.size)
        currentTextPages = pages
        return pages
    }

    fun searchText(query: String): List<SearchMatch> {
        val q = LanguageDetector.cleanExtractedText(query).trim()
        val hasShortScript = q.any {
            LanguageDetector.isArabicChar(it) ||
                Character.UnicodeScript.of(it.code) == Character.UnicodeScript.HAN ||
                Character.UnicodeScript.of(it.code) == Character.UnicodeScript.HIRAGANA ||
                Character.UnicodeScript.of(it.code) == Character.UnicodeScript.KATAKANA ||
                Character.UnicodeScript.of(it.code) == Character.UnicodeScript.HANGUL
        }
        if (q.isEmpty() || (q.length < 2 && !hasShortScript)) return emptyList()
        if (detectedContentType == DocumentContentType.PDF) {
            return pdfGeometrySession?.searchText(q).orEmpty()
        }
        if (currentTextPages.isEmpty()) return emptyList()
        val matches = mutableListOf<SearchMatch>()
        for (page in currentTextPages) {
            val directIdx = page.content.indexOf(q, ignoreCase = true)
            val matchRange = if (directIdx >= 0) {
                directIdx until (directIdx + q.length)
            } else {
                LanguageDetector.findNormalizedMatchRange(page.content, q)
            }
            if (matchRange != null) {
                val start = (matchRange.first - 35).coerceAtLeast(0)
                val end = (matchRange.last + 1 + 65).coerceAtMost(page.content.length)
                val snippet = (if (start > 0) "…" else "") +
                    page.content.substring(start, end).replace('\n', ' ') +
                    (if (end < page.content.length) "…" else "")
                matches.add(SearchMatch(page.pageIndex, page.chapterTitle, snippet))
                if (matches.size >= 40) break
            } else if (LanguageDetector.matchesSearchToken(page.content, q)) {
                val cleanSnippet = page.content.trim().take(120).replace('\n', ' ')
                matches.add(SearchMatch(page.pageIndex, page.chapterTitle, "$cleanSnippet…"))
                if (matches.size >= 40) break
            }
        }
        return matches
    }

    fun findPageIndexForTarget(rawTarget: String): Int? {
        val target = rawTarget.trim()
        if (target.isBlank()) return null
        val lower = target.lowercase()
        if (lower.startsWith("http://") || lower.startsWith("https://") || lower.startsWith("mailto:") || lower.startsWith("tel:")) {
            return null
        }

        // 1. Direct page reference, e.g. "#12", "page=12", "page/12", "p.12", or pure integer "12"
        val pageNumMatch = Regex("""^(?:#|page[=/:]?|p\.?\s*)(\d+)$""", RegexOption.IGNORE_CASE).find(target)
        if (pageNumMatch != null) {
            val num = pageNumMatch.groupValues[1].toIntOrNull()
            if (num != null && num in 1..totalPages) {
                return num - 1
            }
        }
        val pureInt = target.toIntOrNull()
        if (pureInt != null && pureInt in 1..totalPages) {
            return pureInt - 1
        }

        // Clean target from leading '#' or leading '/'
        val cleanTarget = target.trimStart('#', '/')
        val targetFile = cleanTarget.substringBefore('#').substringAfterLast('/')
        val targetAnchor = if (cleanTarget.contains('#')) {
            cleanTarget.substringAfter('#')
        } else if (target.startsWith('#')) {
            cleanTarget
        } else null

        // 2. Search chapter anchors and file hrefs
        if (!targetAnchor.isNullOrBlank()) {
            val anchorMatch = chapterJumps.firstOrNull { jump ->
                jump.anchors.any { it.equals(targetAnchor, ignoreCase = true) }
            }
            if (anchorMatch != null) return anchorMatch.startPageIndex
        }

        if (targetFile.isNotBlank()) {
            val fileMatch = chapterJumps.firstOrNull { jump ->
                val jumpHref = jump.href?.substringAfterLast('/')
                jumpHref != null && jumpHref.equals(targetFile, ignoreCase = true)
            }
            if (fileMatch != null) return fileMatch.startPageIndex
        }

        // 3. Match chapter title or "Chapter X"
        val titleMatch = chapterJumps.firstOrNull { jump ->
            val jt = jump.title.trim().lowercase()
            jt == lower || jt.contains(lower) || lower.contains(jt)
        }
        if (titleMatch != null) return titleMatch.startPageIndex

        // 4. Try matching "Chapter 3" -> 3rd chapter jump
        val chapterNumMatch = Regex("""(?:chapter|section|part|ch\.?)\s*(\d+)""", RegexOption.IGNORE_CASE).find(lower)
        if (chapterNumMatch != null) {
            val chNum = chapterNumMatch.groupValues[1].toIntOrNull()
            if (chNum != null && chNum in 1..chapterJumps.size) {
                return chapterJumps[chNum - 1].startPageIndex
            }
        }

        return null
    }

    /**
     * Renders a crisp native-resolution PDF viewport directly from vector instructions using Matrix transform,
     * so zooming even 4x-6x in Original PDF Layout mode stays razor-sharp with zero pixelation.
     */
    suspend fun renderPdfViewportTile(
        pageIndex: Int,
        outputWidthPx: Int,
        outputHeightPx: Int,
        zoomScale: Float,
        panOffsetX: Float,
        panOffsetY: Float
    ): Bitmap? = withContext(Dispatchers.IO) {
        renderMutex.withLock {
            val renderer = pdfRenderer ?: return@withLock null
            if (pageIndex < 0 || pageIndex >= renderer.pageCount) return@withLock null
            if (outputWidthPx <= 0 || outputHeightPx <= 0) return@withLock null
            return@withLock renderer.openPage(pageIndex).use { page ->
                val outW = outputWidthPx.coerceIn(120, 2800)
                val outH = outputHeightPx.coerceIn(120, 3600)
                val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                canvas.drawColor(Color.WHITE)

                val pageW = page.width.coerceAtLeast(1).toFloat()
                val pageH = page.height.coerceAtLeast(1).toFloat()
                val fitScale = min(outW / pageW, outH / pageH)
                val finalScale = fitScale * zoomScale.coerceIn(1f, 12f)

                val baseLeft = (outW - pageW * fitScale) / 2f
                val baseTop = (outH - pageH * fitScale) / 2f
                // Zoom around center of viewport + user pan offset
                val centerX = outW / 2f
                val centerY = outH / 2f
                val tx = centerX + (baseLeft - centerX) * zoomScale + panOffsetX
                val ty = centerY + (baseTop - centerY) * zoomScale + panOffsetY

                val matrix = Matrix().apply {
                    setScale(finalScale, finalScale)
                    postTranslate(tx, ty)
                }
                page.render(bmp, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bmp
            }
        }
    }

    /**
     * Renders any normalized sub-rectangle [0f..1f] of a PDF page directly from vector PDF paths
     * at exact output pixel dimensions, keeping deep crops and 8x zoom razor-sharp.
     */
    suspend fun renderPdfNormalizedRegion(
        pageIndex: Int,
        normLeft: Float,
        normTop: Float,
        normRight: Float,
        normBottom: Float,
        outputWidthPx: Int,
        outputHeightPx: Int
    ): Bitmap? = withContext(Dispatchers.IO) {
        renderMutex.withLock {
            val renderer = pdfRenderer ?: return@withLock null
            if (pageIndex < 0 || pageIndex >= renderer.pageCount) return@withLock null
            if (outputWidthPx <= 0 || outputHeightPx <= 0) return@withLock null
            val safeL = normLeft.coerceIn(0f, 0.996f)
            val safeT = normTop.coerceIn(0f, 0.996f)
            val safeR = normRight.coerceIn(safeL + 0.002f, 1f)
            val safeB = normBottom.coerceIn(safeT + 0.002f, 1f)
            return@withLock renderer.openPage(pageIndex).use { page ->
                val outW = outputWidthPx.coerceIn(16, 3600)
                val outH = outputHeightPx.coerceIn(16, 3600)
                val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                canvas.drawColor(Color.WHITE)

                val pageW = page.width.coerceAtLeast(1).toFloat()
                val pageH = page.height.coerceAtLeast(1).toFloat()
                val spanW = (safeR - safeL).coerceAtLeast(0.002f)
                val spanH = (safeB - safeT).coerceAtLeast(0.002f)
                val sx = outW / (spanW * pageW)
                val sy = outH / (spanH * pageH)

                val matrix = Matrix().apply {
                    setScale(sx, sy)
                    postTranslate(-safeL * pageW * sx, -safeT * pageH * sy)
                }
                page.render(bmp, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bmp
            }
        }
    }

    suspend fun renderVisualPage(pageIndex: Int, targetWidthPx: Int): Bitmap? = withContext(Dispatchers.IO) {
        renderMutex.withLock {
            val renderer = pdfRenderer
            if (renderer != null) {
                if (pageIndex < 0 || pageIndex >= renderer.pageCount) return@withLock null
                return@withLock renderer.openPage(pageIndex).use { page ->
                    // High-resolution supersampling up to 3840px (4K) keeps vector text and diagrams razor-sharp when zooming
                    val safeWidth = targetWidthPx.coerceIn(600, 3840)
                    val aspect = page.height.toFloat() / page.width.coerceAtLeast(1).toFloat()
                    val height = (safeWidth * aspect).roundToInt().coerceIn(400, 5400)
                    val bmp = Bitmap.createBitmap(safeWidth, height, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bmp)
                    canvas.drawColor(Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bmp
                }
            }

            if (pageIndex in imagePagePayloads.indices) {
                val payload = imagePagePayloads[pageIndex]
                val decoded = decodeScaledImage(payload, targetWidthPx.coerceIn(600, 4096))
                if (decoded != null) return@withLock decoded
            }

            if (fallbackBinaryBytes.isNotEmpty() || imagePagePayloads.isNotEmpty()) {
                return@withLock renderBinarySheetBitmap(pageIndex, targetWidthPx.coerceIn(640, 2400))
            }

            null
        }
    }

    private fun decodeScaledImage(bytes: ByteArray, reqWidth: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var inSampleSize = 1
        // Preserve full native image resolution when image fits cleanly within reqWidth/4K bounds
        if (!(reqWidth >= 2400 && bounds.outWidth <= 4096)) {
            while (bounds.outWidth / (inSampleSize * 2) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return BitmapFactory.decodeByteArray(
            bytes,
            0,
            bytes.size,
            BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
        )
    }

    private fun renderBinarySheetBitmap(pageIndex: Int, widthPx: Int): Bitmap {
        val heightPx = (widthPx * 1.42f).roundToInt()
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.rgb(249, 247, 242))

        val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(32, 42, 54)
            textSize = widthPx * 0.032f
            typeface = Typeface.DEFAULT_BOLD
        }
        val monoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(55, 65, 76)
            textSize = widthPx * 0.022f
            typeface = Typeface.MONOSPACE
        }

        val startOffset = pageIndex * 512
        val endOffset = min(startOffset + 512, fallbackBinaryBytes.size)
        canvas.drawText(
            "${book.fileName} • Visual Sheet ${pageIndex + 1}",
            widthPx * 0.06f,
            widthPx * 0.08f,
            headerPaint
        )

        var y = widthPx * 0.14f
        val lineStep = widthPx * 0.034f
        var offset = startOffset
        while (offset < endOffset && y < heightPx - widthPx * 0.06f) {
            val lineEnd = min(offset + 16, endOffset)
            val hexPart = (offset until lineEnd).joinToString(" ") { idx ->
                "%02X".format(fallbackBinaryBytes[idx].toInt() and 0xFF)
            }
            val asciiPart = (offset until lineEnd).joinToString("") { idx ->
                val c = fallbackBinaryBytes[idx].toInt() and 0xFF
                if (c in 32..126) c.toChar().toString() else "."
            }
            canvas.drawText(
                "%06X  %-47s  %s".format(offset, hexPart, asciiPart),
                widthPx * 0.06f,
                y,
                monoPaint
            )
            y += lineStep
            offset += 16
        }
        return bmp
    }

    private fun paginateChapters(
        sourceChapters: List<EpubChapter>,
        settings: ReaderSettings
    ): List<TextPage> {
        val marginScale = when (settings.marginSize) {
            ReaderMarginSize.COMPACT -> 1.12f
            ReaderMarginSize.BALANCED -> 1.0f
            ReaderMarginSize.WIDE -> 0.86f
        }
        val scaleFactor = (18f / settings.fontSizeSp.coerceIn(12f, 28f)) *
            (1.6f / settings.lineHeightMultiplier.coerceIn(1.2f, 2.2f)) *
            marginScale
        val charBudget = (1020f * scaleFactor).roundToInt().coerceIn(380, 1750)
        val lineBudget = (21f * scaleFactor).roundToInt().coerceIn(9, 34)

        val result = mutableListOf<TextPage>()
        val jumps = mutableListOf<ChapterJump>()
        var pageIdx = 0

        for (chapter in sourceChapters) {
            val chapterStart = pageIdx
            val currentBuffer = StringBuilder()
            var currentLines = 0

            for (paragraph in chapter.paragraphs) {
                val estimatedParaLines = max(1, (paragraph.length / 42) + 1)
                if (currentBuffer.isNotEmpty() &&
                    (currentBuffer.length + paragraph.length > charBudget || currentLines + estimatedParaLines > lineBudget)
                ) {
                    result.add(TextPage(pageIdx++, chapter.title, currentBuffer.toString().trim()))
                    currentBuffer.clear()
                    currentLines = 0
                }

                if (paragraph.length > charBudget) {
                    var start = 0
                    while (start < paragraph.length) {
                        val end = (start + charBudget).coerceAtMost(paragraph.length)
                        val cut = if (end < paragraph.length) {
                            val lastSpace = paragraph.lastIndexOf(' ', end)
                            if (lastSpace > start + charBudget / 2) lastSpace else end
                        } else end
                        val chunk = paragraph.substring(start, cut).trim()
                        if (chunk.isNotEmpty()) {
                            if (currentBuffer.isNotEmpty()) {
                                result.add(TextPage(pageIdx++, chapter.title, currentBuffer.toString().trim()))
                                currentBuffer.clear()
                                currentLines = 0
                            }
                            result.add(TextPage(pageIdx++, chapter.title, chunk))
                        }
                        start = cut + 1
                    }
                } else {
                    if (currentBuffer.isNotEmpty()) currentBuffer.append("\n\n")
                    currentBuffer.append(paragraph)
                    currentLines += estimatedParaLines + 1
                }
            }

            if (currentBuffer.isNotEmpty()) {
                result.add(TextPage(pageIdx++, chapter.title, currentBuffer.toString().trim()))
            }
            if (pageIdx > chapterStart) {
                jumps.add(ChapterJump(chapter.title, chapterStart, chapter.href, chapter.anchors))
            }
        }

        if (result.isEmpty()) {
            result.add(TextPage(0, book.title, "No readable text found."))
        }
        chapterJumps = jumps
        return result
    }

    override fun close() {
        runCatching { pdfGeometrySession?.close() }
        runCatching { pdfRenderer?.close() }
        runCatching { pdfDescriptor?.close() }
        pdfGeometrySession = null
        pdfRenderer = null
        pdfDescriptor = null
        imagePagePayloads = emptyList()
        fallbackBinaryBytes = ByteArray(0)
    }
}
