package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.ConnectedMusicState
import com.example.data.model.MusicPlayerFace
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

internal const val TONEARM_REST_ANGLE_DEG = -4f
internal const val TONEARM_PLAY_START_ANGLE_DEG = 34f
internal const val TONEARM_PLAY_END_ANGLE_DEG = 43f

internal fun computeTonearmTargetAngle(isPlaying: Boolean, progress: Float): Float {
    if (!isPlaying) return TONEARM_REST_ANGLE_DEG
    val clamped = progress.coerceIn(0f, 1f)
    return TONEARM_PLAY_START_ANGLE_DEG + (TONEARM_PLAY_END_ANGLE_DEG - TONEARM_PLAY_START_ANGLE_DEG) * clamped
}

internal fun computeTonearmTip(
    pivotX: Float,
    pivotY: Float,
    armLength: Float,
    angleDeg: Float
): Offset {
    val rad = angleDeg * (PI / 180.0)
    return Offset(
        x = pivotX - (armLength * sin(rad)).toFloat(),
        y = pivotY + (armLength * cos(rad)).toFloat()
    )
}

internal fun computePlaybackProgress(positionMs: Long, durationMs: Long): Float {
    if (durationMs <= 0L) return 0f
    return (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
}

internal fun formatTrackTime(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSeconds = ms / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}

@Composable
private fun rememberLivePositionMs(musicState: ConnectedMusicState): Long {
    var livePosition by remember(musicState.trackTitle, musicState.positionMs, musicState.isPlaying) {
        mutableLongStateOf(musicState.positionMs.coerceAtLeast(0L))
    }
    LaunchedEffect(musicState.trackTitle, musicState.positionMs, musicState.isPlaying, musicState.durationMs) {
        livePosition = musicState.positionMs.coerceAtLeast(0L)
        if (musicState.isPlaying && musicState.durationMs > 0L) {
            val anchorWall = System.currentTimeMillis()
            val anchorPos = livePosition
            while (true) {
                delay(500L)
                val elapsed = (System.currentTimeMillis() - anchorWall).coerceAtLeast(0L)
                livePosition = (anchorPos + elapsed).coerceAtMost(musicState.durationMs)
            }
        }
    }
    return livePosition
}

@Composable
fun MusicPlayerFaceSwitcher(
    selectedFace: MusicPlayerFace,
    onSelectFace: (MusicPlayerFace) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.surface.luminance() < 0.5f

    val containerBrush = Brush.horizontalGradient(
        colors = if (isDark) {
            listOf(
                scheme.surfaceContainerHigh.copy(alpha = 0.72f),
                scheme.surface.copy(alpha = 0.64f)
            )
        } else {
            listOf(
                scheme.surfaceContainerHigh.copy(alpha = 0.88f),
                scheme.surfaceVariant.copy(alpha = 0.72f)
            )
        }
    )
    val borderColor = if (isDark) scheme.onSurface.copy(alpha = 0.16f) else scheme.outline.copy(alpha = 0.72f)

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(containerBrush)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FaceSwitchPill(
            selected = selectedFace == MusicPlayerFace.CLASSIC,
            label = strings.soundscapeFaceClassic,
            icon = Icons.Rounded.MusicNote,
            testTag = "music_face_classic",
            onClick = { onSelectFace(MusicPlayerFace.CLASSIC) }
        )
        FaceSwitchPill(
            selected = selectedFace == MusicPlayerFace.VINYL_CD,
            label = strings.soundscapeFaceVinyl,
            icon = Icons.Rounded.Album,
            testTag = "music_face_vinyl",
            onClick = { onSelectFace(MusicPlayerFace.VINYL_CD) }
        )
        FaceSwitchPill(
            selected = selectedFace == MusicPlayerFace.MP3_SKIN,
            label = strings.soundscapeFaceMp3,
            icon = Icons.Rounded.Equalizer,
            testTag = "music_face_mp3",
            onClick = { onSelectFace(MusicPlayerFace.MP3_SKIN) }
        )
    }
}

@Composable
private fun FaceSwitchPill(
    selected: Boolean,
    label: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = tween(220),
        label = "face_pill_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(220),
        label = "face_pill_fg"
    )

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(11.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(bgColor)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun MusicPlayerFaceDeck(
    selectedFace: MusicPlayerFace,
    musicState: ConnectedMusicState,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrev: () -> Unit,
    onSeek: (Long) -> Unit = {},
    compactVinyl: Boolean = false,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = selectedFace,
            transitionSpec = {
                (fadeIn() + scaleIn(initialScale = 0.96f)) togetherWith
                    (fadeOut() + scaleOut(targetScale = 0.96f))
            },
            label = "music_player_face_transition"
        ) { face ->
            when (face) {
                MusicPlayerFace.CLASSIC -> ClassicMusicPlayerFace(
                    musicState = musicState,
                    onPlayPause = onPlayPause,
                    onSkipNext = onSkipNext,
                    onSkipPrev = onSkipPrev,
                    onSeek = onSeek
                )
                MusicPlayerFace.VINYL_CD -> VinylCdPlayerFace(
                    musicState = musicState,
                    onPlayPause = onPlayPause,
                    onSkipNext = onSkipNext,
                    onSkipPrev = onSkipPrev,
                    onSeek = onSeek,
                    compact = compactVinyl
                )
                MusicPlayerFace.MP3_SKIN -> Mp3PlayerFace(
                    musicState = musicState,
                    onPlayPause = onPlayPause,
                    onSkipNext = onSkipNext,
                    onSkipPrev = onSkipPrev,
                    onSeek = onSeek
                )
            }
        }
    }
}

@Composable
fun ClassicMusicPlayerFace(
    musicState: ConnectedMusicState,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrev: () -> Unit,
    onSeek: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.surface.luminance() < 0.5f
    val livePos = rememberLivePositionMs(musicState)
    val progress = computePlaybackProgress(livePos, musicState.durationMs)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .glassSurface(
                shape = RoundedCornerShape(18.dp),
                elevation = 6.dp,
                topAlpha = 0.80f,
                bottomAlpha = 0.62f
            )
            .testTag("classic_player_face")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (musicState.albumArt != null) {
                    Image(
                        bitmap = musicState.albumArt.asImageBitmap(),
                        contentDescription = musicState.trackTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(100.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, scheme.outline.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(scheme.surfaceVariant)
                            .border(1.dp, scheme.outline.copy(alpha = 0.35f), RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = musicState.trackTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val meta = listOf(musicState.artist, musicState.sourcePackageLabel)
                        .filter { it.isNotBlank() }
                        .joinToString(" • ")
                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onSkipPrev,
                            modifier = Modifier.testTag("music_prev_button")
                        ) {
                            Icon(
                                Icons.Rounded.SkipPrevious,
                                contentDescription = strings.soundscapePrevTrackCd,
                                tint = scheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = onPlayPause,
                            modifier = Modifier.testTag("music_play_pause_button")
                        ) {
                            Icon(
                                if (musicState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (musicState.isPlaying) strings.soundscapePauseCd else strings.soundscapePlayCd,
                                tint = scheme.primary
                            )
                        }
                        IconButton(
                            onClick = onSkipNext,
                            modifier = Modifier.testTag("music_next_button")
                        ) {
                            Icon(
                                Icons.Rounded.SkipNext,
                                contentDescription = strings.soundscapeNextTrackCd,
                                tint = scheme.onSurface
                            )
                        }
                    }
                }
            }
            if (musicState.durationMs > 0L) {
                Spacer(modifier = Modifier.height(6.dp))
                PlaybackProgressBar(
                    progress = progress,
                    positionMs = livePos,
                    durationMs = musicState.durationMs,
                    trackColor = scheme.onSurface.copy(alpha = if (isDark) 0.16f else 0.14f),
                    fillColor = scheme.primary,
                    timeColor = scheme.onSurfaceVariant,
                    onSeek = onSeek
                )
            }
        }
    }
}

@Composable
fun VinylCdPlayerFace(
    musicState: ConnectedMusicState,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrev: () -> Unit,
    onSeek: (Long) -> Unit = {},
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.surface.luminance() < 0.5f
    val primary = scheme.primary
    val onSurface = scheme.onSurface
    val onSurfaceVariant = scheme.onSurfaceVariant
    val livePos = rememberLivePositionMs(musicState)
    val progress = computePlaybackProgress(livePos, musicState.durationMs)

    // Continuous smooth rotation that pauses cleanly in place
    val discAngle = remember { Animatable(0f) }
    LaunchedEffect(musicState.isPlaying) {
        if (!musicState.isPlaying) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            val frameNanos = withFrameNanos { it }
            if (lastNanos != 0L) {
                val deltaSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
                val nextAngle = (discAngle.value + deltaSec * 45f) % 360f
                discAngle.snapTo(nextAngle)
            }
            lastNanos = frameNanos
        }
    }

    // Authentic turntable tonearm choreography:
    // Play: lift -> swing over groove -> lower stylus
    // Stop/Pause: lift stylus first -> swing off to rest cradle -> settle on cradle
    val armAngle = remember {
        Animatable(computeTonearmTargetAngle(musicState.isPlaying, progress))
    }
    val armLift = remember {
        Animatable(if (musicState.isPlaying) 0f else 0.35f)
    }
    var hasInitializedArm by remember { mutableStateOf(false) }

    LaunchedEffect(musicState.isPlaying) {
        val targetAngle = computeTonearmTargetAngle(musicState.isPlaying, progress)
        if (!hasInitializedArm) {
            hasInitializedArm = true
            armAngle.snapTo(targetAngle)
            armLift.snapTo(if (musicState.isPlaying) 0f else 0.35f)
            return@LaunchedEffect
        }
        if (musicState.isPlaying) {
            armLift.animateTo(1f, animationSpec = tween(220, easing = FastOutSlowInEasing))
            armAngle.animateTo(targetAngle, animationSpec = tween(560, easing = FastOutSlowInEasing))
            armLift.animateTo(0f, animationSpec = tween(260, easing = FastOutSlowInEasing))
        } else {
            armLift.animateTo(1f, animationSpec = tween(210, easing = FastOutSlowInEasing))
            armAngle.animateTo(TONEARM_REST_ANGLE_DEG, animationSpec = tween(560, easing = FastOutSlowInEasing))
            armLift.animateTo(0.35f, animationSpec = tween(220, easing = FastOutSlowInEasing))
        }
    }

    // Gently track inward across the disc as playback progresses
    LaunchedEffect(progress, musicState.isPlaying) {
        if (musicState.isPlaying && armLift.value < 0.1f && !armAngle.isRunning) {
            armAngle.snapTo(computeTonearmTargetAngle(true, progress))
        }
    }

    if (compact) {
        // Side-by-side layout shared by the main Atmosphere screen and Reader Atmosphere sheet:
        // large spinning CD turntable on the left, track details & controls on the right.
        Box(
            modifier = modifier
                .fillMaxWidth()
                .glassSurface(
                    shape = RoundedCornerShape(22.dp),
                    elevation = 6.dp,
                    topAlpha = 0.80f,
                    bottomAlpha = 0.62f
                )
                .padding(horizontal = 8.dp, vertical = 10.dp)
                .testTag("vinyl_player_face")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val deckWidth = (maxWidth * 0.56f).coerceIn(156.dp, 204.dp)
                        val gap = if (maxWidth >= 340.dp) 10.dp else 8.dp

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TurntableDeckContent(
                                musicState = musicState,
                                discAngle = discAngle.value,
                                armAngle = armAngle.value,
                                armLift = armLift.value,
                                compact = true,
                                modifier = Modifier
                                    .width(deckWidth)
                                    .aspectRatio(1.12f)
                            )

                            Spacer(modifier = Modifier.width(gap))

                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.Start
                            ) {
                                Text(
                                    text = musicState.trackTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                val meta = listOf(musicState.artist, musicState.sourcePackageLabel)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" • ")
                                if (meta.isNotBlank()) {
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                    if (maxWidth >= 146.dp) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            CompactGlassIconButton(
                                                onClick = onSkipPrev,
                                                icon = Icons.Rounded.SkipPrevious,
                                                contentDescription = strings.soundscapePrevTrackCd,
                                                isDark = isDark,
                                                testTag = "music_prev_button"
                                            )
                                            Surface(
                                                shape = CircleShape,
                                                color = primary,
                                                shadowElevation = if (musicState.isPlaying) 6.dp else 2.dp,
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .padding(3.dp)
                                                    .clickable(onClick = onPlayPause)
                                                    .testTag("music_play_pause_button")
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = if (musicState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                        contentDescription = if (musicState.isPlaying) strings.soundscapePauseCd else strings.soundscapePlayCd,
                                                        tint = scheme.onPrimary,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                            }
                                            CompactGlassIconButton(
                                                onClick = onSkipNext,
                                                icon = Icons.Rounded.SkipNext,
                                                contentDescription = strings.soundscapeNextTrackCd,
                                                isDark = isDark,
                                                testTag = "music_next_button"
                                            )
                                        }
                                    } else {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = primary,
                                                shadowElevation = if (musicState.isPlaying) 6.dp else 2.dp,
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .padding(2.dp)
                                                    .clickable(onClick = onPlayPause)
                                                    .testTag("music_play_pause_button")
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = if (musicState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                        contentDescription = if (musicState.isPlaying) strings.soundscapePauseCd else strings.soundscapePlayCd,
                                                        tint = scheme.onPrimary,
                                                        modifier = Modifier.size(24.dp)
                                                    )
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                CompactGlassIconButton(
                                                    onClick = onSkipPrev,
                                                    icon = Icons.Rounded.SkipPrevious,
                                                    contentDescription = strings.soundscapePrevTrackCd,
                                                    isDark = isDark,
                                                    testTag = "music_prev_button"
                                                )
                                                CompactGlassIconButton(
                                                    onClick = onSkipNext,
                                                    icon = Icons.Rounded.SkipNext,
                                                    contentDescription = strings.soundscapeNextTrackCd,
                                                    isDark = isDark,
                                                    testTag = "music_next_button"
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (musicState.durationMs > 0L) {
                    Spacer(modifier = Modifier.height(6.dp))
                    PlaybackProgressBar(
                        progress = progress,
                        positionMs = livePos,
                        durationMs = musicState.durationMs,
                        trackColor = onSurface.copy(alpha = if (isDark) 0.16f else 0.14f),
                        fillColor = primary,
                        timeColor = onSurfaceVariant,
                        onSeek = onSeek,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }
        return
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("vinyl_player_face"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Keep physical turntable layout strictly LTR so pivot remains on the right side
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            TurntableDeckContent(
                musicState = musicState,
                discAngle = discAngle.value,
                armAngle = armAngle.value,
                armLift = armLift.value,
                compact = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 360.dp)
                    .aspectRatio(1.42f)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Track title & metadata
        Text(
            text = musicState.trackTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        if (musicState.artist.isNotBlank()) {
            Text(
                text = musicState.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
        val subtitleLine = listOf(musicState.sourcePackageLabel, musicState.album)
            .filter { it.isNotBlank() }
            .joinToString(" • ")
        if (subtitleLine.isNotBlank()) {
            Text(
                text = subtitleLine,
                style = MaterialTheme.typography.labelSmall,
                color = onSurfaceVariant.copy(alpha = 0.82f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }

        if (musicState.durationMs > 0L) {
            Spacer(modifier = Modifier.height(10.dp))
            PlaybackProgressBar(
                progress = progress,
                positionMs = livePos,
                durationMs = musicState.durationMs,
                trackColor = onSurface.copy(alpha = if (isDark) 0.16f else 0.14f),
                fillColor = primary,
                timeColor = onSurfaceVariant,
                onSeek = onSeek
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Glass Transport Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassTransportButton(
                onClick = onSkipPrev,
                contentDescription = strings.soundscapePrevTrackCd,
                icon = Icons.Rounded.SkipPrevious,
                isDark = isDark,
                testTag = "music_prev_button"
            )
            Spacer(modifier = Modifier.width(18.dp))
            Surface(
                shape = CircleShape,
                color = primary,
                shadowElevation = if (musicState.isPlaying) 10.dp else 4.dp,
                modifier = Modifier
                    .size(56.dp)
                    .clickable(onClick = onPlayPause)
                    .testTag("music_play_pause_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (musicState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (musicState.isPlaying) strings.soundscapePauseCd else strings.soundscapePlayCd,
                        tint = scheme.onPrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(18.dp))
            GlassTransportButton(
                onClick = onSkipNext,
                contentDescription = strings.soundscapeNextTrackCd,
                icon = Icons.Rounded.SkipNext,
                isDark = isDark,
                testTag = "music_next_button"
            )
        }
    }
}

@Composable
private fun CompactGlassIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    isDark: Boolean,
    testTag: String
) {
    val scheme = MaterialTheme.colorScheme
    val bg = if (isDark) scheme.surfaceVariant.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.68f)
    val rim = if (isDark) scheme.outline.copy(alpha = 0.80f) else scheme.outline.copy(alpha = 0.70f)
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(bg)
                .border(1.dp, rim, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = scheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun TurntableDeckContent(
    musicState: ConnectedMusicState,
    discAngle: Float,
    armAngle: Float,
    armLift: Float,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.surface.luminance() < 0.5f
    val primary = scheme.primary
    val onSurfaceVariant = scheme.onSurfaceVariant
    val uiScale = if (compact) 0.62f else 1f
    val cornerRadius = if (compact) 16.dp else 24.dp
    val centerXRatio = if (compact) 0.405f else 0.42f
    val outerWRatio = if (compact) 0.365f else 0.36f
    val outerHRatio = if (compact) 0.44f else 0.42f
    val pivotXRatio = if (compact) 0.88f else 0.855f
    val pivotYRatio = if (compact) 0.17f else 0.19f
    val armLenRatio = if (compact) 0.48f else 0.56f
    val backLenRatio = if (compact) 0.11f else 0.12f

    BoxWithConstraints(modifier = modifier) {
        val deckWidth = maxWidth
        val deckHeight = maxHeight
        val discDiameter: Dp = (min(deckWidth.value * (outerWRatio * 2f), deckHeight.value * (outerHRatio * 2f))).dp
        val discCenterX = deckWidth * centerXRatio
        val discCenterY = deckHeight * 0.50f
        val coverDiameter = discDiameter * (if (compact) 0.66f else 0.68f)

        val plinthBrush = if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    scheme.surfaceContainerHigh.copy(alpha = 0.86f),
                    scheme.background.copy(alpha = 0.90f),
                    scheme.surface.copy(alpha = 0.88f)
                ),
                start = Offset.Zero,
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    scheme.surfaceContainerHigh.copy(alpha = 0.92f),
                    scheme.surfaceVariant.copy(alpha = 0.82f),
                    scheme.surfaceContainer.copy(alpha = 0.90f)
                ),
                start = Offset.Zero,
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            )
        }
        val plinthBorder = glassBorderBrush()

        Box(
            modifier = Modifier
                .fillMaxSize()
                .shadow(
                    elevation = if (compact) 6.dp else if (isDark) 12.dp else 10.dp,
                    shape = RoundedCornerShape(cornerRadius),
                    ambientColor = if (isDark) Color.Black else scheme.onSurface.copy(alpha = 0.25f),
                    spotColor = if (isDark) Color.Black else scheme.onSurface.copy(alpha = 0.25f)
                )
                .clip(RoundedCornerShape(cornerRadius))
                .background(plinthBrush)
                .border(1.dp, plinthBorder, RoundedCornerShape(cornerRadius))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val cx = w * centerXRatio
                val cy = h * 0.50f
                val outerR = min(w * outerWRatio, h * outerHRatio)

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            (if (isDark) Color.Black else scheme.onSurface).copy(alpha = if (isDark) 0.65f else 0.20f),
                            Color.Transparent
                        ),
                        center = Offset(cx + 2f * uiScale, cy + 5f * uiScale),
                        radius = outerR * 1.12f
                    ),
                    radius = outerR * 1.12f,
                    center = Offset(cx + 2f * uiScale, cy + 5f * uiScale)
                )

                val bezelBrush = if (isDark) {
                    Brush.sweepGradient(
                        colors = listOf(
                            Color(0xFF3A3A40), Color(0xFF1A1A1E), Color(0xFF525259),
                            Color(0xFF1C1C20), Color(0xFF3A3A40)
                        ),
                        center = Offset(cx, cy)
                    )
                } else {
                    Brush.sweepGradient(
                        colors = listOf(
                            Color(0xFFFFFFFF), Color(0xFFC8CED6), Color(0xFFF6F8FA),
                            Color(0xFFB5BDC7), Color(0xFFFFFFFF)
                        ),
                        center = Offset(cx, cy)
                    )
                }
                drawCircle(brush = bezelBrush, radius = outerR * 1.045f, center = Offset(cx, cy))

                val discBrush = if (isDark) {
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF18181B), Color(0xFF08080A), Color(0xFF1C1C1F)),
                        center = Offset(cx, cy),
                        radius = outerR
                    )
                } else {
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF282A2E), Color(0xFF16171A), Color(0xFF2D3036)),
                        center = Offset(cx, cy),
                        radius = outerR
                    )
                }
                drawCircle(brush = discBrush, radius = outerR, center = Offset(cx, cy))

                rotate(degrees = discAngle, pivot = Offset(cx, cy)) {
                    val grooveColor = Color.White.copy(alpha = if (isDark) 0.085f else 0.11f)
                    val grooveCount = if (compact) 4 else 7
                    for (i in 1..grooveCount) {
                        val step = 0.25f / grooveCount
                        val r = outerR * (0.71f + i * step)
                        drawCircle(
                            color = grooveColor,
                            radius = r,
                            center = Offset(cx, cy),
                            style = Stroke(width = 0.8f)
                        )
                    }
                    drawArc(
                        color = Color.White.copy(alpha = if (isDark) 0.14f else 0.16f),
                        startAngle = 25f,
                        sweepAngle = 62f,
                        useCenter = false,
                        topLeft = Offset(cx - outerR * 0.85f, cy - outerR * 0.85f),
                        size = Size(outerR * 1.70f, outerR * 1.70f),
                        style = Stroke(width = outerR * 0.16f, cap = StrokeCap.Butt)
                    )
                    drawArc(
                        color = Color.White.copy(alpha = if (isDark) 0.09f else 0.11f),
                        startAngle = 205f,
                        sweepAngle = 55f,
                        useCenter = false,
                        topLeft = Offset(cx - outerR * 0.85f, cy - outerR * 0.85f),
                        size = Size(outerR * 1.70f, outerR * 1.70f),
                        style = Stroke(width = outerR * 0.15f, cap = StrokeCap.Butt)
                    )
                }

                if (!compact) {
                    val screwColor = if (isDark) Color.White.copy(alpha = 0.24f) else onSurfaceVariant.copy(alpha = 0.35f)
                    val inset = 14.dp.toPx()
                    listOf(
                        Offset(inset, inset),
                        Offset(w - inset, inset),
                        Offset(inset, h - inset),
                        Offset(w - inset, h - inset)
                    ).forEach { pt ->
                        drawCircle(color = screwColor, radius = 3.2.dp.toPx(), center = pt)
                    }
                }

                val ledCenter = Offset((if (compact) 12f else 26f).dp.toPx(), h - (if (compact) 11f else 22f).dp.toPx())
                val ledColor = if (musicState.isPlaying) primary else onSurfaceVariant.copy(alpha = 0.55f)
                if (musicState.isPlaying) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(ledColor.copy(alpha = 0.62f), Color.Transparent),
                            center = ledCenter,
                            radius = (11f * uiScale).dp.toPx()
                        ),
                        radius = (11f * uiScale).dp.toPx(),
                        center = ledCenter
                    )
                }
                drawCircle(color = ledColor, radius = (if (compact) 2.6f else 3.4f).dp.toPx(), center = ledCenter)

                val pivotX = w * pivotXRatio
                val pivotY = h * pivotYRatio
                val armLen = h * armLenRatio
                val cradlePos = computeTonearmTip(pivotX, pivotY, armLen * 0.72f, TONEARM_REST_ANGLE_DEG)
                val cradleColor = if (isDark) Color(0xFF525259) else scheme.outline
                val cradleW = (16f * uiScale).dp.toPx()
                val cradleH = (8f * uiScale).dp.toPx()
                drawRoundRect(
                    color = cradleColor.copy(alpha = 0.85f),
                    topLeft = Offset(cradlePos.x - cradleW / 2f, cradlePos.y - cradleH / 2f),
                    size = Size(cradleW, cradleH),
                    cornerRadius = CornerRadius(cradleH / 2f, cradleH / 2f)
                )
            }

            // Rotating Album Cover Art on the CD face
            Box(
                modifier = Modifier
                    .offset(
                        x = discCenterX - coverDiameter / 2f,
                        y = discCenterY - coverDiameter / 2f
                    )
                    .size(coverDiameter)
                    .graphicsLayer { rotationZ = discAngle }
                    .clip(CircleShape)
                    .border(
                        width = if (compact) 1.dp else 1.5.dp,
                        color = Color.White.copy(alpha = if (isDark) 0.28f else 0.55f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (musicState.albumArt != null) {
                    Image(
                        bitmap = musicState.albumArt.asImageBitmap(),
                        contentDescription = musicState.trackTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                if (isDark) {
                                    Brush.sweepGradient(
                                        listOf(Color(0xFF27272A), Color(0xFF3F3F46), Color(0xFF18181B), Color(0xFF27272A))
                                    )
                                } else {
                                    Brush.sweepGradient(
                                        listOf(primary.copy(alpha = 0.88f), scheme.secondary.copy(alpha = 0.78f), scheme.tertiary.copy(alpha = 0.72f), primary.copy(alpha = 0.88f))
                                    )
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.90f),
                            modifier = Modifier.size(coverDiameter * 0.38f)
                        )
                    }
                }
            }

            // Static Glass Sheen, CD Center Collar, Spindle Pin & Animated Tonearm
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val cx = w * centerXRatio
                val cy = h * 0.50f
                val outerR = min(w * outerWRatio, h * outerHRatio)

                val sheenBrush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = if (isDark) 0.14f else 0.26f),
                        Color.Transparent,
                        Color.White.copy(alpha = if (isDark) 0.06f else 0.12f),
                        Color.Transparent
                    ),
                    start = Offset(cx - outerR, cy - outerR),
                    end = Offset(cx + outerR, cy + outerR)
                )
                drawCircle(brush = sheenBrush, radius = outerR, center = Offset(cx, cy))

                drawCircle(
                    color = Color.White.copy(alpha = if (isDark) 0.24f else 0.55f),
                    radius = outerR * 0.16f,
                    center = Offset(cx, cy),
                    style = Stroke(width = (2f * uiScale).dp.toPx().coerceAtLeast(1f))
                )
                drawCircle(
                    color = if (isDark) Color(0xCC0D0D0F) else Color(0xE8F1F3F6),
                    radius = outerR * 0.105f,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFFFFF), Color(0xFFA1A1AA), Color(0xFF3F3F46)),
                        center = Offset(cx - 1f, cy - 1f),
                        radius = outerR * 0.055f
                    ),
                    radius = outerR * 0.05f,
                    center = Offset(cx, cy)
                )

                val pivotX = w * pivotXRatio
                val pivotY = h * pivotYRatio
                val armLen = h * armLenRatio
                val backLen = h * backLenRatio

                val backPos = computeTonearmTip(pivotX, pivotY, -backLen, armAngle)
                val elbowPos = computeTonearmTip(pivotX, pivotY, armLen * 0.78f, armAngle - 2.5f)
                val tipPos = computeTonearmTip(pivotX, pivotY, armLen, armAngle)

                val shadowShiftX = (3f + armLift * 10f).dp.toPx() * 0.45f * uiScale
                val shadowShiftY = (4f + armLift * 12f).dp.toPx() * 0.45f * uiScale
                val shadowAlpha = (0.36f - armLift * 0.14f).coerceIn(0.14f, 0.38f)
                val armScale = 1f + armLift * 0.045f

                fun scaleFromPivot(pt: Offset): Offset = Offset(
                    x = pivotX + (pt.x - pivotX) * armScale,
                    y = pivotY + (pt.y - pivotY) * armScale
                )

                val sBack = scaleFromPivot(backPos)
                val sElbow = scaleFromPivot(elbowPos)
                val sTip = scaleFromPivot(tipPos)

                val shadowPath = Path().apply {
                    moveTo(sBack.x + shadowShiftX, sBack.y + shadowShiftY)
                    lineTo(pivotX + shadowShiftX, pivotY + shadowShiftY)
                    quadraticTo(
                        (pivotX + sElbow.x) / 2f + shadowShiftX + (2f * uiScale).dp.toPx(),
                        (pivotY + sElbow.y) / 2f + shadowShiftY,
                        sElbow.x + shadowShiftX,
                        sElbow.y + shadowShiftY
                    )
                    lineTo(sTip.x + shadowShiftX, sTip.y + shadowShiftY)
                }
                drawPath(
                    path = shadowPath,
                    color = Color.Black.copy(alpha = shadowAlpha),
                    style = Stroke(width = ((5.5f + armLift * 2f) * uiScale).dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                val gimbalOuter = if (isDark) Color(0xFF27272B) else Color(0xFFCBD2DA)
                val gimbalInner = if (isDark) Color(0xFF525259) else Color(0xFFF8FAFC)
                drawCircle(
                    color = Color.Black.copy(alpha = 0.28f),
                    radius = (18f * uiScale).dp.toPx(),
                    center = Offset(pivotX + (1.5f * uiScale).dp.toPx(), pivotY + (2.5f * uiScale).dp.toPx())
                )
                drawCircle(color = gimbalOuter, radius = (17f * uiScale).dp.toPx(), center = Offset(pivotX, pivotY))
                drawCircle(
                    color = Color.White.copy(alpha = if (isDark) 0.24f else 0.85f),
                    radius = (17f * uiScale).dp.toPx(),
                    center = Offset(pivotX, pivotY),
                    style = Stroke(width = 1.dp.toPx())
                )
                drawCircle(color = gimbalInner, radius = (10f * uiScale).dp.toPx(), center = Offset(pivotX, pivotY))

                val armPath = Path().apply {
                    moveTo(sBack.x, sBack.y)
                    lineTo(pivotX, pivotY)
                    quadraticTo(
                        (pivotX + sElbow.x) / 2f + (2f * uiScale).dp.toPx(),
                        (pivotY + sElbow.y) / 2f,
                        sElbow.x,
                        sElbow.y
                    )
                    lineTo(sTip.x, sTip.y)
                }
                val armMetal = if (isDark) Color(0xFFD4D4D8) else Color(0xFF2B313A)
                val armHighlight = if (isDark) Color.White.copy(alpha = 0.72f) else Color(0xFFD2D8E0)
                drawPath(
                    path = armPath,
                    color = armMetal,
                    style = Stroke(width = (4.2f * uiScale).dp.toPx().coerceAtLeast(2.dp.toPx()), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = armPath,
                    color = armHighlight,
                    style = Stroke(width = (1.4f * uiScale).dp.toPx().coerceAtLeast(0.8.dp.toPx()), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                rotate(degrees = armAngle, pivot = sBack) {
                    val cwW = (13f * uiScale).dp.toPx()
                    val cwH = (12f * uiScale).dp.toPx()
                    drawRoundRect(
                        color = if (isDark) Color(0xFF4B4B52) else Color(0xFF5D6672),
                        topLeft = Offset(sBack.x - cwW / 2f, sBack.y - cwH / 2f),
                        size = Size(cwW, cwH),
                        cornerRadius = CornerRadius(2.5.dp.toPx() * uiScale, 2.5.dp.toPx() * uiScale)
                    )
                }

                drawCircle(
                    color = if (isDark) Color(0xFF18181B) else Color(0xFF3E4550),
                    radius = (4.2f * uiScale).dp.toPx(),
                    center = Offset(pivotX, pivotY)
                )

                rotate(degrees = armAngle + 8f, pivot = sTip) {
                    val hsW = (11f * uiScale).dp.toPx()
                    val hsH = (18f * uiScale).dp.toPx()
                    drawRoundRect(
                        color = if (isDark) Color(0xFF111113) else Color(0xFF1E2228),
                        topLeft = Offset(sTip.x - hsW / 2f, sTip.y - hsH / 2f),
                        size = Size(hsW, hsH),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                    val stW = (4f * uiScale).dp.toPx().coerceAtLeast(2.dp.toPx())
                    val stH = (3.5f * uiScale).dp.toPx().coerceAtLeast(2.dp.toPx())
                    drawRoundRect(
                        color = primary.copy(alpha = if (musicState.isPlaying) 0.95f else 0.55f),
                        topLeft = Offset(sTip.x - stW / 2f, sTip.y + hsH * 0.22f),
                        size = Size(stW, stH),
                        cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                    )
                }
            }

            if (!compact) {
                Text(
                    text = "33⅓ RPM · CD",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 8.sp,
                    letterSpacing = 0.8.sp,
                    color = onSurfaceVariant.copy(alpha = 0.78f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 36.dp, bottom = 15.dp)
                )
            }
        }
    }
}

@Composable
fun Mp3PlayerFace(
    musicState: ConnectedMusicState,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrev: () -> Unit,
    onSeek: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.surface.luminance() < 0.5f
    val primary = scheme.primary
    val livePos = rememberLivePositionMs(musicState)
    val progress = computePlaybackProgress(livePos, musicState.durationMs)

    // Smooth animated equalizer phase while playing
    val eqPhase = remember { Animatable(0f) }
    LaunchedEffect(musicState.isPlaying) {
        if (!musicState.isPlaying) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            val frameNanos = withFrameNanos { it }
            if (lastNanos != 0L) {
                val deltaSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
                eqPhase.snapTo((eqPhase.value + deltaSec * 4.8f) % (2f * PI.toFloat()))
            }
            lastNanos = frameNanos
        }
    }

    // Strictly derived from MaterialTheme.colorScheme so dark mode is true neutral obsidian glass
    val chassisBrush = if (isDark) {
        Brush.verticalGradient(
            listOf(
                scheme.surfaceContainerHigh.copy(alpha = 0.88f),
                scheme.surface.copy(alpha = 0.84f),
                scheme.surfaceContainerLow.copy(alpha = 0.90f)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                scheme.surfaceContainerHigh.copy(alpha = 0.92f),
                scheme.surfaceVariant.copy(alpha = 0.86f),
                scheme.surfaceContainer.copy(alpha = 0.90f)
            )
        )
    }
    val chassisBorder = glassBorderBrush()

    val lcdBrush = if (isDark) {
        Brush.verticalGradient(
            listOf(scheme.background.copy(alpha = 0.96f), scheme.surfaceContainerLow.copy(alpha = 0.94f))
        )
    } else {
        Brush.verticalGradient(
            listOf(scheme.surfaceVariant.copy(alpha = 0.92f), scheme.surfaceContainerLow.copy(alpha = 0.96f))
        )
    }
    val lcdBorder = if (isDark) scheme.outline.copy(alpha = 0.85f) else scheme.outline.copy(alpha = 0.72f)
    val lcdInk = scheme.onSurface
    val lcdMuted = scheme.onSurfaceVariant
    val lcdAccent = primary

    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 380.dp)
            .shadow(
                elevation = if (isDark) 12.dp else 10.dp,
                shape = RoundedCornerShape(26.dp),
                ambientColor = if (isDark) Color.Black else scheme.onSurface.copy(alpha = 0.25f),
                spotColor = if (isDark) Color.Black else scheme.onSurface.copy(alpha = 0.25f)
            )
            .clip(RoundedCornerShape(26.dp))
            .background(chassisBrush)
            .border(1.3.dp, chassisBorder, RoundedCornerShape(26.dp))
            .padding(14.dp)
            .testTag("mp3_player_face")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top MP3 hardware header strip (decorative speaker grille dots + Hi-Fi badge)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Headphones,
                        contentDescription = null,
                        tint = lcdMuted.copy(alpha = 0.80f),
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "MP3 · HI-FI",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                        color = lcdMuted.copy(alpha = 0.82f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    val dotColor = lcdMuted.copy(alpha = 0.42f)
                    repeat(5) {
                        Box(
                            modifier = Modifier
                                .size(3.5.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Recessed Glass OLED / LCD Display Screen
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(lcdBrush)
                    .border(1.2.dp, lcdBorder, RoundedCornerShape(16.dp))
                    .padding(12.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (musicState.isPlaying) lcdAccent else lcdMuted.copy(alpha = 0.55f))
                            )
                            Text(
                                text = if (musicState.isPlaying) strings.soundscapeStatusPlaying else strings.soundscapeStatusPaused,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = if (musicState.isPlaying) lcdAccent else lcdMuted
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (musicState.sourcePackageLabel.isNotBlank()) {
                                Text(
                                    text = musicState.sourcePackageLabel,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 9.sp,
                                    color = lcdMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = if (musicState.isPlaying) lcdAccent else lcdMuted.copy(alpha = 0.6f),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (musicState.albumArt != null) {
                            Image(
                                bitmap = musicState.albumArt.asImageBitmap(),
                                contentDescription = musicState.trackTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(108.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(1.dp, lcdBorder, RoundedCornerShape(14.dp))
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(108.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(lcdAccent.copy(alpha = 0.14f))
                                    .border(1.dp, lcdBorder, RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = lcdAccent,
                                    modifier = Modifier.size(44.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 108.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = musicState.trackTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = lcdInk,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (musicState.artist.isNotBlank()) {
                                    Text(
                                        text = musicState.artist,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = lcdMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (musicState.album.isNotBlank()) {
                                    Text(
                                        text = musicState.album,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 9.sp,
                                        color = lcdMuted.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // 7-bar animated equalizer matched to theme primary
                            Canvas(
                                modifier = Modifier
                                    .width(44.dp)
                                    .height(26.dp)
                            ) {
                                val bars = 7
                                val gap = 2.5.dp.toPx()
                                val barWidth = (size.width - gap * (bars - 1)) / bars
                                val phase = eqPhase.value
                                for (i in 0 until bars) {
                                    val frac = if (musicState.isPlaying) {
                                        (0.28f + 0.68f * ((sin(phase + i * 0.95f) + 1f) / 2f) *
                                            (0.65f + 0.35f * sin(phase * 0.6f + i * 1.7f).coerceAtLeast(0f))).coerceIn(0.18f, 1f)
                                    } else {
                                        0.14f + (i % 3) * 0.05f
                                    }
                                    val barH = size.height * frac
                                    drawRoundRect(
                                        color = if (musicState.isPlaying) lcdAccent else lcdMuted.copy(alpha = 0.45f),
                                        topLeft = Offset(i * (barWidth + gap), size.height - barH),
                                        size = Size(barWidth, barH),
                                        cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    PlaybackProgressBar(
                        progress = progress,
                        positionMs = livePos,
                        durationMs = musicState.durationMs,
                        trackColor = lcdMuted.copy(alpha = 0.25f),
                        fillColor = lcdAccent,
                        timeColor = lcdMuted,
                        onSeek = onSeek
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Tactile Glass MP3 Control Pad (matched neutral monochrome obsidian/glass)
            val padBrush = if (isDark) {
                Brush.verticalGradient(
                    listOf(
                        scheme.surfaceContainerLow.copy(alpha = 0.85f),
                        scheme.surfaceVariant.copy(alpha = 0.78f)
                    )
                )
            } else {
                Brush.verticalGradient(
                    listOf(Color(0xCFFFFFFF), scheme.surfaceVariant.copy(alpha = 0.86f))
                )
            }
            val padBorder = if (isDark) scheme.onSurface.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.92f)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(padBrush)
                    .border(1.dp, padBorder, RoundedCornerShape(22.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Mp3HardwareButton(
                        onClick = onSkipPrev,
                        icon = Icons.Rounded.SkipPrevious,
                        contentDescription = strings.soundscapePrevTrackCd,
                        isDark = isDark,
                        testTag = "music_prev_button"
                    )

                    Surface(
                        shape = CircleShape,
                        color = primary,
                        shadowElevation = if (musicState.isPlaying) 12.dp else 5.dp,
                        modifier = Modifier
                            .size(64.dp)
                            .border(
                                width = 2.dp,
                                color = if (isDark) scheme.onPrimary.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.75f),
                                shape = CircleShape
                            )
                            .clickable(onClick = onPlayPause)
                            .testTag("music_play_pause_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (musicState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (musicState.isPlaying) strings.soundscapePauseCd else strings.soundscapePlayCd,
                                tint = scheme.onPrimary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    Mp3HardwareButton(
                        onClick = onSkipNext,
                        icon = Icons.Rounded.SkipNext,
                        contentDescription = strings.soundscapeNextTrackCd,
                        isDark = isDark,
                        testTag = "music_next_button"
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaybackProgressBar(
    progress: Float,
    positionMs: Long,
    durationMs: Long,
    trackColor: Color,
    fillColor: Color,
    timeColor: Color,
    onSeek: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    val latestOnSeek by rememberUpdatedState(onSeek)
    val latestDurationMs by rememberUpdatedState(durationMs)

    val displayFraction = if (isDragging) dragFraction else progress.coerceIn(0f, 1f)
    val displayPositionMs = if (isDragging && durationMs > 0L) {
        (dragFraction * durationMs).toLong().coerceIn(0L, durationMs)
    } else {
        positionMs
    }

    val trackHeight by animateDpAsState(
        targetValue = if (isDragging) 6.dp else 4.dp,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "seek_track_height"
    )
    val thumbScale by animateFloatAsState(
        targetValue = if (isDragging) 1f else 0f,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "seek_thumb_scale"
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(48.dp)
                .semantics {
                    progressBarRangeInfo = ProgressBarRangeInfo(displayFraction, 0f..1f)
                    if (durationMs > 0L) {
                        setProgress { target ->
                            val clamped = target.coerceIn(0f, 1f)
                            latestOnSeek((clamped * latestDurationMs).toLong())
                            true
                        }
                    }
                }
                .pointerInput(durationMs > 0L) {
                    if (durationMs <= 0L) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val widthPx = size.width.toFloat().coerceAtLeast(1f)
                        isDragging = true
                        dragFraction = (down.position.x / widthPx).coerceIn(0f, 1f)
                        down.consume()

                        var pointerId = down.id
                        var completed = false
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == pointerId }
                                    ?: event.changes.firstOrNull()
                                    ?: break
                                pointerId = change.id
                                if (change.pressed) {
                                    dragFraction = (change.position.x / widthPx).coerceIn(0f, 1f)
                                    change.consume()
                                } else {
                                    dragFraction = (change.position.x / widthPx).coerceIn(0f, 1f)
                                    change.consume()
                                    completed = true
                                    break
                                }
                            }
                        } finally {
                            val targetMs = (dragFraction * latestDurationMs)
                                .toLong()
                                .coerceIn(0L, latestDurationMs)
                            isDragging = false
                            if (completed && latestDurationMs > 0L) {
                                latestOnSeek(targetMs)
                            }
                        }
                    }
                }
                .testTag("music_seek_bar")
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp)
                    .align(Alignment.Center)
                    .padding(bottom = 6.dp)
            ) {
                val h = trackHeight.toPx()
                val cy = size.height / 2f
                val corner = CornerRadius(h / 2f, h / 2f)

                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(0f, cy - h / 2f),
                    size = Size(size.width, h),
                    cornerRadius = corner
                )

                val fillW = (size.width * displayFraction)
                    .coerceAtLeast(if (displayFraction > 0f) h else 0f)
                if (fillW > 0f) {
                    drawRoundRect(
                        color = fillColor,
                        topLeft = Offset(0f, cy - h / 2f),
                        size = Size(fillW, h),
                        cornerRadius = corner
                    )
                }

                if (thumbScale > 0.01f) {
                    val thumbRadius = 6.5.dp.toPx() * thumbScale
                    val thumbX = (size.width * displayFraction)
                        .coerceIn(thumbRadius, (size.width - thumbRadius).coerceAtLeast(thumbRadius))
                    drawCircle(
                        color = fillColor.copy(alpha = 0.24f * thumbScale),
                        radius = thumbRadius * 1.55f,
                        center = Offset(thumbX, cy)
                    )
                    drawCircle(
                        color = fillColor,
                        radius = thumbRadius,
                        center = Offset(thumbX, cy)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatTrackTime(displayPositionMs),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = if (isDragging) fillColor else timeColor
                )
                Text(
                    text = if (durationMs > 0L) formatTrackTime(durationMs) else "--:--",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = timeColor
                )
            }
        }
    }
}

@Composable
private fun GlassTransportButton(
    onClick: () -> Unit,
    contentDescription: String,
    icon: ImageVector,
    isDark: Boolean,
    testTag: String
) {
    val scheme = MaterialTheme.colorScheme
    val bg = if (isDark) scheme.surfaceVariant.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.72f)
    val rim = if (isDark) scheme.outline.copy(alpha = 0.85f) else scheme.outline.copy(alpha = 0.75f)
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, rim, CircleShape)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = scheme.onSurface
        )
    }
}

@Composable
private fun Mp3HardwareButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    isDark: Boolean,
    testTag: String
) {
    val scheme = MaterialTheme.colorScheme
    val btnBrush = if (isDark) {
        Brush.verticalGradient(listOf(scheme.surfaceContainerHigh, scheme.surfaceContainerLow))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFFFFFFF), scheme.surfaceVariant))
    }
    val rim = if (isDark) scheme.outline.copy(alpha = 0.9f) else scheme.outline.copy(alpha = 0.85f)
    Box(
        modifier = Modifier
            .size(50.dp)
            .shadow(elevation = if (isDark) 6.dp else 4.dp, shape = CircleShape)
            .clip(CircleShape)
            .background(btnBrush)
            .border(1.dp, rim, CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = scheme.onSurface,
            modifier = Modifier.size(26.dp)
        )
    }
}
