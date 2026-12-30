package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BookEntity
import com.example.ui.theme.PlayfairDisplayFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private object CoverBitmapCache {
    private val cache = object : LruCache<String, ImageBitmap>(64) {}

    fun get(key: String): ImageBitmap? = synchronized(cache) { cache.get(key) }

    fun put(key: String, bitmap: ImageBitmap) {
        synchronized(cache) { cache.put(key, bitmap) }
    }
}

/**
 * Computes exact aspect-preserving front cover dimensions (width, height) that fit inside
 * [maxWidth] x [maxHeight] so bookshelf covers never stretch, squish, or crop edges/titles.
 */
internal fun computeAspectFittedCoverSize(
    maxWidth: Float,
    maxHeight: Float,
    imageWidth: Int,
    imageHeight: Int,
    fallbackAspect: Float = 0.69f
): Pair<Float, Float> {
    val safeMaxW = maxWidth.coerceAtLeast(1f)
    val safeMaxH = maxHeight.coerceAtLeast(1f)
    val aspect = if (imageWidth > 0 && imageHeight > 0) {
        (imageWidth.toFloat() / imageHeight.toFloat()).coerceIn(0.54f, 1.38f)
    } else {
        fallbackAspect.coerceIn(0.54f, 1.38f)
    }
    val boxAspect = safeMaxW / safeMaxH
    return if (aspect >= boxAspect) {
        safeMaxW to (safeMaxW / aspect).coerceAtMost(safeMaxH)
    } else {
        (safeMaxH * aspect).coerceAtMost(safeMaxW) to safeMaxH
    }
}

@Composable
fun rememberCoverBitmap(path: String?): ImageBitmap? {
    val initial = remember(path) {
        if (path.isNullOrBlank()) null
        else {
            val file = File(path)
            if (file.exists()) CoverBitmapCache.get("${file.absolutePath}#${file.lastModified()}") else null
        }
    }
    val state = produceState<ImageBitmap?>(initialValue = initial, key1 = path) {
        if (path.isNullOrBlank()) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            runCatching {
                val file = File(path)
                if (!file.exists()) return@runCatching null
                val key = "${file.absolutePath}#${file.lastModified()}"
                CoverBitmapCache.get(key)?.let { return@runCatching it }
                val decoded = BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
                if (decoded != null) {
                    CoverBitmapCache.put(key, decoded)
                }
                decoded
            }.getOrNull()
        }
    }
    return state.value
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Book3DCoverItem(
    book: BookEntity,
    shelfPerspectiveDeg: Float = 0f,
    onPullSelect: (BookEntity) -> Unit,
    modifier: Modifier = Modifier,
    coverWidth: Dp = 126.dp,
    coverHeight: Dp = 186.dp,
    showBadges: Boolean = true,
    isMultiSelectMode: Boolean = false,
    isSelected: Boolean = false,
    onSelectToggle: ((BookEntity) -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    val coverBitmap = rememberCoverBitmap(book.coverImagePath)
    val spineColor = Color(book.spineColorArgb)
    val pageEdgeWidth = 5.dp
    val maxFrontWidth = (coverWidth - pageEdgeWidth).coerceAtLeast(36.dp)

    val (fittedW, fittedH) = remember(coverBitmap, maxFrontWidth, coverHeight) {
        val (w, h) = computeAspectFittedCoverSize(
            maxWidth = maxFrontWidth.value,
            maxHeight = coverHeight.value,
            imageWidth = coverBitmap?.width ?: 0,
            imageHeight = coverBitmap?.height ?: 0
        )
        w.dp to h.dp
    }
    val coverScale = (fittedW.value / 92f).coerceIn(0.80f, 1.38f)

    val coverShape = RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp, topEnd = 4.dp, bottomEnd = 4.dp)
    val bookShape = RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp, topEnd = 6.dp, bottomEnd = 6.dp)

    // Outer slot aligns every book flush onto the glass shelf plank below
    Box(
        modifier = modifier
            .width(coverWidth)
            .height(coverHeight)
            .testTag("book_cover_${book.id}"),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .width(fittedW + pageEdgeWidth)
                .height(fittedH)
                .shadow(
                    elevation = if (isSelected) 12.dp else 7.dp,
                    shape = bookShape
                )
                .clip(bookShape)
                .background(spineColor)
                .combinedClickable(
                    onClick = {
                        if (isMultiSelectMode) {
                            onSelectToggle?.invoke(book)
                        } else {
                            onPullSelect(book)
                        }
                    },
                    onLongClick = {
                        onLongClick?.invoke()
                    }
                )
        ) {
            // Cream page-edge stack protruding cleanly on the right side behind the front cover
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(top = 2.dp, bottom = 2.dp)
                    .width(pageEdgeWidth + 2.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color(0xFFCBBFA9), Color(0xFFF6F0E4), Color(0xFFD2C7B4))
                        )
                    )
            )

            // Full-width unobstructed front cover face matched to exact cover aspect ratio
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(fittedW)
                    .fillMaxHeight()
                    .clip(coverShape)
                    .background(spineColor)
            ) {
                if (coverBitmap != null) {
                    val bitmapAspect = coverBitmap.width.toFloat() / coverBitmap.height.coerceAtLeast(1).toFloat()
                    val usesExtremeAspect = bitmapAspect > 1.38f || bitmapAspect < 0.54f
                    Image(
                        bitmap = coverBitmap,
                        contentDescription = book.title,
                        contentScale = if (usesExtremeAspect) ContentScale.Fit else ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    FallbackCoverFace(book = book, spineColor = spineColor, coverScale = coverScale)
                }

                // Subtle spine crease shadow along left edge + soft lighting sheen
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                0.0f to Color(0x30000000),
                                0.06f to Color(0x14FFFFFF),
                                0.14f to Color.Transparent,
                                1.0f to Color(0x14000000)
                            )
                        )
                )

                // Crisp subtle border separating bright covers from light glass backdrops
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(
                            width = 0.6.dp,
                            color = Color.White.copy(alpha = 0.22f),
                            shape = coverShape
                        )
                )

                // Format pill + progress bar footer
                if (showBadges) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color(0xC60D0D0F))
                                )
                            )
                            .padding(horizontal = 6.dp, vertical = 5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = book.format.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFF3F3F5),
                                fontSize = (8.2f * coverScale).sp,
                                maxLines = 1,
                                softWrap = false
                            )
                            if (book.hasStarted) {
                                Text(
                                    text = "${book.progressPercent}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFF5D193),
                                    fontSize = (8.2f * coverScale).sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        if (book.hasStarted) {
                            Spacer(modifier = Modifier.height(2.dp))
                            LinearProgressIndicator(
                                progress = { book.progressFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(99.dp)),
                                color = Color(0xFFE5AE62),
                                trackColor = Color(0x55FFFFFF)
                            )
                        }
                    }
                }

                // Multi-select Checkbox overlay
                if (isMultiSelectMode) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.32f) else Color(0x20000000)),
                        contentAlignment = Alignment.TopEnd
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(7.dp)
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) MaterialTheme.colorScheme.primary else Color(0x99000000))
                                .border(1.5.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FallbackCoverFace(book: BookEntity, spineColor: Color, coverScale: Float = 1f) {
    val inkColor = Color(book.spineAccentArgb)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        spineColor.copy(alpha = 0.95f),
                        spineColor,
                        spineColor.copy(alpha = 0.88f)
                    )
                )
            )
            .border(
                width = 1.2.dp,
                color = inkColor.copy(alpha = 0.45f),
                shape = RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp, topEnd = 4.dp, bottomEnd = 4.dp)
            )
            .padding(7.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(
                    width = 0.8.dp,
                    color = inkColor.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(2.dp)
                )
                .padding(7.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = book.format.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = (7.4f * coverScale).sp,
                    letterSpacing = (0.8f * coverScale).sp,
                    color = inkColor.copy(alpha = 0.8f),
                    maxLines = 1
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = book.title,
                        fontFamily = PlayfairDisplayFontFamily,
                        fontSize = (11f * coverScale).sp,
                        lineHeight = (14f * coverScale).sp,
                        fontWeight = FontWeight.Bold,
                        color = inkColor,
                        textAlign = TextAlign.Center,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .width(26.dp)
                            .height(1.dp)
                            .background(inkColor.copy(alpha = 0.4f))
                    )
                }

                Text(
                    text = book.author.take(18),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = (7.8f * coverScale).sp,
                    color = inkColor.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
