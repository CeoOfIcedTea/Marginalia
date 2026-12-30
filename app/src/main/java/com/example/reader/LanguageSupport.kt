package com.example.reader

import java.text.Normalizer
import java.util.Locale

enum class SupportedLanguage(
    val code: String,
    val displayName: String,
    val nativeName: String,
    val isRtl: Boolean,
    val dictionaryLangCode: String,
    val wikipediaCode: String,
    val wiktionaryCode: String,
    val browseKeys: List<String>
) {
    ENGLISH(
        code = "en",
        displayName = "English",
        nativeName = "English",
        isRtl = false,
        dictionaryLangCode = "en",
        wikipediaCode = "en",
        wiktionaryCode = "en",
        browseKeys = ('A'..'Z').map { it.toString() }
    ),
    ARABIC(
        code = "ar",
        displayName = "Arabic",
        nativeName = "العربية",
        isRtl = true,
        dictionaryLangCode = "ar",
        wikipediaCode = "ar",
        wiktionaryCode = "ar",
        browseKeys = listOf(
            "أ", "ب", "ت", "ث", "ج", "ح", "خ", "د", "ذ", "ر", "ز", "س", "ش",
            "ص", "ض", "ط", "ظ", "ع", "غ", "ف", "ق", "ك", "ل", "م", "ن", "ه", "و", "ي"
        )
    ),
    SPANISH(
        code = "es",
        displayName = "Spanish",
        nativeName = "Español",
        isRtl = false,
        dictionaryLangCode = "es",
        wikipediaCode = "es",
        wiktionaryCode = "es",
        browseKeys = ('A'..'Z').map { it.toString() }
    ),
    FRENCH(
        code = "fr",
        displayName = "French",
        nativeName = "Français",
        isRtl = false,
        dictionaryLangCode = "fr",
        wikipediaCode = "fr",
        wiktionaryCode = "fr",
        browseKeys = ('A'..'Z').map { it.toString() }
    ),
    GERMAN(
        code = "de",
        displayName = "German",
        nativeName = "Deutsch",
        isRtl = false,
        dictionaryLangCode = "de",
        wikipediaCode = "de",
        wiktionaryCode = "de",
        browseKeys = ('A'..'Z').map { it.toString() }
    ),
    ITALIAN(
        code = "it",
        displayName = "Italian",
        nativeName = "Italiano",
        isRtl = false,
        dictionaryLangCode = "it",
        wikipediaCode = "it",
        wiktionaryCode = "it",
        browseKeys = ('A'..'Z').map { it.toString() }
    ),
    PORTUGUESE(
        code = "pt",
        displayName = "Portuguese",
        nativeName = "Português",
        isRtl = false,
        dictionaryLangCode = "pt-BR",
        wikipediaCode = "pt",
        wiktionaryCode = "pt",
        browseKeys = ('A'..'Z').map { it.toString() }
    ),
    RUSSIAN(
        code = "ru",
        displayName = "Russian",
        nativeName = "Русский",
        isRtl = false,
        dictionaryLangCode = "ru",
        wikipediaCode = "ru",
        wiktionaryCode = "ru",
        browseKeys = listOf(
            "А", "Б", "В", "Г", "Д", "Е", "Ж", "З", "И", "К", "Л", "М", "Н",
            "О", "П", "Р", "С", "Т", "У", "Ф", "Х", "Ц", "Ч", "Ш", "Э", "Ю", "Я"
        )
    ),
    TURKISH(
        code = "tr",
        displayName = "Turkish",
        nativeName = "Türkçe",
        isRtl = false,
        dictionaryLangCode = "tr",
        wikipediaCode = "tr",
        wiktionaryCode = "tr",
        browseKeys = listOf(
            "A", "B", "C", "Ç", "D", "E", "F", "G", "H", "I", "İ", "K", "L",
            "M", "N", "O", "Ö", "P", "R", "S", "Ş", "T", "U", "Ü", "V", "Y", "Z"
        )
    ),
    CHINESE(
        code = "zh",
        displayName = "Chinese",
        nativeName = "中文",
        isRtl = false,
        dictionaryLangCode = "zh",
        wikipediaCode = "zh",
        wiktionaryCode = "zh",
        browseKeys = emptyList()
    ),
    JAPANESE(
        code = "ja",
        displayName = "Japanese",
        nativeName = "日本語",
        isRtl = false,
        dictionaryLangCode = "ja",
        wikipediaCode = "ja",
        wiktionaryCode = "ja",
        browseKeys = emptyList()
    ),
    KOREAN(
        code = "ko",
        displayName = "Korean",
        nativeName = "한국어",
        isRtl = false,
        dictionaryLangCode = "ko",
        wikipediaCode = "ko",
        wiktionaryCode = "ko",
        browseKeys = emptyList()
    ),
    HINDI(
        code = "hi",
        displayName = "Hindi",
        nativeName = "हिन्दी",
        isRtl = false,
        dictionaryLangCode = "hi",
        wikipediaCode = "hi",
        wiktionaryCode = "hi",
        browseKeys = emptyList()
    );

    fun toLocale(): Locale = Locale.forLanguageTag(code)
}

data class LanguageDetectionResult(
    val language: SupportedLanguage,
    val confidence: Float,
    val isMixedScript: Boolean = false
)

object LanguageDetector {

    private val ARABIC_DIACRITICS_REGEX = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")
    private val BIDI_AND_INVISIBLE_REGEX = Regex("[\\u061C\\u200B-\\u200F\\u202A-\\u202E\\u2060-\\u2069\\uFEFF\\u00AD]")
    private val COMBINING_DIACRITICS_REGEX = Regex("\\p{Mn}+")
    private val WORD_TOKEN_REGEX = Regex("[\\p{L}\\p{M}]+(?:['’\\-][\\p{L}\\p{M}]+)*")
    private val LATIN_WORD_REGEX = Regex("[\\p{IsLatin}]+")
    private val ARABIC_WORD_REGEX = Regex("[\\u0621-\\u064A\\u066E-\\u06D3\\u06EE-\\u06EF\\u06FA-\\u06FC\\u0750-\\u077F\\u0870-\\u08FF]+")

    private val arabicStopWords: Set<String> = setOf(
        "في", "من", "علي", "على", "الي", "إلى", "عن", "مع", "هذا", "هذه", "التي", "الذي",
        "اللذين", "اللتين", "الذين", "اللاتي", "كان", "كانت", "يكون", "تكون", "ان", "إن", "أن",
        "لا", "ما", "هو", "هي", "هم", "هن", "نحن", "انت", "أنت", "انا", "أنا", "كل", "بين",
        "عند", "ذلك", "تلك", "هؤلاء", "قد", "لقد", "ثم", "او", "أو", "بل", "لكن", "حيث", "منذ",
        "حتي", "حتى", "بعد", "قبل", "غير", "كما", "اذا", "إذا", "لان", "لأن", "فان", "فإن",
        "اي", "أي", "بعض", "ليس", "ليست", "لم", "لن", "هل", "كيف", "متي", "متى", "اين", "أين",
        "كتاب", "فصل", "صفحه", "صفحة", "باب", "مقدمه", "مقدمة", "دار", "نشر", "طبعه", "طبعة",
        "الله", "محمد", "العربيه", "العربية", "وال", "وفي", "منها", "منه", "عليه", "عليها",
        "اليه", "اليها", "به", "بها", "لها", "له", "فيها", "فيه", "التى", "الذى", "ولا", "وما"
    ).map { stripArabicDiacriticsOnlySimple(it) }.toSet()

    private fun stripArabicDiacriticsOnlySimple(s: String): String {
        val noMarks = ARABIC_DIACRITICS_REGEX.replace(s, "")
        val sb = StringBuilder(noMarks.length)
        for (ch in noMarks) {
            sb.append(
                when (ch) {
                    'أ', 'إ', 'آ', 'ٱ' -> 'ا'
                    'ى', 'ی', 'ے' -> 'ي'
                    'ة', 'ہ', 'ۃ' -> 'ه'
                    'ؤ' -> 'و'
                    'ئ' -> 'ي'
                    'ک' -> 'ك'
                    else -> ch
                }
            )
        }
        return sb.toString()
    }

    private val stopWords: Map<SupportedLanguage, Set<String>> = mapOf(
        SupportedLanguage.ENGLISH to setOf(
            "the", "and", "of", "to", "in", "is", "that", "it", "for", "with",
            "as", "was", "on", "are", "this", "from", "or", "by", "be", "which",
            "have", "not", "but", "they", "their", "were", "been", "had", "into", "would"
        ),
        SupportedLanguage.SPANISH to setOf(
            "el", "la", "los", "las", "de", "del", "que", "y", "en", "por", "para",
            "con", "una", "uno", "como", "pero", "más", "mas", "es", "son", "su",
            "sus", "entre", "sobre", "cuando", "donde", "esta", "este", "también", "sin"
        ),
        SupportedLanguage.FRENCH to setOf(
            "le", "la", "les", "des", "du", "de", "et", "est", "une", "un", "dans",
            "pour", "avec", "sur", "pas", "qui", "que", "mais", "sont", "cette", "cet",
            "nous", "vous", "ils", "elles", "aux", "par", "plus", "comme", "être"
        ),
        SupportedLanguage.GERMAN to setOf(
            "der", "die", "das", "und", "ist", "nicht", "mit", "auf", "für", "ein",
            "eine", "einer", "von", "zu", "den", "dem", "des", "im", "aus", "als",
            "auch", "sich", "noch", "nach", "über", "wie", "bei", "oder", "sind", "war"
        ),
        SupportedLanguage.ITALIAN to setOf(
            "il", "lo", "la", "gli", "le", "che", "di", "del", "della", "per", "con",
            "una", "uno", "sono", "non", "più", "nel", "nella", "sul", "come", "ma",
            "anche", "questo", "questa", "tra", "fra", "essere", "hanno", "degli", "dei"
        ),
        SupportedLanguage.PORTUGUESE to setOf(
            "o", "os", "as", "não", "nao", "em", "no", "na", "para", "com", "uma",
            "um", "por", "são", "sao", "mais", "dos", "das", "que", "como", "mas",
            "também", "tambem", "entre", "sobre", "quando", "muito", "pela", "pelo", "isso"
        ),
        SupportedLanguage.TURKISH to setOf(
            "ve", "bir", "bu", "için", "icin", "ile", "da", "de", "olan", "olarak",
            "gibi", "çok", "cok", "ama", "daha", "kadar", "ne", "var", "yok", "ben",
            "sen", "biz", "onlar", "veya", "ancak", "göre", "gore", "sonra", "önce"
        )
    )

    fun isArabicChar(ch: Char): Boolean {
        val code = ch.code
        return code in 0x0600..0x06FF ||
            code in 0x0750..0x077F ||
            code in 0x0870..0x08FF ||
            code in 0xFB50..0xFDFF ||
            code in 0xFE70..0xFEFF
    }

    fun isArabicPunctuationOrDigit(ch: Char): Boolean {
        val code = ch.code
        return ch == '،' || ch == '؛' || ch == '؟' || ch == '٪' || ch == '٫' || ch == '٬' ||
            ch == '«' || ch == '»' || code in 0x0660..0x0669 || code in 0x06F0..0x06F9
    }

    fun isArabicDiacritic(ch: Char): Boolean {
        val code = ch.code
        return code in 0x0610..0x061A || code in 0x064B..0x065F ||
            code == 0x0670 || code in 0x06D6..0x06ED || code == 0x0640
    }

    fun isBidiOrInvisibleControl(ch: Char): Boolean {
        val code = ch.code
        return code == 0x061C || code == 0x00AD || code == 0xFEFF ||
            code in 0x200B..0x200F || code in 0x202A..0x202E || code in 0x2060..0x2069
    }

    fun isUnicodeSpaceSeparator(ch: Char): Boolean {
        return ch.isWhitespace() || ch == '\u00A0' || ch == '\u202F' ||
            ch == '\u205F' || ch == '\u3000' || ch.code in 0x2000..0x200A
    }

    fun stripBidiAndInvisibleControls(raw: String): String {
        if (raw.isEmpty()) return ""
        return BIDI_AND_INVISIBLE_REGEX.replace(raw, "")
    }

    fun isArabicScriptText(raw: String): Boolean {
        if (raw.isBlank()) return false
        var arabicLetters = 0
        for (ch in normalizeUnicode(raw)) {
            if (isArabicChar(ch) && ch.isLetter()) {
                arabicLetters++
                if (arabicLetters >= 2) return true
            }
        }
        return false
    }

    fun isRtlChar(ch: Char): Boolean {
        if (isArabicChar(ch)) return true
        val code = ch.code
        if (code in 0x0590..0x05FF) return true
        val dir = Character.getDirectionality(ch)
        return dir == Character.DIRECTIONALITY_RIGHT_TO_LEFT ||
            dir == Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC
    }

    fun isCombiningMark(ch: Char): Boolean {
        val type = Character.getType(ch)
        return type == Character.NON_SPACING_MARK.toInt() ||
            type == Character.COMBINING_SPACING_MARK.toInt() ||
            type == Character.ENCLOSING_MARK.toInt()
    }

    fun normalizeUnicode(raw: String): String {
        if (raw.isEmpty()) return ""
        return Normalizer.normalize(raw, Normalizer.Form.NFKC)
    }

    /**
     * Cleans text extracted from PDFs, EPUBs, DOCX, RTF, HTML, and TXT files:
     * normalizes Arabic Presentation Forms (NFKC) into logical Unicode characters
     * and strips invisible BiDi/soft-hyphen/BOM controls without harming tashkeel.
     */
    fun cleanExtractedText(raw: String): String {
        if (raw.isEmpty()) return ""
        val nfkc = normalizeUnicode(raw)
        val noControls = stripBidiAndInvisibleControls(nfkc)
        return noControls.replace('\u00A0', ' ')
    }

    fun stripArabicDiacriticsAndNormalize(raw: String): String {
        val nfkc = stripBidiAndInvisibleControls(normalizeUnicode(raw))
        val noMarks = ARABIC_DIACRITICS_REGEX.replace(nfkc, "")
        val out = StringBuilder(noMarks.length)
        for (ch in noMarks) {
            out.append(
                when (ch) {
                    'أ', 'إ', 'آ', 'ٱ' -> 'ا'
                    'ى', 'ی', 'ے' -> 'ي'
                    'ة', 'ہ', 'ۃ' -> 'ه'
                    'ؤ' -> 'و'
                    'ئ' -> 'ي'
                    'ک' -> 'ك'
                    '٠' -> '0'
                    '١' -> '1'
                    '٢' -> '2'
                    '٣' -> '3'
                    '٤' -> '4'
                    '٥' -> '5'
                    '٦' -> '6'
                    '٧' -> '7'
                    '٨' -> '8'
                    '٩' -> '9'
                    else -> ch
                }
            )
        }
        return out.toString()
    }

    fun stripArabicDiacriticsOnly(raw: String): String {
        val nfkc = stripBidiAndInvisibleControls(normalizeUnicode(raw))
        return ARABIC_DIACRITICS_REGEX.replace(nfkc, "")
    }

    fun foldLatinAccents(raw: String): String {
        val nfd = Normalizer.normalize(raw, Normalizer.Form.NFD)
        return COMBINING_DIACRITICS_REGEX.replace(nfd, "")
            .replace('ı', 'i')
            .replace('İ', 'I')
            .replace('ß', 's')
    }

    fun normalizeForSearch(raw: String, language: SupportedLanguage? = null): String {
        val nfkc = normalizeUnicode(raw).trim()
        if (nfkc.isEmpty()) return ""
        return if (language == SupportedLanguage.ARABIC || nfkc.any { isArabicChar(it) }) {
            stripArabicDiacriticsAndNormalize(nfkc)
        } else {
            foldLatinAccents(nfkc).lowercase(Locale.ROOT)
        }
    }

    fun matchesSearchToken(haystack: String, needle: String): Boolean {
        if (needle.isBlank()) return false
        val nNeedle = normalizeForSearch(needle)
        val nHay = normalizeForSearch(haystack)
        if (nNeedle.isEmpty() || nHay.isEmpty()) return false
        return nHay.contains(nNeedle, ignoreCase = true)
    }

    /**
     * Finds the exact character range inside [haystack] corresponding to [needle],
     * ignoring Arabic diacritics (tashkeel), tatweel, BiDi controls, alef/ya/ta-marbuta
     * variants, Persian/Urdu glyph forms, and Latin accents.
     */
    fun findNormalizedMatchRange(haystack: String, needle: String): IntRange? {
        if (haystack.isEmpty() || needle.isBlank()) return null
        val isAr = needle.any { isArabicChar(it) } || haystack.any { isArabicChar(it) }
        val foldedNeedle = if (isAr) {
            stripArabicDiacriticsAndNormalize(needle).lowercase(Locale.ROOT)
        } else {
            foldLatinAccents(normalizeUnicode(needle)).lowercase(Locale.ROOT)
        }
        if (foldedNeedle.isEmpty()) return null

        val normSb = StringBuilder(haystack.length)
        val originIndices = IntArray(haystack.length * 2)
        var outLen = 0

        for (i in haystack.indices) {
            val ch = haystack[i]
            if (isBidiOrInvisibleControl(ch)) continue
            if (isAr && isArabicDiacritic(ch)) continue
            val expanded = if (isAr) {
                stripArabicDiacriticsAndNormalize(ch.toString()).lowercase(Locale.ROOT)
            } else {
                foldLatinAccents(normalizeUnicode(ch.toString())).lowercase(Locale.ROOT)
            }
            for (ec in expanded) {
                if (outLen >= originIndices.size) break
                normSb.append(ec)
                originIndices[outLen++] = i
            }
        }
        val matchIdx = normSb.indexOf(foldedNeedle)
        if (matchIdx < 0) return null
        val matchEndNorm = (matchIdx + foldedNeedle.length - 1).coerceAtMost(outLen - 1)
        val startOrig = originIndices[matchIdx]
        val endOrig = originIndices[matchEndNorm] + 1
        return startOrig until endOrig.coerceAtMost(haystack.length + 1)
    }

    /**
     * Aggregates language detection across multiple pages/chapters plus optional metadata
     * hints (e.g., EPUB OPF dc:language or dir="rtl") for resilient book-level accuracy.
     */
    fun detectDocumentLanguage(
        samples: List<String>,
        metadataLanguageTag: String? = null,
        isRtlMetadata: Boolean = false
    ): LanguageDetectionResult {
        val tag = metadataLanguageTag?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val combined = samples.filter { it.isNotBlank() }.take(8).joinToString("\n").take(16_000)
        val contentResult = detectLanguage(combined)

        val metaLang = when {
            tag.startsWith("ar") || tag == "ara" -> SupportedLanguage.ARABIC
            tag.startsWith("es") || tag == "spa" -> SupportedLanguage.SPANISH
            tag.startsWith("fr") || tag == "fra" || tag == "fre" -> SupportedLanguage.FRENCH
            tag.startsWith("de") || tag == "deu" || tag == "ger" -> SupportedLanguage.GERMAN
            tag.startsWith("it") || tag == "ita" -> SupportedLanguage.ITALIAN
            tag.startsWith("pt") || tag == "por" -> SupportedLanguage.PORTUGUESE
            tag.startsWith("ru") || tag == "rus" -> SupportedLanguage.RUSSIAN
            tag.startsWith("tr") || tag == "tur" -> SupportedLanguage.TURKISH
            tag.startsWith("zh") || tag == "zho" || tag == "chi" -> SupportedLanguage.CHINESE
            tag.startsWith("ja") || tag == "jpn" -> SupportedLanguage.JAPANESE
            tag.startsWith("ko") || tag == "kor" -> SupportedLanguage.KOREAN
            tag.startsWith("hi") || tag == "hin" -> SupportedLanguage.HINDI
            tag.startsWith("en") || tag == "eng" -> SupportedLanguage.ENGLISH
            else -> null
        }

        if (contentResult.language == SupportedLanguage.ARABIC && contentResult.confidence >= 0.55f) {
            return contentResult
        }
        if (metaLang == SupportedLanguage.ARABIC) {
            return if (contentResult.language == SupportedLanguage.ARABIC) {
                contentResult.copy(confidence = maxOf(contentResult.confidence, 0.92f))
            } else if (contentResult.confidence < 0.72f) {
                LanguageDetectionResult(SupportedLanguage.ARABIC, 0.85f, contentResult.isMixedScript)
            } else {
                contentResult
            }
        }
        if (isRtlMetadata && contentResult.confidence < 0.65f && combined.any { isArabicChar(it) }) {
            return LanguageDetectionResult(SupportedLanguage.ARABIC, 0.82f, contentResult.isMixedScript)
        }
        if (metaLang != null && contentResult.confidence < 0.55f) {
            return LanguageDetectionResult(metaLang, 0.75f, contentResult.isMixedScript)
        }
        return contentResult
    }

    fun detectLanguage(rawText: String): LanguageDetectionResult {
        val text = cleanExtractedText(rawText)
        if (text.isBlank()) {
            return LanguageDetectionResult(SupportedLanguage.ENGLISH, 0f)
        }

        var arabicCount = 0
        var arabicMarkCount = 0
        var arabicPunctOrDigitCount = 0
        var cyrillicCount = 0
        var kanaCount = 0
        var hanCount = 0
        var hangulCount = 0
        var devanagariCount = 0
        var latinCount = 0

        for (ch in text) {
            if (isArabicDiacritic(ch)) {
                arabicMarkCount++
                continue
            }
            if (isArabicPunctuationOrDigit(ch)) {
                arabicPunctOrDigitCount++
                continue
            }
            if (!ch.isLetter()) continue
            val code = ch.code
            when {
                isArabicChar(ch) -> arabicCount++
                code in 0x0400..0x04FF -> cyrillicCount++
                code in 0x3040..0x30FF || code in 0x31F0..0x31FF -> kanaCount++
                code in 0x4E00..0x9FFF || code in 0x3400..0x4DBF -> hanCount++
                code in 0xAC00..0xD7AF || code in 0x1100..0x11FF || code in 0x3130..0x318F -> hangulCount++
                code in 0x0900..0x097F -> devanagariCount++
                Character.UnicodeScript.of(code) == Character.UnicodeScript.LATIN -> latinCount++
            }
        }

        val totalLetters = (arabicCount + cyrillicCount + kanaCount + hanCount + hangulCount + devanagariCount + latinCount)
            .coerceAtLeast(1)
        val nonLatinCount = totalLetters - latinCount
        val isMixed = latinCount > 4 && nonLatinCount > 4

        // Enhanced Arabic detection: handles short headings ("باب", "في"), heavy tashkeel,
        // Arabic-Indic numerals/punctuation, and academic/technical Arabic pages containing URLs or English citations.
        if (arabicCount >= 2) {
            var arabicStopwordHits = 0
            if (arabicCount >= 4) {
                for (match in ARABIC_WORD_REGEX.findAll(text).take(350)) {
                    val normWord = stripArabicDiacriticsOnlySimple(match.value)
                    if (normWord in arabicStopWords) {
                        arabicStopwordHits++
                        if (arabicStopwordHits >= 8) break
                    }
                }
            }
            val arabicSignalScore = arabicCount + arabicMarkCount * 0.25f + arabicPunctOrDigitCount * 0.6f + arabicStopwordHits * 2.5f
            val strongShortHeading = arabicCount >= 2 && latinCount == 0 && nonLatinCount == arabicCount
            val clearArabicRatio = arabicCount >= 3 && arabicSignalScore >= latinCount * 0.30f
            val dominantArabicWithCitations = arabicCount >= 12 && arabicStopwordHits >= 2 && arabicCount >= latinCount * 0.18f
            val otherNonLatin = maxOf(cyrillicCount, kanaCount + hanCount, hangulCount, devanagariCount)

            if ((strongShortHeading || clearArabicRatio || dominantArabicWithCitations) && arabicCount >= otherNonLatin) {
                val baseShare = arabicCount.toFloat() / totalLetters.toFloat()
                val stopwordBoost = (arabicStopwordHits * 0.045f).coerceAtMost(0.24f)
                val markBoost = if (arabicMarkCount >= 2 || arabicPunctOrDigitCount >= 2) 0.06f else 0f
                val conf = (maxOf(baseShare, 0.58f) + stopwordBoost + markBoost).coerceIn(0.60f, 0.99f)
                return LanguageDetectionResult(SupportedLanguage.ARABIC, conf, isMixed)
            }
        }

        val scriptCounts = listOf(
            SupportedLanguage.ARABIC to arabicCount,
            SupportedLanguage.RUSSIAN to cyrillicCount,
            SupportedLanguage.JAPANESE to (if (kanaCount > 0) kanaCount + hanCount else 0),
            SupportedLanguage.CHINESE to (if (kanaCount == 0) hanCount else 0),
            SupportedLanguage.KOREAN to hangulCount,
            SupportedLanguage.HINDI to devanagariCount
        )

        val bestNonLatin = scriptCounts.maxByOrNull { it.second }
        if (bestNonLatin != null && bestNonLatin.second >= 3 && bestNonLatin.second >= latinCount * 0.45f) {
            val conf = (bestNonLatin.second.toFloat() / totalLetters.toFloat()).coerceIn(0.6f, 0.99f)
            return LanguageDetectionResult(bestNonLatin.first, conf, isMixed)
        }

        // Latin-script disambiguation using stopword frequencies and distinctive diacritics
        val scores = mutableMapOf<SupportedLanguage, Float>()
        val latinLangs = listOf(
            SupportedLanguage.ENGLISH,
            SupportedLanguage.SPANISH,
            SupportedLanguage.FRENCH,
            SupportedLanguage.GERMAN,
            SupportedLanguage.ITALIAN,
            SupportedLanguage.PORTUGUESE,
            SupportedLanguage.TURKISH
        )
        for (lang in latinLangs) scores[lang] = 0f

        var diacriticHits = 0
        for (ch in text) {
            when (ch) {
                '¿', '¡', 'ñ', 'Ñ' -> {
                    scores[SupportedLanguage.SPANISH] = scores.getValue(SupportedLanguage.SPANISH) + 3.5f
                    diacriticHits++
                }
                'á', 'é', 'í', 'ó', 'ú' -> {
                    scores[SupportedLanguage.SPANISH] = scores.getValue(SupportedLanguage.SPANISH) + 0.6f
                    scores[SupportedLanguage.PORTUGUESE] = scores.getValue(SupportedLanguage.PORTUGUESE) + 0.4f
                    if (ch == 'é') scores[SupportedLanguage.FRENCH] = scores.getValue(SupportedLanguage.FRENCH) + 0.7f
                    diacriticHits++
                }
                'à', 'è', 'ê', 'ë', 'î', 'ï', 'ô', 'œ', 'Œ', 'ù', 'û', 'ÿ' -> {
                    scores[SupportedLanguage.FRENCH] = scores.getValue(SupportedLanguage.FRENCH) + 2.0f
                    if (ch == 'è' || ch == 'ì' || ch == 'ò' || ch == 'ù') {
                        scores[SupportedLanguage.ITALIAN] = scores.getValue(SupportedLanguage.ITALIAN) + 1.4f
                    }
                    diacriticHits++
                }
                'ß', 'ä', 'Ä' -> {
                    scores[SupportedLanguage.GERMAN] = scores.getValue(SupportedLanguage.GERMAN) + 3.2f
                    diacriticHits++
                }
                'ã', 'Ã', 'õ', 'Õ' -> {
                    scores[SupportedLanguage.PORTUGUESE] = scores.getValue(SupportedLanguage.PORTUGUESE) + 4.0f
                    diacriticHits++
                }
                'ç', 'Ç' -> {
                    scores[SupportedLanguage.FRENCH] = scores.getValue(SupportedLanguage.FRENCH) + 1.2f
                    scores[SupportedLanguage.PORTUGUESE] = scores.getValue(SupportedLanguage.PORTUGUESE) + 1.2f
                    scores[SupportedLanguage.TURKISH] = scores.getValue(SupportedLanguage.TURKISH) + 1.5f
                    diacriticHits++
                }
                'ğ', 'Ğ', 'ı', 'İ', 'ş', 'Ş' -> {
                    scores[SupportedLanguage.TURKISH] = scores.getValue(SupportedLanguage.TURKISH) + 4.2f
                    diacriticHits++
                }
                'ö', 'Ö', 'ü', 'Ü' -> {
                    scores[SupportedLanguage.GERMAN] = scores.getValue(SupportedLanguage.GERMAN) + 1.6f
                    scores[SupportedLanguage.TURKISH] = scores.getValue(SupportedLanguage.TURKISH) + 1.8f
                    diacriticHits++
                }
                'ì', 'Ì', 'ò', 'Ò' -> {
                    scores[SupportedLanguage.ITALIAN] = scores.getValue(SupportedLanguage.ITALIAN) + 2.6f
                    diacriticHits++
                }
            }
        }

        val words = LATIN_WORD_REGEX.findAll(text.lowercase(Locale.ROOT)).map { it.value }.take(400).toList()
        for (w in words) {
            val folded = foldLatinAccents(w)
            for ((lang, sw) in stopWords) {
                if (w in sw) {
                    scores[lang] = scores.getValue(lang) + 2.2f
                } else if (folded in sw) {
                    scores[lang] = scores.getValue(lang) + 1.4f
                }
            }
        }

        val sorted = scores.entries.sortedByDescending { it.value }
        val top = sorted.firstOrNull()
        val second = sorted.getOrNull(1)
        if (top == null || top.value < 1.5f) {
            return LanguageDetectionResult(SupportedLanguage.ENGLISH, if (latinCount > 0) 0.45f else 0f, isMixed)
        }

        val totalScore = sorted.sumOf { it.value.toDouble() }.toFloat().coerceAtLeast(1f)
        val margin = ((top.value - (second?.value ?: 0f)) / totalScore).coerceIn(0f, 1f)
        val confidence = (0.5f + margin * 0.48f).coerceIn(0.5f, 0.99f)
        return LanguageDetectionResult(top.key, confidence, isMixed)
    }

    fun detectWordLanguage(word: String, fallback: SupportedLanguage = SupportedLanguage.ENGLISH): SupportedLanguage {
        val clean = normalizeUnicode(word).trim()
        if (clean.isEmpty()) return fallback

        var hasKana = false
        var hasHan = false
        for (ch in clean) {
            val code = ch.code
            when {
                isArabicChar(ch) -> return SupportedLanguage.ARABIC
                code in 0x0400..0x04FF -> return SupportedLanguage.RUSSIAN
                code in 0xAC00..0xD7AF || code in 0x1100..0x11FF || code in 0x3130..0x318F -> return SupportedLanguage.KOREAN
                code in 0x0900..0x097F -> return SupportedLanguage.HINDI
                code in 0x3040..0x30FF || code in 0x31F0..0x31FF -> hasKana = true
                code in 0x4E00..0x9FFF || code in 0x3400..0x4DBF -> hasHan = true
            }
        }
        if (hasKana) return SupportedLanguage.JAPANESE
        if (hasHan) return if (fallback == SupportedLanguage.JAPANESE) SupportedLanguage.JAPANESE else SupportedLanguage.CHINESE

        for (ch in clean) {
            when (ch) {
                'ğ', 'Ğ', 'ı', 'İ', 'ş', 'Ş' -> return SupportedLanguage.TURKISH
                'ß' -> return SupportedLanguage.GERMAN
                'ñ', 'Ñ', '¿', '¡' -> return SupportedLanguage.SPANISH
                'ã', 'Ã', 'õ', 'Õ' -> return SupportedLanguage.PORTUGUESE
            }
        }

        val lower = clean.lowercase(Locale.ROOT)
        for ((lang, sw) in stopWords) {
            if (lower in sw) return lang
        }
        return fallback
    }

    fun extractPageKeywords(
        pageText: String,
        language: SupportedLanguage = detectLanguage(pageText).language,
        limit: Int = 14
    ): List<String> {
        val normalized = cleanExtractedText(pageText)
        if (normalized.isBlank()) return emptyList()

        if (language == SupportedLanguage.CHINESE || language == SupportedLanguage.JAPANESE) {
            val cjkTokens = Regex("[\\p{IsHan}\\p{IsHiragana}\\p{IsKatakana}]{1,4}")
                .findAll(normalized)
                .map { it.value }
                .filter { it.isNotBlank() }
                .distinct()
                .take(limit)
                .toList()
            if (cjkTokens.isNotEmpty()) return cjkTokens
        }

        val minLen = when (language) {
            SupportedLanguage.ARABIC, SupportedLanguage.HINDI, SupportedLanguage.KOREAN -> 2
            else -> 3
        }
        return WORD_TOKEN_REGEX.findAll(normalized)
            .map { it.value.trim('-', '\'', '’', '،', '؛', '؟', '«', '»') }
            .filter { token ->
                val baseLen = token.count { it.isLetter() }
                if (baseLen < minLen) return@filter false
                if (language == SupportedLanguage.ARABIC && isArabicScriptText(token)) {
                    val norm = stripArabicDiacriticsOnlySimple(token)
                    if (norm.length <= 2 && norm in arabicStopWords) return@filter false
                }
                true
            }
            .distinctBy { normalizeForSearch(it, language) }
            .take(limit)
            .toList()
    }
}
