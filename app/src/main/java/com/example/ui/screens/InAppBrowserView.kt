package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.ui.components.glassCardColor
import com.example.ui.components.glassDialogContainerColor
import com.example.ui.components.glassSurface
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.adaptiveSp
import com.example.util.BrowserDownloadHelper
import com.example.util.BrowserDownloadResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONTokener

enum class GoogleSearchTab(val label: String, val icon: ImageVector) {
    ALL("All", Icons.Rounded.Search),
    IMAGES("Images", Icons.Rounded.Image),
    VIDEOS("Videos", Icons.Rounded.PlayCircle),
    YOUTUBE("YouTube", Icons.Rounded.PlayCircle),
    NEWS("News", Icons.Rounded.Newspaper),
    WIKI("Wiki", Icons.Rounded.Public)
}

fun buildGoogleSearchUrl(query: String, tab: GoogleSearchTab = GoogleSearchTab.ALL): String {
    val clean = query.trim()
    if (clean.isBlank()) return "https://www.google.com/"
    val encoded = Uri.encode(clean)
    return when (tab) {
        GoogleSearchTab.ALL -> "https://www.google.com/search?q=$encoded"
        GoogleSearchTab.IMAGES -> "https://www.google.com/search?tbm=isch&udm=2&q=$encoded"
        GoogleSearchTab.VIDEOS -> "https://www.google.com/search?tbm=vid&q=$encoded"
        GoogleSearchTab.YOUTUBE -> "https://m.youtube.com/results?search_query=$encoded"
        GoogleSearchTab.NEWS -> "https://www.google.com/search?tbm=nws&q=$encoded"
        GoogleSearchTab.WIKI -> "https://en.m.wikipedia.org/wiki/Special:Search?search=$encoded"
    }
}

private fun normalizeUserInputToUrl(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return "https://www.google.com/"
    return when {
        trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
        !trimmed.contains(' ') && trimmed.contains('.') -> "https://$trimmed"
        else -> buildGoogleSearchUrl(trimmed, GoogleSearchTab.ALL)
    }
}

/**
 * Resolves deep links, intent:// URIs, and YouTube app links into regular
 * https:// URLs so clicking videos or results NEVER exits the app.
 */
private fun resolveInAppUrl(uri: Uri?): String? {
    if (uri == null) return null
    val scheme = uri.scheme?.lowercase().orEmpty()
    val raw = uri.toString()

    if (scheme == "http" || scheme == "https") {
        // Redirect Google AMP / youtube redirect links directly if needed — stays inside WebView.
        return null // Returning null tells WebView to load it normally in-place!
    }

    if (scheme == "intent") {
        // Extract browser_fallback_url or reconstruct https:// URL from intent://...
        runCatching {
            val parsed = Intent.parseUri(raw, Intent.URI_INTENT_SCHEME)
            val fallback = parsed.getStringExtra("browser_fallback_url")
            if (!fallback.isNullOrBlank() && (fallback.startsWith("http://") || fallback.startsWith("https://"))) {
                return fallback
            }
            val data = parsed.data
            if (data != null && (data.scheme == "http" || data.scheme == "https")) {
                return data.toString()
            }
            // Handle YouTube intent:// links directly as mobile web YouTube
            if (raw.contains("youtube", ignoreCase = true) || parsed.`package`?.contains("youtube") == true) {
                val hostAndPath = raw.substringAfter("intent://").substringBefore("#Intent")
                if (hostAndPath.isNotBlank()) return "https://$hostAndPath"
            }
            val hostAndPath = raw.substringAfter("intent://").substringBefore("#Intent")
            if (hostAndPath.contains('.')) {
                return "https://$hostAndPath"
            }
        }
        return "" // Empty string = block escaping to external app
    }

    if (scheme == "vnd.youtube" || scheme == "youtube") {
        val videoId = uri.schemeSpecificPart?.trimStart('/')?.substringBefore('?').orEmpty()
        return if (videoId.isNotBlank()) {
            "https://m.youtube.com/watch?v=$videoId"
        } else {
            "https://m.youtube.com/"
        }
    }

    // Block all other external app schemes (mailto, tel, market, etc.) so user never leaves the app
    return ""
}

private data class PageMediaItem(
    val url: String,
    val type: String,
    val label: String
)

private fun isDirectImageUrl(url: String): Boolean {
    val clean = url.substringBefore('?').substringBefore('#').lowercase()
    return listOf(".jpg", ".jpeg", ".png", ".webp", ".gif", ".bmp", ".svg").any { clean.endsWith(it) }
}

private fun shortenUrlLabel(rawUrl: String): String {
    if (rawUrl.startsWith("data:", ignoreCase = true)) return "Embedded image"
    val path = runCatching { Uri.parse(rawUrl).lastPathSegment }.getOrNull()
    if (!path.isNullOrBlank()) return path.take(48)
    return rawUrl.removePrefix("https://").removePrefix("http://").take(48)
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InAppGoogleBrowser(
    initialUrl: String,
    initialQuery: String,
    activeTab: GoogleSearchTab,
    isImeVisible: Boolean,
    onSelectTab: (GoogleSearchTab) -> Unit,
    onQueryChanged: (String) -> Unit,
    onBackToDictionary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val isAr = strings.language.isRtl
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var currentUrl by remember { mutableStateOf(initialUrl) }
    var addressInput by remember { mutableStateOf(initialQuery.ifBlank { initialUrl }) }
    var isAddressFocused by remember { mutableStateOf(false) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var loadProgress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }

    // Download & page media picker state
    var isDownloading by remember { mutableStateOf(false) }
    var downloadBanner by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var longPressOptions by remember { mutableStateOf<Triple<String?, String?, String>?>(null) }
    var showPageMediaDialog by remember { mutableStateOf(false) }
    var scannedMedia by remember { mutableStateOf<List<PageMediaItem>>(emptyList()) }

    // Fullscreen HTML5 / YouTube video overlay state
    var fullscreenVideoView by remember { mutableStateOf<View?>(null) }
    var fullscreenCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    LaunchedEffect(downloadBanner) {
        val current = downloadBanner ?: return@LaunchedEffect
        if (!current.first) {
            delay(4000)
            if (downloadBanner == current) downloadBanner = null
        }
    }

    fun hideKeyboardOnly() {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        isAddressFocused = false
    }

    fun exitFullscreenVideo() {
        fullscreenVideoView = null
        fullscreenCallback?.onCustomViewHidden()
        fullscreenCallback = null
    }

    fun startDownload(
        url: String,
        userAgent: String? = webViewRef?.settings?.userAgentString,
        contentDisposition: String? = null,
        mimeType: String? = null
    ) {
        if (url.isBlank()) return
        if (isDownloading) {
            downloadBanner = false to if (isAr) "هناك تنزيل قيد التنفيذ حالياً…" else "A download is already in progress…"
            return
        }
        isDownloading = true
        downloadBanner = null
        val referer = currentUrl.takeIf { it.startsWith("http://") || it.startsWith("https://") }
        scope.launch {
            val result = BrowserDownloadHelper.downloadMedia(
                context = context,
                url = url,
                userAgent = userAgent,
                contentDisposition = contentDisposition,
                mimeTypeHint = mimeType,
                referer = referer
            )
            isDownloading = false
            downloadBanner = when (result) {
                is BrowserDownloadResult.Success -> false to if (isAr) "تم الحفظ في ${result.locationLabel}" else "Saved ${result.locationLabel}"
                is BrowserDownloadResult.Error -> true to result.message
            }
        }
    }

    fun scanAndShowPageMedia() {
        hideKeyboardOnly()
        val activeUrl = currentUrl
        if (BrowserDownloadHelper.isLikelyDirectDownloadUrl(activeUrl) || isDirectImageUrl(activeUrl)) {
            startDownload(activeUrl)
            return
        }
        val wv = webViewRef
        if (wv == null) {
            scannedMedia = emptyList()
            showPageMediaDialog = true
            return
        }
        val script = """
            (function() {
              var seen = {};
              var items = [];
              function add(url, type, label) {
                if (!url || typeof url !== 'string') return;
                var u = url.trim();
                if (!u || seen[u]) return;
                if (u.indexOf('http://') !== 0 && u.indexOf('https://') !== 0 && u.indexOf('data:image/') !== 0) return;
                seen[u] = true;
                var cleanLabel = (label || '').trim();
                if (!cleanLabel) {
                  try {
                    var parts = u.split('?')[0].split('#')[0].split('/');
                    cleanLabel = parts[parts.length - 1] || type;
                  } catch (e) { cleanLabel = type; }
                }
                if (u.indexOf('data:image/') === 0) cleanLabel = 'Embedded image';
                items.push({ url: u, type: type, label: cleanLabel.slice(0, 64) });
              }
              var exts = [
                { e: ['.pdf'], t: 'PDF' },
                { e: ['.epub', '.mobi', '.cbz', '.cbr'], t: 'BOOK' },
                { e: ['.mp4', '.webm', '.mkv', '.mov', '.avi'], t: 'VIDEO' },
                { e: ['.mp3', '.wav', '.ogg', '.m4a', '.flac'], t: 'AUDIO' },
                { e: ['.zip', '.rar', '.7z', '.doc', '.docx', '.xls', '.xlsx', '.ppt', '.pptx', '.csv', '.txt'], t: 'FILE' },
                { e: ['.jpg', '.jpeg', '.png', '.webp', '.gif'], t: 'IMAGE' }
              ];
              var links = document.querySelectorAll('a[href]');
              for (var i = 0; i < links.length && items.length < 60; i++) {
                var href = links[i].href || '';
                var low = href.split('?')[0].split('#')[0].toLowerCase();
                for (var j = 0; j < exts.length; j++) {
                  var matched = false;
                  for (var k = 0; k < exts[j].e.length; k++) {
                    if (low.endsWith(exts[j].e[k])) { matched = true; break; }
                  }
                  if (matched) {
                    add(href, exts[j].t, links[i].innerText || '');
                    break;
                  }
                }
              }
              var videos = document.querySelectorAll('video, video source');
              for (var i = 0; i < videos.length && items.length < 60; i++) {
                add(videos[i].currentSrc || videos[i].src || '', 'VIDEO', videos[i].getAttribute('title') || '');
              }
              var audios = document.querySelectorAll('audio, audio source');
              for (var i = 0; i < audios.length && items.length < 60; i++) {
                add(audios[i].currentSrc || audios[i].src || '', 'AUDIO', audios[i].getAttribute('title') || '');
              }
              var imgs = document.querySelectorAll('img');
              for (var i = 0; i < imgs.length && items.length < 60; i++) {
                var img = imgs[i];
                var rect = img.getBoundingClientRect ? img.getBoundingClientRect() : { width: 0, height: 0 };
                var w = Math.max(img.naturalWidth || 0, rect.width || 0);
                var h = Math.max(img.naturalHeight || 0, rect.height || 0);
                if (w > 0 && h > 0 && (w < 64 || h < 64)) continue;
                var src = img.currentSrc || img.getAttribute('data-src') || img.src || '';
                add(src, 'IMAGE', img.alt || '');
              }
              return JSON.stringify(items);
            })();
        """.trimIndent()
        wv.evaluateJavascript(script) { raw ->
            val parsed = runCatching {
                val jsonText = if (!raw.isNullOrBlank() && raw != "null") {
                    if (raw.startsWith("\"")) {
                        JSONTokener(raw).nextValue() as? String ?: "[]"
                    } else {
                        raw
                    }
                } else {
                    "[]"
                }
                val arr = JSONArray(jsonText)
                buildList {
                    for (idx in 0 until arr.length()) {
                        val obj = arr.optJSONObject(idx) ?: continue
                        val url = obj.optString("url")
                        if (url.isNotBlank()) {
                            add(
                                PageMediaItem(
                                    url = url,
                                    type = obj.optString("type").ifBlank { "FILE" },
                                    label = obj.optString("label").ifBlank { shortenUrlLabel(url) }
                                )
                            )
                        }
                    }
                }
            }.getOrDefault(emptyList())
            scannedMedia = parsed
            showPageMediaDialog = true
        }
    }

    // Load new initial URL when parent explicitly triggers a new search/link (e.g. Images/Wiki button)
    var lastRequestedUrl by remember { mutableStateOf(initialUrl) }
    LaunchedEffect(initialUrl) {
        if (initialUrl != lastRequestedUrl && initialUrl.isNotBlank()) {
            lastRequestedUrl = initialUrl
            currentUrl = initialUrl
            if (!isAddressFocused) {
                addressInput = initialQuery.ifBlank { initialUrl }
            }
            webViewRef?.loadUrl(initialUrl)
        }
    }

    // Smart Back handling: fullscreen video -> keyboard only -> browser history -> dictionary tab
    BackHandler {
        when {
            fullscreenVideoView != null -> exitFullscreenVideo()
            isImeVisible || isAddressFocused -> hideKeyboardOnly()
            webViewRef?.canGoBack() == true -> webViewRef?.goBack()
            else -> onBackToDictionary()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            exitFullscreenVideo()
            webViewRef?.let { wv ->
                wv.stopLoading()
                wv.loadUrl("about:blank")
                wv.destroy()
            }
            webViewRef = null
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Address / Search bar + Navigation Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                IconButton(
                    onClick = {
                        if (webViewRef?.canGoBack() == true) webViewRef?.goBack()
                        else onBackToDictionary()
                    },
                    modifier = Modifier.testTag("browser_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = if (canGoBack) strings.browserBackCd else strings.dictTabDictionary,
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (canGoForward) {
                    IconButton(
                        onClick = { webViewRef?.goForward() },
                        modifier = Modifier.testTag("browser_forward_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = strings.browserForwardCd,
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Editable Google search / URL pill
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .glassSurface(
                            shape = RoundedCornerShape(21.dp),
                            elevation = 4.dp,
                            topAlpha = 0.82f,
                            bottomAlpha = 0.64f
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (currentUrl.startsWith("https://")) Icons.Rounded.Language else Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (addressInput.isEmpty()) {
                                Text(
                                    text = strings.browserUrlPlaceholder,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                BasicTextField(
                                    value = addressInput,
                                    onValueChange = { addressInput = it },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = adaptiveSp(13f),
                                        textDirection = TextDirection.Ltr
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(
                                        onSearch = {
                                            hideKeyboardOnly()
                                            val target = normalizeUserInputToUrl(addressInput)
                                            if (!addressInput.contains('.') || addressInput.contains(' ')) {
                                                onQueryChanged(addressInput.trim())
                                            }
                                            lastRequestedUrl = target
                                            webViewRef?.loadUrl(target)
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { fs -> isAddressFocused = fs.isFocused }
                                        .testTag("browser_address_input")
                                )
                            }
                        }
                        if (addressInput.isNotEmpty() && isAddressFocused) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = if (isAr) "مسح البحث" else "Clear search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { addressInput = "" }
                            )
                        }
                    }
                }

                IconButton(
                    onClick = { scanAndShowPageMedia() },
                    modifier = Modifier.testTag("browser_download_button")
                ) {
                    if (isDownloading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = if (isAr) "تنزيل الوسائط من الصفحة" else "Download media from page",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                IconButton(
                    onClick = {
                        if (isLoading) webViewRef?.stopLoading() else webViewRef?.reload()
                    },
                    modifier = Modifier.testTag("browser_reload_button")
                ) {
                    Icon(
                        imageVector = if (isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                        contentDescription = if (isLoading) {
                            if (isAr) "إيقاف التحميل" else "Stop loading"
                        } else strings.browserReloadCd,
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                IconButton(
                    onClick = {
                        hideKeyboardOnly()
                        onQueryChanged("")
                        lastRequestedUrl = "https://www.google.com/"
                        addressInput = ""
                        webViewRef?.loadUrl("https://www.google.com/")
                    },
                    modifier = Modifier.testTag("browser_home_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = if (isAr) "صفحة جوجل الرئيسية" else "Google Home",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Quick Google Search Filter Strip: All | Images | Videos | YouTube | News | Wiki
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GoogleSearchTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    Surface(
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.primary
                        else glassCardColor(0.62f),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                hideKeyboardOnly()
                                onSelectTab(tab)
                            }
                            .testTag("google_tab_${tab.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = strings.browserTabLabel(tab.name, tab.label),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Slim loading bar
            if (isLoading && loadProgress in 1..99) {
                LinearProgressIndicator(
                    progress = { loadProgress / 100f },
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth().height(2.5.dp)
                )
            }

            // Embedded Chromium WebView — keeps ALL links, images, and YouTube videos inside the app
            AndroidView(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        setBackgroundColor(if (isDarkSurface) android.graphics.Color.parseColor("#121214") else android.graphics.Color.WHITE)

                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            databaseEnabled = true
                            loadsImagesAutomatically = true
                            mediaPlaybackRequiresUserGesture = false
                            useWideViewPort = true
                            loadWithOverviewMode = true
                            setSupportZoom(true)
                            builtInZoomControls = true
                            displayZoomControls = false
                            setSupportMultipleWindows(true)
                            javaScriptCanOpenWindowsAutomatically = true
                            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                            allowFileAccess = false
                            // Remove "; wv" marker so Google Images and YouTube render full inline web playback
                            userAgentString = userAgentString.replace("; wv", "")
                        }

                        val wv = this
                        CookieManager.getInstance().apply {
                            setAcceptCookie(true)
                            setAcceptThirdPartyCookies(wv, true)
                        }

                        setDownloadListener { url, ua, contentDisposition, mimeType, _ ->
                            startDownload(
                                url = url,
                                userAgent = ua,
                                contentDisposition = contentDisposition,
                                mimeType = mimeType
                            )
                        }

                        isLongClickable = true
                        setOnLongClickListener { view ->
                            val webView = view as? WebView ?: return@setOnLongClickListener false
                            val result = webView.hitTestResult
                            val extra = result.extra
                            when (result.type) {
                                WebView.HitTestResult.IMAGE_TYPE -> {
                                    if (!extra.isNullOrBlank()) {
                                        longPressOptions = Triple(extra, null, "Image")
                                        true
                                    } else {
                                        false
                                    }
                                }
                                WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE -> {
                                    val handler = Handler(Looper.getMainLooper()) { message ->
                                        val linkUrl = message.data?.getString("url")?.takeIf { it.isNotBlank() }
                                        val imgUrl = message.data?.getString("src")?.takeIf { it.isNotBlank() } ?: extra
                                        if (!imgUrl.isNullOrBlank() || !linkUrl.isNullOrBlank()) {
                                            longPressOptions = Triple(imgUrl, linkUrl, "Image & Link")
                                        }
                                        true
                                    }
                                    webView.requestFocusNodeHref(handler.obtainMessage())
                                    true
                                }
                                WebView.HitTestResult.SRC_ANCHOR_TYPE -> {
                                    if (!extra.isNullOrBlank()) {
                                        longPressOptions = Triple(null, extra, "Link")
                                        true
                                    } else {
                                        false
                                    }
                                }
                                else -> false
                            }
                        }

                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val reqUri = request?.url
                                val reqUrl = reqUri?.toString().orEmpty()
                                val resolved = resolveInAppUrl(reqUri)
                                return when {
                                    resolved == null -> {
                                        if (BrowserDownloadHelper.isLikelyDirectDownloadUrl(reqUrl)) {
                                            startDownload(reqUrl)
                                            true
                                        } else {
                                            false // Regular http/https: keep in WebView!
                                        }
                                    }
                                    resolved.isEmpty() -> true // Block escaping to external apps
                                    else -> {
                                        view?.loadUrl(resolved)
                                        true
                                    }
                                }
                            }

                            @Deprecated("Deprecated in Java")
                            override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                                val reqUrl = url.orEmpty()
                                val resolved = resolveInAppUrl(url?.let { runCatching { Uri.parse(it) }.getOrNull() })
                                return when {
                                    resolved == null -> {
                                        if (BrowserDownloadHelper.isLikelyDirectDownloadUrl(reqUrl)) {
                                            startDownload(reqUrl)
                                            true
                                        } else {
                                            false
                                        }
                                    }
                                    resolved.isEmpty() -> true
                                    else -> {
                                        view?.loadUrl(resolved)
                                        true
                                    }
                                }
                            }

                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                isLoading = true
                                url?.let {
                                    currentUrl = it
                                    if (!isAddressFocused) {
                                        addressInput = it.removePrefix("https://").removePrefix("http://")
                                    }
                                }
                                canGoBack = view?.canGoBack() == true
                                canGoForward = view?.canGoForward() == true
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                isLoading = false
                                loadProgress = 100
                                url?.let {
                                    currentUrl = it
                                    if (!isAddressFocused) {
                                        addressInput = it.removePrefix("https://").removePrefix("http://")
                                    }
                                }
                                canGoBack = view?.canGoBack() == true
                                canGoForward = view?.canGoForward() == true
                            }
                        }

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                loadProgress = newProgress
                                isLoading = newProgress < 100
                            }

                            // Open target="_blank" links right inside the same in-app WebView
                            override fun onCreateWindow(
                                view: WebView?,
                                isDialog: Boolean,
                                isUserGesture: Boolean,
                                resultMsg: Message?
                            ): Boolean {
                                val hit = view?.hitTestResult
                                val targetUrl = hit?.extra
                                if (!targetUrl.isNullOrBlank() &&
                                    (targetUrl.startsWith("http://") || targetUrl.startsWith("https://"))
                                ) {
                                    view.loadUrl(targetUrl)
                                    return true
                                }
                                val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                                val tempWebView = WebView(ctx).apply {
                                    webViewClient = object : WebViewClient() {
                                        override fun shouldOverrideUrlLoading(v: WebView?, req: WebResourceRequest?): Boolean {
                                            val target = req?.url?.toString()
                                            if (!target.isNullOrBlank()) {
                                                val resolved = resolveInAppUrl(req.url)
                                                if (resolved == null) {
                                                    view?.loadUrl(target)
                                                } else if (resolved.isNotEmpty()) {
                                                    view?.loadUrl(resolved)
                                                }
                                            }
                                            v?.destroy()
                                            return true
                                        }
                                    }
                                }
                                transport.webView = tempWebView
                                resultMsg.sendToTarget()
                                return true
                            }

                            // Support fullscreen YouTube & HTML5 video playback inside the app
                            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                                if (fullscreenVideoView != null) {
                                    callback?.onCustomViewHidden()
                                    return
                                }
                                fullscreenVideoView = view
                                fullscreenCallback = callback
                            }

                            override fun onHideCustomView() {
                                fullscreenVideoView = null
                                fullscreenCallback = null
                            }
                        }

                        webViewRef = this
                        loadUrl(initialUrl)
                    }
                },
                update = { wv ->
                    wv.setBackgroundColor(
                        if (isDarkSurface) android.graphics.Color.parseColor("#121214")
                        else android.graphics.Color.WHITE
                    )
                }
            )
        }

        // Floating download progress / result banner
        if (isDownloading || downloadBanner != null) {
            val isError = downloadBanner?.first == true
            val bannerText = if (isDownloading) {
                if (isAr) "جارٍ تنزيل الوسائط…" else "Downloading media…"
            } else {
                downloadBanner?.second.orEmpty()
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .widthIn(max = 520.dp)
                    .glassSurface(
                        shape = RoundedCornerShape(16.dp),
                        elevation = 10.dp,
                        topAlpha = 0.92f,
                        bottomAlpha = 0.78f
                    )
                    .testTag("browser_download_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isDownloading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                            contentDescription = if (isError) {
                                if (isAr) "تعذّر التنزيل" else "Download error"
                            } else {
                                if (isAr) "اكتمل التنزيل" else "Download complete"
                            },
                            tint = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = bannerText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (!isDownloading) {
                        IconButton(
                            onClick = { downloadBanner = null },
                            modifier = Modifier.testTag("dismiss_download_banner_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = if (isAr) "إغلاق الإشعار" else "Dismiss notification",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Long-press media / link action dialog
        longPressOptions?.let { (imageUrl, linkUrl, titleLabel) ->
            val preview = imageUrl ?: linkUrl.orEmpty()
            AlertDialog(
                onDismissRequest = { longPressOptions = null },
                containerColor = glassDialogContainerColor(),
                titleContentColor = MaterialTheme.colorScheme.onSurface,
                textContentColor = MaterialTheme.colorScheme.onSurface,
                title = {
                    val localizedTitle = if (isAr) {
                        when (titleLabel) {
                            "Image" -> "صورة"
                            "Image & Link" -> "صورة ورابط"
                            "Link" -> "رابط"
                            else -> titleLabel
                        }
                    } else titleLabel
                    Text(
                        text = if (isAr) "حفظ $localizedTitle" else "Save $titleLabel",
                        style = MaterialTheme.typography.titleMedium
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = shortenUrlLabel(preview),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!imageUrl.isNullOrBlank()) {
                            Button(
                                onClick = {
                                    longPressOptions = null
                                    startDownload(imageUrl)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("long_press_save_image_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Image,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (isAr) "حفظ الصورة" else "Save Image")
                            }
                        }
                        if (!linkUrl.isNullOrBlank()) {
                            OutlinedButton(
                                onClick = {
                                    longPressOptions = null
                                    startDownload(linkUrl)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("long_press_download_link_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (isAr) "تنزيل الرابط" else "Download Link")
                            }
                            TextButton(
                                onClick = {
                                    longPressOptions = null
                                    val resolved = resolveInAppUrl(runCatching { Uri.parse(linkUrl) }.getOrNull())
                                    if (resolved == null) {
                                        webViewRef?.loadUrl(linkUrl)
                                    } else if (resolved.isNotEmpty()) {
                                        webViewRef?.loadUrl(resolved)
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("long_press_open_link_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Language,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (isAr) "فتح الرابط في المتصفح" else "Open Link in Browser")
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = { longPressOptions = null },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(strings.actionCancel)
                    }
                }
            )
        }

        // Scanned page media dialog
        if (showPageMediaDialog) {
            AlertDialog(
                onDismissRequest = { showPageMediaDialog = false },
                containerColor = glassDialogContainerColor(),
                titleContentColor = MaterialTheme.colorScheme.onSurface,
                textContentColor = MaterialTheme.colorScheme.onSurface,
                title = {
                    Text(
                        text = if (isAr) "حفظ الوسائط من الصفحة" else "Save Media from Page",
                        style = MaterialTheme.typography.titleMedium
                    )
                },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                showPageMediaDialog = false
                                startDownload(currentUrl)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("download_current_page_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isAr) "تنزيل الصفحة الحالية" else "Download Current Page")
                        }

                        if (scannedMedia.isEmpty()) {
                            Text(
                                text = if (isAr) "لم نعثر على صور أو ملفات PDF أو مقاطع صوت أو فيديو قابلة للتنزيل هنا. يمكنك أيضاً الضغط مطوّلاً على أي صورة أو رابط في الصفحة."
                                else "No downloadable images, PDFs, audio, or videos were detected here. You can also long-press any image or link on the page, or tap a direct download link.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            HorizontalDivider()
                            Text(
                                text = if (isAr) {
                                    when {
                                        scannedMedia.size == 1 -> "عُثر على عنصر واحد"
                                        scannedMedia.size == 2 -> "عُثر على عنصرين"
                                        scannedMedia.size % 100 in 3..10 -> "عُثر على ${scannedMedia.size} عناصر"
                                        scannedMedia.size % 100 in 11..99 -> "عُثر على ${scannedMedia.size} عنصراً"
                                        else -> "عُثر على ${scannedMedia.size} عنصر"
                                    }
                                } else "${scannedMedia.size} item${if (scannedMedia.size == 1) "" else "s"} found",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 300.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                itemsIndexed(scannedMedia) { index, item ->
                                    val icon = when (item.type) {
                                        "IMAGE" -> Icons.Rounded.Image
                                        "VIDEO" -> Icons.Rounded.PlayCircle
                                        "AUDIO" -> Icons.Rounded.AudioFile
                                        else -> Icons.Rounded.Description
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .glassSurface(
                                                shape = RoundedCornerShape(12.dp),
                                                elevation = 2.dp,
                                                topAlpha = 0.76f,
                                                bottomAlpha = 0.58f
                                            )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = item.type,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = item.label,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = item.type,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            TextButton(
                                                onClick = {
                                                    showPageMediaDialog = false
                                                    startDownload(item.url)
                                                },
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("save_media_item_$index")
                                            ) {
                                                Text(strings.actionSave)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = { showPageMediaDialog = false },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(strings.actionClose)
                    }
                }
            )
        }

        // Fullscreen video overlay (for YouTube / HTML5 video player fullscreen mode)
        fullscreenVideoView?.let { customView ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        FrameLayout(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            (customView.parent as? ViewGroup)?.removeView(customView)
                            addView(customView)
                        }
                    }
                )
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    IconButton(onClick = { exitFullscreenVideo() }) {
                        Icon(
                            imageVector = Icons.Rounded.FullscreenExit,
                            contentDescription = if (isAr) "إنهاء ملء الشاشة" else "Exit fullscreen video",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}
