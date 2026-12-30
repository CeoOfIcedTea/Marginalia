package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.MusicPlayerFaceDeck
import com.example.ui.components.MusicPlayerFaceSwitcher
import com.example.ui.components.dismissKeyboardOnTapOutside
import com.example.ui.components.glassDialogContainerColor
import com.example.ui.components.glassFilterChipColors
import com.example.ui.components.glassScrimColor
import com.example.ui.components.glassSheetContainerColor
import com.example.ui.components.glassSurface
import com.example.audio.AmbientMixerState
import com.example.audio.AmbientSoundCatalog
import com.example.audio.ConnectedMusicState
import com.example.data.model.BlueLightFilterPreset
import com.example.data.model.BookFormat
import com.example.data.model.MusicPlayerFace
import com.example.data.model.NoteEntity
import com.example.data.model.PageFlipStyle
import com.example.data.model.ReaderFontChoice
import com.example.data.model.ReaderMarginSize
import com.example.data.model.ReaderPaperTheme
import com.example.data.model.ReaderSettings
import com.example.data.model.TapZoneMode
import com.example.reader.ChapterJump
import com.example.reader.SearchMatch
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.readerColorScheme
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReaderOptionsSheet(
    isVisualDocument: Boolean,
    readerSettings: ReaderSettings,
    onUpdateSettings: (ReaderSettings) -> Unit,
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
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = strings.optionsTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(14.dp))

            Text(strings.optionsPaperToneUi, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(
                strings.optionsPaperToneUiHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ReaderPaperTheme.entries.forEach { theme ->
                    val swatchColor = readerColorScheme(theme, false).background
                    FilterChip(
                        selected = readerSettings.paperTheme == theme,
                        onClick = { onUpdateSettings(readerSettings.copy(paperTheme = theme)) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f), CircleShape)
                            )
                        },
                        label = { Text(strings.paperThemeLabel(theme)) },
                        colors = glassFilterChipColors(),
                        modifier = Modifier.testTag("paper_tone_chip_${theme.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(strings.optionsPdfBackground, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(
                strings.optionsPdfBackgroundHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ReaderPaperTheme.entries.forEach { bgTheme ->
                    val swatchColor = readerColorScheme(bgTheme, false).background
                    FilterChip(
                        selected = readerSettings.pdfBackgroundTheme == bgTheme,
                        onClick = { onUpdateSettings(readerSettings.copy(pdfBackgroundTheme = bgTheme)) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f), CircleShape)
                            )
                        },
                        label = { Text(strings.paperThemeLabel(bgTheme)) },
                        colors = glassFilterChipColors(),
                        modifier = Modifier.testTag("pdf_bg_chip_${bgTheme.name.lowercase()}")
                    )
                }
            }

            if (!isVisualDocument) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(strings.optionsTypography, style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ReaderFontChoice.entries.forEach { font ->
                        FilterChip(
                            selected = readerSettings.fontChoice == font,
                            onClick = { onUpdateSettings(readerSettings.copy(fontChoice = font)) },
                            label = { Text(strings.fontChoiceLabel(font)) },
                            colors = glassFilterChipColors()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(strings.optionsFontSize, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text("${readerSettings.fontSizeSp.roundToInt()} sp", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Slider(
                    value = readerSettings.fontSizeSp,
                    onValueChange = { onUpdateSettings(readerSettings.copy(fontSizeSp = it)) },
                    valueRange = 13f..28f
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(strings.optionsLineSpacing, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(String.format("%.1fx", readerSettings.lineHeightMultiplier), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Slider(
                    value = readerSettings.lineHeightMultiplier,
                    onValueChange = { onUpdateSettings(readerSettings.copy(lineHeightMultiplier = it)) },
                    valueRange = 1.2f..2.2f
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(strings.optionsLetterSpacing, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(String.format("%+.2f em", readerSettings.letterSpacingEm), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Slider(
                    value = readerSettings.letterSpacingEm,
                    onValueChange = { onUpdateSettings(readerSettings.copy(letterSpacingEm = it)) },
                    valueRange = -0.02f..0.10f
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(strings.optionsParagraphSpacing, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text("${readerSettings.paragraphSpacingDp.roundToInt()} dp", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Slider(
                    value = readerSettings.paragraphSpacingDp,
                    onValueChange = { onUpdateSettings(readerSettings.copy(paragraphSpacingDp = it)) },
                    valueRange = 4f..24f
                )

                Spacer(modifier = Modifier.height(6.dp))
                Text(strings.optionsMargins, style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReaderMarginSize.entries.forEach { margin ->
                        FilterChip(
                            selected = readerSettings.marginSize == margin,
                            onClick = { onUpdateSettings(readerSettings.copy(marginSize = margin)) },
                            label = { Text(strings.marginSizeLabel(margin)) },
                            colors = glassFilterChipColors()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.optionsJustifyText, style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = readerSettings.justifyText,
                        onCheckedChange = { onUpdateSettings(readerSettings.copy(justifyText = it)) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(strings.optionsBlueLightFilter, style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                BlueLightFilterPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = abs(readerSettings.warmNightTint - preset.tintStrength) < 0.05f,
                        onClick = { onUpdateSettings(readerSettings.copy(warmNightTint = preset.tintStrength)) },
                        label = { Text(strings.blueLightLabel(preset)) },
                        colors = glassFilterChipColors()
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(strings.actionCustom, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${(readerSettings.warmNightTint * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Slider(
                value = readerSettings.warmNightTint,
                onValueChange = { onUpdateSettings(readerSettings.copy(warmNightTint = it)) },
                valueRange = 0f..0.8f
            )

            Spacer(modifier = Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(strings.optionsBrightness, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (readerSettings.screenBrightness < 0f) strings.optionsBrightnessSystem else "${(readerSettings.screenBrightness * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (readerSettings.screenBrightness >= 0f) {
                        TextButton(onClick = { onUpdateSettings(readerSettings.copy(screenBrightness = -1f)) }) {
                            Text(strings.optionsBrightnessSystem)
                        }
                    }
                }
            }
            Slider(
                value = if (readerSettings.screenBrightness < 0f) 0.55f else readerSettings.screenBrightness,
                onValueChange = { onUpdateSettings(readerSettings.copy(screenBrightness = it.coerceIn(0.08f, 1f))) },
                valueRange = 0.08f..1f
            )

            Spacer(modifier = Modifier.height(8.dp))
            Text(strings.optionsPageFlipStyle, style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PageFlipStyle.entries.forEach { style ->
                    val isSelected = readerSettings.pageFlipAnimation && readerSettings.pageFlipStyle == style ||
                        (!readerSettings.pageFlipAnimation && style == PageFlipStyle.INSTANT)
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            onUpdateSettings(
                                readerSettings.copy(
                                    pageFlipStyle = style,
                                    pageFlipAnimation = style != PageFlipStyle.INSTANT
                                )
                            )
                        },
                        label = { Text(strings.flipStyleLabel(style)) },
                        colors = glassFilterChipColors(),
                        modifier = Modifier.testTag("page_flip_style_${style.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(strings.optionsTapZones, style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TapZoneMode.entries.forEach { zone ->
                    FilterChip(
                        selected = readerSettings.tapZoneMode == zone,
                        onClick = { onUpdateSettings(readerSettings.copy(tapZoneMode = zone)) },
                        label = { Text(strings.tapZoneLabel(zone)) },
                        colors = glassFilterChipColors()
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(strings.optionsDualPageMode, style = MaterialTheme.typography.bodyMedium)
                }
                Switch(
                    checked = readerSettings.isDualPageMode,
                    onCheckedChange = { onUpdateSettings(readerSettings.copy(isDualPageMode = it)) }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.optionsVolumeKeys, style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = readerSettings.volumeKeyTurn,
                    onCheckedChange = { onUpdateSettings(readerSettings.copy(volumeKeyTurn = it)) }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.optionsHapticTurn, style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = readerSettings.hapticPageTurn,
                    onCheckedChange = { onUpdateSettings(readerSettings.copy(hapticPageTurn = it)) }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.optionsShowPageChrome, style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = readerSettings.showPageChrome,
                    onCheckedChange = { onUpdateSettings(readerSettings.copy(showPageChrome = it)) }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.optionsKeepScreenOn, style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = readerSettings.keepScreenOn,
                    onCheckedChange = { onUpdateSettings(readerSettings.copy(keepScreenOn = it)) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderContentsAndNotesSheet(
    chapters: List<ChapterJump>,
    notes: List<NoteEntity>,
    onJumpToPage: (Int) -> Unit,
    onDeleteNote: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedTab by remember { mutableIntStateOf(if (chapters.size > 1) 0 else 1) }
    val bookmarks = remember(notes) { notes.filter { it.isBookmark } }
    val marginNotes = remember(notes) { notes.filter { !it.isBookmark && it.noteText.isNotBlank() } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = glassSheetContainerColor(),
        contentColor = MaterialTheme.colorScheme.onSurface,
        scrimColor = glassScrimColor()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    text = { Text("${strings.sheetTabContents} (${chapters.size})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    text = { Text("${strings.sheetTabBookmarks} (${bookmarks.size})") }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    text = { Text("${strings.sheetTabNotes} (${marginNotes.size})") }
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp)
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        if (chapters.isEmpty()) {
                            item {
                                Text(
                                    strings.sheetNoContents,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(chapters) { ch ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .glassSurface(
                                            shape = RoundedCornerShape(14.dp),
                                            elevation = 4.dp,
                                            topAlpha = 0.76f,
                                            bottomAlpha = 0.56f
                                        )
                                        .clickable {
                                            onJumpToPage(ch.startPageIndex)
                                            onDismiss()
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = ch.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = strings.studioPageLabel(ch.startPageIndex + 1),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        if (bookmarks.isEmpty()) {
                            item {
                                Text(
                                    strings.sheetNoBookmarks,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(bookmarks, key = { it.id }) { bm ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .glassSurface(
                                            shape = RoundedCornerShape(14.dp),
                                            elevation = 4.dp,
                                            topAlpha = 0.76f,
                                            bottomAlpha = 0.56f
                                        )
                                        .clickable {
                                            onJumpToPage(bm.pageIndex)
                                            onDismiss()
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text("${strings.readerPageLabel} ${bm.pageIndex + 1}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                        IconButton(onClick = { onDeleteNote(bm.id) }) {
                                            Icon(
                                                Icons.Outlined.DeleteOutline,
                                                contentDescription = strings.sheetDeleteNoteCd,
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        if (marginNotes.isEmpty()) {
                            item {
                                Text(
                                    strings.sheetNoNotes,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(marginNotes, key = { it.id }) { note ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .glassSurface(
                                            shape = RoundedCornerShape(14.dp),
                                            elevation = 4.dp,
                                            topAlpha = 0.76f,
                                            bottomAlpha = 0.56f
                                        )
                                        .clickable {
                                            onJumpToPage(note.pageIndex)
                                            onDismiss()
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Icon(Icons.Rounded.EditNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${strings.readerPageLabel} ${note.pageIndex + 1}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(note.noteText, style = MaterialTheme.typography.bodyMedium)
                                        }
                                        IconButton(onClick = { onDeleteNote(note.id) }) {
                                            Icon(
                                                Icons.Outlined.DeleteOutline,
                                                contentDescription = strings.sheetDeleteNoteCd,
                                                tint = MaterialTheme.colorScheme.error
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderSearchSheet(
    onSearch: (String) -> List<SearchMatch>,
    onSelectMatch: (pageIndex: Int, query: String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var query by remember { mutableStateOf("") }
    val results = remember(query) { onSearch(query) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = glassSheetContainerColor(),
        contentColor = MaterialTheme.colorScheme.onSurface,
        scrimColor = glassScrimColor()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .dismissKeyboardOnTapOutside()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = strings.sheetSearchBookTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                placeholder = { Text(strings.sheetSearchBookPlaceholder, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier.height(260.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (query.trim().length >= 2 && results.isEmpty()) {
                    item {
                        Text(
                            strings.sheetSearchEmpty,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(results) { match ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassSurface(
                                    shape = RoundedCornerShape(14.dp),
                                    elevation = 4.dp,
                                    topAlpha = 0.76f,
                                    bottomAlpha = 0.56f
                                )
                                .clickable {
                                    onSelectMatch(match.pageIndex, query.trim())
                                    onDismiss()
                                }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(match.chapterTitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text("${strings.readerPageLabel} ${match.pageIndex + 1}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = match.snippet,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderSoundSheet(
    ambientState: AmbientMixerState,
    musicState: ConnectedMusicState,
    musicPlayerFace: MusicPlayerFace = MusicPlayerFace.CLASSIC,
    onSelectMusicPlayerFace: (MusicPlayerFace) -> Unit = {},
    onSetSoundVolume: (String, Float) -> Unit,
    onToggleMasterAudio: () -> Unit,
    onToggleMusicPlayPause: () -> Unit,
    onSkipNextMusic: () -> Unit,
    onSkipPrevMusic: () -> Unit,
    onSeekMusic: (Long) -> Unit = {},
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
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.soundscapeTitle, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
                if (ambientState.activeSoundsCount > 0) {
                    FilterChip(
                        selected = !ambientState.isMasterPaused,
                        onClick = onToggleMasterAudio,
                        label = {
                            Text(if (ambientState.isMasterPaused) "${strings.actionResume} (${ambientState.activeSoundsCount})" else "${strings.actionPause} (${ambientState.activeSoundsCount})")
                        },
                        colors = glassFilterChipColors()
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val quickList = remember(ambientState.volumes) {
                AmbientSoundCatalog.allSounds.sortedByDescending {
                    (ambientState.volumes[it.id] ?: 0f) > 0.01f
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(
                        when {
                            !musicState.hasActiveSession -> 280.dp
                            musicPlayerFace == MusicPlayerFace.MP3_SKIN -> 468.dp
                            musicPlayerFace == MusicPlayerFace.VINYL_CD -> 408.dp
                            else -> 396.dp
                        }
                    ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (musicState.hasActiveSession) {
                    item(key = "reader_music_player") {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            MusicPlayerFaceSwitcher(
                                selectedFace = musicPlayerFace,
                                onSelectFace = onSelectMusicPlayerFace
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            MusicPlayerFaceDeck(
                                selectedFace = musicPlayerFace,
                                musicState = musicState,
                                onPlayPause = onToggleMusicPlayPause,
                                onSkipNext = onSkipNextMusic,
                                onSkipPrev = onSkipPrevMusic,
                                onSeek = onSeekMusic,
                                compactVinyl = true
                            )
                        }
                    }
                }

                items(quickList, key = { it.id }) { item ->
                    val vol = ambientState.volumes[item.id] ?: 0f
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassSurface(
                                shape = RoundedCornerShape(14.dp),
                                elevation = 4.dp,
                                topAlpha = 0.76f,
                                bottomAlpha = 0.56f
                            )
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(strings.soundName(item.id, item.name), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                                Text("${(vol * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Slider(value = vol, onValueChange = { onSetSoundVolume(item.id, it) }, valueRange = 0f..1f)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AddMarginNoteDialog(
    pageNumber: Int,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = glassDialogContainerColor(),
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        title = { Text("${strings.sheetTabNotes} • ${strings.studioPageLabel(pageNumber)}") },
        text = {
            Box(modifier = Modifier.dismissKeyboardOnTapOutside()) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(strings.sheetAddNotePlaceholder) },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (text.isNotBlank()) onSave(text) },
                enabled = text.isNotBlank()
            ) {
                Text(strings.sheetAddNoteButton)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.actionCancel) }
        }
    )
}

@Composable
fun GoToPageDialog(
    currentPage: Int,
    totalPages: Int,
    onJumpToPage: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var input by remember { mutableStateOf("${currentPage + 1}") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = glassDialogContainerColor(),
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        title = { Text(strings.sheetGoToPageTitle) },
        text = {
            Box(modifier = Modifier.dismissKeyboardOnTapOutside()) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { next -> input = next.filter { it.isDigit() } },
                    label = { Text("${strings.readerPageLabel} (1 - $totalPages)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val target = (input.toIntOrNull() ?: (currentPage + 1)).coerceIn(1, totalPages) - 1
                    onJumpToPage(target)
                    onDismiss()
                }
            ) {
                Text(strings.actionGo)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.actionCancel) }
        }
    )
}
