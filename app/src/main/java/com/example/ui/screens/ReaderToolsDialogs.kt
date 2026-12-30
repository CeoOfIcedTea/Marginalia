package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FilterBAndW
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LinearScale
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import kotlin.math.abs
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardOptions
import com.example.data.model.ReaderPaperTheme
import com.example.data.model.ReaderSettings
import com.example.ui.components.ReadingRoomBackdrop
import com.example.ui.components.dismissKeyboardOnTapOutside
import com.example.ui.components.glassDialogContainerColor
import com.example.ui.components.glassFilterChipColors
import com.example.ui.components.glassScrimColor
import com.example.ui.components.glassSheetContainerColor
import com.example.ui.components.glassSurface
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.adaptiveSp
import com.example.ui.theme.readerColorScheme
import kotlinx.coroutines.delay
import kotlin.math.ceil
import kotlin.math.roundToInt

fun buildBionicText(raw: String): AnnotatedString {
    return buildAnnotatedString {
        var i = 0
        while (i < raw.length) {
            if (raw[i].isLetterOrDigit()) {
                val start = i
                while (i < raw.length && (raw[i].isLetterOrDigit() || raw[i] == '\'' || raw[i] == '’')) {
                    i++
                }
                val word = raw.substring(start, i)
                val boldLen = when {
                    word.length <= 1 -> 1
                    word.length <= 3 -> 1
                    word.length <= 6 -> 2
                    else -> ceil(word.length * 0.42).toInt().coerceAtLeast(3)
                }.coerceAtMost(word.length)
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(word.substring(0, boldLen))
                }
                if (boldLen < word.length) {
                    append(word.substring(boldLen))
                }
            } else {
                append(raw[i])
                i++
            }
        }
    }
}

internal data class ReadingRulerPalette(
    val bandColor: Color,
    val guideLineColor: Color,
    val handleColor: Color,
    val strokeColor: Color
)

/**
 * Dedicated colors for the Reading Ruler overlay that depend strictly on the ruler's own
 * Light/Dark toggle—completely independent of page paper tone and app theme.
 */
internal fun readingRulerPalette(isDark: Boolean): ReadingRulerPalette =
    if (isDark) {
        ReadingRulerPalette(
            bandColor = Color(0xFF11151D),
            guideLineColor = Color(0xFF181D27),
            handleColor = Color(0xFF222938),
            strokeColor = Color(0xFF94A3B8).copy(alpha = 0.52f)
        )
    } else {
        ReadingRulerPalette(
            bandColor = Color(0xFFEFF3F8),
            guideLineColor = Color(0xFFFFFFFF),
            handleColor = Color(0xFFF8FAFC),
            strokeColor = Color(0xFF64748B).copy(alpha = 0.52f)
        )
    }

@Composable
fun ReadingRulerOverlay(
    fraction: Float,
    isDark: Boolean = false,
    onFractionChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = readingRulerPalette(isDark)
    val density = LocalDensity.current
    val grabHeight = 96.dp
    val grabHeightPx = with(density) { grabHeight.toPx() }
    val bandHeight = 52.dp
    val latestOnFractionChange by rememberUpdatedState(onFractionChange)

    var localFraction by remember { mutableFloatStateOf(fraction.coerceIn(0.08f, 0.90f)) }
    var isDragging by remember { mutableStateOf(false) }

    LaunchedEffect(fraction) {
        if (!isDragging) {
            localFraction = fraction.coerceIn(0.08f, 0.90f)
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val maxHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val rulerCenterY = localFraction * maxHeightPx
        val topOffsetPx = (rulerCenterY - grabHeightPx / 2f)
            .coerceIn(0f, (maxHeightPx - grabHeightPx).coerceAtLeast(0f))
        val latestTopOffsetPx by rememberUpdatedState(topOffsetPx)

        // Only the 96.dp grab band intercepts touches so reading/flipping/scrolling outside works normally
        Box(
            modifier = Modifier
                .offset { IntOffset(0, topOffsetPx.roundToInt()) }
                .fillMaxWidth()
                .height(grabHeight)
                .pointerInput(maxHeightPx, grabHeightPx) {
                    val touchSlop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        // Convert local pointer position into invariant parent-space Y coordinate
                        val startFingerY = latestTopOffsetPx + down.position.y
                        val startFraction = localFraction
                        // Lower sensitivity (0.55f) keeps ruler drag calm, steady, and precise
                        val dragSensitivity = 0.55f
                        var movedPastSlop = false

                        while (true) {
                            val event = awaitPointerEvent()
                            val pointer = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                                ?: break

                            if (!pointer.pressed) {
                                if (movedPastSlop) {
                                    pointer.consume()
                                    isDragging = false
                                    latestOnFractionChange(localFraction)
                                }
                                break
                            }

                            val currentFingerY = latestTopOffsetPx + pointer.position.y
                            val totalDy = currentFingerY - startFingerY

                            if (!movedPastSlop && abs(totalDy) > touchSlop) {
                                movedPastSlop = true
                                isDragging = true
                            }

                            if (movedPastSlop) {
                                pointer.consume()
                                val next = (startFraction + (totalDy * dragSensitivity) / maxHeightPx)
                                    .coerceIn(0.08f, 0.90f)
                                localFraction = next
                            }
                        }

                        if (isDragging) {
                            isDragging = false
                            latestOnFractionChange(localFraction)
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(bandHeight)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                palette.bandColor.copy(alpha = if (isDragging) 0.52f else 0.38f),
                                palette.bandColor.copy(alpha = if (isDragging) 0.68f else 0.54f),
                                Color.Transparent
                            )
                        )
                    )
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth()
                        .height(if (isDragging) 3.dp else 2.5.dp)
                        .background(palette.guideLineColor.copy(alpha = if (isDragging) 1f else 0.94f))
                        .border(0.5.dp, palette.strokeColor)
                )
                Surface(
                    shape = CircleShape,
                    color = palette.handleColor.copy(alpha = if (isDragging) 1f else 0.96f),
                    border = BorderStroke(0.75.dp, palette.strokeColor),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 10.dp)
                        .size(width = 28.dp, height = if (isDragging) 10.dp else 8.dp)
                ) {}
                Surface(
                    shape = CircleShape,
                    color = palette.handleColor.copy(alpha = if (isDragging) 1f else 0.96f),
                    border = BorderStroke(0.75.dp, palette.strokeColor),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 10.dp)
                        .size(width = 28.dp, height = if (isDragging) 10.dp else 8.dp)
                ) {}
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReaderToolsDockSheet(
    isVisualDocument: Boolean,
    pageWordCount: Int,
    readerSettings: ReaderSettings,
    isTtsSpeaking: Boolean,
    isTtsReady: Boolean,
    onToggleTts: () -> Unit,
    onUpdateSettings: (ReaderSettings) -> Unit,
    onOpenDictionary: () -> Unit,
    onOpenCollectQuote: () -> Unit,
    onDismiss: () -> Unit
) {

    val strings = LocalAppStrings.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = glassSheetContainerColor(),
        contentColor = MaterialTheme.colorScheme.onSurface,
        scrimColor = glassScrimColor()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Build,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = strings.toolsTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (!isVisualDocument && pageWordCount > 0) {
                    val estSeconds = ((pageWordCount / 220f) * 60f).roundToInt().coerceAtLeast(10)
                    val timeLabel = if (estSeconds >= 60) {
                        "${estSeconds / 60}${strings.studioMinutesShort}"
                    } else {
                        "${estSeconds}s"
                    }
                    Box(
                        modifier = Modifier.glassSurface(
                            shape = CircleShape,
                            elevation = 4.dp,
                            topAlpha = 0.82f,
                            bottomAlpha = 0.64f
                        )
                    ) {
                        Text(
                            text = "$pageWordCount • ~$timeLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Read Aloud (TTS)
            if (!isVisualDocument) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassSurface(
                            shape = RoundedCornerShape(18.dp),
                            elevation = 6.dp,
                            topAlpha = 0.78f,
                            bottomAlpha = 0.58f
                        )
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = strings.toolsListenTts,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        if (!isTtsReady) strings.browserLoading else if (isTtsSpeaking) strings.readerSpeakingLabel else strings.toolsListenTts,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Button(
                                onClick = onToggleTts,
                                enabled = isTtsReady
                            ) {
                                Icon(
                                    imageVector = if (isTtsSpeaking) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isTtsSpeaking) strings.actionStop else strings.actionPlay)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(strings.optionsTtsSpeed, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(String.format("%.1fx", readerSettings.ttsSpeed), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Slider(
                            value = readerSettings.ttsSpeed,
                            onValueChange = { onUpdateSettings(readerSettings.copy(ttsSpeed = it)) },
                            valueRange = 0.6f..1.9f
                        )
                    }
                }
            }

            // Quick Actions Row (Dictionary, Collect Quote)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = {
                    onDismiss()
                    onOpenDictionary()
                }) {
                    Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.toolsDictionaryWeb)
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenCollectQuote()
                    },
                    modifier = Modifier.testTag("reader_tools_collect_quote_button")
                ) {
                    Icon(Icons.Rounded.FormatQuote, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.toolsCollectQuote)
                }
            }

            // Reading Enhancers & Visual Filters
            if (!isVisualDocument) {
                ToolToggleRow(
                    icon = Icons.Rounded.CenterFocusStrong,
                    title = strings.optionsBionicFocus,
                    subtitle = strings.optionsBionicFocusSubtitle,
                    checked = readerSettings.bionicReading,
                    onCheckedChange = { onUpdateSettings(readerSettings.copy(bionicReading = it)) }
                )
            }

            ToolToggleRow(
                icon = Icons.Rounded.LinearScale,
                title = strings.optionsReadingRuler,
                subtitle = strings.optionsReadingRulerSubtitle,
                checked = readerSettings.readingRuler,
                onCheckedChange = { onUpdateSettings(readerSettings.copy(readingRuler = it)) }
            )

            if (readerSettings.readingRuler) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 32.dp, top = 2.dp, bottom = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = strings.optionsReadingRuler,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = !readerSettings.rulerIsDark,
                            onClick = { onUpdateSettings(readerSettings.copy(rulerIsDark = false)) },
                            label = { Text(strings.optionsRulerLight) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.LightMode,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = glassFilterChipColors(),
                            modifier = Modifier.testTag("ruler_light_mode_chip")
                        )
                        FilterChip(
                            selected = readerSettings.rulerIsDark,
                            onClick = { onUpdateSettings(readerSettings.copy(rulerIsDark = true)) },
                            label = { Text(strings.optionsRulerDark) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.DarkMode,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = glassFilterChipColors(),
                            modifier = Modifier.testTag("ruler_dark_mode_chip")
                        )
                    }
                }
            }

            ToolToggleRow(
                icon = Icons.Rounded.FilterBAndW,
                title = strings.optionsEInkMode,
                subtitle = strings.optionsEInkModeSubtitle,
                checked = readerSettings.eInkGrayscale,
                onCheckedChange = { onUpdateSettings(readerSettings.copy(eInkGrayscale = it)) }
            )

            if (isVisualDocument) {
                ToolToggleRow(
                    icon = Icons.Rounded.Contrast,
                    title = strings.optionsInvertPdf,
                    subtitle = strings.optionsInvertPdfSubtitle,
                    checked = readerSettings.invertVisualColors,
                    onCheckedChange = { onUpdateSettings(readerSettings.copy(invertVisualColors = it)) }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = strings.toolsRotatePage,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text("${readerSettings.visualRotationDeg}°", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    OutlinedButton(onClick = {
                        val nextRot = (readerSettings.visualRotationDeg + 90) % 360
                        onUpdateSettings(readerSettings.copy(visualRotationDeg = nextRot))
                    }) {
                        Text("${strings.toolsRotatePage} 90°")
                    }
                }
            }


        }
    }
}

@Composable
private fun ToolToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(modifier = Modifier.weight(1f).padding(end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun CollectQuoteDialog(
    bookTitle: String,
    defaultPageNumber: Int,
    totalPages: Int,
    onSaveQuote: (pageNumber: Int, quoteText: String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val maxPage = totalPages.coerceAtLeast(1)
    var quoteText by remember { mutableStateOf("") }
    var pageInput by remember(defaultPageNumber) {
        mutableStateOf(defaultPageNumber.coerceIn(1, maxPage).toString())
    }
    val parsedPage = pageInput.trim().toIntOrNull()?.coerceIn(1, maxPage)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = glassDialogContainerColor(),
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        title = { Text(strings.quoteDialogTitle) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .dismissKeyboardOnTapOutside()
            ) {
                Text(
                    text = bookTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedTextField(
                    value = pageInput,
                    onValueChange = { raw ->
                        pageInput = raw.filter { it.isDigit() }.take(5)
                    },
                    label = { Text("${strings.readerPageLabel} (1–$maxPage)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("collect_quote_page_input")
                )
                OutlinedTextField(
                    value = quoteText,
                    onValueChange = { quoteText = it },
                    label = { Text(strings.quoteDialogTitle) },
                    placeholder = { Text(strings.quoteDialogHint) },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("collect_quote_text_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = quoteText.trim()
                    val finalPage = parsedPage ?: defaultPageNumber.coerceIn(1, maxPage)
                    if (trimmed.isNotBlank()) {
                        onSaveQuote(finalPage, trimmed)
                        onDismiss()
                    }
                },
                enabled = quoteText.isNotBlank() && parsedPage != null,
                modifier = Modifier.testTag("collect_quote_save_button")
            ) { Text(strings.quoteDialogSave) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.actionCancel) }
        }
    )
}

@Composable
fun EyeRestBreathingOverlay(
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var secondsLeft by remember { mutableIntStateOf(20) }
    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
        }
    }

    val transition = rememberInfiniteTransition(label = "eye_rest_breath")
    val breathScale by transition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_circle"
    )

    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val primary = MaterialTheme.colorScheme.primary

    CompositionLocalProvider(LocalContentColor provides onSurface) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = {}),
            contentAlignment = Alignment.Center
        ) {
            ReadingRoomBackdrop()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(com.example.ui.components.glassScrimColor())
            )

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 42.dp, end = 20.dp)
                    .glassSurface(shape = CircleShape, elevation = 8.dp)
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = strings.actionClose,
                        tint = onSurface
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier
                    .padding(24.dp)
                    .glassSurface(
                        shape = RoundedCornerShape(30.dp),
                        elevation = 16.dp,
                        topAlpha = 0.86f,
                        bottomAlpha = 0.70f
                    )
                    .padding(28.dp)
            ) {
                Text(
                    text = strings.eyeRestTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = strings.eyeRestSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Box(
                    modifier = Modifier
                        .size(186.dp)
                        .clip(CircleShape)
                        .background(primary.copy(alpha = 0.14f))
                        .border(2.dp, primary.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size((144 * breathScale).dp)
                            .clip(CircleShape)
                            .background(primary.copy(alpha = 0.24f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (secondsLeft > 0) "${secondsLeft}s" else strings.actionDone,
                            fontSize = adaptiveSp(26f),
                            fontWeight = FontWeight.Bold,
                            color = onSurface
                        )
                    }
                }

                Button(onClick = onDismiss) {
                    Text(if (secondsLeft > 0) strings.eyeRestDone else strings.actionDone)
                }
            }
        }
    }
}
