package com.example.data.scanner

import com.example.data.model.BookFormat
import com.example.reader.LanguageDetector
import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

object DocumentTextExtractors {

    fun sniffFormat(
        headerBytes: ByteArray,
        fileName: String,
        mimeType: String?
    ): BookFormat {
        // 1. Magic byte signatures first so misnamed or extensionless files open accurately
        if (headerBytes.size >= 4) {
            val b0 = headerBytes[0].toInt() and 0xFF
            val b1 = headerBytes[1].toInt() and 0xFF
            val b2 = headerBytes[2].toInt() and 0xFF
            val b3 = headerBytes[3].toInt() and 0xFF

            // JPEG
            if (b0 == 0xFF && b1 == 0xD8 && b2 == 0xFF) return BookFormat.IMAGE
            // PNG
            if (b0 == 0x89 && b1 == 0x50 && b2 == 0x4E && b3 == 0x47) return BookFormat.IMAGE
            // GIF
            if (b0 == 'G'.code && b1 == 'I'.code && b2 == 'F'.code && b3 == '8'.code) return BookFormat.IMAGE
            // BMP
            if (b0 == 'B'.code && b1 == 'M'.code) return BookFormat.IMAGE
            // RIFF....WEBP
            if (headerBytes.size >= 12 &&
                b0 == 'R'.code && b1 == 'I'.code && b2 == 'F'.code && b3 == 'F'.code &&
                headerBytes[8] == 'W'.code.toByte() && headerBytes[9] == 'E'.code.toByte() &&
                headerBytes[10] == 'B'.code.toByte() && headerBytes[11] == 'P'.code.toByte()
            ) return BookFormat.IMAGE
        }

        val headerStr = headerBytes.take(512).toByteArray().toString(Charsets.ISO_8859_1)
        when {
            headerStr.startsWith("%PDF-") -> return BookFormat.PDF
            headerStr.trimStart().startsWith("{\\rtf") -> return BookFormat.RTF
            headerStr.contains("<FictionBook", ignoreCase = true) -> return BookFormat.FB2
            headerStr.contains("<html", ignoreCase = true) ||
                headerStr.contains("<!DOCTYPE html", ignoreCase = true) -> return BookFormat.HTML
        }

        val ext = fileName.substringAfterLast('.', "").lowercase()
        if (ext in setOf("png", "jpg", "jpeg", "webp", "bmp", "gif", "heic", "heif", "tif", "tiff", "avif", "svg", "ico")) {
            return BookFormat.IMAGE
        }
        BookFormat.fromExtension(ext)?.let { return it }

        val mimeLower = mimeType?.lowercase().orEmpty()
        if (mimeLower.startsWith("image/")) return BookFormat.IMAGE
        return when (mimeLower) {
            "application/pdf" -> BookFormat.PDF
            "application/epub+zip" -> BookFormat.EPUB
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document" -> BookFormat.DOCX
            "application/vnd.comicbook+zip", "application/x-cbz", "application/zip" -> BookFormat.CBZ
            "application/rtf", "text/rtf" -> BookFormat.RTF
            "text/markdown" -> BookFormat.MD
            "text/html" -> BookFormat.HTML
            "text/plain" -> BookFormat.TXT
            else -> BookFormat.DOC
        }
    }

    fun extractDocxChapters(inputStream: InputStream, defaultTitle: String): List<EpubChapter> {
        var documentXml: ByteArray? = null
        ZipInputStream(inputStream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory && entry.name.equals("word/document.xml", ignoreCase = true)) {
                    documentXml = zis.readBytes()
                    break
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        val xmlBytes = documentXml ?: return emptyList()

        val chapters = mutableListOf<EpubChapter>()
        var currentTitle = defaultTitle
        var currentParagraphs = mutableListOf<String>()

        runCatching {
            val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
            val doc = factory.newDocumentBuilder().parse(ByteArrayInputStream(xmlBytes))
            val paragraphs = doc.getElementsByTagNameNS("*", "p")
            for (i in 0 until paragraphs.length) {
                val pEl = paragraphs.item(i) as? Element ?: continue
                val sb = StringBuilder()
                val children = pEl.getElementsByTagNameNS("*", "*")
                for (j in 0 until children.length) {
                    val node = children.item(j) as? Element ?: continue
                    val local = (node.localName ?: node.tagName).substringAfterLast(':').lowercase()
                    when (local) {
                        "t" -> sb.append(node.textContent.orEmpty())
                        "tab" -> sb.append(' ')
                        "br" -> sb.append('\n')
                    }
                }
                val line = LanguageDetector.cleanExtractedText(sb.toString()).trim()
                if (line.isBlank()) continue

                val pStyleEls = pEl.getElementsByTagNameNS("*", "pStyle")
                val styleVal = (pStyleEls.item(0) as? Element)?.let { styleEl ->
                    styleEl.getAttributeNS("http://schemas.openxmlformats.org/wordprocessingml/2006/main", "val")
                        .ifBlank { styleEl.getAttribute("w:val") }
                        .ifBlank { styleEl.getAttribute("val") }
                        .ifBlank {
                            val attrs = styleEl.attributes
                            var found = ""
                            for (a in 0 until attrs.length) {
                                val item = attrs.item(a)
                                val name = item.nodeName.orEmpty()
                                val local = item.localName.orEmpty()
                                if (local == "val" || name == "val" || name.endsWith(":val")) {
                                    found = item.nodeValue.orEmpty()
                                    break
                                }
                            }
                            found
                        }
                }.orEmpty()

                if (styleVal.contains("Heading", ignoreCase = true) && line.length <= 90) {
                    if (currentParagraphs.isNotEmpty()) {
                        chapters.add(EpubChapter(currentTitle, currentParagraphs))
                        currentParagraphs = mutableListOf()
                    }
                    currentTitle = line
                } else {
                    currentParagraphs.add(line)
                }
            }
        }

        if (currentParagraphs.isNotEmpty()) {
            chapters.add(EpubChapter(currentTitle, currentParagraphs))
        }
        return chapters
    }

    fun decodeBytesWithSmartCharset(rawBytes: ByteArray): String {
        if (rawBytes.isEmpty()) return ""

        // 1. BOM checks (UTF-8, UTF-16LE/BE, UTF-32LE/BE)
        if (rawBytes.size >= 3 &&
            (rawBytes[0].toInt() and 0xFF) == 0xEF &&
            (rawBytes[1].toInt() and 0xFF) == 0xBB &&
            (rawBytes[2].toInt() and 0xFF) == 0xBF
        ) {
            return String(rawBytes, 3, rawBytes.size - 3, Charsets.UTF_8)
        }
        if (rawBytes.size >= 4) {
            val b0 = rawBytes[0].toInt() and 0xFF
            val b1 = rawBytes[1].toInt() and 0xFF
            val b2 = rawBytes[2].toInt() and 0xFF
            val b3 = rawBytes[3].toInt() and 0xFF
            if (b0 == 0xFF && b1 == 0xFE && b2 == 0x00 && b3 == 0x00) {
                return runCatching { String(rawBytes, 4, rawBytes.size - 4, Charset.forName("UTF-32LE")) }
                    .getOrElse { rawBytes.toString(Charsets.UTF_8) }
            }
            if (b0 == 0x00 && b1 == 0x00 && b2 == 0xFE && b3 == 0xFF) {
                return runCatching { String(rawBytes, 4, rawBytes.size - 4, Charset.forName("UTF-32BE")) }
                    .getOrElse { rawBytes.toString(Charsets.UTF_8) }
            }
        }
        if (rawBytes.size >= 2) {
            val b0 = rawBytes[0].toInt() and 0xFF
            val b1 = rawBytes[1].toInt() and 0xFF
            if (b0 == 0xFF && b1 == 0xFE) {
                return String(rawBytes, 2, rawBytes.size - 2, Charsets.UTF_16LE)
            }
            if (b0 == 0xFE && b1 == 0xFF) {
                return String(rawBytes, 2, rawBytes.size - 2, Charsets.UTF_16BE)
            }
        }

        // 2. Inspect XML / HTML declared charset hint (e.g., windows-1256, ISO-8859-6, UTF-16)
        val header = String(rawBytes, 0, rawBytes.size.coerceAtMost(1024), Charsets.ISO_8859_1)
        val declaredCharsetName = Regex(
            """(?:encoding\s*=\s*["']([^"']+)["']|charset\s*=\s*["']?([A-Za-z0-9._\-]+))""",
            RegexOption.IGNORE_CASE
        ).find(header)?.let { it.groupValues[1].ifBlank { it.groupValues[2] } }?.trim()?.lowercase()

        if (!declaredCharsetName.isNullOrBlank() && declaredCharsetName != "utf-8" && declaredCharsetName != "utf8") {
            val normalizedName = when (declaredCharsetName) {
                "cp1256", "windows1256", "win1256" -> "windows-1256"
                "iso8859-6", "iso88596" -> "ISO-8859-6"
                else -> declaredCharsetName
            }
            runCatching {
                val cs = Charset.forName(normalizedName)
                return String(rawBytes, cs)
            }
        }

        // 3. Detect BOM-less UTF-16 (common for Arabic Notepad/Windows TXT files;
        //    ASCII high byte is 0x00 and Arabic block U+06xx high byte is 0x06)
        if (rawBytes.size >= 8 && rawBytes.size % 2 == 0) {
            val sampleLen = rawBytes.size.coerceAtMost(1024)
            var zeroEven = 0
            var zeroOdd = 0
            var highEven = 0
            var highOdd = 0
            var pairs = 0
            var idx = 0
            while (idx + 1 < sampleLen) {
                val e = rawBytes[idx].toInt() and 0xFF
                val o = rawBytes[idx + 1].toInt() and 0xFF
                if (e == 0x00) zeroEven++
                if (o == 0x00) zeroOdd++
                if (e == 0x00 || e == 0x06 || e == 0x08) highEven++
                if (o == 0x00 || o == 0x06 || o == 0x08) highOdd++
                pairs++
                idx += 2
            }
            val isUtf16LeAscii = zeroOdd > pairs * 0.45 && zeroEven < pairs * 0.1
            val isUtf16BeAscii = zeroEven > pairs * 0.45 && zeroOdd < pairs * 0.1
            val isUtf16LeArabic = highOdd >= pairs * 0.72 && highEven < pairs * 0.25 && (highOdd - zeroOdd) >= 2
            val isUtf16BeArabic = highEven >= pairs * 0.72 && highOdd < pairs * 0.25 && (highEven - zeroEven) >= 2
            if (pairs >= 4 && (isUtf16LeAscii || isUtf16LeArabic)) {
                return String(rawBytes, Charsets.UTF_16LE)
            }
            if (pairs >= 4 && (isUtf16BeAscii || isUtf16BeArabic)) {
                return String(rawBytes, Charsets.UTF_16BE)
            }
        }

        // 4. Strict UTF-8 validation
        val strictUtf8 = runCatching {
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(rawBytes))
                .toString()
        }.getOrNull()
        if (strictUtf8 != null) return strictUtf8

        // 5. Detect legacy Windows-1256 (CP1256) Arabic encoding
        if (looksLikeWindows1256Arabic(rawBytes)) {
            val decoded = runCatching { String(rawBytes, Charset.forName("windows-1256")) }.getOrNull()
            if (decoded != null) return decoded
        }

        return runCatching { String(rawBytes, Charset.forName("windows-1252")) }
            .getOrElse { rawBytes.toString(Charsets.UTF_8) }
    }

    private fun looksLikeWindows1256Arabic(bytes: ByteArray): Boolean {
        val sampleLen = bytes.size.coerceAtMost(4096)
        var highBytes = 0
        var arabicCoreHits = 0
        var topArabicLetterHits = 0
        for (i in 0 until sampleLen) {
            val b = bytes[i].toInt() and 0xFF
            if (b >= 0x80) {
                highBytes++
                if (b in 0xC1..0xDA || b in 0xDD..0xE6 || b == 0xEC || b == 0xED || b == 0xA1 || b == 0xBA || b == 0xBF) {
                    arabicCoreHits++
                }
                // alef, lam, mim, noon, ya, waw, ra, ba, ta, ta-marbuta, ayn, fa, ha
                if (b == 0xC7 || b == 0xE1 || b == 0xE3 || b == 0xE4 || b == 0xED ||
                    b == 0xE6 || b == 0xD1 || b == 0xC8 || b == 0xCA || b == 0xC9 ||
                    b == 0xDA || b == 0xDD || b == 0xE5
                ) {
                    topArabicLetterHits++
                }
            }
        }
        if (highBytes < 4) return false
        return arabicCoreHits.toFloat() / highBytes >= 0.72f &&
            topArabicLetterHits.toFloat() / highBytes >= 0.38f
    }

    fun extractRtfParagraphs(rawBytes: ByteArray): List<String> {
        val text = rawBytes.toString(Charsets.ISO_8859_1)
        val out = StringBuilder()
        var depth = 0
        var skipDepth = Int.MAX_VALUE
        var i = 0
        var ucSkip = 1
        var pendingUnicodeSkip = 0
        val defaultAnsiCharset = if (text.contains("\\ansicpg1256", ignoreCase = true) ||
            text.contains("\\fcharset178", ignoreCase = true)
        ) {
            runCatching { Charset.forName("windows-1256") }.getOrElse { Charsets.ISO_8859_1 }
        } else {
            runCatching { Charset.forName("windows-1252") }.getOrElse { Charsets.ISO_8859_1 }
        }

        while (i < text.length) {
            val c = text[i]
            if (pendingUnicodeSkip > 0 && c != '\\' && c != '{' && c != '}') {
                pendingUnicodeSkip--
                i++
                continue
            }
            when (c) {
                '{' -> {
                    depth++
                    val lookahead = text.substring(i + 1, (i + 18).coerceAtMost(text.length))
                    if (skipDepth == Int.MAX_VALUE && (
                            lookahead.startsWith("\\fonttbl") ||
                                lookahead.startsWith("\\colortbl") ||
                                lookahead.startsWith("\\stylesheet") ||
                                lookahead.startsWith("\\info") ||
                                lookahead.startsWith("\\pict") ||
                                lookahead.startsWith("\\object") ||
                                lookahead.startsWith("\\*")
                            )
                    ) {
                        skipDepth = depth
                    }
                    i++
                }
                '}' -> {
                    if (depth == skipDepth) skipDepth = Int.MAX_VALUE
                    depth = (depth - 1).coerceAtLeast(0)
                    i++
                }
                '\\' -> {
                    if (i + 1 >= text.length) break
                    val next = text[i + 1]
                    if (depth >= skipDepth) {
                        i += 2
                        continue
                    }
                    when (next) {
                        '\\', '{', '}' -> {
                            out.append(next)
                            i += 2
                        }
                        '\'' -> {
                            val hex = text.substring((i + 2).coerceAtMost(text.length), (i + 4).coerceAtMost(text.length))
                            val code = hex.toIntOrNull(16)
                            if (code != null) {
                                if (pendingUnicodeSkip > 0) {
                                    pendingUnicodeSkip--
                                } else {
                                    out.append(String(byteArrayOf(code.toByte()), defaultAnsiCharset))
                                }
                            }
                            i += 4
                        }
                        '~' -> {
                            out.append(' ')
                            i += 2
                        }
                        '\n', '\r' -> {
                            out.append('\n')
                            i += 2
                        }
                        else -> {
                            var j = i + 1
                            while (j < text.length && text[j].isLetter()) j++
                            val word = text.substring(i + 1, j)
                            // Optional signed numeric parameter
                            var param: Int? = null
                            val numStart = j
                            if (j < text.length && (text[j] == '-' || text[j].isDigit())) {
                                if (text[j] == '-') j++
                                while (j < text.length && text[j].isDigit()) j++
                                param = text.substring(numStart, j).toIntOrNull()
                            }
                            if (j < text.length && text[j] == ' ') j++
                            when (word) {
                                "uc" -> if (param != null && param in 0..8) ucSkip = param
                                "u" -> if (param != null) {
                                    val codeUnit = if (param < 0) param + 65536 else param
                                    out.append(codeUnit.toChar())
                                    pendingUnicodeSkip = ucSkip
                                }
                                "par", "line" -> out.append("\n\n")
                                "tab" -> out.append("    ")
                                "emdash" -> out.append("\u2014")
                                "endash" -> out.append("\u2013")
                                "lquote" -> out.append("\u2018")
                                "rquote" -> out.append("\u2019")
                                "ldblquote" -> out.append("\u201C")
                                "rdblquote" -> out.append("\u201D")
                            }
                            i = j
                        }
                    }
                }
                '\r', '\n' -> i++
                else -> {
                    if (depth < skipDepth) out.append(c)
                    i++
                }
            }
        }

        return LanguageDetector.cleanExtractedText(out.toString())
            .split(Regex("\\n\\s*\\n+"))
            .map { it.replace(Regex("[ \\t]+"), " ").trim() }
            .filter { it.isNotBlank() }
    }

    fun extractMarkdownChapters(rawText: String, defaultTitle: String): List<EpubChapter> {
        val chapters = mutableListOf<EpubChapter>()
        var currentTitle = defaultTitle
        var paragraphs = mutableListOf<String>()
        val paraBuffer = StringBuilder()

        fun flushPara() {
            val cleaned = paraBuffer.toString()
                .replace(Regex("!\\[[^\\]]*\\]\\([^)]*\\)"), "")
                .replace(Regex("(\\*\\*|__|~~|`)"), "")
                .trim()
            if (cleaned.isNotBlank()) paragraphs.add(cleaned)
            paraBuffer.clear()
        }

        for (rawLine in rawText.replace("\r\n", "\n").lines()) {
            val trimmed = rawLine.trim()
            when {
                trimmed.startsWith("#") -> {
                    flushPara()
                    val heading = trimmed.trimStart('#', ' ').trim()
                    if (heading.isNotBlank() && heading.length <= 90) {
                        if (paragraphs.isNotEmpty()) {
                            val slug = heading.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
                            chapters.add(EpubChapter(currentTitle, paragraphs, anchors = listOfNotNull(slug.takeIf { it.isNotBlank() })))
                            paragraphs = mutableListOf()
                        }
                        currentTitle = heading
                    }
                }
                trimmed.isEmpty() -> flushPara()
                else -> {
                    if (paraBuffer.isNotEmpty()) paraBuffer.append(' ')
                    paraBuffer.append(trimmed)
                }
            }
        }
        flushPara()
        if (paragraphs.isNotEmpty()) {
            val slug = currentTitle.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
            chapters.add(EpubChapter(currentTitle, paragraphs, anchors = listOfNotNull(slug.takeIf { it.isNotBlank() })))
        }
        return chapters
    }

    fun extractHtmlOrFb2Chapters(rawHtml: String, defaultTitle: String): List<EpubChapter> {
        val anchorRegex = Regex("""(?:id|name)\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
        val anchors = anchorRegex.findAll(rawHtml)
            .map { it.groupValues[1].trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .toList()

        val withoutScripts = rawHtml
            .replace(Regex("<script[^>]*>.*?</script>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "")
            .replace(Regex("<style[^>]*>.*?</style>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "")

        val linkRegex = Regex("""<a\s+[^>]*?href=["']([^"']+)["'][^>]*>(.*?)</a>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        val withLinks = linkRegex.replace(withoutScripts) { match ->
            val href = match.groupValues[1].trim()
            val innerText = match.groupValues[2].replace(Regex("<[^>]+>"), " ").trim()
            val cleanText = innerText.replace("[", "").replace("]", "").trim()
            if (cleanText.isNotEmpty() && href.isNotEmpty()) {
                "[$cleanText]($href)"
            } else if (cleanText.isNotEmpty()) {
                cleanText
            } else {
                ""
            }
        }

        val stripped = withLinks
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("</(p|div|h1|h2|h3|h4|h5|h6|li|blockquote|section|title|v)>", RegexOption.IGNORE_CASE), "\n\n")
            // Strip inline formatting tags without inserting spaces that would split Arabic words
            .replace(Regex("</?(span|b|i|em|strong|u|s|sup|sub|small|mark|font|bdi|bdo)[^>]*>", RegexOption.IGNORE_CASE), "")
            .replace(Regex("<[^>]+>"), " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&mdash;", "\u2014")
            .replace("&ndash;", "\u2013")
            .replace("&hellip;", "\u2026")
            .replace("&rsquo;", "\u2019")
            .replace("&lsquo;", "\u2018")
            .replace("&ldquo;", "\u201C")
            .replace("&rdquo;", "\u201D")
            .replace("&laquo;", "\u00AB")
            .replace("&raquo;", "\u00BB")
            .let { raw ->
                var decoded = Regex("&#(\\d+);").replace(raw) { m ->
                    val cp = m.groupValues[1].toIntOrNull()
                    if (cp != null && Character.isValidCodePoint(cp)) String(Character.toChars(cp)) else m.value
                }
                decoded = Regex("&#x([0-9a-fA-F]+);").replace(decoded) { m ->
                    val cp = m.groupValues[1].toIntOrNull(16)
                    if (cp != null && Character.isValidCodePoint(cp)) String(Character.toChars(cp)) else m.value
                }
                LanguageDetector.cleanExtractedText(decoded)
            }

        val paragraphs = stripped
            .split(Regex("\\n\\s*\\n+"))
            .map { it.replace(Regex("[ \\t\\r]+"), " ").trim() }
            .filter { it.isNotBlank() }

        return if (paragraphs.isEmpty()) emptyList() else listOf(EpubChapter(defaultTitle, paragraphs, anchors = anchors))
    }

    fun extractUniversalReadableText(rawBytes: ByteArray): List<String> {
        if (rawBytes.isEmpty()) return listOf("This document is empty.")
        val decoded = LanguageDetector.cleanExtractedText(decodeBytesWithSmartCharset(rawBytes))
        val printableCount = decoded.count {
            it == '\n' || it == '\r' || it == '\t' || it.code in 32..126 || it.code >= 160
        }
        val ratio = printableCount.toFloat() / decoded.length.coerceAtLeast(1)

        if (ratio >= 0.72f) {
            return decoded
                .replace("\r\n", "\n")
                .split(Regex("\\n\\s*\\n+"))
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .ifEmpty { listOf(decoded.trim().ifBlank { "Document contains no readable text." }) }
        }

        // Legacy binary document fallback (e.g. .doc): extract legible printable sequences
        val extracted = Regex("[\\x20-\\x7E\\t]{5,}|(?:[\\x20-\\x7E]\\x00){5,}")
            .findAll(rawBytes.toString(Charsets.ISO_8859_1))
            .map { match ->
                match.value.replace("\u0000", "").replace(Regex("\\s+"), " ").trim()
            }
            .filter { it.length >= 6 && it.any(Char::isLetter) }
            .toList()

        return extracted
    }

    fun isReadableTextBytes(rawBytes: ByteArray): Boolean {
        if (rawBytes.isEmpty()) return false
        val sample = if (rawBytes.size > 4096) rawBytes.copyOf(4096) else rawBytes
        val decoded = decodeBytesWithSmartCharset(sample)
        val printableCount = decoded.count {
            it == '\n' || it == '\r' || it == '\t' || it.code in 32..126 || it.code >= 160
        }
        return printableCount.toFloat() / decoded.length.coerceAtLeast(1) >= 0.72f
    }

    fun extractZipImagePages(inputStream: InputStream): List<ByteArray> {
        val entries = mutableListOf<Pair<String, ByteArray>>()
        runCatching {
            ZipInputStream(inputStream).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val lower = entry.name.lowercase()
                        if (lower.endsWith(".jpg") ||
                            lower.endsWith(".jpeg") ||
                            lower.endsWith(".png") ||
                            lower.endsWith(".webp") ||
                            lower.endsWith(".gif") ||
                            lower.endsWith(".bmp")
                        ) {
                            val bytes = zis.readBytes()
                            if (bytes.isNotEmpty() && bytes.size <= 16 * 1024 * 1024) {
                                entries.add(entry.name to bytes)
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }
        return entries.sortedBy { it.first.lowercase() }.map { it.second }
    }

    fun extractEmbeddedImages(rawBytes: ByteArray, maxImages: Int = 40): List<ByteArray> {
        if (rawBytes.size < 64) return emptyList()
        val found = mutableListOf<ByteArray>()
        var i = 0
        while (i < rawBytes.size - 16 && found.size < maxImages) {
            val b0 = rawBytes[i].toInt() and 0xFF
            val b1 = rawBytes[i + 1].toInt() and 0xFF
            val b2 = rawBytes[i + 2].toInt() and 0xFF

            // Embedded JPEG stream (FF D8 FF ... FF D9)
            if (b0 == 0xFF && b1 == 0xD8 && b2 == 0xFF) {
                var end = -1
                var j = i + 3
                val limit = (i + 8 * 1024 * 1024).coerceAtMost(rawBytes.size - 1)
                while (j < limit) {
                    if ((rawBytes[j].toInt() and 0xFF) == 0xFF && (rawBytes[j + 1].toInt() and 0xFF) == 0xD9) {
                        end = j + 2
                        break
                    }
                    j++
                }
                if (end > i + 128) {
                    found.add(rawBytes.copyOfRange(i, end))
                    i = end
                    continue
                }
            }

            // Embedded PNG stream (89 50 4E 47 ... 49 45 4E 44 AE 42 60 82)
            if (b0 == 0x89 && b1 == 0x50 && b2 == 0x4E && (rawBytes[i + 3].toInt() and 0xFF) == 0x47) {
                var end = -1
                var j = i + 8
                val limit = (i + 8 * 1024 * 1024).coerceAtMost(rawBytes.size - 8)
                while (j < limit) {
                    if ((rawBytes[j].toInt() and 0xFF) == 0x49 &&
                        (rawBytes[j + 1].toInt() and 0xFF) == 0x45 &&
                        (rawBytes[j + 2].toInt() and 0xFF) == 0x4E &&
                        (rawBytes[j + 3].toInt() and 0xFF) == 0x44
                    ) {
                        end = (j + 8).coerceAtMost(rawBytes.size)
                        break
                    }
                    j++
                }
                if (end > i + 64) {
                    found.add(rawBytes.copyOfRange(i, end))
                    i = end
                    continue
                }
            }
            i++
        }
        return found
    }
}
