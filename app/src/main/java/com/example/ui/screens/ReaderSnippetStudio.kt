package com.example.ui.screens

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.text.TextUtils
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoFixOff
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas as ComposeCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.AnnotationPalettes
import com.example.data.model.DrawingStroke
import com.example.data.model.StrokePoint
import com.example.reader.ActiveBookDocument
import com.example.ui.components.rememberCoverBitmap
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.PlayfairDisplayFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class SnippetToolMode {
    CROP,
    PEN,
    HIGHLIGHTER,
    ERASER
}

enum class SnippetAttributionBarTheme {
    NONE,
    WHITE,
    BLACK
}

data class NormalizedCropRect(
    val left: Float = 0.08f,
    val top: Float = 0.14f,
    val right: Float = 0.92f,
    val bottom: Float = 0.86f
)

data class SnippetPixelRect(
    val left: Int,
    val top: Int,
    val width: Int,
    val height: Int
)

internal data class HiResLiveTileRequest(
    val normRect: NormalizedCropRect,
    val outWidth: Int,
    val outHeight: Int
)

sealed class SnippetHighResSource(
    open val pageStrokes: List<DrawingStroke> = emptyList()
) {
    data class PdfPage(
        val document: ActiveBookDocument,
        val pageIndex: Int,
        val colorMatrix: FloatArray? = null,
        val isNightMode: Boolean = false,
        val warmNightTint: Float = 0f,
        override val pageStrokes: List<DrawingStroke> = emptyList()
    ) : SnippetHighResSource(pageStrokes)

    data class ImagePage(
        val fullResBitmap: Bitmap,
        val colorMatrix: FloatArray? = null,
        val isNightMode: Boolean = false,
        val warmNightTint: Float = 0f,
        override val pageStrokes: List<DrawingStroke> = emptyList()
    ) : SnippetHighResSource(pageStrokes)

    class ReflowableTextPage(
        val chapterLabel: String?,
        val bodyAnnotatedText: AnnotatedString,
        val bodyStyle: TextStyle,
        val chromeStyle: TextStyle,
        val chromeGapPx: Float,
        val paperBgArgb: Int,
        val warmNightTint: Float,
        val viewportWidthPx: Int,
        val viewportHeightPx: Int,
        val topPadPx: Float,
        val bottomPadPx: Float,
        val marginHorizontalPx: Float,
        val maxColumnWidthPx: Float,
        val scrollOffsetPx: Float,
        val screenDensity: Float,
        val fontScale: Float,
        val fontFamilyResolver: FontFamily.Resolver,
        override val pageStrokes: List<DrawingStroke> = emptyList()
    ) : SnippetHighResSource(pageStrokes) {
        @Volatile
        private var measuredChromeLayout: TextLayoutResult? = null

        @Volatile
        private var measuredBodyLayout: TextLayoutResult? = null

        private val measureLock = Any()

        internal fun ensureMeasured(): Pair<TextLayoutResult?, TextLayoutResult> {
            val existingBody = measuredBodyLayout
            if (existingBody != null) return measuredChromeLayout to existingBody
            synchronized(measureLock) {
                val again = measuredBodyLayout
                if (again != null) return measuredChromeLayout to again
                val colW = (viewportWidthPx - marginHorizontalPx * 2f)
                    .coerceAtMost(maxColumnWidthPx)
                    .roundToInt()
                    .coerceAtLeast(64)
                val measurer = TextMeasurer(
                    defaultFontFamilyResolver = fontFamilyResolver,
                    defaultDensity = Density(screenDensity, fontScale),
                    defaultLayoutDirection = LayoutDirection.Ltr
                )
                val chrome = chapterLabel?.takeIf { it.isNotBlank() }?.let { label ->
                    measurer.measure(
                        text = AnnotatedString(label),
                        style = chromeStyle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        constraints = Constraints(maxWidth = colW)
                    )
                }
                val body = measurer.measure(
                    text = bodyAnnotatedText,
                    style = bodyStyle,
                    constraints = Constraints(maxWidth = colW)
                )
                measuredChromeLayout = chrome
                measuredBodyLayout = body
                return chrome to body
            }
        }
    }
}

private data class LiveSnippetTileState(
    val imageBitmap: ImageBitmap,
    val normRect: NormalizedCropRect
)

internal enum class CropDragHandle {
    NONE,
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
    TOP,
    BOTTOM,
    LEFT,
    RIGHT,
    MOVE_INSIDE
}

internal const val MAX_SNIPPET_ZOOM = 8f

internal data class CropFitTransformResult(
    val zoom: Float,
    val panX: Float,
    val panY: Float,
    val cropRect: NormalizedCropRect,
    val bmpLeft: Float,
    val bmpTop: Float,
    val bmpRight: Float,
    val bmpBottom: Float
)

internal fun clampCropRect(
    rect: NormalizedCropRect,
    minSize: Float = 0.004f
): NormalizedCropRect {
    val l = rect.left.coerceIn(0f, 1f - minSize)
    val t = rect.top.coerceIn(0f, 1f - minSize)
    val r = rect.right.coerceIn(l + minSize, 1f)
    val b = rect.bottom.coerceIn(t + minSize, 1f)
    return NormalizedCropRect(l, t, r, b)
}

internal fun clampSnippetPan(
    nextPanX: Float,
    nextPanY: Float,
    nextZoom: Float,
    bitmapWidth: Int,
    bitmapHeight: Int,
    viewportWidth: Float,
    viewportHeight: Float,
    paddingPx: Float
): Offset {
    val safeBmpW = bitmapWidth.coerceAtLeast(1).toFloat()
    val safeBmpH = bitmapHeight.coerceAtLeast(1).toFloat()
    val safeVpW = (viewportWidth - paddingPx * 2f).coerceAtLeast(1f)
    val safeVpH = (viewportHeight - paddingPx * 2f).coerceAtLeast(1f)
    val fitScale = min(safeVpW / safeBmpW, safeVpH / safeBmpH)
    val dispW = safeBmpW * fitScale * nextZoom.coerceAtLeast(1f)
    val dispH = safeBmpH * fitScale * nextZoom.coerceAtLeast(1f)
    val maxPanX = ((dispW - viewportWidth) / 2f + viewportWidth * 0.35f).coerceAtLeast(viewportWidth * 0.15f)
    val maxPanY = ((dispH - viewportHeight) / 2f + viewportHeight * 0.35f).coerceAtLeast(viewportHeight * 0.15f)
    return Offset(
        nextPanX.coerceIn(-maxPanX, maxPanX),
        nextPanY.coerceIn(-maxPanY, maxPanY)
    )
}

internal fun cropRectFromBitmapRegion(
    bmpLeft: Float,
    bmpTop: Float,
    bmpRight: Float,
    bmpBottom: Float,
    bitmapWidth: Int,
    bitmapHeight: Int,
    zoom: Float,
    panX: Float,
    panY: Float,
    viewportWidth: Float,
    viewportHeight: Float,
    paddingPx: Float
): NormalizedCropRect {
    val safeBmpW = bitmapWidth.coerceAtLeast(1).toFloat()
    val safeBmpH = bitmapHeight.coerceAtLeast(1).toFloat()
    val fitScale = min(
        (viewportWidth - paddingPx * 2f).coerceAtLeast(1f) / safeBmpW,
        (viewportHeight - paddingPx * 2f).coerceAtLeast(1f) / safeBmpH
    )
    val dispW = (safeBmpW * fitScale * zoom.coerceAtLeast(1f)).coerceAtLeast(1f)
    val dispH = (safeBmpH * fitScale * zoom.coerceAtLeast(1f)).coerceAtLeast(1f)
    val dispLeft = (viewportWidth - dispW) / 2f + panX
    val dispTop = (viewportHeight - dispH) / 2f + panY

    return clampCropRect(
        NormalizedCropRect(
            left = ((dispLeft + bmpLeft * dispW) / viewportWidth).coerceIn(0f, 1f),
            top = ((dispTop + bmpTop * dispH) / viewportHeight).coerceIn(0f, 1f),
            right = ((dispLeft + bmpRight * dispW) / viewportWidth).coerceIn(0f, 1f),
            bottom = ((dispTop + bmpBottom * dispH) / viewportHeight).coerceIn(0f, 1f)
        )
    )
}

internal fun computeCropFitTransform(
    cropRect: NormalizedCropRect,
    bitmapWidth: Int,
    bitmapHeight: Int,
    currentZoom: Float,
    currentPanX: Float,
    currentPanY: Float,
    viewportWidth: Float,
    viewportHeight: Float,
    paddingPx: Float,
    targetFillFraction: Float = 0.84f
): CropFitTransformResult {
    val safeBmpW = bitmapWidth.coerceAtLeast(1).toFloat()
    val safeBmpH = bitmapHeight.coerceAtLeast(1).toFloat()
    val fitScale = min(
        (viewportWidth - paddingPx * 2f).coerceAtLeast(1f) / safeBmpW,
        (viewportHeight - paddingPx * 2f).coerceAtLeast(1f) / safeBmpH
    )
    val baseW = (safeBmpW * fitScale).coerceAtLeast(1f)
    val baseH = (safeBmpH * fitScale).coerceAtLeast(1f)

    val curDispW = (baseW * currentZoom.coerceAtLeast(1f)).coerceAtLeast(1f)
    val curDispH = (baseH * currentZoom.coerceAtLeast(1f)).coerceAtLeast(1f)
    val curDispLeft = (viewportWidth - curDispW) / 2f + currentPanX
    val curDispTop = (viewportHeight - curDispH) / 2f + currentPanY

    val minBmpSpan = 0.004f
    val bmpLeft = ((cropRect.left * viewportWidth - curDispLeft) / curDispW).coerceIn(0f, 1f - minBmpSpan)
    val bmpTop = ((cropRect.top * viewportHeight - curDispTop) / curDispH).coerceIn(0f, 1f - minBmpSpan)
    val bmpRight = ((cropRect.right * viewportWidth - curDispLeft) / curDispW).coerceIn(bmpLeft + minBmpSpan, 1f)
    val bmpBottom = ((cropRect.bottom * viewportHeight - curDispTop) / curDispH).coerceIn(bmpTop + minBmpSpan, 1f)

    val bmpCropW = (bmpRight - bmpLeft).coerceAtLeast(minBmpSpan)
    val bmpCropH = (bmpBottom - bmpTop).coerceAtLeast(minBmpSpan)

    val targetW = (viewportWidth * targetFillFraction).coerceAtLeast(1f)
    val targetH = (viewportHeight * targetFillFraction).coerceAtLeast(1f)
    val targetZoom = min(targetW / (bmpCropW * baseW), targetH / (bmpCropH * baseH))
        .coerceIn(1f, MAX_SNIPPET_ZOOM)

    val targetDispW = baseW * targetZoom
    val targetDispH = baseH * targetZoom
    val bmpCenterX = (bmpLeft + bmpRight) * 0.5f
    val bmpCenterY = (bmpTop + bmpBottom) * 0.5f
    val desiredPanX = (0.5f - bmpCenterX) * targetDispW
    val desiredPanY = (0.5f - bmpCenterY) * targetDispH

    val clampedPan = clampSnippetPan(
        nextPanX = desiredPanX,
        nextPanY = desiredPanY,
        nextZoom = targetZoom,
        bitmapWidth = bitmapWidth,
        bitmapHeight = bitmapHeight,
        viewportWidth = viewportWidth,
        viewportHeight = viewportHeight,
        paddingPx = paddingPx
    )

    val nextCrop = cropRectFromBitmapRegion(
        bmpLeft = bmpLeft,
        bmpTop = bmpTop,
        bmpRight = bmpRight,
        bmpBottom = bmpBottom,
        bitmapWidth = bitmapWidth,
        bitmapHeight = bitmapHeight,
        zoom = targetZoom,
        panX = clampedPan.x,
        panY = clampedPan.y,
        viewportWidth = viewportWidth,
        viewportHeight = viewportHeight,
        paddingPx = paddingPx
    )

    return CropFitTransformResult(
        zoom = targetZoom,
        panX = clampedPan.x,
        panY = clampedPan.y,
        cropRect = nextCrop,
        bmpLeft = bmpLeft,
        bmpTop = bmpTop,
        bmpRight = bmpRight,
        bmpBottom = bmpBottom
    )
}

internal fun computeBitmapCropRegion(
    bitmapWidth: Int,
    bitmapHeight: Int,
    cropRect: NormalizedCropRect,
    zoom: Float,
    panX: Float,
    panY: Float,
    viewportWidth: Float,
    viewportHeight: Float,
    paddingPx: Float = 0f
): SnippetPixelRect {
    val safeBmpW = bitmapWidth.coerceAtLeast(1)
    val safeBmpH = bitmapHeight.coerceAtLeast(1)
    val safeVpW = (viewportWidth - paddingPx * 2f).coerceAtLeast(1f)
    val safeVpH = (viewportHeight - paddingPx * 2f).coerceAtLeast(1f)

    val fitScale = min(safeVpW / safeBmpW, safeVpH / safeBmpH)
    val dispW = (safeBmpW * fitScale * zoom.coerceAtLeast(1f)).coerceAtLeast(1f)
    val dispH = (safeBmpH * fitScale * zoom.coerceAtLeast(1f)).coerceAtLeast(1f)
    val dispLeft = (viewportWidth - dispW) / 2f + panX
    val dispTop = (viewportHeight - dispH) / 2f + panY

    val cropLeftPx = cropRect.left.coerceIn(0f, 1f) * viewportWidth
    val cropTopPx = cropRect.top.coerceIn(0f, 1f) * viewportHeight
    val cropRightPx = cropRect.right.coerceIn(0f, 1f) * viewportWidth
    val cropBottomPx = cropRect.bottom.coerceIn(0f, 1f) * viewportHeight

    val srcLeft = (((cropLeftPx - dispLeft) / dispW) * safeBmpW).roundToInt().coerceIn(0, safeBmpW - 1)
    val srcTop = (((cropTopPx - dispTop) / dispH) * safeBmpH).roundToInt().coerceIn(0, safeBmpH - 1)
    val srcRight = (((cropRightPx - dispLeft) / dispW) * safeBmpW).roundToInt().coerceIn(srcLeft + 1, safeBmpW)
    val srcBottom = (((cropBottomPx - dispTop) / dispH) * safeBmpH).roundToInt().coerceIn(srcTop + 1, safeBmpH)

    return SnippetPixelRect(
        left = srcLeft,
        top = srcTop,
        width = (srcRight - srcLeft).coerceAtLeast(1),
        height = (srcBottom - srcTop).coerceAtLeast(1)
    )
}

internal fun remapCropRectAcrossViewportChange(
    cropRect: NormalizedCropRect,
    bitmapWidth: Int,
    bitmapHeight: Int,
    oldVpW: Float,
    oldVpH: Float,
    newVpW: Float,
    newVpH: Float,
    zoom: Float,
    panX: Float,
    panY: Float,
    paddingPx: Float
): NormalizedCropRect {
    if (oldVpW <= 1f || oldVpH <= 1f || newVpW <= 1f || newVpH <= 1f) return cropRect
    if (abs(oldVpW - newVpW) < 0.5f && abs(oldVpH - newVpH) < 0.5f) return cropRect

    val safeBmpW = bitmapWidth.coerceAtLeast(1).toFloat()
    val safeBmpH = bitmapHeight.coerceAtLeast(1).toFloat()
    val safeZoom = zoom.coerceAtLeast(1f)

    val oldFit = min(
        (oldVpW - paddingPx * 2f).coerceAtLeast(1f) / safeBmpW,
        (oldVpH - paddingPx * 2f).coerceAtLeast(1f) / safeBmpH
    )
    val oldDispW = (safeBmpW * oldFit * safeZoom).coerceAtLeast(1f)
    val oldDispH = (safeBmpH * oldFit * safeZoom).coerceAtLeast(1f)
    val oldDispLeft = (oldVpW - oldDispW) / 2f + panX
    val oldDispTop = (oldVpH - oldDispH) / 2f + panY

    val newFit = min(
        (newVpW - paddingPx * 2f).coerceAtLeast(1f) / safeBmpW,
        (newVpH - paddingPx * 2f).coerceAtLeast(1f) / safeBmpH
    )
    val newDispW = (safeBmpW * newFit * safeZoom).coerceAtLeast(1f)
    val newDispH = (safeBmpH * newFit * safeZoom).coerceAtLeast(1f)
    val scaleRatio = newFit / oldFit.coerceAtLeast(0.001f)
    val newDispLeft = (newVpW - newDispW) / 2f + panX * scaleRatio
    val newDispTop = (newVpH - newDispH) / 2f + panY * scaleRatio

    val bmpLeftN = (cropRect.left * oldVpW - oldDispLeft) / oldDispW
    val bmpTopN = (cropRect.top * oldVpH - oldDispTop) / oldDispH
    val bmpRightN = (cropRect.right * oldVpW - oldDispLeft) / oldDispW
    val bmpBottomN = (cropRect.bottom * oldVpH - oldDispTop) / oldDispH

    val nextLeft = ((newDispLeft + bmpLeftN * newDispW) / newVpW).coerceIn(0f, 1f)
    val nextTop = ((newDispTop + bmpTopN * newDispH) / newVpH).coerceIn(0f, 1f)
    val nextRight = ((newDispLeft + bmpRightN * newDispW) / newVpW).coerceIn(0f, 1f)
    val nextBottom = ((newDispTop + bmpBottomN * newDispH) / newVpH).coerceIn(0f, 1f)
    return clampCropRect(NormalizedCropRect(nextLeft, nextTop, nextRight, nextBottom))
}

internal fun sanitizeSnippetFileName(
    bookTitle: String,
    pageNumber: Int,
    timestampMs: Long
): String {
    val cleanTitle = bookTitle
        .replace(Regex("""[^\p{L}\p{N}_\- ]+"""), "")
        .trim()
        .replace(Regex("""\s+"""), "_")
        .take(36)
        .ifBlank { "Marginalia" }
    val safePage = pageNumber.coerceAtLeast(1)
    return "Snippet_${cleanTitle}_p${safePage}_$timestampMs.png"
}

internal fun snapSnippetStraightEndpoint(
    start: StrokePoint,
    end: StrokePoint,
    widthPx: Float,
    heightPx: Float
): StrokePoint {
    val dxPx = abs((end.x - start.x) * widthPx)
    val dyPx = abs((end.y - start.y) * heightPx)
    return when {
        dxPx > 12f && dyPx < dxPx * 0.065f -> StrokePoint(end.x, start.y)
        dyPx > 12f && dxPx < dyPx * 0.065f -> StrokePoint(start.x, end.y)
        else -> end
    }
}

internal data class SnippetExportLayout(
    val scaledCropWidth: Int,
    val scaledCropHeight: Int,
    val outputWidth: Int,
    val barHeight: Int,
    val renderScale: Float
)

internal fun computeSnippetExportLayout(
    croppedWidth: Int,
    croppedHeight: Int,
    barTheme: SnippetAttributionBarTheme
): SnippetExportLayout {
    val safeW = croppedWidth.coerceAtLeast(1)
    val safeH = croppedHeight.coerceAtLeast(1)
    if (barTheme == SnippetAttributionBarTheme.NONE) {
        return SnippetExportLayout(
            scaledCropWidth = safeW,
            scaledCropHeight = safeH,
            outputWidth = safeW,
            barHeight = 0,
            renderScale = 1f
        )
    }

    // Target a crisp hi-res canvas (~1440px+) while keeping tall narrow slivers within safe bitmap memory bounds.
    val targetHiResWidth = 1440f
    val maxBitmapHeight = 3200f
    val maxHeightScale = (maxBitmapHeight / safeH).coerceAtLeast(1f)
    val desiredScale = (targetHiResWidth / safeW).coerceIn(1f, min(4f, maxHeightScale))

    val scaledW = (safeW * desiredScale).roundToInt().coerceAtLeast(1)
    val scaledH = (safeH * desiredScale).roundToInt().coerceAtLeast(1)
    // Guarantee minimum bar width of 1280px so logo, cover, title, author, and page never truncate or crowd.
    val outputWidth = scaledW.coerceAtLeast(1280)
    val s = (outputWidth / 1440f).coerceIn(0.88f, 1.85f)
    val barHeight = (228f * s).roundToInt().coerceIn(196, 420)

    return SnippetExportLayout(
        scaledCropWidth = scaledW,
        scaledCropHeight = scaledH,
        outputWidth = outputWidth,
        barHeight = barHeight,
        renderScale = desiredScale
    )
}

internal fun computeNormalizedPageCropRegion(
    bitmapWidth: Int,
    bitmapHeight: Int,
    cropRect: NormalizedCropRect,
    zoom: Float,
    panX: Float,
    panY: Float,
    viewportWidth: Float,
    viewportHeight: Float,
    paddingPx: Float = 0f
): NormalizedCropRect {
    val safeBmpW = bitmapWidth.coerceAtLeast(1).toFloat()
    val safeBmpH = bitmapHeight.coerceAtLeast(1).toFloat()
    val safeVpW = (viewportWidth - paddingPx * 2f).coerceAtLeast(1f)
    val safeVpH = (viewportHeight - paddingPx * 2f).coerceAtLeast(1f)

    val fitScale = min(safeVpW / safeBmpW, safeVpH / safeBmpH)
    val dispW = (safeBmpW * fitScale * zoom.coerceAtLeast(1f)).coerceAtLeast(1f)
    val dispH = (safeBmpH * fitScale * zoom.coerceAtLeast(1f)).coerceAtLeast(1f)
    val dispLeft = (viewportWidth - dispW) / 2f + panX
    val dispTop = (viewportHeight - dispH) / 2f + panY

    val minSpan = 0.002f
    val leftN = ((cropRect.left.coerceIn(0f, 1f) * viewportWidth - dispLeft) / dispW)
        .coerceIn(0f, 1f - minSpan)
    val topN = ((cropRect.top.coerceIn(0f, 1f) * viewportHeight - dispTop) / dispH)
        .coerceIn(0f, 1f - minSpan)
    val rightN = ((cropRect.right.coerceIn(0f, 1f) * viewportWidth - dispLeft) / dispW)
        .coerceIn(leftN + minSpan, 1f)
    val bottomN = ((cropRect.bottom.coerceIn(0f, 1f) * viewportHeight - dispTop) / dispH)
        .coerceIn(topN + minSpan, 1f)
    return NormalizedCropRect(leftN, topN, rightN, bottomN)
}

internal fun computeVisiblePageRegionForTile(
    bitmapWidth: Int,
    bitmapHeight: Int,
    zoom: Float,
    panX: Float,
    panY: Float,
    viewportWidth: Float,
    viewportHeight: Float,
    paddingPx: Float = 0f,
    maxTileDim: Int = 2400
): HiResLiveTileRequest? {
    if (zoom <= 1.2f || viewportWidth <= 1f || viewportHeight <= 1f) return null
    val safeBmpW = bitmapWidth.coerceAtLeast(1).toFloat()
    val safeBmpH = bitmapHeight.coerceAtLeast(1).toFloat()
    val safeVpW = (viewportWidth - paddingPx * 2f).coerceAtLeast(1f)
    val safeVpH = (viewportHeight - paddingPx * 2f).coerceAtLeast(1f)

    val fitScale = min(safeVpW / safeBmpW, safeVpH / safeBmpH)
    val dispW = (safeBmpW * fitScale * zoom).coerceAtLeast(1f)
    val dispH = (safeBmpH * fitScale * zoom).coerceAtLeast(1f)
    val dispLeft = (viewportWidth - dispW) / 2f + panX
    val dispTop = (viewportHeight - dispH) / 2f + panY

    val visLeft = ((0f - dispLeft) / dispW).coerceIn(0f, 1f)
    val visTop = ((0f - dispTop) / dispH).coerceIn(0f, 1f)
    val visRight = ((viewportWidth - dispLeft) / dispW).coerceIn(0f, 1f)
    val visBottom = ((viewportHeight - dispTop) / dispH).coerceIn(0f, 1f)

    if (visRight - visLeft < 0.004f || visBottom - visTop < 0.004f) return null

    val rawW = (visRight - visLeft) * dispW
    val rawH = (visBottom - visTop) * dispH
    val ssScale = min(1.3f, maxTileDim.toFloat() / max(rawW, rawH).coerceAtLeast(1f))
    val outW = (rawW * ssScale).roundToInt().coerceIn(32, maxTileDim)
    val outH = (rawH * ssScale).roundToInt().coerceIn(32, maxTileDim)

    return HiResLiveTileRequest(
        normRect = NormalizedCropRect(visLeft, visTop, visRight, visBottom),
        outWidth = outW,
        outHeight = outH
    )
}

internal fun computeHiResCropOutputSize(
    normCrop: NormalizedCropRect,
    pageAspectRatio: Float,
    targetMinLongEdge: Int = 2400,
    maxDimension: Int = 3400
): Pair<Int, Int> {
    val spanW = (normCrop.right - normCrop.left).coerceAtLeast(0.002f)
    val spanH = (normCrop.bottom - normCrop.top).coerceAtLeast(0.002f)
    val cropRatio = ((spanW * pageAspectRatio.coerceIn(0.1f, 10f)) / spanH).coerceIn(0.04f, 25f)
    val longTarget = targetMinLongEdge.coerceIn(64, maxDimension)
    return if (cropRatio >= 1f) {
        val outW = longTarget
        val outH = (outW / cropRatio).roundToInt().coerceIn(32, maxDimension)
        outW to outH
    } else {
        val outH = longTarget
        val outW = (outH * cropRatio).roundToInt().coerceIn(32, maxDimension)
        outW to outH
    }
}

internal fun applyVisualPageStylingToBitmap(
    bmp: Bitmap,
    colorMatrix: FloatArray?,
    isNightMode: Boolean,
    warmNightTint: Float
): Bitmap {
    if (colorMatrix == null && !isNightMode && warmNightTint <= 0.01f) return bmp
    val mutable = if (bmp.isMutable) bmp else bmp.copy(Bitmap.Config.ARGB_8888, true)
    val canvas = AndroidCanvas(mutable)
    if (colorMatrix != null || isNightMode) {
        val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG or AndroidPaint.FILTER_BITMAP_FLAG)
        val matrix = android.graphics.ColorMatrix().apply {
            if (colorMatrix != null) set(colorMatrix)
            if (isNightMode) {
                val nightScale = android.graphics.ColorMatrix().apply {
                    setScale(0.88f, 0.88f, 0.88f, 1f)
                }
                postConcat(nightScale)
            }
        }
        paint.colorFilter = android.graphics.ColorMatrixColorFilter(matrix)
        val copy = mutable.copy(Bitmap.Config.ARGB_8888, false)
        canvas.drawBitmap(copy, 0f, 0f, paint)
        copy.recycle()
    }
    if (warmNightTint > 0.01f) {
        val alpha = (warmNightTint * 0.28f * 255f).roundToInt().coerceIn(0, 255)
        canvas.drawColor(AndroidColor.argb(alpha, 255, 158, 61))
    }
    return mutable
}

internal fun renderReflowableTextRegionBitmap(
    source: SnippetHighResSource.ReflowableTextPage,
    normRect: NormalizedCropRect,
    outWidthPx: Int,
    outHeightPx: Int
): Bitmap {
    val safeW = outWidthPx.coerceIn(16, 3600)
    val safeH = outHeightPx.coerceIn(16, 3600)
    val vpW = source.viewportWidthPx.coerceAtLeast(1).toFloat()
    val vpH = source.viewportHeightPx.coerceAtLeast(1).toFloat()
    val safeL = normRect.left.coerceIn(0f, 0.996f)
    val safeT = normRect.top.coerceIn(0f, 0.996f)
    val safeR = normRect.right.coerceIn(safeL + 0.002f, 1f)
    val safeB = normRect.bottom.coerceIn(safeT + 0.002f, 1f)

    val srcW = ((safeR - safeL) * vpW).coerceAtLeast(1f)
    val srcH = ((safeB - safeT) * vpH).coerceAtLeast(1f)
    val scaleX = safeW.toFloat() / srcW
    val scaleY = safeH.toFloat() / srcH

    val (chromeLayout, bodyLayout) = source.ensureMeasured()

    val bmp = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
    val imageBitmap = bmp.asImageBitmap()
    val composeCanvas = ComposeCanvas(imageBitmap)
    composeCanvas.save()
    composeCanvas.scale(scaleX, scaleY)
    composeCanvas.translate(-safeL * vpW, -safeT * vpH)

    val colW = (vpW - source.marginHorizontalPx * 2f)
        .coerceAtMost(source.maxColumnWidthPx)
        .coerceAtLeast(64f)
    val colLeft = ((vpW - colW) * 0.5f).coerceAtLeast(source.marginHorizontalPx)
    val contentBottom = (vpH - source.bottomPadPx).coerceAtLeast(source.topPadPx + 1f)

    CanvasDrawScope().draw(
        density = Density(source.screenDensity, source.fontScale),
        layoutDirection = LayoutDirection.Ltr,
        canvas = composeCanvas,
        size = Size(vpW, vpH)
    ) {
        drawRect(color = Color(source.paperBgArgb))
        clipRect(
            left = source.marginHorizontalPx,
            top = source.topPadPx,
            right = (vpW - source.marginHorizontalPx).coerceAtLeast(source.marginHorizontalPx + 1f),
            bottom = contentBottom
        ) {
            var curY = source.topPadPx - source.scrollOffsetPx
            if (chromeLayout != null) {
                drawText(
                    textLayoutResult = chromeLayout,
                    topLeft = Offset(colLeft, curY)
                )
                curY += chromeLayout.size.height + source.chromeGapPx
            }
            drawText(
                textLayoutResult = bodyLayout,
                topLeft = Offset(colLeft, curY)
            )
        }
        if (source.warmNightTint > 0.01f) {
            drawRect(color = Color(0xFFFF9E3D).copy(alpha = source.warmNightTint * 0.28f))
        }
    }

    composeCanvas.restore()
    return bmp
}

internal suspend fun renderHiResSnippetRegion(
    source: SnippetHighResSource,
    normRect: NormalizedCropRect,
    outWidthPx: Int,
    outHeightPx: Int
): Bitmap? = runCatching {
    when (source) {
        is SnippetHighResSource.PdfPage -> {
            val raw = source.document.renderPdfNormalizedRegion(
                pageIndex = source.pageIndex,
                normLeft = normRect.left,
                normTop = normRect.top,
                normRight = normRect.right,
                normBottom = normRect.bottom,
                outputWidthPx = outWidthPx,
                outputHeightPx = outHeightPx
            ) ?: return@runCatching null
            applyVisualPageStylingToBitmap(raw, source.colorMatrix, source.isNightMode, source.warmNightTint)
        }
        is SnippetHighResSource.ImagePage -> {
            val full = source.fullResBitmap
            val safeL = (normRect.left * full.width).roundToInt().coerceIn(0, (full.width - 1).coerceAtLeast(0))
            val safeT = (normRect.top * full.height).roundToInt().coerceIn(0, (full.height - 1).coerceAtLeast(0))
            val safeR = (normRect.right * full.width).roundToInt().coerceIn(safeL + 1, full.width.coerceAtLeast(1))
            val safeB = (normRect.bottom * full.height).roundToInt().coerceIn(safeT + 1, full.height.coerceAtLeast(1))
            val cropW = (safeR - safeL).coerceAtLeast(1)
            val cropH = (safeB - safeT).coerceAtLeast(1)
            val rawCrop = Bitmap.createBitmap(full, safeL, safeT, cropW, cropH)
            val styled = applyVisualPageStylingToBitmap(rawCrop, source.colorMatrix, source.isNightMode, source.warmNightTint)
            if (styled.width < outWidthPx && styled.height < outHeightPx && styled.width < 1200) {
                Bitmap.createScaledBitmap(styled, outWidthPx.coerceAtMost(3200), outHeightPx.coerceAtMost(3200), true)
            } else {
                styled.copy(Bitmap.Config.ARGB_8888, true)
            }
        }
        is SnippetHighResSource.ReflowableTextPage -> {
            renderReflowableTextRegionBitmap(source, normRect, outWidthPx, outHeightPx)
        }
    }
}.getOrNull()

internal fun computeAttributionBarDimensions(
    croppedWidth: Int,
    barTheme: SnippetAttributionBarTheme
): Pair<Int, Int> {
    val layout = computeSnippetExportLayout(croppedWidth, croppedWidth, barTheme)
    return layout.outputWidth to layout.barHeight
}

@Composable
fun ReaderSnippetStudio(
    sourceBitmap: Bitmap,
    highResSource: SnippetHighResSource? = null,
    initialCropRect: NormalizedCropRect? = null,
    bookTitle: String,
    bookAuthor: String = "",
    coverImagePath: String? = null,
    spineColorArgb: Long = 0xFF5D4037L,
    pageNumber: Int,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val safeSourceBitmap = remember(sourceBitmap) {
        if (sourceBitmap.config == Bitmap.Config.HARDWARE) {
            sourceBitmap.copy(Bitmap.Config.ARGB_8888, false) ?: sourceBitmap
        } else {
            sourceBitmap
        }
    }
    val imageBitmap = remember(safeSourceBitmap) { safeSourceBitmap.asImageBitmap() }
    val coverImageBitmap = rememberCoverBitmap(coverImagePath)

    val startCrop = initialCropRect ?: NormalizedCropRect()
    var toolMode by remember { mutableStateOf(SnippetToolMode.CROP) }
    var cropRect by remember { mutableStateOf(startCrop) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var appliedInitialCrop by remember { mutableStateOf(initialCropRect == null) }
    var liveTileState by remember { mutableStateOf<LiveSnippetTileState?>(null) }

    var penColorArgb by remember { mutableLongStateOf(AnnotationPalettes.penColors[1]) } // Crimson pops on pages
    var penWidthDp by remember { mutableFloatStateOf(AnnotationPalettes.penWidthsDp[1]) }
    var penStraightMode by remember { mutableStateOf(false) }
    var penOpacity by remember { mutableFloatStateOf(1f) }
    var highlighterColorArgb by remember { mutableLongStateOf(AnnotationPalettes.highlighterColors.first()) }
    var highlighterWidthDp by remember { mutableFloatStateOf(AnnotationPalettes.highlighterWidthsDp[1]) }
    var highlighterStraightMode by remember { mutableStateOf(false) }
    var highlighterOpacity by remember { mutableFloatStateOf(0.42f) }
    var showCustomColorPicker by remember { mutableStateOf(false) }
    var attributionBarTheme by remember { mutableStateOf(SnippetAttributionBarTheme.NONE) }

    val latestPenOpacity by rememberUpdatedState(penOpacity)
    val latestHighlighterOpacity by rememberUpdatedState(highlighterOpacity)

    val backgroundPageStrokes = highResSource?.pageStrokes.orEmpty()
    var strokes by remember { mutableStateOf<List<DrawingStroke>>(emptyList()) }
    var activeStrokePoints by remember { mutableStateOf<List<StrokePoint>>(emptyList()) }

    var isSaving by remember { mutableStateOf(false) }
    var savedStatus by remember { mutableStateOf<String?>(null) }
    var viewportSizePx by remember { mutableStateOf(IntSize(1080, 1920)) }
    var lastMappedViewport by remember { mutableStateOf<Pair<Float, Float>?>(null) }
    var cropFitJob by remember { mutableStateOf<Job?>(null) }

    val padPx = with(density) { 12.dp.toPx() }
    val handleHitPx = with(density) { 30.dp.toPx() }

    fun clampPan(nextPanX: Float, nextPanY: Float, nextZoom: Float, vpW: Float, vpH: Float): Offset =
        clampSnippetPan(
            nextPanX = nextPanX,
            nextPanY = nextPanY,
            nextZoom = nextZoom,
            bitmapWidth = safeSourceBitmap.width,
            bitmapHeight = safeSourceBitmap.height,
            viewportWidth = vpW,
            viewportHeight = vpH,
            paddingPx = padPx
        )

    fun resetViewAndCrop() {
        cropFitJob?.cancel()
        zoom = 1f
        panX = 0f
        panY = 0f
        cropRect = NormalizedCropRect()
        savedStatus = null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF5101216))
            .testTag("snippet_studio_overlay")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Toolbar: Close | Title | Reset | Save
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("snippet_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.actionClose,
                        tint = Color.White
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.snippetTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1
                    )
                    Text(
                        text = strings.snippetHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.68f),
                        maxLines = 1
                    )
                }

                IconButton(
                    onClick = { resetViewAndCrop() },
                    modifier = Modifier.testTag("snippet_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = strings.snippetReset,
                        tint = Color.White
                    )
                }

                Button(
                    onClick = {
                        if (isSaving) return@Button
                        isSaving = true
                        savedStatus = null
                        val snapshotCrop = cropRect
                        val snapshotZoom = zoom
                        val snapshotPanX = panX
                        val snapshotPanY = panY
                        val snapshotStrokes = backgroundPageStrokes + strokes
                        val snapshotBarTheme = attributionBarTheme
                        val snapshotVpW = viewportSizePx.width.toFloat().coerceAtLeast(1f)
                        val snapshotVpH = viewportSizePx.height.toFloat().coerceAtLeast(1f)
                        scope.launch {
                            // Capture workspace size on save from remembered values
                            val result = withContext(Dispatchers.IO) {
                                saveSnippetToStorage(
                                    context = context,
                                    source = safeSourceBitmap,
                                    highResSource = highResSource,
                                    strokes = snapshotStrokes,
                                    cropRect = snapshotCrop,
                                    zoom = snapshotZoom,
                                    panX = snapshotPanX,
                                    panY = snapshotPanY,
                                    viewportWidth = snapshotVpW,
                                    viewportHeight = snapshotVpH,
                                    paddingPx = padPx,
                                    bookTitle = bookTitle,
                                    bookAuthor = bookAuthor,
                                    coverImagePath = coverImagePath,
                                    spineColorArgb = spineColorArgb,
                                    pageNumber = pageNumber,
                                    pageLabel = strings.readerPageLabel,
                                    attributionBarTheme = snapshotBarTheme,
                                    density = density.density
                                )
                            }
                            isSaving = false
                            if (result.isSuccess) {
                                savedStatus = strings.snippetSavedMessage
                                Toast.makeText(context, strings.snippetSavedMessage, Toast.LENGTH_LONG).show()
                            } else {
                                savedStatus = strings.snippetSaveFailedMessage
                                Toast.makeText(context, strings.snippetSaveFailedMessage, Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    enabled = !isSaving,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("snippet_save_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.SaveAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isSaving) strings.snippetSaving else strings.snippetSave,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            if (savedStatus != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = savedStatus.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // Interactive Crop + Zoom/Pan + Annotation Workspace
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .onSizeChanged { size ->
                        if (size.width > 0 && size.height > 0) viewportSizePx = size
                    }
            ) {
                val vpW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                val vpH = constraints.maxHeight.toFloat().coerceAtLeast(1f)

                LaunchedEffect(vpW, vpH, initialCropRect) {
                    if (!appliedInitialCrop && initialCropRect != null && vpW > 20f && vpH > 20f) {
                        val initFit = computeCropFitTransform(
                            cropRect = cropRectFromBitmapRegion(
                                bmpLeft = initialCropRect.left,
                                bmpTop = initialCropRect.top,
                                bmpRight = initialCropRect.right,
                                bmpBottom = initialCropRect.bottom,
                                bitmapWidth = safeSourceBitmap.width,
                                bitmapHeight = safeSourceBitmap.height,
                                zoom = 1f,
                                panX = 0f,
                                panY = 0f,
                                viewportWidth = vpW,
                                viewportHeight = vpH,
                                paddingPx = padPx
                            ),
                            bitmapWidth = safeSourceBitmap.width,
                            bitmapHeight = safeSourceBitmap.height,
                            currentZoom = 1f,
                            currentPanX = 0f,
                            currentPanY = 0f,
                            viewportWidth = vpW,
                            viewportHeight = vpH,
                            paddingPx = padPx
                        )
                        zoom = initFit.zoom
                        panX = initFit.panX
                        panY = initFit.panY
                        cropRect = initFit.cropRect
                        appliedInitialCrop = true
                    }
                }

                LaunchedEffect(highResSource, zoom, panX, panY, vpW, vpH) {
                    val hrSource = highResSource ?: return@LaunchedEffect
                    if (zoom <= 1.2f) {
                        liveTileState = null
                        return@LaunchedEffect
                    }
                    delay(75)
                    val tileReq = computeVisiblePageRegionForTile(
                        bitmapWidth = safeSourceBitmap.width,
                        bitmapHeight = safeSourceBitmap.height,
                        zoom = zoom,
                        panX = panX,
                        panY = panY,
                        viewportWidth = vpW,
                        viewportHeight = vpH,
                        paddingPx = padPx
                    )
                    if (tileReq != null) {
                        val rendered = withContext(Dispatchers.IO) {
                            renderHiResSnippetRegion(
                                source = hrSource,
                                normRect = tileReq.normRect,
                                outWidthPx = tileReq.outWidth,
                                outHeightPx = tileReq.outHeight
                            )
                        }
                        if (rendered != null) {
                            liveTileState = LiveSnippetTileState(
                                imageBitmap = rendered.asImageBitmap(),
                                normRect = tileReq.normRect
                            )
                        }
                    }
                }

                LaunchedEffect(vpW, vpH) {
                    val prev = lastMappedViewport
                    if (prev != null && (abs(prev.first - vpW) >= 0.5f || abs(prev.second - vpH) >= 0.5f)) {
                        cropFitJob?.cancel()
                        val (oldVpW, oldVpH) = prev
                        cropRect = remapCropRectAcrossViewportChange(
                            cropRect = cropRect,
                            bitmapWidth = safeSourceBitmap.width,
                            bitmapHeight = safeSourceBitmap.height,
                            oldVpW = oldVpW,
                            oldVpH = oldVpH,
                            newVpW = vpW,
                            newVpH = vpH,
                            zoom = zoom,
                            panX = panX,
                            panY = panY,
                            paddingPx = padPx
                        )
                        val oldFit = min(
                            (oldVpW - padPx * 2f).coerceAtLeast(1f) / safeSourceBitmap.width.coerceAtLeast(1),
                            (oldVpH - padPx * 2f).coerceAtLeast(1f) / safeSourceBitmap.height.coerceAtLeast(1)
                        )
                        val newFit = min(
                            (vpW - padPx * 2f).coerceAtLeast(1f) / safeSourceBitmap.width.coerceAtLeast(1),
                            (vpH - padPx * 2f).coerceAtLeast(1f) / safeSourceBitmap.height.coerceAtLeast(1)
                        )
                        val ratio = newFit / oldFit.coerceAtLeast(0.001f)
                        val clampedPan = clampPan(panX * ratio, panY * ratio, zoom, vpW, vpH)
                        panX = clampedPan.x
                        panY = clampedPan.y
                    }
                    lastMappedViewport = vpW to vpH
                }

                val fitScale = min(
                    (vpW - padPx * 2f).coerceAtLeast(1f) / safeSourceBitmap.width.coerceAtLeast(1),
                    (vpH - padPx * 2f).coerceAtLeast(1f) / safeSourceBitmap.height.coerceAtLeast(1)
                )
                val dispW = safeSourceBitmap.width * fitScale * zoom
                val dispH = safeSourceBitmap.height * fitScale * zoom
                val dispLeft = (vpW - dispW) / 2f + panX
                val dispTop = (vpH - dispH) / 2f + panY

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(
                            toolMode,
                            vpW,
                            vpH,
                            penColorArgb,
                            penWidthDp,
                            penStraightMode,
                            highlighterColorArgb,
                            highlighterWidthDp,
                            highlighterStraightMode
                        ) {
                            awaitEachGesture {
                                val firstDown = awaitFirstDown(requireUnconsumed = false)
                                cropFitJob?.cancel()
                                val startPos = firstDown.position

                                if (toolMode == SnippetToolMode.CROP) {
                                    val cL = cropRect.left * vpW
                                    val cT = cropRect.top * vpH
                                    val cR = cropRect.right * vpW
                                    val cB = cropRect.bottom * vpH
                                    val activeHandle = detectCropHandle(startPos, cL, cT, cR, cB, handleHitPx)
                                    var prevSingle = startPos
                                    var wasMultiTouch = false
                                    var didResize = false

                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val pressed = event.changes.filter { it.pressed }
                                        if (pressed.isEmpty()) break

                                        if (pressed.size >= 2) {
                                            wasMultiTouch = true
                                            val zoomChange = event.calculateZoom()
                                            val panChange = event.calculatePan()
                                            val nextZoom = (zoom * zoomChange).coerceIn(1f, MAX_SNIPPET_ZOOM)
                                            val clamped = clampPan(
                                                panX + panChange.x,
                                                panY + panChange.y,
                                                nextZoom,
                                                vpW,
                                                vpH
                                            )
                                            zoom = nextZoom
                                            panX = clamped.x
                                            panY = clamped.y
                                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                                        } else if (!wasMultiTouch) {
                                            val change = pressed.first()
                                            val delta = change.position - prevSingle
                                            prevSingle = change.position
                                            val dxN = delta.x / vpW
                                            val dyN = delta.y / vpH
                                            val minCropSpan = 0.004f
                                            when (activeHandle) {
                                                CropDragHandle.TOP_LEFT -> {
                                                    didResize = didResize || delta != Offset.Zero
                                                    cropRect = cropRect.copy(
                                                        left = (cropRect.left + dxN).coerceIn(0f, (cropRect.right - minCropSpan).coerceAtLeast(0f)),
                                                        top = (cropRect.top + dyN).coerceIn(0f, (cropRect.bottom - minCropSpan).coerceAtLeast(0f))
                                                    )
                                                }
                                                CropDragHandle.TOP_RIGHT -> {
                                                    didResize = didResize || delta != Offset.Zero
                                                    cropRect = cropRect.copy(
                                                        right = (cropRect.right + dxN).coerceIn((cropRect.left + minCropSpan).coerceAtMost(1f), 1f),
                                                        top = (cropRect.top + dyN).coerceIn(0f, (cropRect.bottom - minCropSpan).coerceAtLeast(0f))
                                                    )
                                                }
                                                CropDragHandle.BOTTOM_LEFT -> {
                                                    didResize = didResize || delta != Offset.Zero
                                                    cropRect = cropRect.copy(
                                                        left = (cropRect.left + dxN).coerceIn(0f, (cropRect.right - minCropSpan).coerceAtLeast(0f)),
                                                        bottom = (cropRect.bottom + dyN).coerceIn((cropRect.top + minCropSpan).coerceAtMost(1f), 1f)
                                                    )
                                                }
                                                CropDragHandle.BOTTOM_RIGHT -> {
                                                    didResize = didResize || delta != Offset.Zero
                                                    cropRect = cropRect.copy(
                                                        right = (cropRect.right + dxN).coerceIn((cropRect.left + minCropSpan).coerceAtMost(1f), 1f),
                                                        bottom = (cropRect.bottom + dyN).coerceIn((cropRect.top + minCropSpan).coerceAtMost(1f), 1f)
                                                    )
                                                }
                                                CropDragHandle.TOP -> {
                                                    didResize = didResize || delta != Offset.Zero
                                                    cropRect = cropRect.copy(
                                                        top = (cropRect.top + dyN).coerceIn(0f, (cropRect.bottom - minCropSpan).coerceAtLeast(0f))
                                                    )
                                                }
                                                CropDragHandle.BOTTOM -> {
                                                    didResize = didResize || delta != Offset.Zero
                                                    cropRect = cropRect.copy(
                                                        bottom = (cropRect.bottom + dyN).coerceIn((cropRect.top + minCropSpan).coerceAtMost(1f), 1f)
                                                    )
                                                }
                                                CropDragHandle.LEFT -> {
                                                    didResize = didResize || delta != Offset.Zero
                                                    cropRect = cropRect.copy(
                                                        left = (cropRect.left + dxN).coerceIn(0f, (cropRect.right - minCropSpan).coerceAtLeast(0f))
                                                    )
                                                }
                                                CropDragHandle.RIGHT -> {
                                                    didResize = didResize || delta != Offset.Zero
                                                    cropRect = cropRect.copy(
                                                        right = (cropRect.right + dxN).coerceIn((cropRect.left + minCropSpan).coerceAtMost(1f), 1f)
                                                    )
                                                }
                                                CropDragHandle.MOVE_INSIDE -> {
                                                    if (zoom > 1.02f) {
                                                        val clamped = clampPan(panX + delta.x, panY + delta.y, zoom, vpW, vpH)
                                                        panX = clamped.x
                                                        panY = clamped.y
                                                    } else {
                                                        val w = cropRect.right - cropRect.left
                                                        val h = cropRect.bottom - cropRect.top
                                                        val nL = (cropRect.left + dxN).coerceIn(0f, (1f - w).coerceAtLeast(0f))
                                                        val nT = (cropRect.top + dyN).coerceIn(0f, (1f - h).coerceAtLeast(0f))
                                                        cropRect = NormalizedCropRect(nL, nT, nL + w, nT + h)
                                                    }
                                                }
                                                CropDragHandle.NONE -> {
                                                    val clamped = clampPan(panX + delta.x, panY + delta.y, zoom, vpW, vpH)
                                                    panX = clamped.x
                                                    panY = clamped.y
                                                }
                                            }
                                            if (change.positionChanged()) change.consume()
                                        }
                                    }

                                    // Smoothly zoom and pan the document to follow the user's crop resizing
                                    if (didResize && !wasMultiTouch) {
                                        val fitResult = computeCropFitTransform(
                                            cropRect = cropRect,
                                            bitmapWidth = safeSourceBitmap.width,
                                            bitmapHeight = safeSourceBitmap.height,
                                            currentZoom = zoom,
                                            currentPanX = panX,
                                            currentPanY = panY,
                                            viewportWidth = vpW,
                                            viewportHeight = vpH,
                                            paddingPx = padPx
                                        )
                                        val startZoom = zoom
                                        val startPanX = panX
                                        val startPanY = panY
                                        cropFitJob = scope.launch {
                                            val anim = Animatable(0f)
                                            anim.animateTo(
                                                targetValue = 1f,
                                                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
                                            ) {
                                                val t = value
                                                val curZ = startZoom + (fitResult.zoom - startZoom) * t
                                                val curPx = startPanX + (fitResult.panX - startPanX) * t
                                                val curPy = startPanY + (fitResult.panY - startPanY) * t
                                                zoom = curZ
                                                panX = curPx
                                                panY = curPy
                                                cropRect = cropRectFromBitmapRegion(
                                                    bmpLeft = fitResult.bmpLeft,
                                                    bmpTop = fitResult.bmpTop,
                                                    bmpRight = fitResult.bmpRight,
                                                    bmpBottom = fitResult.bmpBottom,
                                                    bitmapWidth = safeSourceBitmap.width,
                                                    bitmapHeight = safeSourceBitmap.height,
                                                    zoom = curZ,
                                                    panX = curPx,
                                                    panY = curPy,
                                                    viewportWidth = vpW,
                                                    viewportHeight = vpH,
                                                    paddingPx = padPx
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    // PEN, HIGHLIGHTER, or ERASER (two-finger pinch still zooms & pans!)
                                    val startCurW = safeSourceBitmap.width * fitScale * zoom
                                    val startCurH = safeSourceBitmap.height * fitScale * zoom
                                    val startCurLeft = (vpW - startCurW) / 2f + panX
                                    val startCurTop = (vpH - startCurH) / 2f + panY

                                    fun toNorm(pt: Offset): StrokePoint = StrokePoint(
                                        x = ((pt.x - startCurLeft) / startCurW).coerceIn(0f, 1f),
                                        y = ((pt.y - startCurTop) / startCurH).coerceAtLeast(0f).coerceAtMost(1f)
                                    )

                                    val isHlTool = toolMode == SnippetToolMode.HIGHLIGHTER
                                    val isDrawing = toolMode == SnippetToolMode.PEN || isHlTool
                                    val isStraight = if (isHlTool) highlighterStraightMode else penStraightMode
                                    var multiTouch = false
                                    if (isDrawing) {
                                        activeStrokePoints = listOf(toNorm(startPos))
                                    } else if (toolMode == SnippetToolMode.ERASER) {
                                        val normPt = toNorm(startPos)
                                        strokes = eraseNearStroke(strokes, normPt, threshold = 0.035f / zoom)
                                    }

                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val pressed = event.changes.filter { it.pressed }
                                        if (pressed.isEmpty()) break

                                        if (pressed.size >= 2) {
                                            if (!multiTouch) {
                                                multiTouch = true
                                                activeStrokePoints = emptyList()
                                            }
                                            val zoomChange = event.calculateZoom()
                                            val panChange = event.calculatePan()
                                            val nextZoom = (zoom * zoomChange).coerceIn(1f, MAX_SNIPPET_ZOOM)
                                            val clamped = clampPan(
                                                panX + panChange.x,
                                                panY + panChange.y,
                                                nextZoom,
                                                vpW,
                                                vpH
                                            )
                                            zoom = nextZoom
                                            panX = clamped.x
                                            panY = clamped.y
                                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                                        } else if (!multiTouch) {
                                            val change = pressed.first()
                                            if (isDrawing) {
                                                val pt = toNorm(change.position)
                                                if (isStraight && activeStrokePoints.isNotEmpty()) {
                                                    val first = activeStrokePoints.first()
                                                    val snapped = snapSnippetStraightEndpoint(first, pt, startCurW, startCurH)
                                                    activeStrokePoints = listOf(first, snapped)
                                                } else {
                                                    activeStrokePoints = activeStrokePoints + pt
                                                }
                                            } else if (toolMode == SnippetToolMode.ERASER) {
                                                strokes = eraseNearStroke(strokes, toNorm(change.position), threshold = 0.035f / zoom)
                                            }
                                            if (change.positionChanged()) change.consume()
                                        }
                                    }

                                    if (isDrawing && activeStrokePoints.size >= 2 && !multiTouch) {
                                        strokes = strokes + DrawingStroke(
                                            points = activeStrokePoints,
                                            colorArgb = if (isHlTool) highlighterColorArgb else penColorArgb,
                                            widthDp = if (isHlTool) highlighterWidthDp / zoom else penWidthDp / zoom,
                                            isHighlighter = isHlTool,
                                            isStraightLine = isStraight,
                                            opacity = (if (isHlTool) latestHighlighterOpacity else latestPenOpacity).coerceIn(0.05f, 1f)
                                        )
                                    }
                                    activeStrokePoints = emptyList()
                                }
                            }
                        }
                ) {
                    // 1. Captured document page + crisp native hi-res zoomed tile overlay
                    drawImage(
                        image = imageBitmap,
                        dstOffset = IntOffset(dispLeft.roundToInt(), dispTop.roundToInt()),
                        dstSize = IntSize(dispW.roundToInt().coerceAtLeast(1), dispH.roundToInt().coerceAtLeast(1)),
                        filterQuality = FilterQuality.High
                    )

                    val tile = liveTileState
                    if (tile != null && zoom > 1.05f) {
                        val tL = dispLeft + tile.normRect.left * dispW
                        val tT = dispTop + tile.normRect.top * dispH
                        val tR = dispLeft + tile.normRect.right * dispW
                        val tB = dispTop + tile.normRect.bottom * dispH
                        drawImage(
                            image = tile.imageBitmap,
                            dstOffset = IntOffset(tL.roundToInt(), tT.roundToInt()),
                            dstSize = IntSize(
                                (tR - tL).roundToInt().coerceAtLeast(1),
                                (tB - tT).roundToInt().coerceAtLeast(1)
                            ),
                            filterQuality = FilterQuality.High
                        )
                    }

                    // 2. Existing document & snippet pen & highlighter strokes (image-space locked!)
                    val renderStrokes = backgroundPageStrokes + strokes
                    for (stroke in renderStrokes) {
                        if (stroke.points.size < 2) continue
                        val strokeColor = Color(stroke.colorArgb).copy(alpha = stroke.opacity.coerceIn(0.05f, 1f))
                        val strokePx = stroke.widthDp.dp.toPx() * zoom
                        val cap = if (stroke.isHighlighter) StrokeCap.Square else StrokeCap.Round
                        if (stroke.isStraightLine) {
                            drawLine(
                                color = strokeColor,
                                start = Offset(
                                    dispLeft + stroke.points.first().x * dispW,
                                    dispTop + stroke.points.first().y * dispH
                                ),
                                end = Offset(
                                    dispLeft + stroke.points.last().x * dispW,
                                    dispTop + stroke.points.last().y * dispH
                                ),
                                strokeWidth = strokePx,
                                cap = cap
                            )
                        } else {
                            val path = Path().apply {
                                moveTo(dispLeft + stroke.points[0].x * dispW, dispTop + stroke.points[0].y * dispH)
                                for (i in 1 until stroke.points.size) {
                                    lineTo(dispLeft + stroke.points[i].x * dispW, dispTop + stroke.points[i].y * dispH)
                                }
                            }
                            drawPath(
                                path = path,
                                color = strokeColor,
                                style = Stroke(
                                    width = strokePx,
                                    cap = cap,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }

                    // 3. In-progress stroke
                    if (activeStrokePoints.size >= 2) {
                        val isHl = toolMode == SnippetToolMode.HIGHLIGHTER
                        val isStraight = if (isHl) highlighterStraightMode else penStraightMode
                        val activeOpacity = (if (isHl) highlighterOpacity else penOpacity).coerceIn(0.05f, 1f)
                        val strokeColor = Color(if (isHl) highlighterColorArgb else penColorArgb)
                            .copy(alpha = activeOpacity)
                        val strokePx = (if (isHl) highlighterWidthDp else penWidthDp).dp.toPx()
                        val cap = if (isHl) StrokeCap.Square else StrokeCap.Round
                        if (isStraight) {
                            drawLine(
                                color = strokeColor,
                                start = Offset(
                                    dispLeft + activeStrokePoints.first().x * dispW,
                                    dispTop + activeStrokePoints.first().y * dispH
                                ),
                                end = Offset(
                                    dispLeft + activeStrokePoints.last().x * dispW,
                                    dispTop + activeStrokePoints.last().y * dispH
                                ),
                                strokeWidth = strokePx,
                                cap = cap
                            )
                        } else {
                            val path = Path().apply {
                                moveTo(dispLeft + activeStrokePoints[0].x * dispW, dispTop + activeStrokePoints[0].y * dispH)
                                for (i in 1 until activeStrokePoints.size) {
                                    lineTo(dispLeft + activeStrokePoints[i].x * dispW, dispTop + activeStrokePoints[i].y * dispH)
                                }
                            }
                            drawPath(
                                path = path,
                                color = strokeColor,
                                style = Stroke(
                                    width = strokePx,
                                    cap = cap,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }
                }

                // Separate offscreen layer for dimmed crop mask + rule-of-thirds grid + handles
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                ) {
                    val cL = cropRect.left * size.width
                    val cT = cropRect.top * size.height
                    val cR = cropRect.right * size.width
                    val cB = cropRect.bottom * size.height
                    val cW = (cR - cL).coerceAtLeast(1f)
                    val cH = (cB - cT).coerceAtLeast(1f)

                    drawRect(color = Color.Black.copy(alpha = 0.56f))
                    drawRect(
                        color = Color.Transparent,
                        topLeft = Offset(cL, cT),
                        size = Size(cW, cH),
                        blendMode = BlendMode.Clear
                    )

                    if (attributionBarTheme != SnippetAttributionBarTheme.NONE) {
                        val previewShadowH = 7.dp.toPx().coerceAtMost(cH * 0.25f)
                        if (previewShadowH >= 1f) {
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.075f)),
                                    startY = cB - previewShadowH,
                                    endY = cB
                                ),
                                topLeft = Offset(cL, cB - previewShadowH),
                                size = Size(cW, previewShadowH)
                            )
                        }
                    }

                    if (min(cW, cH) >= 48.dp.toPx()) {
                        val gridColor = Color.White.copy(alpha = 0.42f)
                        val thinStroke = 1.dp.toPx()
                        for (i in 1..2) {
                            val gx = cL + (cW / 3f) * i
                            val gy = cT + (cH / 3f) * i
                            drawLine(gridColor, Offset(gx, cT), Offset(gx, cB), strokeWidth = thinStroke)
                            drawLine(gridColor, Offset(cL, gy), Offset(cR, gy), strokeWidth = thinStroke)
                        }
                    }

                    drawRect(
                        color = Color.White,
                        topLeft = Offset(cL, cT),
                        size = Size(cW, cH),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                    val arm = 22.dp.toPx().coerceAtMost(min(cW, cH) * 0.45f)
                    val cornerW = 3.8.dp.toPx()
                    val cornerColor = Color.White
                    if (arm >= 4.dp.toPx()) {
                        drawLine(cornerColor, Offset(cL, cT), Offset(cL + arm, cT), cornerW, StrokeCap.Round)
                        drawLine(cornerColor, Offset(cL, cT), Offset(cL, cT + arm), cornerW, StrokeCap.Round)
                        drawLine(cornerColor, Offset(cR, cT), Offset(cR - arm, cT), cornerW, StrokeCap.Round)
                        drawLine(cornerColor, Offset(cR, cT), Offset(cR, cT + arm), cornerW, StrokeCap.Round)
                        drawLine(cornerColor, Offset(cL, cB), Offset(cL + arm, cB), cornerW, StrokeCap.Round)
                        drawLine(cornerColor, Offset(cL, cB), Offset(cL, cB - arm), cornerW, StrokeCap.Round)
                        drawLine(cornerColor, Offset(cR, cB), Offset(cR - arm, cB), cornerW, StrokeCap.Round)
                        drawLine(cornerColor, Offset(cR, cB), Offset(cR, cB - arm), cornerW, StrokeCap.Round)
                    }
                    if (min(cW, cH) < 56.dp.toPx()) {
                        val dotR = 3.5.dp.toPx()
                        listOf(
                            Offset(cL, cT),
                            Offset(cR, cT),
                            Offset(cL, cB),
                            Offset(cR, cB)
                        ).forEach { corner ->
                            drawCircle(color = cornerColor, radius = dotR, center = corner)
                        }
                    }
                }
            }

            // Live WYSIWYG Preview of Black or White Marginalia attribution bar below image
            if (attributionBarTheme != SnippetAttributionBarTheme.NONE) {
                SnippetAttributionFooterPreview(
                    barTheme = attributionBarTheme,
                    bookTitle = bookTitle,
                    bookAuthor = bookAuthor,
                    coverImageBitmap = coverImageBitmap,
                    spineColorArgb = spineColorArgb,
                    pageLabel = "${strings.readerPageLabel} $pageNumber",
                    readInMarginaliaLabel = strings.snippetReadInMarginalia
                )
            }

            // Bottom Annotation & Tool Dock
            Surface(
                color = Color(0xE61A1E24),
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Attribution Footer Bar Toggle Row: Off | White | Black
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.snippetBarLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            softWrap = false
                        )
                        val barChipColors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            containerColor = Color.White.copy(alpha = 0.08f),
                            labelColor = Color.White
                        )
                        FilterChip(
                            selected = attributionBarTheme == SnippetAttributionBarTheme.NONE,
                            onClick = { attributionBarTheme = SnippetAttributionBarTheme.NONE },
                            label = { Text(strings.snippetBarOff, maxLines = 1, softWrap = false) },
                            colors = barChipColors,
                            modifier = Modifier.testTag("snippet_bar_none")
                        )
                        FilterChip(
                            selected = attributionBarTheme == SnippetAttributionBarTheme.WHITE,
                            onClick = { attributionBarTheme = SnippetAttributionBarTheme.WHITE },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                        .border(1.dp, Color(0xFF94A3B8), CircleShape)
                                )
                            },
                            label = { Text(strings.snippetBarWhite, maxLines = 1, softWrap = false) },
                            colors = barChipColors,
                            modifier = Modifier.testTag("snippet_bar_white")
                        )
                        FilterChip(
                            selected = attributionBarTheme == SnippetAttributionBarTheme.BLACK,
                            onClick = { attributionBarTheme = SnippetAttributionBarTheme.BLACK },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF0B0D10))
                                        .border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape)
                                )
                            },
                            label = { Text(strings.snippetBarBlack, maxLines = 1, softWrap = false) },
                            colors = barChipColors,
                            modifier = Modifier.testTag("snippet_bar_black")
                        )
                    }

                    // Color picker + swatches + line mode + stroke width chips when Pen or Highlighter is active
                    if (toolMode == SnippetToolMode.PEN || toolMode == SnippetToolMode.HIGHLIGHTER) {
                        val isHl = toolMode == SnippetToolMode.HIGHLIGHTER
                        val colors = if (isHl) AnnotationPalettes.highlighterColors else AnnotationPalettes.penColors
                        val activeColor = if (isHl) highlighterColorArgb else penColorArgb
                        val widths = if (isHl) AnnotationPalettes.highlighterWidthsDp else AnnotationPalettes.penWidthsDp
                        val activeWidth = if (isHl) highlighterWidthDp else penWidthDp
                        val isStraight = if (isHl) highlighterStraightMode else penStraightMode
                        val activeOpacity = if (isHl) highlighterOpacity else penOpacity

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CustomColorTriggerButton(
                                selectedArgb = activeColor,
                                presetColors = colors,
                                ringColor = Color.White,
                                contentDescription = strings.snippetPickCustomColor,
                                testTag = if (isHl) "snippet_custom_highlighter_color" else "snippet_custom_pen_color",
                                size = 28.dp,
                                onClick = { showCustomColorPicker = true }
                            )
                            colors.forEach { argb ->
                                val selected = activeColor == argb
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable {
                                            if (isHl) highlighterColorArgb = argb else penColorArgb = argb
                                        }
                                        .padding(4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(Color(argb))
                                            .border(
                                                width = if (selected) 2.5.dp else 1.dp,
                                                color = if (selected) Color.White else Color.White.copy(alpha = 0.30f),
                                                shape = CircleShape
                                            )
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Freehand vs Straight line toggle
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.10f))
                                    .padding(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = !isStraight,
                                    onClick = {
                                        if (isHl) highlighterStraightMode = false else penStraightMode = false
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.Gesture,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text(strings.snippetFreehandMode, maxLines = 1, softWrap = false) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                                        containerColor = Color.Transparent,
                                        labelColor = Color.White,
                                        iconColor = Color.White.copy(alpha = 0.85f)
                                    ),
                                    border = null,
                                    modifier = Modifier.testTag(
                                        if (isHl) "snippet_hl_freehand" else "snippet_pen_freehand"
                                    )
                                )
                                FilterChip(
                                    selected = isStraight,
                                    onClick = {
                                        if (isHl) highlighterStraightMode = true else penStraightMode = true
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.HorizontalRule,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text(strings.snippetStraightLineMode, maxLines = 1, softWrap = false) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                                        containerColor = Color.Transparent,
                                        labelColor = Color.White,
                                        iconColor = Color.White.copy(alpha = 0.85f)
                                    ),
                                    border = null,
                                    modifier = Modifier.testTag(
                                        if (isHl) "snippet_hl_straight" else "snippet_pen_straight"
                                    )
                                )
                            }

                            widths.forEachIndexed { idx, w ->
                                val selected = abs(activeWidth - w) < 0.2f
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable {
                                            if (isHl) highlighterWidthDp = w else penWidthDp = w
                                        }
                                        .padding(4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(if (selected) Color.White.copy(alpha = 0.22f) else Color.Transparent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size((6 + idx * 4).dp)
                                                .clip(CircleShape)
                                                .background(Color(activeColor).copy(alpha = activeOpacity.coerceIn(0.10f, 1f)))
                                        )
                                    }
                                }
                            }
                        }

                        OpacitySliderRow(
                            label = strings.colorPickerOpacity,
                            value = activeOpacity,
                            valueRange = 0.10f..1f,
                            onValueChange = { nextAlpha ->
                                if (isHl) highlighterOpacity = nextAlpha else penOpacity = nextAlpha
                            },
                            tint = Color.White,
                            accentColor = MaterialTheme.colorScheme.primary,
                            sliderTag = if (isHl) "snippet_highlighter_opacity_slider" else "snippet_pen_opacity_slider"
                        )
                    }

                    // Mode Selector Row + Undo / Clear
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val toolChipColors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                            containerColor = Color.White.copy(alpha = 0.08f),
                            labelColor = Color.White,
                            iconColor = Color.White.copy(alpha = 0.85f)
                        )
                        val modeItems = listOf(
                            Triple(SnippetToolMode.CROP, strings.snippetCropTool, Icons.Rounded.Crop),
                            Triple(SnippetToolMode.PEN, strings.snippetPenTool, Icons.Rounded.Draw),
                            Triple(SnippetToolMode.HIGHLIGHTER, strings.snippetHighlightTool, Icons.Rounded.BorderColor),
                            Triple(SnippetToolMode.ERASER, strings.snippetEraserTool, Icons.Rounded.AutoFixOff)
                        )
                        modeItems.forEach { (mode, label, icon) ->
                            FilterChip(
                                selected = toolMode == mode,
                                onClick = { toolMode = mode },
                                leadingIcon = {
                                    Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text(label, maxLines = 1, softWrap = false) },
                                colors = toolChipColors,
                                modifier = Modifier.testTag("snippet_tool_${mode.name.lowercase()}")
                            )
                        }

                        TextButton(
                            onClick = { if (strokes.isNotEmpty()) strokes = strokes.dropLast(1) },
                            enabled = strokes.isNotEmpty(),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = strings.snippetUndo,
                                tint = if (strokes.isNotEmpty()) Color.White else Color.White.copy(alpha = 0.35f),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                strings.snippetUndo,
                                color = if (strokes.isNotEmpty()) Color.White else Color.White.copy(alpha = 0.35f),
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        if (strokes.isNotEmpty()) {
                            TextButton(
                                onClick = { strokes = emptyList() },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteSweep,
                                    contentDescription = strings.snippetClearInk,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.snippetClearInk, color = Color.White, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCustomColorPicker && (toolMode == SnippetToolMode.PEN || toolMode == SnippetToolMode.HIGHLIGHTER)) {
        val isHl = toolMode == SnippetToolMode.HIGHLIGHTER
        val isAr = strings.language.isRtl
        CustomColorPickerDialog(
            title = if (isHl) {
                if (isAr) "لون تظليل مخصّص" else "Custom Highlighter Color"
            } else {
                if (isAr) "لون قلم مخصّص" else "Custom Pen Color"
            },
            initialColorArgb = if (isHl) highlighterColorArgb else penColorArgb,
            onColorSelected = { chosen ->
                if (isHl) highlighterColorArgb = chosen else penColorArgb = chosen
            },
            onDismiss = { showCustomColorPicker = false },
            screenSampleFallbackBitmap = safeSourceBitmap
        )
    }
}

@Composable
private fun SnippetAttributionFooterPreview(
    barTheme: SnippetAttributionBarTheme,
    bookTitle: String,
    bookAuthor: String,
    coverImageBitmap: ImageBitmap?,
    spineColorArgb: Long,
    pageLabel: String,
    readInMarginaliaLabel: String
) {
    val isWhite = barTheme == SnippetAttributionBarTheme.WHITE
    val bgColor = if (isWhite) Color.White else Color(0xFF0B0D10)
    val fgColor = if (isWhite) Color(0xFF14161A) else Color(0xFFF5F6F8)
    val mutedColor = if (isWhite) Color(0xFF5A606B) else Color(0xFFA6ADB8)
    val dividerColor = fgColor.copy(alpha = 0.14f)

    Surface(
        color = bgColor,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, dividerColor, RoundedCornerShape(10.dp))
            .testTag("snippet_attribution_preview")
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Marginalia logo + "Read in Marginalia" directly under it (compact to maximize book cover & info space)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.width(74.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.marginalia_logo),
                        contentDescription = stringResource(id = R.string.cd_marginalia_logo),
                        contentScale = ContentScale.Fit,
                        colorFilter = ColorFilter.tint(fgColor),
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = readInMarginaliaLabel,
                        fontFamily = PlayfairDisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 9.sp,
                        lineHeight = 10.sp,
                        color = fgColor,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(50.dp)
                        .background(dividerColor)
                )

                // Book Cover thumbnail beside the logo block (larger for clear showcase)
                if (coverImageBitmap != null) {
                    Image(
                        bitmap = coverImageBitmap,
                        contentDescription = bookTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(40.dp)
                            .height(56.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .border(0.8.dp, dividerColor, RoundedCornerShape(5.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .width(40.dp)
                            .height(56.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(spineColorArgb))
                            .border(0.8.dp, dividerColor, RoundedCornerShape(5.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .width(5.dp)
                                .height(56.dp)
                                .background(Color.White.copy(alpha = 0.24f))
                        )
                    }
                }

                // Book title, author, and page number under book title beside the cover
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = bookTitle.ifBlank { "Untitled Book" },
                        fontFamily = LoraFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        lineHeight = 17.sp,
                        color = fgColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (bookAuthor.isNotBlank()) {
                        Text(
                            text = bookAuthor,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.5.sp,
                            color = mutedColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = pageLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 11.sp,
                        color = mutedColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

internal fun detectCropHandle(
    pos: Offset,
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    hitRadius: Float
): CropDragHandle {
    val boxW = (right - left).coerceAtLeast(1f)
    val boxH = (bottom - top).coerceAtLeast(1f)

    // Allow grabbing the interior of tiny or normal crop boxes to reposition them
    val interiorInsetX = min(hitRadius * 0.45f, boxW * 0.28f)
    val interiorInsetY = min(hitRadius * 0.45f, boxH * 0.28f)
    val inStrictInterior = pos.x in (left + interiorInsetX)..(right - interiorInsetX) &&
        pos.y in (top + interiorInsetY)..(bottom - interiorInsetY)
    if (inStrictInterior && min(boxW, boxH) >= hitRadius * 1.15f) {
        return CropDragHandle.MOVE_INSIDE
    }

    // Pick the nearest corner within hitRadius so tiny crop boxes never get hijacked by TOP_LEFT
    val corners = listOf(
        CropDragHandle.TOP_LEFT to hypot(pos.x - left, pos.y - top),
        CropDragHandle.TOP_RIGHT to hypot(pos.x - right, pos.y - top),
        CropDragHandle.BOTTOM_LEFT to hypot(pos.x - left, pos.y - bottom),
        CropDragHandle.BOTTOM_RIGHT to hypot(pos.x - right, pos.y - bottom)
    )
    val nearestCorner = corners.minByOrNull { it.second }
    if (nearestCorner != null && nearestCorner.second <= hitRadius) {
        // For tiny boxes, if user presses right on the center, allow MOVE_INSIDE
        val centerDist = hypot(pos.x - (left + boxW / 2f), pos.y - (top + boxH / 2f))
        if (inStrictInterior && centerDist < nearestCorner.second * 0.65f) {
            return CropDragHandle.MOVE_INSIDE
        }
        return nearestCorner.first
    }

    val edgeTolerance = hitRadius * 0.85f
    val spanPad = hitRadius * 0.35f
    val edges = buildList {
        if (pos.x in (left - spanPad)..(right + spanPad)) {
            add(CropDragHandle.TOP to abs(pos.y - top))
            add(CropDragHandle.BOTTOM to abs(pos.y - bottom))
        }
        if (pos.y in (top - spanPad)..(bottom + spanPad)) {
            add(CropDragHandle.LEFT to abs(pos.x - left))
            add(CropDragHandle.RIGHT to abs(pos.x - right))
        }
    }
    val nearestEdge = edges.filter { it.second <= edgeTolerance }.minByOrNull { it.second }
    if (nearestEdge != null) return nearestEdge.first

    return if (pos.x in left..right && pos.y in top..bottom) {
        CropDragHandle.MOVE_INSIDE
    } else {
        CropDragHandle.NONE
    }
}

private fun distanceToSegmentNorm(p: StrokePoint, a: StrokePoint, b: StrokePoint): Float {
    val dx = b.x - a.x
    val dy = b.y - a.y
    val lenSq = dx * dx + dy * dy
    if (lenSq <= 1e-8f) return hypot(p.x - a.x, p.y - a.y)
    val t = (((p.x - a.x) * dx + (p.y - a.y) * dy) / lenSq).coerceIn(0f, 1f)
    return hypot(p.x - (a.x + t * dx), p.y - (a.y + t * dy))
}

internal fun eraseNearStroke(
    strokes: List<DrawingStroke>,
    point: StrokePoint,
    threshold: Float
): List<DrawingStroke> = strokes.filterNot { stroke ->
    if (stroke.isStraightLine && stroke.points.size >= 2) {
        distanceToSegmentNorm(point, stroke.points.first(), stroke.points.last()) <= threshold
    } else {
        stroke.points.any { p -> hypot(p.x - point.x, p.y - point.y) <= threshold }
    }
}

private suspend fun saveSnippetToStorage(
    context: Context,
    source: Bitmap,
    highResSource: SnippetHighResSource?,
    strokes: List<DrawingStroke>,
    cropRect: NormalizedCropRect,
    zoom: Float,
    panX: Float,
    panY: Float,
    viewportWidth: Float,
    viewportHeight: Float,
    paddingPx: Float,
    bookTitle: String,
    bookAuthor: String,
    coverImagePath: String?,
    spineColorArgb: Long,
    pageNumber: Int,
    pageLabel: String,
    attributionBarTheme: SnippetAttributionBarTheme,
    density: Float
): Result<String> = runCatching {
    val normCrop = computeNormalizedPageCropRegion(
        bitmapWidth = source.width,
        bitmapHeight = source.height,
        cropRect = cropRect,
        zoom = zoom,
        panX = panX,
        panY = panY,
        viewportWidth = viewportWidth,
        viewportHeight = viewportHeight,
        paddingPx = paddingPx
    )
    val cropPx = computeBitmapCropRegion(
        bitmapWidth = source.width,
        bitmapHeight = source.height,
        cropRect = cropRect,
        zoom = zoom,
        panX = panX,
        panY = panY,
        viewportWidth = viewportWidth,
        viewportHeight = viewportHeight,
        paddingPx = paddingPx
    )

    val pageAspect = source.width.coerceAtLeast(1).toFloat() / source.height.coerceAtLeast(1).toFloat()
    val hiResRendered = highResSource?.let { hr ->
        val (targetW, targetH) = computeHiResCropOutputSize(
            normCrop = normCrop,
            pageAspectRatio = pageAspect,
            targetMinLongEdge = if (attributionBarTheme == SnippetAttributionBarTheme.NONE) 2400 else 2200,
            maxDimension = 3200
        )
        renderHiResSnippetRegion(
            source = hr,
            normRect = normCrop,
            outWidthPx = targetW,
            outHeightPx = targetH
        )
    }

    val cropped = if (hiResRendered != null) {
        if (hiResRendered.isMutable && hiResRendered.config == Bitmap.Config.ARGB_8888) {
            hiResRendered
        } else {
            hiResRendered.copy(Bitmap.Config.ARGB_8888, true)
        }
    } else {
        Bitmap.createBitmap(
            source,
            cropPx.left,
            cropPx.top,
            cropPx.width,
            cropPx.height
        ).copy(Bitmap.Config.ARGB_8888, true)
    }

    val safeVpW = (viewportWidth - paddingPx * 2f).coerceAtLeast(1f)
    val safeVpH = (viewportHeight - paddingPx * 2f).coerceAtLeast(1f)
    val fitScale = min(safeVpW / source.width.coerceAtLeast(1), safeVpH / source.height.coerceAtLeast(1))
    val baseDispW = (source.width.coerceAtLeast(1) * fitScale).coerceAtLeast(1f)

    val exportLayout = computeSnippetExportLayout(
        croppedWidth = cropped.width,
        croppedHeight = cropped.height,
        barTheme = attributionBarTheme
    )

    val outputBitmap = if (attributionBarTheme == SnippetAttributionBarTheme.NONE) {
        drawSnippetStrokesOnCanvas(
            canvas = AndroidCanvas(cropped),
            strokes = strokes,
            normCrop = normCrop,
            baseDispW = baseDispW,
            scaledCropW = cropped.width.toFloat(),
            scaledCropH = cropped.height.toFloat(),
            offsetX = 0f,
            density = density
        )
        cropped
    } else {
        compositeSnippetAttributionBar(
            context = context,
            cropped = cropped,
            exportLayout = exportLayout,
            strokes = strokes,
            normCrop = normCrop,
            baseDispW = baseDispW,
            density = density,
            barTheme = attributionBarTheme,
            bookTitle = bookTitle,
            bookAuthor = bookAuthor,
            coverImagePath = coverImagePath,
            spineColorArgb = spineColorArgb,
            pageNumber = pageNumber,
            pageLabel = pageLabel
        )
    }

    val fileName = sanitizeSnippetFileName(bookTitle, pageNumber, System.currentTimeMillis())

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
            if (!outputBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                throw IllegalStateException("Failed to compress snippet PNG")
            }
        } ?: throw IllegalStateException("Could not open MediaStore stream")
        values.clear()
        values.put(MediaStore.Images.Media.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        uri.toString()
    } else {
        val dir = File(
            context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir,
            "Marginalia"
        ).apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { out ->
            if (!outputBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                throw IllegalStateException("Failed to compress snippet PNG")
            }
        }
        file.absolutePath
    }
}

private fun drawSnippetStrokesOnCanvas(
    canvas: AndroidCanvas,
    strokes: List<DrawingStroke>,
    normCrop: NormalizedCropRect,
    baseDispW: Float,
    scaledCropW: Float,
    scaledCropH: Float,
    offsetX: Float,
    density: Float
) {
    val normW = (normCrop.right - normCrop.left).coerceAtLeast(0.002f)
    val normH = (normCrop.bottom - normCrop.top).coerceAtLeast(0.002f)
    val outFullPageW = scaledCropW / normW
    val widthScaleFactor = (outFullPageW / baseDispW.coerceAtLeast(1f)) * density

    for (stroke in strokes) {
        if (stroke.points.size < 2) continue
        val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            strokeWidth = (stroke.widthDp * widthScaleFactor).coerceAtLeast(1.5f)
            strokeCap = if (stroke.isHighlighter) AndroidPaint.Cap.SQUARE else AndroidPaint.Cap.ROUND
            strokeJoin = AndroidPaint.Join.ROUND
            color = stroke.colorArgb.toInt()
            alpha = (stroke.opacity.coerceIn(0.05f, 1f) * 255f).roundToInt().coerceIn(13, 255)
        }
        if (stroke.isStraightLine) {
            val sx = offsetX + ((stroke.points.first().x - normCrop.left) / normW) * scaledCropW
            val sy = ((stroke.points.first().y - normCrop.top) / normH) * scaledCropH
            val ex = offsetX + ((stroke.points.last().x - normCrop.left) / normW) * scaledCropW
            val ey = ((stroke.points.last().y - normCrop.top) / normH) * scaledCropH
            canvas.drawLine(sx, sy, ex, ey, paint)
        } else {
            val path = AndroidPath().apply {
                moveTo(
                    offsetX + ((stroke.points[0].x - normCrop.left) / normW) * scaledCropW,
                    ((stroke.points[0].y - normCrop.top) / normH) * scaledCropH
                )
                for (i in 1 until stroke.points.size) {
                    lineTo(
                        offsetX + ((stroke.points[i].x - normCrop.left) / normW) * scaledCropW,
                        ((stroke.points[i].y - normCrop.top) / normH) * scaledCropH
                    )
                }
            }
            canvas.drawPath(path, paint)
        }
    }
}

private fun compositeSnippetAttributionBar(
    context: Context,
    cropped: Bitmap,
    exportLayout: SnippetExportLayout,
    strokes: List<DrawingStroke>,
    normCrop: NormalizedCropRect,
    baseDispW: Float,
    density: Float,
    barTheme: SnippetAttributionBarTheme,
    bookTitle: String,
    bookAuthor: String,
    coverImagePath: String?,
    spineColorArgb: Long,
    pageNumber: Int,
    pageLabel: String
): Bitmap {
    val outW = exportLayout.outputWidth
    val barH = exportLayout.barHeight
    val scaledCropW = exportLayout.scaledCropWidth
    val scaledCropH = exportLayout.scaledCropHeight
    val totalH = scaledCropH + barH
    val out = Bitmap.createBitmap(outW, totalH, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(out)

    val isWhite = barTheme == SnippetAttributionBarTheme.WHITE
    val bgColor = if (isWhite) AndroidColor.WHITE else AndroidColor.rgb(11, 13, 16)
    val fgColor = if (isWhite) AndroidColor.rgb(20, 22, 26) else AndroidColor.rgb(245, 246, 248)
    val mutedColor = if (isWhite) AndroidColor.rgb(90, 96, 107) else AndroidColor.rgb(166, 173, 184)
    val dividerColor = AndroidColor.argb(
        42,
        AndroidColor.red(fgColor),
        AndroidColor.green(fgColor),
        AndroidColor.blue(fgColor)
    )

    canvas.drawColor(bgColor)

    val cropOffsetX = ((outW - scaledCropW) / 2f).coerceAtLeast(0f)
    val cropDstRect = RectF(cropOffsetX, 0f, cropOffsetX + scaledCropW, scaledCropH.toFloat())
    val cropBitmapPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG or AndroidPaint.FILTER_BITMAP_FLAG or AndroidPaint.DITHER_FLAG)
    canvas.drawBitmap(cropped, null, cropDstRect, cropBitmapPaint)

    // Draw vector-sharp pen & highlighter strokes clipped strictly to the screenshot region
    canvas.save()
    canvas.clipRect(cropDstRect)
    drawSnippetStrokesOnCanvas(
        canvas = canvas,
        strokes = strokes,
        normCrop = normCrop,
        baseDispW = baseDispW,
        scaledCropW = scaledCropW.toFloat(),
        scaledCropH = scaledCropH.toFloat(),
        offsetX = cropOffsetX,
        density = density
    )
    canvas.restore()

    // Subtle hairline outline around centered sliver crops so narrow screenshots sit cleanly on the mat
    if (scaledCropW < outW) {
        val framePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            color = dividerColor
            strokeWidth = 1.5f
        }
        canvas.drawRect(cropDstRect, framePaint)
    }

    val barTop = scaledCropH.toFloat()
    val s = (outW / 1440f).coerceIn(0.88f, 1.85f)
    val padX = 40f * s

    // Very subtle soft shadow dropped upward by the bar onto the bottom edge of the screenshotted page
    val shadowH = (20f * s).coerceIn(10f, 34f).coerceAtMost(scaledCropH * 0.25f)
    if (shadowH >= 2f) {
        val shadowAlpha = if (isWhite) 16 else 22
        val shadowPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                barTop - shadowH,
                0f,
                barTop,
                AndroidColor.TRANSPARENT,
                AndroidColor.argb(shadowAlpha, 0, 0, 0),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(
            cropDstRect.left,
            barTop - shadowH,
            cropDstRect.right,
            barTop,
            shadowPaint
        )
    }

    // Crisp hairline separator above the attribution bar
    val dividerPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = dividerColor
        strokeWidth = (2f * s).coerceAtLeast(1.5f)
    }
    canvas.drawLine(0f, barTop, outW.toFloat(), barTop, dividerPaint)

    val playfairTypeface = runCatching {
        ResourcesCompat.getFont(context, R.font.playfair_display)
    }.getOrNull() ?: Typeface.SERIF
    val loraTypeface = runCatching {
        ResourcesCompat.getFont(context, R.font.lora)
    }.getOrNull() ?: Typeface.SERIF
    val sansTypeface = runCatching {
        ResourcesCompat.getFont(context, R.font.plus_jakarta_sans)
    }.getOrNull() ?: Typeface.SANS_SERIF

    // 1. Compact Marginalia logo + "Read in Marginalia" directly under it in Playfair Display font
    val logoColW = (204f * s).coerceAtMost(outW * 0.17f)
    val logoColCenterX = padX + logoColW / 2f

    val brandTextPaint = TextPaint(AndroidPaint.ANTI_ALIAS_FLAG or AndroidPaint.SUBPIXEL_TEXT_FLAG).apply {
        color = fgColor
        typeface = Typeface.create(playfairTypeface, Typeface.BOLD)
        textSize = 21f * s
        textAlign = AndroidPaint.Align.CENTER
    }
    val brandLabel = "Read in Marginalia"
    val measuredBrandW = brandTextPaint.measureText(brandLabel)
    if (measuredBrandW > logoColW - 8f * s && measuredBrandW > 1f) {
        brandTextPaint.textSize *= (logoColW - 8f * s) / measuredBrandW
    }

    // Decode logo without DPI downscaling so all 512x512 pixels are preserved cleanly
    val logoBmp = runCatching {
        val opts = BitmapFactory.Options().apply { inScaled = false }
        BitmapFactory.decodeResource(context.resources, R.drawable.marginalia_logo, opts)
    }.getOrNull()
    val logoSize = (50f * s).coerceAtMost(barH * 0.28f)
    val brandTextH = brandTextPaint.fontSpacing
    val logoBlockGap = 8f * s
    val logoBlockH = logoSize + logoBlockGap + brandTextH
    val logoTop = barTop + (barH - logoBlockH) / 2f

    if (logoBmp != null) {
        val logoPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG or AndroidPaint.FILTER_BITMAP_FLAG or AndroidPaint.DITHER_FLAG).apply {
            colorFilter = PorterDuffColorFilter(fgColor, PorterDuff.Mode.SRC_IN)
        }
        val logoDst = RectF(
            logoColCenterX - logoSize / 2f,
            logoTop,
            logoColCenterX + logoSize / 2f,
            logoTop + logoSize
        )
        canvas.drawBitmap(logoBmp, null, logoDst, logoPaint)
    }

    val brandBaselineY = logoTop + logoSize + logoBlockGap - brandTextPaint.ascent()
    canvas.drawText(brandLabel, logoColCenterX, brandBaselineY, brandTextPaint)

    // 2. Vertical separator beside logo block
    val divX = padX + logoColW + 22f * s
    val divVPad = barH * 0.17f
    canvas.drawLine(divX, barTop + divVPad, divX, barTop + barH - divVPad, dividerPaint)

    // 3. Larger crisp book cover beside the logo block
    val coverH = (barH * 0.78f).coerceAtLeast(80f)
    val coverW = coverH * 0.68f
    val coverLeft = divX + 24f * s
    val coverTop = barTop + (barH - coverH) / 2f
    val coverRect = RectF(coverLeft, coverTop, coverLeft + coverW, coverTop + coverH)
    val cornerRadius = 10f * s

    val coverBmp = coverImagePath?.let { path ->
        runCatching {
            val f = File(path)
            if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
        }.getOrNull()
    }

    val coverClipPath = AndroidPath().apply {
        addRoundRect(coverRect, cornerRadius, cornerRadius, AndroidPath.Direction.CW)
    }
    canvas.save()
    canvas.clipPath(coverClipPath)
    if (coverBmp != null) {
        val srcRatio = coverBmp.width.toFloat() / coverBmp.height.coerceAtLeast(1)
        val dstRatio = coverW / coverH
        val drawRect = if (srcRatio > dstRatio) {
            val scaledW = coverH * srcRatio
            val dx = (scaledW - coverW) / 2f
            RectF(coverLeft - dx, coverTop, coverLeft + coverW + dx, coverTop + coverH)
        } else {
            val scaledH = coverW / srcRatio.coerceAtLeast(0.1f)
            val dy = (scaledH - coverH) / 2f
            RectF(coverLeft, coverTop - dy, coverLeft + coverW, coverTop + coverH + dy)
        }
        val bmpPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG or AndroidPaint.FILTER_BITMAP_FLAG or AndroidPaint.DITHER_FLAG)
        canvas.drawBitmap(coverBmp, null, drawRect, bmpPaint)
    } else {
        val spinePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = spineColorArgb.toInt()
        }
        canvas.drawRect(coverRect, spinePaint)
        val accentPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(72, 255, 255, 255)
        }
        canvas.drawRect(coverLeft, coverTop, coverLeft + coverW * 0.14f, coverTop + coverH, accentPaint)
    }
    canvas.restore()

    val coverBorderPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        color = dividerColor
        strokeWidth = (2f * s).coerceAtLeast(1.5f)
    }
    canvas.drawRoundRect(coverRect, cornerRadius, cornerRadius, coverBorderPaint)

    // 4. Generous space for book title, author, and page number beside the book cover
    val textLeft = coverLeft + coverW + 26f * s
    val textAvailW = (outW - padX - textLeft).roundToInt().coerceAtLeast(120)

    val titlePaint = TextPaint(AndroidPaint.ANTI_ALIAS_FLAG or AndroidPaint.SUBPIXEL_TEXT_FLAG).apply {
        color = fgColor
        typeface = Typeface.create(loraTypeface, Typeface.BOLD)
        textSize = 36f * s
    }
    val authorPaint = TextPaint(AndroidPaint.ANTI_ALIAS_FLAG or AndroidPaint.SUBPIXEL_TEXT_FLAG).apply {
        color = mutedColor
        typeface = sansTypeface
        textSize = 25f * s
    }
    val pagePaint = TextPaint(AndroidPaint.ANTI_ALIAS_FLAG or AndroidPaint.SUBPIXEL_TEXT_FLAG).apply {
        color = mutedColor
        typeface = sansTypeface
        textSize = 23f * s
    }

    val safeTitle = bookTitle.ifBlank { "Untitled Book" }
    val titleLayout = StaticLayout.Builder.obtain(safeTitle, 0, safeTitle.length, titlePaint, textAvailW)
        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
        .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_LTR)
        .setMaxLines(2)
        .setEllipsize(TextUtils.TruncateAt.END)
        .build()

    val authorLayout = if (bookAuthor.isNotBlank()) {
        StaticLayout.Builder.obtain(bookAuthor, 0, bookAuthor.length, authorPaint, textAvailW)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_LTR)
            .setMaxLines(1)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()
    } else null

    val pageText = "$pageLabel $pageNumber"
    val pageLayout = StaticLayout.Builder.obtain(pageText, 0, pageText.length, pagePaint, textAvailW)
        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
        .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_LTR)
        .setMaxLines(1)
        .setEllipsize(TextUtils.TruncateAt.END)
        .build()

    val lineGap = 6f * s
    val totalTextH = titleLayout.height +
        (authorLayout?.let { it.height + lineGap } ?: 0f) +
        pageLayout.height + lineGap
    var curY = barTop + (barH - totalTextH) / 2f

    canvas.save()
    canvas.translate(textLeft, curY)
    titleLayout.draw(canvas)
    canvas.restore()
    curY += titleLayout.height + lineGap

    if (authorLayout != null) {
        canvas.save()
        canvas.translate(textLeft, curY)
        authorLayout.draw(canvas)
        canvas.restore()
        curY += authorLayout.height + lineGap
    }

    canvas.save()
    canvas.translate(textLeft, curY)
    pageLayout.draw(canvas)
    canvas.restore()

    return out
}
