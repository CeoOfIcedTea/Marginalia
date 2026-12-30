package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.example.ui.components.dismissKeyboardOnTapOutside
import com.example.ui.components.glassDialogContainerColor
import com.example.ui.i18n.LocalAppStrings
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

private val RainbowStops = listOf(
    Color(0xFFFF0000),
    Color(0xFFFFFF00),
    Color(0xFF00FF00),
    Color(0xFF00FFFF),
    Color(0xFF0000FF),
    Color(0xFFFF00FF),
    Color(0xFFFF0000)
)

/**
 * Compact circular rainbow wheel button that launches [CustomColorPickerDialog].
 * Reserves a full 48.dp clickable touch target around the visual circle so small toolbar
 * dots in sticky notes, markup docks, and snippets never miss a tap.
 */
@Composable
fun CustomColorTriggerButton(
    selectedArgb: Long,
    presetColors: List<Long>,
    ringColor: Color,
    contentDescription: String,
    testTag: String,
    size: Dp = 26.dp,
    onClick: () -> Unit
) {
    val isCustomActive = selectedArgb !in presetColors
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(4.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(
                    brush = Brush.sweepGradient(RainbowStops)
                )
                .border(
                    width = if (isCustomActive) 2.5.dp else 1.dp,
                    color = if (isCustomActive) ringColor else ringColor.copy(alpha = 0.45f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isCustomActive) {
                Box(
                    modifier = Modifier
                        .size((size - 9.dp).coerceAtLeast(8.dp))
                        .clip(CircleShape)
                        .background(Color(selectedArgb))
                        .border(0.8.dp, ringColor.copy(alpha = 0.6f), CircleShape)
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Colorize,
                    contentDescription = contentDescription,
                    tint = Color.White,
                    modifier = Modifier.size((size.value * 0.56f).dp)
                )
            }
        }
    }
}

/**
 * Converts a touch point on a unit color wheel into `(hueDegrees, saturation)` where
 * sweep angle matches Compose's [Brush.sweepGradient] (`0°` = red at +X, clockwise).
 */
internal fun offsetToWheelHsv(offset: Offset, center: Offset, radius: Float): Pair<Float, Float> {
    if (radius <= 0f) return 0f to 0f
    val dx = offset.x - center.x
    val dy = offset.y - center.y
    val dist = hypot(dx, dy).coerceAtMost(radius)
    val sat = (dist / radius).coerceIn(0f, 1f)
    var angleDeg = (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat()
    if (angleDeg < 0f) angleDeg += 360f
    return angleDeg to sat
}

/**
 * Maps a touch coordinate `(touchX, touchY)` inside a `(viewportWidth x viewportHeight)` view
 * to clamped integer `(bmpX, bmpY)` coordinates inside a `(bitmapWidth x bitmapHeight)` bitmap.
 */
internal fun mapTouchToBitmapPixel(
    touchX: Float,
    touchY: Float,
    viewportWidth: Float,
    viewportHeight: Float,
    bitmapWidth: Int,
    bitmapHeight: Int
): Pair<Int, Int> {
    val safeW = viewportWidth.coerceAtLeast(1f)
    val safeH = viewportHeight.coerceAtLeast(1f)
    val maxX = (bitmapWidth - 1).coerceAtLeast(0)
    val maxY = (bitmapHeight - 1).coerceAtLeast(0)
    val px = ((touchX / safeW) * bitmapWidth).toInt().coerceIn(0, maxX)
    val py = ((touchY / safeH) * bitmapHeight).toInt().coerceIn(0, maxY)
    return px to py
}

/**
 * Samples the opaque ARGB color (`0xFFRRGGBB`) from [bitmap] at `(touchX, touchY)`.
 */
internal fun sampleBitmapColorArgb(
    bitmap: Bitmap,
    touchX: Float,
    touchY: Float,
    viewportWidth: Float,
    viewportHeight: Float
): Long {
    if (bitmap.width <= 0 || bitmap.height <= 0) return 0xFF000000L
    val (px, py) = mapTouchToBitmapPixel(
        touchX = touchX,
        touchY = touchY,
        viewportWidth = viewportWidth,
        viewportHeight = viewportHeight,
        bitmapWidth = bitmap.width,
        bitmapHeight = bitmap.height
    )
    val pixelInt = bitmap.getPixel(px, py)
    return 0xFF000000L or (pixelInt.toLong() and 0x00FFFFFFL)
}

@Composable
private fun ColorWheelCanvas(
    hue: Float,
    saturation: Float,
    brightness: Float,
    onPickHueSat: (hue: Float, saturation: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = Color(AndroidColor.HSVToColor(floatArrayOf(hue, saturation, brightness)))
    val outlineColor = MaterialTheme.colorScheme.outline
    val insetPx = with(LocalDensity.current) { 4.dp.toPx() }

    Canvas(
        modifier = modifier
            .pointerInput(insetPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val radius = (min(cx, cy) - insetPx).coerceAtLeast(10f)
                    val center = Offset(cx, cy)
                    down.consume()
                    val (h0, s0) = offsetToWheelHsv(down.position, center, radius)
                    onPickHueSat(h0, s0)

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: event.changes.firstOrNull()
                            ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        change.consume()
                        val (h, s) = offsetToWheelHsv(change.position, center, radius)
                        onPickHueSat(h, s)
                    }
                }
            }
            .testTag("color_wheel_picker")
    ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = (min(size.width, size.height) / 2f - 4.dp.toPx()).coerceAtLeast(10f)

        // Outer sweep hue gradient
        drawCircle(
            brush = Brush.sweepGradient(colors = RainbowStops, center = center),
            radius = radius,
            center = center
        )
        // Radial white center for saturation blending
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, Color.White.copy(alpha = 0f)),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )
        // Cap dim veil at 0.72f so hues remain readable even when opening from black ink
        val dimAlpha = ((1f - brightness) * 0.72f).coerceIn(0f, 0.72f)
        if (dimAlpha > 0.01f) {
            drawCircle(
                color = Color.Black.copy(alpha = dimAlpha),
                radius = radius,
                center = center
            )
        }
        // Subtle frosted rim around the wheel
        drawCircle(
            color = outlineColor.copy(alpha = 0.55f),
            radius = radius,
            center = center,
            style = Stroke(width = 1.5.dp.toPx())
        )

        // Selection reticle
        val rad = (hue * PI / 180.0)
        val thumbX = center.x + (cos(rad) * radius * saturation).toFloat()
        val thumbY = center.y + (sin(rad) * radius * saturation).toFloat()
        val thumbCenter = Offset(thumbX, thumbY)

        drawCircle(
            color = Color.Black.copy(alpha = 0.35f),
            radius = 12.dp.toPx(),
            center = thumbCenter,
            style = Stroke(width = 3.dp.toPx())
        )
        drawCircle(
            color = activeColor,
            radius = 9.5.dp.toPx(),
            center = thumbCenter
        )
        drawCircle(
            color = Color.White,
            radius = 10.5.dp.toPx(),
            center = thumbCenter,
            style = Stroke(width = 2.4.dp.toPx())
        )
    }
}

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

private suspend fun captureWindowPixelsForEyedropper(
    window: Window?,
    fallbackView: View,
    fallbackBitmap: Bitmap?
): Bitmap? {
    val decor = window?.decorView ?: fallbackView.rootView
    val w = decor.width.takeIf { it > 0 } ?: fallbackView.width
    val h = decor.height.takeIf { it > 0 } ?: fallbackView.height
    if (w <= 0 || h <= 0) {
        return fallbackBitmap?.let { bmp ->
            if (bmp.config == Bitmap.Config.HARDWARE) bmp.copy(Bitmap.Config.ARGB_8888, false) else bmp
        }
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && window != null) {
        val dest = runCatching { Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888) }.getOrNull()
        if (dest != null) {
            val ok = withTimeoutOrNull(650L) {
                suspendCancellableCoroutine { cont ->
                    runCatching {
                        PixelCopy.request(
                            window,
                            dest,
                            { result ->
                                if (cont.isActive) cont.resume(result == PixelCopy.SUCCESS)
                            },
                            Handler(Looper.getMainLooper())
                        )
                    }.onFailure {
                        if (cont.isActive) cont.resume(false)
                    }
                }
            } == true
            if (ok) return dest
            dest.recycle()
        }
    }

    val drawn = runCatching {
        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { bmp ->
            val canvas = AndroidCanvas(bmp)
            decor.draw(canvas)
        }
    }.getOrNull()
    if (drawn != null) return drawn

    return fallbackBitmap?.let { bmp ->
        if (bmp.config == Bitmap.Config.HARDWARE) bmp.copy(Bitmap.Config.ARGB_8888, false) else bmp
    }
}

@Composable
fun CustomColorPickerDialog(
    title: String,
    initialColorArgb: Long,
    onColorSelected: (Long) -> Unit,
    onDismiss: () -> Unit,
    screenSampleFallbackBitmap: Bitmap? = null
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val hostView = LocalView.current

    var isScreenPicking by remember { mutableStateOf(false) }
    var capturedScreenBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(isScreenPicking) {
        if (isScreenPicking) {
            // Wait for AlertDialog window & scrim to vanish cleanly before capturing screen pixels
            withFrameNanos {}
            withFrameNanos {}
            delay(45L)
            val activityWindow = context.findHostActivity()?.window
            val bmp = captureWindowPixelsForEyedropper(
                window = activityWindow,
                fallbackView = hostView,
                fallbackBitmap = screenSampleFallbackBitmap
            )
            if (bmp != null) {
                capturedScreenBitmap = bmp
            } else {
                isScreenPicking = false
            }
        } else {
            capturedScreenBitmap = null
        }
    }

    if (isScreenPicking) {
        ScreenColorPickerOverlay(
            capturedBitmap = capturedScreenBitmap,
            initialColorArgb = initialColorArgb,
            hintText = strings.colorPickerScreenHint,
            releaseText = strings.colorPickerReleaseToSelect,
            cancelCd = strings.actionCancel,
            onPicked = { pickedArgb ->
                isScreenPicking = false
                capturedScreenBitmap = null
                onColorSelected(pickedArgb)
                onDismiss()
            },
            onCancel = {
                isScreenPicking = false
                capturedScreenBitmap = null
            }
        )
        return
    }

    val initialHsv = remember(initialColorArgb) {
        val hsv = FloatArray(3)
        AndroidColor.colorToHSV(Color(initialColorArgb).toArgb(), hsv)
        hsv
    }
    var hue by remember(initialColorArgb) { mutableFloatStateOf(initialHsv[0].coerceIn(0f, 360f)) }
    var saturation by remember(initialColorArgb) { mutableFloatStateOf(initialHsv[1].coerceIn(0f, 1f)) }
    var value by remember(initialColorArgb) { mutableFloatStateOf(initialHsv[2].coerceIn(0f, 1f)) }

    val activeColorInt = AndroidColor.HSVToColor(floatArrayOf(hue, saturation, value))
    val activeColor = Color(activeColorInt)
    val activeArgbLong = (0xFF000000L or (activeColorInt.toLong() and 0x00FFFFFFL))

    var hexInput by remember(initialColorArgb) {
        mutableStateOf(String.format(Locale.US, "%06X", activeColorInt and 0x00FFFFFF))
    }

    fun syncHexFromHsv() {
        val cInt = AndroidColor.HSVToColor(floatArrayOf(hue, saturation, value))
        hexInput = String.format(Locale.US, "%06X", cInt and 0x00FFFFFF)
    }

    val hueColor = Color(AndroidColor.HSVToColor(floatArrayOf(hue, 1f, 1f)))
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        focusedLabelColor = MaterialTheme.colorScheme.primary,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        cursorColor = MaterialTheme.colorScheme.primary,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = glassDialogContainerColor(),
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        title = {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .dismissKeyboardOnTapOutside()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Screen Eyedropper Button — lets the user drag across the real screen & pick any pixel
                FilledTonalButton(
                    onClick = { isScreenPicking = true },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_color_screen_picker_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Colorize,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.colorPickerPickFromScreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Interactive 2D Color Wheel
                ColorWheelCanvas(
                    hue = hue,
                    saturation = saturation,
                    brightness = value,
                    onPickHueSat = { h, s ->
                        hue = h
                        saturation = s
                        // Auto-lift brightness if user picks a color from the wheel while starting from black ink
                        if (value < 0.25f && s > 0.12f) {
                            value = 0.95f
                        }
                        syncHexFromHsv()
                    },
                    modifier = Modifier.size(198.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(activeColor)
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                                RoundedCornerShape(14.dp)
                            )
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = hexInput,
                            onValueChange = { raw ->
                                val clean = raw.uppercase(Locale.US).filter { it in "0123456789ABCDEF" }.take(6)
                                hexInput = clean
                                if (clean.length == 6) {
                                    runCatching {
                                        val parsed = AndroidColor.parseColor("#$clean")
                                        val hsv = FloatArray(3)
                                        AndroidColor.colorToHSV(parsed, hsv)
                                        hue = hsv[0]
                                        saturation = hsv[1]
                                        value = hsv[2]
                                    }
                                }
                            },
                            prefix = { Text("#") },
                            label = { Text(strings.colorPickerHexLabel) },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f).testTag("custom_color_hex_input")
                        )
                    }
                }

                GradientSliderRow(
                    label = strings.colorPickerBright,
                    sliderValue = value,
                    valueRange = 0f..1f,
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Black,
                            Color(AndroidColor.HSVToColor(floatArrayOf(hue, saturation, 1f)))
                        )
                    ),
                    onValueChange = {
                        value = it
                        syncHexFromHsv()
                    }
                )

                // Quick curated shade strip for fast picking
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val quickTones = listOf(
                        Color(AndroidColor.HSVToColor(floatArrayOf(hue, 0.25f, 1f))),
                        Color(AndroidColor.HSVToColor(floatArrayOf(hue, 0.85f, 0.72f))),
                        hueColor,
                        Color.White,
                        Color(0xFF64748B),
                        Color(0xFF18181B)
                    )
                    quickTones.forEach { actualTone ->
                        val toneInt = actualTone.toArgb()
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable {
                                    val hsv = FloatArray(3)
                                    AndroidColor.colorToHSV(toneInt, hsv)
                                    hue = hsv[0]
                                    saturation = hsv[1]
                                    value = hsv[2]
                                    syncHexFromHsv()
                                }
                                .padding(4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(actualTone)
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                        CircleShape
                                    )
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onColorSelected(activeArgbLong)
                    onDismiss()
                },
                modifier = Modifier.testTag("custom_color_apply_button")
            ) {
                Text(strings.colorPickerApply)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.actionCancel)
            }
        }
    )
}

@Composable
private fun ScreenColorPickerOverlay(
    capturedBitmap: Bitmap?,
    initialColorArgb: Long,
    hintText: String,
    releaseText: String,
    cancelCd: String,
    onPicked: (Long) -> Unit,
    onCancel: () -> Unit
) {
    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler { onCancel() }

        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            dialogWindow?.let { w ->
                WindowCompat.setDecorFitsSystemWindows(w, false)
                w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                w.setDimAmount(0f)
                w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                w.setBackgroundDrawable(ColorDrawable(AndroidColor.TRANSPARENT))
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    w.attributes = w.attributes.apply {
                        layoutInDisplayCutoutMode =
                            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
                }
            }
        }

        if (capturedBitmap == null) {
            Box(modifier = Modifier.fillMaxSize())
            return@Dialog
        }

        val imageBitmap: ImageBitmap = remember(capturedBitmap) { capturedBitmap.asImageBitmap() }
        val density = LocalDensity.current
        var pointerPos by remember { mutableStateOf<Offset?>(null) }
        var pickedArgb by remember { mutableStateOf(initialColorArgb) }
        var pickedPixel by remember { mutableStateOf(0 to 0) }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .testTag("screen_color_picker_overlay")
        ) {
            val viewW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val viewH = constraints.maxHeight.toFloat().coerceAtLeast(1f)

            // Full-bleed screen snapshot + drag-to-pick gesture surface
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(capturedBitmap, viewW, viewH) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()

                            fun sampleAt(pos: Offset) {
                                val clampedPos = Offset(
                                    x = pos.x.coerceIn(0f, viewW - 1f),
                                    y = pos.y.coerceIn(0f, viewH - 1f)
                                )
                                pointerPos = clampedPos
                                pickedPixel = mapTouchToBitmapPixel(
                                    touchX = clampedPos.x,
                                    touchY = clampedPos.y,
                                    viewportWidth = viewW,
                                    viewportHeight = viewH,
                                    bitmapWidth = capturedBitmap.width,
                                    bitmapHeight = capturedBitmap.height
                                )
                                pickedArgb = sampleBitmapColorArgb(
                                    bitmap = capturedBitmap,
                                    touchX = clampedPos.x,
                                    touchY = clampedPos.y,
                                    viewportWidth = viewW,
                                    viewportHeight = viewH
                                )
                            }

                            sampleAt(down.position)
                            var finalArgb = pickedArgb

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                    ?: event.changes.firstOrNull()
                                    ?: break
                                change.consume()
                                if (!change.pressed) {
                                    sampleAt(change.position)
                                    finalArgb = pickedArgb
                                    break
                                }
                                sampleAt(change.position)
                                finalArgb = pickedArgb
                            }

                            pointerPos = null
                            onPicked(finalArgb)
                        }
                    }
            ) {
                Image(
                    bitmap = imageBitmap,
                    contentDescription = hintText,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Finger reticle + Live Color Preview Popup (Magnifier Loupe + Color Swatch + Hex)
            val touch = pointerPos
            if (touch != null) {
                val chosenColor = Color(pickedArgb)
                val ringContrast = if (chosenColor.luminance() > 0.55f) Color.Black else Color.White

                // Precision crosshair reticle directly at fingertip
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.65f),
                        radius = 16.dp.toPx(),
                        center = touch,
                        style = Stroke(width = 3.dp.toPx())
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 14.5.dp.toPx(),
                        center = touch,
                        style = Stroke(width = 2.dp.toPx())
                    )
                    drawCircle(
                        color = chosenColor,
                        radius = 4.dp.toPx(),
                        center = touch
                    )
                }

                // Floating live preview popup positioned above finger (flips below if near top)
                val popupW = 198.dp
                val popupH = 82.dp
                val popupWPx = with(density) { popupW.toPx() }
                val popupHPx = with(density) { popupH.toPx() }
                val marginPx = with(density) { 12.dp.toPx() }
                val fingerGapPx = with(density) { 46.dp.toPx() }

                val popupX = (touch.x - popupWPx / 2f)
                    .coerceIn(marginPx, (viewW - popupWPx - marginPx).coerceAtLeast(marginPx))
                val aboveY = touch.y - popupHPx - fingerGapPx
                val popupY = if (aboveY >= marginPx * 2f) {
                    aboveY
                } else {
                    (touch.y + fingerGapPx).coerceAtMost((viewH - popupHPx - marginPx).coerceAtLeast(marginPx))
                }

                val hexCode = String.format(Locale.US, "#%06X", pickedArgb.toInt() and 0x00FFFFFF)

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xF215181F),
                    shadowElevation = 14.dp,
                    modifier = Modifier
                        .offset { IntOffset(popupX.roundToInt(), popupY.roundToInt()) }
                        .width(popupW)
                        .height(popupH)
                        .border(1.5.dp, chosenColor.copy(alpha = 0.9f), RoundedCornerShape(20.dp))
                        .testTag("screen_color_picker_popup")
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Zoomed 9x9 pixel loupe around sampled point
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .border(2.5.dp, chosenColor, CircleShape)
                                    .border(1.dp, ringContrast.copy(alpha = 0.45f), CircleShape)
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val patchHalf = 6
                                    val patchSpan = patchHalf * 2 + 1
                                    val srcLeft = (pickedPixel.first - patchHalf).coerceIn(
                                        0,
                                        (capturedBitmap.width - patchSpan).coerceAtLeast(0)
                                    )
                                    val srcTop = (pickedPixel.second - patchHalf).coerceIn(
                                        0,
                                        (capturedBitmap.height - patchSpan).coerceAtLeast(0)
                                    )
                                    val srcW = min(patchSpan, capturedBitmap.width - srcLeft).coerceAtLeast(1)
                                    val srcH = min(patchSpan, capturedBitmap.height - srcTop).coerceAtLeast(1)
                                    drawImage(
                                        image = imageBitmap,
                                        srcOffset = IntOffset(srcLeft, srcTop),
                                        srcSize = IntSize(srcW, srcH),
                                        dstOffset = IntOffset.Zero,
                                        dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                                        filterQuality = FilterQuality.None
                                    )
                                    val cellW = size.width / srcW
                                    val cellH = size.height / srcH
                                    val centerCellX = (pickedPixel.first - srcLeft) * cellW
                                    val centerCellY = (pickedPixel.second - srcTop) * cellH
                                    drawRect(
                                        color = ringContrast,
                                        topLeft = Offset(centerCellX, centerCellY),
                                        size = Size(cellW, cellH),
                                        style = Stroke(width = 1.6.dp.toPx())
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(chosenColor)
                                            .border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape)
                                    )
                                    Text(
                                        text = hexCode,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                                Text(
                                    text = releaseText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.78f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Floating instruction + Cancel pill at top (hidden while actively dragging near top or unobtrusive)
            if (touch == null) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xE615181F),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 12.dp, start = 14.dp, end = 14.dp)
                        .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Colorize,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = hintText,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        IconButton(
                            onClick = onCancel,
                            modifier = Modifier.testTag("screen_color_picker_cancel")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = cancelCd,
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GradientSliderRow(
    label: String,
    sliderValue: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    brush: Brush,
    onValueChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Box(
            modifier = Modifier.fillMaxWidth().height(36.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .padding(horizontal = 4.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .border(
                        0.8.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                        RoundedCornerShape(7.dp)
                    )
            ) {
                drawRoundRect(
                    brush = brush,
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                )
            }
            Slider(
                value = sliderValue,
                onValueChange = onValueChange,
                valueRange = valueRange,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = Color.Transparent,
                    inactiveTrackColor = Color.Transparent
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
