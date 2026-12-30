package com.example

import androidx.compose.ui.graphics.luminance
import com.example.audio.AmbientSoundCatalog
import com.example.data.model.BookEntity
import com.example.data.model.BookFormat
import com.example.data.scanner.DocumentTextExtractors
import com.example.data.scanner.EpubParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class MarginaliaCoreTest {

    @Test
    fun `ambient catalog contains 30 unique sounds`() {
        val sounds = AmbientSoundCatalog.allSounds
        assertEquals(30, sounds.size)
        assertEquals(30, sounds.map { it.id }.toSet().size)
    }

    @Test
    fun `book progress and pages left calculation`() {
        val unread = BookEntity(
            uniqueKey = "path:/books/test.pdf",
            uriString = "file:///books/test.pdf",
            fileName = "test.pdf",
            title = "Test Book",
            format = BookFormat.PDF,
            totalPages = 120,
            currentPage = 0,
            lastReadTimestamp = 0L
        )
        assertEquals(0, unread.pagesRead)
        assertEquals(120, unread.pagesLeft)
        assertEquals(0, unread.progressPercent)

        val reading = unread.copy(currentPage = 29, lastReadTimestamp = 1000L)
        assertEquals(30, reading.pagesRead)
        assertEquals(90, reading.pagesLeft)
        assertEquals(25, reading.progressPercent)
    }

    @Test
    fun `epub parser extracts metadata and chapters`() {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry("META-INF/container.xml"))
            zos.write(
                """
                <?xml version="1.0"?>
                <container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
                  <rootfiles>
                    <rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/>
                  </rootfiles>
                </container>
                """.trimIndent().toByteArray()
            )
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("OEBPS/content.opf"))
            zos.write(
                """
                <?xml version="1.0" encoding="utf-8"?>
                <package xmlns="http://www.idpf.org/2007/opf" version="2.0">
                  <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
                    <dc:title>Letters from a Quiet Room</dc:title>
                    <dc:creator>Clara Vance</dc:creator>
                  </metadata>
                  <manifest>
                    <item id="ch1" href="chapter1.xhtml" media-type="application/xhtml+xml"/>
                  </manifest>
                  <spine>
                    <itemref idref="ch1"/>
                  </spine>
                </package>
                """.trimIndent().toByteArray()
            )
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("OEBPS/chapter1.xhtml"))
            zos.write(
                """
                <html><body>
                  <h1>Chapter I</h1>
                  <p>Rain tapped softly against the timber frame&mdash;a calm evening.</p>
                </body></html>
                """.trimIndent().toByteArray()
            )
            zos.closeEntry()
        }

        val content = EpubParser.parseFullContent(ByteArrayInputStream(baos.toByteArray()))
        assertEquals("Letters from a Quiet Room", content.title)
        assertEquals("Clara Vance", content.author)
        assertEquals(1, content.chapters.size)
        assertEquals("Chapter I", content.chapters[0].title)
        assertTrue(content.chapters[0].paragraphs.any { it.contains("\u2014") })
    }

    @Test
    fun `document extractors parse rtf, markdown, docx, and sniff formats`() {
        val rtf = "{\\rtf1\\ansi{\\fonttbl{\\f0 Times;}}\\pard Hello from RTF\\par Second line.}"
        val rtfParas = DocumentTextExtractors.extractRtfParagraphs(rtf.toByteArray())
        assertEquals(2, rtfParas.size)
        assertEquals("Hello from RTF", rtfParas[0])
        assertEquals("Second line.", rtfParas[1])

        val md = "# Prologue\nFirst **bold** line.\n\n## Chapter Two\nSecond line."
        val mdChapters = DocumentTextExtractors.extractMarkdownChapters(md, "Default")
        assertEquals(2, mdChapters.size)
        assertEquals("Prologue", mdChapters[0].title)
        assertEquals("First bold line.", mdChapters[0].paragraphs[0])

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry("word/document.xml"))
            zos.write(
                """
                <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
                  <w:body>
                    <w:p><w:pPr><w:pStyle w:val="Heading1"/></w:pPr><w:r><w:t>Intro</w:t></w:r></w:p>
                    <w:p><w:r><w:t>Body text inside docx.</w:t></w:r></w:p>
                  </w:body>
                </w:document>
                """.trimIndent().toByteArray()
            )
            zos.closeEntry()
        }
        val docxChapters = DocumentTextExtractors.extractDocxChapters(ByteArrayInputStream(baos.toByteArray()), "Doc")
        assertEquals(1, docxChapters.size)
        assertEquals("Intro", docxChapters[0].title)
        assertEquals("Body text inside docx.", docxChapters[0].paragraphs[0])

        assertEquals(BookFormat.PDF, DocumentTextExtractors.sniffFormat("%PDF-1.7".toByteArray(), "unknown.bin", null))
        assertEquals(BookFormat.RTF, DocumentTextExtractors.sniffFormat("{\\rtf1}".toByteArray(), "note", null))
        assertEquals(
            BookFormat.IMAGE,
            DocumentTextExtractors.sniffFormat(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A), "scan.bin", null)
        )
        assertEquals(
            BookFormat.IMAGE,
            DocumentTextExtractors.sniffFormat(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte()), "photo", null)
        )
        assertEquals(BookFormat.CBZ, DocumentTextExtractors.sniffFormat(ByteArray(0), "issue1.cbz", null))
        assertEquals(BookFormat.IMAGE, DocumentTextExtractors.sniffFormat(ByteArray(0), "cover.webp", null))

        assertTrue(DocumentTextExtractors.isReadableTextBytes("Readable text sample.\nLine two.".toByteArray()))
        assertTrue(!DocumentTextExtractors.isReadableTextBytes(byteArrayOf(0x00, 0x01, 0x02, 0x7F, 0x1B, 0x04, 0x05, 0x06)))
    }

    @Test
    fun `epub parser detects image-only spine chapters`() {
        val baos = ByteArrayOutputStream()
        val fakePng = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52
        ) + ByteArray(64)
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry("META-INF/container.xml"))
            zos.write(
                """
                <?xml version="1.0"?>
                <container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
                  <rootfiles>
                    <rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/>
                  </rootfiles>
                </container>
                """.trimIndent().toByteArray()
            )
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("OEBPS/content.opf"))
            zos.write(
                """
                <?xml version="1.0" encoding="utf-8"?>
                <package xmlns="http://www.idpf.org/2007/opf" version="2.0">
                  <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
                    <dc:title>Silent Sketchbook</dc:title>
                  </metadata>
                  <manifest>
                    <item id="p1" href="page1.xhtml" media-type="application/xhtml+xml"/>
                    <item id="img1" href="images/sketch1.png" media-type="image/png"/>
                  </manifest>
                  <spine>
                    <itemref idref="p1"/>
                  </spine>
                </package>
                """.trimIndent().toByteArray()
            )
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("OEBPS/page1.xhtml"))
            zos.write("<html><body><img src=\"images/sketch1.png\"/></body></html>".toByteArray())
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("OEBPS/images/sketch1.png"))
            zos.write(fakePng)
            zos.closeEntry()
        }

        val content = EpubParser.parseFullContent(ByteArrayInputStream(baos.toByteArray()))
        assertEquals("Silent Sketchbook", content.title)
        assertTrue(content.chapters.isEmpty())
        assertEquals(1, content.imagePages.size)
    }

    @Test
    fun `reader settings defaults support page flip animation and dual mode flag`() {
        val defaults = com.example.data.model.ReaderSettings()
        assertTrue(defaults.pageFlipAnimation)
        assertTrue(!defaults.isDualPageMode)
        val dual = defaults.copy(isDualPageMode = true)
        assertTrue(dual.isDualPageMode)
    }

    @Test
    fun `expanded reader and library studio defaults and enums are valid`() {
        assertEquals(3, com.example.data.model.ShelfCoverSize.entries.size)
        assertEquals(5, com.example.data.model.PageFlipStyle.entries.size)
        assertEquals(4, com.example.data.model.BlueLightFilterPreset.entries.size)
        assertEquals(3, com.example.data.model.TapZoneMode.entries.size)
        assertEquals(8, com.example.data.model.LibraryFilterTab.entries.size)

        val shelfDefaults = com.example.data.model.LibraryAppearanceSettings()
        assertEquals(com.example.data.model.ShelfCoverSize.STANDARD, shelfDefaults.shelfCoverSize)
        assertTrue(shelfDefaults.showCoverBadges)

        val readerDefaults = com.example.data.model.ReaderSettings()
        assertTrue(!readerDefaults.bionicReading)
        assertTrue(!readerDefaults.eInkGrayscale)
        assertEquals(0.0f, readerDefaults.letterSpacingEm, 0.001f)
        assertEquals(10f, readerDefaults.paragraphSpacingDp, 0.001f)
        assertEquals(1.0f, readerDefaults.ttsSpeed, 0.001f)
    }

    @Test
    fun `bionic text formatter bolds leading word prefixes`() {
        val formatted = com.example.ui.screens.buildBionicText("Marginalia opens quiet books.")
        assertEquals("Marginalia opens quiet books.", formatted.text)
        assertTrue(formatted.spanStyles.isNotEmpty())
        val firstSpan = formatted.spanStyles.first()
        assertEquals(0, firstSpan.start)
        assertTrue(firstSpan.end in 4..6)
    }

    @Test
    fun `dictionary engine supports A-Z browsing, stem search, and vocab vault merging`() {
        val letterM = com.example.reader.DictionaryEngine.browseOffline(letter = 'M', query = "")
        assertTrue(letterM.isNotEmpty())
        assertTrue(letterM.all { it.word.startsWith("m", ignoreCase = true) })

        val stemMatches = com.example.reader.DictionaryEngine.browseOffline(letter = null, query = "lamenting")
        assertTrue(stemMatches.any { it.word == "lament" })

        val vaultEntry = com.example.data.model.VocabEntry(
            id = "v1",
            word = "petrichor",
            bookTitle = "Garden Notes",
            note = "Earthy scent after rain",
            createdAt = 100L
        )
        val merged = com.example.reader.DictionaryEngine.browseOffline(
            letter = null,
            query = "petrichor",
            vocabVault = listOf(vaultEntry)
        )
        assertEquals(1, merged.size)
        assertEquals("Vocab Vault", merged.first().sourceLabel)
    }

    @Test
    fun `book entity preserves optional ai summary`() {
        val book = BookEntity(
            uniqueKey = "path:/books/odyssey.epub",
            uriString = "file:///books/odyssey.epub",
            fileName = "odyssey.epub",
            title = "The Odyssey",
            format = BookFormat.EPUB,
            aiSummary = "An epic Greek poem following Odysseus on his ten-year journey home."
        )
        assertEquals(
            "An epic Greek poem following Odysseus on his ten-year journey home.",
            book.aiSummary
        )
    }

    @Test
    fun `bookshelf scanner excludes standalone image extensions`() {
        val imageExts = listOf("png", "jpg", "jpeg", "webp", "bmp", "gif", "heic", "avif")
        for (ext in imageExts) {
            assertEquals(null, BookFormat.fromExtension(ext))
        }
        assertEquals(BookFormat.CBZ, BookFormat.fromExtension("cbz"))
        assertEquals("Comics/CBZ", com.example.data.model.LibraryFilterTab.VISUAL.displayName)
    }

    @Test
    fun `adaptive ui typography scales according to device screen size`() {
        val smallPhoneScale = com.example.ui.theme.computeUiTextScale(320f, 568f)
        val standardPhoneScale = com.example.ui.theme.computeUiTextScale(412f, 915f)
        val tabletScale = com.example.ui.theme.computeUiTextScale(800f, 1280f)

        assertTrue(smallPhoneScale < standardPhoneScale)
        assertEquals(1.0f, standardPhoneScale, 0.01f)
        assertTrue(tabletScale > standardPhoneScale)

        val compactType = com.example.ui.theme.createMarginaliaTypography(smallPhoneScale)
        val tabletType = com.example.ui.theme.createMarginaliaTypography(tabletScale)
        assertTrue(compactType.bodyMedium.fontSize.value < tabletType.bodyMedium.fontSize.value)
        assertTrue(compactType.headlineMedium.fontSize.value < tabletType.headlineMedium.fontSize.value)
    }

    @Test
    fun `reader color scheme adapts surface luminance and text contrast across paper themes`() {
        val lightThemes = listOf(
            com.example.data.model.ReaderPaperTheme.CRISP_DAY,
            com.example.data.model.ReaderPaperTheme.CREAM_PARCHMENT,
            com.example.data.model.ReaderPaperTheme.WARM_SEPIA
        )
        val darkThemes = listOf(
            com.example.data.model.ReaderPaperTheme.CHARCOAL_NIGHT,
            com.example.data.model.ReaderPaperTheme.AMOLED_BLACK
        )

        for (eInk in listOf(false, true)) {
            for (theme in lightThemes) {
                val scheme = com.example.ui.theme.readerColorScheme(theme, eInk)
                assertTrue(
                    "Expected light surface for $theme (eInk=$eInk)",
                    scheme.surface.luminance() >= 0.5f
                )
                assertTrue(
                    "Expected dark ink onSurface for $theme (eInk=$eInk)",
                    scheme.onSurface.luminance() < 0.5f
                )
            }
            for (theme in darkThemes) {
                val scheme = com.example.ui.theme.readerColorScheme(theme, eInk)
                assertTrue(
                    "Expected dark surface for $theme (eInk=$eInk)",
                    scheme.surface.luminance() < 0.5f
                )
                assertTrue(
                    "Expected light ink onSurface for $theme (eInk=$eInk)",
                    scheme.onSurface.luminance() >= 0.5f
                )
            }
        }
    }

    @Test
    fun `main menu color scheme adapts strictly to light and dark mode`() {
        val light = com.example.ui.theme.mainMenuColorScheme(isDarkMode = false)
        assertTrue(light.background.luminance() >= 0.5f)
        assertTrue(light.surface.luminance() >= 0.5f)
        assertTrue(light.onBackground.luminance() < 0.5f)
        assertTrue(light.onSurface.luminance() < 0.5f)
        assertTrue(light.onSurfaceVariant.luminance() < 0.3f)

        val dark = com.example.ui.theme.mainMenuColorScheme(isDarkMode = true)
        assertTrue(dark.background.luminance() < 0.5f)
        assertTrue(dark.surface.luminance() < 0.5f)
        assertTrue(dark.onBackground.luminance() >= 0.5f)
        assertTrue(dark.onSurface.luminance() >= 0.5f)
        assertTrue(dark.onSurfaceVariant.luminance() > 0.3f)
    }

    @Test
    fun `app check failure detector recognizes sideload token errors`() {
        assertTrue(com.example.ai.isAppCheckFailureMessage("403 Firebase App Check token is invalid"))
        assertTrue(com.example.ai.isAppCheckFailureMessage("PlayIntegrity attestation failed"))
        org.junit.Assert.assertFalse(com.example.ai.isAppCheckFailureMessage("Socket timeout while reading"))
    }

    @Test
    fun `epub parser preserves links and extracts chapter anchors`() {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry("META-INF/container.xml"))
            zos.write(
                """
                <container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
                  <rootfiles><rootfile full-path="content.opf" media-type="application/oebps-package+xml"/></rootfiles>
                </container>
                """.trimIndent().toByteArray()
            )
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("content.opf"))
            zos.write(
                """
                <package xmlns="http://www.idpf.org/2007/opf" version="2.0">
                  <metadata xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:title>Test Links</dc:title></metadata>
                  <manifest>
                    <item id="c1" href="ch1.xhtml" media-type="application/xhtml+xml"/>
                    <item id="c2" href="ch2.xhtml" media-type="application/xhtml+xml"/>
                  </manifest>
                  <spine><itemref idref="c1"/><itemref idref="c2"/></spine>
                </package>
                """.trimIndent().toByteArray()
            )
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("ch1.xhtml"))
            zos.write(
                """
                <html><body>
                  <h1>Intro</h1>
                  <p>Visit <a href="https://example.com">Example Site</a> or jump to <a href="ch2.xhtml#notes">Chapter Two Notes</a>.</p>
                </body></html>
                """.trimIndent().toByteArray()
            )
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("ch2.xhtml"))
            zos.write(
                """
                <html><body>
                  <h1 id="chapter-2">Chapter Two</h1>
                  <p id="notes">Here are the notes.</p>
                </body></html>
                """.trimIndent().toByteArray()
            )
            zos.closeEntry()
        }

        val content = EpubParser.parseFullContent(ByteArrayInputStream(baos.toByteArray()))
        assertEquals(2, content.chapters.size)

        val ch1 = content.chapters[0]
        assertEquals("ch1.xhtml", ch1.href)
        assertTrue(ch1.paragraphs.any { it.contains("[Example Site](https://example.com)") })
        assertTrue(ch1.paragraphs.any { it.contains("[Chapter Two Notes](ch2.xhtml#notes)") })

        val ch2 = content.chapters[1]
        assertEquals("ch2.xhtml", ch2.href)
        assertTrue(ch2.anchors.contains("chapter-2"))
        assertTrue(ch2.anchors.contains("notes"))
    }

    @Test
    fun `markdown and html extractors preserve hyperlinks`() {
        val md = "# Section A\n\nCheck out [Project](https://github.com/project) and [Section B](#section-b)"
        val chapters = DocumentTextExtractors.extractMarkdownChapters(md, "Default")
        assertEquals(1, chapters.size)
        assertTrue(chapters[0].paragraphs[0].contains("[Project](https://github.com/project)"))
        assertTrue(chapters[0].paragraphs[0].contains("[Section B](#section-b)"))
        assertTrue(chapters[0].anchors.contains("section-a"))

        val html = "<div id='sec-1'><h1>HTML Doc</h1><p>See <a href='https://kotlinlang.org'>Kotlin</a>.</p></div>"
        val htmlChapters = DocumentTextExtractors.extractHtmlOrFb2Chapters(html, "HTML Book")
        assertEquals(1, htmlChapters.size)
        assertTrue(htmlChapters[0].paragraphs.any { it.contains("[Kotlin](https://kotlinlang.org)") })
        assertTrue(htmlChapters[0].anchors.contains("sec-1"))
    }

    @Test
    fun `pdf word boxes support full text assembly, link detection, and selection extraction`() {
        val words = listOf(
            com.example.reader.PdfWordBox(0, "Visit", 0.1f, 0.1f, 0.2f, 0.13f, 0),
            com.example.reader.PdfWordBox(1, "https://example.org/docs.", 0.21f, 0.1f, 0.6f, 0.13f, 0),
            com.example.reader.PdfWordBox(2, "Email", 0.1f, 0.16f, 0.2f, 0.19f, 1),
            com.example.reader.PdfWordBox(3, "reader@example.org", 0.21f, 0.16f, 0.55f, 0.19f, 1),
            com.example.reader.PdfWordBox(4, "www.kotlinlang.org", 0.1f, 0.22f, 0.45f, 0.25f, 2)
        )
        val fullText = com.example.reader.PdfContentExtractor.buildFullTextFromWords(words)
        assertEquals("Visit https://example.org/docs.\nEmail reader@example.org\nwww.kotlinlang.org", fullText)

        val links = com.example.reader.PdfContentExtractor.detectLinksInWordBoxes(words)
        assertEquals(3, links.size)
        assertEquals("https://example.org/docs", links[0].target)
        assertEquals("mailto:reader@example.org", links[1].target)
        assertEquals("https://www.kotlinlang.org", links[2].target)

        val selected = com.example.ui.screens.extractPdfSelectedText(words, 0..2)
        assertEquals("Visit https://example.org/docs.\nEmail", selected)

        val hitWord = com.example.ui.screens.findPdfWordAtNormalizedPoint(words, androidx.compose.ui.geometry.Offset(0.15f, 0.115f))
        assertEquals("Visit", hitWord?.text)

        val hitLink = com.example.ui.screens.findPdfLinkAtNormalizedPoint(links, androidx.compose.ui.geometry.Offset(0.30f, 0.115f))
        assertEquals("https://example.org/docs", hitLink?.target)
    }

    @Test
    fun `pdf viewport transform maps normalized boxes consistently and clamps pan`() {
        val transform = com.example.ui.screens.PdfViewportTransform.compute(
            viewportWidth = 1000f,
            viewportHeight = 2000f,
            pageWidthPt = 500f,
            pageHeightPt = 1000f,
            scale = 1f,
            offsetX = 0f,
            offsetY = 0f
        )
        val rect = transform.toScreenRect(0.2f, 0.3f, 0.5f, 0.4f)
        assertEquals(200f, rect.left, 0.5f)
        assertEquals(600f, rect.top, 0.5f)
        assertEquals(500f, rect.right, 0.5f)
        assertEquals(800f, rect.bottom, 0.5f)

        val roundTrip = transform.toNormalizedPoint(androidx.compose.ui.geometry.Offset(350f, 700f))
        assertEquals(0.35f, roundTrip!!.x, 0.001f)
        assertEquals(0.35f, roundTrip.y, 0.001f)

        val clampedUnzoomed = com.example.ui.screens.PdfViewportTransform.clampOffset(
            viewportWidth = 1000f,
            viewportHeight = 2000f,
            pageWidthPt = 500f,
            pageHeightPt = 1000f,
            scale = 1f,
            rawOffsetX = 400f,
            rawOffsetY = -500f
        )
        assertEquals(0f, clampedUnzoomed.x, 0.001f)
        assertEquals(0f, clampedUnzoomed.y, 0.001f)
    }

    @Test
    fun `page hyperlink detector finds markdown, https, www, mailto, and email links`() {
        val sample = "See [Chapter 3](#3), visit https://example.com/guide., browse www.wikipedia.org/wiki/Kotlin_(programming_language), or email reader@example.org."
        val result = com.example.ui.screens.buildPageAnnotatedText(
            raw = sample,
            useBionic = false,
            highlights = emptyList(),
            linkColor = androidx.compose.ui.graphics.Color.Blue,
            onLinkClick = {}
        )
        assertEquals(4, result.links.size)
        assertEquals("#3", result.links[0].target)
        assertTrue(!result.links[0].isExternal)
        assertEquals("https://example.com/guide", result.links[1].target)
        assertTrue(result.links[1].isExternal)
        assertEquals("https://www.wikipedia.org/wiki/Kotlin_(programming_language)", result.links[2].target)
        assertTrue(result.links[2].isExternal)
        assertEquals("mailto:reader@example.org", result.links[3].target)
        assertTrue(result.links[3].isExternal)
    }

    @Test
    fun `page anchored annotations round trip accurately across zoom and pan`() {
        val base = com.example.ui.screens.PdfViewportTransform.compute(
            viewportWidth = 1000f,
            viewportHeight = 2000f,
            pageWidthPt = 500f,
            pageHeightPt = 1000f,
            scale = 1f,
            offsetX = 0f,
            offsetY = 0f
        )
        val zoomed = com.example.ui.screens.PdfViewportTransform.compute(
            viewportWidth = 1000f,
            viewportHeight = 2000f,
            pageWidthPt = 500f,
            pageHeightPt = 1000f,
            scale = 2.5f,
            offsetX = -220f,
            offsetY = 140f
        )
        // A point on the page at (0.20, 0.20) stays pinned to that exact normalized page coordinate
        val baseScreen = base.toScreenRect(0.20f, 0.20f, 0.20f, 0.20f).topLeft
        val zoomedScreen = zoomed.toScreenRect(0.20f, 0.20f, 0.20f, 0.20f).topLeft

        assertEquals(0.20f, base.toNormalizedPoint(baseScreen)!!.x, 0.001f)
        assertEquals(0.20f, base.toNormalizedPoint(baseScreen)!!.y, 0.001f)
        assertEquals(0.20f, zoomed.toNormalizedPoint(zoomedScreen)!!.x, 0.001f)
        assertEquals(0.20f, zoomed.toNormalizedPoint(zoomedScreen)!!.y, 0.001f)

        // Screen positions must shift with zoom/pan rather than staying fixed to the screen
        assertTrue(kotlin.math.abs(zoomedScreen.x - baseScreen.x) > 100f)
        assertTrue(kotlin.math.abs(zoomedScreen.y - baseScreen.y) > 100f)

        // Clamped conversion keeps handle drags active even past the page edge
        val edgeClamped = zoomed.toNormalizedPointClamped(androidx.compose.ui.geometry.Offset(-5000f, 9999f))
        assertEquals(0f, edgeClamped!!.x, 0.001f)
        assertEquals(1f, edgeClamped.y, 0.001f)
    }

    @Test
    fun `sticky note supports editable title and app check error detector catches recaptcha and 403`() {
        val defaultNote = com.example.data.model.StickyNote(text = "Body line")
        assertEquals("", defaultNote.title)
        val renamed = defaultNote.copy(title = "Chapter 2 Key Idea")
        assertEquals("Chapter 2 Key Idea", renamed.title)

        assertTrue(com.example.ai.isAppCheckFailureMessage("reCAPTCHA attestation failed"))
        assertTrue(com.example.ai.isAppCheckFailureMessage("HTTP 403 PERMISSION_DENIED"))
        assertTrue(com.example.ai.isAppCheckFailureMessage("Firebase App Check token is invalid"))
        assertTrue(!com.example.ai.isAppCheckFailureMessage("Network timeout"))
    }

    @Test
    fun `color wheel maps coordinates to expected hue and saturation`() {
        val center = androidx.compose.ui.geometry.Offset(100f, 100f)
        val radius = 100f

        val (hCenter, sCenter) = com.example.ui.screens.offsetToWheelHsv(center, center, radius)
        assertEquals(0f, hCenter, 0.5f)
        assertEquals(0f, sCenter, 0.001f)

        val (hRight, sRight) = com.example.ui.screens.offsetToWheelHsv(
            androidx.compose.ui.geometry.Offset(200f, 100f), center, radius
        )
        assertEquals(0f, hRight, 0.5f)
        assertEquals(1f, sRight, 0.001f)

        val (hBottom, sBottom) = com.example.ui.screens.offsetToWheelHsv(
            androidx.compose.ui.geometry.Offset(100f, 150f), center, radius
        )
        assertEquals(90f, hBottom, 0.5f)
        assertEquals(0.5f, sBottom, 0.001f)

        val (hLeftClamped, sLeftClamped) = com.example.ui.screens.offsetToWheelHsv(
            androidx.compose.ui.geometry.Offset(-40f, 100f), center, radius
        )
        assertEquals(180f, hLeftClamped, 0.5f)
        assertEquals(1f, sLeftClamped, 0.001f)
    }

    @Test
    fun `reading ruler palette stays independent of page theme and switches strictly between light and dark`() {
        val light = com.example.ui.screens.readingRulerPalette(isDark = false)
        assertTrue(light.bandColor.luminance() > 0.7f)
        assertTrue(light.guideLineColor.luminance() > 0.85f)
        assertTrue(light.handleColor.luminance() > 0.85f)

        val dark = com.example.ui.screens.readingRulerPalette(isDark = true)
        assertTrue(dark.bandColor.luminance() < 0.15f)
        assertTrue(dark.guideLineColor.luminance() < 0.15f)
        assertTrue(dark.handleColor.luminance() < 0.2f)
    }

    @Test
    fun `unified sticky note supports text, pen strokes, highlighter strokes, and text highlights simultaneously`() {
        val penStroke = com.example.data.model.DrawingStroke(
            points = listOf(com.example.data.model.StrokePoint(0.1f, 0.2f), com.example.data.model.StrokePoint(0.6f, 0.2f)),
            colorArgb = 0xFF1565C0L,
            widthDp = 3f,
            isHighlighter = false
        )
        val hlStroke = com.example.data.model.DrawingStroke(
            points = listOf(com.example.data.model.StrokePoint(0.1f, 0.5f), com.example.data.model.StrokePoint(0.8f, 0.5f)),
            colorArgb = 0xFFFFE54CL,
            widthDp = 14f,
            isHighlighter = true
        )
        val note = com.example.data.model.StickyNote(
            title = "Mixed Note",
            text = "Key idea from chapter 4",
            strokes = listOf(penStroke, hlStroke),
            textHighlights = listOf(com.example.data.model.NoteTextHighlightSpan(0, 8, 0xFFFFE54CL))
        )

        assertTrue(note.text.isNotEmpty())
        assertEquals(2, note.strokes.size)
        assertEquals(1, note.strokes.count { !it.isHighlighter })
        assertEquals(1, note.strokes.count { it.isHighlighter })
        assertEquals(1, note.textHighlights.size)

        val annotated = com.example.ui.screens.buildHighlightedNoteAnnotatedString(note.text, note.textHighlights)
        assertEquals(note.text, annotated.text)
        assertEquals(1, annotated.spanStyles.size)
        assertEquals(0, annotated.spanStyles.first().start)
        assertEquals(8, annotated.spanStyles.first().end)
    }

    @Test
    fun `note text highlight spans apply, toggle, replace, and shift cleanly on text edits`() {
        val yellow = 0xFFFFE54CL
        val pink = 0xFFFF9ECBL

        val initial = com.example.ui.screens.applyOrToggleNoteTextHighlight(
            spans = emptyList(),
            start = 6,
            end = 11,
            colorArgb = yellow
        )
        assertEquals(1, initial.size)
        assertEquals(6, initial.first().start)
        assertEquals(11, initial.first().end)

        // Tapping same color on covered range toggles it off
        val toggledOff = com.example.ui.screens.applyOrToggleNoteTextHighlight(
            spans = initial,
            start = 6,
            end = 11,
            colorArgb = yellow
        )
        assertTrue(toggledOff.isEmpty())

        // Applying a different color replaces the overlapping range cleanly
        val recolored = com.example.ui.screens.applyOrToggleNoteTextHighlight(
            spans = initial,
            start = 6,
            end = 11,
            colorArgb = pink
        )
        assertEquals(1, recolored.size)
        assertEquals(pink, recolored.first().colorArgb)

        // Inserting text before a highlight shifts its range accurately
        val shifted = com.example.ui.screens.adjustNoteHighlightSpansForTextEdit(
            oldText = "Hello world",
            newText = "Hello big world",
            spans = initial
        )
        assertEquals(1, shifted.size)
        assertEquals(10, shifted.first().start)
        assertEquals(15, shifted.first().end)

        // Deleting highlighted text drops empty spans
        val deleted = com.example.ui.screens.adjustNoteHighlightSpansForTextEdit(
            oldText = "Hello world",
            newText = "Hello ",
            spans = initial
        )
        assertTrue(deleted.isEmpty())
    }

    @Test
    fun `search highlight applies yellow span style in reflowable text and locates matching pdf words`() {
        val sample = "A quiet lantern illuminates the quiet garden."
        val highlighted = com.example.ui.screens.buildPageAnnotatedText(
            raw = sample,
            useBionic = false,
            highlights = emptyList(),
            linkColor = androidx.compose.ui.graphics.Color.Blue,
            onLinkClick = {},
            searchHighlightQuery = "quiet"
        )
        assertEquals(2, highlighted.firstSearchMatchStart)
        val yellowSpans = highlighted.annotatedString.spanStyles.filter {
            it.item.background == androidx.compose.ui.graphics.Color(0xFFFFEB3B).copy(alpha = 0.88f)
        }
        assertEquals(2, yellowSpans.size)
        assertEquals(2..7, yellowSpans[0].start..yellowSpans[0].end)
        assertEquals(32..37, yellowSpans[1].start..yellowSpans[1].end)

        val words = listOf(
            com.example.reader.PdfWordBox(0, "Quiet", 0.1f, 0.1f, 0.25f, 0.14f, 0),
            com.example.reader.PdfWordBox(1, "reading", 0.27f, 0.1f, 0.45f, 0.14f, 0),
            com.example.reader.PdfWordBox(2, "room", 0.1f, 0.18f, 0.22f, 0.22f, 1),
            com.example.reader.PdfWordBox(3, "notes", 0.24f, 0.18f, 0.38f, 0.22f, 1)
        )
        val singleMatches = com.example.ui.screens.findPdfSearchWordIndices(words, "reading")
        assertEquals(listOf(1..1), singleMatches)

        val crossLineMatches = com.example.ui.screens.findPdfSearchWordIndices(words, "reading\nroom")
        assertEquals(listOf(1..2), crossLineMatches)

        assertTrue(com.example.ui.screens.findPdfSearchWordIndices(words, "missing").isEmpty())
    }

    @Test
    fun `sticky note drawings and highlights keep fixed coordinates and size when note is resized`() {
        val densityScale = 3.0f
        val startPx = androidx.compose.ui.geometry.Offset(60f, 90f)
        val endPx = androidx.compose.ui.geometry.Offset(300f, 150f)

        val pStart = com.example.ui.screens.stickyCanvasPointFromPx(startPx, densityScale)
        val pEnd = com.example.ui.screens.stickyCanvasPointFromPx(endPx, densityScale)
        assertEquals(20f, pStart.x, 0.001f)
        assertEquals(30f, pStart.y, 0.001f)
        assertEquals(100f, pEnd.x, 0.001f)
        assertEquals(50f, pEnd.y, 0.001f)

        // Render before resize (e.g., 256dp x 190dp canvas -> 768px x 570px)
        val beforeStart = com.example.ui.screens.stickyStrokePointToPx(
            point = pStart,
            isDpSpace = true,
            scalePx = densityScale,
            legacyCanvasWidthPx = 768f,
            legacyCanvasHeightPx = 570f
        )
        val beforeEnd = com.example.ui.screens.stickyStrokePointToPx(
            point = pEnd,
            isDpSpace = true,
            scalePx = densityScale,
            legacyCanvasWidthPx = 768f,
            legacyCanvasHeightPx = 570f
        )

        // Render after resizing sticky note wider & taller (380dp x 460dp -> 1140px x 1380px)
        val afterStart = com.example.ui.screens.stickyStrokePointToPx(
            point = pStart,
            isDpSpace = true,
            scalePx = densityScale,
            legacyCanvasWidthPx = 1140f,
            legacyCanvasHeightPx = 1380f
        )
        val afterEnd = com.example.ui.screens.stickyStrokePointToPx(
            point = pEnd,
            isDpSpace = true,
            scalePx = densityScale,
            legacyCanvasWidthPx = 1140f,
            legacyCanvasHeightPx = 1380f
        )

        assertEquals(beforeStart.x, afterStart.x, 0.001f)
        assertEquals(beforeStart.y, afterStart.y, 0.001f)
        assertEquals(beforeEnd.x, afterEnd.x, 0.001f)
        assertEquals(beforeEnd.y, afterEnd.y, 0.001f)

        // Legacy normalized strokes freeze cleanly onto dp coordinates on resize
        val legacyHl = com.example.data.model.DrawingStroke(
            points = listOf(
                com.example.data.model.StrokePoint(0.25f, 0.5f),
                com.example.data.model.StrokePoint(0.75f, 0.5f)
            ),
            colorArgb = 0xFFFFE54CL,
            widthDp = 14f,
            isHighlighter = true,
            isDpSpace = false
        )
        val frozen = com.example.ui.screens.freezeLegacyNoteStrokesToDpSpace(
            strokes = listOf(legacyHl),
            legacyCanvasWidthPx = 600f,
            legacyCanvasHeightPx = 400f,
            scalePx = 2.0f
        ).first()
        assertTrue(frozen.isDpSpace)
        val frozenAfterResize = com.example.ui.screens.stickyStrokePointToPx(
            point = frozen.points[1],
            isDpSpace = frozen.isDpSpace,
            scalePx = 2.0f,
            legacyCanvasWidthPx = 1100f,
            legacyCanvasHeightPx = 900f
        )
        // Must remain at 0.75 * 600 = 450px horizontally, NOT 0.75 * 1100 = 825px
        assertEquals(450f, frozenAfterResize.x, 0.001f)
        assertEquals(200f, frozenAfterResize.y, 0.001f)
    }

    @Test
    fun `stored quote resolves matching library book and 0-based page index`() {
        val duneA = BookEntity(
            id = 1L,
            uniqueKey = "path:/books/dune_a.epub",
            uriString = "file:///books/dune_a.epub",
            fileName = "dune_a.epub",
            title = "Dune",
            author = "Another Author",
            format = BookFormat.EPUB,
            totalPages = 300
        )
        val duneReal = BookEntity(
            id = 2L,
            uniqueKey = "path:/books/dune.epub",
            uriString = "file:///books/dune.epub",
            fileName = "dune.epub",
            title = "  Dune  ",
            author = "Frank Herbert",
            format = BookFormat.EPUB,
            totalPages = 412
        )
        val books = listOf(duneA, duneReal)

        val quoteWithAuthor = com.example.data.model.SavedQuote(
            id = "q1",
            bookTitle = "dune",
            author = "frank   herbert",
            pageNumber = 19,
            text = "Fear is the mind-killer.",
            createdAt = 100L
        )
        val matchedExact = com.example.ui.findBookForQuote(books, quoteWithAuthor)
        assertEquals(2L, matchedExact?.id)
        assertEquals(18, (quoteWithAuthor.pageNumber - 1).coerceAtLeast(0))

        val quoteTitleFallback = com.example.data.model.SavedQuote(
            id = "q2",
            bookTitle = "Dune",
            author = "",
            pageNumber = 1,
            text = "A beginning is the time...",
            createdAt = 200L
        )
        val matchedFallback = com.example.ui.findBookForQuote(books, quoteTitleFallback)
        assertEquals(1L, matchedFallback?.id)
        assertEquals(0, (quoteTitleFallback.pageNumber - 1).coerceAtLeast(0))

        val missingQuote = com.example.data.model.SavedQuote(
            id = "q3",
            bookTitle = "Unknown Book",
            author = "No One",
            pageNumber = 5,
            text = "Elsewhere",
            createdAt = 300L
        )
        assertEquals(null, com.example.ui.findBookForQuote(books, missingQuote))
    }

    @Test
    fun `3d page curl geometry sweeps smoothly from flat to completely turned off-screen`() {
        val width = 1080f
        val height = 2200f

        val bottomTilt = com.example.ui.screens.computeCurlTiltDegrees(0.80f)
        val topTilt = com.example.ui.screens.computeCurlTiltDegrees(0.20f)
        assertTrue(bottomTilt > 0f)
        assertTrue(topTilt < 0f)

        val startGeom = com.example.ui.screens.computePageCurlGeometry(
            width = width,
            height = height,
            progress = 0f,
            thetaDeg = bottomTilt
        )
        // At progress = 0, tangent starts at uPageMax so entire sheet lies flat
        assertEquals(startGeom.uPageMax, startGeom.uTangent, 0.01f)

        val midGeom = com.example.ui.screens.computePageCurlGeometry(
            width = width,
            height = height,
            progress = 0.5f,
            thetaDeg = bottomTilt
        )
        assertTrue(midGeom.radius > startGeom.radius)
        assertTrue(midGeom.uTangent < startGeom.uTangent)

        // Check C0 continuity between back of cylinder (phi = pi) and turned-over flat tail (s = uTangent + pi*R)
        val piF = kotlin.math.PI.toFloat()
        val cylinderEndU = com.example.ui.screens.curlCylinderScreenU(midGeom.uTangent, midGeom.radius, piF)
        val tailStartU = com.example.ui.screens.curlTailScreenU(
            midGeom.uTangent,
            midGeom.radius,
            midGeom.uTangent + piF * midGeom.radius
        )
        assertEquals(midGeom.uTangent, cylinderEndU, 0.01f)
        assertEquals(midGeom.uTangent, tailStartU, 0.01f)

        // Every point on the cylinder stays <= uTangent + radius
        for (step in 0..16) {
            val phi = (step / 16f) * piF
            val u = com.example.ui.screens.curlCylinderScreenU(midGeom.uTangent, midGeom.radius, phi)
            assertTrue(u <= midGeom.uTangent + midGeom.radius + 0.01f)
        }

        val endGeom = com.example.ui.screens.computePageCurlGeometry(
            width = width,
            height = height,
            progress = 1f,
            thetaDeg = bottomTilt
        )
        // At progress = 1, even the cylinder crest has cleared past uPageMin off the left edge
        assertTrue(endGeom.uTangent + endGeom.radius < endGeom.uPageMin)
    }

    @Test
    fun `language detector identifies arabic, cjk, cyrillic, hindi, and latin european languages`() {
        val arabicSample = "الكتاب خير جليس في الأنام يفتح أبواب المعرفة والحكمة"
        val arabicResult = com.example.reader.LanguageDetector.detectLanguage(arabicSample)
        assertEquals(com.example.reader.SupportedLanguage.ARABIC, arabicResult.language)
        assertTrue(arabicResult.confidence >= 0.7f)

        // Presentation forms (NFKC normalization) should also detect as Arabic cleanly
        val presFormsArabic = "\uFE8D\uFEDF\uFEE4\uFECC\uFEAE\uFED3\uFE94 \uFEE7\uFEED\uFEAE"
        assertEquals(
            com.example.reader.SupportedLanguage.ARABIC,
            com.example.reader.LanguageDetector.detectWordLanguage(presFormsArabic)
        )

        assertEquals(
            com.example.reader.SupportedLanguage.SPANISH,
            com.example.reader.LanguageDetector.detectLanguage("El libro sobre la mesa para los estudiantes con una historia muy famosa.").language
        )
        assertEquals(
            com.example.reader.SupportedLanguage.FRENCH,
            com.example.reader.LanguageDetector.detectLanguage("Le livre sur la table pour les étudiants avec une histoire et beaucoup de lumière.").language
        )
        assertEquals(
            com.example.reader.SupportedLanguage.GERMAN,
            com.example.reader.LanguageDetector.detectLanguage("Das Buch über die Geschichte und die Philosophie für eine ruhige Welt.").language
        )
        assertEquals(
            com.example.reader.SupportedLanguage.ITALIAN,
            com.example.reader.LanguageDetector.detectLanguage("Il libro per gli studenti con una storia più bella nella città.").language
        )
        assertEquals(
            com.example.reader.SupportedLanguage.PORTUGUESE,
            com.example.reader.LanguageDetector.detectLanguage("O livro não está sobre a mesa para os leitores com coração e razão.").language
        )
        assertEquals(
            com.example.reader.SupportedLanguage.RUSSIAN,
            com.example.reader.LanguageDetector.detectLanguage("Книга открывает мир знаний и мудрости для каждого читателя.").language
        )
        assertEquals(
            com.example.reader.SupportedLanguage.TURKISH,
            com.example.reader.LanguageDetector.detectLanguage("Bu kitap şehirdeki öğrenciler için çok güzel ve önemli bir hikâye anlatır.").language
        )
        assertEquals(
            com.example.reader.SupportedLanguage.CHINESE,
            com.example.reader.LanguageDetector.detectLanguage("书籍是人类进步的阶梯，阅读让心灵更加宁静。").language
        )
        assertEquals(
            com.example.reader.SupportedLanguage.JAPANESE,
            com.example.reader.LanguageDetector.detectLanguage("本を読むことは静かな旅であり、新しい世界を開きます。").language
        )
        assertEquals(
            com.example.reader.SupportedLanguage.KOREAN,
            com.example.reader.LanguageDetector.detectLanguage("책은 마음의 양식이며 조용한 지혜의 문을 열어줍니다.").language
        )
        assertEquals(
            com.example.reader.SupportedLanguage.HINDI,
            com.example.reader.LanguageDetector.detectLanguage("पुस्तक ज्ञान और विवेक का सबसे सुंदर मार्ग दिखाती है।").language
        )

        val arabicKeywords = com.example.reader.LanguageDetector.extractPageKeywords(
            arabicSample,
            com.example.reader.SupportedLanguage.ARABIC
        )
        assertTrue(arabicKeywords.any { it.contains("الكتاب") })
    }

    @Test
    fun `multilingual dictionary supports arabic stemming, english glosses, and wiktionary parsing`() {
        val arabicEntries = com.example.reader.MultilingualDictionaryCatalog.entriesFor(
            com.example.reader.SupportedLanguage.ARABIC
        )
        assertTrue(arabicEntries.size >= 40)
        assertTrue(arabicEntries.all { it.englishTranslations.isNotEmpty() })

        // Prefix + normalized search matches "والكتاب" to "كِتَاب"
        val stemmed = com.example.reader.DictionaryEngine.browseOffline(
            letterKey = null,
            query = "والكتاب",
            language = com.example.reader.SupportedLanguage.ARABIC
        )
        assertTrue(stemmed.any { it.word.contains("كِتَاب") || it.englishTranslations.contains("book") })

        // Reverse English gloss lookup in Arabic dictionary
        val byEnglish = com.example.reader.DictionaryEngine.browseOffline(
            letterKey = null,
            query = "wisdom",
            language = com.example.reader.SupportedLanguage.ARABIC
        )
        assertTrue(byEnglish.any { it.word == "حكمة" })

        // Every supported non-English language has offline bilingual entries with English translations
        for (lang in com.example.reader.SupportedLanguage.entries.filter { it != com.example.reader.SupportedLanguage.ENGLISH }) {
            val list = com.example.reader.MultilingualDictionaryCatalog.entriesFor(lang)
            assertTrue("Expected offline entries for $lang", list.isNotEmpty())
            assertTrue("Expected English translations for $lang", list.all { it.englishTranslations.isNotEmpty() })
        }

        // Arabic stemmer strips conjunctive prefixes & definite article
        val stems = com.example.reader.DictionaryEngine.stemCandidates(
            "والكتاب",
            com.example.reader.SupportedLanguage.ARABIC
        )
        assertTrue(stems.contains("كتاب"))
        assertEquals(
            "book & volume",
            com.example.reader.DictionaryEngine.stripHtmlTags("<b>book</b> &amp;&nbsp;<i>volume</i>")
        )
    }

    @Test
    fun `arabic pdf search matching and word cleaning tolerate diacritics and presentation forms`() {
        val cleaned = com.example.ui.screens.cleanSelectedWordForLookup("،\uFEDB\uFE98\uFE8E\uFE8F؟")
        assertEquals("كتاب", com.example.reader.LanguageDetector.stripArabicDiacriticsAndNormalize(cleaned))

        val arabicWords = listOf(
            com.example.reader.PdfWordBox(0, "قَرَأْتُ", 0.7f, 0.1f, 0.9f, 0.14f, 0),
            com.example.reader.PdfWordBox(1, "الْكِتَابَ", 0.45f, 0.1f, 0.68f, 0.14f, 0),
            com.example.reader.PdfWordBox(2, "الْجَمِيلَ", 0.2f, 0.1f, 0.43f, 0.14f, 0)
        )
        val matches = com.example.ui.screens.findPdfSearchWordIndices(arabicWords, "الكتاب")
        assertEquals(listOf(1..1), matches)
    }

    @Test
    fun `arabic localization and independent pdf background theme work properly`() {
        val en = com.example.ui.i18n.appStringsFor(com.example.data.model.AppLanguage.ENGLISH)
        val ar = com.example.ui.i18n.appStringsFor(com.example.data.model.AppLanguage.ARABIC)

        assertTrue(com.example.data.model.AppLanguage.ARABIC.isRtl)
        assertTrue(!com.example.data.model.AppLanguage.ENGLISH.isRtl)
        assertTrue(ar.tabLibrary.isNotBlank() && ar.tabLibrary != en.tabLibrary)
        assertTrue(ar.tabAtmosphere.isNotBlank() && ar.tabAtmosphere != en.tabAtmosphere)
        assertTrue(ar.studioTitle.isNotBlank() && ar.studioTitle != en.studioTitle)
        assertTrue(ar.optionsPdfBackground.isNotBlank() && ar.optionsPdfBackground != en.optionsPdfBackground)
        assertTrue(ar.actionDefine.isNotBlank() && ar.actionDefine != en.actionDefine)

        for (theme in com.example.data.model.ReaderPaperTheme.entries) {
            assertTrue(ar.paperThemeLabel(theme).isNotBlank())
            assertTrue(ar.paperThemeLabel(theme) != en.paperThemeLabel(theme))
        }
        for (lang in com.example.reader.SupportedLanguage.entries) {
            assertTrue(ar.supportedLanguageLabel(lang).isNotBlank())
        }

        // PDF background color is independent of paper/UI tone
        val defaults = com.example.data.model.ReaderSettings()
        assertEquals(com.example.data.model.ReaderPaperTheme.CRISP_DAY, defaults.paperTheme)
        assertEquals(com.example.data.model.ReaderPaperTheme.CRISP_DAY, defaults.pdfBackgroundTheme)

        val darkPdfOnCreamUi = defaults.copy(
            paperTheme = com.example.data.model.ReaderPaperTheme.CREAM_PARCHMENT,
            pdfBackgroundTheme = com.example.data.model.ReaderPaperTheme.AMOLED_BLACK
        )
        assertEquals(com.example.data.model.ReaderPaperTheme.CREAM_PARCHMENT, darkPdfOnCreamUi.paperTheme)
        assertEquals(com.example.data.model.ReaderPaperTheme.AMOLED_BLACK, darkPdfOnCreamUi.pdfBackgroundTheme)

        val changedUiOnly = darkPdfOnCreamUi.copy(paperTheme = com.example.data.model.ReaderPaperTheme.WARM_SEPIA)
        assertEquals(com.example.data.model.ReaderPaperTheme.WARM_SEPIA, changedUiOnly.paperTheme)
        assertEquals(com.example.data.model.ReaderPaperTheme.AMOLED_BLACK, changedUiOnly.pdfBackgroundTheme)

        // Arabic singular/dual/plural/hundreds grammar checks
        assertEquals("لا توجد كتب", ar.volumeCountLabel(0))
        assertEquals("كتاب واحد", ar.volumeCountLabel(1))
        assertEquals("كتابان", ar.volumeCountLabel(2))
        assertEquals("5 كتب", ar.volumeCountLabel(5))
        assertEquals("14 كتاباً", ar.volumeCountLabel(14))
        assertEquals("100 كتاب", ar.volumeCountLabel(100))
        assertEquals("105 كتب", ar.volumeCountLabel(105))
        assertEquals("بقيت صفحة واحدة", ar.pagesLeftLabel(1))
        assertEquals("بقيت صفحتان", ar.pagesLeftLabel(2))
        assertEquals("بقيت 7 صفحات", ar.pagesLeftLabel(7))
        assertEquals("بقيت 25 صفحة", ar.pagesLeftLabel(25))
        assertEquals("نتيجتان", ar.sheetSearchMatchesCount(2))
        assertEquals("بقيت ثانيتان", ar.eyeRestSecondsLeft(2))

        // Preloader stays strictly English
        val preloader = com.example.ui.PreloaderUiState()
        assertEquals("Welcome to Marginalia", preloader.message)
    }

    @Test
    fun `bilingual and monolingual arabic dictionary modes work offline`() {
        val enToAr = com.example.reader.DictionaryEngine.browseOfflineForMode(
            mode = com.example.reader.DictionaryLookupMode.EN_TO_AR,
            letterKey = null,
            query = "solitude"
        )
        assertTrue(enToAr.isNotEmpty())
        val solitude = enToAr.first { it.word.equals("solitude", ignoreCase = true) }
        assertTrue(solitude.arabicTranslations.contains("عزلة هادئة"))
        assertEquals(com.example.reader.DictionaryLookupMode.EN_TO_AR, solitude.lookupMode)

        val arToEn = com.example.reader.DictionaryEngine.browseOfflineForMode(
            mode = com.example.reader.DictionaryLookupMode.AR_TO_EN,
            letterKey = null,
            query = "الكتاب"
        )
        assertTrue(arToEn.isNotEmpty())
        val kitabEn = arToEn.first { it.englishTranslations.contains("book") }
        assertEquals(com.example.reader.DictionaryLookupMode.AR_TO_EN, kitabEn.lookupMode)

        val arToAr = com.example.reader.DictionaryEngine.browseOfflineForMode(
            mode = com.example.reader.DictionaryLookupMode.AR_TO_AR,
            letterKey = null,
            query = "كتاب"
        )
        assertTrue(arToAr.isNotEmpty())
        val kitabAr = arToAr.first { it.rootOrMorphology.contains("ك - ت - ب") }
        assertTrue(kitabAr.synonyms.isNotEmpty())
        assertTrue(kitabAr.englishTranslations.isEmpty())
        assertEquals(com.example.reader.DictionaryLookupMode.AR_TO_AR, kitabAr.lookupMode)

        val en = com.example.ui.i18n.appStringsFor(com.example.data.model.AppLanguage.ENGLISH)
        val ar = com.example.ui.i18n.appStringsFor(com.example.data.model.AppLanguage.ARABIC)
        val pairs = listOf(
            en.dictModeAuto to ar.dictModeAuto,
            en.dictModeEnToAr to ar.dictModeEnToAr,
            en.dictModeArToEn to ar.dictModeArToEn,
            en.dictModeArToAr to ar.dictModeArToAr,
            en.dictArabicEquivalentsTitle to ar.dictArabicEquivalentsTitle,
            en.dictPlaceholderEnToAr to ar.dictPlaceholderEnToAr,
            en.dictPlaceholderArToEn to ar.dictPlaceholderArToEn,
            en.dictPlaceholderArToAr to ar.dictPlaceholderArToAr,
            en.dictBtnToArabic to ar.dictBtnToArabic,
            en.dictBtnToEnglish to ar.dictBtnToEnglish,
            en.dictBtnArDefinition to ar.dictBtnArDefinition,
            en.dictBtnArToAr to ar.dictBtnArToAr
        )
        for ((enStr, arStr) in pairs) {
            assertTrue("Expected non-blank English string", enStr.isNotBlank())
            assertTrue("Expected non-blank Arabic string", arStr.isNotBlank())
            assertTrue("Expected localized Arabic string to differ from English: $enStr", enStr != arStr)
        }
    }

    @Test
    fun `enhanced arabic detection handles short headings, mixed academic text, and diacritics`() {
        val shortHeading = com.example.reader.LanguageDetector.detectLanguage("باب")
        assertEquals(com.example.reader.SupportedLanguage.ARABIC, shortHeading.language)

        val heavilyDiacritized = "\u200Fبِسْمِ\u200D اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ ١٢٣، «الحمد لله»؟"
        val diacriticResult = com.example.reader.LanguageDetector.detectLanguage(heavilyDiacritized)
        assertEquals(com.example.reader.SupportedLanguage.ARABIC, diacriticResult.language)
        assertTrue(diacriticResult.confidence >= 0.7f)

        val mixedAcademic = """
            في هذا الفصل نستعرض نظريات المعرفة الحديثة والمنهج العلمي الذي تم تطويره في
            https://example.com/research/paper-2025 وكما ذكر Smith et al. (2024) و IEEE Standards
            ويمكن القول إن هذه النتائج تؤكد أهمية القراءة النقدية والتفكير التحليلي في كل مجال.
        """.trimIndent()
        val mixedResult = com.example.reader.LanguageDetector.detectLanguage(mixedAcademic)
        assertEquals(com.example.reader.SupportedLanguage.ARABIC, mixedResult.language)
        assertTrue(mixedResult.isMixedScript)

        val docMetaOnly = com.example.reader.LanguageDetector.detectDocumentLanguage(
            samples = listOf("123 / 456"),
            metadataLanguageTag = "ar",
            isRtlMetadata = true
        )
        assertEquals(com.example.reader.SupportedLanguage.ARABIC, docMetaOnly.language)
        assertTrue(docMetaOnly.confidence >= 0.8f)
    }

    @Test
    fun `normalized match range locates arabic query inside diacritized text`() {
        val haystack = "قَرَأْتُ الْكِتَابَ الْجَمِيلَ اليَوم"
        val range = com.example.reader.LanguageDetector.findNormalizedMatchRange(haystack, "الكتاب")
        org.junit.Assert.assertNotNull("Expected match range for الكتاب inside diacritized sentence", range)
        val matched = haystack.substring(range!!.first, range.last + 1)
        assertEquals(
            "الكتاب",
            com.example.reader.LanguageDetector.stripArabicDiacriticsAndNormalize(matched)
        )
    }

    @Test
    fun `pdf word box reordering restores logical rtl order while preserving embedded ltr runs`() {
        val lineWords = listOf(
            com.example.reader.PdfWordBox(0, "2024", 0.10f, 0.10f, 0.18f, 0.14f, 0),
            com.example.reader.PdfWordBox(1, "PDF", 0.20f, 0.10f, 0.28f, 0.14f, 0),
            com.example.reader.PdfWordBox(2, "جليس", 0.35f, 0.10f, 0.48f, 0.14f, 0),
            com.example.reader.PdfWordBox(3, "خير", 0.50f, 0.10f, 0.60f, 0.14f, 0),
            com.example.reader.PdfWordBox(4, "الكتاب", 0.62f, 0.10f, 0.78f, 0.14f, 0)
        )
        val reordered = com.example.reader.PdfContentExtractor.reorderLineWordsForReadingOrder(lineWords)
        assertEquals(
            listOf("الكتاب", "خير", "جليس", "2024", "PDF"),
            reordered.map { it.text }
        )
        assertEquals(listOf(0, 1, 2, 3, 4), reordered.map { it.index })
    }

    @Test
    fun `smart charset decoder handles utf8 bom, utf16le, and windows 1256 arabic`() {
        val sample = "مرحبا بكم في مكتبة القراءة العربية"

        // UTF-8 with BOM
        val utf8Bom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + sample.toByteArray(Charsets.UTF_8)
        assertEquals(sample, com.example.data.scanner.DocumentTextExtractors.decodeBytesWithSmartCharset(utf8Bom))

        // UTF-16LE with BOM
        val utf16LeBom = byteArrayOf(0xFF.toByte(), 0xFE.toByte()) + sample.toByteArray(Charsets.UTF_16LE)
        assertEquals(sample, com.example.data.scanner.DocumentTextExtractors.decodeBytesWithSmartCharset(utf16LeBom))

        // UTF-16LE without BOM
        val utf16LeNoBom = sample.toByteArray(Charsets.UTF_16LE)
        assertEquals(sample, com.example.data.scanner.DocumentTextExtractors.decodeBytesWithSmartCharset(utf16LeNoBom))

        // Windows-1256 Arabic
        val cp1256 = java.nio.charset.Charset.forName("windows-1256")
        val cp1256Bytes = sample.toByteArray(cp1256)
        assertEquals(sample, com.example.data.scanner.DocumentTextExtractors.decodeBytesWithSmartCharset(cp1256Bytes))
        assertTrue(com.example.data.scanner.DocumentTextExtractors.isReadableTextBytes(cp1256Bytes))
        assertTrue(com.example.data.scanner.DocumentTextExtractors.isReadableTextBytes(utf16LeNoBom))
    }

    @Test
    fun `rtf extractor decodes unicode and windows 1256 arabic escapes`() {
        val rtfUnicode = """{\rtf1\ansi\uc1 \u1605?\u1585?\u1581?\u1576?\u1575? \u1576?\u1575?\u1604?\u1602?\u1585?\u1575?\u1569?\u1577?\par}"""
            .toByteArray(Charsets.US_ASCII)
        val parasUnicode = com.example.data.scanner.DocumentTextExtractors.extractRtfParagraphs(rtfUnicode)
        assertTrue("Expected Arabic text from RTF \\uN escapes, got $parasUnicode", parasUnicode.any { it.contains("مرحبا بالقراءة") })

        val cp1256 = java.nio.charset.Charset.forName("windows-1256")
        val hexEscapes = "مرحبا بالعالم".toByteArray(cp1256).joinToString("") { "\\'%02x".format(it.toInt() and 0xFF) }
        val rtfCp1256 = """{\rtf1\ansi\ansicpg1256 $hexEscapes\par}""".toByteArray(Charsets.US_ASCII)
        val parasCp1256 = com.example.data.scanner.DocumentTextExtractors.extractRtfParagraphs(rtfCp1256)
        assertTrue("Expected Arabic text from RTF CP1256 hex escapes, got $parasCp1256", parasCp1256.any { it.contains("مرحبا بالعالم") })
    }

    @Test
    fun `epub parser extracts arabic metadata, rtl direction, and keeps inline spans joined`() {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry("META-INF/container.xml"))
            zos.write(
                """
                <container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
                  <rootfiles><rootfile full-path="content.opf" media-type="application/oebps-package+xml"/></rootfiles>
                </container>
                """.trimIndent().toByteArray(Charsets.UTF_8)
            )
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("content.opf"))
            zos.write(
                """
                <package xmlns="http://www.idpf.org/opf/2007/opf" version="3.0">
                  <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
                    <dc:title>رحلة القراءة</dc:title>
                    <dc:language>ar</dc:language>
                  </metadata>
                  <manifest>
                    <item id="c1" href="ch1.xhtml" media-type="application/xhtml+xml"/>
                  </manifest>
                  <spine page-progression-direction="rtl"><itemref idref="c1"/></spine>
                </package>
                """.trimIndent().toByteArray(Charsets.UTF_8)
            )
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("ch1.xhtml"))
            zos.write(
                """
                <html xml:lang="ar" dir="rtl"><body>
                  <h1>الفصل الأول</h1>
                  <p>هذه ك<span>لمة</span> متصلة بدون فواصل.</p>
                </body></html>
                """.trimIndent().toByteArray(Charsets.UTF_8)
            )
            zos.closeEntry()
        }

        val parsed = com.example.data.scanner.EpubParser.parseFullContent(baos.toByteArray().inputStream())
        assertEquals("ar", parsed.language)
        assertTrue(parsed.isRtl)
        val joinedText = parsed.chapters.flatMap { it.paragraphs }.joinToString(" ")
        assertTrue("Expected inline <span> not to split Arabic word: $joinedText", joinedText.contains("كلمة"))
    }

    @Test
    fun `arabic main menu category labels match requested wording`() {
        val ar = com.example.ui.i18n.appStringsFor(com.example.data.model.AppLanguage.ARABIC)
        assertEquals("الكتب المفضّلة", ar.libraryFavoritesChip)
        assertEquals("يتم قراءتها", ar.filterTabLabel(com.example.data.model.LibraryFilterTab.IN_PROGRESS))
    }

    @Test
    fun `english definitions hide arabic translations unless EN_TO_AR mode is selected`() {
        val entryWithArabic = com.example.reader.DictionaryEntry(
            word = "solitude",
            definitions = listOf("The state or situation of being alone."),
            arabicTranslations = listOf("عزلة هادئة", "وحدة"),
            lookupMode = com.example.reader.DictionaryLookupMode.EN_TO_AR
        )
        org.junit.Assert.assertFalse(
            com.example.reader.DictionaryEngine.shouldShowArabicTranslations(
                entryWithArabic,
                com.example.reader.DictionaryLookupMode.AUTO
            )
        )
        org.junit.Assert.assertFalse(
            com.example.reader.DictionaryEngine.shouldShowArabicTranslations(
                entryWithArabic,
                com.example.reader.DictionaryLookupMode.AR_TO_EN
            )
        )
        org.junit.Assert.assertFalse(
            com.example.reader.DictionaryEngine.shouldShowArabicTranslations(
                entryWithArabic,
                com.example.reader.DictionaryLookupMode.AR_TO_AR
            )
        )
        assertTrue(
            com.example.reader.DictionaryEngine.shouldShowArabicTranslations(
                entryWithArabic,
                com.example.reader.DictionaryLookupMode.EN_TO_AR
            )
        )

        val autoEnglish = com.example.reader.DictionaryEngine.browseOfflineForMode(
            mode = com.example.reader.DictionaryLookupMode.AUTO,
            letterKey = null,
            query = "solitude",
            fallbackLanguage = com.example.reader.SupportedLanguage.ENGLISH
        )
        assertTrue(autoEnglish.all { it.arabicTranslations.isEmpty() })

        val enToAr = com.example.reader.DictionaryEngine.browseOfflineForMode(
            mode = com.example.reader.DictionaryLookupMode.EN_TO_AR,
            letterKey = null,
            query = "solitude",
            fallbackLanguage = com.example.reader.SupportedLanguage.ENGLISH
        )
        assertTrue(enToAr.any { it.arabicTranslations.isNotEmpty() })
    }

    @Test
    fun `snippet crop clamping enforces bounds and minimum size`() {
        val clamped = com.example.ui.screens.clampCropRect(
            com.example.ui.screens.NormalizedCropRect(
                left = -0.3f,
                top = 0.95f,
                right = 0.02f,
                bottom = 1.4f
            ),
            minSize = 0.12f
        )
        assertEquals(0f, clamped.left, 0.0001f)
        assertTrue(clamped.top <= 0.88f + 0.0001f)
        assertTrue(clamped.right >= clamped.left + 0.12f - 0.0001f)
        assertTrue(clamped.bottom <= 1f + 0.0001f)
        assertTrue(clamped.bottom >= clamped.top + 0.12f - 0.0001f)
    }

    @Test
    fun `snippet bitmap crop region maps zoomed and panned rects safely`() {
        val centered = com.example.ui.screens.computeBitmapCropRegion(
            bitmapWidth = 1000,
            bitmapHeight = 2000,
            cropRect = com.example.ui.screens.NormalizedCropRect(0.25f, 0.25f, 0.75f, 0.75f),
            zoom = 1f,
            panX = 0f,
            panY = 0f,
            viewportWidth = 500f,
            viewportHeight = 1000f
        )
        assertEquals(250, centered.left)
        assertEquals(500, centered.top)
        assertEquals(500, centered.width)
        assertEquals(1000, centered.height)

        val zoomedOutOfBounds = com.example.ui.screens.computeBitmapCropRegion(
            bitmapWidth = 1000,
            bitmapHeight = 1000,
            cropRect = com.example.ui.screens.NormalizedCropRect(0f, 0f, 1f, 1f),
            zoom = 3f,
            panX = 900f,
            panY = -900f,
            viewportWidth = 500f,
            viewportHeight = 500f
        )
        assertTrue(zoomedOutOfBounds.left in 0 until 1000)
        assertTrue(zoomedOutOfBounds.top in 0 until 1000)
        assertTrue(zoomedOutOfBounds.width >= 1)
        assertTrue(zoomedOutOfBounds.height >= 1)
        assertTrue(zoomedOutOfBounds.left + zoomedOutOfBounds.width <= 1000)
        assertTrue(zoomedOutOfBounds.top + zoomedOutOfBounds.height <= 1000)
    }

    @Test
    fun `snippet filename sanitizer preserves english and arabic letters and removes illegal chars`() {
        val englishName = com.example.ui.screens.sanitizeSnippetFileName(
            bookTitle = "Crime: & / Punishment?",
            pageNumber = 12,
            timestampMs = 1700000000L
        )
        assertEquals("Snippet_Crime_Punishment_p12_1700000000.png", englishName)

        val arabicName = com.example.ui.screens.sanitizeSnippetFileName(
            bookTitle = "ألف ليلة وليلة!",
            pageNumber = 0,
            timestampMs = 42L
        )
        assertEquals("Snippet_ألف_ليلة_وليلة_p1_42.png", arabicName)
    }

    @Test
    fun `snippet localization strings exist in english and arabic`() {
        val en = com.example.ui.i18n.appStringsFor(com.example.data.model.AppLanguage.ENGLISH)
        val ar = com.example.ui.i18n.appStringsFor(com.example.data.model.AppLanguage.ARABIC)
        assertTrue(en.readerSnippetCd.isNotBlank() && ar.readerSnippetCd.isNotBlank())
        assertTrue(en.snippetTitle.isNotBlank() && ar.snippetTitle.isNotBlank())
        assertTrue(en.snippetSave.isNotBlank() && ar.snippetSave.isNotBlank())
        assertTrue(en.snippetSavedMessage.isNotBlank() && ar.snippetSavedMessage.isNotBlank())
        assertTrue(en.snippetTitle != ar.snippetTitle)
        assertTrue(en.snippetSave != ar.snippetSave)
        assertTrue(en.snippetBarWhite.isNotBlank() && ar.snippetBarWhite.isNotBlank())
        assertTrue(en.snippetBarBlack.isNotBlank() && ar.snippetBarBlack.isNotBlank())
        assertEquals("Read in Marginalia", en.snippetReadInMarginalia)
        assertEquals("Read in Marginalia", ar.snippetReadInMarginalia)
        assertTrue(en.snippetFreehandMode.isNotBlank() && ar.snippetFreehandMode.isNotBlank())
        assertTrue(en.snippetStraightLineMode.isNotBlank() && ar.snippetStraightLineMode.isNotBlank())
        assertTrue(en.snippetPickCustomColor.isNotBlank() && ar.snippetPickCustomColor.isNotBlank())
    }

    @Test
    fun `snippet attribution bar dimensions scale to high resolution and respect minimum width`() {
        val (offW, offH) = com.example.ui.screens.computeAttributionBarDimensions(
            croppedWidth = 900,
            barTheme = com.example.ui.screens.SnippetAttributionBarTheme.NONE
        )
        assertEquals(900, offW)
        assertEquals(0, offH)

        val (whiteW, whiteH) = com.example.ui.screens.computeAttributionBarDimensions(
            croppedWidth = 1080,
            barTheme = com.example.ui.screens.SnippetAttributionBarTheme.WHITE
        )
        assertEquals(1440, whiteW)
        assertTrue(whiteH in 196..420)

        val (narrowW, narrowH) = com.example.ui.screens.computeAttributionBarDimensions(
            croppedWidth = 300,
            barTheme = com.example.ui.screens.SnippetAttributionBarTheme.BLACK
        )
        assertEquals(1280, narrowW)
        assertTrue(narrowH in 196..420)
    }

    @Test
    fun `snippet export layout accommodates tiny squares and tall slivers without OOM`() {
        val smallSquare = com.example.ui.screens.computeSnippetExportLayout(
            croppedWidth = 360,
            croppedHeight = 240,
            barTheme = com.example.ui.screens.SnippetAttributionBarTheme.WHITE
        )
        assertEquals(1440, smallSquare.scaledCropWidth)
        assertEquals(960, smallSquare.scaledCropHeight)
        assertEquals(1440, smallSquare.outputWidth)
        assertTrue(smallSquare.barHeight in 196..420)

        val tallSliver = com.example.ui.screens.computeSnippetExportLayout(
            croppedWidth = 150,
            croppedHeight = 2000,
            barTheme = com.example.ui.screens.SnippetAttributionBarTheme.BLACK
        )
        assertEquals(1280, tallSliver.outputWidth)
        assertTrue(tallSliver.scaledCropHeight <= 3200)
        assertTrue(tallSliver.barHeight in 196..420)
    }

    @Test
    fun `snippet crop allows tiny sizes and selects nearest corner cleanly`() {
        val tiny = com.example.ui.screens.clampCropRect(
            com.example.ui.screens.NormalizedCropRect(
                left = 0.50f,
                top = 0.50f,
                right = 0.506f,
                bottom = 0.506f
            )
        )
        assertEquals(0.006f, tiny.right - tiny.left, 0.0005f)
        assertEquals(0.006f, tiny.bottom - tiny.top, 0.0005f)

        val handle = com.example.ui.screens.detectCropHandle(
            pos = androidx.compose.ui.geometry.Offset(132f, 132f),
            left = 100f,
            top = 100f,
            right = 130f,
            bottom = 130f,
            hitRadius = 48f
        )
        assertEquals(com.example.ui.screens.CropDragHandle.BOTTOM_RIGHT, handle)
    }

    @Test
    fun `snippet straight line snapping and segment eraser handle straight lines accurately`() {
        val start = com.example.data.model.StrokePoint(0.1f, 0.5f)
        val nearHorizEnd = com.example.data.model.StrokePoint(0.8f, 0.51f)
        val snappedHoriz = com.example.ui.screens.snapSnippetStraightEndpoint(start, nearHorizEnd, 1000f, 1000f)
        assertEquals(0.8f, snappedHoriz.x, 0.0001f)
        assertEquals(0.5f, snappedHoriz.y, 0.0001f)

        val diagEnd = com.example.data.model.StrokePoint(0.8f, 0.8f)
        val diag = com.example.ui.screens.snapSnippetStraightEndpoint(start, diagEnd, 1000f, 1000f)
        assertEquals(0.8f, diag.x, 0.0001f)
        assertEquals(0.8f, diag.y, 0.0001f)

        val straightStroke = com.example.data.model.DrawingStroke(
            points = listOf(
                com.example.data.model.StrokePoint(0.1f, 0.5f),
                com.example.data.model.StrokePoint(0.9f, 0.5f)
            ),
            colorArgb = 0xFF1A1A1AL,
            widthDp = 4f,
            isHighlighter = false,
            isStraightLine = true
        )
        // Tapping near midpoint should erase the straight line even though endpoints are far away
        val afterMidErase = com.example.ui.screens.eraseNearStroke(
            strokes = listOf(straightStroke),
            point = com.example.data.model.StrokePoint(0.5f, 0.51f),
            threshold = 0.03f
        )
        assertTrue(afterMidErase.isEmpty())

        // Tapping far from the line should keep it
        val afterMissErase = com.example.ui.screens.eraseNearStroke(
            strokes = listOf(straightStroke),
            point = com.example.data.model.StrokePoint(0.5f, 0.8f),
            threshold = 0.03f
        )
        assertEquals(1, afterMissErase.size)
    }

    @Test
    fun `screen color picker maps touch coordinates cleanly across viewports`() {
        assertEquals(
            540 to 960,
            com.example.ui.screens.mapTouchToBitmapPixel(
                touchX = 270f,
                touchY = 480f,
                viewportWidth = 540f,
                viewportHeight = 960f,
                bitmapWidth = 1080,
                bitmapHeight = 1920
            )
        )
        assertEquals(
            0 to 0,
            com.example.ui.screens.mapTouchToBitmapPixel(
                touchX = -25f,
                touchY = -10f,
                viewportWidth = 540f,
                viewportHeight = 960f,
                bitmapWidth = 1080,
                bitmapHeight = 1920
            )
        )
        assertEquals(
            1079 to 1919,
            com.example.ui.screens.mapTouchToBitmapPixel(
                touchX = 999f,
                touchY = 1999f,
                viewportWidth = 540f,
                viewportHeight = 960f,
                bitmapWidth = 1080,
                bitmapHeight = 1920
            )
        )
    }

    @Test
    fun `screen color picker strings are localized in English and Arabic`() {
        val en = com.example.ui.i18n.appStringsFor(com.example.data.model.AppLanguage.ENGLISH)
        val ar = com.example.ui.i18n.appStringsFor(com.example.data.model.AppLanguage.ARABIC)
        assertTrue(en.colorPickerPickFromScreen.isNotBlank() && ar.colorPickerPickFromScreen.isNotBlank())
        assertTrue(en.colorPickerScreenHint.isNotBlank() && ar.colorPickerScreenHint.isNotBlank())
        assertTrue(en.colorPickerReleaseToSelect.isNotBlank() && ar.colorPickerReleaseToSelect.isNotBlank())
        assertTrue(en.colorPickerPickFromScreen != ar.colorPickerPickFromScreen)
    }

    @Test
    fun `snippet crop remapping preserves exact pixel region when attribution bar resizes viewport`() {
        val initialCrop = com.example.ui.screens.NormalizedCropRect(
            left = 0.22f,
            top = 0.18f,
            right = 0.78f,
            bottom = 0.74f
        )
        val beforeRegion = com.example.ui.screens.computeBitmapCropRegion(
            bitmapWidth = 1080,
            bitmapHeight = 2400,
            cropRect = initialCrop,
            zoom = 1f,
            panX = 0f,
            panY = 0f,
            viewportWidth = 1080f,
            viewportHeight = 1650f,
            paddingPx = 36f
        )
        val remappedCrop = com.example.ui.screens.remapCropRectAcrossViewportChange(
            cropRect = initialCrop,
            bitmapWidth = 1080,
            bitmapHeight = 2400,
            oldVpW = 1080f,
            oldVpH = 1650f,
            newVpW = 1080f,
            newVpH = 1380f,
            zoom = 1f,
            panX = 0f,
            panY = 0f,
            paddingPx = 36f
        )
        val afterRegion = com.example.ui.screens.computeBitmapCropRegion(
            bitmapWidth = 1080,
            bitmapHeight = 2400,
            cropRect = remappedCrop,
            zoom = 1f,
            panX = 0f,
            panY = 0f,
            viewportWidth = 1080f,
            viewportHeight = 1380f,
            paddingPx = 36f
        )
        assertTrue(kotlin.math.abs(beforeRegion.left - afterRegion.left) <= 2)
        assertTrue(kotlin.math.abs(beforeRegion.top - afterRegion.top) <= 2)
        assertTrue(kotlin.math.abs(beforeRegion.width - afterRegion.width) <= 3)
        assertTrue(kotlin.math.abs(beforeRegion.height - afterRegion.height) <= 3)
    }

    @Test
    fun `pen, highlighter, sticky note, and text highlight opacity values preserve custom transparency`() {
        val defaultPen = com.example.data.model.DrawingStroke(
            points = listOf(com.example.data.model.StrokePoint(0f, 0f), com.example.data.model.StrokePoint(1f, 1f)),
            colorArgb = 0xFF1A1A1AL,
            widthDp = 3f,
            isHighlighter = false
        )
        val defaultHl = com.example.data.model.DrawingStroke(
            points = listOf(com.example.data.model.StrokePoint(0f, 0f), com.example.data.model.StrokePoint(1f, 1f)),
            colorArgb = 0xFFFFE54CL,
            widthDp = 14f,
            isHighlighter = true
        )
        assertEquals(1f, defaultPen.opacity, 0.001f)
        assertEquals(0.36f, defaultHl.opacity, 0.001f)

        val translucentNote = com.example.data.model.StickyNote(
            text = "Key insight",
            noteOpacity = 0.35f,
            penOpacity = 0.65f,
            highlighterOpacity = 0.22f
        )
        assertEquals(0.35f, translucentNote.noteOpacity, 0.001f)
        assertEquals(0.65f, translucentNote.penOpacity, 0.001f)
        assertEquals(0.22f, translucentNote.highlighterOpacity, 0.001f)

        val noteSpans = com.example.ui.screens.applyOrToggleNoteTextHighlight(
            spans = emptyList(),
            start = 0,
            end = 3,
            colorArgb = 0xFF7FE6FFL,
            opacity = 0.25f
        )
        assertEquals(0.25f, noteSpans.first().opacity, 0.001f)
        val renderedNoteText = com.example.ui.screens.buildHighlightedNoteAnnotatedString("Key insight", noteSpans)
        assertEquals(0.25f, renderedNoteText.spanStyles.first().item.background.alpha, 0.01f)

        val pageResult = com.example.ui.screens.buildPageAnnotatedText(
            raw = "Highlight this passage clearly.",
            useBionic = false,
            highlights = listOf(
                com.example.data.model.TextHighlight(
                    textSnippet = "this passage",
                    colorArgb = 0xFFFF9ECBL,
                    opacity = 0.72f
                )
            ),
            linkColor = androidx.compose.ui.graphics.Color.Blue,
            onLinkClick = {}
        )
        val hlStyle = pageResult.annotatedString.spanStyles.first()
        assertEquals(0.72f, hlStyle.item.background.alpha, 0.01f)
    }

    @Test
    fun `snippet crop resize zooms document in proportionally and preserves exact pixel selection`() {
        val mediumCrop = com.example.ui.screens.NormalizedCropRect(
            left = 0.25f,
            top = 0.25f,
            right = 0.75f,
            bottom = 0.75f
        )
        val mediumBefore = com.example.ui.screens.computeBitmapCropRegion(
            bitmapWidth = 1080,
            bitmapHeight = 1920,
            cropRect = mediumCrop,
            zoom = 1f,
            panX = 0f,
            panY = 0f,
            viewportWidth = 1080f,
            viewportHeight = 1920f,
            paddingPx = 36f
        )
        val mediumFit = com.example.ui.screens.computeCropFitTransform(
            cropRect = mediumCrop,
            bitmapWidth = 1080,
            bitmapHeight = 1920,
            currentZoom = 1f,
            currentPanX = 0f,
            currentPanY = 0f,
            viewportWidth = 1080f,
            viewportHeight = 1920f,
            paddingPx = 36f
        )
        val mediumAfter = com.example.ui.screens.computeBitmapCropRegion(
            bitmapWidth = 1080,
            bitmapHeight = 1920,
            cropRect = mediumFit.cropRect,
            zoom = mediumFit.zoom,
            panX = mediumFit.panX,
            panY = mediumFit.panY,
            viewportWidth = 1080f,
            viewportHeight = 1920f,
            paddingPx = 36f
        )
        assertTrue(mediumFit.zoom > 1.5f)
        assertTrue(kotlin.math.abs(mediumBefore.left - mediumAfter.left) <= 2)
        assertTrue(kotlin.math.abs(mediumBefore.top - mediumAfter.top) <= 2)
        assertTrue(kotlin.math.abs(mediumBefore.width - mediumAfter.width) <= 3)
        assertTrue(kotlin.math.abs(mediumBefore.height - mediumAfter.height) <= 3)

        // Cropping an even smaller region zooms in further
        val tightCrop = com.example.ui.screens.NormalizedCropRect(
            left = 0.35f,
            top = 0.35f,
            right = 0.65f,
            bottom = 0.65f
        )
        val tightFit = com.example.ui.screens.computeCropFitTransform(
            cropRect = tightCrop,
            bitmapWidth = 1080,
            bitmapHeight = 1920,
            currentZoom = mediumFit.zoom,
            currentPanX = mediumFit.panX,
            currentPanY = mediumFit.panY,
            viewportWidth = 1080f,
            viewportHeight = 1920f,
            paddingPx = 36f
        )
        assertTrue(tightFit.zoom > mediumFit.zoom)
    }

    @Test
    fun `english and arabic localizations use exact page statistics labels`() {
        val en = com.example.ui.i18n.appStringsFor(com.example.data.model.AppLanguage.ENGLISH)
        assertEquals("Total Pages", en.detailTotalPagesLabel)
        assertEquals("Read Pages", en.detailPagesReadLabel)
        assertEquals("Pages Left", en.detailPagesLeftLabel)
        val ar = com.example.ui.i18n.appStringsFor(com.example.data.model.AppLanguage.ARABIC)
        assertEquals("إجمالي الصفحات", ar.detailTotalPagesLabel)
        assertEquals("الصفحات المقروءة", ar.detailPagesReadLabel)
        assertEquals("الصفحات المتبقية", ar.detailPagesLeftLabel)
    }

    @Test
    fun `high-res snippet tiling and export preserve native resolution when cropping or zooming deeply`() {
        // 1. At 1x zoom, no extra viewport tile is needed; at 4.5x zoom, tile covers exact visible window with supersampling
        assertEquals(
            null,
            com.example.ui.screens.computeVisiblePageRegionForTile(
                bitmapWidth = 2500,
                bitmapHeight = 3300,
                zoom = 1.0f,
                panX = 0f,
                panY = 0f,
                viewportWidth = 1080f,
                viewportHeight = 1920f
            )
        )

        val zoomedTile = com.example.ui.screens.computeVisiblePageRegionForTile(
            bitmapWidth = 2500,
            bitmapHeight = 3300,
            zoom = 4.5f,
            panX = -150f,
            panY = 120f,
            viewportWidth = 1080f,
            viewportHeight = 1920f,
            paddingPx = 30f,
            maxTileDim = 2400
        )!!
        assertTrue(zoomedTile.normRect.left >= 0f && zoomedTile.normRect.right <= 1f)
        assertTrue(zoomedTile.normRect.right - zoomedTile.normRect.left < 0.35f)
        assertTrue(zoomedTile.outWidth in 32..2400)
        assertTrue(zoomedTile.outHeight in 32..2400)

        // 2. Small deep paragraph crop scales up natively to >= 2400px long edge preserving exact cropped aspect ratio
        val smallNormCrop = com.example.ui.screens.NormalizedCropRect(
            left = 0.25f,
            top = 0.40f,
            right = 0.55f,
            bottom = 0.50f
        )
        val pageAspect = 0.75f
        val (outW, outH) = com.example.ui.screens.computeHiResCropOutputSize(
            normCrop = smallNormCrop,
            pageAspectRatio = pageAspect,
            targetMinLongEdge = 2400,
            maxDimension = 3400
        )
        assertEquals(2400, outW)
        // Expected ratio = (0.30 * 0.75) / 0.10 = 2.25 => 2400 / 2.25 = 1067
        assertEquals(1067, outH)

        // 3. Exact normalized crop region remains accurate under 6x zoom
        val normMapped = com.example.ui.screens.computeNormalizedPageCropRegion(
            bitmapWidth = 2000,
            bitmapHeight = 2000,
            cropRect = com.example.ui.screens.NormalizedCropRect(0.25f, 0.25f, 0.75f, 0.75f),
            zoom = 6f,
            panX = 0f,
            panY = 0f,
            viewportWidth = 1000f,
            viewportHeight = 1000f,
            paddingPx = 0f
        )
        assertTrue(normMapped.right - normMapped.left < 0.10f)
        assertEquals(0.5f, (normMapped.left + normMapped.right) / 2f, 0.002f)
        assertEquals(0.5f, (normMapped.top + normMapped.bottom) / 2f, 0.002f)
    }

    @Test
    fun `google lens upload html posts cropped image directly to lens v3 upload endpoint`() {
        val html = com.example.ui.screens.buildGoogleLensUploadHtml(
            base64Jpeg = "QUJD\nREVG",
            langCode = "ar",
            isDark = true,
            loadingLabel = "Scanning <area> & more"
        )
        assertTrue(html.contains("https://lens.google.com/v3/upload?hl=ar"))
        assertTrue(html.contains("name=\"encoded_image\""))
        assertTrue(html.contains("enctype=\"multipart/form-data\""))
        assertTrue(html.contains("var b64 = \"QUJDREVG\";"))
        assertTrue(html.contains("Scanning &lt;area&gt; &amp; more"))
        assertEquals(
            "Lens_Dune_Book_p12_999.png",
            com.example.ui.screens.buildLensImageFileName("Dune: Book!", 12, 999L)
        )
    }

    @Test
    fun `visual lens grid resize clamps minimum bounds and hit tests handles`() {
        val frame = androidx.compose.ui.geometry.Rect(100f, 200f, 500f, 600f)
        assertEquals(
            com.example.ui.screens.LensHandle.TOP_LEFT,
            com.example.ui.screens.hitTestLensHandle(
                androidx.compose.ui.geometry.Offset(105f, 206f),
                frame,
                cornerRadiusPx = 40f,
                edgeSlopPx = 24f
            )
        )
        assertEquals(
            com.example.ui.screens.LensHandle.MOVE,
            com.example.ui.screens.hitTestLensHandle(
                androidx.compose.ui.geometry.Offset(300f, 400f),
                frame,
                cornerRadiusPx = 40f,
                edgeSlopPx = 24f
            )
        )
        val initial = com.example.ui.screens.NormalizedCropRect(0.2f, 0.2f, 0.8f, 0.8f)
        val shrunk = com.example.ui.screens.applyLensDrag(
            current = initial,
            handle = com.example.ui.screens.LensHandle.TOP_LEFT,
            deltaNormX = 0.9f,
            deltaNormY = 0.9f
        )
        assertTrue(shrunk.right - shrunk.left >= 0.099f)
        assertTrue(shrunk.bottom - shrunk.top >= 0.099f)

        val moved = com.example.ui.screens.applyLensDrag(
            current = initial,
            handle = com.example.ui.screens.LensHandle.MOVE,
            deltaNormX = 0.5f,
            deltaNormY = -0.5f
        )
        assertEquals(1.0f, moved.right, 0.001f)
        assertEquals(0.0f, moved.top, 0.001f)
    }

    @Test
    fun `recently added sort option localizes cleanly and sorts by added timestamp`() {
        val en = com.example.ui.i18n.appStringsFor(com.example.data.model.AppLanguage.ENGLISH)
        val ar = com.example.ui.i18n.appStringsFor(com.example.data.model.AppLanguage.ARABIC)
        assertEquals("Recently Added", en.sortOptionLabel(com.example.data.model.SortOption.RECENTLY_ADDED))
        assertEquals("أُضيف مؤخراً", ar.sortOptionLabel(com.example.data.model.SortOption.RECENTLY_ADDED))
        assertTrue(com.example.data.model.SortOption.entries.contains(com.example.data.model.SortOption.RECENTLY_ADDED))

        val older = com.example.data.model.BookEntity(
            uniqueKey = "older_key",
            uriString = "file:///older.pdf",
            fileName = "older.pdf",
            title = "Older Book",
            author = "Author A",
            format = com.example.data.model.BookFormat.PDF,
            addedTimestamp = 1_000L,
            lastReadTimestamp = 9_000L
        )
        val newer = com.example.data.model.BookEntity(
            uniqueKey = "newer_key",
            uriString = "file:///newer.pdf",
            fileName = "newer.pdf",
            title = "Newer Book",
            author = "Author B",
            format = com.example.data.model.BookFormat.PDF,
            addedTimestamp = 5_000L,
            lastReadTimestamp = 2_000L
        )
        val sortedDesc = listOf(older, newer)
            .sortedWith(compareBy<com.example.data.model.BookEntity> { it.addedTimestamp }.thenBy { it.title })
            .reversed()
        assertEquals(listOf("Newer Book", "Older Book"), sortedDesc.map { it.title })
    }

    @Test
    fun `vinyl tonearm swings onto disc when playing and parks aside when stopped`() {
        val restAngle = com.example.ui.components.computeTonearmTargetAngle(isPlaying = false, progress = 0.6f)
        val playStart = com.example.ui.components.computeTonearmTargetAngle(isPlaying = true, progress = 0f)
        val playEnd = com.example.ui.components.computeTonearmTargetAngle(isPlaying = true, progress = 1f)

        assertEquals(com.example.ui.components.TONEARM_REST_ANGLE_DEG, restAngle, 0.001f)
        assertTrue(playStart > restAngle)
        assertTrue(playEnd > playStart)

        val pivotX = 274f
        val pivotY = 40f
        val armLen = 118f
        val restTip = com.example.ui.components.computeTonearmTip(pivotX, pivotY, armLen, restAngle)
        val playTip = com.example.ui.components.computeTonearmTip(pivotX, pivotY, armLen, playStart)
        assertTrue(restTip.x >= pivotX) // Parked off to the right side cradle
        assertTrue(playTip.x < pivotX)  // Swung left onto the rotating disc

        assertEquals(0f, com.example.ui.components.computePlaybackProgress(500L, 0L), 0.001f)
        assertEquals(0.5f, com.example.ui.components.computePlaybackProgress(60_000L, 120_000L), 0.001f)
        assertEquals("0:00", com.example.ui.components.formatTrackTime(-10L))
        assertEquals("2:05", com.example.ui.components.formatTrackTime(125_000L))
        assertEquals("1:02:05", com.example.ui.components.formatTrackTime(3_725_000L))
    }

    @Test
    fun `music player exposes all three localized faces`() {
        assertEquals(
            listOf(
                com.example.data.model.MusicPlayerFace.CLASSIC,
                com.example.data.model.MusicPlayerFace.VINYL_CD,
                com.example.data.model.MusicPlayerFace.MP3_SKIN
            ),
            com.example.data.model.MusicPlayerFace.entries
        )
        val en = com.example.ui.i18n.appStringsFor(com.example.data.model.AppLanguage.ENGLISH)
        val ar = com.example.ui.i18n.appStringsFor(com.example.data.model.AppLanguage.ARABIC)
        assertEquals("Classic", en.soundscapeFaceClassic)
        assertEquals("كلاسيكي", ar.soundscapeFaceClassic)
        assertEquals("Vinyl", en.soundscapeFaceVinyl)
        assertEquals("أسطوانة", ar.soundscapeFaceVinyl)
        assertEquals("MP3", en.soundscapeFaceMp3)
        assertEquals("MP3", ar.soundscapeFaceMp3)
    }

    @Test
    fun `bookshelf covers and pdf thumbnails preserve exact aspect ratios`() {
        // Portrait A4/letter PDF stays bounded without stretching
        val (pw, ph) = com.example.data.scanner.BookMetadataExtractor.computePdfCoverDimensions(612, 792, maxEdge = 580)
        assertEquals(580, ph)
        assertEquals(612f / 792f, pw.toFloat() / ph.toFloat(), 0.01f)

        // Landscape PDF stays landscape instead of getting squished to 360x400
        val (lw, lh) = com.example.data.scanner.BookMetadataExtractor.computePdfCoverDimensions(792, 612, maxEdge = 580)
        assertEquals(580, lw)
        assertEquals(792f / 612f, lw.toFloat() / lh.toFloat(), 0.01f)

        // Square shelf cover fits inside rectangular slot without cropping
        val (fw, fh) = com.example.ui.components.computeAspectFittedCoverSize(
            maxWidth = 100f,
            maxHeight = 146f,
            imageWidth = 500,
            imageHeight = 500
        )
        assertEquals(100f, fw, 0.01f)
        assertEquals(100f, fh, 0.01f)
    }
}
