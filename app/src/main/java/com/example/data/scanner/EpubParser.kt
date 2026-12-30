package com.example.data.scanner

import com.example.reader.LanguageDetector
import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.max

data class EpubChapter(
    val title: String,
    val paragraphs: List<String>,
    val href: String? = null,
    val anchors: List<String> = emptyList()
)

data class EpubMetadata(
    val title: String?,
    val author: String?,
    val coverBytes: ByteArray?,
    val estimatedPages: Int,
    val language: String? = null,
    val isRtl: Boolean = false
)

data class EpubBookContent(
    val title: String?,
    val author: String?,
    val chapters: List<EpubChapter>,
    val imagePages: List<ByteArray> = emptyList(),
    val language: String? = null,
    val isRtl: Boolean = false
)

object EpubParser {

    fun parseMetadata(inputStream: InputStream): EpubMetadata {
        val textEntries = mutableMapOf<String, ByteArray>()
        val imageCandidates = mutableMapOf<String, ByteArray>()

        ZipInputStream(inputStream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val name = entry.name.replace("\\", "/")
                    val lower = name.lowercase()
                    when {
                        lower == "meta-inf/container.xml" ||
                            lower.endsWith(".opf") ||
                            lower.endsWith(".xhtml") ||
                            lower.endsWith(".html") ||
                            lower.endsWith(".htm") -> {
                            val bytes = readBounded(zis, 2 * 1024 * 1024)
                            if (bytes != null) textEntries[name] = bytes
                        }
                        lower.endsWith(".jpg") ||
                            lower.endsWith(".jpeg") ||
                            lower.endsWith(".png") ||
                            lower.endsWith(".webp") ||
                            lower.endsWith(".gif") ||
                            lower.endsWith(".bmp") -> {
                            val bytes = readBounded(zis, 5 * 1024 * 1024)
                            if (bytes != null) imageCandidates[name] = bytes
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val opfPath = findOpfPath(textEntries)
        val opfDir = opfPath?.substringBeforeLast("/", "")?.takeIf { it.isNotEmpty() } ?: ""
        val opfBytes = opfPath?.let { findEntryCaseInsensitive(textEntries, it) }
        val opfData = opfBytes?.let { parseOpf(it) }

        val coverPath = opfData?.coverHref?.let { resolvePath(opfDir, it) }
        val coverBytes = coverPath?.let { findEntryCaseInsensitive(imageCandidates, it) }
            ?: imageCandidates.entries.firstOrNull { it.key.lowercase().contains("cover") }?.value
            ?: imageCandidates.entries.sortedBy { it.key.lowercase() }.firstOrNull()?.value

        val spineFiles = opfData?.spineHrefs?.map { resolvePath(opfDir, it) }
            ?: textEntries.keys.filter {
                val l = it.lowercase()
                l.endsWith(".xhtml") || l.endsWith(".html") || l.endsWith(".htm")
            }.sorted()

        var totalChars = 0
        for (path in spineFiles) {
            val htmlBytes = findEntryCaseInsensitive(textEntries, path) ?: continue
            val text = htmlToParagraphs(DocumentTextExtractors.decodeBytesWithSmartCharset(htmlBytes)).sumOf { it.length }
            totalChars += text
        }
        val estimatedPages = if (totalChars < 80 && imageCandidates.isNotEmpty()) {
            max(1, imageCandidates.size)
        } else {
            max(1, (totalChars + 1350) / 1400)
        }

        return EpubMetadata(
            title = opfData?.title?.takeIf { it.isNotBlank() }?.let { LanguageDetector.cleanExtractedText(it) },
            author = opfData?.author?.takeIf { it.isNotBlank() }?.let { LanguageDetector.cleanExtractedText(it) },
            coverBytes = coverBytes,
            estimatedPages = estimatedPages,
            language = opfData?.language,
            isRtl = opfData?.isRtl == true
        )
    }

    fun parseFullContent(inputStream: InputStream): EpubBookContent {
        val textEntries = mutableMapOf<String, ByteArray>()
        val imageEntries = mutableMapOf<String, ByteArray>()

        ZipInputStream(inputStream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val name = entry.name.replace("\\", "/")
                    val lower = name.lowercase()
                    when {
                        lower == "meta-inf/container.xml" ||
                            lower.endsWith(".opf") ||
                            lower.endsWith(".xhtml") ||
                            lower.endsWith(".html") ||
                            lower.endsWith(".htm") ||
                            lower.endsWith(".ncx") -> {
                            val bytes = readBounded(zis, 3 * 1024 * 1024)
                            if (bytes != null) textEntries[name] = bytes
                        }
                        lower.endsWith(".jpg") ||
                            lower.endsWith(".jpeg") ||
                            lower.endsWith(".png") ||
                            lower.endsWith(".webp") ||
                            lower.endsWith(".gif") ||
                            lower.endsWith(".bmp") -> {
                            val bytes = readBounded(zis, 6 * 1024 * 1024)
                            if (bytes != null) imageEntries[name] = bytes
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val opfPath = findOpfPath(textEntries)
        val opfDir = opfPath?.substringBeforeLast("/", "")?.takeIf { it.isNotEmpty() } ?: ""
        val opfBytes = opfPath?.let { findEntryCaseInsensitive(textEntries, it) }
        val opfData = opfBytes?.let { parseOpf(it) }

        val spinePaths = opfData?.spineHrefs?.map { resolvePath(opfDir, it) }
            ?: textEntries.keys.filter {
                val l = it.lowercase()
                l.endsWith(".xhtml") || l.endsWith(".html") || l.endsWith(".htm")
            }.sorted()

        val chapters = mutableListOf<EpubChapter>()
        val orderedImages = mutableListOf<ByteArray>()
        val addedKeys = mutableSetOf<String>()

        var detectedHtmlLang: String? = opfData?.language
        var detectedHtmlRtl = opfData?.isRtl == true

        spinePaths.forEachIndexed { index, path ->
            val bytes = findEntryCaseInsensitive(textEntries, path) ?: return@forEachIndexed
            val rawHtml = DocumentTextExtractors.decodeBytesWithSmartCharset(bytes)
            if (detectedHtmlLang.isNullOrBlank()) {
                val langMatch = Regex("""(?:xml:lang|lang)\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE).find(rawHtml)
                detectedHtmlLang = langMatch?.groupValues?.get(1)?.trim()
            }
            if (!detectedHtmlRtl && Regex("""dir\s*=\s*["']rtl["']""", RegexOption.IGNORE_CASE).containsMatchIn(rawHtml)) {
                detectedHtmlRtl = true
            }
            val heading = extractHtmlHeading(rawHtml) ?: "Section ${index + 1}"
            val paragraphs = htmlToParagraphs(rawHtml)
            if (paragraphs.isNotEmpty()) {
                val anchorRegex = Regex("""(?:id|name)\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                val anchors = anchorRegex.findAll(rawHtml)
                    .map { it.groupValues[1].trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
                    .toList()
                chapters.add(
                    EpubChapter(
                        title = heading,
                        paragraphs = paragraphs,
                        href = path,
                        anchors = anchors
                    )
                )
            }

            // Collect referenced images in spine reading order
            val htmlDir = path.substringBeforeLast("/", "").takeIf { it.isNotEmpty() } ?: ""
            val imgRefs = Regex("(?:src|href|xlink:href)\\s*=\\s*[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
                .findAll(rawHtml)
                .map { it.groupValues[1] }
                .filter { ref ->
                    val l = ref.lowercase()
                    l.endsWith(".jpg") || l.endsWith(".jpeg") || l.endsWith(".png") ||
                        l.endsWith(".webp") || l.endsWith(".gif") || l.endsWith(".bmp")
                }
            for (ref in imgRefs) {
                val resolved = resolvePath(htmlDir, ref)
                val imgBytes = findEntryCaseInsensitive(imageEntries, resolved)
                if (imgBytes != null && addedKeys.add(resolved.lowercase())) {
                    orderedImages.add(imgBytes)
                }
            }
        }

        if (orderedImages.isEmpty() && imageEntries.isNotEmpty()) {
            imageEntries.entries.sortedBy { it.key.lowercase() }.forEach {
                orderedImages.add(it.value)
            }
        }

        return EpubBookContent(
            title = opfData?.title?.let { LanguageDetector.cleanExtractedText(it) },
            author = opfData?.author?.let { LanguageDetector.cleanExtractedText(it) },
            chapters = chapters,
            imagePages = orderedImages,
            language = detectedHtmlLang,
            isRtl = detectedHtmlRtl
        )
    }

    private data class OpfParsedData(
        val title: String?,
        val author: String?,
        val coverHref: String?,
        val spineHrefs: List<String>,
        val language: String? = null,
        val isRtl: Boolean = false
    )

    private fun parseXmlDocument(bytes: ByteArray) = runCatching {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
        }
        factory.newDocumentBuilder().parse(ByteArrayInputStream(bytes))
    }.getOrNull()

    private fun findOpfPath(entries: Map<String, ByteArray>): String? {
        val containerBytes = findEntryCaseInsensitive(entries, "META-INF/container.xml")
        if (containerBytes != null) {
            val doc = parseXmlDocument(containerBytes)
            val nodes = doc?.getElementsByTagNameNS("*", "rootfile")
            if (nodes != null && nodes.length > 0) {
                val el = nodes.item(0) as? Element
                val fullPath = el?.getAttribute("full-path")
                if (!fullPath.isNullOrBlank()) return fullPath.replace("\\", "/")
            }
        }
        return entries.keys.firstOrNull { it.lowercase().endsWith(".opf") }
    }

    private fun parseOpf(opfBytes: ByteArray): OpfParsedData {
        val doc = parseXmlDocument(opfBytes)
            ?: return OpfParsedData(null, null, null, emptyList())

        var title: String? = null
        var author: String? = null
        var language: String? = null
        var isRtl = false
        var coverId: String? = null
        var coverHrefByProperty: String? = null
        val manifestMap = mutableMapOf<String, String>()
        val spineIds = mutableListOf<String>()

        val allNodes = doc.getElementsByTagName("*")
        for (i in 0 until allNodes.length) {
            val el = allNodes.item(i) as? Element ?: continue
            val tag = (el.localName ?: el.tagName).substringAfterLast(':').lowercase()
            when (tag) {
                "title" -> {
                    val text = el.textContent?.trim()
                    if (title.isNullOrBlank() && !text.isNullOrBlank()) title = text
                }
                "creator" -> {
                    val text = el.textContent?.trim()
                    if (author.isNullOrBlank() && !text.isNullOrBlank()) author = text
                }
                "language" -> {
                    val text = el.textContent?.trim()
                    if (language.isNullOrBlank() && !text.isNullOrBlank()) {
                        language = text
                        if (text.lowercase().startsWith("ar") || text.equals("ara", ignoreCase = true)) {
                            isRtl = true
                        }
                    }
                }
                "spine" -> {
                    val progression = el.getAttribute("page-progression-direction")
                    if (progression.equals("rtl", ignoreCase = true)) {
                        isRtl = true
                    }
                }
                "meta" -> {
                    val nameAttr = el.getAttribute("name")
                    val contentAttr = el.getAttribute("content")
                    if (nameAttr.equals("cover", ignoreCase = true) && contentAttr.isNotBlank()) {
                        coverId = contentAttr
                    }
                }
                "item" -> {
                    val id = el.getAttribute("id")
                    val href = el.getAttribute("href")
                    val props = el.getAttribute("properties")
                    if (id.isNotBlank() && href.isNotBlank()) {
                        manifestMap[id] = href
                        if (props.contains("cover-image", ignoreCase = true)) {
                            coverHrefByProperty = href
                        }
                    }
                }
                "itemref" -> {
                    val idref = el.getAttribute("idref")
                    if (idref.isNotBlank()) spineIds.add(idref)
                }
            }
        }

        val resolvedCoverHref = coverHrefByProperty
            ?: coverId?.let { manifestMap[it] }
            ?: manifestMap.entries.firstOrNull { (id, href) ->
                (id.contains("cover", ignoreCase = true) || href.contains("cover", ignoreCase = true)) &&
                    (href.endsWith(".jpg", true) || href.endsWith(".jpeg", true) || href.endsWith(".png", true))
            }?.value

        val spineHrefs = spineIds.mapNotNull { manifestMap[it] }

        return OpfParsedData(
            title = title,
            author = author,
            coverHref = resolvedCoverHref,
            spineHrefs = spineHrefs,
            language = language,
            isRtl = isRtl
        )
    }

    private fun resolvePath(baseDir: String, href: String): String {
        val cleanHref = href.substringBefore("#").replace("\\", "/").trimStart('/')
        if (baseDir.isEmpty()) return cleanHref
        val combined = "$baseDir/$cleanHref"
        val segments = mutableListOf<String>()
        for (part in combined.split('/')) {
            when (part) {
                "", "." -> Unit
                ".." -> if (segments.isNotEmpty()) segments.removeAt(segments.lastIndex)
                else -> segments.add(part)
            }
        }
        return segments.joinToString("/")
    }

    private fun findEntryCaseInsensitive(map: Map<String, ByteArray>, target: String): ByteArray? {
        map[target]?.let { return it }
        val decoded = runCatching { java.net.URLDecoder.decode(target, "UTF-8") }.getOrDefault(target)
        map[decoded]?.let { return it }
        return map.entries.firstOrNull {
            it.key.equals(target, ignoreCase = true) || it.key.equals(decoded, ignoreCase = true)
        }?.value
    }

    private fun extractHtmlHeading(html: String): String? {
        val regex = Regex("<(h1|h2|h3|title)[^>]*>(.*?)</\\1>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        val match = regex.find(html) ?: return null
        val cleaned = decodeHtmlEntities(match.groupValues[2].replace(Regex("<[^>]+>"), " "))
            .replace(Regex("\\s+"), " ")
            .trim()
        return cleaned.takeIf { it.isNotBlank() && it.length <= 90 }
    }

    private fun htmlToParagraphs(html: String): List<String> {
        val bodyMatch = Regex("<body[^>]*>(.*)</body>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)).find(html)
        val content = bodyMatch?.groupValues?.get(1) ?: html

        val withoutScripts = content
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

        val withoutTags = withLinks
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("</(p|div|h1|h2|h3|h4|h5|h6|li|blockquote|tr|section|article)>", RegexOption.IGNORE_CASE), "\n\n")
            // Strip inline formatting tags without inserting spaces that would split Arabic words
            .replace(Regex("</?(span|b|i|em|strong|u|s|sup|sub|small|mark|font|bdi|bdo)[^>]*>", RegexOption.IGNORE_CASE), "")
            .replace(Regex("<[^>]+>"), " ")

        val decoded = LanguageDetector.cleanExtractedText(decodeHtmlEntities(withoutTags))
        return decoded
            .split(Regex("\\n\\s*\\n+"))
            .map { block -> block.replace(Regex("[ \\t\\r]+"), " ").replace(Regex(" *\\n *"), "\n").trim() }
            .filter { it.isNotBlank() }
    }

    private fun decodeHtmlEntities(input: String): String {
        var result = input
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&rsquo;", "\u2019")
            .replace("&lsquo;", "\u2018")
            .replace("&rdquo;", "\u201D")
            .replace("&ldquo;", "\u201C")
            .replace("&laquo;", "\u00AB")
            .replace("&raquo;", "\u00BB")
            .replace("&mdash;", "\u2014")
            .replace("&ndash;", "\u2013")
            .replace("&hellip;", "\u2026")

        result = Regex("&#(\\d+);").replace(result) { match ->
            val cp = match.groupValues[1].toIntOrNull()
            if (cp != null && Character.isValidCodePoint(cp)) String(Character.toChars(cp)) else match.value
        }
        result = Regex("&#x([0-9a-fA-F]+);").replace(result) { match ->
            val cp = match.groupValues[1].toIntOrNull(16)
            if (cp != null && Character.isValidCodePoint(cp)) String(Character.toChars(cp)) else match.value
        }
        return result
    }

    private fun readBounded(zis: ZipInputStream, maxBytes: Int): ByteArray? {
        val buffer = ByteArray(8192)
        val out = java.io.ByteArrayOutputStream()
        var total = 0
        while (true) {
            val read = zis.read(buffer)
            if (read <= 0) break
            total += read
            if (total > maxBytes) return null
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }
}
