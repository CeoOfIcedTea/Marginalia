package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import com.example.ai.AiBookAssistant
import com.example.ai.AiStreamState
import com.example.data.model.VocabEntry
import com.example.reader.DictionaryEngine
import com.example.reader.DictionaryEntry
import com.example.reader.DictionaryLookupMode
import com.example.reader.LanguageDetectionResult
import com.example.reader.LanguageDetector
import com.example.reader.MultilingualDictionaryCatalog
import com.example.reader.SupportedLanguage
import com.example.ui.components.glassCardColor
import com.example.ui.components.glassFilterChipColors
import com.example.ui.components.glassScrimColor
import com.example.ui.components.glassSurface
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.adaptiveSp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReaderDictionarySheet(
    pageText: String,
    bookTitle: String,
    vocabVault: List<VocabEntry>,
    initialQuery: String = "",
    detectedPageLanguage: LanguageDetectionResult = LanguageDetector.detectLanguage(pageText),
    onSaveWord: (word: String, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val isAr = strings.language.isRtl

    val effectiveDetected = remember(pageText, detectedPageLanguage) {
        if (detectedPageLanguage.confidence > 0f) detectedPageLanguage
        else LanguageDetector.detectLanguage(pageText)
    }

    var searchQuery by remember { mutableStateOf(initialQuery.trim()) }
    var lookupMode by remember { mutableStateOf(DictionaryLookupMode.AUTO) }
    var selectedLanguageOverride by remember { mutableStateOf<SupportedLanguage?>(null) }
    var selectedLetterKey by remember { mutableStateOf<String?>(null) }
    var selectedEntry by remember { mutableStateOf<DictionaryEntry?>(null) }

    val activeLanguage = selectedLanguageOverride ?: effectiveDetected.language
    val browseLanguage = when (lookupMode) {
        DictionaryLookupMode.EN_TO_AR -> SupportedLanguage.ENGLISH
        DictionaryLookupMode.AR_TO_EN, DictionaryLookupMode.AR_TO_AR -> SupportedLanguage.ARABIC
        DictionaryLookupMode.AUTO -> activeLanguage
    }
    val queryLanguage = remember(searchQuery, activeLanguage, lookupMode) {
        when (lookupMode) {
            DictionaryLookupMode.EN_TO_AR -> SupportedLanguage.ENGLISH
            DictionaryLookupMode.AR_TO_EN, DictionaryLookupMode.AR_TO_AR -> SupportedLanguage.ARABIC
            DictionaryLookupMode.AUTO -> if (searchQuery.isBlank()) activeLanguage
            else LanguageDetector.detectWordLanguage(searchQuery, activeLanguage)
        }
    }

    val pageWords = remember(pageText, activeLanguage) {
        LanguageDetector.extractPageKeywords(pageText, activeLanguage, limit = 14)
    }

    // Built-in Google Search & in-app browser state
    var showBrowserMode by remember { mutableStateOf(false) }
    var browserTab by remember { mutableStateOf(GoogleSearchTab.ALL) }
    var browserQuery by remember { mutableStateOf("") }
    var browserUrl by remember { mutableStateOf("https://www.google.com/") }

    fun openInAppBrowser(url: String, query: String = searchQuery.trim(), tab: GoogleSearchTab = GoogleSearchTab.ALL) {
        browserTab = tab
        if (query.isNotBlank()) browserQuery = query
        browserUrl = url
        showBrowserMode = true
    }

    fun openGoogleSearch(query: String, tab: GoogleSearchTab = GoogleSearchTab.ALL) {
        val clean = query.trim()
        browserQuery = clean
        browserTab = tab
        browserUrl = buildGoogleSearchUrl(clean, tab)
        showBrowserMode = true
    }

    var isOnlineLoading by remember { mutableStateOf(false) }
    var onlineResult by remember { mutableStateOf<DictionaryEntry?>(null) }
    var onlineError by remember { mutableStateOf<String?>(null) }
    var aiWordState by remember { mutableStateOf<AiStreamState>(AiStreamState.Idle) }
    var aiJob by remember { mutableStateOf<Job?>(null) }

    val offlineMatches = remember(searchQuery, selectedLetterKey, lookupMode, activeLanguage, queryLanguage, selectedLanguageOverride, vocabVault) {
        val fallbackLang = if (searchQuery.isBlank()) activeLanguage else (selectedLanguageOverride ?: queryLanguage)
        val primary = DictionaryEngine.browseOfflineForMode(
            mode = lookupMode,
            letterKey = selectedLetterKey,
            query = searchQuery,
            fallbackLanguage = fallbackLang,
            vocabVault = vocabVault
        )
        if (lookupMode != DictionaryLookupMode.AUTO || searchQuery.isBlank() || primary.isNotEmpty() || selectedLetterKey != null) {
            primary
        } else {
            DictionaryEngine.browseOffline(
                letterKey = null,
                query = searchQuery,
                language = null,
                vocabVault = vocabVault
            )
        }
    }

    fun findBestOfflineForMode(word: String, mode: DictionaryLookupMode): DictionaryEntry? {
        val clean = LanguageDetector.normalizeUnicode(word).trim()
        if (clean.isBlank()) return null
        val lang = when (mode) {
            DictionaryLookupMode.EN_TO_AR -> SupportedLanguage.ENGLISH
            DictionaryLookupMode.AR_TO_EN, DictionaryLookupMode.AR_TO_AR -> SupportedLanguage.ARABIC
            DictionaryLookupMode.AUTO -> LanguageDetector.detectWordLanguage(clean, selectedLanguageOverride ?: activeLanguage)
        }
        val candidates = DictionaryEngine.browseOfflineForMode(
            mode = mode,
            letterKey = null,
            query = clean,
            fallbackLanguage = lang,
            vocabVault = vocabVault
        )
        val normClean = LanguageDetector.normalizeForSearch(clean, lang)
        return candidates.firstOrNull {
            it.word.equals(clean, ignoreCase = true) ||
                LanguageDetector.normalizeForSearch(it.word, lang) == normClean
        } ?: candidates.firstOrNull()
    }

    fun triggerOnlineLookup(
        word: String,
        preferAiTranslate: Boolean = false,
        modeOverride: DictionaryLookupMode = lookupMode,
        languageOverride: SupportedLanguage? = null
    ) {
        val clean = LanguageDetector.normalizeUnicode(word).trim()
        if (clean.isBlank()) return
        val effectiveMode = modeOverride
        val lookupLang = when (effectiveMode) {
            DictionaryLookupMode.EN_TO_AR -> SupportedLanguage.ENGLISH
            DictionaryLookupMode.AR_TO_EN, DictionaryLookupMode.AR_TO_AR -> SupportedLanguage.ARABIC
            DictionaryLookupMode.AUTO -> languageOverride
                ?: selectedLanguageOverride
                ?: LanguageDetector.detectWordLanguage(clean, activeLanguage)
        }
        onlineError = null
        if (!AiBookAssistant.isInternetAvailable(context)) {
            findBestOfflineForMode(clean, effectiveMode)?.let { offlineHit ->
                selectedEntry = offlineHit
                onlineResult = null
            }
            onlineError = if (isAr) "دون اتصال — تُعرض النتائج المحفوظة محلياً."
            else "Offline — showing offline lexicon matches."
            return
        }
        scope.launch {
            isOnlineLoading = true
            when (effectiveMode) {
                DictionaryLookupMode.EN_TO_AR -> {
                    val aiEntry = AiBookAssistant.lookupBilingualWordWithAi(
                        context = context,
                        word = clean,
                        sourceLanguage = SupportedLanguage.ENGLISH,
                        pageExcerpt = pageText,
                        mode = DictionaryLookupMode.EN_TO_AR
                    )
                    if (aiEntry.isSuccess) {
                        val entry = aiEntry.getOrNull()
                        onlineResult = entry
                        selectedEntry = entry
                    } else {
                        val offlineHit = findBestOfflineForMode(clean, DictionaryLookupMode.EN_TO_AR)
                        if (offlineHit != null) {
                            selectedEntry = offlineHit
                            onlineResult = null
                            onlineError = if (isAr) "تُعرض الترجمة المحفوظة محلياً."
                            else "Showing offline English → Arabic match."
                        } else {
                            DictionaryEngine.lookupOnline(clean, SupportedLanguage.ENGLISH)
                                .onSuccess { entry ->
                                    onlineResult = entry
                                    selectedEntry = entry
                                }
                                .onFailure {
                                    onlineError = aiEntry.exceptionOrNull()?.localizedMessage
                                        ?: if (isAr) "لم نعثر على ترجمة عربية لهذه الكلمة."
                                        else "Could not find an Arabic translation for this word."
                                }
                        }
                    }
                }
                DictionaryLookupMode.AR_TO_AR -> {
                    val aiEntry = AiBookAssistant.lookupBilingualWordWithAi(
                        context = context,
                        word = clean,
                        sourceLanguage = SupportedLanguage.ARABIC,
                        pageExcerpt = pageText,
                        mode = DictionaryLookupMode.AR_TO_AR
                    )
                    if (aiEntry.isSuccess) {
                        val entry = aiEntry.getOrNull()
                        onlineResult = entry
                        selectedEntry = entry
                    } else {
                        DictionaryEngine.lookupArabicWiktionary(clean)
                            .onSuccess { entry ->
                                onlineResult = entry
                                selectedEntry = entry
                            }
                            .onFailure {
                                val offlineHit = findBestOfflineForMode(clean, DictionaryLookupMode.AR_TO_AR)
                                if (offlineHit != null) {
                                    selectedEntry = offlineHit
                                    onlineResult = null
                                    onlineError = if (isAr) "تُعرض نتيجة المعجم العربي المحلي."
                                    else "Showing offline Arabic lexicon match."
                                } else {
                                    onlineError = aiEntry.exceptionOrNull()?.localizedMessage
                                        ?: if (isAr) "لم نعثر على تعريف عربي لهذه الكلمة."
                                        else "No Arabic definition found for this word."
                                }
                            }
                    }
                }
                DictionaryLookupMode.AR_TO_EN -> {
                    val aiEntry = AiBookAssistant.lookupBilingualWordWithAi(
                        context = context,
                        word = clean,
                        sourceLanguage = SupportedLanguage.ARABIC,
                        pageExcerpt = pageText,
                        mode = DictionaryLookupMode.AR_TO_EN
                    )
                    if (aiEntry.isSuccess) {
                        val entry = aiEntry.getOrNull()
                        onlineResult = entry
                        selectedEntry = entry
                    } else {
                        DictionaryEngine.lookupOnline(clean, SupportedLanguage.ARABIC)
                            .onSuccess { entry ->
                                onlineResult = entry
                                selectedEntry = entry
                            }
                            .onFailure {
                                val offlineHit = findBestOfflineForMode(clean, DictionaryLookupMode.AR_TO_EN)
                                if (offlineHit != null) {
                                    selectedEntry = offlineHit
                                    onlineResult = null
                                    onlineError = if (isAr) "تُعرض الترجمة المحفوظة محلياً."
                                    else "Showing offline Arabic → English match."
                                } else {
                                    DictionaryEngine.lookupWikipedia(clean, SupportedLanguage.ARABIC)
                                        .onSuccess { wikiEntry ->
                                            onlineResult = wikiEntry
                                            selectedEntry = wikiEntry
                                        }
                                        .onFailure {
                                            onlineError = aiEntry.exceptionOrNull()?.localizedMessage
                                                ?: if (isAr) "لم نعثر على هذه الكلمة في القاموس أو ويكيبيديا."
                                                else "Not found in online dictionary or Wikipedia."
                                        }
                                }
                            }
                    }
                }
                DictionaryLookupMode.AUTO -> {
                    if (preferAiTranslate) {
                        val aiEntry = AiBookAssistant.lookupBilingualWordWithAi(
                            context = context,
                            word = clean,
                            sourceLanguage = lookupLang,
                            pageExcerpt = pageText,
                            mode = DictionaryLookupMode.AUTO
                        )
                        if (aiEntry.isSuccess) {
                            val entry = aiEntry.getOrNull()
                            onlineResult = entry
                            selectedEntry = entry
                            isOnlineLoading = false
                            return@launch
                        }
                    }

                    val dictResult = DictionaryEngine.lookupOnline(clean, lookupLang)
                    if (dictResult.isSuccess) {
                        val entry = dictResult.getOrNull()
                        onlineResult = entry
                        selectedEntry = entry
                    } else {
                        // For Arabic and other languages with inflected forms, try structured AI bilingual lookup before Wikipedia
                        val aiFallback = AiBookAssistant.lookupBilingualWordWithAi(
                            context = context,
                            word = clean,
                            sourceLanguage = lookupLang,
                            pageExcerpt = pageText,
                            mode = DictionaryLookupMode.AUTO
                        )
                        if (aiFallback.isSuccess) {
                            val entry = aiFallback.getOrNull()
                            onlineResult = entry
                            selectedEntry = entry
                        } else {
                            DictionaryEngine.lookupWikipedia(clean, lookupLang)
                                .onSuccess { wikiEntry ->
                                    onlineResult = wikiEntry
                                    selectedEntry = wikiEntry
                                }
                                .onFailure {
                                    onlineError = dictResult.exceptionOrNull()?.localizedMessage
                                        ?: if (isAr) "لم نعثر على هذه الكلمة في القاموس أو ويكيبيديا."
                                        else "Not found in online dictionary or Wikipedia."
                                }
                        }
                    }
                }
            }
            isOnlineLoading = false
        }
    }

    fun switchLookupMode(nextMode: DictionaryLookupMode, autoFetchIfNotBlank: Boolean = true) {
        lookupMode = nextMode
        selectedLetterKey = null
        onlineResult = null
        onlineError = null
        aiWordState = AiStreamState.Idle
        val clean = searchQuery.trim()
        if (clean.isNotBlank()) {
            selectedEntry = findBestOfflineForMode(clean, nextMode)
            if (autoFetchIfNotBlank) {
                triggerOnlineLookup(clean, modeOverride = nextMode)
            }
        } else {
            selectedEntry = null
        }
    }

    fun switchDictionaryLanguage(nextLang: SupportedLanguage?) {
        val changed = selectedLanguageOverride != nextLang
        selectedLanguageOverride = nextLang
        selectedLetterKey = null
        if (!changed) return
        onlineResult = null
        onlineError = null
        aiWordState = AiStreamState.Idle
        val clean = searchQuery.trim()
        if (clean.isNotBlank()) {
            val targetLang = nextLang ?: LanguageDetector.detectWordLanguage(clean, effectiveDetected.language)
            val candidates = DictionaryEngine.browseOfflineForMode(
                mode = lookupMode,
                letterKey = null,
                query = clean,
                fallbackLanguage = targetLang,
                vocabVault = vocabVault
            )
            val normClean = LanguageDetector.normalizeForSearch(clean, targetLang)
            selectedEntry = candidates.firstOrNull {
                it.word.equals(clean, ignoreCase = true) ||
                    LanguageDetector.normalizeForSearch(it.word, targetLang) == normClean
            } ?: candidates.firstOrNull()
            triggerOnlineLookup(clean, languageOverride = nextLang)
        } else {
            selectedEntry = null
        }
    }

    fun triggerWikipediaLookup(term: String) {
        val clean = LanguageDetector.normalizeUnicode(term).trim()
        if (clean.isBlank()) return
        val lookupLang = when (lookupMode) {
            DictionaryLookupMode.EN_TO_AR -> SupportedLanguage.ENGLISH
            DictionaryLookupMode.AR_TO_EN, DictionaryLookupMode.AR_TO_AR -> SupportedLanguage.ARABIC
            DictionaryLookupMode.AUTO -> LanguageDetector.detectWordLanguage(clean, selectedLanguageOverride ?: activeLanguage)
        }
        onlineError = null
        if (!AiBookAssistant.isInternetAvailable(context)) {
            onlineError = if (isAr) "دون اتصال — يتطلّب البحث في ويكيبيديا اتصالاً بالإنترنت."
            else "Offline — Wikipedia requires an internet connection."
            return
        }
        scope.launch {
            isOnlineLoading = true
            DictionaryEngine.lookupWikipedia(clean, lookupLang)
                .onSuccess { entry ->
                    onlineResult = entry
                    selectedEntry = entry
                }
                .onFailure { err ->
                    onlineError = err.localizedMessage
                        ?: if (isAr) "لا يوجد مقال في ويكيبيديا عن «$clean»."
                        else "No Wikipedia article found for \"$clean\"."
                }
            isOnlineLoading = false
        }
    }

    fun triggerAiExplain(word: String) {
        val clean = LanguageDetector.normalizeUnicode(word).trim()
        if (clean.isBlank()) return
        val lookupLang = when (lookupMode) {
            DictionaryLookupMode.EN_TO_AR -> SupportedLanguage.ENGLISH
            DictionaryLookupMode.AR_TO_EN, DictionaryLookupMode.AR_TO_AR -> SupportedLanguage.ARABIC
            DictionaryLookupMode.AUTO -> LanguageDetector.detectWordLanguage(clean, selectedLanguageOverride ?: activeLanguage)
        }
        aiJob?.cancel()
        aiJob = scope.launch {
            AiBookAssistant.explainWordInContext(
                context = context,
                word = clean,
                bookTitle = bookTitle,
                pageExcerpt = pageText,
                language = lookupLang,
                mode = lookupMode,
                appLanguage = strings.language
            ).collect { state ->
                aiWordState = state
            }
        }
    }

    val isOnline = remember(context, searchQuery) {
        AiBookAssistant.isInternetAvailable(context)
    }

    LaunchedEffect(initialQuery) {
        val clean = LanguageDetector.normalizeUnicode(initialQuery).trim()
        if (clean.isNotBlank()) {
            showBrowserMode = false
            selectedLetterKey = null
            searchQuery = clean
            val wordLang = LanguageDetector.detectWordLanguage(clean, effectiveDetected.language)
            if (wordLang != effectiveDetected.language) {
                selectedLanguageOverride = wordLang
            }
            onlineResult = null
            onlineError = null
            aiWordState = AiStreamState.Idle
            val exactOffline = DictionaryEngine.browseOfflineForMode(
                mode = lookupMode,
                letterKey = null,
                query = clean,
                fallbackLanguage = wordLang,
                vocabVault = vocabVault
            ).firstOrNull {
                it.word.equals(clean, ignoreCase = true) ||
                    LanguageDetector.normalizeForSearch(it.word, wordLang) ==
                    LanguageDetector.normalizeForSearch(clean, wordLang)
            }
            selectedEntry = exactOffline
            triggerOnlineLookup(clean)
        }
    }

    LaunchedEffect(searchQuery) {
        if (searchQuery.isBlank()) {
            onlineResult = null
            onlineError = null
            aiWordState = AiStreamState.Idle
        }
    }

    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    var isSearchFocused by remember { mutableStateOf(false) }
    var wasImeVisible by remember { mutableStateOf(false) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    fun dismissKeyboardOnly() {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        isSearchFocused = false
    }

    // Automatically release search focus when the user pulls/swipes the keyboard down
    LaunchedEffect(isImeVisible) {
        if (wasImeVisible && !isImeVisible) {
            focusManager.clearFocus(force = true)
            isSearchFocused = false
        }
        wasImeVisible = isImeVisible
    }

    // First Back/pull-down dismisses ONLY the keyboard; second closes the dictionary tab
    BackHandler {
        if (isImeVisible || isSearchFocused) {
            dismissKeyboardOnly()
        } else {
            onDismiss()
        }
    }

    val menuListState = rememberLazyListState()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(glassScrimColor())
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (isImeVisible || isSearchFocused) {
                    dismissKeyboardOnly()
                } else {
                    onDismiss()
                }
            },
        contentAlignment = Alignment.BottomCenter
    ) {
        val maxSheetHeight = (maxHeight * 0.90f).coerceAtLeast(320.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .imePadding()
                .navigationBarsPadding()
                .offset { IntOffset(0, dragOffsetY.roundToInt().coerceAtLeast(0)) }
                .glassSurface(
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    elevation = 18.dp,
                    topAlpha = 0.78f,
                    bottomAlpha = 0.66f
                )
                .pointerInput(isImeVisible, isSearchFocused) {
                    detectTapGestures(
                        onTap = {
                            if (isImeVisible || isSearchFocused) {
                                dismissKeyboardOnly()
                            }
                        }
                    )
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (showBrowserMode) Modifier.fillMaxHeight(0.92f)
                        else Modifier.heightIn(max = maxSheetHeight)
                    )
            ) {
                // Drag handle (only hides keyboard if open; drags down to close when keyboard is closed)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(isImeVisible, isSearchFocused) {
                            detectVerticalDragGestures(
                                onVerticalDrag = { change, dragAmount ->
                                    if (isImeVisible || isSearchFocused) {
                                        if (dragAmount > 12f) {
                                            change.consume()
                                            dismissKeyboardOnly()
                                        }
                                    } else {
                                        change.consume()
                                        dragOffsetY = (dragOffsetY + dragAmount).coerceAtLeast(0f)
                                    }
                                },
                                onDragEnd = {
                                    if (!isImeVisible && !isSearchFocused && dragOffsetY > 180f) {
                                        onDismiss()
                                    }
                                    dragOffsetY = 0f
                                },
                                onDragCancel = {
                                    dragOffsetY = 0f
                                }
                            )
                        }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 36.dp, height = 4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text(
                                    if (isAr) "قاموس القارئ" else "Reader Dictionary",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (showBrowserMode) {
                                        if (isAr) "متصفح جوجل المدمج داخل التطبيق"
                                        else "Built-in Google Browser (stays in app)"
                                    } else {
                                        val langTag = if (effectiveDetected.language == SupportedLanguage.ENGLISH) {
                                            if (isAr) "تلقائي: الإنجليزية" else "Auto: English"
                                        } else {
                                            if (isAr) "اللغة المكتشفة: ${strings.supportedLanguageLabel(effectiveDetected.language)}"
                                            else "Detected: ${effectiveDetected.language.displayName} (${effectiveDetected.language.nativeName})"
                                        }
                                        val totalLexicon = DictionaryEngine.offlineLexicon.size +
                                            MultilingualDictionaryCatalog.allNonEnglishEntries.size
                                        if (isOnline) {
                                            if (isAr) "$langTag • قاموس ثنائي ومعنى بالإنجليزية"
                                            else "$langTag • Bilingual & → English"
                                        } else {
                                            if (isAr) "$langTag • أكثر من $totalLexicon مدخلاً دون اتصال"
                                            else "$langTag • $totalLexicon+ words offline"
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier.glassSurface(
                                    shape = CircleShape,
                                    elevation = 4.dp,
                                    topAlpha = 0.84f,
                                    bottomAlpha = 0.68f
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isOnline) Icons.Rounded.CloudDone else Icons.Rounded.OfflinePin,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = if (isOnline) {
                                            if (isAr) "متصل" else "Online"
                                        } else {
                                            if (isAr) "دون اتصال" else "Offline"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    dismissKeyboardOnly()
                                    onDismiss()
                                },
                                modifier = Modifier.testTag("dictionary_close_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = if (isAr) "إغلاق القاموس" else "Close dictionary",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // Mode switcher: Dictionary | Google Web
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(glassCardColor(0.55f))
                            .border(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val modes = listOf(
                            Triple(false, strings.dictTabDictionary, Icons.Rounded.MenuBook),
                            Triple(true, if (isAr) "جوجل والويب" else "Google & Web", Icons.Rounded.Language)
                        )
                        modes.forEach { (isWeb, label, icon) ->
                            val selected = showBrowserMode == isWeb
                            Surface(
                                shape = RoundedCornerShape(11.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(11.dp))
                                    .clickable {
                                        dismissKeyboardOnly()
                                        if (isWeb) {
                                            val activeQuery = searchQuery.trim()
                                            if (activeQuery.isNotBlank() && (activeQuery != browserQuery || browserUrl == "https://www.google.com/")) {
                                                openGoogleSearch(activeQuery, browserTab)
                                            } else {
                                                showBrowserMode = true
                                            }
                                        } else {
                                            showBrowserMode = false
                                        }
                                    }
                                    .testTag(if (isWeb) "dictionary_mode_google" else "dictionary_mode_lexicon")
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (selected) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = label,
                                        maxLines = 1,
                                        softWrap = false,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                        ),
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                if (showBrowserMode) {
                    Spacer(modifier = Modifier.height(6.dp))
                    InAppGoogleBrowser(
                        initialUrl = browserUrl,
                        initialQuery = browserQuery,
                        activeTab = browserTab,
                        isImeVisible = isImeVisible,
                        onSelectTab = { nextTab ->
                            val q = browserQuery.ifBlank { searchQuery.trim() }
                            openGoogleSearch(q, nextTab)
                        },
                        onQueryChanged = { nextQ ->
                            browserQuery = nextQ
                            searchQuery = nextQ
                        },
                        onBackToDictionary = { showBrowserMode = false },
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                } else {
                    Spacer(modifier = Modifier.height(10.dp))
                    val trimmedSearch = searchQuery.trim()
                    val hasShortScriptQuery = trimmedSearch.any {
                        LanguageDetector.isArabicChar(it) ||
                            Character.UnicodeScript.of(it.code) == Character.UnicodeScript.HAN ||
                            Character.UnicodeScript.of(it.code) == Character.UnicodeScript.HIRAGANA ||
                            Character.UnicodeScript.of(it.code) == Character.UnicodeScript.KATAKANA ||
                            Character.UnicodeScript.of(it.code) == Character.UnicodeScript.HANGUL
                    }
                    val showActionRows = trimmedSearch.length >= 2 || (hasShortScriptQuery && trimmedSearch.isNotEmpty())
                    val highlightEntry = onlineResult ?: selectedEntry
                    val showResultCard = highlightEntry != null || onlineError != null || aiWordState !is AiStreamState.Idle
                    val showPageWords = pageWords.isNotEmpty() && searchQuery.isBlank() &&
                        (lookupMode == DictionaryLookupMode.AUTO || effectiveDetected.language == browseLanguage)

                    LazyColumn(
                        state = menuListState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {

                        // Dictionary direction selector: Auto | EN -> AR | AR -> EN | AR <-> AR
                        item(key = "direction_strip") {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.testTag("dictionary_direction_strip")
                            ) {
                                val directionOptions = listOf(
                                    Triple(DictionaryLookupMode.AUTO, strings.dictModeAuto, "dict_dir_auto"),
                                    Triple(DictionaryLookupMode.EN_TO_AR, strings.dictModeEnToAr, "dict_dir_en_ar"),
                                    Triple(DictionaryLookupMode.AR_TO_EN, strings.dictModeArToEn, "dict_dir_ar_en"),
                                    Triple(DictionaryLookupMode.AR_TO_AR, strings.dictModeArToAr, "dict_dir_ar_ar")
                                )
                                items(directionOptions, key = { it.first.name }) { (mode, label, tag) ->
                                    FilterChip(
                                        selected = lookupMode == mode,
                                        onClick = {
                                            if (lookupMode != mode) {
                                                switchLookupMode(mode)
                                            }
                                        },
                                        label = { Text(label, maxLines = 1, softWrap = false) },
                                        colors = glassFilterChipColors(),
                                        modifier = Modifier.testTag(tag)
                                    )
                                }
                            }
                        }

                        // Language detection & switcher strip (shown in Auto mode to keep EN/AR modes clean)
                        if (lookupMode == DictionaryLookupMode.AUTO) {
                            item(key = "language_strip") {
                                LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.testTag("dictionary_language_strip")
                        ) {
                            item(key = "lang_auto") {
                                FilterChip(
                                    selected = selectedLanguageOverride == null,
                                    onClick = { switchDictionaryLanguage(null) },
                                    label = {
                                        Text(
                                            if (isAr) "تلقائي (${strings.supportedLanguageLabel(effectiveDetected.language)})"
                                            else "Auto (${effectiveDetected.language.displayName})",
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    },
                                    colors = glassFilterChipColors()
                                )
                            }
                            items(SupportedLanguage.entries, key = { it.code }) { lang ->
                                FilterChip(
                                    selected = selectedLanguageOverride == lang,
                                    onClick = { switchDictionaryLanguage(lang) },
                                    label = {
                                        Text(
                                            if (isAr) strings.supportedLanguageLabel(lang)
                                            else if (lang == SupportedLanguage.ENGLISH) "English"
                                            else "${lang.displayName} • ${lang.nativeName}",
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    },
                                    colors = glassFilterChipColors()
                                )
                            }
                        }
                            }
                        }

                        // Search box
                        item(key = "search_input") {
                            OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { next ->
                            searchQuery = next
                            if (next.isNotBlank()) selectedLetterKey = null
                        },
                        placeholder = {
                            Text(
                                text = when (lookupMode) {
                                    DictionaryLookupMode.EN_TO_AR -> strings.dictPlaceholderEnToAr
                                    DictionaryLookupMode.AR_TO_EN -> strings.dictPlaceholderArToEn
                                    DictionaryLookupMode.AR_TO_AR -> strings.dictPlaceholderArToAr
                                    DictionaryLookupMode.AUTO -> if (activeLanguage == SupportedLanguage.ENGLISH) {
                                        strings.dictSearchPlaceholder
                                    } else {
                                        if (isAr) "ابحث بـ ${strings.supportedLanguageLabel(activeLanguage)} أو بالمعنى الإنجليزي…"
                                        else "Search ${activeLanguage.displayName} or English translation…"
                                    }
                                },
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = {
                                    searchQuery = ""
                                    onlineResult = null
                                    selectedEntry = null
                                    dismissKeyboardOnly()
                                }) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = if (isAr) "مسح البحث" else "Clear search",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Content),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                dismissKeyboardOnly()
                                if (searchQuery.isNotBlank()) {
                                    triggerOnlineLookup(searchQuery)
                                }
                            }
                        ),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focusState ->
                                isSearchFocused = focusState.isFocused
                            }
                            .testTag("dictionary_search_input")
                    )
                        }

                        // Quick tap words from current page
                        if (showPageWords) {
                            item(key = "page_words") {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = if (isAr) "كلمات بارزة من هذه الصفحة (${strings.supportedLanguageLabel(activeLanguage)}):"
                                        else "Words on this page (${activeLanguage.displayName}):",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(pageWords) { w ->
                                            FilterChip(
                                                selected = searchQuery.equals(w, ignoreCase = true),
                                                onClick = {
                                                    searchQuery = w
                                                    triggerOnlineLookup(w)
                                                },
                                                label = {
                                                    Text(
                                                        text = w,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        style = LocalTextStyle.current.copy(textDirection = TextDirection.Content)
                                                    )
                                                },
                                                colors = glassFilterChipColors()
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Online Dictionary + Bilingual -> English + Wikipedia + Context + Google Search
                        if (showActionRows) {
                            item(key = "action_buttons") {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        Button(
                            onClick = { triggerOnlineLookup(searchQuery) },
                            enabled = !isOnlineLoading,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            if (isOnlineLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            } else {
                                Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(15.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when (lookupMode) {
                                    DictionaryLookupMode.EN_TO_AR -> strings.dictBtnToArabic
                                    DictionaryLookupMode.AR_TO_EN -> strings.dictBtnToEnglish
                                    DictionaryLookupMode.AR_TO_AR -> strings.dictBtnArDefinition
                                    DictionaryLookupMode.AUTO -> if (queryLanguage != SupportedLanguage.ENGLISH) {
                                        if (isAr) "معنى وترجمة" else "Define & EN"
                                    } else strings.dictTabDictionary
                                },
                                maxLines = 1,
                                softWrap = false,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        when (lookupMode) {
                            DictionaryLookupMode.EN_TO_AR -> Unit
                            DictionaryLookupMode.AR_TO_EN -> {
                                OutlinedButton(
                                    onClick = { switchLookupMode(DictionaryLookupMode.AR_TO_AR) },
                                    enabled = !isOnlineLoading,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("dictionary_to_english_button")
                                ) {
                                    Text(strings.dictBtnArToAr, maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            DictionaryLookupMode.AR_TO_AR -> {
                                OutlinedButton(
                                    onClick = { switchLookupMode(DictionaryLookupMode.AR_TO_EN) },
                                    enabled = !isOnlineLoading,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("dictionary_to_english_button")
                                ) {
                                    Text(strings.dictBtnToEnglish, maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            DictionaryLookupMode.AUTO -> {
                                if (queryLanguage != SupportedLanguage.ENGLISH) {
                                    OutlinedButton(
                                        onClick = { triggerOnlineLookup(searchQuery, preferAiTranslate = true) },
                                        enabled = !isOnlineLoading,
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("dictionary_to_english_button")
                                    ) {
                                        Text(strings.dictBtnToEnglish, maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelMedium)
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { switchLookupMode(DictionaryLookupMode.EN_TO_AR) },
                                        enabled = !isOnlineLoading,
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("dictionary_to_english_button")
                                    ) {
                                        Text(strings.dictBtnToArabic, maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = { triggerWikipediaLookup(searchQuery) },
                            enabled = !isOnlineLoading,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("dictionary_wikipedia_button")
                        ) {
                            Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isAr) "ويكي" else "Wiki", maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = { triggerAiExplain(searchQuery) },
                            enabled = aiWordState !is AiStreamState.Loading,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isAr) "السياق" else "Context", maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    // Built-in Google search quick launch strip
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        OutlinedButton(
                            onClick = {
                                dismissKeyboardOnly()
                                openGoogleSearch(searchQuery, GoogleSearchTab.ALL)
                            },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("dictionary_google_all_button")
                        ) {
                            Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isAr) "جوجل" else "Google", maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = {
                                dismissKeyboardOnly()
                                openGoogleSearch(searchQuery, GoogleSearchTab.IMAGES)
                            },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("dictionary_google_images_button")
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.browserTabLabel("IMAGES", "Images"), maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = {
                                dismissKeyboardOnly()
                                openGoogleSearch(searchQuery, GoogleSearchTab.VIDEOS)
                            },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("dictionary_google_videos_button")
                        ) {
                            Icon(Icons.Rounded.PlayCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.browserTabLabel("VIDEOS", "Videos"), maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                                }
                            }
                        }

                        // Selected / Online / AI Result Card (scrolls cleanly with the menu)
                        if (showResultCard) {
                            item(key = "result_card") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .glassSurface(
                            shape = RoundedCornerShape(16.dp),
                            elevation = 6.dp,
                            topAlpha = 0.84f,
                            bottomAlpha = 0.68f
                        )
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (highlightEntry != null) {
                            val showArabicTranslations = DictionaryEngine.shouldShowArabicTranslations(highlightEntry, lookupMode)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = highlightEntry.word,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            textDirection = TextDirection.Content
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    val langTag = if (highlightEntry.language != SupportedLanguage.ENGLISH) {
                                        "${highlightEntry.language.displayName} (${highlightEntry.language.nativeName})"
                                    } else {
                                        ""
                                    }
                                    val meta = listOf(highlightEntry.phonetic, highlightEntry.partOfSpeech, langTag, highlightEntry.sourceLabel)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" • ")
                                    if (meta.isNotBlank()) {
                                        Text(
                                            text = meta,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            if (highlightEntry.rootOrMorphology.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                ) {
                                    Text(
                                        text = highlightEntry.rootOrMorphology,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Medium,
                                            textDirection = TextDirection.Content
                                        ),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            if (showArabicTranslations) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "${strings.dictArabicEquivalentsTitle}: ${highlightEntry.arabicTranslations.joinToString(" • ")}",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            textDirection = TextDirection.Rtl
                                        ),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            if (highlightEntry.englishTranslations.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (isAr) "المقابل بالإنجليزية: ${highlightEntry.englishTranslations.joinToString(" • ")}"
                                        else "→ English: ${highlightEntry.englishTranslations.joinToString(" • ")}",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            textDirection = TextDirection.Ltr
                                        ),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            highlightEntry.definitions.forEachIndexed { idx, def ->
                                Text(
                                    text = if (highlightEntry.definitions.size > 1) "${idx + 1}. $def" else def,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        textDirection = TextDirection.Content
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (!highlightEntry.example.isNullOrBlank()) {
                                Text(
                                    text = "“${highlightEntry.example}”",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        textDirection = TextDirection.Content
                                    ),
                                    fontStyle = FontStyle.Italic,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (highlightEntry.synonyms.isNotEmpty()) {
                                Text(
                                    text = "${strings.dictSynonymsTitle}: ${highlightEntry.synonyms.joinToString(", ")}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        textDirection = TextDirection.Content
                                    ),
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }

                        if (!onlineError.isNullOrBlank()) {
                            Text(
                                text = onlineError.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        when (val ai = aiWordState) {
                            is AiStreamState.Loading -> {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = if (isAr) "جارٍ فهم المعنى من سياق الصفحة…" else "Checking reading context…",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            is AiStreamState.Streaming -> {
                                Text(
                                    text = if (isAr) "المعنى في السياق: ${ai.text}" else "In Context: ${ai.text}",
                                    style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            is AiStreamState.Success -> {
                                Text(
                                    text = if (isAr) "المعنى في السياق: ${ai.text}" else "In Context: ${ai.text}",
                                    style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            is AiStreamState.Error -> {
                                Text(ai.message, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                            }
                            AiStreamState.Idle -> Unit
                        }

                        val lookupWord = highlightEntry?.word ?: searchQuery.trim()
                        val wikiUrl = highlightEntry?.articleUrl
                        val linkLanguage = highlightEntry?.language ?: queryLanguage
                        if (lookupWord.isNotBlank()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (lookupMode == DictionaryLookupMode.AUTO &&
                                    linkLanguage == SupportedLanguage.ENGLISH
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .clickable {
                                                dismissKeyboardOnly()
                                                switchLookupMode(DictionaryLookupMode.EN_TO_AR)
                                            }
                                            .padding(vertical = 8.dp)
                                            .testTag("dictionary_inline_to_arabic_button")
                                    ) {
                                        Text(
                                            text = strings.dictBtnToArabic,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Icon(
                                            Icons.Rounded.Language,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clickable {
                                            dismissKeyboardOnly()
                                            val target = wikiUrl
                                                ?: "https://${linkLanguage.wikipediaCode}.m.wikipedia.org/wiki/${android.net.Uri.encode(lookupWord.replace(' ', '_'))}"
                                            openInAppBrowser(target, lookupWord, GoogleSearchTab.WIKI)
                                        }
                                        .padding(vertical = 8.dp)
                                ) {
                                    Text(
                                        text = if (isAr) "ويكيبيديا" else "Wikipedia",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Icon(
                                        Icons.Rounded.OpenInBrowser,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clickable {
                                            dismissKeyboardOnly()
                                            val slug = if (linkLanguage == SupportedLanguage.ARABIC) {
                                                LanguageDetector.stripArabicDiacriticsOnly(lookupWord)
                                            } else {
                                                lookupWord.lowercase()
                                            }
                                            val useArabicWiktionary = lookupMode == DictionaryLookupMode.AR_TO_AR ||
                                                (linkLanguage == SupportedLanguage.ARABIC &&
                                                    highlightEntry?.arabicTranslations.isNullOrEmpty() &&
                                                    highlightEntry?.englishTranslations.isNullOrEmpty())
                                            val host = if (useArabicWiktionary) "ar.m.wiktionary.org" else "en.m.wiktionary.org"
                                            val target = "https://$host/wiki/${android.net.Uri.encode(slug)}"
                                            openInAppBrowser(target, lookupWord, GoogleSearchTab.ALL)
                                        }
                                        .padding(vertical = 8.dp)
                                ) {
                                    Text(
                                        text = if (isAr) "ويكاموس" else "Wiktionary",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Icon(
                                        Icons.Rounded.OpenInBrowser,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clickable {
                                            dismissKeyboardOnly()
                                            openGoogleSearch(lookupWord, GoogleSearchTab.ALL)
                                        }
                                        .padding(vertical = 8.dp)
                                ) {
                                    Text(
                                        text = if (isAr) "جوجل" else "Google",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Icon(
                                        Icons.Rounded.Language,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clickable {
                                            dismissKeyboardOnly()
                                            openGoogleSearch(lookupWord, GoogleSearchTab.IMAGES)
                                        }
                                        .padding(vertical = 8.dp)
                                ) {
                                    Text(
                                        text = strings.browserTabLabel("IMAGES", "Images"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Icon(
                                        Icons.Rounded.Image,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clickable {
                                            dismissKeyboardOnly()
                                            openGoogleSearch(lookupWord, GoogleSearchTab.YOUTUBE)
                                        }
                                        .padding(vertical = 8.dp)
                                ) {
                                    Text(
                                        text = strings.browserTabLabel("YOUTUBE", "YouTube"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Icon(
                                        Icons.Rounded.PlayCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                                }
                            }
                        }
                        }

                        // Language-specific Alphabet Browse Strip (A–Z, أ–ي, А–Я, Turkish, etc.)
                        if (browseLanguage.browseKeys.isNotEmpty()) {
                            item(key = "alphabet_strip") {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    contentPadding = PaddingValues(vertical = 2.dp),
                                    modifier = Modifier.testTag("dictionary_alphabet_strip")
                                ) {
                                    item {
                                        FilterChip(
                                            selected = selectedLetterKey == null,
                                            onClick = { selectedLetterKey = null },
                                            label = {
                                                Text(
                                                    if (browseLanguage == SupportedLanguage.ARABIC) "أ–ي"
                                                    else "${browseLanguage.browseKeys.first()}–${browseLanguage.browseKeys.last()}",
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            },
                                            colors = glassFilterChipColors()
                                        )
                                    }
                                    items(browseLanguage.browseKeys) { keyChar ->
                                        FilterChip(
                                            selected = selectedLetterKey == keyChar,
                                            onClick = {
                                                selectedLetterKey = if (selectedLetterKey == keyChar) null else keyChar
                                                searchQuery = ""
                                            },
                                            label = { Text(keyChar, maxLines = 1, softWrap = false) },
                                            colors = glassFilterChipColors()
                                        )
                                    }
                                }
                            }
                        }

                        // Offline Dictionary List Entries (integrated in the same scrollable LazyColumn)
                        if (offlineMatches.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (searchQuery.isNotBlank()) {
                                    if (isAr) "لا توجد نتائج محلية لـ «$searchQuery»."
                                    else "No offline lexicon match for \"$searchQuery\"."
                                } else {
                                    if (isAr) "لا توجد كلمات محفوظة تحت حرف «$selectedLetterKey» في قاموس ${strings.supportedLanguageLabel(browseLanguage)}."
                                    else "No offline entries under '$selectedLetterKey' in ${browseLanguage.displayName}."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (searchQuery.isNotBlank()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OutlinedButton(onClick = { triggerOnlineLookup(searchQuery) }) {
                                        Text(
                                            when (lookupMode) {
                                                DictionaryLookupMode.EN_TO_AR -> strings.dictBtnToArabic
                                                DictionaryLookupMode.AR_TO_EN -> strings.dictBtnToEnglish
                                                DictionaryLookupMode.AR_TO_AR -> strings.dictBtnArDefinition
                                                DictionaryLookupMode.AUTO -> if (queryLanguage != SupportedLanguage.ENGLISH) {
                                                    if (isAr) "معنى وترجمة" else "Translate & Define"
                                                } else strings.dictTabDictionary
                                            }
                                        )
                                    }
                                    OutlinedButton(onClick = { triggerWikipediaLookup(searchQuery) }) {
                                        Text(if (isAr) "ويكيبيديا" else "Wikipedia")
                                    }
                                    OutlinedButton(onClick = {
                                        dismissKeyboardOnly()
                                        openGoogleSearch(searchQuery, GoogleSearchTab.ALL)
                                    }) {
                                        Text(if (isAr) "ابحث في جوجل" else "Search Google")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(offlineMatches, key = { "${lookupMode.name}_${it.language.code}_${it.sourceLabel}_${it.word}" }) { entry ->
                        val showEntryArabic = DictionaryEngine.shouldShowArabicTranslations(entry, lookupMode)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassSurface(
                                    shape = RoundedCornerShape(14.dp),
                                    elevation = 3.dp,
                                    topAlpha = 0.74f,
                                    bottomAlpha = 0.56f
                                )
                                .clickable {
                                    selectedEntry = entry
                                    onlineResult = null
                                    val resultIdx = listOf(
                                        true, // direction_strip
                                        lookupMode == DictionaryLookupMode.AUTO, // language_strip
                                        true, // search_input
                                        showPageWords,
                                        showActionRows
                                    ).count { it }
                                    scope.launch {
                                        menuListState.animateScrollToItem(resultIdx)
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = entry.word,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                textDirection = TextDirection.Content
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (entry.phonetic.isNotBlank()) {
                                            Text(
                                                text = entry.phonetic,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        if (entry.partOfSpeech.isNotBlank()) {
                                            Text(
                                                text = entry.partOfSpeech,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontStyle = FontStyle.Italic,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (entry.rootOrMorphology.isNotBlank()) {
                                        Text(
                                            text = entry.rootOrMorphology,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                textDirection = TextDirection.Content
                                            ),
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    if (showEntryArabic) {
                                        Text(
                                            text = (if (isAr) "→ عربي: " else "→ AR: ") + entry.arabicTranslations.joinToString("، "),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                textDirection = TextDirection.Rtl
                                            ),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (entry.englishTranslations.isNotEmpty()) {
                                        Text(
                                            text = "→ EN: ${entry.englishTranslations.joinToString(", ")}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                textDirection = TextDirection.Ltr
                                            ),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(
                                        text = entry.definitions.firstOrNull().orEmpty(),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            textDirection = TextDirection.Content
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        lineHeight = adaptiveSp(18f)
                                    )
                                    if (!entry.example.isNullOrBlank()) {
                                        Text(
                                            text = "“${entry.example}”",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                textDirection = TextDirection.Content
                                            ),
                                            fontStyle = FontStyle.Italic,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
}
}
