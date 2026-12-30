package com.example.ui.components

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.zIndex
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin
import com.example.R
import com.example.ai.AiStreamState
import com.example.data.model.BookEntity
import com.example.data.model.CategoryEntity
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.ui.screens.CustomColorPickerDialog
import com.example.ui.screens.CustomColorTriggerButton
import com.example.ui.components.dismissKeyboardOnTapOutside
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.adaptiveSp
import kotlinx.coroutines.launch
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BookDetailModal(
    book: BookEntity?,
    categories: List<CategoryEntity>,
    isDarkMode: Boolean = false,
    summaryState: AiStreamState = AiStreamState.Idle,
    onGenerateSummary: (BookEntity) -> Unit = {},
    onDismiss: () -> Unit,
    onReadBook: (BookEntity) -> Unit,
    onOpenAtPage: (BookEntity, Int) -> Unit,
    onToggleFavorite: (BookEntity) -> Unit,
    onAssignCategory: (Long, Long?) -> Unit,
    onUpdateMetadata: (Long, String, String, Long, Long) -> Unit,
    onResetProgress: (Long) -> Unit,
    onDeleteBook: (BookEntity) -> Unit
) {
    if (book != null) {
        BackHandler { onDismiss() }
    }

    AnimatedVisibility(
        visible = book != null,
        enter = fadeIn(tween(240)) + scaleIn(
            initialScale = 0.84f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy)
        ),
        exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.9f, animationSpec = tween(180))
    ) {
        if (book == null) return@AnimatedVisibility

        val context = LocalContext.current
        val strings = LocalAppStrings.current
        val scope = rememberCoroutineScope()
        val coverBitmap = rememberCoverBitmap(book.coverImagePath)
        val spineColor = Color(book.spineColorArgb)
        val isDark = isDarkMode || (MaterialTheme.colorScheme.surface.luminance() < 0.5f)
        var showEditDialog by remember(book.id) { mutableStateOf(false) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(glassScrimColor())
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .immersiveTopPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            var isInteracting by remember(book.id) { mutableStateOf(false) }
            val rotX = remember(book.id) { Animatable(4f) }
            val rotY = remember(book.id) { Animatable(-14f) }
            val bookScale = remember(book.id) { Animatable(1f) }
            val offsetX = remember(book.id) { Animatable(0f) }
            val offsetY = remember(book.id) { Animatable(0f) }

            val rotDeltaY = abs(rotY.value - (-14f))
            val rotDeltaX = abs(rotX.value - 4f)
            val zoomDelta = ((bookScale.value - 1f) * 3.2f).coerceAtLeast(0f)
            val panDelta = ((abs(offsetX.value) + abs(offsetY.value)) / 80f)
            val interactionFactor = (
                (rotDeltaY / 22f) +
                    (rotDeltaX / 16f) +
                    zoomDelta +
                    panDelta +
                    if (isInteracting) 0.15f else 0f
                ).coerceIn(0f, 1f)
            val contentAlpha = (1f - interactionFactor).coerceIn(0f, 1f)

            Column(
                modifier = Modifier
                    .widthIn(max = 580.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .verticalScroll(rememberScrollState(), enabled = !isInteracting)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top quick actions row (fades cleanly while zooming/rotating)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = contentAlpha },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.glassSurface(shape = CircleShape, elevation = 8.dp)
                    ) {
                        IconButton(
                            onClick = { onToggleFavorite(book) },
                            modifier = Modifier.testTag("detail_favorite_button")
                        ) {
                            Icon(
                                imageVector = if (book.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = if (book.isFavorite) strings.detailUnfavoriteCd else strings.detailFavoriteCd,
                                tint = if (book.isFavorite) {
                                    if (isDark) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier.glassSurface(shape = CircleShape, elevation = 8.dp)
                        ) {
                            IconButton(
                                onClick = { showEditDialog = true },
                                modifier = Modifier.testTag("detail_edit_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = strings.detailEditCd,
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Box(
                            modifier = Modifier.glassSurface(shape = CircleShape, elevation = 8.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    val shareText = "${book.title} — ${book.author} (${book.progressPercent}% • ${book.pagesRead}/${book.safeTotalPages}) • Marginalia"
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    context.startActivity(Intent.createChooser(intent, strings.detailShareSubject))
                                },
                                modifier = Modifier.testTag("detail_share_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = strings.detailShareCd,
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Box(
                            modifier = Modifier.glassSurface(shape = CircleShape, elevation = 8.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    onDeleteBook(book)
                                    onDismiss()
                                },
                                modifier = Modifier.testTag("detail_remove_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = strings.detailRemoveFromLibrary,
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Box(
                            modifier = Modifier.glassSurface(shape = CircleShape, elevation = 8.dp)
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("detail_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = strings.actionClose,
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Match exact cover aspect ratio so the entire cover wraps edge-to-edge with zero bars or colored rectangles behind it
                val coverAspectRatio = remember(coverBitmap) {
                    if (coverBitmap != null && coverBitmap.height > 0) {
                        (coverBitmap.width.toFloat() / coverBitmap.height.toFloat()).coerceIn(0.56f, 1.45f)
                    } else {
                        0.70f
                    }
                }
                val maxSlabW = 216.dp
                val maxSlabH = 268.dp
                val slabWidthDp = if (coverAspectRatio >= maxSlabW / maxSlabH) maxSlabW else maxSlabH * coverAspectRatio
                val slabHeightDp = if (coverAspectRatio >= maxSlabW / maxSlabH) maxSlabW / coverAspectRatio else maxSlabH

                val coverAndroidBitmap = remember(coverBitmap, book.id, book.title, book.author, book.format, book.spineColorArgb, book.spineAccentArgb) {
                    coverBitmap?.asAndroidBitmap() ?: renderFallbackCoverBitmap(book)
                }

                // True 3D Rectangular Book Slab (1-finger drag rotates 3D volume; 2-finger pinch zooms & pans)
                Box(
                    modifier = Modifier
                        .width(slabWidthDp + 64.dp)
                        .height(slabHeightDp + 52.dp)
                        .zIndex(if (interactionFactor > 0.05f) 10f else 0f)
                        .graphicsLayer {
                            scaleX = bookScale.value
                            scaleY = bookScale.value
                            translationX = offsetX.value
                            translationY = offsetY.value
                        }
                        .pointerInput(book.id) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                isInteracting = true
                                do {
                                    val event = awaitPointerEvent()
                                    val activePointers = event.changes.count { it.pressed }
                                    if (activePointers >= 2) {
                                        val zoom = event.calculateZoom()
                                        val pan = event.calculatePan()
                                        if (zoom != 1f || pan != Offset.Zero) {
                                            event.changes.forEach { it.consume() }
                                            scope.launch {
                                                val nextScale = (bookScale.value * zoom).coerceIn(1f, 3.2f)
                                                bookScale.snapTo(nextScale)
                                                offsetX.snapTo((offsetX.value + pan.x).coerceIn(-360f, 360f))
                                                offsetY.snapTo((offsetY.value + pan.y).coerceIn(-460f, 460f))
                                            }
                                        }
                                    } else if (activePointers == 1) {
                                        val change = event.changes.firstOrNull { it.pressed }
                                        if (change != null) {
                                            val delta = change.position - change.previousPosition
                                            if (delta != Offset.Zero) {
                                                change.consume()
                                                scope.launch {
                                                    if (bookScale.value > 1.15f) {
                                                        offsetX.snapTo((offsetX.value + delta.x).coerceIn(-360f, 360f))
                                                        offsetY.snapTo((offsetY.value + delta.y).coerceIn(-460f, 460f))
                                                    } else {
                                                        val newY = (rotY.value + delta.x * 0.42f).coerceIn(-65f, 65f)
                                                        val newX = (rotX.value - delta.y * 0.34f).coerceIn(-42f, 42f)
                                                        rotY.snapTo(newY)
                                                        rotX.snapTo(newX)
                                                        bookScale.snapTo(1.04f)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } while (event.changes.any { it.pressed })

                                // Smoothly spring back to classic resting 3D slab pose
                                scope.launch {
                                    launch { rotX.animateTo(4f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)) }
                                    launch { rotY.animateTo(-14f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)) }
                                    launch { bookScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)) }
                                    launch { offsetX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)) }
                                    launch { offsetY.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)) }
                                    isInteracting = false
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val bitmapPaint = remember {
                        android.graphics.Paint(
                            android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG
                        )
                    }
                    val polyMatrix = remember { android.graphics.Matrix() }

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = slabWidthDp.toPx()
                        val h = slabHeightDp.toPx()
                        val d = 22.dp.toPx()
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val camZ = maxOf(w, h) * 3.6f

                        val ry = Math.toRadians(rotY.value.toDouble())
                        val rx = Math.toRadians(rotX.value.toDouble())
                        val cosY = cos(ry).toFloat()
                        val sinY = sin(ry).toFloat()
                        val cosX = cos(rx).toFloat()
                        val sinX = sin(rx).toFloat()

                        fun project(x: Float, y: Float, z: Float): Offset {
                            val x1 = x * cosY + z * sinY
                            val z1 = -x * sinY + z * cosY
                            val y2 = y * cosX - z1 * sinX
                            val z2 = y * sinX + z1 * cosX
                            val s = camZ / (camZ - z2)
                            return Offset(cx + x1 * s, cy + y2 * s)
                        }

                        val hw = w / 2f
                        val hh = h / 2f
                        val hd = d / 2f

                        // Front vertices
                        val fLT = project(-hw, -hh, hd)
                        val fRT = project(hw, -hh, hd)
                        val fRB = project(hw, hh, hd)
                        val fLB = project(-hw, hh, hd)

                        // Back vertices
                        val bLT = project(-hw, -hh, -hd)
                        val bRT = project(hw, -hh, -hd)
                        val bRB = project(hw, hh, -hd)
                        val bLB = project(-hw, hh, -hd)

                        fun isFrontFacing(p0: Offset, p1: Offset, p2: Offset): Boolean {
                            return (p1.x - p0.x) * (p2.y - p0.y) - (p1.y - p0.y) * (p2.x - p0.x) > 0f
                        }

                        fun quadPath(p0: Offset, p1: Offset, p2: Offset, p3: Offset): Path {
                            return Path().apply {
                                moveTo(p0.x, p0.y)
                                lineTo(p1.x, p1.y)
                                lineTo(p2.x, p2.y)
                                lineTo(p3.x, p3.y)
                                close()
                            }
                        }

                        // Subtle soft drop shadow right underneath the slab (no colored backing rectangle)
                        drawOval(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0x66000000), Color.Transparent),
                                center = Offset(cx + (rotY.value * 0.4f), cy + hh + 12.dp.toPx()),
                                radius = hw * 1.18f
                            ),
                            topLeft = Offset(cx - hw * 1.05f, cy + hh - 6.dp.toPx()),
                            size = androidx.compose.ui.geometry.Size(hw * 2.1f, 34.dp.toPx())
                        )

                        // Draw cream paper striations helper on a page-edge face
                        fun drawPaperFace(
                            frontStart: Offset,
                            frontEnd: Offset,
                            backStart: Offset,
                            backEnd: Offset,
                            baseStart: Color,
                            baseEnd: Color,
                            lineColor: Color
                        ) {
                            val facePath = quadPath(frontStart, backStart, backEnd, frontEnd)
                            drawPath(
                                path = facePath,
                                brush = Brush.linearGradient(
                                    colors = listOf(baseStart, baseEnd),
                                    start = frontStart,
                                    end = backStart
                                )
                            )
                            val sheets = 6
                            for (i in 1 until sheets) {
                                val t = i.toFloat() / sheets.toFloat()
                                val sX = frontStart.x + (backStart.x - frontStart.x) * t
                                val sY = frontStart.y + (backStart.y - frontStart.y) * t
                                val eX = frontEnd.x + (backEnd.x - frontEnd.x) * t
                                val eY = frontEnd.y + (backEnd.y - frontEnd.y) * t
                                drawLine(
                                    color = lineColor,
                                    start = Offset(sX, sY),
                                    end = Offset(eX, eY),
                                    strokeWidth = 0.8f
                                )
                            }
                            drawPath(
                                path = facePath,
                                color = Color(0x28000000),
                                style = Stroke(width = 1f)
                            )
                        }

                        // Right page-edge block (cream stacked pages)
                        if (isFrontFacing(fRT, bRT, bRB)) {
                            drawPaperFace(
                                frontStart = fRT,
                                frontEnd = fRB,
                                backStart = bRT,
                                backEnd = bRB,
                                baseStart = Color(0xFFF3ECE0),
                                baseEnd = Color(0xFFC9BEA9),
                                lineColor = Color(0x3882745E)
                            )
                        }

                        // Left spine binding edge (clean matte book spine edge matching tone)
                        if (isFrontFacing(bLT, fLT, fLB)) {
                            val spineEdgePath = quadPath(bLT, fLT, fLB, bLB)
                            val darkEdge = Color(
                                red = spineColor.red * 0.62f,
                                green = spineColor.green * 0.62f,
                                blue = spineColor.blue * 0.62f,
                                alpha = 1f
                            )
                            drawPath(
                                path = spineEdgePath,
                                brush = Brush.linearGradient(
                                    colors = listOf(darkEdge, spineColor),
                                    start = bLT,
                                    end = fLT
                                )
                            )
                            drawLine(
                                color = Color(0x24FFFFFF),
                                start = Offset(
                                    bLT.x + (fLT.x - bLT.x) * 0.7f,
                                    bLT.y + (fLT.y - bLT.y) * 0.7f
                                ),
                                end = Offset(
                                    bLB.x + (fLB.x - bLB.x) * 0.7f,
                                    bLB.y + (fLB.y - bLB.y) * 0.7f
                                ),
                                strokeWidth = 1.2f
                            )
                            drawPath(
                                path = spineEdgePath,
                                color = Color(0x33000000),
                                style = Stroke(width = 1f)
                            )
                        }

                        // Top page-edge rim
                        if (isFrontFacing(bLT, bRT, fRT)) {
                            drawPaperFace(
                                frontStart = fLT,
                                frontEnd = fRT,
                                backStart = bLT,
                                backEnd = bRT,
                                baseStart = Color(0xFFFAF5EC),
                                baseEnd = Color(0xFFD9CFBC),
                                lineColor = Color(0x3082745E)
                            )
                        }

                        // Bottom page-edge rim
                        if (isFrontFacing(fLB, fRB, bRB)) {
                            drawPaperFace(
                                frontStart = fLB,
                                frontEnd = fRB,
                                backStart = bLB,
                                backEnd = bRB,
                                baseStart = Color(0xFFDED4C2),
                                baseEnd = Color(0xFFB5A992),
                                lineColor = Color(0x3B70624C)
                            )
                        }

                        // Front cover face — mapped seamlessly to the exact 4 projected front corners
                        if (isFrontFacing(fLT, fRT, fRB)) {
                            val frontPath = quadPath(fLT, fRT, fRB, fLB)
                            clipPath(frontPath) {
                                val bmpW = coverAndroidBitmap.width.toFloat().coerceAtLeast(1f)
                                val bmpH = coverAndroidBitmap.height.toFloat().coerceAtLeast(1f)
                                polyMatrix.reset()
                                polyMatrix.setPolyToPoly(
                                    floatArrayOf(0f, 0f, bmpW, 0f, bmpW, bmpH, 0f, bmpH), 0,
                                    floatArrayOf(fLT.x, fLT.y, fRT.x, fRT.y, fRB.x, fRB.y, fLB.x, fLB.y), 0,
                                    4
                                )
                                drawIntoCanvas { canvas ->
                                    canvas.nativeCanvas.drawBitmap(coverAndroidBitmap, polyMatrix, bitmapPaint)
                                }

                                // Subtle front cover gloss sheen
                                drawPath(
                                    path = frontPath,
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color(0x22FFFFFF),
                                            Color.Transparent,
                                            Color(0x1E000000)
                                        ),
                                        start = fLT,
                                        end = fRB
                                    )
                                )
                            }

                            // Razor-crisp edge bevel
                            drawPath(
                                path = frontPath,
                                color = Color(0x2FFFFFFF),
                                style = Stroke(width = 1.2f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .graphicsLayer { alpha = contentAlpha }
                        .glassSurface(
                            shape = CircleShape,
                            elevation = 4.dp,
                            topAlpha = 0.72f,
                            bottomAlpha = 0.56f
                        )
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (strings.language.isRtl) "اسحب لتدوير الكتاب ثلاثي الأبعاد • قرّب بإصبعين للتكبير والتحريك" else "Drag to rotate 3D book • Pinch to zoom & pan",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Frosted Glass Info Card (smoothly fades out when rotating/interacting with 3D book)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = contentAlpha }
                        .glassSurface(
                            shape = RoundedCornerShape(26.dp),
                            elevation = 16.dp,
                            topAlpha = 0.76f,
                            bottomAlpha = 0.58f
                        )
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = book.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${book.author} • ${book.format.label} • ${book.formattedFileSize()}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Pages & Progress stats
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatBlock(
                                label = strings.detailTotalPagesLabel,
                                value = "${book.safeTotalPages}",
                                modifier = Modifier.weight(1f)
                            )
                            StatBlock(
                                label = strings.detailPagesReadLabel,
                                value = "${book.pagesRead}",
                                modifier = Modifier.weight(1f)
                            )
                            StatBlock(
                                label = strings.detailPagesLeftLabel,
                                value = "${book.pagesLeft}",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        val estMinutesLeft = (book.pagesLeft * 1.4f).toInt().coerceAtLeast(if (book.pagesLeft > 0) 1 else 0)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val progressLabel = if (estMinutesLeft > 0) {
                                val estStr = if (estMinutesLeft >= 60) {
                                    strings.detailHoursMinutesEstimate(estMinutesLeft / 60, estMinutesLeft % 60)
                                } else {
                                    strings.detailMinutesEstimate(estMinutesLeft)
                                }
                                "${strings.detailReadingProgress} • ~$estStr"
                            } else {
                                "${strings.detailReadingProgress} • ${strings.detailStatusCompleted}"
                            }
                            Text(
                                text = progressLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${book.progressPercent}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        LinearProgressIndicator(
                            progress = { book.progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(99.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onOpenAtPage(book, 0) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(strings.detailStartPage, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (book.safeTotalPages > 2) {
                                OutlinedButton(
                                    onClick = { onOpenAtPage(book, book.safeTotalPages / 2) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(strings.detailMiddlePage, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (book.hasStarted) {
                                OutlinedButton(
                                    onClick = { onResetProgress(book.id) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.actionReset, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }

                        if (categories.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = strings.detailShelfCategory,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                FilterChip(
                                    selected = book.categoryId == null,
                                    onClick = { onAssignCategory(book.id, null) },
                                    colors = glassFilterChipColors(),
                                    label = { Text(strings.detailNoCategory) }
                                )
                                categories.forEach { cat ->
                                    FilterChip(
                                        selected = book.categoryId == cat.id,
                                        onClick = { onAssignCategory(book.id, cat.id) },
                                        colors = glassFilterChipColors(),
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(cat.colorArgb))
                                            )
                                        },
                                        label = { Text(cat.name) }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        BookInformationSection(
                            book = book,
                            summaryState = summaryState,
                            onRegenerate = { onGenerateSummary(book) },
                            onShareSummary = { textToShare ->
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "${strings.detailAiOverviewTitle} — \"${book.title}\":\n\n$textToShare")
                                }
                                context.startActivity(Intent.createChooser(intent, strings.detailShareSubject))
                            }
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        Button(
                            onClick = { onReadBook(book) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("read_book_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = when {
                                    book.hasStarted && book.pagesLeft > 0 -> strings.detailContinueReading
                                    book.hasStarted && book.pagesLeft == 0 -> strings.detailReadAgain
                                    else -> strings.detailReadNow
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (showEditDialog) {
                EditBookMetadataDialog(
                    book = book,
                    onDismiss = { showEditDialog = false },
                    onSave = { newTitle, newAuthor, bgArgb, inkArgb ->
                        onUpdateMetadata(book.id, newTitle, newAuthor, bgArgb, inkArgb)
                        showEditDialog = false
                    }
                )
            }
        }
    }
}

@Composable
private fun EditBookMetadataDialog(
    book: BookEntity,
    onDismiss: () -> Unit,
    onSave: (String, String, Long, Long) -> Unit
) {
    val strings = LocalAppStrings.current
    var title by remember(book.id) { mutableStateOf(book.title) }
    var author by remember(book.id) { mutableStateOf(book.author) }
    val swatches = listOf(
        0xFF283A4CL to 0xFFF2ECE1L,
        0xFF2D4A3EL to 0xFFF1E7D4L,
        0xFF54332BL to 0xFFF7ECD9L,
        0xFF47364CL to 0xFFF4EBF7L,
        0xFF1F2730L to 0xFFDFC79EL,
        0xFF6B3238L to 0xFFF9EADFL
    )
    var selectedSpine by remember(book.id) { mutableLongStateOf(book.spineColorArgb) }
    var selectedInk by remember(book.id) { mutableLongStateOf(book.spineAccentArgb) }
    var showCustomColorWheel by remember(book.id) { mutableStateOf(false) }
    val presetSpineColors = remember { swatches.map { it.first } }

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
                strings.detailEditDialogTitle,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier.dismissKeyboardOnTapOutside(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.detailEditTitleLabel) },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = author,
                    onValueChange = { author = it },
                    label = { Text(strings.detailEditAuthorLabel) },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    strings.detailEditSpineColor,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    swatches.forEach { (bg, ink) ->
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(bg))
                                .border(
                                    width = if (selectedSpine == bg) 3.dp else 1.dp,
                                    color = if (selectedSpine == bg) MaterialTheme.colorScheme.primary else Color(ink).copy(alpha = 0.5f),
                                    shape = CircleShape
                                )
                                .clickable {
                                    selectedSpine = bg
                                    selectedInk = ink
                                }
                        )
                    }
                    CustomColorTriggerButton(
                        selectedArgb = selectedSpine,
                        presetColors = presetSpineColors,
                        ringColor = MaterialTheme.colorScheme.primary,
                        contentDescription = strings.detailEditCustomSpine,
                        testTag = "cover_palette_color_wheel_button",
                        size = 32.dp,
                        onClick = { showCustomColorWheel = true }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(title, author, selectedSpine, selectedInk) }) {
                Text(strings.actionSave)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.actionCancel) }
        }
    )

    if (showCustomColorWheel) {
        CustomColorPickerDialog(
            title = strings.detailEditCustomSpine,
            initialColorArgb = selectedSpine,
            onColorSelected = { chosenArgb ->
                selectedSpine = chosenArgb
                selectedInk = if (Color(chosenArgb).luminance() > 0.45f) {
                    0xFF1F2730L
                } else {
                    0xFFF5EFE3L
                }
            },
            onDismiss = { showCustomColorWheel = false }
        )
    }
}

@Composable
private fun BookInformationSection(
    book: BookEntity,
    summaryState: AiStreamState,
    onRegenerate: () -> Unit,
    onShareSummary: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val activeSummaryText = when (summaryState) {
        is AiStreamState.Streaming -> summaryState.text
        is AiStreamState.Success -> summaryState.text
        else -> book.aiSummary.orEmpty()
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .glassSurface(
                shape = RoundedCornerShape(18.dp),
                elevation = 2.dp,
                topAlpha = 0.52f,
                bottomAlpha = 0.36f
            )
            .testTag("book_information_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.detailAiOverviewTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (activeSummaryText.isNotBlank() && summaryState !is AiStreamState.Loading) {
                        IconButton(onClick = { onShareSummary(activeSummaryText) }) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = strings.detailShareCd,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (summaryState !is AiStreamState.Loading && summaryState !is AiStreamState.Streaming) {
                        IconButton(onClick = onRegenerate, modifier = Modifier.testTag("refresh_book_info_button")) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = strings.detailAiOverviewRefreshCd,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            when {
                summaryState is AiStreamState.Loading -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(
                            text = strings.detailAiOverviewGenerating,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                activeSummaryText.isNotBlank() -> {
                    Text(
                        text = activeSummaryText,
                        style = MaterialTheme.typography.bodySmall,
                        lineHeight = adaptiveSp(19f),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                summaryState is AiStreamState.Error -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.WifiOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = summaryState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedButton(onClick = onRegenerate) {
                        Text(strings.actionRetry)
                    }
                }
                else -> {
                    Text(
                        text = strings.detailAiOverviewPlaceholder,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(onClick = onRegenerate) {
                        Text(strings.detailAiOverviewGenerate)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBlock(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2
        )
    }
}

private fun renderFallbackCoverBitmap(book: BookEntity): android.graphics.Bitmap {
    val w = 420
    val h = 600
    val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    val bgColor = book.spineColorArgb.toInt()
    val accentColor = book.spineAccentArgb.toInt()

    val bgPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        shader = android.graphics.LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            bgColor,
            android.graphics.Color.argb(
                255,
                (android.graphics.Color.red(bgColor) * 0.84f).toInt(),
                (android.graphics.Color.green(bgColor) * 0.84f).toInt(),
                (android.graphics.Color.blue(bgColor) * 0.84f).toInt()
            ),
            android.graphics.Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

    val borderPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = 3f
        color = android.graphics.Color.argb(
            115,
            android.graphics.Color.red(accentColor),
            android.graphics.Color.green(accentColor),
            android.graphics.Color.blue(accentColor)
        )
    }
    canvas.drawRoundRect(26f, 26f, w - 26f, h - 26f, 10f, 10f, borderPaint)

    val labelPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(
            195,
            android.graphics.Color.red(accentColor),
            android.graphics.Color.green(accentColor),
            android.graphics.Color.blue(accentColor)
        )
        textSize = 22f
        textAlign = android.graphics.Paint.Align.CENTER
        letterSpacing = 0.14f
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.BOLD)
    }
    canvas.drawText(book.format.label, w / 2f, 118f, labelPaint)

    val titlePaint = android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = accentColor
        textSize = 40f
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.SERIF, android.graphics.Typeface.BOLD)
    }
    val textWidth = w - 84
    val titleLayout = android.text.StaticLayout.Builder
        .obtain(book.title, 0, book.title.length, titlePaint, textWidth)
        .setAlignment(android.text.Layout.Alignment.ALIGN_CENTER)
        .setMaxLines(4)
        .setEllipsize(android.text.TextUtils.TruncateAt.END)
        .build()

    val titleTop = (h - titleLayout.height) / 2f - 10f
    canvas.save()
    canvas.translate(42f, titleTop)
    titleLayout.draw(canvas)
    canvas.restore()

    val authorPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(
            215,
            android.graphics.Color.red(accentColor),
            android.graphics.Color.green(accentColor),
            android.graphics.Color.blue(accentColor)
        )
        textSize = 24f
        textAlign = android.graphics.Paint.Align.CENTER
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.NORMAL)
    }
    val truncatedAuthor = if (book.author.length > 26) book.author.take(25) + "…" else book.author
    canvas.drawText(truncatedAuthor, w / 2f, h - 92f, authorPaint)

    return bmp
}
