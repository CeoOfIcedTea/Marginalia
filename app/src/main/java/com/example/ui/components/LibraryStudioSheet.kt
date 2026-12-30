package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.UserPreferencesState
import com.example.data.model.AppLanguage
import com.example.data.model.BookEntity
import com.example.data.model.LibraryAppearanceSettings
import com.example.data.model.SavedQuote
import com.example.data.model.ShelfCoverSize
import com.example.ui.LibraryStats
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.adaptiveSp

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LibraryStudioSheet(
    preferences: UserPreferencesState,
    libraryStats: LibraryStats,
    books: List<BookEntity>,
    onToggleDarkMode: () -> Unit,
    onSelectAppLanguage: (AppLanguage) -> Unit = {},
    onUpdateAppearance: (LibraryAppearanceSettings) -> Unit,
    onPickRandomBook: () -> Unit,
    onOpenQuote: (SavedQuote) -> Unit,
    onDeleteQuote: (String) -> Unit,
    onOpenEyeRest: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    var selectedTab by remember { mutableIntStateOf(0) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = glassSheetContainerColor(),
        contentColor = MaterialTheme.colorScheme.onSurface,
        scrimColor = glassScrimColor(),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        strings.studioTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        strings.studioSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = {
                    onDismiss()
                    onOpenEyeRest()
                }) {
                    Icon(
                        imageVector = Icons.Rounded.Spa,
                        contentDescription = strings.studioEyeBreakTitle,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    text = {
                        Text(
                            "${strings.studioTabStudio} & ${strings.studioTabStats}",
                            color = if (selectedTab == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    text = {
                        Text(
                            "${strings.studioTabQuotes} (${preferences.savedQuotes.size})",
                            color = if (selectedTab == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        val appearance = preferences.libraryAppearance
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                strings.studioLanguageTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                strings.studioLanguageSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AppLanguage.entries.forEach { lang ->
                                    FilterChip(
                                        selected = preferences.appLanguage == lang,
                                        onClick = { onSelectAppLanguage(lang) },
                                        colors = glassFilterChipColors(),
                                        label = { Text(lang.nativeLabel) },
                                        modifier = Modifier.testTag("studio_language_chip_${lang.code}")
                                    )
                                }
                            }
                        }

                        Text(
                            strings.studioCoverSizeTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ShelfCoverSize.entries.forEach { sizeOption ->
                                FilterChip(
                                    selected = appearance.shelfCoverSize == sizeOption,
                                    onClick = { onUpdateAppearance(appearance.copy(shelfCoverSize = sizeOption)) },
                                    colors = glassFilterChipColors(),
                                    label = { Text(strings.coverSizeLabel(sizeOption)) }
                                )
                            }
                        }

                        StudioSwitchRow(
                            title = strings.studioCoverBadgesTitle,
                            subtitle = strings.studioCoverBadgesSubtitle,
                            checked = appearance.showCoverBadges,
                            onCheckedChange = { onUpdateAppearance(appearance.copy(showCoverBadges = it)) }
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                strings.studioThemeTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = !preferences.isDarkMode,
                                    onClick = { if (preferences.isDarkMode) onToggleDarkMode() },
                                    colors = glassFilterChipColors(),
                                    label = { Text(strings.studioThemeLightLabel) },
                                    modifier = Modifier.testTag("studio_theme_chip_light")
                                )
                                FilterChip(
                                    selected = preferences.isDarkMode,
                                    onClick = { if (!preferences.isDarkMode) onToggleDarkMode() },
                                    colors = glassFilterChipColors(),
                                    label = { Text(strings.studioThemeDarkLabel) },
                                    modifier = Modifier.testTag("studio_theme_chip_dark")
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    onDismiss()
                                    onPickRandomBook()
                                },
                                enabled = books.isNotEmpty(),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.libraryBookRoulette, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onOpenEyeRest()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Spa, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.toolsEyeBreak, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        androidx.compose.foundation.layout.Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassSurface(
                                    shape = RoundedCornerShape(18.dp),
                                    elevation = 4.dp,
                                    topAlpha = 0.65f,
                                    bottomAlpha = 0.45f
                                )
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    strings.studioTabStats,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                TelemetryRow(strings.studioStatTotalBooks, "${libraryStats.totalBooks}")
                                TelemetryRow(strings.studioStatFinished, "${libraryStats.finishedBooks}")
                                TelemetryRow(strings.studioStatPagesRead, "${libraryStats.totalPagesRead}")
                                TelemetryRow(strings.studioStatTimeSpent, "${libraryStats.totalReadingMinutes} ${strings.studioMinutesShort}")
                                TelemetryRow("${strings.studioStatBookmarks} & ${strings.studioStatMarginNotes}", "${libraryStats.totalBookmarks} • ${libraryStats.totalNotes}")
                                val avgProgress = if (books.isEmpty()) 0 else books.sumOf { it.progressPercent } / books.size
                                TelemetryRow(strings.detailReadingProgress, "$avgProgress%")

                                val formatCounts = books.groupingBy { it.format.label }.eachCount()
                                    .entries.sortedByDescending { it.value }.take(6)
                                if (formatCounts.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        strings.detailFormatLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        formatCounts.forEach { (fmt, count) ->
                                            Surface(
                                                shape = RoundedCornerShape(99.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                            ) {
                                                Text(
                                                    text = "$fmt • $count",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        if (preferences.savedQuotes.isEmpty()) {
                            EmptyStudioHint(
                                icon = Icons.Rounded.FormatQuote,
                                title = strings.studioQuotesEmptyTitle,
                                subtitle = strings.studioQuotesEmptyBody
                            )
                        } else {
                            preferences.savedQuotes.forEach { quote ->
                                androidx.compose.foundation.layout.Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .glassSurface(
                                            shape = RoundedCornerShape(16.dp),
                                            elevation = 4.dp,
                                            topAlpha = 0.65f,
                                            bottomAlpha = 0.45f
                                        )
                                        .clickable {
                                            onDismiss()
                                            onOpenQuote(quote)
                                        }
                                        .testTag("studio_quote_card_${quote.id}")
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(
                                            text = "“${quote.text}”",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontStyle = FontStyle.Italic,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${quote.bookTitle} • ${strings.studioPageLabel(quote.pageNumber)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(onClick = {
                                                val shareText = "\"${quote.text}\"\n— ${quote.author}, ${quote.bookTitle} (${strings.studioPageLabel(quote.pageNumber)})"
                                                val intent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                                }
                                                context.startActivity(Intent.createChooser(intent, strings.studioShareQuoteTitle))
                                            }) {
                                                Icon(Icons.Rounded.Share, contentDescription = strings.studioShareQuoteCd, tint = MaterialTheme.colorScheme.primary)
                                            }
                                            IconButton(onClick = { onDeleteQuote(quote.id) }) {
                                                Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.studioDeleteQuoteCd, tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = stringResource(id = R.string.preloader_credit),
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = adaptiveSp(13f),
                        lineHeight = adaptiveSp(19f),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                        letterSpacing = adaptiveSp(0.3f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, bottom = 8.dp, start = 12.dp, end = 12.dp)
                            .testTag("studio_credit_footer")
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioSwitchRow(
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
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun TelemetryRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun EmptyStudioHint(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
