package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AmbientCategory
import com.example.audio.AmbientMixerState
import com.example.audio.AmbientSoundCatalog
import com.example.audio.AmbientSoundItem
import com.example.audio.ConnectedMusicState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import com.example.data.model.MusicPlayerFace
import com.example.ui.components.BlurryGlassPanel
import com.example.ui.components.MusicPlayerFaceDeck
import com.example.ui.components.MusicPlayerFaceSwitcher
import com.example.ui.components.ReadingRoomBackdrop
import com.example.ui.components.glassFilterChipColors
import com.example.ui.components.glassSurface
import com.example.ui.components.immersiveTopPadding
import com.example.ui.components.recordBackdropLayer
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.adaptiveSp
import kotlin.math.roundToInt

private data class SoundscapePreset(
    val name: String,
    val volumes: Map<String, Float>
)

private val curatedPresets = listOf(
    SoundscapePreset("Rainy Café", mapOf("window_rain" to 0.55f, "coffee_shop" to 0.45f, "vinyl_crackle" to 0.25f)),
    SoundscapePreset("Winter Hearth", mapOf("fireplace" to 0.65f, "snowy_wind" to 0.42f, "cat_purr" to 0.30f)),
    SoundscapePreset("Ocean Study", mapOf("ocean_shore" to 0.60f, "pine_breeze" to 0.35f, "brown_noise" to 0.25f)),
    SoundscapePreset("Midnight Library", mapOf("quiet_library" to 0.55f, "grandfather_clock" to 0.40f, "page_turns" to 0.40f)),
    SoundscapePreset("Ancient Scriptorium", mapOf("page_turns" to 0.52f, "fireplace" to 0.38f, "quiet_library" to 0.48f)),
    SoundscapePreset("Midnight Train", mapOf("rainy_train" to 0.55f, "vinyl_crackle" to 0.30f, "gentle_rain" to 0.40f)),
    SoundscapePreset("Starlit Balcony", mapOf("night_crickets" to 0.55f, "autumn_leaves" to 0.42f, "rolling_thunder" to 0.22f)),
    SoundscapePreset("Cabin Downpour", mapOf("tin_roof_rain" to 0.58f, "pine_breeze" to 0.36f, "pink_noise" to 0.20f))
)

@Composable
fun SoundscapeScreen(
    ambientState: AmbientMixerState,
    musicState: ConnectedMusicState,
    musicPlayerFace: MusicPlayerFace = MusicPlayerFace.VINYL_CD,
    onSelectMusicPlayerFace: (MusicPlayerFace) -> Unit = {},
    onSetSoundVolume: (String, Float) -> Unit,
    onToggleSound: (String) -> Unit,
    onApplyPreset: (Map<String, Float>) -> Unit,
    onStartSleepTimer: (Int) -> Unit,
    onCancelSleepTimer: () -> Unit,
    onToggleMasterPause: () -> Unit,
    onSetMasterVolume: (Float) -> Unit,
    onStopAllAmbient: () -> Unit,
    onOpenNotificationAccessSettings: () -> Unit,
    onRefreshMusicStatus: () -> Unit,
    onToggleMusicPlayPause: () -> Unit,
    onSkipNextMusic: () -> Unit,
    onSkipPrevMusic: () -> Unit,
    onSeekMusic: (Long) -> Unit = {},
    onOpenEyeRest: () -> Unit,
    onBackToLibrary: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackToLibrary)

    val strings = LocalAppStrings.current
    var selectedCategory by remember { mutableStateOf<AmbientCategory?>(null) }

    val filteredSounds = remember(selectedCategory) {
        if (selectedCategory == null) {
            AmbientSoundCatalog.allSounds
        } else {
            AmbientSoundCatalog.allSounds.filter { it.category == selectedCategory }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 640.dp
        val soundRows = remember(filteredSounds, isTablet) {
            if (isTablet) filteredSounds.chunked(2) else filteredSounds.map { listOf(it) }
        }
        val density = LocalDensity.current
        val atmosphereBackdropLayer = rememberGraphicsLayer()
        var atmosphereBackdropOrigin by remember { mutableStateOf(Offset.Zero) }
        var topHeaderHeightPx by remember { mutableIntStateOf(0) }
        val topHeaderHeightDp = with(density) { topHeaderHeightPx.toDp() }.coerceAtLeast(88.dp)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords -> atmosphereBackdropOrigin = coords.positionInRoot() }
                .recordBackdropLayer(atmosphereBackdropLayer)
        ) {
            ReadingRoomBackdrop()

            LazyColumn(
                contentPadding = PaddingValues(top = topHeaderHeightDp + 10.dp, bottom = 48.dp, start = 16.dp, end = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    PhoneMusicStatusCard(
                        musicState = musicState,
                        musicPlayerFace = musicPlayerFace,
                        onSelectFace = onSelectMusicPlayerFace,
                        onConnectClick = onOpenNotificationAccessSettings,
                        onRefreshClick = onRefreshMusicStatus,
                        onPlayPause = onToggleMusicPlayPause,
                        onSkipNext = onSkipNextMusic,
                        onSkipPrev = onSkipPrevMusic,
                        onSeek = onSeekMusic
                    )
                }

            // Curated Atmospheric Presets
            item {
                Column {
                    Text(
                        text = strings.soundscapePresetsTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(curatedPresets) { preset ->
                            FilterChip(
                                selected = false,
                                onClick = { onApplyPreset(preset.volumes) },
                                colors = glassFilterChipColors(),
                                label = { Text(strings.presetTitle(preset.name, preset.name)) }
                            )
                        }
                    }
                }
            }

            // Active Ambient Mixer Control Header + Sleep Timer
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassSurface(
                            shape = RoundedCornerShape(22.dp),
                            elevation = 8.dp,
                            topAlpha = 0.72f,
                            bottomAlpha = 0.54f
                        )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "${strings.soundscapeMasterMixer} (${AmbientSoundCatalog.allSounds.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (ambientState.activeSoundsCount == 0) {
                                            strings.soundscapeActiveSoundsNone
                                        } else {
                                            strings.soundscapeActiveCount(ambientState.activeSoundsCount)
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row {
                                if (ambientState.activeSoundsCount > 0) {
                                    IconButton(
                                        onClick = onToggleMasterPause,
                                        modifier = Modifier.testTag("master_ambient_toggle")
                                    ) {
                                        Icon(
                                            imageVector = if (ambientState.isMasterPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                            contentDescription = if (ambientState.isMasterPaused) strings.soundscapeAmbientPlayCd else strings.soundscapeAmbientPauseCd,
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    IconButton(
                                        onClick = onStopAllAmbient,
                                        modifier = Modifier.testTag("clear_ambient_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ClearAll,
                                            contentDescription = strings.soundscapeStopAll,
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        if (ambientState.activeSoundsCount > 0) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VolumeUp,
                                    contentDescription = strings.soundscapeMasterVolume,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Slider(
                                    value = ambientState.masterVolume,
                                    onValueChange = onSetMasterVolume,
                                    valueRange = 0f..1f,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${(ambientState.masterVolume * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bedtime,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text("${strings.soundscapeSleepTimer}:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            val remaining = ambientState.sleepRemainingSeconds
                            if (remaining != null) {
                                val min = remaining / 60
                                val sec = remaining % 60
                                FilterChip(
                                    selected = true,
                                    onClick = onCancelSleepTimer,
                                    colors = glassFilterChipColors(),
                                    label = { Text("${String.format("%02d:%02d", min, sec)} • ${strings.actionCancel}") }
                                )
                            } else {
                                listOf(15, 30, 45, 60).forEach { mins ->
                                    FilterChip(
                                        selected = false,
                                        onClick = { onStartSleepTimer(mins) },
                                        colors = glassFilterChipColors(),
                                        label = { Text(strings.soundscapeMinutesPreset(mins)) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Category Filter Chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            colors = glassFilterChipColors(),
                            label = { Text("${strings.soundscapeAllCategories} (${AmbientSoundCatalog.allSounds.size})") }
                        )
                    }
                    items(AmbientCategory.entries) { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            colors = glassFilterChipColors(),
                            label = { Text(strings.ambientCategoryLabel(category)) }
                        )
                    }
                }
            }

            items(soundRows) { rowSounds ->
                if (rowSounds.size == 2) {
                    Row(
                        modifier = Modifier.widthIn(max = 960.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowSounds.forEach { sound ->
                            val volume = ambientState.volumes[sound.id] ?: 0f
                            Box(modifier = Modifier.weight(1f)) {
                                AmbientSoundCard(
                                    sound = sound,
                                    volume = volume,
                                    isMasterPaused = ambientState.isMasterPaused,
                                    onToggle = { onToggleSound(sound.id) },
                                    onVolumeChange = { onSetSoundVolume(sound.id, it) }
                                )
                            }
                        }
                    }
                } else {
                    val sound = rowSounds.first()
                    val volume = ambientState.volumes[sound.id] ?: 0f
                    Box(modifier = Modifier.widthIn(max = 960.dp).fillMaxWidth()) {
                        AmbientSoundCard(
                            sound = sound,
                            volume = volume,
                            isMasterPaused = ambientState.isMasterPaused,
                            onToggle = { onToggleSound(sound.id) },
                            onVolumeChange = { onSetSoundVolume(sound.id, it) }
                        )
                    }
                }
            }
        }
        }

        // Live blurry frosted glass Atmosphere header overlay
        BlurryGlassPanel(
            backdropLayer = atmosphereBackdropLayer,
            backdropOriginInRoot = atmosphereBackdropOrigin,
            shape = RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp),
            blurRadius = 24.dp,
            elevation = 14.dp,
            topAlpha = 0.66f,
            bottomAlpha = 0.50f,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .onSizeChanged { size ->
                    if (size.height > 0) topHeaderHeightPx = size.height
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .immersiveTopPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBackToLibrary,
                    modifier = Modifier.testTag("atmosphere_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = strings.soundscapeBackCd,
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Column(modifier = Modifier.weight(1f).padding(start = 4.dp)) {
                    Text(
                        text = strings.soundscapeTitle,
                        fontFamily = PlayfairDisplayFontFamily,
                        fontSize = adaptiveSp(22f),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = strings.soundscapeSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onOpenEyeRest) {
                    Icon(
                        imageVector = Icons.Rounded.Spa,
                        contentDescription = strings.soundscapeEyeBreakCd,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun PhoneMusicStatusCard(
    musicState: ConnectedMusicState,
    musicPlayerFace: MusicPlayerFace,
    onSelectFace: (MusicPlayerFace) -> Unit,
    onConnectClick: () -> Unit,
    onRefreshClick: () -> Unit,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrev: () -> Unit,
    onSeek: (Long) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .glassSurface(
                shape = RoundedCornerShape(24.dp),
                elevation = 8.dp,
                topAlpha = 0.72f,
                bottomAlpha = 0.54f
            )
            .testTag("phone_music_card")
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.soundscapePhoneMusicTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onRefreshClick, modifier = Modifier.testTag("refresh_music_button")) {
                    Icon(
                        Icons.Rounded.Refresh,
                        contentDescription = strings.soundscapeRefreshPlayer,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                MusicPlayerFaceSwitcher(
                    selectedFace = musicPlayerFace,
                    onSelectFace = onSelectFace
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            when {
                !musicState.isListenerGranted -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.soundscapeNoAccessTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = strings.soundscapeNoAccessBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onConnectClick,
                        modifier = Modifier.fillMaxWidth().testTag("connect_music_access_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.soundscapeGrantAccess)
                    }
                }
                !musicState.hasActiveSession -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.soundscapeNothingPlaying,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = strings.soundscapeNothingPlayingBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                else -> {
                    MusicPlayerFaceDeck(
                        selectedFace = musicPlayerFace,
                        musicState = musicState,
                        onPlayPause = onPlayPause,
                        onSkipNext = onSkipNext,
                        onSkipPrev = onSkipPrev,
                        onSeek = onSeek,
                        compactVinyl = true
                    )
                }
            }
        }
    }
}

@Composable
private fun AmbientSoundCard(
    sound: AmbientSoundItem,
    volume: Float,
    isMasterPaused: Boolean,
    onToggle: () -> Unit,
    onVolumeChange: (Float) -> Unit
) {
    val strings = LocalAppStrings.current
    val localizedName = strings.soundName(sound.id, sound.name)
    val localizedSubtitle = strings.soundSubtitle(sound.id, sound.subtitle)
    val isActive = volume > 0.01f
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .glassSurface(
                shape = RoundedCornerShape(20.dp),
                elevation = if (isActive) 10.dp else 4.dp,
                topAlpha = if (isActive) 0.90f else 0.74f,
                bottomAlpha = if (isActive) 0.76f else 0.56f,
                borderWidth = if (isActive) 1.5.dp else 1.dp
            )
            .then(
                if (isActive) {
                    Modifier.border(
                        width = 1.5.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(20.dp)
                    )
                } else Modifier
            )
            .testTag("ambient_card_${sound.id}")
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(48.dp).clickable { onToggle() }.testTag("ambient_toggle_${sound.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isActive && !isMasterPaused) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isActive) strings.actionPause else strings.actionPlay,
                            tint = if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = localizedName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(localizedSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                Text(
                    text = "${(volume * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Slider(
                value = volume,
                onValueChange = onVolumeChange,
                valueRange = 0f..1f,
                modifier = Modifier.fillMaxWidth().testTag("ambient_slider_${sound.id}")
            )
        }
    }
}
