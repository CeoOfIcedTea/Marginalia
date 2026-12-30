package com.example.ai

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.example.reader.DictionaryEntry
import com.example.reader.SupportedLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiBookAssistant"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

sealed interface AiStreamState {
    data object Idle : AiStreamState
    data object Loading : AiStreamState
    data class Streaming(val text: String) : AiStreamState
    data class Success(val text: String) : AiStreamState
    data class Error(val message: String) : AiStreamState
}

object AiBookAssistant {

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel: GenerativeModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW keeps latency low safely.
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel: GenerativeModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    fun isInternetAvailable(context: Context): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val active = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(active) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
                    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))
        }.getOrDefault(false)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun buildBookSummaryPrompt(
        title: String,
        author: String,
        formatLabel: String,
        excerptHint: String? = null,
        language: com.example.data.model.AppLanguage = com.example.data.model.AppLanguage.ENGLISH
    ): String {
        val cleanAuthor = if (author.equals("Unknown Author", ignoreCase = true) || author.isBlank()) {
            if (language == com.example.data.model.AppLanguage.ARABIC) "مؤلف غير معروف" else "unknown or uncredited author"
        } else {
            author
        }
        return if (language == com.example.data.model.AppLanguage.ARABIC) {
            buildString {
                appendLine("أنت ناقد أدبي ومحرّر كتب محترف تكتب بأسلوب عربي رفيع وسلس يألفه القارئ العربي.")
                appendLine("اكتب نبذة وافية ومشوّقة ومختصرة عن هذا العمل:")
                appendLine("- العنوان: «$title»")
                appendLine("- المؤلف: $cleanAuthor")
                appendLine("- الصيغة: $formatLabel")
                if (!excerptHint.isNullOrBlank()) {
                    appendLine("- مقتطف من مطلع الكتاب:")
                    appendLine(excerptHint.take(900))
                }
                appendLine()
                appendLine("استند إلى معرفتك الأدبية والتاريخية الموثوقة حول العمل ومؤلفه وسياقه الثقافي إن كان معروفاً، أو استخلص مضمونه بدقة وأمانة من العنوان والمقتطف إن كان مستنداً خاصاً أو بحثياً.")
                appendLine("صُغ النبذة في فقرة سردية واحدة متماسكة (4 إلى 6 جمل) بلغة عربية طبيعية وحيّة تناسب طبيعة العمل (أدبية للروايات والأدب، واضحة ودقيقة للكتب العلمية والفكرية)، وابتعد تماماً عن الترجمة الحرفية أو التراكيب الركيكة. ادمج الفكرة الجوهرية والمحاور الرئيسية والجو العام للعمل وقيمته للقارئ في فقرة واحدة منسجمة دون قوائم أو نقاط أو عناوين فرعية. أعد الفقرة العربية فقط.")
            }
        } else {
            buildString {
                appendLine("You are a widely read literary curator and encyclopedic researcher.")
                appendLine("Create a concise, helpful book summary and reading guide for:")
                appendLine("- Title: \"$title\"")
                appendLine("- Author: $cleanAuthor")
                appendLine("- Document format: $formatLabel")
                if (!excerptHint.isNullOrBlank()) {
                    appendLine("- Opening excerpt from the file:")
                    appendLine(excerptHint.take(900))
                }
                appendLine()
                appendLine("Draw on established literary knowledge, reviews, historical background, and author context when this is a known work, or synthesize accurately from the title and opening excerpt if it is a personal/niche document.")
                appendLine("Write your summary as exactly ONE single, complete, full-featured, concise narrative paragraph (around 4-6 sentences). Do NOT use bullet points, numbered lists, or separate sections/headings. Seamlessly synthesize the premise, major themes, atmosphere, and literary significance into a single rich, cohesive paragraph.")
            }
        }
    }

    fun streamBookSummary(
        context: Context,
        title: String,
        author: String,
        formatLabel: String,
        excerptHint: String? = null,
        language: com.example.data.model.AppLanguage = com.example.data.model.AppLanguage.ENGLISH
    ): Flow<AiStreamState> = streamPrompt(
        context = context,
        offlineMessage = if (language == com.example.data.model.AppLanguage.ARABIC) {
            "تحتاج إلى اتصال بالإنترنت لعرض معلومات الكتاب."
        } else {
            "Internet connection required to load book information."
        },
        prompt = buildBookSummaryPrompt(title, author, formatLabel, excerptHint, language),
        language = language
    )

    suspend fun generateBookSummaryOnce(
        context: Context,
        title: String,
        author: String,
        formatLabel: String,
        excerptHint: String? = null,
        language: com.example.data.model.AppLanguage = com.example.data.model.AppLanguage.ENGLISH
    ): Result<String> {
        val isArabic = language == com.example.data.model.AppLanguage.ARABIC
        if (!isInternetAvailable(context)) {
            return Result.failure(
                IllegalStateException(
                    if (isArabic) "تحتاج إلى اتصال بالإنترنت." else "Internet connection required."
                )
            )
        }
        suspend fun executeSummary(): String {
            val prompt = buildBookSummaryPrompt(title, author, formatLabel, excerptHint, language)
            return runWithFallback { model ->
                val acc = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        acc.append(delta)
                    }
                }
                acc.toString().trim()
            }
        }
        return try {
            ensureAppCheckTokenReady(forceRefresh = false)
            val text = try {
                executeSummary()
            } catch (firstError: Exception) {
                if (firstError is CancellationException) throw firstError
                if (isAppCheckFailureMessage(firstError.localizedMessage)) {
                    val refreshed = ensureAppCheckTokenReady(forceRefresh = true)
                    if (refreshed.success) {
                        executeSummary()
                    } else {
                        throw firstError
                    }
                } else {
                    throw firstError
                }
            }
            if (text.isBlank()) {
                Result.failure(
                    IllegalStateException(
                        if (isArabic) "معلومات الكتاب غير متاحة حالياً." else "Book information is unavailable right now."
                    )
                )
            } else {
                Result.success(text)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Background book summary generation failed", e)
            val fallback = if (isArabic) "تعذّر تحميل نبذة الكتاب حالياً." else "Unable to load book summary right now."
            Result.failure(IllegalStateException(formatAiErrorMessage(e, fallback), e))
        }
    }

    private val bilingualDictionarySchema = Schema.obj(
        properties = mapOf(
            "word" to Schema.string(description = "Canonical dictionary base form (lemma) of the looked-up word"),
            "phonetic" to Schema.string(description = "Transliteration or IPA pronunciation guide"),
            "partOfSpeech" to Schema.string(description = "Part of speech such as noun, verb, adjective (in Arabic for EN_TO_AR and AR_TO_AR modes)"),
            "rootOrMorphology" to Schema.string(
                description = "Arabic root (e.g. الجذر: ك - ت - ب) and plural or verb form when applicable",
                nullable = true
            ),
            "nativeDefinitions" to Schema.array(
                items = Schema.string(),
                description = "1-4 concise, accurate definitions in the target dictionary language"
            ),
            "englishTranslations" to Schema.array(
                items = Schema.string(),
                description = "1-4 accurate English translations and definitions"
            ),
            "arabicTranslations" to Schema.array(
                items = Schema.string(),
                description = "1-4 accurate, natural Arabic equivalents/translations"
            ),
            "example" to Schema.string(
                description = "Short natural example sentence demonstrating the word",
                nullable = true
            ),
            "synonyms" to Schema.array(
                items = Schema.string(),
                description = "Up to 5 synonyms or related base words in the definition language"
            )
        ),
        optionalProperties = listOf("phonetic", "rootOrMorphology", "arabicTranslations", "example", "synonyms")
    )

    private fun bilingualConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = bilingualDictionarySchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryBilingualModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = bilingualConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackBilingualModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = bilingualConfig(ThinkingLevel.MINIMAL)
        )
    }

    private suspend fun <T> runWithFallbackModels(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun lookupBilingualWordWithAi(
        context: Context,
        word: String,
        sourceLanguage: SupportedLanguage,
        pageExcerpt: String = "",
        mode: com.example.reader.DictionaryLookupMode = com.example.reader.DictionaryLookupMode.AUTO
    ): Result<DictionaryEntry> {
        val clean = word.trim()
        if (clean.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter a word to look up."))
        }
        if (!isInternetAvailable(context)) {
            return Result.failure(IllegalStateException("Internet connection required."))
        }

        val prompt = buildString {
            when (mode) {
                com.example.reader.DictionaryLookupMode.EN_TO_AR -> {
                    appendLine("You are an authoritative English-to-Arabic dictionary and translator.")
                    appendLine("Translate and explain the English word or phrase \"$clean\" into natural, idiomatic Modern Standard Arabic for a reader.")
                    if (pageExcerpt.isNotBlank()) {
                        appendLine("Reading context from page:")
                        appendLine(pageExcerpt.take(500))
                    }
                    appendLine("Return:")
                    appendLine("- \"word\": canonical English word/phrase.")
                    appendLine("- \"phonetic\": IPA pronunciation.")
                    appendLine("- \"partOfSpeech\": part of speech in Arabic (e.g. اسم، فعل، صفة، ظرف).")
                    appendLine("- \"arabicTranslations\": 2-5 natural, accurate Arabic equivalents (avoid stiff literal translation).")
                    appendLine("- \"nativeDefinitions\": 1-3 clear, concise definitions written in natural Arabic.")
                    appendLine("- \"englishTranslations\": empty list.")
                    appendLine("- \"synonyms\": up to 5 natural Arabic synonyms.")
                    appendLine("- \"example\": one short English sentence using the word followed by its fluent Arabic translation.")
                }
                com.example.reader.DictionaryLookupMode.AR_TO_EN -> {
                    appendLine("You are an authoritative Arabic-to-English dictionary and linguist.")
                    appendLine("Translate and define the Arabic word or phrase \"$clean\" into clear, natural English for a reader.")
                    if (pageExcerpt.isNotBlank()) {
                        appendLine("Reading context from page:")
                        appendLine(pageExcerpt.take(500))
                    }
                    appendLine("Return:")
                    appendLine("- \"word\": canonical Arabic lemma with accurate diacritics (تشكيل).")
                    appendLine("- \"phonetic\": clear transliteration and IPA.")
                    appendLine("- \"partOfSpeech\": part of speech in English (e.g. noun, verb, adjective, verbal noun).")
                    appendLine("- \"rootOrMorphology\": Arabic triliteral/quadriliteral root and plural/verb form (e.g. Root: ك-ت-ب • pl. كُتُب).")
                    appendLine("- \"englishTranslations\": 2-5 accurate, idiomatic English translations.")
                    appendLine("- \"nativeDefinitions\": 1-3 clear definitions in English explaining nuances if any.")
                    appendLine("- \"arabicTranslations\": empty list.")
                    appendLine("- \"synonyms\": up to 4 related English words.")
                    appendLine("- \"example\": one short Arabic sentence using the word with its English translation.")
                }
                com.example.reader.DictionaryLookupMode.AR_TO_AR -> {
                    appendLine("أنت معجم عربي - عربي موثوق ومتقن بأسلوب يجمع بين دقّة المعاجم العربية الأصيلة وسلاسة الفهم المعاصر.")
                    appendLine("فسّر الكلمة أو العبارة العربية: «$clean»")
                    if (pageExcerpt.isNotBlank()) {
                        appendLine("سياق الورود في الصفحة:")
                        appendLine(pageExcerpt.take(500))
                    }
                    appendLine("أعد القيم التالية بصيغة JSON:")
                    appendLine("- \"word\": أصل الكلمة مع التشكيل الدقيق.")
                    appendLine("- \"phonetic\": نطق الكلمة أو وزنها الصرفي (مثل: فِعَال، فاعِل).")
                    appendLine("- \"partOfSpeech\": نوع الكلمة بالعربية (مثل: اسم، فعل ماضٍ، فعل مضارع، مصدر، صفة).")
                    appendLine("- \"rootOrMorphology\": الجذر اللغوي والجمع أو التصريف الأساسي (مثل: الجذر: ك - ت - ب • الجمع: كُتُب).")
                    appendLine("- \"nativeDefinitions\": 1 إلى 4 معانٍ دقيقة وواضحة بالعربية الفصحى السلسة.")
                    appendLine("- \"englishTranslations\": قائمة فارغة [].")
                    appendLine("- \"arabicTranslations\": قائمة فارغة [].")
                    appendLine("- \"synonyms\": حتى 5 مرادفات عربية أصيلة.")
                    appendLine("- \"example\": جملة عربية فصيحة وطبيعية توضّح استعمال الكلمة.")
                }
                com.example.reader.DictionaryLookupMode.AUTO -> {
                    appendLine("Provide an accurate dictionary entry for \"$clean\" in ${sourceLanguage.displayName} (${sourceLanguage.nativeName}) with English translations.")
                    if (pageExcerpt.isNotBlank()) {
                        appendLine("Reading context from page:")
                        appendLine(pageExcerpt.take(500))
                    }
                    if (sourceLanguage == SupportedLanguage.ENGLISH) {
                        appendLine("Return canonical word, phonetic/IPA, partOfSpeech, nativeDefinitions in English, englishTranslations as empty list, and arabicTranslations as empty list. Do not include Arabic translations or definitions.")
                    } else {
                        appendLine("Return canonical lemma in \"word\" (include Arabic diacritics if helpful), transliteration/IPA in \"phonetic\", rootOrMorphology if Arabic, concise definitions written in ${sourceLanguage.displayName} in \"nativeDefinitions\", and clear English equivalents/definitions in \"englishTranslations\".")
                    }
                }
            }
        }

        suspend fun executeJsonCall(): String {
            return runWithFallbackModels(
                primary = primaryBilingualModel,
                fallback = fallbackBilingualModel
            ) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString().trim()
            }
        }

        return try {
            ensureAppCheckTokenReady(forceRefresh = false)
            val jsonString = try {
                executeJsonCall()
            } catch (firstError: Exception) {
                if (firstError is CancellationException) throw firstError
                if (isAppCheckFailureMessage(firstError.localizedMessage)) {
                    val refreshed = ensureAppCheckTokenReady(forceRefresh = true)
                    if (refreshed.success) {
                        executeJsonCall()
                    } else {
                        throw firstError
                    }
                } else {
                    throw firstError
                }
            }
            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("No dictionary entry returned."))
            }
            val obj = JSONObject(jsonString)
            val resolvedWord = obj.optString("word", clean).ifBlank { clean }
            val phonetic = obj.optString("phonetic", "").trim()
            val pos = obj.optString("partOfSpeech", "").trim()
            val rootMeta = obj.optString("rootOrMorphology", "").takeIf { it.isNotBlank() && it != "null" }.orEmpty().trim()
            val nativeDefs = readJsonStringList(obj, "nativeDefinitions")
            val enTranslations = readJsonStringList(obj, "englishTranslations")
            val arTranslations = readJsonStringList(obj, "arabicTranslations")
            val syns = readJsonStringList(obj, "synonyms")
            val example = obj.optString("example", "").takeIf { it.isNotBlank() && it != "null" }

            val finalDefs = when (mode) {
                com.example.reader.DictionaryLookupMode.EN_TO_AR -> nativeDefs.ifEmpty { arTranslations }
                com.example.reader.DictionaryLookupMode.AR_TO_EN -> nativeDefs.ifEmpty { enTranslations }
                com.example.reader.DictionaryLookupMode.AR_TO_AR -> nativeDefs
                com.example.reader.DictionaryLookupMode.AUTO -> nativeDefs.ifEmpty { enTranslations }.ifEmpty {
                    if (sourceLanguage == SupportedLanguage.ENGLISH) emptyList() else arTranslations
                }
            }
            if (finalDefs.isEmpty()) {
                return Result.failure(IllegalStateException("No definition returned."))
            }

            val finalEnglish = when (mode) {
                com.example.reader.DictionaryLookupMode.AR_TO_AR,
                com.example.reader.DictionaryLookupMode.EN_TO_AR -> emptyList()
                com.example.reader.DictionaryLookupMode.AR_TO_EN -> enTranslations
                com.example.reader.DictionaryLookupMode.AUTO ->
                    if (sourceLanguage == SupportedLanguage.ENGLISH) emptyList() else enTranslations
            }
            val finalArabic = when (mode) {
                com.example.reader.DictionaryLookupMode.AR_TO_AR,
                com.example.reader.DictionaryLookupMode.AR_TO_EN,
                com.example.reader.DictionaryLookupMode.AUTO -> emptyList()
                com.example.reader.DictionaryLookupMode.EN_TO_AR -> arTranslations
            }
            val entryLang = when (mode) {
                com.example.reader.DictionaryLookupMode.EN_TO_AR -> SupportedLanguage.ENGLISH
                com.example.reader.DictionaryLookupMode.AR_TO_EN,
                com.example.reader.DictionaryLookupMode.AR_TO_AR -> SupportedLanguage.ARABIC
                com.example.reader.DictionaryLookupMode.AUTO -> sourceLanguage
            }
            val sourceLabel = when (mode) {
                com.example.reader.DictionaryLookupMode.EN_TO_AR -> "English → العربية (AI)"
                com.example.reader.DictionaryLookupMode.AR_TO_EN -> "العربية → English (AI)"
                com.example.reader.DictionaryLookupMode.AR_TO_AR -> "معجم عربي - عربي (AI)"
                com.example.reader.DictionaryLookupMode.AUTO ->
                    if (sourceLanguage == SupportedLanguage.ENGLISH) "AI Dictionary"
                    else "${sourceLanguage.displayName} → English (AI)"
            }
            Result.success(
                DictionaryEntry(
                    word = resolvedWord,
                    phonetic = phonetic,
                    partOfSpeech = pos,
                    definitions = finalDefs,
                    example = example,
                    synonyms = syns.take(5),
                    sourceLabel = sourceLabel,
                    language = entryLang,
                    englishTranslations = finalEnglish,
                    arabicTranslations = finalArabic,
                    rootOrMorphology = rootMeta,
                    lookupMode = mode
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Bilingual dictionary lookup failed", e)
            Result.failure(IllegalStateException(formatAiErrorMessage(e, "Unable to translate or define \"$clean\"."), e))
        }
    }

    private fun readJsonStringList(obj: JSONObject, key: String): List<String> {
        val arr = obj.optJSONArray(key) ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val s = arr.optString(i, "").trim()
                if (s.isNotBlank()) add(s)
            }
        }
    }

    fun explainWordInContext(
        context: Context,
        word: String,
        bookTitle: String,
        pageExcerpt: String,
        language: SupportedLanguage = SupportedLanguage.ENGLISH,
        mode: com.example.reader.DictionaryLookupMode = com.example.reader.DictionaryLookupMode.AUTO,
        appLanguage: com.example.data.model.AppLanguage = com.example.data.model.AppLanguage.ENGLISH
    ): Flow<AiStreamState> {
        val isArabicUi = appLanguage == com.example.data.model.AppLanguage.ARABIC
        val prompt = buildString {
            when (mode) {
                com.example.reader.DictionaryLookupMode.EN_TO_AR -> {
                    appendLine("اشرح الكلمة أو العبارة الإنجليزية \"$word\" بالعربية بدقة وسلاسة لقارئ يقرأ كتاب «$bookTitle».")
                    if (pageExcerpt.isNotBlank()) {
                        appendLine("مقتطف السياق من الصفحة:")
                        appendLine(pageExcerpt.take(500))
                    }
                    appendLine("اذكر بإيجاز: (1) المعنى العربي الأدق في هذا السياق، (2) نوع الكلمة (اسم/فعل/صفة)، (3) أي دلالة بلاغية أو ظلال معنى، و(4) جملة قصيرة توضيحية.")
                }
                com.example.reader.DictionaryLookupMode.AR_TO_EN -> {
                    appendLine("Translate and explain the Arabic word \"$word\" into clear English for someone reading \"$bookTitle\".")
                    if (pageExcerpt.isNotBlank()) {
                        appendLine("Context snippet from the page:")
                        appendLine(pageExcerpt.take(500))
                    }
                    appendLine("Provide concisely: (1) the most natural English translation here, (2) root & morphological note, (3) subtle nuance or register, and (4) how it functions in this sentence.")
                }
                com.example.reader.DictionaryLookupMode.AR_TO_AR -> {
                    appendLine("اشرح معنى الكلمة العربية «$word» شرحاً لغوياً وسياقياً واضحاً بالعربية الفصحى السلسة لقارئ يقرأ كتاب «$bookTitle».")
                    if (pageExcerpt.isNotBlank()) {
                        appendLine("مقتطف السياق من الصفحة:")
                        appendLine(pageExcerpt.take(500))
                    }
                    appendLine("اذكر بإيجاز: (1) معناها الدقيق هنا، (2) جذرها اللغوي ووزنها الصرفي، (3) دلالتها أو مرادفاً قريباً منها، و(4) دورها في معنى الجملة.")
                }
                com.example.reader.DictionaryLookupMode.AUTO -> {
                    if (language == SupportedLanguage.ENGLISH) {
                        appendLine("Define the word \"$word\" concisely for someone reading \"$bookTitle\".")
                        if (pageExcerpt.isNotBlank()) {
                            appendLine("Context snippet from the page:")
                            appendLine(pageExcerpt.take(500))
                        }
                        appendLine("Include part of speech, clear definition, any nuance or archaic usage if relevant, and one short example sentence. Respond in English only and do not include Arabic translation unless explicitly requested.")
                    } else {
                        appendLine("Define and translate the ${language.displayName} (${language.nativeName}) word \"$word\" into English for someone reading \"$bookTitle\".")
                        if (pageExcerpt.isNotBlank()) {
                            appendLine("Context snippet from the page:")
                            appendLine(pageExcerpt.take(500))
                        }
                        appendLine("Provide: (1) English translation, (2) brief meaning in ${language.displayName} and English, (3) root/base form and grammar note (helpful if inflected), and (4) how it fits this sentence.")
                    }
                }
            }
        }
        return streamPrompt(
            context = context,
            offlineMessage = if (isArabicUi || mode == com.example.reader.DictionaryLookupMode.AR_TO_AR || mode == com.example.reader.DictionaryLookupMode.EN_TO_AR) {
                "يتطلّب توضيح المعنى من السياق اتصالاً بالإنترنت."
            } else {
                "Connect to the internet for contextual word lookup."
            },
            prompt = prompt,
            language = appLanguage
        )
    }

    private suspend fun formatAiErrorMessage(e: Exception, fallback: String): String {
        val raw = e.localizedMessage ?: fallback
        if (!isAppCheckFailureMessage(raw)) {
            return raw
        }
        val probe = ensureAppCheckTokenReady(forceRefresh = false)
        return if (probe.success) {
            "Firebase App Check token was rejected (403) using ${probe.mode.label}. Please verify internet connectivity and Firebase configuration."
        } else {
            "Firebase App Check error (${probe.mode.label}): ${probe.detail}"
        }
    }

    private fun streamPrompt(
        context: Context,
        offlineMessage: String,
        prompt: String,
        language: com.example.data.model.AppLanguage = com.example.data.model.AppLanguage.ENGLISH
    ): Flow<AiStreamState> = flow {
        val isArabic = language == com.example.data.model.AppLanguage.ARABIC
        if (!isInternetAvailable(context)) {
            emit(AiStreamState.Error(offlineMessage))
            return@flow
        }
        emit(AiStreamState.Loading)
        suspend fun executeAttempt(): String {
            return runWithFallback { model ->
                val accumulated = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        emit(AiStreamState.Streaming(accumulated.toString()))
                    }
                }
                accumulated.toString().trim()
            }
        }
        try {
            // Ensure reCAPTCHA Enterprise / Debug token is ready before firing Firebase AI call
            ensureAppCheckTokenReady(forceRefresh = false)
            val fullText = try {
                executeAttempt()
            } catch (firstError: Exception) {
                if (firstError is CancellationException) throw firstError
                if (isAppCheckFailureMessage(firstError.localizedMessage)) {
                    val refreshed = ensureAppCheckTokenReady(forceRefresh = true)
                    if (refreshed.success) {
                        executeAttempt()
                    } else {
                        throw firstError
                    }
                } else {
                    throw firstError
                }
            }
            if (fullText.isNotBlank()) {
                emit(AiStreamState.Success(fullText))
            } else {
                emit(
                    AiStreamState.Error(
                        if (isArabic) "لم تصل أي نبذة. جرّب مرة أخرى." else "No overview returned. Please try again."
                    )
                )
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Book information request timed out after fallback attempt", e)
            emit(
                AiStreamState.Error(
                    if (isArabic) "انتهت مهلة الطلب. جرّب مرة أخرى." else "Request timed out. Please try again."
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Book information request failed", e)
            val fallback = if (isArabic) "تعذّر تحميل المعلومات حالياً." else "Unable to load information right now."
            emit(AiStreamState.Error(formatAiErrorMessage(e, fallback)))
        }
    }
}
