package com.example.data.scanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.BookFormat
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class ExtractedBookMetadata(
    val title: String,
    val author: String,
    val totalPages: Int,
    val coverImagePath: String?,
    val spineColorArgb: Long,
    val spineAccentArgb: Long
)

object BookMetadataExtractor {

    private val curatedBookColors = listOf(
        0xFF3A4F63L, // Architectural Slate
        0xFF4C6358L, // Sage Cloth
        0xFF5D4638L, // Walnut Linen
        0xFF6B3E4AL, // Deep Plum
        0xFF2D4356L, // Nordic Navy
        0xFF5B5F58L, // Stone Taupe
        0xFF75573EL, // Ochre Buckram
        0xFF435349L  // Pine Moss
    )

    fun extract(
        context: Context,
        uri: Uri,
        fileName: String,
        format: BookFormat,
        uniqueKey: String
    ): ExtractedBookMetadata {
        val cleanDefaultTitle = fileName
            .substringBeforeLast('.')
            .replace('_', ' ')
            .replace('-', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
            .ifBlank { "Untitled Document" }

        return when (format) {
            BookFormat.PDF -> extractPdf(context, uri, cleanDefaultTitle, uniqueKey)
            BookFormat.EPUB -> extractEpub(context, uri, cleanDefaultTitle, uniqueKey)
            BookFormat.IMAGE -> extractImageDocument(context, uri, cleanDefaultTitle, uniqueKey)
            BookFormat.CBZ -> extractCbzArchive(context, uri, cleanDefaultTitle, uniqueKey)
            else -> extractTextLikeDocument(context, uri, cleanDefaultTitle, format, uniqueKey)
        }
    }

    private fun extractImageDocument(
        context: Context,
        uri: Uri,
        defaultTitle: String,
        uniqueKey: String
    ): ExtractedBookMetadata {
        val coverBitmap = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val bytes = stream.readBytes()
                decodeScaledBitmap(bytes, 420, 620)
            }
        }.getOrNull() ?: generateEditorialCoverBitmap(
            context = context,
            title = defaultTitle,
            author = "Image Page",
            formatLabel = "IMAGE",
            seedKey = uniqueKey
        )

        val coverPath = saveCoverBitmap(context, coverBitmap, uniqueKey)
        val (spineBg, spineInk) = extractDominantSpineColors(coverBitmap, uniqueKey)
        return ExtractedBookMetadata(
            title = defaultTitle,
            author = "Image Volume",
            totalPages = 1,
            coverImagePath = coverPath,
            spineColorArgb = spineBg,
            spineAccentArgb = spineInk
        )
    }

    private fun extractCbzArchive(
        context: Context,
        uri: Uri,
        defaultTitle: String,
        uniqueKey: String
    ): ExtractedBookMetadata {
        var pageCount = 1
        var coverBitmap: Bitmap? = null

        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val images = DocumentTextExtractors.extractZipImagePages(stream)
                if (images.isNotEmpty()) {
                    pageCount = images.size
                    coverBitmap = decodeScaledBitmap(images.first(), 400, 580)
                }
            }
        }

        val finalBitmap = coverBitmap ?: generateEditorialCoverBitmap(
            context = context,
            title = defaultTitle,
            author = "Archive Edition",
            formatLabel = "CBZ",
            seedKey = uniqueKey
        )
        val coverPath = saveCoverBitmap(context, finalBitmap, uniqueKey)
        val (spineBg, spineInk) = extractDominantSpineColors(finalBitmap, uniqueKey)
        return ExtractedBookMetadata(
            title = defaultTitle,
            author = "Illustrated Archive",
            totalPages = pageCount,
            coverImagePath = coverPath,
            spineColorArgb = spineBg,
            spineAccentArgb = spineInk
        )
    }

    internal fun computePdfCoverDimensions(
        pageWidth: Int,
        pageHeight: Int,
        maxEdge: Int = 580
    ): Pair<Int, Int> {
        val safeW = pageWidth.coerceAtLeast(1).toFloat()
        val safeH = pageHeight.coerceAtLeast(1).toFloat()
        val scale = maxEdge.toFloat() / max(safeW, safeH)
        return (safeW * scale).toInt().coerceAtLeast(120) to (safeH * scale).toInt().coerceAtLeast(120)
    }

    private fun extractPdf(
        context: Context,
        uri: Uri,
        defaultTitle: String,
        uniqueKey: String
    ): ExtractedBookMetadata {
        var pageCount = 1
        var coverBitmap: Bitmap? = null

        runCatching {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    pageCount = max(1, renderer.pageCount)
                    if (renderer.pageCount > 0) {
                        renderer.openPage(0).use { page ->
                            val (targetWidth, targetHeight) = computePdfCoverDimensions(
                                pageWidth = page.width,
                                pageHeight = page.height,
                                maxEdge = 580
                            )
                            val bmp = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                            val canvas = Canvas(bmp)
                            canvas.drawColor(Color.rgb(250, 248, 244))
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            coverBitmap = bmp
                        }
                    }
                }
            }
        }

        val finalBitmap = coverBitmap ?: generateEditorialCoverBitmap(
            context = context,
            title = defaultTitle,
            author = "PDF Document",
            formatLabel = "PDF",
            seedKey = uniqueKey
        )

        val coverPath = saveCoverBitmap(context, finalBitmap, uniqueKey)
        val (spineBg, spineInk) = extractDominantSpineColors(finalBitmap, uniqueKey)

        return ExtractedBookMetadata(
            title = defaultTitle,
            author = "PDF Edition",
            totalPages = pageCount,
            coverImagePath = coverPath,
            spineColorArgb = spineBg,
            spineAccentArgb = spineInk
        )
    }

    private fun extractEpub(
        context: Context,
        uri: Uri,
        defaultTitle: String,
        uniqueKey: String
    ): ExtractedBookMetadata {
        var parsedTitle = defaultTitle
        var parsedAuthor = "EPUB Edition"
        var totalPages = 1
        var coverBitmap: Bitmap? = null

        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val meta = EpubParser.parseMetadata(stream)
                if (!meta.title.isNullOrBlank()) parsedTitle = meta.title
                if (!meta.author.isNullOrBlank()) parsedAuthor = meta.author
                totalPages = meta.estimatedPages
                if (meta.coverBytes != null) {
                    coverBitmap = decodeScaledBitmap(meta.coverBytes, 380, 560)
                }
            }
        }

        val finalBitmap = coverBitmap ?: generateEditorialCoverBitmap(
            context = context,
            title = parsedTitle,
            author = parsedAuthor,
            formatLabel = "EPUB",
            seedKey = uniqueKey
        )

        val coverPath = saveCoverBitmap(context, finalBitmap, uniqueKey)
        val (spineBg, spineInk) = extractDominantSpineColors(finalBitmap, uniqueKey)

        return ExtractedBookMetadata(
            title = parsedTitle,
            author = parsedAuthor,
            totalPages = totalPages,
            coverImagePath = coverPath,
            spineColorArgb = spineBg,
            spineAccentArgb = spineInk
        )
    }

    private fun extractTextLikeDocument(
        context: Context,
        uri: Uri,
        defaultTitle: String,
        format: BookFormat,
        uniqueKey: String
    ): ExtractedBookMetadata {
        var embeddedCover: Bitmap? = null
        var estimatedPages = 1

        runCatching {
            if (format == BookFormat.DOCX) {
                val totalChars = context.contentResolver.openInputStream(uri)?.use { stream ->
                    DocumentTextExtractors.extractDocxChapters(stream, defaultTitle)
                        .sumOf { ch -> ch.paragraphs.sumOf { it.length } }
                } ?: 0
                if (totalChars > 0) {
                    estimatedPages = max(1, (totalChars + 1250) / 1300)
                } else {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        val imgs = DocumentTextExtractors.extractZipImagePages(stream)
                        if (imgs.isNotEmpty()) {
                            estimatedPages = imgs.size
                            embeddedCover = decodeScaledBitmap(imgs.first(), 380, 560)
                        }
                    }
                }
            } else {
                val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.readBytes().take(2_500_000).toByteArray()
                } ?: ByteArray(0)
                val totalChars = when (format) {
                    BookFormat.RTF -> DocumentTextExtractors.extractRtfParagraphs(bytes).sumOf { it.length }
                    BookFormat.HTML, BookFormat.FB2 ->
                        DocumentTextExtractors.extractHtmlOrFb2Chapters(bytes.toString(Charsets.UTF_8), defaultTitle)
                            .sumOf { ch -> ch.paragraphs.sumOf { it.length } }
                    else -> DocumentTextExtractors.extractUniversalReadableText(bytes).sumOf { it.length }
                }
                if (totalChars > 0) {
                    estimatedPages = max(1, (totalChars + 1250) / 1300)
                } else {
                    val carved = DocumentTextExtractors.extractEmbeddedImages(bytes, maxImages = 8)
                    if (carved.isNotEmpty()) {
                        estimatedPages = carved.size
                        embeddedCover = decodeScaledBitmap(carved.first(), 380, 560)
                    } else if (bytes.isNotEmpty()) {
                        estimatedPages = max(1, (bytes.size + 2047) / 2048).coerceAtMost(40)
                    }
                }
            }
        }

        val coverBitmap = embeddedCover ?: generateEditorialCoverBitmap(
            context = context,
            title = defaultTitle,
            author = "${format.label} Document",
            formatLabel = format.label,
            seedKey = uniqueKey
        )
        val coverPath = saveCoverBitmap(context, coverBitmap, uniqueKey)
        val (spineBg, spineInk) = extractDominantSpineColors(coverBitmap, uniqueKey)

        return ExtractedBookMetadata(
            title = defaultTitle,
            author = "${format.label} Document",
            totalPages = estimatedPages,
            coverImagePath = coverPath,
            spineColorArgb = spineBg,
            spineAccentArgb = spineInk
        )
    }

    fun generateEditorialCoverBitmap(
        context: Context,
        title: String,
        author: String,
        formatLabel: String,
        seedKey: String
    ): Bitmap {
        val width = 360
        val height = 520
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val baseColorInt = curatedBookColors[abs(seedKey.hashCode()) % curatedBookColors.size].toInt()
        val hsv = FloatArray(3)
        Color.colorToHSV(baseColorInt, hsv)
        val darkerHsv = hsv.copyOf().apply { this[2] = (this[2] * 0.85f).coerceIn(0.14f, 0.9f) }
        val lighterHsv = hsv.copyOf().apply { this[2] = (this[2] * 1.08f).coerceIn(0.22f, 0.85f) }

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                Color.HSVToColor(lighterHsv),
                Color.HSVToColor(darkerHsv),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val foilColor = Color.rgb(244, 241, 234)
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.8f
            color = Color.argb(145, 244, 241, 234)
        }
        canvas.drawRoundRect(RectF(22f, 22f, width - 22f, height - 22f), 8f, 8f, framePaint)

        val innerFramePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
            color = Color.argb(85, 244, 241, 234)
        }
        canvas.drawRoundRect(RectF(28f, 28f, width - 28f, height - 28f), 6f, 6f, innerFramePaint)

        val serifFace = runCatching { ResourcesCompat.getFont(context, R.font.playfair_display) }.getOrNull()
            ?: Typeface.SERIF
        val bodyFace = runCatching { ResourcesCompat.getFont(context, R.font.lora) }.getOrNull()
            ?: Typeface.SERIF

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = foilColor
            textSize = 31f
            typeface = serifFace
        }
        val titleLayout = StaticLayout.Builder
            .obtain(title.take(72), 0, min(title.length, 72), titlePaint, width - 72)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(5)
            .build()

        canvas.save()
        canvas.translate(36f, 112f)
        titleLayout.draw(canvas)
        canvas.restore()

        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(120, 244, 241, 234)
            strokeWidth = 1.4f
        }
        canvas.drawLine(width * 0.34f, height - 132f, width * 0.66f, height - 132f, dividerPaint)

        val authorPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(215, 244, 241, 234)
            textSize = 17f
            typeface = bodyFace
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(author.take(30), width / 2f, height - 96f, authorPaint)

        val formatPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(165, 244, 241, 234)
            textSize = 13f
            letterSpacing = 0.2f
            typeface = Typeface.SANS_SERIF
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(formatLabel, width / 2f, height - 54f, formatPaint)

        return bmp
    }

    fun extractDominantSpineColors(bitmap: Bitmap, fallbackSeed: String): Pair<Long, Long> {
        val sample = Bitmap.createScaledBitmap(bitmap, 24, 34, true)
        val buckets = mutableMapOf<Int, Int>()
        val hsv = FloatArray(3)
        var count = 0
        var fallbackR = 0L
        var fallbackG = 0L
        var fallbackB = 0L

        for (y in 2 until sample.height - 2) {
            for (x in 2 until sample.width - 2) {
                val pixel = sample.getPixel(x, y)
                if (Color.alpha(pixel) < 200) continue
                val r = Color.red(pixel)
                val g = Color.green(pixel)
                val b = Color.blue(pixel)
                fallbackR += r; fallbackG += g; fallbackB += b; count++

                Color.colorToHSV(pixel, hsv)
                if (hsv[2] > 0.92f && hsv[1] < 0.15f) continue
                if (hsv[2] < 0.08f && hsv[1] < 0.2f) continue
                val quant = Color.rgb((r shr 4) shl 4, (g shr 4) shl 4, (b shr 4) shl 4)
                buckets[quant] = (buckets[quant] ?: 0) + if (hsv[1] > 0.28f) 4 else 1
            }
        }
        if (sample != bitmap) sample.recycle()

        val chosenInt = buckets.maxByOrNull { it.value }?.key
            ?: if (count > 0) Color.rgb((fallbackR / count).toInt(), (fallbackG / count).toInt(), (fallbackB / count).toInt())
            else curatedBookColors[abs(fallbackSeed.hashCode()) % curatedBookColors.size].toInt()

        Color.colorToHSV(chosenInt, hsv)
        if (hsv[2] > 0.78f) hsv[2] = 0.72f else if (hsv[2] < 0.16f) hsv[2] = 0.22f
        val refinedBg = Color.HSVToColor(hsv)
        val lum = (0.299 * Color.red(refinedBg) + 0.587 * Color.green(refinedBg) + 0.114 * Color.blue(refinedBg)) / 255.0
        val inkColor = if (lum < 0.54) 0xFFF5EBDDL else 0xFF231D18L
        return (refinedBg.toLong() and 0xFFFFFFFFL) to inkColor
    }

    private fun decodeScaledBitmap(bytes: ByteArray, reqWidth: Int, reqHeight: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var inSampleSize = 1
        while (bounds.outWidth / inSampleSize > reqWidth * 2 || bounds.outHeight / inSampleSize > reqHeight * 2) {
            inSampleSize *= 2
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { this.inSampleSize = inSampleSize })
    }

    private fun saveCoverBitmap(context: Context, bitmap: Bitmap, uniqueKey: String): String? {
        return runCatching {
            val dir = File(context.filesDir, "covers").apply { if (!exists()) mkdirs() }
            val hash = MessageDigest.getInstance("SHA-256")
                .digest(uniqueKey.toByteArray())
                .joinToString("") { "%02x".format(it) }
                .take(24)
            val file = File(dir, "$hash.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 92, out)
            }
            file.absolutePath
        }.getOrNull()
    }
}
