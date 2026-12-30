package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.provider.MediaStore
import android.util.Base64
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.example.ui.components.glassDialogContainerColor
import com.example.ui.components.glassSurface
import com.example.ui.i18n.LocalAppStrings
import com.example.util.BrowserDownloadHelper
import com.example.util.BrowserDownloadResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONTokener
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Custom rounded eye icon with a crisp 4-point glitter star nestled at its upper corner.
 */
@Composable
fun EyeSparkleIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(24.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = (w * 0.085f).coerceAtLeast(1.4f)

        val eyeLeft = w * 0.09f
        val eyeRight = w * 0.86f
        val eyeMidY = h * 0.56f
        val eyeSpanY = h * 0.28f
        val eyeCx = (eyeLeft + eyeRight) * 0.5f

        val eyePath = Path().apply {
            moveTo(eyeLeft, eyeMidY)
            cubicTo(
                eyeLeft + (eyeRight - eyeLeft) * 0.20f, eyeMidY - eyeSpanY * 1.15f,
                eyeRight - (eyeRight - eyeLeft) * 0.20f, eyeMidY - eyeSpanY * 1.15f,
                eyeRight, eyeMidY
            )
            cubicTo(
                eyeRight - (eyeRight - eyeLeft) * 0.20f, eyeMidY + eyeSpanY * 1.15f,
                eyeLeft + (eyeRight - eyeLeft) * 0.20f, eyeMidY + eyeSpanY * 1.15f,
                eyeLeft, eyeMidY
            )
            close()
        }
        drawPath(
            path = eyePath,
            color = tint,
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        drawCircle(
            color = tint,
            radius = w * 0.145f,
            center = Offset(eyeCx, eyeMidY),
            style = Stroke(width = strokeW)
        )
        drawCircle(
            color = tint,
            radius = w * 0.06f,
            center = Offset(eyeCx, eyeMidY)
        )

        val starCx = w * 0.80f
        val starCy = h * 0.22f
        val outerR = w * 0.18f
        val innerR = outerR * 0.30f
        val starPath = Path().apply {
            moveTo(starCx, starCy - outerR)
            quadraticTo(starCx + innerR, starCy - innerR, starCx + outerR, starCy)
            quadraticTo(starCx + innerR, starCy + innerR, starCx, starCy + outerR)
            quadraticTo(starCx - innerR, starCy + innerR, starCx - outerR, starCy)
            quadraticTo(starCx - innerR, starCy - innerR, starCx, starCy - outerR)
            close()
        }
        drawPath(path = starPath, color = tint)
    }
}

internal enum class LensHandle {
    NONE,
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
    LEFT,
    RIGHT,
    TOP,
    BOTTOM,
    MOVE
}

private const val MIN_LENS_FRAC = 0.10f
private const val LENS_UPLOAD_BASE_URL = "https://lens.google.com/"
private const val LENS_UPLOAD_ENDPOINT = "https://lens.google.com/v3/upload"

internal fun clampLensRect(raw: NormalizedCropRect): NormalizedCropRect {
    var l = raw.left.coerceIn(0f, 1f - MIN_LENS_FRAC)
    var t = raw.top.coerceIn(0f, 1f - MIN_LENS_FRAC)
    var r = raw.right.coerceIn(l + MIN_LENS_FRAC, 1f)
    var b = raw.bottom.coerceIn(t + MIN_LENS_FRAC, 1f)
    if (r - l < MIN_LENS_FRAC) l = (r - MIN_LENS_FRAC).coerceAtLeast(0f)
    if (b - t < MIN_LENS_FRAC) t = (b - MIN_LENS_FRAC).coerceAtLeast(0f)
    return NormalizedCropRect(l, t, r, b)
}

internal fun hitTestLensHandle(
    pos: Offset,
    frame: Rect,
    cornerRadiusPx: Float,
    edgeSlopPx: Float
): LensHandle {
    if (hypot(pos.x - frame.left, pos.y - frame.top) <= cornerRadiusPx) return LensHandle.TOP_LEFT
    if (hypot(pos.x - frame.right, pos.y - frame.top) <= cornerRadiusPx) return LensHandle.TOP_RIGHT
    if (hypot(pos.x - frame.left, pos.y - frame.bottom) <= cornerRadiusPx) return LensHandle.BOTTOM_LEFT
    if (hypot(pos.x - frame.right, pos.y - frame.bottom) <= cornerRadiusPx) return LensHandle.BOTTOM_RIGHT

    val inY = pos.y >= frame.top - edgeSlopPx && pos.y <= frame.bottom + edgeSlopPx
    val inX = pos.x >= frame.left - edgeSlopPx && pos.x <= frame.right + edgeSlopPx
    if (inY && abs(pos.x - frame.left) <= edgeSlopPx) return LensHandle.LEFT
    if (inY && abs(pos.x - frame.right) <= edgeSlopPx) return LensHandle.RIGHT
    if (inX && abs(pos.y - frame.top) <= edgeSlopPx) return LensHandle.TOP
    if (inX && abs(pos.y - frame.bottom) <= edgeSlopPx) return LensHandle.BOTTOM

    return if (frame.contains(pos)) LensHandle.MOVE else LensHandle.NONE
}

internal fun applyLensDrag(
    current: NormalizedCropRect,
    handle: LensHandle,
    deltaNormX: Float,
    deltaNormY: Float
): NormalizedCropRect {
    return when (handle) {
        LensHandle.NONE -> current
        LensHandle.MOVE -> {
            val w = current.right - current.left
            val h = current.bottom - current.top
            val newL = (current.left + deltaNormX).coerceIn(0f, (1f - w).coerceAtLeast(0f))
            val newT = (current.top + deltaNormY).coerceIn(0f, (1f - h).coerceAtLeast(0f))
            NormalizedCropRect(newL, newT, newL + w, newT + h)
        }
        LensHandle.TOP_LEFT -> NormalizedCropRect(
            left = (current.left + deltaNormX).coerceIn(0f, current.right - MIN_LENS_FRAC),
            top = (current.top + deltaNormY).coerceIn(0f, current.bottom - MIN_LENS_FRAC),
            right = current.right,
            bottom = current.bottom
        )
        LensHandle.TOP_RIGHT -> NormalizedCropRect(
            left = current.left,
            top = (current.top + deltaNormY).coerceIn(0f, current.bottom - MIN_LENS_FRAC),
            right = (current.right + deltaNormX).coerceIn(current.left + MIN_LENS_FRAC, 1f),
            bottom = current.bottom
        )
        LensHandle.BOTTOM_LEFT -> NormalizedCropRect(
            left = (current.left + deltaNormX).coerceIn(0f, current.right - MIN_LENS_FRAC),
            top = current.top,
            right = current.right,
            bottom = (current.bottom + deltaNormY).coerceIn(current.top + MIN_LENS_FRAC, 1f)
        )
        LensHandle.BOTTOM_RIGHT -> NormalizedCropRect(
            left = current.left,
            top = current.top,
            right = (current.right + deltaNormX).coerceIn(current.left + MIN_LENS_FRAC, 1f),
            bottom = (current.bottom + deltaNormY).coerceIn(current.top + MIN_LENS_FRAC, 1f)
        )
        LensHandle.LEFT -> current.copy(
            left = (current.left + deltaNormX).coerceIn(0f, current.right - MIN_LENS_FRAC)
        )
        LensHandle.RIGHT -> current.copy(
            right = (current.right + deltaNormX).coerceIn(current.left + MIN_LENS_FRAC, 1f)
        )
        LensHandle.TOP -> current.copy(
            top = (current.top + deltaNormY).coerceIn(0f, current.bottom - MIN_LENS_FRAC)
        )
        LensHandle.BOTTOM -> current.copy(
            bottom = (current.bottom + deltaNormY).coerceIn(current.top + MIN_LENS_FRAC, 1f)
        )
    }
}

/**
 * Generates an auto-submitting multipart/form-data HTML page that uploads the cropped
 * JPEG straight to Google Lens (https://lens.google.com/v3/upload) inside the in-app WebView.
 */
internal fun buildGoogleLensUploadHtml(
    base64Jpeg: String,
    langCode: String,
    isDark: Boolean,
    loadingLabel: String
): String {
    val safeLang = if (langCode.equals("ar", ignoreCase = true)) "ar" else "en"
    val bgHex = if (isDark) "#121216" else "#F8F9FA"
    val fgHex = if (isDark) "#E8EAED" else "#202124"
    val safeLabel = loadingLabel
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
    val sanitizedB64 = base64Jpeg.replace("\n", "").replace("\r", "").replace("\"", "")
    return """
        <!DOCTYPE html>
        <html lang="$safeLang">
        <head>
          <meta charset="utf-8" />
          <meta name="viewport" content="width=device-width,initial-scale=1.0" />
          <style>
            body {
              margin: 0; height: 100vh; display: flex; align-items: center; justify-content: center;
              background: $bgHex; color: $fgHex; font-family: -apple-system, Roboto, sans-serif;
              flex-direction: column; gap: 12px; font-size: 14px;
            }
            .spinner {
              width: 28px; height: 28px; border: 3px solid rgba(128,128,128,0.28);
              border-top-color: #4285F4; border-radius: 50%; animation: spin 0.8s linear infinite;
            }
            @keyframes spin { to { transform: rotate(360deg); } }
          </style>
        </head>
        <body>
          <div class="spinner"></div>
          <div>$safeLabel</div>
          <form id="lensForm" action="$LENS_UPLOAD_ENDPOINT?hl=$safeLang" method="POST" enctype="multipart/form-data" style="display:none;">
            <input id="encodedImageInput" type="file" name="encoded_image" accept="image/jpeg" />
            <input type="hidden" name="image_content" value="" />
          </form>
          <script>
            (function() {
              try {
                var b64 = "$sanitizedB64";
                var bin = atob(b64);
                var bytes = new Uint8Array(bin.length);
                for (var i = 0; i < bin.length; i++) {
                  bytes[i] = bin.charCodeAt(i);
                }
                var file = new File([bytes], "marginalia_lens.jpg", { type: "image/jpeg" });
                var dt = new DataTransfer();
                dt.items.add(file);
                document.getElementById("encodedImageInput").files = dt.files;
                document.getElementById("lensForm").submit();
              } catch (e) {
                window.location.replace("https://lens.google.com/?hl=$safeLang");
              }
            })();
          </script>
        </body>
        </html>
    """.trimIndent()
}

private fun isLensNetworkConnected(context: Context): Boolean {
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

private fun resolveLensInAppUrl(uri: Uri?): String? {
    if (uri == null) return null
    val scheme = uri.scheme?.lowercase().orEmpty()
    val raw = uri.toString()
    if (scheme == "http" || scheme == "https") return null
    if (scheme == "intent") {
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
            val hostAndPath = raw.substringAfter("intent://").substringBefore("#Intent")
            if (hostAndPath.contains('.')) return "https://$hostAndPath"
        }
        return ""
    }
    return ""
}

private fun encodeBitmapForLens(bitmap: Bitmap): String? = runCatching {
    val safeSrc = if (bitmap.config == Bitmap.Config.HARDWARE) {
        bitmap.copy(Bitmap.Config.ARGB_8888, false) ?: bitmap
    } else bitmap
    val maxSide = maxOf(safeSrc.width, safeSrc.height)
    val scaled = if (maxSide > 1200) {
        val factor = 1200f / maxSide.toFloat()
        val outW = (safeSrc.width * factor).roundToInt().coerceAtLeast(1)
        val outH = (safeSrc.height * factor).roundToInt().coerceAtLeast(1)
        Bitmap.createScaledBitmap(safeSrc, outW, outH, true)
    } else {
        safeSrc
    }
    ByteArrayOutputStream().use { baos ->
        scaled.compress(Bitmap.CompressFormat.JPEG, 86, baos)
        Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
    }
}.getOrNull()

private fun defaultLensCrop(): NormalizedCropRect = NormalizedCropRect(0.14f, 0.20f, 0.86f, 0.62f)

private data class LensUploadPayload(
    val uploadId: Int,
    val base64Jpeg: String,
    val thumbnail: Bitmap
)

private data class LensPageImageItem(
    val url: String,
    val label: String
)

internal fun buildLensImageFileName(bookTitle: String, pageNumber: Int, timestampMs: Long): String {
    val cleanTitle = bookTitle
        .replace(Regex("[^A-Za-z0-9\\u0600-\\u06FF]+"), "_")
        .trim('_')
        .take(32)
        .ifBlank { "Marginalia" }
    return "Lens_${cleanTitle}_p${pageNumber}_${timestampMs}.png"
}

private suspend fun saveLensBitmapToGallery(
    context: Context,
    bitmap: Bitmap,
    bookTitle: String,
    pageNumber: Int
): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
        val safeBmp = if (bitmap.config == Bitmap.Config.HARDWARE) {
            bitmap.copy(Bitmap.Config.ARGB_8888, false) ?: bitmap
        } else bitmap
        val fileName = buildLensImageFileName(bookTitle, pageNumber, System.currentTimeMillis())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Marginalia")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Could not create MediaStore entry")
            resolver.openOutputStream(uri)?.use { out ->
                if (!safeBmp.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                    throw IllegalStateException("Failed to encode image")
                }
            } ?: throw IllegalStateException("Could not open MediaStore stream")
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            "Pictures/Marginalia/$fileName"
        } else {
            val dir = File(
                context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir,
                "Marginalia"
            ).apply { mkdirs() }
            val file = File(dir, fileName)
            FileOutputStream(file).use { out ->
                if (!safeBmp.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                    throw IllegalStateException("Failed to encode image")
                }
            }
            file.absolutePath
        }
    }
}

private fun shortenLensUrlLabel(rawUrl: String): String {
    if (rawUrl.startsWith("data:", ignoreCase = true)) return "Embedded image"
    val path = runCatching { Uri.parse(rawUrl).lastPathSegment }.getOrNull()
    if (!path.isNullOrBlank()) return path.take(44)
    return rawUrl.removePrefix("https://").removePrefix("http://").take(44)
}

@Composable
fun ReaderLensOverlay(
    sourceBitmap: Bitmap,
    highResSource: SnippetHighResSource?,
    initialCropRect: NormalizedCropRect?,
    bookTitle: String,
    pageNumber: Int,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    val safeSourceImage = remember(sourceBitmap) { sourceBitmap.asImageBitmap() }
    var cropRect by remember { mutableStateOf(clampLensRect(initialCropRect ?: defaultLensCrop())) }
    var lastScannedRect by remember { mutableStateOf<NormalizedCropRect?>(null) }
    var activeHandle by remember { mutableStateOf(LensHandle.NONE) }

    var isPreparingImage by remember { mutableStateOf(false) }
    var uploadPayload by remember { mutableStateOf<LensUploadPayload?>(null) }
    var uploadCounter by remember { mutableIntStateOf(0) }
    var isSheetVisible by remember { mutableStateOf(false) }
    var isSheetExpanded by remember { mutableStateOf(false) }
    var webErrorMessage by remember { mutableStateOf<String?>(null) }

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var webLoading by remember { mutableStateOf(false) }
    var webProgress by remember { mutableIntStateOf(0) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var isSavingCrop by remember { mutableStateOf(false) }
    var isDownloadingImage by remember { mutableStateOf(false) }
    var downloadBanner by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var longPressImageOption by remember { mutableStateOf<Pair<String?, String?>?>(null) }
    var showImagePickerDialog by remember { mutableStateOf(false) }
    var scannedPageImages by remember { mutableStateOf<List<LensPageImageItem>>(emptyList()) }

    LaunchedEffect(downloadBanner) {
        val current = downloadBanner ?: return@LaunchedEffect
        if (!current.first) {
            delay(3800)
            if (downloadBanner == current) downloadBanner = null
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "lens_scan")
    val scanSweep by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "lens_sweep"
    )
    val shimmerAlpha by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "lens_sparkle"
    )

    suspend fun extractCropBitmap(rect: NormalizedCropRect, maxLongEdge: Float = 1280f): Bitmap? = withContext(Dispatchers.IO) {
        val safeRect = clampLensRect(rect)
        if (highResSource != null) {
            val baseW = sourceBitmap.width.coerceAtLeast(1)
            val baseH = sourceBitmap.height.coerceAtLeast(1)
            val rawW = ((safeRect.right - safeRect.left) * baseW).coerceAtLeast(1f)
            val rawH = ((safeRect.bottom - safeRect.top) * baseH).coerceAtLeast(1f)
            val aspect = rawW / rawH
            val outW: Int
            val outH: Int
            if (aspect >= 1f) {
                outW = maxLongEdge.roundToInt()
                outH = (maxLongEdge / aspect).roundToInt().coerceAtLeast(32)
            } else {
                outH = maxLongEdge.roundToInt()
                outW = (maxLongEdge * aspect).roundToInt().coerceAtLeast(32)
            }
            val hi = renderHiResSnippetRegion(highResSource, safeRect, outW, outH)
            if (hi != null) return@withContext hi
        }
        runCatching {
            val sw = if (sourceBitmap.config == Bitmap.Config.HARDWARE) {
                sourceBitmap.copy(Bitmap.Config.ARGB_8888, false) ?: sourceBitmap
            } else sourceBitmap
            val l = (safeRect.left * sw.width).roundToInt().coerceIn(0, (sw.width - 1).coerceAtLeast(0))
            val t = (safeRect.top * sw.height).roundToInt().coerceIn(0, (sw.height - 1).coerceAtLeast(0))
            val r = (safeRect.right * sw.width).roundToInt().coerceIn(l + 1, sw.width.coerceAtLeast(1))
            val b = (safeRect.bottom * sw.height).roundToInt().coerceIn(t + 1, sw.height.coerceAtLeast(1))
            Bitmap.createBitmap(sw, l, t, r - l, b - t)
        }.getOrNull()
    }

    fun saveSelectedCrop() {
        if (isSavingCrop) return
        val targetRect = clampLensRect(cropRect)
        isSavingCrop = true
        scope.launch {
            val hiBmp = extractCropBitmap(targetRect, maxLongEdge = 2400f)
            if (hiBmp == null) {
                isSavingCrop = false
                Toast.makeText(context, strings.snippetSaveFailedMessage, Toast.LENGTH_SHORT).show()
                return@launch
            }
            val saved = saveLensBitmapToGallery(context, hiBmp, bookTitle, pageNumber)
            isSavingCrop = false
            saved.fold(
                onSuccess = {
                    Toast.makeText(context, strings.lensSavedToast, Toast.LENGTH_SHORT).show()
                },
                onFailure = { err ->
                    Toast.makeText(
                        context,
                        err.localizedMessage ?: strings.snippetSaveFailedMessage,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            )
        }
    }

    fun startLensImageDownload(
        url: String,
        userAgent: String? = webViewRef?.settings?.userAgentString,
        contentDisposition: String? = null,
        mimeType: String? = null
    ) {
        if (url.isBlank() || isDownloadingImage) return
        isDownloadingImage = true
        downloadBanner = null
        val referer = webViewRef?.url?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
        scope.launch {
            val result = BrowserDownloadHelper.downloadMedia(
                context = context,
                url = url,
                userAgent = userAgent,
                contentDisposition = contentDisposition,
                mimeTypeHint = mimeType,
                referer = referer
            )
            isDownloadingImage = false
            downloadBanner = when (result) {
                is BrowserDownloadResult.Success -> false to "${strings.lensSavedToast}"
                is BrowserDownloadResult.Error -> true to result.message
            }
        }
    }

    fun scanImagesFromLensPage() {
        val wv = webViewRef
        if (wv == null) {
            scannedPageImages = emptyList()
            showImagePickerDialog = true
            return
        }
        val script = """
            (function() {
              var seen = {};
              var items = [];
              var imgs = document.querySelectorAll('img');
              for (var i = 0; i < imgs.length && items.length < 40; i++) {
                var img = imgs[i];
                var rect = img.getBoundingClientRect ? img.getBoundingClientRect() : { width: 0, height: 0 };
                var w = Math.max(img.naturalWidth || 0, rect.width || 0);
                var h = Math.max(img.naturalHeight || 0, rect.height || 0);
                if (w > 0 && h > 0 && (w < 64 || h < 64)) continue;
                var src = (img.currentSrc || img.getAttribute('data-src') || img.src || '').trim();
                if (!src || seen[src]) continue;
                if (src.indexOf('http://') !== 0 && src.indexOf('https://') !== 0 && src.indexOf('data:image/') !== 0) continue;
                seen[src] = true;
                var alt = (img.alt || '').trim();
                if (!alt) {
                  alt = src.indexOf('data:image/') === 0 ? 'Matched image' : ('Image ' + (items.length + 1));
                }
                items.push({ url: src, label: alt.slice(0, 60) });
              }
              return JSON.stringify(items);
            })();
        """.trimIndent()
        wv.evaluateJavascript(script) { raw ->
            val parsed = runCatching {
                val jsonText = if (!raw.isNullOrBlank() && raw != "null") {
                    if (raw.startsWith("\"")) JSONTokener(raw).nextValue() as? String ?: "[]" else raw
                } else "[]"
                val arr = JSONArray(jsonText)
                buildList {
                    for (idx in 0 until arr.length()) {
                        val obj = arr.optJSONObject(idx) ?: continue
                        val url = obj.optString("url")
                        if (url.isNotBlank()) {
                            add(
                                LensPageImageItem(
                                    url = url,
                                    label = obj.optString("label").ifBlank { shortenLensUrlLabel(url) }
                                )
                            )
                        }
                    }
                }
            }.getOrDefault(emptyList())
            scannedPageImages = parsed
            showImagePickerDialog = true
        }
    }

    fun triggerGoogleLensScan() {
        val targetRect = clampLensRect(cropRect)
        lastScannedRect = targetRect
        isSheetVisible = true
        isSheetExpanded = true
        webErrorMessage = null

        if (!isLensNetworkConnected(context)) {
            isPreparingImage = false
            webLoading = false
            webErrorMessage = strings.lensOfflineError
            return
        }

        isPreparingImage = true
        webLoading = true
        webProgress = 12
        scope.launch {
            val cropped = extractCropBitmap(targetRect)
            val b64 = cropped?.let { bmp ->
                withContext(Dispatchers.Default) { encodeBitmapForLens(bmp) }
            }
            isPreparingImage = false
            if (cropped == null || b64.isNullOrBlank()) {
                webLoading = false
                webErrorMessage = strings.snippetSaveFailedMessage
                return@launch
            }
            val nextId = uploadCounter + 1
            uploadCounter = nextId
            uploadPayload = LensUploadPayload(
                uploadId = nextId,
                base64Jpeg = b64,
                thumbnail = cropped
            )
        }
    }

    BackHandler {
        when {
            isSheetVisible && webViewRef?.canGoBack() == true -> webViewRef?.goBack()
            isSheetExpanded -> isSheetExpanded = false
            isSheetVisible -> isSheetVisible = false
            else -> onDismiss()
        }
    }

    val hasCropChangedSinceScan = lastScannedRect != null && (
        abs(cropRect.left - lastScannedRect!!.left) > 0.015f ||
            abs(cropRect.top - lastScannedRect!!.top) > 0.015f ||
            abs(cropRect.right - lastScannedRect!!.right) > 0.015f ||
            abs(cropRect.bottom - lastScannedRect!!.bottom) > 0.015f
        )

    val isAnimatingScan = isPreparingImage || (webLoading && webProgress < 85 && isSheetVisible)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0C10))
            .zIndex(95f)
            .testTag("reader_lens_overlay")
    ) {
        // Resizable Lens grid canvas area (always kept LTR for exact coordinate geometry)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(
                        top = 64.dp,
                        bottom = if (isSheetVisible && !isSheetExpanded) 300.dp else 92.dp,
                        start = 14.dp,
                        end = 14.dp
                    )
            ) {
                val availW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                val availH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                val imgAspect = sourceBitmap.width.toFloat().coerceAtLeast(1f) /
                    sourceBitmap.height.toFloat().coerceAtLeast(1f)
                val boxAspect = availW / availH
                val drawnW: Float
                val drawnH: Float
                if (imgAspect > boxAspect) {
                    drawnW = availW
                    drawnH = availW / imgAspect
                } else {
                    drawnH = availH
                    drawnW = availH * imgAspect
                }
                val imgLeft = (availW - drawnW) * 0.5f
                val imgTop = (availH - drawnH) * 0.5f
                val imgRect = Rect(imgLeft, imgTop, imgLeft + drawnW, imgTop + drawnH)

                val cornerHitPx = with(density) { 40.dp.toPx() }
                val edgeHitPx = with(density) { 26.dp.toPx() }
                val currentCrop by rememberUpdatedState(cropRect)
                val primaryGlow = MaterialTheme.colorScheme.primary

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(imgRect.left, imgRect.top, imgRect.width, imgRect.height) {
                            detectDragGestures(
                                onDragStart = { startOffset ->
                                    val c = currentCrop
                                    val frame = Rect(
                                        left = imgRect.left + c.left * imgRect.width,
                                        top = imgRect.top + c.top * imgRect.height,
                                        right = imgRect.left + c.right * imgRect.width,
                                        bottom = imgRect.top + c.bottom * imgRect.height
                                    )
                                    activeHandle = hitTestLensHandle(startOffset, frame, cornerHitPx, edgeHitPx)
                                },
                                onDragEnd = { activeHandle = LensHandle.NONE },
                                onDragCancel = { activeHandle = LensHandle.NONE },
                                onDrag = { change, dragAmount ->
                                    if (activeHandle != LensHandle.NONE) {
                                        change.consume()
                                        val dx = dragAmount.x / imgRect.width.coerceAtLeast(1f)
                                        val dy = dragAmount.y / imgRect.height.coerceAtLeast(1f)
                                        cropRect = applyLensDrag(currentCrop, activeHandle, dx, dy)
                                    }
                                }
                            )
                        }
                        .testTag("lens_grid_canvas")
                ) {
                    drawImage(
                        image = safeSourceImage,
                        dstOffset = IntOffset(imgRect.left.roundToInt(), imgRect.top.roundToInt()),
                        dstSize = IntSize(imgRect.width.roundToInt().coerceAtLeast(1), imgRect.height.roundToInt().coerceAtLeast(1)),
                        filterQuality = FilterQuality.High
                    )

                    val frame = Rect(
                        left = imgRect.left + cropRect.left * imgRect.width,
                        top = imgRect.top + cropRect.top * imgRect.height,
                        right = imgRect.left + cropRect.right * imgRect.width,
                        bottom = imgRect.top + cropRect.bottom * imgRect.height
                    )
                    val cornerR = CornerRadius(18.dp.toPx(), 18.dp.toPx())

                    val scrimPath = Path().apply {
                        fillType = PathFillType.EvenOdd
                        addRect(imgRect)
                        addRoundRect(RoundRect(frame, cornerR))
                    }
                    drawPath(scrimPath, color = Color.Black.copy(alpha = 0.56f))

                    // Subtle 3x3 Lens grid lines
                    val gridAlpha = if (isAnimatingScan) 0.48f else 0.30f
                    val thirdW = frame.width / 3f
                    val thirdH = frame.height / 3f
                    for (i in 1..2) {
                        val vx = frame.left + thirdW * i
                        drawLine(
                            color = Color.White.copy(alpha = gridAlpha),
                            start = Offset(vx, frame.top + 8f),
                            end = Offset(vx, frame.bottom - 8f),
                            strokeWidth = 1.dp.toPx()
                        )
                        val hy = frame.top + thirdH * i
                        drawLine(
                            color = Color.White.copy(alpha = gridAlpha),
                            start = Offset(frame.left + 8f, hy),
                            end = Offset(frame.right - 8f, hy),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    drawRoundRect(
                        color = if (isAnimatingScan) primaryGlow.copy(alpha = 0.85f)
                        else Color.White.copy(alpha = 0.55f),
                        topLeft = Offset(frame.left, frame.top),
                        size = Size(frame.width, frame.height),
                        cornerRadius = cornerR,
                        style = Stroke(width = 1.25.dp.toPx())
                    )

                    if (isAnimatingScan) {
                        val clip = Path().apply { addRoundRect(RoundRect(frame, cornerR)) }
                        clipPath(clip) {
                            val beamY = frame.top + frame.height * scanSweep
                            val bandH = (frame.height * 0.22f).coerceAtLeast(36f)
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        primaryGlow.copy(alpha = 0.32f),
                                        Color.White.copy(alpha = 0.72f),
                                        primaryGlow.copy(alpha = 0.32f),
                                        Color.Transparent
                                    ),
                                    startY = beamY - bandH * 0.5f,
                                    endY = beamY + bandH * 0.5f
                                ),
                                topLeft = Offset(frame.left, beamY - bandH * 0.5f),
                                size = Size(frame.width, bandH)
                            )
                            val pts = listOf(
                                Offset(frame.left + frame.width * 0.25f, frame.top + frame.height * 0.32f),
                                Offset(frame.left + frame.width * 0.72f, frame.top + frame.height * 0.28f),
                                Offset(frame.left + frame.width * 0.48f, frame.top + frame.height * 0.58f),
                                Offset(frame.left + frame.width * 0.30f, frame.top + frame.height * 0.76f),
                                Offset(frame.left + frame.width * 0.75f, frame.top + frame.height * 0.72f)
                            )
                            pts.forEachIndexed { idx, p ->
                                val a = if (idx % 2 == 0) shimmerAlpha else 1.15f - shimmerAlpha
                                drawCircle(
                                    color = Color.White.copy(alpha = a.coerceIn(0.2f, 0.95f)),
                                    radius = 3.5.dp.toPx(),
                                    center = p
                                )
                            }
                        }
                    }

                    // Bold rounded L-shaped Google Lens corner brackets
                    val bLen = minOf(26.dp.toPx(), frame.width * 0.26f, frame.height * 0.26f)
                    val bStroke = 4.dp.toPx()
                    val brStyle = Stroke(width = bStroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    val arc = 12.dp.toPx().coerceAtMost(bLen * 0.6f)
                    val bracketColor = Color.White

                    drawPath(Path().apply {
                        moveTo(frame.left, frame.top + bLen)
                        lineTo(frame.left, frame.top + arc)
                        quadraticTo(frame.left, frame.top, frame.left + arc, frame.top)
                        lineTo(frame.left + bLen, frame.top)
                    }, bracketColor, style = brStyle)
                    drawPath(Path().apply {
                        moveTo(frame.right - bLen, frame.top)
                        lineTo(frame.right - arc, frame.top)
                        quadraticTo(frame.right, frame.top, frame.right, frame.top + arc)
                        lineTo(frame.right, frame.top + bLen)
                    }, bracketColor, style = brStyle)
                    drawPath(Path().apply {
                        moveTo(frame.left, frame.bottom - bLen)
                        lineTo(frame.left, frame.bottom - arc)
                        quadraticTo(frame.left, frame.bottom, frame.left + arc, frame.bottom)
                        lineTo(frame.left + bLen, frame.bottom)
                    }, bracketColor, style = brStyle)
                    drawPath(Path().apply {
                        moveTo(frame.right - bLen, frame.bottom)
                        lineTo(frame.right - arc, frame.bottom)
                        quadraticTo(frame.right, frame.bottom, frame.right, frame.bottom - arc)
                        lineTo(frame.right, frame.bottom - bLen)
                    }, bracketColor, style = brStyle)

                    // Edge handle pills
                    val pillLen = minOf(22.dp.toPx(), frame.width * 0.22f, frame.height * 0.22f)
                    val pillStroke = 3.dp.toPx()
                    val pillColor = Color.White.copy(alpha = 0.78f)
                    drawLine(pillColor, Offset(frame.center.x - pillLen * 0.5f, frame.top), Offset(frame.center.x + pillLen * 0.5f, frame.top), pillStroke, StrokeCap.Round)
                    drawLine(pillColor, Offset(frame.center.x - pillLen * 0.5f, frame.bottom), Offset(frame.center.x + pillLen * 0.5f, frame.bottom), pillStroke, StrokeCap.Round)
                    drawLine(pillColor, Offset(frame.left, frame.center.y - pillLen * 0.5f), Offset(frame.left, frame.center.y + pillLen * 0.5f), pillStroke, StrokeCap.Round)
                    drawLine(pillColor, Offset(frame.right, frame.center.y - pillLen * 0.5f), Offset(frame.right, frame.center.y + pillLen * 0.5f), pillStroke, StrokeCap.Round)
                }
            }
        }

        // Top floating Lens HUD bar
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("lens_close_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = strings.actionClose,
                    tint = Color.White
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                EyeSparkleIcon(tint = Color.White, modifier = Modifier.size(22.dp))
                Text(
                    text = strings.lensTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.16f),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable { cropRect = NormalizedCropRect(0f, 0f, 1f, 1f) }
                    .testTag("lens_full_page_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CropFree,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = strings.lensFullPage,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }
            IconButton(
                onClick = { cropRect = defaultLensCrop() },
                modifier = Modifier.testTag("lens_reset_frame_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = strings.lensResetFrame,
                    tint = Color.White
                )
            }
        }

        // Bottom Scan button when results sheet is closed
        AnimatedVisibility(
            visible = !isSheetVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = strings.lensSubtitleHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 2
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { saveSelectedCrop() },
                        enabled = !isSavingCrop,
                        shape = CircleShape,
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("lens_save_crop_button")
                    ) {
                        if (isSavingCrop) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.lensSaveCrop,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Button(
                        onClick = { triggerGoogleLensScan() },
                        shape = CircleShape,
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("lens_scan_button")
                    ) {
                        EyeSparkleIcon(
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (lastScannedRect != null && hasCropChangedSinceScan) strings.lensRescanArea else strings.lensScanArea,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Expandable In-App Google Lens Sheet (100% inside the app — zero AI quota!)
        AnimatedVisibility(
            visible = isSheetVisible,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.BottomCenter
            ) {
                val sheetHeight = if (isSheetExpanded) {
                    maxHeight * 0.88f
                } else {
                    (maxHeight * 0.46f).coerceAtLeast(300.dp)
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .height(sheetHeight)
                        .glassSurface(
                            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                            elevation = 16.dp,
                            topAlpha = if (isDark) 0.96f else 0.98f,
                            bottomAlpha = if (isDark) 0.94f else 0.96f
                        )
                        .navigationBarsPadding()
                        .testTag("lens_results_sheet")
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Header row: Thumbnail + Title + Nav Arrows + Expand + Close
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (canGoBack) {
                                IconButton(
                                    onClick = { webViewRef?.goBack() },
                                    modifier = Modifier.testTag("lens_browser_back")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = strings.browserBackCd,
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            if (canGoForward) {
                                IconButton(
                                    onClick = { webViewRef?.goForward() },
                                    modifier = Modifier.testTag("lens_browser_forward")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = strings.browserForwardCd,
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            val thumbBmp = uploadPayload?.thumbnail
                            if (thumbBmp != null) {
                                val thumbImg = remember(thumbBmp) { thumbBmp.asImageBitmap() }
                                Image(
                                    bitmap = thumbImg,
                                    contentDescription = strings.lensTitle,
                                    contentScale = ContentScale.Crop,
                                    filterQuality = FilterQuality.Medium,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(
                                            1.dp,
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                            RoundedCornerShape(8.dp)
                                        )
                                )
                            } else {
                                EyeSparkleIcon(
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Google Lens",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = strings.lensOpenInAppNote,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            IconButton(
                                onClick = { scanImagesFromLensPage() },
                                modifier = Modifier.testTag("lens_save_from_results_button")
                            ) {
                                if (isDownloadingImage) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = strings.lensSaveImageAction,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            if (hasCropChangedSinceScan) {
                                OutlinedButton(
                                    onClick = { triggerGoogleLensScan() },
                                    shape = CircleShape,
                                    modifier = Modifier.testTag("lens_rescan_button")
                                ) {
                                    Text(strings.lensRescanArea, style = MaterialTheme.typography.labelMedium)
                                }
                            } else {
                                IconButton(
                                    onClick = {
                                        if (webErrorMessage != null || uploadPayload == null) {
                                            triggerGoogleLensScan()
                                        } else {
                                            webViewRef?.reload()
                                        }
                                    },
                                    modifier = Modifier.testTag("lens_reload_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = strings.browserReloadCd,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(
                                onClick = { isSheetExpanded = !isSheetExpanded },
                                modifier = Modifier.testTag("lens_toggle_sheet_height")
                            ) {
                                Icon(
                                    imageVector = if (isSheetExpanded) Icons.Rounded.KeyboardArrowDown
                                    else Icons.Rounded.KeyboardArrowUp,
                                    contentDescription = if (isSheetExpanded) strings.lensCollapseSheetCd else strings.lensExpandSheetCd,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { isSheetVisible = false; isSheetExpanded = false },
                                modifier = Modifier.testTag("lens_dismiss_results_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = strings.actionClose,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (webLoading || isPreparingImage) {
                            LinearProgressIndicator(
                                progress = { (webProgress.coerceIn(5, 98)) / 100f },
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth().height(2.5.dp)
                            )
                        } else {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        }

                        val errMsg = webErrorMessage
                        val activePayload = uploadPayload
                        when {
                            errMsg != null -> {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ErrorOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(34.dp)
                                        )
                                        Text(
                                            text = errMsg,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Button(
                                            onClick = { triggerGoogleLensScan() },
                                            shape = CircleShape,
                                            modifier = Modifier.testTag("lens_retry_button")
                                        ) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(strings.lensRetry)
                                        }
                                    }
                                }
                            }
                            isPreparingImage || activePayload == null -> {
                                Box(
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            color = MaterialTheme.colorScheme.primary,
                                            strokeWidth = 3.dp
                                        )
                                        Text(
                                            text = strings.lensScanning,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            else -> {
                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    GoogleLensWebView(
                                        payload = activePayload,
                                        langCode = strings.language.code,
                                        isDark = isDark,
                                        loadingLabel = strings.lensScanning,
                                        onWebViewCreated = { webViewRef = it },
                                        onLoadingChanged = { loading, progress ->
                                            webLoading = loading
                                            webProgress = progress
                                        },
                                        onHistoryChanged = { back, forward ->
                                            canGoBack = back
                                            canGoForward = forward
                                        },
                                        onDownloadRequested = { url, ua, cd, mime ->
                                            startLensImageDownload(url, ua, cd, mime)
                                        },
                                        onLongPressMedia = { imgUrl, linkUrl ->
                                            longPressImageOption = imgUrl to linkUrl
                                        },
                                        onError = { msg -> webErrorMessage = msg },
                                        modifier = Modifier.fillMaxSize()
                                    )

                                    if (isDownloadingImage || downloadBanner != null) {
                                        val isErr = downloadBanner?.first == true
                                        val text = if (isDownloadingImage) strings.lensScanning else downloadBanner?.second.orEmpty()
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (isErr) MaterialTheme.colorScheme.errorContainer
                                            else MaterialTheme.colorScheme.primaryContainer,
                                            shadowElevation = 6.dp,
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                                .testTag("lens_download_banner")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                if (isDownloadingImage) {
                                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                                } else {
                                                    Icon(
                                                        imageVector = if (isErr) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                                                        contentDescription = null,
                                                        tint = if (isErr) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                Text(
                                                    text = text,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (isErr) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                                                    maxLines = 2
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

        // Long-press image save dialog inside Google Lens results
        longPressImageOption?.let { (imageUrl, linkUrl) ->
            AlertDialog(
                onDismissRequest = { longPressImageOption = null },
                containerColor = glassDialogContainerColor(),
                titleContentColor = MaterialTheme.colorScheme.onSurface,
                textContentColor = MaterialTheme.colorScheme.onSurface,
                title = { Text(strings.lensSaveImageAction, style = MaterialTheme.typography.titleMedium) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = shortenLensUrlLabel(imageUrl ?: linkUrl.orEmpty()),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!imageUrl.isNullOrBlank()) {
                            Button(
                                onClick = {
                                    longPressImageOption = null
                                    startLensImageDownload(imageUrl)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("lens_long_press_save_image")
                            ) {
                                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.lensSaveImageAction)
                            }
                        }
                        if (!linkUrl.isNullOrBlank()) {
                            OutlinedButton(
                                onClick = {
                                    longPressImageOption = null
                                    val resolved = resolveLensInAppUrl(runCatching { Uri.parse(linkUrl) }.getOrNull())
                                    if (resolved == null) webViewRef?.loadUrl(linkUrl)
                                    else if (resolved.isNotEmpty()) webViewRef?.loadUrl(resolved)
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Text(if (strings.language.isRtl) "فتح الرابط" else "Open Link")
                            }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { longPressImageOption = null }) {
                        Text(strings.actionClose)
                    }
                }
            )
        }

        // Download picker listing scanned images from the active Google Lens results view
        if (showImagePickerDialog) {
            AlertDialog(
                onDismissRequest = { showImagePickerDialog = false },
                containerColor = glassDialogContainerColor(),
                titleContentColor = MaterialTheme.colorScheme.onSurface,
                textContentColor = MaterialTheme.colorScheme.onSurface,
                title = { Text(strings.lensPickImageTitle, style = MaterialTheme.typography.titleMedium) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                showImagePickerDialog = false
                                saveSelectedCrop()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("lens_picker_save_crop_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("${strings.lensSaveCrop} (${strings.lensTitle})")
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        if (scannedPageImages.isEmpty()) {
                            Text(
                                text = strings.lensNoImagesFound,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                itemsIndexed(scannedPageImages) { idx, item ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                showImagePickerDialog = false
                                                startLensImageDownload(item.url)
                                            }
                                            .testTag("lens_picker_item_$idx")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Image,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = item.label,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.Download,
                                                contentDescription = strings.lensSaveImageAction,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { showImagePickerDialog = false }) {
                        Text(strings.actionClose)
                    }
                }
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun GoogleLensWebView(
    payload: LensUploadPayload,
    langCode: String,
    isDark: Boolean,
    loadingLabel: String,
    onWebViewCreated: (WebView?) -> Unit,
    onLoadingChanged: (Boolean, Int) -> Unit,
    onHistoryChanged: (Boolean, Boolean) -> Unit,
    onDownloadRequested: (String, String?, String?, String?) -> Unit,
    onLongPressMedia: (String?, String?) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var localWebView by remember { mutableStateOf<WebView?>(null) }
    var lastSubmittedId by remember { mutableIntStateOf(-1) }

    fun submitPayload(wv: WebView, item: LensUploadPayload) {
        val html = buildGoogleLensUploadHtml(
            base64Jpeg = item.base64Jpeg,
            langCode = langCode,
            isDark = isDark,
            loadingLabel = loadingLabel
        )
        lastSubmittedId = item.uploadId
        onLoadingChanged(true, 18)
        wv.loadDataWithBaseURL(LENS_UPLOAD_BASE_URL, html, "text/html", "UTF-8", null)
    }

    LaunchedEffect(payload.uploadId, localWebView) {
        val wv = localWebView ?: return@LaunchedEffect
        if (lastSubmittedId != payload.uploadId) {
            submitPayload(wv, payload)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            localWebView?.let { wv ->
                wv.stopLoading()
                wv.loadUrl("about:blank")
                wv.destroy()
            }
            localWebView = null
            onWebViewCreated(null)
        }
    }

    AndroidView(
        modifier = modifier.testTag("lens_google_webview"),
        factory = { ctx ->
            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setBackgroundColor(
                    if (isDark) android.graphics.Color.parseColor("#121216")
                    else android.graphics.Color.parseColor("#F8F9FA")
                )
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
                    // Strip "; wv" so Google serves the full interactive Google Lens web results page
                    userAgentString = userAgentString.replace("; wv", "")
                }

                val wv = this
                CookieManager.getInstance().apply {
                    setAcceptCookie(true)
                    setAcceptThirdPartyCookies(wv, true)
                }

                setDownloadListener { url, ua, contentDisposition, mimeType, _ ->
                    onDownloadRequested(url, ua, contentDisposition, mimeType)
                }

                isLongClickable = true
                setOnLongClickListener { view ->
                    val webView = view as? WebView ?: return@setOnLongClickListener false
                    val result = webView.hitTestResult
                    val extra = result.extra
                    when (result.type) {
                        WebView.HitTestResult.IMAGE_TYPE -> {
                            if (!extra.isNullOrBlank()) {
                                onLongPressMedia(extra, null)
                                true
                            } else false
                        }
                        WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE -> {
                            val handler = Handler(Looper.getMainLooper()) { message ->
                                val linkUrl = message.data?.getString("url")?.takeIf { it.isNotBlank() }
                                val imgUrl = message.data?.getString("src")?.takeIf { it.isNotBlank() } ?: extra
                                if (!imgUrl.isNullOrBlank() || !linkUrl.isNullOrBlank()) {
                                    onLongPressMedia(imgUrl, linkUrl)
                                }
                                true
                            }
                            webView.requestFocusNodeHref(handler.obtainMessage())
                            true
                        }
                        else -> false
                    }
                }

                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        val resolved = resolveLensInAppUrl(request?.url)
                        return when {
                            resolved == null -> false
                            resolved.isEmpty() -> true
                            else -> {
                                view?.loadUrl(resolved)
                                true
                            }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                        val uri = url?.let { runCatching { Uri.parse(it) }.getOrNull() }
                        val resolved = resolveLensInAppUrl(uri)
                        return when {
                            resolved == null -> false
                            resolved.isEmpty() -> true
                            else -> {
                                view?.loadUrl(resolved)
                                true
                            }
                        }
                    }

                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                        onLoadingChanged(true, view?.progress ?: 20)
                        onHistoryChanged(view?.canGoBack() == true, view?.canGoForward() == true)
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        onLoadingChanged(false, 100)
                        onHistoryChanged(view?.canGoBack() == true, view?.canGoForward() == true)
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?
                    ) {
                        if (request?.isForMainFrame == true) {
                            onLoadingChanged(false, 0)
                            val desc = error?.description?.toString()?.takeIf { it.isNotBlank() }
                                ?: "Unable to reach Google Lens right now."
                            onError(desc)
                        }
                    }
                }

                webChromeClient = object : WebChromeClient() {
                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                        onLoadingChanged(newProgress < 100, newProgress)
                    }

                    override fun onCreateWindow(
                        view: WebView?,
                        isDialog: Boolean,
                        isUserGesture: Boolean,
                        resultMsg: Message?
                    ): Boolean {
                        val targetUrl = view?.hitTestResult?.extra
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
                                        val resolved = resolveLensInAppUrl(req.url)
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
                }

                localWebView = this
                onWebViewCreated(this)
                submitPayload(this, payload)
            }
        }
    )
}
