package com.example.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ChromeReaderMode
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.audio.AmbientMixerState
import com.example.audio.ConnectedMusicState
import com.example.data.local.PageAnnotationStore
import com.example.data.model.AnnotationPalettes
import com.example.data.model.BookEntity
import com.example.data.model.BookPageAnnotations
import com.example.data.model.MarkupTool
import com.example.data.model.NoteEntity
import com.example.data.model.PageFlipStyle
import com.example.data.model.ReaderFontChoice
import com.example.data.model.ReaderPaperTheme
import com.example.data.model.ReaderSettings
import com.example.data.model.StickyNote
import com.example.data.model.TapZoneMode
import com.example.data.model.TextHighlight
import com.example.data.model.VocabEntry
import com.example.reader.ActiveBookDocument
import com.example.reader.LanguageDetectionResult
import com.example.reader.LanguageDetector
import com.example.reader.SupportedLanguage
import com.example.reader.TextPage
import com.example.reader.TtsReadAloudController
import com.example.ui.components.BlurryGlassPanel
import com.example.ui.components.glassSurface
import com.example.ui.components.immersiveTopInsetDp
import com.example.ui.components.immersiveTopPadding
import com.example.ui.components.modalBlurBackdrop
import com.example.ui.components.recordBackdropLayer
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.readerColorScheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

private fun totalSpreadCount(totalPages: Int, isDual: Boolean): Int {
    val safeTotal = totalPages.coerceAtLeast(1)
    return if (!isDual || safeTotal <= 1) safeTotal else 1 + (safeTotal / 2)
}

private fun pageToSpread(page: Int, isDual: Boolean, totalPages: Int): Int {
    val safeTotal = totalPages.coerceAtLeast(1)
    val safePage = page.coerceIn(0, safeTotal - 1)
    if (!isDual || safeTotal <= 1) return safePage
    return if (safePage == 0) 0 else (1 + (safePage - 1) / 2).coerceIn(0, totalSpreadCount(safeTotal, true) - 1)
}

private fun spreadToPrimaryPage(spread: Int, isDual: Boolean, totalPages: Int): Int {
    val safeTotal = totalPages.coerceAtLeast(1)
    if (!isDual || safeTotal <= 1) return spread.coerceIn(0, safeTotal - 1)
    return if (spread <= 0) 0 else (1 + (spread - 1) * 2).coerceIn(0, safeTotal - 1)
}

@Composable
private fun Modifier.bookPageFlipEffect(
    pagerState: PagerState,
    pageIndex: Int,
    enabled: Boolean,
    style: PageFlipStyle,
    paperBg: Color,
    curlPivotYFraction: Float
): Modifier {
    if (!enabled || style == PageFlipStyle.INSTANT || style == PageFlipStyle.SMOOTH_SLIDE) {
        return this
    }
    if (style == PageFlipStyle.PAGE_CURL_3D) {
        return this.pageCurl3DEffect(
            pagerState = pagerState,
            pageIndex = pageIndex,
            enabled = true,
            paperBg = paperBg,
            curlPivotYFraction = curlPivotYFraction
        )
    }
    val pageOffsetForZ = (pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction
    val z = if (style == PageFlipStyle.PAPER_FOLD) {
        if (pageOffsetForZ >= 0f) 2f else 1f
    } else 0f
    return this.zIndex(z).graphicsLayer {
        val pageOffset = (pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction
        val clamped = pageOffset.coerceIn(-1f, 1f)
        val absOff = abs(clamped)
        when (style) {
            PageFlipStyle.BOOK_FOLD -> {
                cameraDistance = 20f * density
                rotationY = clamped * -68f
                transformOrigin = TransformOrigin(0.5f, 0.5f)
                alpha = (1f - absOff * 0.6f).coerceIn(0.2f, 1f)
            }
            PageFlipStyle.PAPER_FOLD -> {
                cameraDistance = 11f * density
                // Anchor both the turning page and underneath page in place so the top sheet
                // hinges around its left spine edge like real paper folding over.
                translationX = size.width * clamped
                if (clamped >= 0f) {
                    val eased = clamped * clamped * (3f - 2f * clamped)
                    transformOrigin = TransformOrigin(0f, 0.5f)
                    rotationY = -eased * 94f
                    scaleY = 1f - eased * 0.055f
                    scaleX = 1f - eased * 0.03f
                    alpha = (1f - ((absOff - 0.78f) / 0.22f).coerceIn(0f, 1f))
                } else {
                    val depth = absOff
                    transformOrigin = TransformOrigin(0.5f, 0.5f)
                    rotationY = 0f
                    scaleX = 1f - depth * 0.035f
                    scaleY = 1f - depth * 0.035f
                    alpha = 1f
                }
            }
            else -> Unit
        }
    }
}

@Composable
private fun PaperFoldCreaseOverlay(
    pagerState: PagerState,
    pageIndex: Int,
    enabled: Boolean,
    style: PageFlipStyle
) {
    if (!enabled || style != PageFlipStyle.PAPER_FOLD) return
    val pageOffset = ((pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction)
        .coerceIn(-1f, 1f)
    val absOff = abs(pageOffset)
    if (absOff < 0.005f) return

    Canvas(modifier = Modifier.fillMaxSize()) {
        if (pageOffset >= 0f) {
            // Top page curling away: inner spine shadow + bright curling edge sheen
            val curlStrength = (absOff * 1.4f).coerceIn(0f, 0.55f)
            drawRect(
                brush = Brush.horizontalGradient(
                    0.0f to Color.Black.copy(alpha = curlStrength * 0.45f),
                    0.18f to Color.Black.copy(alpha = curlStrength * 0.14f),
                    0.55f to Color.Transparent,
                    0.82f to Color.White.copy(alpha = curlStrength * 0.26f),
                    1.0f to Color.Black.copy(alpha = curlStrength * 0.34f)
                )
            )
        } else {
            // Underneath page revealed: soft sweeping cast shadow from the folding sheet above
            val shadowAlpha = (absOff * 0.42f).coerceIn(0f, 0.42f)
            val edge = (1f - absOff).coerceIn(0.05f, 0.98f)
            drawRect(
                brush = Brush.horizontalGradient(
                    0.0f to Color.Black.copy(alpha = shadowAlpha),
                    edge to Color.Black.copy(alpha = shadowAlpha * 0.35f),
                    (edge + 0.18f).coerceAtMost(1f) to Color.Transparent
                )
            )
        }
    }
}

data class ExtractedBookLink(
    val start: Int,
    val end: Int,
    val target: String,
    val isExternal: Boolean
)

data class PageTextResult(
    val annotatedString: AnnotatedString,
    val links: List<ExtractedBookLink>,
    val firstSearchMatchStart: Int? = null
)

private fun getBookLinkColor(theme: ReaderPaperTheme): Color {
    return when (theme) {
        ReaderPaperTheme.CHARCOAL_NIGHT, ReaderPaperTheme.AMOLED_BLACK -> Color(0xFF64B5F6)
        ReaderPaperTheme.WARM_SEPIA -> Color(0xFF1E5BB0)
        ReaderPaperTheme.CREAM_PARCHMENT -> Color(0xFF23528A)
        else -> Color(0xFF1A73E8)
    }
}

private fun trimTrailingUrlPunctuation(raw: String): String {
    var end = raw.length
    while (end > 0) {
        val ch = raw[end - 1]
        if (ch == '.' || ch == ',' || ch == ';' || ch == ':' || ch == '!' || ch == '?' || ch == ')' || ch == ']' || ch == '}' || ch == '\'' || ch == '"') {
            // Keep balanced closing paren in Wikipedia-style URLs like https://en.wikipedia.org/wiki/Foo_(bar)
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

internal fun normalizeExternalLinkTarget(target: String): String {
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

internal fun isExternalLinkTarget(target: String): Boolean {
    val lower = target.trim().lowercase()
    return lower.startsWith("http://") || lower.startsWith("https://") ||
        lower.startsWith("mailto:") || lower.startsWith("tel:") ||
        lower.startsWith("www.") ||
        Regex("""^[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}$""").matches(target.trim())
}

internal fun buildPageAnnotatedText(
    raw: String,
    useBionic: Boolean,
    highlights: List<TextHighlight>,
    linkColor: Color,
    onLinkClick: (String) -> Unit,
    searchHighlightQuery: String = ""
): PageTextResult {
    // 1. Extract markdown links [Visible Anchor](target)
    val markdownLinkRegex = Regex("""\[([^\]]+)\]\(([^)]+)\)""")
    val sb = StringBuilder()
    val links = mutableListOf<ExtractedBookLink>()
    var lastIndex = 0

    val matches = markdownLinkRegex.findAll(raw).toList()
    for (match in matches) {
        sb.append(raw.substring(lastIndex, match.range.first))
        val visibleText = match.groupValues[1]
        val rawTarget = match.groupValues[2].trim()
        val start = sb.length
        sb.append(visibleText)
        val end = sb.length
        val isExternal = isExternalLinkTarget(rawTarget)
        val target = if (isExternal) normalizeExternalLinkTarget(rawTarget) else rawTarget
        if (end > start && target.isNotBlank()) {
            links.add(ExtractedBookLink(start, end, target, isExternal))
        }
        lastIndex = match.range.last + 1
    }
    sb.append(raw.substring(lastIndex))
    val cleanText = sb.toString()

    fun addDetectedExternalLink(start: Int, rawMatch: String) {
        val cleaned = trimTrailingUrlPunctuation(rawMatch)
        if (cleaned.isBlank()) return
        val end = start + cleaned.length
        val overlaps = links.any { it.start < end && start < it.end }
        if (!overlaps) {
            links.add(ExtractedBookLink(start, end, normalizeExternalLinkTarget(cleaned), isExternal = true))
        }
    }

    // 2. Detect raw https://, http://, and mailto: URLs
    val rawUrlRegex = Regex("""(?:https?://|mailto:)[^\s<>"'\[\]{}]+""", RegexOption.IGNORE_CASE)
    for (urlMatch in rawUrlRegex.findAll(cleanText)) {
        addDetectedExternalLink(urlMatch.range.first, urlMatch.value)
    }

    // 3. Detect bare www. domain hyperlinks
    val wwwRegex = Regex("""\bwww\.[A-Za-z0-9-]+(?:\.[A-Za-z0-9-]+)+(?:[/#?][^\s<>"'\[\]{}]*)?""", RegexOption.IGNORE_CASE)
    for (wwwMatch in wwwRegex.findAll(cleanText)) {
        addDetectedExternalLink(wwwMatch.range.first, wwwMatch.value)
    }

    // 4. Detect bare email addresses
    val emailRegex = Regex("""\b[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}\b""")
    for (emailMatch in emailRegex.findAll(cleanText)) {
        addDetectedExternalLink(emailMatch.range.first, emailMatch.value)
    }

    val sortedLinks = links.sortedBy { it.start }
    val base = if (useBionic) buildBionicText(cleanText) else AnnotatedString(cleanText)

    var firstSearchMatchOffset: Int? = null
    val annotated = buildAnnotatedString {
        append(base)

        val linkStyles = TextLinkStyles(
            style = SpanStyle(
                color = linkColor,
                textDecoration = TextDecoration.Underline,
                fontWeight = FontWeight.Medium
            ),
            focusedStyle = SpanStyle(
                color = linkColor,
                textDecoration = TextDecoration.Underline,
                background = linkColor.copy(alpha = 0.16f)
            ),
            hoveredStyle = SpanStyle(
                color = linkColor,
                textDecoration = TextDecoration.Underline,
                background = linkColor.copy(alpha = 0.16f)
            ),
            pressedStyle = SpanStyle(
                color = linkColor.copy(alpha = 0.72f),
                textDecoration = TextDecoration.Underline
            )
        )

        for (link in sortedLinks) {
            if (link.isExternal) {
                addLink(
                    LinkAnnotation.Url(
                        url = link.target,
                        styles = linkStyles,
                        linkInteractionListener = { onLinkClick(link.target) }
                    ),
                    link.start,
                    link.end
                )
            } else {
                addLink(
                    LinkAnnotation.Clickable(
                        tag = link.target,
                        styles = linkStyles,
                        linkInteractionListener = { onLinkClick(link.target) }
                    ),
                    link.start,
                    link.end
                )
            }
        }

        for (hl in highlights) {
            val snippet = hl.textSnippet.trim()
            if (snippet.isEmpty()) continue
            var searchFrom = 0
            while (searchFrom < cleanText.length) {
                val idx = cleanText.indexOf(snippet, startIndex = searchFrom, ignoreCase = true)
                if (idx < 0) break
                addStyle(
                    style = SpanStyle(background = Color(hl.colorArgb).copy(alpha = hl.opacity.coerceIn(0.05f, 1f))),
                    start = idx,
                    end = (idx + snippet.length).coerceAtMost(cleanText.length)
                )
                searchFrom = idx + snippet.length
            }
        }

        val trimmedSearch = searchHighlightQuery.trim()
        val hasShortScriptSearch = trimmedSearch.any {
            LanguageDetector.isArabicChar(it) ||
                Character.UnicodeScript.of(it.code) == Character.UnicodeScript.HAN ||
                Character.UnicodeScript.of(it.code) == Character.UnicodeScript.HIRAGANA ||
                Character.UnicodeScript.of(it.code) == Character.UnicodeScript.KATAKANA ||
                Character.UnicodeScript.of(it.code) == Character.UnicodeScript.HANGUL
        }
        if (trimmedSearch.length >= 2 || (hasShortScriptSearch && trimmedSearch.isNotEmpty())) {
            var searchFrom = 0
            while (searchFrom < cleanText.length) {
                val idx = cleanText.indexOf(trimmedSearch, startIndex = searchFrom, ignoreCase = true)
                if (idx < 0) break
                if (firstSearchMatchOffset == null) {
                    firstSearchMatchOffset = idx
                }
                addStyle(
                    style = SpanStyle(
                        background = Color(0xFFFFEB3B).copy(alpha = 0.88f),
                        color = Color(0xFF181818),
                        fontWeight = FontWeight.SemiBold
                    ),
                    start = idx,
                    end = (idx + trimmedSearch.length).coerceAtMost(cleanText.length)
                )
                searchFrom = (idx + trimmedSearch.length).coerceAtLeast(idx + 1)
            }
        }
    }

    return PageTextResult(
        annotatedString = annotated,
        links = sortedLinks,
        firstSearchMatchStart = firstSearchMatchOffset
    )
}

@Composable
private fun SelectableLinkedPageText(
    pageResult: PageTextResult,
    fontFamily: FontFamily,
    fontSizeSp: Float,
    letterSpacingEm: Float,
    lineHeightSp: Float,
    textAlign: TextAlign,
    textColor: Color,
    isSelectionEnabled: Boolean,
    onLinkClick: (String) -> Unit,
    onPlainTap: (() -> Unit)? = null,
    onDoubleTap: (() -> Unit)? = null,
    scrollState: ScrollState? = null,
    modifier: Modifier = Modifier
) {
    var layoutResult by remember(pageResult.annotatedString) { mutableStateOf<TextLayoutResult?>(null) }

    LaunchedEffect(pageResult.firstSearchMatchStart, layoutResult) {
        val targetOffset = pageResult.firstSearchMatchStart ?: return@LaunchedEffect
        val layout = layoutResult ?: return@LaunchedEffect
        val hostScroll = scrollState ?: return@LaunchedEffect
        val len = pageResult.annotatedString.length
        if (len > 0) {
            val safeIdx = targetOffset.coerceIn(0, len - 1)
            val box = layout.getBoundingBox(safeIdx)
            hostScroll.animateScrollTo((box.top - 120f).roundToInt().coerceAtLeast(0))
        }
    }

    val textModifier = modifier.pointerInput(pageResult.links, onPlainTap, onDoubleTap) {
        detectTapGestures(
            onDoubleTap = { onDoubleTap?.invoke() },
            onTap = { tapOffset ->
                val layout = layoutResult
                if (layout != null && pageResult.links.isNotEmpty()) {
                    val offsetIdx = layout.getOffsetForPosition(tapOffset)
                    val matchedLink = pageResult.links.firstOrNull { link ->
                        offsetIdx >= (link.start - 1).coerceAtLeast(0) && offsetIdx <= link.end
                    }
                    if (matchedLink != null) {
                        onLinkClick(matchedLink.target)
                        return@detectTapGestures
                    }
                }
                onPlainTap?.invoke()
            }
        )
    }

    if (isSelectionEnabled) {
        SelectionContainer {
            Text(
                text = pageResult.annotatedString,
                style = MaterialTheme.typography.bodyLarge.copy(
                    textDirection = TextDirection.Content
                ),
                fontFamily = fontFamily,
                fontSize = fontSizeSp.sp,
                letterSpacing = letterSpacingEm.em,
                lineHeight = lineHeightSp.sp,
                textAlign = textAlign,
                color = textColor,
                onTextLayout = { layoutResult = it },
                modifier = textModifier
            )
        }
    } else {
        Text(
            text = pageResult.annotatedString,
            style = MaterialTheme.typography.bodyLarge.copy(
                textDirection = TextDirection.Content
            ),
            fontFamily = fontFamily,
            fontSize = fontSizeSp.sp,
            letterSpacing = letterSpacingEm.em,
            lineHeight = lineHeightSp.sp,
            textAlign = textAlign,
            color = textColor,
            onTextLayout = { layoutResult = it },
            modifier = textModifier
        )
    }
}

private fun buildVisualColorMatrixArray(eInk: Boolean, invert: Boolean): FloatArray? {
    if (!eInk && !invert) return null
    val matrix = ColorMatrix()
    if (eInk) {
        matrix.setToSaturation(0f)
    }
    if (invert) {
        val inv = ColorMatrix(
            floatArrayOf(
                -1f, 0f, 0f, 0f, 255f,
                0f, -1f, 0f, 0f, 255f,
                0f, 0f, -1f, 0f, 255f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        matrix.timesAssign(inv)
    }
    return matrix.values
}

private fun buildVisualColorFilter(eInk: Boolean, invert: Boolean): ColorFilter? {
    val values = buildVisualColorMatrixArray(eInk, invert) ?: return null
    return ColorFilter.colorMatrix(ColorMatrix(values))
}

private data class SnippetLaunchData(
    val bitmap: Bitmap,
    val highResSource: SnippetHighResSource? = null,
    val initialCropRect: NormalizedCropRect? = null
)

private fun scaleBitmapWithinMaxDim(src: Bitmap, maxDim: Int = 3400): Bitmap {
    val w = src.width.coerceAtLeast(1)
    val h = src.height.coerceAtLeast(1)
    val largest = maxOf(w, h)
    if (largest <= maxDim) return src
    val scale = maxDim.toFloat() / largest.toFloat()
    val dstW = (w * scale).roundToInt().coerceAtLeast(1)
    val dstH = (h * scale).roundToInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(src, dstW, dstH, true)
}

@Composable
fun ReaderScreen(
    book: BookEntity,
    notes: List<NoteEntity>,
    vocabVault: List<VocabEntry>,
    initialPageOverride: Int? = null,
    onConsumeInitialPageOverride: () -> Unit = {},
    readerSettings: ReaderSettings,
    ambientState: AmbientMixerState,
    musicState: ConnectedMusicState,
    musicPlayerFace: com.example.data.model.MusicPlayerFace = com.example.data.model.MusicPlayerFace.CLASSIC,
    onSelectMusicPlayerFace: (com.example.data.model.MusicPlayerFace) -> Unit = {},
    onUpdateReaderSettings: (ReaderSettings) -> Unit,
    onUpdateProgress: (bookId: Long, currentPage: Int, totalPages: Int) -> Unit,
    onRecordReadingSeconds: (Long) -> Unit,
    onToggleBookmark: (bookId: Long, pageIndex: Int, currentlyBookmarked: Boolean) -> Unit,
    onAddMarginNote: (bookId: Long, pageIndex: Int, noteText: String) -> Unit,
    onDeleteNote: (Long) -> Unit,
    onSaveQuote: (bookTitle: String, author: String, pageNumber: Int, text: String) -> Unit,
    onAddVocabWord: (word: String, bookTitle: String, note: String) -> Unit,
    onSetSoundVolume: (String, Float) -> Unit,
    onToggleMasterAudio: () -> Unit,
    onToggleMusicPlayPause: () -> Unit,
    onSkipNextMusic: () -> Unit,
    onSkipPrevMusic: () -> Unit,
    onSeekMusic: (Long) -> Unit = {},
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val isAr = strings.language.isRtl
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }

    var isLoading by remember(book.id) { mutableStateOf(true) }
    var errorMsg by remember(book.id) { mutableStateOf<String?>(null) }
    var document by remember(book.id) { mutableStateOf<ActiveBookDocument?>(null) }
    var textPages by remember(book.id) { mutableStateOf<List<TextPage>>(emptyList()) }
    var totalPages by remember(book.id) { mutableIntStateOf(book.safeTotalPages) }
    var currentPage by remember(book.id) { mutableIntStateOf(book.currentPage.coerceIn(0, book.safeTotalPages - 1)) }
    var sessionSeconds by remember(book.id) { mutableIntStateOf(0) }

    var showHud by remember { mutableStateOf(true) }
    var showOptionsSheet by remember { mutableStateOf(false) }
    var showToolsSheet by remember { mutableStateOf(false) }
    var showContentsSheet by remember { mutableStateOf(false) }
    var showSearchSheet by remember { mutableStateOf(false) }
    var showSoundSheet by remember { mutableStateOf(false) }
    var showAddNoteDialog by remember { mutableStateOf(false) }
    var showGoToPageDialog by remember { mutableStateOf(false) }
    var showWordLookupDialog by remember { mutableStateOf(false) }
    var snippetSession by remember(book.id) { mutableStateOf<SnippetLaunchData?>(null) }
    var lensSession by remember(book.id) { mutableStateOf<SnippetLaunchData?>(null) }
    var initialDictionaryQuery by remember { mutableStateOf("") }
    var showCollectQuoteDialog by remember { mutableStateOf(false) }
    var showHighlightDialog by remember { mutableStateOf(false) }
    var activeSearchHighlight by remember(book.id) { mutableStateOf<Pair<Int, String>?>(null) }
    val density = LocalDensity.current
    val fontFamilyResolver = LocalFontFamilyResolver.current
    val bodyTypography = MaterialTheme.typography.bodyLarge
    val labelSmallTypography = MaterialTheme.typography.labelSmall
    val topInsetDp = immersiveTopInsetDp()
    val navBottomPx = WindowInsets.navigationBars.getBottom(density)
    val textScrollOffsets = remember(book.id) { mutableStateMapOf<Int, Int>() }
    var activeTextZoomScale by remember(book.id) { mutableFloatStateOf(1f) }

    val defineTextToolbar = remember(view, strings.actionDefine) {
        DefineTextToolbar(
            view = view,
            onDefineWord = { selectedWord ->
                initialDictionaryQuery = selectedWord
                showWordLookupDialog = true
            },
            defineLabel = strings.actionDefine
        )
    }
    DisposableEffect(defineTextToolbar) {
        onDispose { defineTextToolbar.hide() }
    }

    // Per-book sticky notes, markup strokes & text highlights
    val annotationStore = remember(context) { PageAnnotationStore(context) }
    var allPageAnnotations by remember(book.id) { mutableStateOf<Map<Int, BookPageAnnotations>>(emptyMap()) }
    var showMarkupDock by remember { mutableStateOf(false) }
    var activeMarkupTool by remember { mutableStateOf(MarkupTool.READ) }
    var penColorArgb by rememberSaveable { mutableLongStateOf(AnnotationPalettes.penColors.first()) }
    var penWidthDp by rememberSaveable { mutableFloatStateOf(AnnotationPalettes.penWidthsDp[1]) }
    var penStraightMode by rememberSaveable { mutableStateOf(false) }
    var penOpacity by rememberSaveable { mutableFloatStateOf(1f) }
    var highlighterColorArgb by rememberSaveable { mutableLongStateOf(AnnotationPalettes.highlighterColors.first()) }
    var highlighterWidthDp by rememberSaveable { mutableFloatStateOf(AnnotationPalettes.highlighterWidthsDp[1]) }
    var highlighterStraightMode by rememberSaveable { mutableStateOf(false) }
    var highlighterOpacity by rememberSaveable { mutableFloatStateOf(0.36f) }
    var activeVisualPageTransform by remember(book.id) { mutableStateOf<PdfViewportTransform?>(null) }
    var activeVisualPageZoom by remember(book.id) { mutableFloatStateOf(1f) }

    LaunchedEffect(book.id) {
        allPageAnnotations = annotationStore.loadForBook(book.id)
    }

    fun updatePageAnnotations(pageIdx: Int, transform: (BookPageAnnotations) -> BookPageAnnotations) {
        val current = allPageAnnotations[pageIdx] ?: BookPageAnnotations()
        val updated = transform(current)
        val nextMap = allPageAnnotations.toMutableMap().apply {
            if (updated.isEmpty) remove(pageIdx) else put(pageIdx, updated)
        }
        allPageAnnotations = nextMap
        scope.launch { annotationStore.saveForBook(book.id, nextMap) }
    }

    val isMarkupDrawingActive = showMarkupDock && activeMarkupTool != MarkupTool.READ
    val currentPageAnnotations = allPageAnnotations[currentPage] ?: BookPageAnnotations()

    var ttsRequestedNextPage by remember { mutableStateOf(false) }
    val ttsController = remember(book.id) {
        TtsReadAloudController(context) {
            ttsRequestedNextPage = true
        }
    }
    val isTtsReady by ttsController.isReady.collectAsState()
    val isTtsSpeaking by ttsController.isSpeaking.collectAsState()

    var currentPdfPageText by remember(book.id) { mutableStateOf("") }
    var documentDetectedLanguage by remember(book.id) {
        mutableStateOf(LanguageDetectionResult(SupportedLanguage.ENGLISH, 0f))
    }
    LaunchedEffect(document, isLoading) {
        val doc = document
        if (doc != null && !isLoading) {
            documentDetectedLanguage = if (doc.isPdfDocument) {
                doc.detectDocumentLanguage()
            } else {
                doc.documentLanguage
            }
        }
    }
    LaunchedEffect(document, currentPage, isLoading) {
        val doc = document
        if (doc != null && doc.isPdfDocument && !isLoading) {
            val cached = doc.getCachedPdfPageText(currentPage)
            currentPdfPageText = if (cached.isNotBlank()) {
                cached
            } else {
                doc.getPdfPageGeometry(currentPage)?.fullText.orEmpty()
            }
        } else {
            currentPdfPageText = ""
        }
    }
    val activePageText = if (document?.isPdfDocument == true) {
        currentPdfPageText.ifBlank { document?.getCachedPdfPageText(currentPage).orEmpty() }
    } else {
        textPages.getOrNull(currentPage)?.content.orEmpty()
    }
    val detectedPageLanguage = remember(activePageText, documentDetectedLanguage) {
        val pageResult = LanguageDetector.detectLanguage(activePageText)
        if ((activePageText.isBlank() || pageResult.confidence < 0.55f) &&
            documentDetectedLanguage.confidence >= 0.55f
        ) {
            documentDetectedLanguage
        } else {
            pageResult
        }
    }

    LaunchedEffect(readerSettings.ttsSpeed) {
        ttsController.setRate(readerSettings.ttsSpeed)
    }

    LaunchedEffect(detectedPageLanguage.language) {
        ttsController.setLanguage(detectedPageLanguage.language)
    }

    DisposableEffect(book.id) {
        onDispose {
            ttsController.shutdown()
            document?.close()
        }
    }

    // Request focus for volume-key page turning when enabled
    LaunchedEffect(readerSettings.volumeKeyTurn) {
        if (readerSettings.volumeKeyTurn) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    // Auto-advance page when TTS finishes speaking current page
    LaunchedEffect(ttsRequestedNextPage) {
        if (ttsRequestedNextPage) {
            ttsRequestedNextPage = false
            val next = currentPage + 1
            if (next < totalPages) {
                currentPage = next
                onUpdateProgress(book.id, currentPage, totalPages)
                val nextText = if (document?.isPdfDocument == true) {
                    document?.getPdfPageGeometry(next)?.fullText.orEmpty()
                } else {
                    textPages.getOrNull(next)?.content.orEmpty()
                }
                if (nextText.isNotBlank()) {
                    ttsController.speak(nextText)
                }
            }
        }
    }



    // Keep screen awake & apply per-reader screen brightness override cleanly
    DisposableEffect(readerSettings.keepScreenOn, readerSettings.screenBrightness) {
        val window = (context as? Activity)?.window
        val originalBrightness = window?.attributes?.screenBrightness ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        if (readerSettings.keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        window?.let { win ->
            val lp = win.attributes
            lp.screenBrightness = if (readerSettings.screenBrightness >= 0f) {
                readerSettings.screenBrightness.coerceIn(0.05f, 1f)
            } else {
                WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            }
            win.attributes = lp
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            window?.let { win ->
                val lp = win.attributes
                lp.screenBrightness = originalBrightness
                win.attributes = lp
            }
        }
    }

    // Track active reading session time
    LaunchedEffect(book.id) {
        while (true) {
            delay(15_000L)
            sessionSeconds += 15
            onRecordReadingSeconds(15L)
        }
    }

    var isVisualDocument by remember(book.id) { mutableStateOf(false) }

    LaunchedEffect(book.id) {
        isLoading = true
        errorMsg = null
        runCatching {
            val doc = ActiveBookDocument(book, context)
            val pages = doc.open(readerSettings)
            document = doc
            isVisualDocument = doc.isVisualDocument
            textPages = pages
            totalPages = doc.totalPages.coerceAtLeast(1)
            val startPage = initialPageOverride ?: book.currentPage
            currentPage = startPage.coerceIn(0, totalPages - 1)
            if (initialPageOverride != null) {
                onConsumeInitialPageOverride()
            }
            onUpdateProgress(book.id, currentPage, totalPages)
        }.onFailure { err ->
            errorMsg = err.localizedMessage ?: strings.readerCouldNotOpen
        }
        isLoading = false
    }

    LaunchedEffect(initialPageOverride, isLoading, totalPages) {
        val target = initialPageOverride
        if (target != null && !isLoading) {
            val clamped = target.coerceIn(0, totalPages - 1)
            currentPage = clamped
            onUpdateProgress(book.id, clamped, totalPages)
            onConsumeInitialPageOverride()
        }
    }

    // Repaginate text documents cleanly when typography or margin settings change
    LaunchedEffect(readerSettings.fontSizeSp, readerSettings.lineHeightMultiplier, readerSettings.marginSize) {
        val doc = document ?: return@LaunchedEffect
        if (!doc.isVisualDocument && !isLoading) {
            val prevRatio = currentPage.toFloat() / totalPages.coerceAtLeast(1).toFloat()
            val updated = doc.repaginateText(readerSettings)
            if (updated.isNotEmpty()) {
                textPages = updated
                totalPages = updated.size
                currentPage = (prevRatio * totalPages).roundToInt().coerceIn(0, totalPages - 1)
                onUpdateProgress(book.id, currentPage, totalPages)
            }
        }
    }

    val isCurrentPageBookmarked = remember(notes, currentPage) {
        notes.any { it.isBookmark && it.pageIndex == currentPage }
    }
    val currentPageNotesCount = remember(notes, currentPage) {
        notes.count { !it.isBookmark && it.pageIndex == currentPage }
    }

    val (rawPaperBg, rawPaperText, rawPaperMuted) = when (readerSettings.paperTheme) {
        ReaderPaperTheme.CRISP_DAY -> Triple(Color(0xFFFAFAFA), Color(0xFF1A2026), Color(0xFF66707A))
        ReaderPaperTheme.CREAM_PARCHMENT -> Triple(Color(0xFFF7F2E7), Color(0xFF2B2219), Color(0xFF7B6B58))
        ReaderPaperTheme.WARM_SEPIA -> Triple(Color(0xFFEEDDC2), Color(0xFF332415), Color(0xFF765E46))
        ReaderPaperTheme.CHARCOAL_NIGHT -> Triple(Color(0xFF16181C), Color(0xFFE5E8EC), Color(0xFF939DA8))
        ReaderPaperTheme.AMOLED_BLACK -> Triple(Color(0xFF000000), Color(0xFFDFDFDF), Color(0xFF888888))
    }

    // E-Ink Monochrome transforms paper tones cleanly into crisp ink-on-slate paper
    val paperBg = if (readerSettings.eInkGrayscale) {
        if (readerSettings.paperTheme == ReaderPaperTheme.CHARCOAL_NIGHT || readerSettings.paperTheme == ReaderPaperTheme.AMOLED_BLACK) Color(0xFF181818) else Color(0xFFEFEFEF)
    } else rawPaperBg
    val paperText = if (readerSettings.eInkGrayscale) {
        if (readerSettings.paperTheme == ReaderPaperTheme.CHARCOAL_NIGHT || readerSettings.paperTheme == ReaderPaperTheme.AMOLED_BLACK) Color(0xFFE4E4E4) else Color(0xFF141414)
    } else rawPaperText
    val paperMuted = if (readerSettings.eInkGrayscale) Color(0xFF6E6E6E) else rawPaperMuted

    // Separate PDF / visual document canvas background color (independent from paper/UI theme)
    val rawPdfBg = when (readerSettings.pdfBackgroundTheme) {
        ReaderPaperTheme.CRISP_DAY -> Color(0xFFFAFAFA)
        ReaderPaperTheme.CREAM_PARCHMENT -> Color(0xFFF7F2E7)
        ReaderPaperTheme.WARM_SEPIA -> Color(0xFFEEDDC2)
        ReaderPaperTheme.CHARCOAL_NIGHT -> Color(0xFF16181C)
        ReaderPaperTheme.AMOLED_BLACK -> Color(0xFF000000)
    }
    val isPdfDarkBg = readerSettings.pdfBackgroundTheme == ReaderPaperTheme.CHARCOAL_NIGHT ||
        readerSettings.pdfBackgroundTheme == ReaderPaperTheme.AMOLED_BLACK
    val pdfBg = if (readerSettings.eInkGrayscale) {
        if (isPdfDarkBg) Color(0xFF181818) else Color(0xFFEFEFEF)
    } else rawPdfBg

    val chosenFontFamily = when (readerSettings.fontChoice) {
        ReaderFontChoice.LORA_SERIF -> LoraFontFamily
        ReaderFontChoice.PLAYFAIR -> PlayfairDisplayFontFamily
        ReaderFontChoice.JAKARTA_SANS -> PlusJakartaSansFontFamily
        ReaderFontChoice.JETBRAINS_MONO -> JetBrainsMonoFontFamily
    }

    val isDualActive = readerSettings.isDualPageMode && totalPages > 1
    LaunchedEffect(currentPage, isDualActive, totalPages) {
        val active = activeSearchHighlight ?: return@LaunchedEffect
        if (pageToSpread(currentPage, isDualActive, totalPages) != pageToSpread(active.first, isDualActive, totalPages)) {
            activeSearchHighlight = null
        }
    }
    val triggerHapticTurn: () -> Unit = {
        if (readerSettings.hapticPageTurn) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val isReaderOverlayOpen = showOptionsSheet || showToolsSheet || showContentsSheet ||
        showSearchSheet || showSoundSheet || showAddNoteDialog || showGoToPageDialog ||
        showWordLookupDialog || showCollectQuoteDialog || showHighlightDialog ||
        snippetSession != null

    LaunchedEffect(isVisualDocument) {
        if (!isVisualDocument) {
            activeVisualPageTransform = null
            activeVisualPageZoom = 1f
        }
    }

    val activeReaderScheme = remember(readerSettings.paperTheme, readerSettings.eInkGrayscale) {
        readerColorScheme(readerSettings.paperTheme, readerSettings.eInkGrayscale)
    }

    val isDarkPaper = activeReaderScheme.surface.luminance() < 0.5f
    val readerSelectionColors = remember(isDarkPaper) {
        if (isDarkPaper) {
            TextSelectionColors(
                handleColor = Color(0xFF60A5FA),
                backgroundColor = Color(0xFF3B82F6).copy(alpha = 0.36f)
            )
        } else {
            TextSelectionColors(
                handleColor = Color(0xFF2563EB),
                backgroundColor = Color(0xFF2563EB).copy(alpha = 0.28f)
            )
        }
    }

    MaterialTheme(colorScheme = activeReaderScheme) {
        CompositionLocalProvider(
            LocalContentColor provides activeReaderScheme.onSurface,
            LocalTextSelectionColors provides readerSelectionColors
        ) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isVisualDocument) pdfBg else paperBg)
            .pointerInput(activeSearchHighlight != null) {
                if (activeSearchHighlight == null) return@pointerInput
                val touchSlop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val downPos = down.position
                    val downTime = System.currentTimeMillis()
                    var movedOrMulti = false
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val pointer = event.changes.firstOrNull { it.id == down.id }
                            ?: event.changes.firstOrNull()
                            ?: break
                        if (!pointer.pressed) {
                            if (!movedOrMulti && (System.currentTimeMillis() - downTime) < 450L) {
                                activeSearchHighlight = null
                            }
                            break
                        }
                        if (event.changes.count { it.pressed } > 1 ||
                            (pointer.position - downPos).getDistance() > touchSlop
                        ) {
                            movedOrMulti = true
                        }
                    }
                }
            }
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                if (!readerSettings.volumeKeyTurn || keyEvent.type != KeyEventType.KeyDown) {
                    false
                } else {
                    when (keyEvent.nativeKeyEvent.keyCode) {
                        KeyEvent.KEYCODE_VOLUME_DOWN -> {
                            val spreadCount = totalSpreadCount(totalPages, isDualActive)
                            val nextSpread = (pageToSpread(currentPage, isDualActive, totalPages) + 1).coerceAtMost(spreadCount - 1)
                            val next = spreadToPrimaryPage(nextSpread, isDualActive, totalPages)
                            if (next != currentPage) {
                                currentPage = next
                                onUpdateProgress(book.id, currentPage, totalPages)
                                triggerHapticTurn()
                            }
                            true
                        }
                        KeyEvent.KEYCODE_VOLUME_UP -> {
                            val prevSpread = (pageToSpread(currentPage, isDualActive, totalPages) - 1).coerceAtLeast(0)
                            val prev = spreadToPrimaryPage(prevSpread, isDualActive, totalPages)
                            if (prev != currentPage) {
                                currentPage = prev
                                onUpdateProgress(book.id, currentPage, totalPages)
                                triggerHapticTurn()
                            }
                            true
                        }
                        else -> false
                    }
                }
            }
    ) {
        val readerBackdropLayer = rememberGraphicsLayer()
        var readerBackdropOrigin by remember { mutableStateOf(Offset.Zero) }
        var readerBackdropSize by remember { mutableStateOf(IntSize.Zero) }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .modalBlurBackdrop(isBlurred = isReaderOverlayOpen, radius = 18.dp)
        ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned {
                    readerBackdropOrigin = it.positionInRoot()
                    readerBackdropSize = it.size
                }
                .recordBackdropLayer(readerBackdropLayer)
        ) {
        when {
            isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (isAr) "جارٍ فتح «${book.title}»…"
                            else "Detecting content & opening ${book.title}...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = paperMuted
                        )
                    }
                }
            }
            errorMsg != null -> {
                Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(strings.readerCouldNotOpen, style = MaterialTheme.typography.headlineSmall, color = paperText)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(errorMsg.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = paperMuted)
                        Spacer(modifier = Modifier.height(20.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { onClose() }
                        ) {
                            Text(
                                text = strings.readerCloseReader,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            }
            isVisualDocument -> {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                VisualSpreadReader(
                    document = document,
                    totalPages = totalPages,
                    currentPage = currentPage,
                    isDualPageMode = isDualActive,
                    pageFlipAnimation = readerSettings.pageFlipAnimation,
                    pageFlipStyle = readerSettings.pageFlipStyle,
                    tapZoneMode = readerSettings.tapZoneMode,
                    visualRotationDeg = readerSettings.visualRotationDeg,
                    visualColorFilter = buildVisualColorFilter(readerSettings.eInkGrayscale, readerSettings.invertVisualColors),
                    isNightMode = isPdfDarkBg,
                    paperBg = pdfBg,
                    paperMuted = paperMuted,
                    pagerScrollEnabled = !isMarkupDrawingActive,
                    activeSearchHighlight = activeSearchHighlight,
                    onPageChanged = { nextPage ->
                        val clamped = nextPage.coerceIn(0, totalPages - 1)
                        if (clamped != currentPage) {
                            currentPage = clamped
                            onUpdateProgress(book.id, currentPage, totalPages)
                            triggerHapticTurn()
                        }
                    },
                    onToggleHud = { showHud = !showHud },
                    onDefineWord = { word ->
                        initialDictionaryQuery = word
                        showWordLookupDialog = true
                    },
                    onOpenExternalLink = { rawUrl ->
                        try {
                            val safeUri = Uri.parse(normalizeExternalLinkTarget(rawUrl))
                            val intent = Intent(Intent.ACTION_VIEW, safeUri).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            Toast.makeText(
                                context,
                                if (isAr) "تعذّر فتح الرابط: ${e.localizedMessage ?: rawUrl}"
                                else "Cannot open link: ${e.localizedMessage ?: rawUrl}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    onActivePageTransformChanged = { transform, zoom ->
                        if (activeVisualPageTransform != transform || activeVisualPageZoom != zoom) {
                            activeVisualPageTransform = transform
                            activeVisualPageZoom = zoom
                        }
                    }
                )
                }
            }
            else -> {
                val totalTextPages = textPages.size.coerceAtLeast(1)
                val spreadCount = totalSpreadCount(totalTextPages, isDualActive)
                val currentSpread = pageToSpread(currentPage, isDualActive, totalTextPages)

                val pagerState = rememberPagerState(
                    initialPage = currentSpread,
                    pageCount = { spreadCount }
                )
                var lastSyncedDualMode by remember { mutableStateOf(isDualActive) }
                var curlPivotYFraction by remember { mutableFloatStateOf(0.72f) }

                LaunchedEffect(isDualActive, spreadCount) {
                    if (lastSyncedDualMode != isDualActive) {
                        val target = pageToSpread(currentPage, isDualActive, totalTextPages)
                        if (target in 0 until spreadCount && pagerState.currentPage != target) {
                            pagerState.scrollToPage(target)
                        }
                        lastSyncedDualMode = isDualActive
                    }
                }

                LaunchedEffect(currentSpread, spreadCount) {
                    if (lastSyncedDualMode == isDualActive &&
                        pagerState.currentPage != currentSpread &&
                        currentSpread in 0 until spreadCount
                    ) {
                        animateReaderPageTurn(
                            pagerState = pagerState,
                            targetSpread = currentSpread,
                            enabled = readerSettings.pageFlipAnimation,
                            style = readerSettings.pageFlipStyle
                        )
                    }
                }

                LaunchedEffect(pagerState.currentPage, isDualActive, totalTextPages) {
                    if (lastSyncedDualMode != isDualActive) return@LaunchedEffect
                    val spread = pagerState.currentPage
                    val currentPageSpread = pageToSpread(currentPage, isDualActive, totalTextPages)
                    if (spread != currentPageSpread) {
                        val mappedPage = spreadToPrimaryPage(spread, isDualActive, totalTextPages)
                        if (mappedPage in textPages.indices) {
                            currentPage = mappedPage
                            onUpdateProgress(book.id, currentPage, totalTextPages)
                            triggerHapticTurn()
                        }
                    }
                }

                val linkAccentColor = remember(readerSettings.paperTheme) {
                    getBookLinkColor(readerSettings.paperTheme)
                }

                val handleBookLink: (String) -> Unit = remember(document, totalTextPages, isDualActive) {
                    { rawTarget ->
                        val target = rawTarget.trim()
                        val normalized = normalizeExternalLinkTarget(target)
                        if (isExternalLinkTarget(target)) {
                            try {
                                val safeUri = Uri.parse(normalized)
                                val intent = Intent(Intent.ACTION_VIEW, safeUri).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                Toast.makeText(
                                    context,
                                    if (isAr) "تعذّر فتح الرابط: ${e.localizedMessage ?: target}"
                                    else "Cannot open link: ${e.localizedMessage ?: target}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        } else {
                            val targetPageIndex = document?.findPageIndexForTarget(target)
                            if (targetPageIndex != null) {
                                val targetSpread = pageToSpread(targetPageIndex, isDualActive, totalTextPages)
                                scope.launch {
                                    animateReaderPageTurn(
                                        pagerState = pagerState,
                                        targetSpread = targetSpread,
                                        enabled = readerSettings.pageFlipAnimation,
                                        style = readerSettings.pageFlipStyle
                                    )
                                }
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            } else if (target.contains(".") && !target.contains(" ")) {
                                try {
                                    val fullUrl = "https://${target.trimStart('/')}"
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(fullUrl)).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    Toast.makeText(
                                        context,
                                        if (isAr) "تعذّر فتح رابط الويب: $target"
                                        else "Cannot open web link: $target",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            } else {
                                Toast.makeText(
                                    context,
                                    if (isAr) "القسم المطلوب غير موجود: $target"
                                    else "Target section not found: $target",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                }

                CompositionLocalProvider(
                    LocalTextToolbar provides defineTextToolbar,
                    LocalLayoutDirection provides LayoutDirection.Ltr
                ) {
                val isCurlActive = readerSettings.pageFlipAnimation &&
                    readerSettings.pageFlipStyle == PageFlipStyle.PAGE_CURL_3D
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = !isMarkupDrawingActive,
                    beyondViewportPageCount = if (isCurlActive) 1 else 0,
                    flingBehavior = rememberReaderFlingBehavior(pagerState, readerSettings.pageFlipStyle),
                    modifier = Modifier
                        .fillMaxSize()
                        .trackCurlTouchPivotY(enabled = isCurlActive) { curlPivotYFraction = it }
                ) { spreadIdx ->
                    var textScale by remember(spreadIdx, isDualActive) { mutableFloatStateOf(1f) }
                    val effectiveFontSizeSp = (readerSettings.fontSizeSp * textScale).coerceIn(10f, 72f)
                    val effectiveLineHeightSp = effectiveFontSizeSp * readerSettings.lineHeightMultiplier

                    LaunchedEffect(textScale, pagerState.currentPage, spreadIdx) {
                        if (spreadIdx == pagerState.currentPage) {
                            activeTextZoomScale = textScale
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .bookPageFlipEffect(
                                pagerState = pagerState,
                                pageIndex = spreadIdx,
                                enabled = readerSettings.pageFlipAnimation,
                                style = readerSettings.pageFlipStyle,
                                paperBg = paperBg,
                                curlPivotYFraction = curlPivotYFraction
                            )
                            .background(paperBg)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(spreadIdx, isDualActive, readerSettings.tapZoneMode, isMarkupDrawingActive, readerSettings.pageFlipAnimation, readerSettings.pageFlipStyle) {
                                    if (isMarkupDrawingActive) return@pointerInput
                                    detectTapGestures(
                                        onDoubleTap = {
                                            textScale = if (textScale > 1.08f) 1f else 1.6f
                                        },
                                        onTap = { offset ->
                                            val w = size.width
                                            when (readerSettings.tapZoneMode) {
                                                TapZoneMode.SWIPE_ONLY -> showHud = !showHud
                                                TapZoneMode.TAP_ANYWHERE_NEXT -> {
                                                    if (offset.x < w * 0.16f && pagerState.currentPage > 0) {
                                                        curlPivotYFraction = (offset.y / size.height.toFloat()).coerceIn(0.15f, 0.85f)
                                                        scope.launch {
                                                            animateReaderPageTurn(pagerState, pagerState.currentPage - 1, readerSettings.pageFlipAnimation, readerSettings.pageFlipStyle)
                                                        }
                                                    } else if (offset.x > w * 0.35f && pagerState.currentPage < spreadCount - 1) {
                                                        curlPivotYFraction = (offset.y / size.height.toFloat()).coerceIn(0.15f, 0.85f)
                                                        scope.launch {
                                                            animateReaderPageTurn(pagerState, pagerState.currentPage + 1, readerSettings.pageFlipAnimation, readerSettings.pageFlipStyle)
                                                        }
                                                    } else {
                                                        showHud = !showHud
                                                    }
                                                }
                                                TapZoneMode.LEFT_RIGHT -> {
                                                    when {
                                                        offset.x < w * 0.22f && pagerState.currentPage > 0 -> {
                                                            curlPivotYFraction = (offset.y / size.height.toFloat()).coerceIn(0.15f, 0.85f)
                                                            scope.launch {
                                                                animateReaderPageTurn(pagerState, pagerState.currentPage - 1, readerSettings.pageFlipAnimation, readerSettings.pageFlipStyle)
                                                            }
                                                        }
                                                        offset.x > w * 0.78f && pagerState.currentPage < spreadCount - 1 -> {
                                                            curlPivotYFraction = (offset.y / size.height.toFloat()).coerceIn(0.15f, 0.85f)
                                                            scope.launch {
                                                                animateReaderPageTurn(pagerState, pagerState.currentPage + 1, readerSettings.pageFlipAnimation, readerSettings.pageFlipStyle)
                                                            }
                                                        }
                                                        else -> showHud = !showHud
                                                    }
                                                }
                                            }
                                        }
                                    )
                                }
                                .pointerInput(spreadIdx, isDualActive) {
                                    if (isMarkupDrawingActive) return@pointerInput
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        do {
                                            val event = awaitPointerEvent()
                                            val activePointers = event.changes.count { it.pressed }
                                            if (activePointers >= 2) {
                                                val zoom = event.calculateZoom()
                                                if (zoom != 1f) {
                                                    event.changes.forEach { it.consume() }
                                                    textScale = (textScale * zoom).coerceIn(1f, 3.5f)
                                                }
                                            }
                                        } while (event.changes.any { it.pressed })
                                    }
                                }
                                .immersiveTopPadding()
                                .navigationBarsPadding()
                                .padding(
                                    horizontal = readerSettings.marginSize.horizontalDp.dp,
                                    vertical = 20.dp
                                ),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            if (!isDualActive || spreadIdx == 0) {
                                val pageIdx = if (!isDualActive) spreadIdx else 0
                                val page = textPages.getOrNull(pageIdx)
                                val pageHighlights = allPageAnnotations[pageIdx]?.highlights.orEmpty()
                                val pageSearchQuery = if (activeSearchHighlight?.first == pageIdx) activeSearchHighlight?.second.orEmpty() else ""
                                val pageScrollState = rememberScrollState()
                                LaunchedEffect(pageScrollState.value, pageIdx) {
                                    textScrollOffsets[pageIdx] = pageScrollState.value
                                }
                                Column(
                                    modifier = Modifier
                                        .widthIn(max = 680.dp)
                                        .fillMaxSize()
                                        .verticalScroll(pageScrollState)
                                ) {
                                    if (page != null) {
                                        if (readerSettings.showPageChrome) {
                                            Text(
                                                text = if (isDualActive) {
                                                    if (isAr) "الغلاف • ${page.chapterTitle}" else "COVER • ${page.chapterTitle.uppercase()}"
                                                } else page.chapterTitle.uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = paperMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(14.dp))
                                        }
                                        val formatted = formatParagraphGap(page.content, readerSettings.paragraphSpacingDp)
                                        val pageResult = remember(formatted, readerSettings.bionicReading, pageHighlights, linkAccentColor, pageSearchQuery) {
                                            buildPageAnnotatedText(
                                                formatted,
                                                readerSettings.bionicReading,
                                                pageHighlights,
                                                linkAccentColor,
                                                handleBookLink,
                                                searchHighlightQuery = pageSearchQuery
                                            )
                                        }
                                        SelectableLinkedPageText(
                                            pageResult = pageResult,
                                            fontFamily = chosenFontFamily,
                                            fontSizeSp = effectiveFontSizeSp,
                                            letterSpacingEm = readerSettings.letterSpacingEm,
                                            lineHeightSp = effectiveLineHeightSp,
                                            textAlign = if (readerSettings.justifyText) TextAlign.Justify else TextAlign.Start,
                                            textColor = paperText,
                                            isSelectionEnabled = !isMarkupDrawingActive,
                                            onLinkClick = handleBookLink,
                                            onPlainTap = { showHud = !showHud },
                                            onDoubleTap = { textScale = if (textScale > 1.08f) 1f else 1.6f },
                                            scrollState = pageScrollState
                                        )
                                    }
                                }
                            } else {
                                val leftPageIdx = 1 + (spreadIdx - 1) * 2
                                val rightPageIdx = leftPageIdx + 1
                                val leftPage = textPages.getOrNull(leftPageIdx)
                                val rightPage = textPages.getOrNull(rightPageIdx)
                                val leftHighlights = allPageAnnotations[leftPageIdx]?.highlights.orEmpty()
                                val rightHighlights = allPageAnnotations[rightPageIdx]?.highlights.orEmpty()
                                val leftSearchQuery = if (activeSearchHighlight?.first == leftPageIdx) activeSearchHighlight?.second.orEmpty() else ""
                                val rightSearchQuery = if (activeSearchHighlight?.first == rightPageIdx) activeSearchHighlight?.second.orEmpty() else ""
                                val leftScrollState = rememberScrollState()
                                val rightScrollState = rememberScrollState()

                                Row(
                                    modifier = Modifier
                                        .widthIn(max = 1160.dp)
                                        .fillMaxSize(),
                                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .verticalScroll(leftScrollState)
                                    ) {
                                        if (leftPage != null) {
                                            if (readerSettings.showPageChrome) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = leftPage.chapterTitle.uppercase(),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = paperMuted,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Text(
                                                        text = "${leftPageIdx + 1}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = paperMuted
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(10.dp))
                                            }
                                            val leftFormatted = formatParagraphGap(leftPage.content, readerSettings.paragraphSpacingDp)
                                            val leftResult = remember(leftFormatted, readerSettings.bionicReading, leftHighlights, linkAccentColor, leftSearchQuery) {
                                                buildPageAnnotatedText(
                                                    leftFormatted,
                                                    readerSettings.bionicReading,
                                                    leftHighlights,
                                                    linkAccentColor,
                                                    handleBookLink,
                                                    searchHighlightQuery = leftSearchQuery
                                                )
                                            }
                                            SelectableLinkedPageText(
                                                pageResult = leftResult,
                                                fontFamily = chosenFontFamily,
                                                fontSizeSp = effectiveFontSizeSp,
                                                letterSpacingEm = readerSettings.letterSpacingEm,
                                                lineHeightSp = effectiveLineHeightSp,
                                                textAlign = if (readerSettings.justifyText) TextAlign.Justify else TextAlign.Start,
                                                textColor = paperText,
                                                isSelectionEnabled = !isMarkupDrawingActive,
                                                onLinkClick = handleBookLink,
                                                onPlainTap = { showHud = !showHud },
                                                onDoubleTap = { textScale = if (textScale > 1.08f) 1f else 1.6f },
                                                scrollState = leftScrollState
                                            )
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .fillMaxHeight()
                                            .background(paperMuted.copy(alpha = 0.28f))
                                    )

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .verticalScroll(rightScrollState)
                                    ) {
                                        if (rightPage != null) {
                                            if (readerSettings.showPageChrome) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = rightPage.chapterTitle.uppercase(),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = paperMuted,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Text(
                                                        text = "${rightPageIdx + 1}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = paperMuted
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(10.dp))
                                            }
                                            val rightFormatted = formatParagraphGap(rightPage.content, readerSettings.paragraphSpacingDp)
                                            val rightResult = remember(rightFormatted, readerSettings.bionicReading, rightHighlights, linkAccentColor, rightSearchQuery) {
                                                buildPageAnnotatedText(
                                                    rightFormatted,
                                                    readerSettings.bionicReading,
                                                    rightHighlights,
                                                    linkAccentColor,
                                                    handleBookLink,
                                                    searchHighlightQuery = rightSearchQuery
                                                )
                                            }
                                            SelectableLinkedPageText(
                                                pageResult = rightResult,
                                                fontFamily = chosenFontFamily,
                                                fontSizeSp = effectiveFontSizeSp,
                                                letterSpacingEm = readerSettings.letterSpacingEm,
                                                lineHeightSp = effectiveLineHeightSp,
                                                textAlign = if (readerSettings.justifyText) TextAlign.Justify else TextAlign.Start,
                                                textColor = paperText,
                                                isSelectionEnabled = !isMarkupDrawingActive,
                                                onLinkClick = handleBookLink,
                                                onPlainTap = { showHud = !showHud },
                                                onDoubleTap = { textScale = if (textScale > 1.08f) 1f else 1.6f },
                                                scrollState = rightScrollState
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Compact frosted-glass vector zoom reset pill
                        if (textScale > 1.05f) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .navigationBarsPadding()
                                    .padding(end = 16.dp, bottom = 36.dp)
                                    .glassSurface(
                                        shape = CircleShape,
                                        elevation = 10.dp,
                                        topAlpha = 0.80f,
                                        bottomAlpha = 0.64f
                                    )
                                    .clickable { textScale = 1f }
                                    .testTag("vector_zoom_reset_chip")
                            ) {
                                Text(
                                    text = if (isAr) "${String.format("%.1f", textScale)}× تكبير • إعادة ضبط"
                                    else "${String.format("%.1f", textScale)}× Vector • Reset",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }

                        PaperFoldCreaseOverlay(
                            pagerState = pagerState,
                            pageIndex = spreadIdx,
                            enabled = readerSettings.pageFlipAnimation,
                            style = readerSettings.pageFlipStyle
                        )
                    }
                }
                }
            }
        }

        // Page freehand markup, highlighter & sticky notes overlays (pinned to LTR page coordinates)
        if (!isLoading && errorMsg == null) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                PageMarkupOverlay(
                    strokes = currentPageAnnotations.strokes,
                    activeTool = if (showMarkupDock) activeMarkupTool else MarkupTool.READ,
                    penColorArgb = penColorArgb,
                    penWidthDp = penWidthDp,
                    penStraightMode = penStraightMode,
                    penOpacity = penOpacity,
                    highlighterColorArgb = highlighterColorArgb,
                    highlighterWidthDp = highlighterWidthDp,
                    highlighterStraightMode = highlighterStraightMode,
                    highlighterOpacity = highlighterOpacity,
                    onAddStroke = { stroke ->
                        updatePageAnnotations(currentPage) { it.copy(strokes = it.strokes + stroke) }
                    },
                    onEraseStroke = { strokeId ->
                        updatePageAnnotations(currentPage) { it.copy(strokes = it.strokes.filterNot { s -> s.id == strokeId }) }
                    },
                    pageTransform = if (isVisualDocument) activeVisualPageTransform else null,
                    pageZoomScale = if (isVisualDocument) activeVisualPageZoom else 1f
                )
                StickyNotesOverlayLayer(
                    notes = currentPageAnnotations.stickyNotes,
                    onUpdateNote = { updated ->
                        updatePageAnnotations(currentPage) { pageAnn ->
                            pageAnn.copy(
                                stickyNotes = pageAnn.stickyNotes.map { if (it.id == updated.id) updated else it }
                            )
                        }
                    },
                    onDeleteNote = { noteId ->
                        updatePageAnnotations(currentPage) { pageAnn ->
                            pageAnn.copy(stickyNotes = pageAnn.stickyNotes.filterNot { it.id == noteId })
                        }
                    },
                    pageTransform = if (isVisualDocument) activeVisualPageTransform else null
                )
            }
        }

        // Draggable Reading Ruler Guide
        if (readerSettings.readingRuler && !isLoading && errorMsg == null) {
            ReadingRulerOverlay(
                fraction = readerSettings.rulerPositionFraction,
                isDark = readerSettings.rulerIsDark,
                onFractionChange = { nextFrac ->
                    onUpdateReaderSettings(readerSettings.copy(rulerPositionFraction = nextFrac))
                }
            )
        }

        // Warm eye filter overlay
        if (readerSettings.warmNightTint > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFFF9E3D).copy(alpha = readerSettings.warmNightTint * 0.28f))
            )
        }

        // Subtle footer when HUD hidden
        if (!showHud && readerSettings.showPageChrome && !isLoading && errorMsg == null) {
            val pagesLeft = (totalPages - 1 - currentPage).coerceAtLeast(0)
            val footerText = if (isDualActive) {
                if (currentPage == 0) {
                    if (isAr) "الغلاف • 1 / $totalPages • ${strings.pagesLeftLabel(pagesLeft)}"
                    else "Cover • 1 / $totalPages • $pagesLeft left"
                } else {
                    val spread = pageToSpread(currentPage, true, totalPages)
                    val leftP = 1 + (spread - 1) * 2 + 1
                    val rightP = (leftP + 1).coerceAtMost(totalPages)
                    if (rightP > leftP) {
                        if (isAr) "$leftP–$rightP / $totalPages • ${strings.pagesLeftLabel(pagesLeft)}"
                        else "$leftP–$rightP / $totalPages • $pagesLeft left"
                    } else {
                        if (isAr) "$leftP / $totalPages • ${strings.pagesLeftLabel(pagesLeft)}"
                        else "$leftP / $totalPages • $pagesLeft left"
                    }
                }
            } else {
                if (isAr) "${currentPage + 1} / $totalPages • ${strings.pagesLeftLabel(pagesLeft)}"
                else "${currentPage + 1} / $totalPages • $pagesLeft left"
            }
            Text(
                text = footerText,
                style = MaterialTheme.typography.labelSmall,
                color = paperMuted.copy(alpha = 0.72f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 10.dp)
            )
        }
        } // end recorded reader backdrop layer

        val currentPageText = remember(textPages, currentPage) {
            textPages.getOrNull(currentPage)?.content.orEmpty()
        }
        val currentPageWordCount = remember(currentPageText) {
            if (currentPageText.isBlank()) 0
            else currentPageText.trim().split(Regex("\\s+")).count { it.isNotBlank() }
        }

        // Active TTS Status Floating Pill
        if (isTtsSpeaking && !isLoading && errorMsg == null) {
            BlurryGlassPanel(
                backdropLayer = readerBackdropLayer,
                backdropOriginInRoot = readerBackdropOrigin,
                shape = CircleShape,
                blurRadius = 20.dp,
                elevation = 10.dp,
                topAlpha = 0.66f,
                bottomAlpha = 0.52f,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .immersiveTopPadding()
                    .padding(top = if (showHud) 122.dp else 12.dp, end = 14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clickable { ttsController.stop() }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Pause,
                        contentDescription = strings.readerStopListeningCd,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = strings.readerSpeakingLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Top Reading Toolbar
        val hudIconTint = MaterialTheme.colorScheme.onSurface
        val activeTint = MaterialTheme.colorScheme.primary

        AnimatedVisibility(
            visible = showHud,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            BlurryGlassPanel(
                backdropLayer = readerBackdropLayer,
                backdropOriginInRoot = readerBackdropOrigin,
                shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                blurRadius = 24.dp,
                elevation = 14.dp,
                topAlpha = 0.64f,
                bottomAlpha = 0.50f,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .immersiveTopPadding()
                        .padding(bottom = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onClose, modifier = Modifier.testTag("reader_back_button")) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = strings.readerBackCd,
                                tint = hudIconTint
                            )
                        }
                        Column(modifier = Modifier.weight(1f).padding(start = 4.dp, end = 12.dp)) {
                            Text(
                                text = book.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val noteSuffix = if (currentPageNotesCount > 0) {
                                if (isAr) {
                                    when {
                                        currentPageNotesCount == 1 -> " • ملاحظة واحدة"
                                        currentPageNotesCount == 2 -> " • ملاحظتان"
                                        currentPageNotesCount % 100 in 3..10 -> " • $currentPageNotesCount ملاحظات"
                                        else -> " • $currentPageNotesCount ملاحظة"
                                    }
                                } else " • $currentPageNotesCount note${if (currentPageNotesCount == 1) "" else "s"}"
                            } else ""
                            val modeBadge = document?.detectedContentType?.badge ?: book.format.label
                            val pageDisplay = if (isDualActive) {
                                if (currentPage == 0) {
                                    if (isAr) "الغلاف • 1/$totalPages" else "Cover • 1/$totalPages"
                                } else {
                                    val spread = pageToSpread(currentPage, true, totalPages)
                                    val leftP = 1 + (spread - 1) * 2 + 1
                                    val rightP = (leftP + 1).coerceAtMost(totalPages)
                                    if (rightP > leftP) {
                                        if (isAr) "ص $leftP–$rightP/$totalPages" else "pp. $leftP–$rightP/$totalPages"
                                    } else {
                                        if (isAr) "ص $leftP/$totalPages" else "p. $leftP/$totalPages"
                                    }
                                }
                            } else {
                                "${currentPage + 1}/$totalPages"
                            }
                            val wordsSuffix = if (!isVisualDocument && currentPageWordCount > 0) {
                                if (isAr) {
                                    when {
                                        currentPageWordCount == 1 -> " • كلمة واحدة"
                                        currentPageWordCount == 2 -> " • كلمتان"
                                        currentPageWordCount % 100 in 3..10 -> " • $currentPageWordCount كلمات"
                                        else -> " • $currentPageWordCount كلمة"
                                    }
                                } else " • ${currentPageWordCount}w"
                            } else ""
                            val langSuffix = if (detectedPageLanguage.confidence >= 0.45f &&
                                detectedPageLanguage.language != SupportedLanguage.ENGLISH
                            ) {
                                " • ${strings.supportedLanguageLabel(detectedPageLanguage.language)}"
                            } else ""
                            Text(
                                text = "${book.format.label} ($modeBadge)$langSuffix • $pageDisplay$wordsSuffix$noteSuffix",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(0.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onToggleBookmark(book.id, currentPage, isCurrentPageBookmarked) },
                            modifier = Modifier.testTag("reader_bookmark_button")
                        ) {
                            Icon(
                                imageVector = if (isCurrentPageBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = if (isCurrentPageBookmarked) strings.readerRemoveBookmarkCd else strings.readerBookmarkCd,
                                tint = if (isCurrentPageBookmarked) activeTint else hudIconTint
                            )
                        }
                        IconButton(
                            onClick = {
                                initialDictionaryQuery = ""
                                showWordLookupDialog = true
                            },
                            modifier = Modifier.testTag("reader_dictionary_button")
                        ) {
                            Icon(
                                Icons.Rounded.MenuBook,
                                contentDescription = strings.readerDictionaryCd,
                                tint = hudIconTint
                            )
                        }
                        if (!isVisualDocument || document?.isPdfDocument == true) {
                            IconButton(onClick = { showSearchSheet = true }, modifier = Modifier.testTag("reader_search_button")) {
                                Icon(
                                    Icons.Rounded.Search,
                                    contentDescription = strings.readerSearchCd,
                                    tint = hudIconTint
                                )
                            }
                        }
                        IconButton(onClick = { showContentsSheet = true }, modifier = Modifier.testTag("reader_contents_button")) {
                            Icon(
                                Icons.AutoMirrored.Rounded.FormatListBulleted,
                                contentDescription = strings.readerNotesCd,
                                tint = hudIconTint
                            )
                        }
                        IconButton(
                            onClick = {
                                val nextIdx = currentPageAnnotations.stickyNotes.size
                                val newNote = StickyNote(
                                    xFrac = (0.08f + (nextIdx % 4) * 0.05f).coerceAtMost(0.45f),
                                    yFrac = (0.20f + (nextIdx % 4) * 0.06f).coerceAtMost(0.55f),
                                    widthDp = 256f,
                                    heightDp = 230f
                                )
                                updatePageAnnotations(currentPage) {
                                    it.copy(stickyNotes = it.stickyNotes + newNote)
                                }
                            },
                            modifier = Modifier.testTag("reader_add_sticky_note_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.StickyNote2,
                                contentDescription = strings.toolsAddStickyNote,
                                tint = if (currentPageAnnotations.stickyNotes.isNotEmpty()) activeTint else hudIconTint
                            )
                        }
                        IconButton(
                            onClick = {
                                showMarkupDock = !showMarkupDock
                                if (showMarkupDock && activeMarkupTool == MarkupTool.READ) {
                                    activeMarkupTool = MarkupTool.PEN
                                }
                            },
                            modifier = Modifier.testTag("reader_markup_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Draw,
                                contentDescription = strings.readerMarkupCd,
                                tint = if (showMarkupDock || currentPageAnnotations.strokes.isNotEmpty()) activeTint else hudIconTint
                            )
                        }
                        val capturePageForOverlay: suspend () -> SnippetLaunchData? = {
                            val capturedRaw = runCatching {
                                readerBackdropLayer.toImageBitmap().asAndroidBitmap()
                            }.getOrNull()
                            val captured = capturedRaw?.let { bmp ->
                                if (bmp.config == Bitmap.Config.HARDWARE) {
                                    bmp.copy(Bitmap.Config.ARGB_8888, false) ?: bmp
                                } else {
                                    bmp
                                }
                            }
                            if (captured == null) {
                                Toast.makeText(
                                    context,
                                    strings.snippetSaveFailedMessage,
                                    Toast.LENGTH_SHORT
                                ).show()
                                null
                            } else {
                                val doc = document
                                val isSingleSpread = !isDualActive || currentPage == 0
                                val canBypassOverlayCapture = isSingleSpread &&
                                    currentPageAnnotations.stickyNotes.isEmpty() &&
                                    !readerSettings.readingRuler &&
                                    activeSearchHighlight == null

                                var launchData: SnippetLaunchData? = null
                                if (doc != null && isVisualDocument && canBypassOverlayCapture && readerSettings.visualRotationDeg == 0) {
                                    val colorMatrixArr = buildVisualColorMatrixArray(
                                        readerSettings.eInkGrayscale,
                                        readerSettings.invertVisualColors
                                    )
                                    if (doc.isPdfDocument) {
                                        val hiPdfRaw = withContext(Dispatchers.IO) {
                                            doc.renderVisualPage(currentPage, 2500)
                                        }
                                        if (hiPdfRaw != null) {
                                            val styledBase = applyVisualPageStylingToBitmap(
                                                scaleBitmapWithinMaxDim(hiPdfRaw, 3400),
                                                colorMatrixArr,
                                                isPdfDarkBg,
                                                readerSettings.warmNightTint
                                            )
                                            val initCrop = activeVisualPageTransform
                                                ?.takeIf { activeVisualPageZoom > 1.05f && readerBackdropSize.width > 0 && readerBackdropSize.height > 0 }
                                                ?.let { t ->
                                                    val l = ((0f - t.pageLeft) / t.renderedWidth).coerceIn(0f, 0.94f)
                                                    val top = ((0f - t.pageTop) / t.renderedHeight).coerceIn(0f, 0.94f)
                                                    val r = ((readerBackdropSize.width - t.pageLeft) / t.renderedWidth).coerceIn(l + 0.04f, 1f)
                                                    val b = ((readerBackdropSize.height - t.pageTop) / t.renderedHeight).coerceIn(top + 0.04f, 1f)
                                                    NormalizedCropRect(l, top, r, b)
                                                }
                                            launchData = SnippetLaunchData(
                                                bitmap = styledBase,
                                                highResSource = SnippetHighResSource.PdfPage(
                                                    document = doc,
                                                    pageIndex = currentPage,
                                                    colorMatrix = colorMatrixArr,
                                                    isNightMode = isPdfDarkBg,
                                                    warmNightTint = readerSettings.warmNightTint,
                                                    pageStrokes = currentPageAnnotations.strokes
                                                ),
                                                initialCropRect = initCrop
                                            )
                                        }
                                    } else if (activeVisualPageZoom <= 1.05f) {
                                        val fullImgRaw = withContext(Dispatchers.IO) {
                                            doc.renderVisualPage(currentPage, 4096)
                                        }
                                        if (fullImgRaw != null) {
                                            val displayBase = applyVisualPageStylingToBitmap(
                                                scaleBitmapWithinMaxDim(fullImgRaw, 3400),
                                                colorMatrixArr,
                                                isPdfDarkBg,
                                                readerSettings.warmNightTint
                                            )
                                            launchData = SnippetLaunchData(
                                                bitmap = displayBase,
                                                highResSource = SnippetHighResSource.ImagePage(
                                                    fullResBitmap = fullImgRaw,
                                                    colorMatrix = colorMatrixArr,
                                                    isNightMode = isPdfDarkBg,
                                                    warmNightTint = readerSettings.warmNightTint,
                                                    pageStrokes = currentPageAnnotations.strokes
                                                )
                                            )
                                        }
                                    }
                                } else if (!isVisualDocument && canBypassOverlayCapture && readerBackdropSize.width > 0 && readerBackdropSize.height > 0) {
                                    val page = textPages.getOrNull(currentPage)
                                    if (page != null) {
                                        val linkAccent = getBookLinkColor(readerSettings.paperTheme)
                                        val formatted = formatParagraphGap(page.content, readerSettings.paragraphSpacingDp)
                                        val pageResult = buildPageAnnotatedText(
                                            raw = formatted,
                                            useBionic = readerSettings.bionicReading,
                                            highlights = currentPageAnnotations.highlights,
                                            linkColor = linkAccent,
                                            onLinkClick = {}
                                        )
                                        val effFontSize = (readerSettings.fontSizeSp * activeTextZoomScale).coerceIn(10f, 72f)
                                        val effLineHeight = effFontSize * readerSettings.lineHeightMultiplier
                                        val topPadPx = with(density) { (topInsetDp + 20.dp).toPx() }
                                        val bottomPadPx = navBottomPx + with(density) { 20.dp.toPx() }
                                        val marginHorizPx = with(density) { readerSettings.marginSize.horizontalDp.dp.toPx() }
                                        val maxColPx = with(density) { 680.dp.toPx() }
                                        val chromeStr = if (readerSettings.showPageChrome) {
                                            if (isDualActive) {
                                                if (isAr) "الغلاف • ${page.chapterTitle}" else "COVER • ${page.chapterTitle.uppercase()}"
                                            } else page.chapterTitle.uppercase()
                                        } else null
                                        val textSource = SnippetHighResSource.ReflowableTextPage(
                                            chapterLabel = chromeStr,
                                            bodyAnnotatedText = pageResult.annotatedString,
                                            bodyStyle = bodyTypography.copy(
                                                textDirection = TextDirection.Content,
                                                fontFamily = chosenFontFamily,
                                                fontSize = effFontSize.sp,
                                                letterSpacing = readerSettings.letterSpacingEm.em,
                                                lineHeight = effLineHeight.sp,
                                                textAlign = if (readerSettings.justifyText) TextAlign.Justify else TextAlign.Start,
                                                color = paperText
                                            ),
                                            chromeStyle = labelSmallTypography.copy(color = paperMuted),
                                            chromeGapPx = with(density) { 14.dp.toPx() },
                                            paperBgArgb = paperBg.toArgb(),
                                            warmNightTint = readerSettings.warmNightTint,
                                            viewportWidthPx = readerBackdropSize.width,
                                            viewportHeightPx = readerBackdropSize.height,
                                            topPadPx = topPadPx,
                                            bottomPadPx = bottomPadPx,
                                            marginHorizontalPx = marginHorizPx,
                                            maxColumnWidthPx = maxColPx,
                                            scrollOffsetPx = (textScrollOffsets[currentPage] ?: 0).toFloat(),
                                            screenDensity = density.density,
                                            fontScale = density.fontScale,
                                            fontFamilyResolver = fontFamilyResolver,
                                            pageStrokes = currentPageAnnotations.strokes
                                        )
                                        val ssBmp = withContext(Dispatchers.IO) {
                                            runCatching {
                                                val maxDim = 3400f
                                                val ss = minOf(2.2f, maxDim / maxOf(readerBackdropSize.width, readerBackdropSize.height).coerceAtLeast(1))
                                                val outW = (readerBackdropSize.width * ss).roundToInt().coerceIn(320, 3400)
                                                val outH = (readerBackdropSize.height * ss).roundToInt().coerceIn(320, 3400)
                                                renderReflowableTextRegionBitmap(
                                                    source = textSource,
                                                    normRect = NormalizedCropRect(0f, 0f, 1f, 1f),
                                                    outWidthPx = outW,
                                                    outHeightPx = outH
                                                )
                                            }.getOrNull()
                                        }
                                        if (ssBmp != null) {
                                            launchData = SnippetLaunchData(
                                                bitmap = ssBmp,
                                                highResSource = textSource
                                            )
                                        }
                                    }
                                }
                                launchData ?: SnippetLaunchData(bitmap = captured)
                            }
                        }

                        IconButton(
                            onClick = {
                                scope.launch {
                                    capturePageForOverlay()?.let { lensSession = it }
                                }
                            },
                            enabled = !isLoading && errorMsg == null,
                            modifier = Modifier.testTag("reader_lens_button")
                        ) {
                            EyeSparkleIcon(
                                tint = hudIconTint,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                scope.launch {
                                    capturePageForOverlay()?.let { snippetSession = it }
                                }
                            },
                            enabled = !isLoading && errorMsg == null,
                            modifier = Modifier.testTag("reader_snippet_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Crop,
                                contentDescription = strings.readerSnippetCd,
                                tint = hudIconTint
                            )
                        }
                        if (!isVisualDocument) {
                            IconButton(
                                onClick = { showHighlightDialog = true },
                                modifier = Modifier.testTag("reader_highlight_text_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BorderColor,
                                    contentDescription = strings.toolsHighlightSelection,
                                    tint = if (currentPageAnnotations.highlights.isNotEmpty()) activeTint else hudIconTint
                                )
                            }
                        }
                        IconButton(onClick = { showAddNoteDialog = true }, modifier = Modifier.testTag("reader_add_note_button")) {
                            Icon(
                                Icons.Rounded.EditNote,
                                contentDescription = if (isAr) "إضافة ملاحظة على الهامش" else "Add margin note",
                                tint = if (currentPageNotesCount > 0) activeTint else hudIconTint
                            )
                        }
                        IconButton(onClick = { showToolsSheet = true }, modifier = Modifier.testTag("reader_tools_button")) {
                            Icon(
                                imageVector = Icons.Rounded.Build,
                                contentDescription = strings.readerToolsCd,
                                tint = if (readerSettings.bionicReading || readerSettings.readingRuler || isTtsSpeaking) activeTint else hudIconTint
                            )
                        }
                        IconButton(onClick = { showOptionsSheet = true }, modifier = Modifier.testTag("reader_options_button")) {
                            Icon(
                                Icons.Rounded.Tune,
                                contentDescription = strings.readerSettingsCd,
                                tint = hudIconTint
                            )
                        }
                        IconButton(
                            onClick = {
                                onUpdateReaderSettings(readerSettings.copy(isDualPageMode = !readerSettings.isDualPageMode))
                            },
                            modifier = Modifier.testTag("reader_dual_page_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ChromeReaderMode,
                                contentDescription = if (readerSettings.isDualPageMode) strings.readerSinglePageCd else strings.readerDualPageCd,
                                tint = if (readerSettings.isDualPageMode) activeTint else hudIconTint
                            )
                        }
                        IconButton(onClick = { showSoundSheet = true }, modifier = Modifier.testTag("reader_sound_button")) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = strings.toolsAmbientSound,
                                tint = if (ambientState.isActivelyPlaying) activeTint else hudIconTint
                            )
                        }
                    }
                }
            }
        }

        // Bottom Reading Progress & Navigation Bar
        AnimatedVisibility(
            visible = showHud && !isLoading && errorMsg == null,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            BlurryGlassPanel(
                backdropLayer = readerBackdropLayer,
                backdropOriginInRoot = readerBackdropOrigin,
                shape = RoundedCornerShape(24.dp),
                blurRadius = 24.dp,
                elevation = 14.dp,
                topAlpha = 0.64f,
                bottomAlpha = 0.50f,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = 12.dp)
                    .navigationBarsPadding()
                    .padding(bottom = 10.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    val pagesLeft = (totalPages - 1 - currentPage).coerceAtLeast(0)
                    val spreadCount = totalSpreadCount(totalPages, isDualActive)
                    val currentSpread = pageToSpread(currentPage, isDualActive, totalPages)
                    val dualPageLabel = if (isDualActive) {
                        if (currentSpread == 0) {
                            if (isAr) "الغلاف • ${strings.readerPageOfTotal(1, totalPages)}"
                            else "Cover • Page 1 of $totalPages"
                        } else {
                            val leftP = 1 + (currentSpread - 1) * 2 + 1
                            val rightP = (leftP + 1).coerceAtMost(totalPages)
                            if (rightP > leftP) strings.readerSpreadOfTotal(leftP, rightP, totalPages)
                            else strings.readerPageOfTotal(leftP, totalPages)
                        }
                    } else {
                        strings.readerPageOfTotal(currentPage + 1, totalPages)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                val targetSpread = (currentSpread - 1).coerceAtLeast(0)
                                val prevPage = spreadToPrimaryPage(targetSpread, isDualActive, totalPages)
                                if (prevPage != currentPage) {
                                    currentPage = prevPage
                                    onUpdateProgress(book.id, currentPage, totalPages)
                                    triggerHapticTurn()
                                }
                            },
                            enabled = currentSpread > 0
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = strings.actionPrevious,
                                tint = if (currentSpread > 0) hudIconTint else hudIconTint.copy(alpha = 0.38f)
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showGoToPageDialog = true }
                                .padding(horizontal = 4.dp)
                        ) {
                            Text(
                                text = dualPageLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val estMin = (pagesLeft * 1.4f).roundToInt()
                            val sessionMin = sessionSeconds / 60
                            Text(
                                text = buildString {
                                    append(strings.pagesLeftLabel(pagesLeft))
                                    if (estMin > 0) append(if (isAr) " (نحو $estMin د)" else " (~${estMin}m)")
                                    if (sessionMin > 0) append(if (isAr) " • قرأت $sessionMin د" else " • ${sessionMin}m read")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(
                            onClick = {
                                val targetSpread = (currentSpread + 1).coerceAtMost(spreadCount - 1)
                                val nextPage = spreadToPrimaryPage(targetSpread, isDualActive, totalPages)
                                if (nextPage != currentPage) {
                                    currentPage = nextPage
                                    onUpdateProgress(book.id, currentPage, totalPages)
                                    triggerHapticTurn()
                                }
                            },
                            enabled = currentSpread < spreadCount - 1
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = strings.actionNext,
                                tint = if (currentSpread < spreadCount - 1) hudIconTint else hudIconTint.copy(alpha = 0.38f)
                            )
                        }
                    }

                    if (totalPages > 1) {
                        Slider(
                            value = currentPage.toFloat(),
                            onValueChange = { next ->
                                currentPage = next.roundToInt().coerceIn(0, totalPages - 1)
                            },
                            onValueChangeFinished = {
                                onUpdateProgress(book.id, currentPage, totalPages)
                            },
                            valueRange = 0f..(totalPages - 1).toFloat()
                        )
                    }
                }
            }
        }

        // Floating Markup Pen / Highlighter / Eraser Dock
        if (!isLoading && errorMsg == null) {
            MarkupToolbarDock(
                visible = showMarkupDock,
                activeTool = activeMarkupTool,
                penColorArgb = penColorArgb,
                penWidthDp = penWidthDp,
                penStraightMode = penStraightMode,
                penOpacity = penOpacity,
                highlighterColorArgb = highlighterColorArgb,
                highlighterWidthDp = highlighterWidthDp,
                highlighterStraightMode = highlighterStraightMode,
                highlighterOpacity = highlighterOpacity,
                canUndo = currentPageAnnotations.strokes.isNotEmpty(),
                hasStrokes = currentPageAnnotations.strokes.isNotEmpty(),
                onSelectTool = { activeMarkupTool = it },
                onPenColorChange = { penColorArgb = it },
                onPenWidthChange = { penWidthDp = it },
                onPenStraightModeChange = { penStraightMode = it },
                onPenOpacityChange = { penOpacity = it },
                onHighlighterColorChange = { highlighterColorArgb = it },
                onHighlighterWidthChange = { highlighterWidthDp = it },
                onHighlighterStraightModeChange = { highlighterStraightMode = it },
                onHighlighterOpacityChange = { highlighterOpacity = it },
                onAddStickyNote = {
                    val nextIdx = currentPageAnnotations.stickyNotes.size
                    val newNote = StickyNote(
                        xFrac = (0.08f + (nextIdx % 4) * 0.05f).coerceAtMost(0.45f),
                        yFrac = (0.20f + (nextIdx % 4) * 0.06f).coerceAtMost(0.55f),
                        widthDp = 256f,
                        heightDp = 230f
                    )
                    updatePageAnnotations(currentPage) {
                        it.copy(stickyNotes = it.stickyNotes + newNote)
                    }
                },
                onUndo = {
                    updatePageAnnotations(currentPage) {
                        it.copy(strokes = it.strokes.dropLast(1))
                    }
                },
                onClearAll = {
                    updatePageAnnotations(currentPage) {
                        it.copy(strokes = emptyList())
                    }
                },
                onDone = {
                    activeMarkupTool = MarkupTool.READ
                    showMarkupDock = false
                },
                backdropLayer = readerBackdropLayer,
                backdropOriginInRoot = readerBackdropOrigin,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (showHud) 142.dp else 20.dp)
            )
        }
        }

        if (showWordLookupDialog) {
            ReaderDictionarySheet(
                pageText = activePageText,
                bookTitle = book.title,
                vocabVault = vocabVault,
                initialQuery = initialDictionaryQuery,
                detectedPageLanguage = detectedPageLanguage,
                onSaveWord = { word, note ->
                    onAddVocabWord(word, book.title, note)
                },
                onDismiss = {
                    showWordLookupDialog = false
                    initialDictionaryQuery = ""
                }
            )
        }
    }

    val activeSnippetSession = snippetSession
    if (activeSnippetSession != null) {
        ReaderSnippetStudio(
            sourceBitmap = activeSnippetSession.bitmap,
            highResSource = activeSnippetSession.highResSource,
            initialCropRect = activeSnippetSession.initialCropRect,
            bookTitle = book.title,
            bookAuthor = book.author,
            coverImagePath = book.coverImagePath,
            spineColorArgb = book.spineColorArgb,
            pageNumber = currentPage + 1,
            onDismiss = { snippetSession = null }
        )
    }

    val activeLensSession = lensSession
    if (activeLensSession != null) {
        ReaderLensOverlay(
            sourceBitmap = activeLensSession.bitmap,
            highResSource = activeLensSession.highResSource,
            initialCropRect = activeLensSession.initialCropRect,
            bookTitle = book.title,
            pageNumber = currentPage + 1,
            onDismiss = { lensSession = null }
        )
    }

    if (showOptionsSheet) {
        ReaderOptionsSheet(
            isVisualDocument = isVisualDocument,
            readerSettings = readerSettings,
            onUpdateSettings = onUpdateReaderSettings,
            onDismiss = { showOptionsSheet = false }
        )
    }

    val activePageWordCount = remember(textPages, currentPage) {
        val t = textPages.getOrNull(currentPage)?.content.orEmpty()
        if (t.isBlank()) 0 else t.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }

    if (showToolsSheet) {
        ReaderToolsDockSheet(
            isVisualDocument = isVisualDocument,
            pageWordCount = activePageWordCount,
            readerSettings = readerSettings,
            isTtsSpeaking = isTtsSpeaking,
            isTtsReady = isTtsReady,
            onToggleTts = {
                if (isTtsSpeaking) {
                    ttsController.stop()
                } else {
                    val pageContent = activePageText.ifBlank {
                        textPages.getOrNull(currentPage)?.content.orEmpty()
                    }
                    if (pageContent.isNotBlank()) {
                        ttsController.speak(pageContent)
                    }
                }
            },
            onUpdateSettings = onUpdateReaderSettings,
            onOpenDictionary = {
                initialDictionaryQuery = ""
                showWordLookupDialog = true
            },
            onOpenCollectQuote = { showCollectQuoteDialog = true },
            onDismiss = { showToolsSheet = false }
        )
    }

    if (showContentsSheet) {
        ReaderContentsAndNotesSheet(
            chapters = document?.chapterJumps.orEmpty(),
            notes = notes,
            onJumpToPage = { page ->
                currentPage = page.coerceIn(0, totalPages - 1)
                onUpdateProgress(book.id, currentPage, totalPages)
            },
            onDeleteNote = onDeleteNote,
            onDismiss = { showContentsSheet = false }
        )
    }

    if (showSearchSheet) {
        ReaderSearchSheet(
            onSearch = { q -> document?.searchText(q).orEmpty() },
            onSelectMatch = { page, query ->
                val target = page.coerceIn(0, totalPages - 1)
                currentPage = target
                activeSearchHighlight = if (query.isNotBlank()) target to query else null
                onUpdateProgress(book.id, currentPage, totalPages)
            },
            onDismiss = { showSearchSheet = false }
        )
    }

    if (showSoundSheet) {
        ReaderSoundSheet(
            ambientState = ambientState,
            musicState = musicState,
            musicPlayerFace = musicPlayerFace,
            onSelectMusicPlayerFace = onSelectMusicPlayerFace,
            onSetSoundVolume = onSetSoundVolume,
            onToggleMasterAudio = onToggleMasterAudio,
            onToggleMusicPlayPause = onToggleMusicPlayPause,
            onSkipNextMusic = onSkipNextMusic,
            onSkipPrevMusic = onSkipPrevMusic,
            onSeekMusic = onSeekMusic,
            onDismiss = { showSoundSheet = false }
        )
    }

    if (showAddNoteDialog) {
        AddMarginNoteDialog(
            pageNumber = currentPage + 1,
            onSave = { text ->
                onAddMarginNote(book.id, currentPage, text)
                showAddNoteDialog = false
            },
            onDismiss = { showAddNoteDialog = false }
        )
    }

    if (showGoToPageDialog) {
        GoToPageDialog(
            currentPage = currentPage,
            totalPages = totalPages,
            onJumpToPage = { page ->
                currentPage = page.coerceIn(0, totalPages - 1)
                onUpdateProgress(book.id, currentPage, totalPages)
            },
            onDismiss = { showGoToPageDialog = false }
        )
    }

    if (showCollectQuoteDialog) {
        CollectQuoteDialog(
            bookTitle = book.title,
            defaultPageNumber = currentPage + 1,
            totalPages = totalPages,
            onSaveQuote = { quotePageNumber, excerpt ->
                onSaveQuote(book.title, book.author, quotePageNumber, excerpt)
                Toast.makeText(context, strings.readerQuoteSaved, Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showCollectQuoteDialog = false }
        )
    }

    if (showHighlightDialog) {
        HighlightTextDialog(
            pageText = textPages.getOrNull(currentPage)?.content.orEmpty(),
            existingHighlights = currentPageAnnotations.highlights,
            defaultColorArgb = highlighterColorArgb,
            defaultOpacity = highlighterOpacity,
            onAddHighlight = { snippet, color, opacity ->
                updatePageAnnotations(currentPage) {
                    it.copy(
                        highlights = it.highlights + TextHighlight(
                            textSnippet = snippet,
                            colorArgb = color,
                            opacity = opacity
                        )
                    )
                }
            },
            onRemoveHighlight = { id ->
                updatePageAnnotations(currentPage) {
                    it.copy(highlights = it.highlights.filterNot { h -> h.id == id })
                }
            },
            onDismiss = { showHighlightDialog = false }
        )
    }
        }
    }
}

private fun formatParagraphGap(raw: String, paragraphSpacingDp: Float): String {
    return if (paragraphSpacingDp >= 16f) {
        raw.replace("\n\n", "\n\n\n")
    } else {
        raw
    }
}

@Composable
private fun VisualSpreadReader(
    document: ActiveBookDocument?,
    totalPages: Int,
    currentPage: Int,
    isDualPageMode: Boolean,
    pageFlipAnimation: Boolean,
    pageFlipStyle: PageFlipStyle,
    tapZoneMode: TapZoneMode,
    visualRotationDeg: Int,
    visualColorFilter: ColorFilter?,
    isNightMode: Boolean,
    paperBg: Color,
    paperMuted: Color,
    pagerScrollEnabled: Boolean,
    activeSearchHighlight: Pair<Int, String>? = null,
    onPageChanged: (Int) -> Unit,
    onToggleHud: () -> Unit,
    onDefineWord: (String) -> Unit,
    onOpenExternalLink: (String) -> Unit,
    onActivePageTransformChanged: (PdfViewportTransform?, Float) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val isAr = strings.language.isRtl
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val isDual = isDualPageMode && totalPages > 1
    val spreadCount = totalSpreadCount(totalPages, isDual)
    val currentSpread = pageToSpread(currentPage, isDual, totalPages)

    val pagerState = rememberPagerState(
        initialPage = currentSpread,
        pageCount = { spreadCount }
    )

    var isZoomed by remember { mutableStateOf(false) }
    var activeSelectionSpread by remember { mutableStateOf<Int?>(null) }
    val hasActiveSelection = activeSelectionSpread == pagerState.currentPage
    var lastSyncedDualMode by remember { mutableStateOf(isDual) }
    var curlPivotYFraction by remember { mutableFloatStateOf(0.72f) }

    LaunchedEffect(isDual, spreadCount) {
        if (lastSyncedDualMode != isDual) {
            isZoomed = false
            activeSelectionSpread = null
            val target = pageToSpread(currentPage, isDual, totalPages)
            if (target in 0 until spreadCount && pagerState.currentPage != target) {
                pagerState.scrollToPage(target)
            }
            lastSyncedDualMode = isDual
        }
    }

    LaunchedEffect(currentSpread, spreadCount) {
        if (lastSyncedDualMode == isDual &&
            pagerState.currentPage != currentSpread &&
            currentSpread in 0 until spreadCount
        ) {
            isZoomed = false
            activeSelectionSpread = null
            animateReaderPageTurn(
                pagerState = pagerState,
                targetSpread = currentSpread,
                enabled = pageFlipAnimation,
                style = pageFlipStyle
            )
        }
    }

    LaunchedEffect(pagerState.currentPage, isDual, totalPages) {
        if (lastSyncedDualMode != isDual) return@LaunchedEffect
        val spread = pagerState.currentPage
        val activeSpread = pageToSpread(currentPage, isDual, totalPages)
        if (spread != activeSpread) {
            isZoomed = false
            activeSelectionSpread = null
            onPageChanged(spreadToPrimaryPage(spread, isDual, totalPages))
        }
    }

    val isCurlActive = pageFlipAnimation && pageFlipStyle == PageFlipStyle.PAGE_CURL_3D
    HorizontalPager(
        state = pagerState,
        userScrollEnabled = pagerScrollEnabled && !isZoomed && !hasActiveSelection,
        beyondViewportPageCount = if (isCurlActive) 1 else 0,
        flingBehavior = rememberReaderFlingBehavior(pagerState, pageFlipStyle),
        modifier = Modifier
            .fillMaxSize()
            .trackCurlTouchPivotY(enabled = isCurlActive) { curlPivotYFraction = it }
    ) { spreadIdx ->
        val isCoverSpread = isDual && spreadIdx == 0
        val leftPageIndex = if (!isDual) spreadIdx else if (isCoverSpread) 0 else 1 + (spreadIdx - 1) * 2
        val rightPageIndex = if (isDual && !isCoverSpread && leftPageIndex + 1 < totalPages) leftPageIndex + 1 else null

        var leftBitmap by remember(document, leftPageIndex, isDual) { mutableStateOf<Bitmap?>(null) }
        var rightBitmap by remember(document, rightPageIndex, isDual) { mutableStateOf<Bitmap?>(null) }
        var pdfGeometry by remember(document, leftPageIndex) { mutableStateOf<com.example.reader.PdfPageGeometry?>(null) }
        var selectedWordRange by remember(document, leftPageIndex, isDual) { mutableStateOf<IntRange?>(null) }
        var vectorTileBitmap by remember(document, leftPageIndex, isDual) { mutableStateOf<Bitmap?>(null) }
        var vectorTileParams by remember(document, leftPageIndex, isDual) { mutableStateOf<Triple<Float, Float, Float>?>(null) }
        var viewportSize by remember { mutableStateOf(IntSize.Zero) }
        var scale by remember(spreadIdx, isDual) { mutableFloatStateOf(1f) }
        var offsetX by remember(spreadIdx, isDual) { mutableFloatStateOf(0f) }
        var offsetY by remember(spreadIdx, isDual) { mutableFloatStateOf(0f) }
        var renderedScale by remember(spreadIdx, isDual) { mutableFloatStateOf(1f) }
        val isSinglePageSpread = !isDual || isCoverSpread || rightPageIndex == null
        val isSinglePdfPage = document?.isPdfDocument == true && isSinglePageSpread

        LaunchedEffect(selectedWordRange, pagerState.currentPage, spreadIdx) {
            if (spreadIdx == pagerState.currentPage) {
                activeSelectionSpread = if (selectedWordRange != null) spreadIdx else null
            }
        }

        val pageWidthPt = pdfGeometry?.pageWidthPt ?: (leftBitmap?.width?.toFloat() ?: 612f)
        val pageHeightPt = pdfGeometry?.pageHeightPt ?: (leftBitmap?.height?.toFloat() ?: 792f)
        val viewportTransform = remember(viewportSize, pageWidthPt, pageHeightPt, scale, offsetX, offsetY) {
            PdfViewportTransform.compute(
                viewportWidth = viewportSize.width.toFloat(),
                viewportHeight = viewportSize.height.toFloat(),
                pageWidthPt = pageWidthPt,
                pageHeightPt = pageHeightPt,
                scale = scale,
                offsetX = offsetX,
                offsetY = offsetY
            )
        }

        SideEffect {
            if (spreadIdx == pagerState.currentPage) {
                if (isSinglePageSpread && viewportSize.width > 0 && viewportSize.height > 0) {
                    onActivePageTransformChanged(viewportTransform, scale)
                } else {
                    onActivePageTransformChanged(null, 1f)
                }
            }
        }

        // Load exact word & link geometry lazily for the current PDF page (non-blocking)
        LaunchedEffect(document, leftPageIndex, isSinglePdfPage) {
            if (isSinglePdfPage && document != null) {
                pdfGeometry = document.getPdfPageGeometry(leftPageIndex)
            }
        }

        // Render crisp native-DPI PDF vector viewport tile when zoomed in (just like Adobe Acrobat)
        LaunchedEffect(scale, offsetX, offsetY, viewportSize, isSinglePdfPage) {
            if (isSinglePdfPage && scale > 1.06f && viewportSize.width > 0 && viewportSize.height > 0 && document != null) {
                delay(70)
                val tileSs = 1.25f
                val reqW = (viewportSize.width * tileSs).roundToInt()
                val reqH = (viewportSize.height * tileSs).roundToInt()
                val tile = document.renderPdfViewportTile(
                    pageIndex = leftPageIndex,
                    outputWidthPx = reqW,
                    outputHeightPx = reqH,
                    zoomScale = scale,
                    panOffsetX = offsetX * tileSs,
                    panOffsetY = offsetY * tileSs
                )
                if (tile != null) {
                    vectorTileBitmap = tile
                    vectorTileParams = Triple(scale, offsetX, offsetY)
                }
            } else if (scale <= 1.06f) {
                vectorTileBitmap = null
                vectorTileParams = null
                renderedScale = 1f
            } else if (scale > 1.1f) {
                delay(180)
                renderedScale = scale
            }
        }

        LaunchedEffect(document, leftPageIndex, rightPageIndex, isDual, renderedScale) {
            if (document != null && (!isSinglePdfPage || renderedScale <= 1.06f)) {
                val zoomMultiplier = if (renderedScale > 1.1f) renderedScale.coerceIn(1.5f, 3.5f) else 1f
                val baseWidth = if (isDual && !isCoverSpread) 1600 else 2200
                val targetWidth = (baseWidth * zoomMultiplier).roundToInt().coerceIn(1600, 3840)
                leftBitmap = document.renderVisualPage(leftPageIndex, targetWidth)
                rightBitmap = if (rightPageIndex != null) {
                    document.renderVisualPage(rightPageIndex, targetWidth)
                } else null
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(paperBg)
                .onSizeChanged { viewportSize = it }
                .bookPageFlipEffect(
                    pagerState = pagerState,
                    pageIndex = spreadIdx,
                    enabled = pageFlipAnimation,
                    style = pageFlipStyle,
                    paperBg = paperBg,
                    curlPivotYFraction = curlPivotYFraction
                )
                .pointerInput(spreadIdx, spreadCount, tapZoneMode, pdfGeometry, viewportTransform, selectedWordRange) {
                    detectTapGestures(
                        onLongPress = { pos ->
                            val geom = pdfGeometry
                            if (isSinglePdfPage && geom != null && geom.words.isNotEmpty()) {
                                val norm = viewportTransform.toNormalizedPoint(pos)
                                val hitWord = norm?.let { findPdfWordAtNormalizedPoint(geom.words, it) }
                                if (hitWord != null) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    selectedWordRange = hitWord.index..hitWord.index
                                }
                            }
                        },
                        onDoubleTap = { pos ->
                            if (selectedWordRange != null) {
                                selectedWordRange = null
                                return@detectTapGestures
                            }
                            if (scale > 1.1f) {
                                scale = 1f; offsetX = 0f; offsetY = 0f; isZoomed = false
                                vectorTileBitmap = null; vectorTileParams = null
                            } else {
                                val targetScale = 2.4f
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val clamped = PdfViewportTransform.clampOffset(
                                    viewportWidth = size.width.toFloat(),
                                    viewportHeight = size.height.toFloat(),
                                    pageWidthPt = pageWidthPt,
                                    pageHeightPt = pageHeightPt,
                                    scale = targetScale,
                                    rawOffsetX = (cx - pos.x) * (targetScale - 1f),
                                    rawOffsetY = (cy - pos.y) * (targetScale - 1f)
                                )
                                scale = targetScale
                                offsetX = clamped.x
                                offsetY = clamped.y
                                isZoomed = true
                            }
                        },
                        onTap = { pos ->
                            // 1. If a word selection is active, tapping outside clears it
                            if (selectedWordRange != null) {
                                selectedWordRange = null
                                return@detectTapGestures
                            }
                            // 2. Hit-test clickable PDF hyperlinks (external URLs, mailto, or internal #page links)
                            val geom = pdfGeometry
                            if (isSinglePdfPage && geom != null && geom.links.isNotEmpty()) {
                                val norm = viewportTransform.toNormalizedPoint(pos)
                                val hitLink = norm?.let { findPdfLinkAtNormalizedPoint(geom.links, it) }
                                if (hitLink != null) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (hitLink.isExternal) {
                                        onOpenExternalLink(hitLink.target)
                                    } else {
                                        val destPage = document?.findPageIndexForTarget(hitLink.target)
                                        if (destPage != null) {
                                            val destSpread = pageToSpread(destPage, isDual, totalPages)
                                            scope.launch {
                                                animateReaderPageTurn(pagerState, destSpread, pageFlipAnimation, pageFlipStyle)
                                            }
                                        } else {
                                            Toast.makeText(
                                                context,
                                                if (isAr) "الصفحة المطلوبة غير موجودة: ${hitLink.target}"
                                                else "Target page not found: ${hitLink.target}",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                    return@detectTapGestures
                                }
                            }
                            // 3. Otherwise turn page or toggle HUD
                            if (scale <= 1.05f && tapZoneMode != TapZoneMode.SWIPE_ONLY) {
                                val w = size.width
                                when {
                                    tapZoneMode == TapZoneMode.TAP_ANYWHERE_NEXT && pos.x > w * 0.35f && pagerState.currentPage < spreadCount - 1 -> {
                                        curlPivotYFraction = (pos.y / size.height.toFloat()).coerceIn(0.15f, 0.85f)
                                        scope.launch {
                                            animateReaderPageTurn(pagerState, pagerState.currentPage + 1, pageFlipAnimation, pageFlipStyle)
                                        }
                                    }
                                    pos.x < w * 0.22f && pagerState.currentPage > 0 -> {
                                        curlPivotYFraction = (pos.y / size.height.toFloat()).coerceIn(0.15f, 0.85f)
                                        scope.launch {
                                            animateReaderPageTurn(pagerState, pagerState.currentPage - 1, pageFlipAnimation, pageFlipStyle)
                                        }
                                    }
                                    pos.x > w * 0.78f && pagerState.currentPage < spreadCount - 1 -> {
                                        curlPivotYFraction = (pos.y / size.height.toFloat()).coerceIn(0.15f, 0.85f)
                                        scope.launch {
                                            animateReaderPageTurn(pagerState, pagerState.currentPage + 1, pageFlipAnimation, pageFlipStyle)
                                        }
                                    }
                                    else -> onToggleHud()
                                }
                            } else {
                                onToggleHud()
                            }
                        }
                    )
                }
                .pointerInput(spreadIdx, isDual, pageWidthPt, pageHeightPt, hasActiveSelection) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        do {
                            val event = awaitPointerEvent()
                            if (event.changes.any { it.isConsumed }) continue
                            val activePointers = event.changes.count { it.pressed }
                            if (activePointers >= 2 || (!hasActiveSelection && scale > 1.04f)) {
                                val zoom = event.calculateZoom()
                                val pan = event.calculatePan()
                                if (zoom != 1f || (!hasActiveSelection && scale > 1.04f && pan != Offset.Zero)) {
                                    event.changes.forEach { it.consume() }
                                    val nextScale = (scale * zoom).coerceIn(1f, 8.0f)
                                    scale = nextScale
                                    isZoomed = nextScale > 1.04f
                                    if (nextScale > 1.04f) {
                                        val clamped = PdfViewportTransform.clampOffset(
                                            viewportWidth = size.width.toFloat(),
                                            viewportHeight = size.height.toFloat(),
                                            pageWidthPt = pageWidthPt,
                                            pageHeightPt = pageHeightPt,
                                            scale = nextScale,
                                            rawOffsetX = offsetX + pan.x,
                                            rawOffsetY = offsetY + pan.y
                                        )
                                        offsetX = clamped.x
                                        offsetY = clamped.y
                                    } else {
                                        offsetX = 0f
                                        offsetY = 0f
                                        vectorTileBitmap = null
                                        vectorTileParams = null
                                    }
                                }
                            }
                        } while (event.changes.any { it.pressed })
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            val lBmp = leftBitmap
            val rBmp = rightBitmap
            val activeTile = vectorTileBitmap
            val tileParams = vectorTileParams

            if (isSinglePageSpread && (lBmp != null || (isSinglePdfPage && activeTile != null && tileParams != null))) {
                val tileScale = tileParams?.first?.coerceAtLeast(1f) ?: 1f
                val relScale = scale / tileScale
                // Keep the full-page bitmap rendered continuously underneath so zooming out
                // or panning fast never exposes empty black space. Only overlay the high-DPI
                // viewport tile when it still covers the current zoom scale (relScale >= 0.985f);
                // during zoom-out, drop seamlessly to the full base page until the new tile arrives.
                val showVectorTile = isSinglePdfPage &&
                    activeTile != null &&
                    tileParams != null &&
                    scale > 1.04f &&
                    relScale >= 0.985f

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            if (isNightMode) {
                                alpha = 0.88f
                                compositingStrategy = CompositingStrategy.Offscreen
                            }
                        }
                ) {
                    if (lBmp != null) {
                        Image(
                            bitmap = lBmp.asImageBitmap(),
                            contentDescription = "Page ${leftPageIndex + 1}",
                            contentScale = ContentScale.Fit,
                            colorFilter = visualColorFilter,
                            filterQuality = FilterQuality.High,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    translationX = offsetX
                                    translationY = offsetY
                                    rotationZ = visualRotationDeg.toFloat()
                                }
                        )
                    }
                    if (showVectorTile && activeTile != null && tileParams != null) {
                        Image(
                            bitmap = activeTile.asImageBitmap(),
                            contentDescription = if (lBmp == null) "Page ${leftPageIndex + 1}" else null,
                            contentScale = ContentScale.FillBounds,
                            colorFilter = visualColorFilter,
                            filterQuality = FilterQuality.High,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = relScale
                                    scaleY = relScale
                                    translationX = offsetX - tileParams.second * relScale
                                    translationY = offsetY - tileParams.third * relScale
                                    rotationZ = visualRotationDeg.toFloat()
                                }
                        )
                    }
                }
            } else if (lBmp != null) {
                if (!isDual || isCoverSpread || rightPageIndex == null) {
                    Image(
                        bitmap = lBmp.asImageBitmap(),
                        contentDescription = "Page ${leftPageIndex + 1}",
                        contentScale = ContentScale.Fit,
                        colorFilter = visualColorFilter,
                        filterQuality = FilterQuality.High,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offsetX
                                translationY = offsetY
                                rotationZ = visualRotationDeg.toFloat()
                                alpha = if (isNightMode) 0.88f else 1f
                            }
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = 16.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offsetX
                                translationY = offsetY
                                rotationZ = visualRotationDeg.toFloat()
                                alpha = if (isNightMode) 0.88f else 1f
                            },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            bitmap = lBmp.asImageBitmap(),
                            contentDescription = "Page ${leftPageIndex + 1}",
                            contentScale = ContentScale.Fit,
                            colorFilter = visualColorFilter,
                            filterQuality = FilterQuality.High,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(modifier = Modifier.width(1.dp).fillMaxHeight(0.88f).background(paperMuted.copy(alpha = 0.3f)))
                        Spacer(modifier = Modifier.width(6.dp))
                        if (rBmp != null) {
                            Image(
                                bitmap = rBmp.asImageBitmap(),
                                contentDescription = "Page ${rightPageIndex + 1}",
                                contentScale = ContentScale.Fit,
                                colorFilter = visualColorFilter,
                                filterQuality = FilterQuality.High,
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                        } else {
                            Box(modifier = Modifier.weight(1f).fillMaxHeight())
                        }
                    }
                }
            } else {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }

            // Yellow search match highlight overlay on PDF page (clears on tap anywhere or page flip)
            val activeGeom = pdfGeometry
            val searchTarget = activeSearchHighlight
            if (isSinglePdfPage && activeGeom != null && searchTarget != null &&
                searchTarget.first == leftPageIndex && searchTarget.second.isNotBlank()
            ) {
                PdfSearchHighlightOverlay(
                    geometry = activeGeom,
                    viewportSize = viewportSize,
                    transform = viewportTransform,
                    searchQuery = searchTarget.second
                )
            }

            // In-place Adobe-style word selection highlight, drag handles & Select all / Copy / Define popup
            val activeRange = selectedWordRange
            if (isSinglePdfPage && activeGeom != null && activeRange != null && activeGeom.words.isNotEmpty()) {
                PdfSelectionAndPopupOverlay(
                    geometry = activeGeom,
                    viewportSize = viewportSize,
                    transform = viewportTransform,
                    selectedRange = activeRange,
                    onUpdateRange = { selectedWordRange = it },
                    onSelectAll = {
                        selectedWordRange = 0..activeGeom.words.lastIndex
                    },
                    onCopy = {
                        val selectedText = extractPdfSelectedText(activeGeom.words, activeRange)
                        if (selectedText.isNotBlank()) {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("Marginalia", selectedText))
                            Toast.makeText(context, strings.readerCopiedText, Toast.LENGTH_SHORT).show()
                        }
                        selectedWordRange = null
                    },
                    onDefine = {
                        val selectedText = extractPdfSelectedText(activeGeom.words, activeRange)
                        val cleaned = cleanSelectedWordForLookup(selectedText)
                        selectedWordRange = null
                        if (cleaned.isNotBlank()) {
                            onDefineWord(cleaned)
                        }
                    }
                )
            }

            if (scale > 1.05f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(end = 16.dp, bottom = 36.dp)
                        .glassSurface(
                            shape = CircleShape,
                            elevation = 10.dp,
                            topAlpha = 0.80f,
                            bottomAlpha = 0.64f
                        )
                        .clickable {
                            scale = 1f; offsetX = 0f; offsetY = 0f; isZoomed = false
                            vectorTileBitmap = null; vectorTileParams = null
                        }
                        .testTag("visual_zoom_reset_chip")
                ) {
                    Text(
                        text = if (isAr) "${String.format("%.1f", scale)}× • إعادة ضبط"
                        else "${String.format("%.1f", scale)}× • Reset",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
            PaperFoldCreaseOverlay(
                pagerState = pagerState,
                pageIndex = spreadIdx,
                enabled = pageFlipAnimation,
                style = pageFlipStyle
            )
        }
    }
}
