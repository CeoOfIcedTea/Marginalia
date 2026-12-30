package com.example.data.model

enum class BookFormat(val label: String, val extension: String) {
    PDF("PDF", "pdf"),
    EPUB("EPUB", "epub"),
    TXT("TXT", "txt"),
    DOCX("DOCX", "docx"),
    RTF("RTF", "rtf"),
    MD("MD", "md"),
    HTML("HTML", "html"),
    FB2("FB2", "fb2"),
    DOC("DOC", "doc"),
    IMAGE("IMAGE", "png"),
    CBZ("CBZ", "cbz");

    companion object {
        fun fromExtension(ext: String): BookFormat? {
            return when (ext.lowercase().trimStart('.')) {
                "pdf" -> PDF
                "epub" -> EPUB
                "txt", "text", "log", "csv", "json", "xml", "ini", "yaml", "yml",
                "conf", "cfg", "tex", "srt", "vtt", "sub", "nfo", "properties",
                "sql", "kt", "java", "py", "js", "ts", "c", "cpp", "h", "sh", "css" -> TXT
                "docx" -> DOCX
                "rtf" -> RTF
                "md", "markdown" -> MD
                "html", "htm", "xhtml" -> HTML
                "fb2" -> FB2
                "doc", "odt", "mobi", "azw", "azw3", "djvu", "xps", "oxps", "ppt", "pptx", "xls", "xlsx" -> DOC
                "cbz", "zip" -> CBZ
                else -> null
            }
        }
    }
}

enum class SortOption(val displayName: String) {
    NAME("Name"),
    SIZE("Size"),
    PAGES("Pages"),
    PROGRESS("Progress"),
    RECENT("Recently Read"),
    RECENTLY_ADDED("Recently Added")
}

enum class MusicPlayerFace {
    CLASSIC,
    VINYL_CD,
    MP3_SKIN
}

enum class ReaderFontChoice(val displayName: String) {
    LORA_SERIF("Lora Serif"),
    PLAYFAIR("Playfair"),
    JAKARTA_SANS("Jakarta Sans"),
    JETBRAINS_MONO("JetBrains Mono")
}

enum class ReaderPaperTheme(val displayName: String) {
    CRISP_DAY("Daylight"),
    CREAM_PARCHMENT("Parchment"),
    WARM_SEPIA("Sepia"),
    CHARCOAL_NIGHT("Night"),
    AMOLED_BLACK("AMOLED")
}

enum class ReaderMarginSize(val displayName: String, val horizontalDp: Int) {
    COMPACT("Narrow", 16),
    BALANCED("Balanced", 24),
    WIDE("Wide", 34)
}

enum class ShelfCoverSize(val displayName: String, val scaleMultiplier: Float) {
    COMPACT("Compact", 0.86f),
    STANDARD("Standard", 1.0f),
    COLLECTOR("Showcase", 1.12f)
}

enum class LibraryFilterTab(val displayName: String) {
    ALL("All"),
    IN_PROGRESS("Reading"),
    UNREAD("Unread"),
    COMPLETED("Finished"),
    PDF("PDF"),
    EPUB("EPUB"),
    VISUAL("Comics/CBZ"),
    TEXT("Text/Docs")
}

enum class PageFlipStyle(val displayName: String) {
    SMOOTH_SLIDE("Smooth Slide"),
    BOOK_FOLD("Book Fold"),
    PAPER_FOLD("Paper Fold"),
    PAGE_CURL_3D("3D Page Curl"),
    INSTANT("Instant")
}

enum class BlueLightFilterPreset(val displayName: String, val tintStrength: Float) {
    OFF("Off", 0f),
    EVENING("Evening", 0.22f),
    CANDLELIGHT("Candlelight", 0.44f),
    DEEP_AMBER("Deep Amber", 0.68f)
}

enum class TapZoneMode(val displayName: String) {
    LEFT_RIGHT("Left / Right"),
    TAP_ANYWHERE_NEXT("Tap Next"),
    SWIPE_ONLY("Swipe Only")
}

enum class AppLanguage(val code: String, val nativeLabel: String) {
    ENGLISH("en", "English"),
    ARABIC("ar", "العربية");

    val isRtl: Boolean
        get() = this == ARABIC
}

data class LibraryAppearanceSettings(
    val shelfCoverSize: ShelfCoverSize = ShelfCoverSize.STANDARD,
    val showCoverBadges: Boolean = true
)

data class SavedQuote(
    val id: String,
    val bookTitle: String,
    val author: String,
    val pageNumber: Int,
    val text: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class VocabEntry(
    val id: String,
    val word: String,
    val bookTitle: String,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class ReaderSettings(
    val fontSizeSp: Float = 18f,
    val lineHeightMultiplier: Float = 1.6f,
    val letterSpacingEm: Float = 0.0f,
    val paragraphSpacingDp: Float = 10f,
    val fontChoice: ReaderFontChoice = ReaderFontChoice.LORA_SERIF,
    val paperTheme: ReaderPaperTheme = ReaderPaperTheme.CRISP_DAY,
    val pdfBackgroundTheme: ReaderPaperTheme = ReaderPaperTheme.CRISP_DAY,
    val marginSize: ReaderMarginSize = ReaderMarginSize.BALANCED,
    val justifyText: Boolean = false,
    val keepScreenOn: Boolean = true,
    val warmNightTint: Float = 0.0f,
    val isDualPageMode: Boolean = false,
    val pageFlipAnimation: Boolean = true,
    val pageFlipStyle: PageFlipStyle = PageFlipStyle.SMOOTH_SLIDE,
    val bionicReading: Boolean = false,
    val readingRuler: Boolean = false,
    val rulerPositionFraction: Float = 0.45f,
    val rulerIsDark: Boolean = false,
    val volumeKeyTurn: Boolean = false,
    val screenBrightness: Float = -1f, // -1f uses system brightness
    val eInkGrayscale: Boolean = false,
    val invertVisualColors: Boolean = false,
    val tapZoneMode: TapZoneMode = TapZoneMode.LEFT_RIGHT,
    val hapticPageTurn: Boolean = true,
    val showPageChrome: Boolean = true,
    val visualRotationDeg: Int = 0,
    val ttsSpeed: Float = 1.0f
)

data class BookScanSummary(
    val newlyAdded: Int = 0,
    val updatedExisting: Int = 0,
    val totalInLibrary: Int = 0
)
