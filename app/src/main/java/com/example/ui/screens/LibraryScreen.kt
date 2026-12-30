package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.UserPreferencesState
import com.example.data.model.AppLanguage
import com.example.data.model.BookEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.LibraryAppearanceSettings
import com.example.data.model.LibraryFilterTab
import com.example.data.model.SortOption
import com.example.ui.LibraryStats
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.components.BlurryGlassPanel
import com.example.ui.components.Book3DCoverItem
import com.example.ui.components.GlassBookshelfPlank
import com.example.ui.components.LibraryStudioSheet
import com.example.ui.components.ReadingRoomBackdrop
import com.example.ui.components.dismissKeyboardOnTapOutside
import com.example.ui.components.dismissKeyboardOnTapOutsideOf
import com.example.ui.components.glassBorderBrush
import com.example.ui.components.glassCardColor
import com.example.ui.components.glassDialogContainerColor
import com.example.ui.components.glassFilterChipColors
import com.example.ui.components.glassSheetContainerColor
import com.example.ui.components.glassSurface
import com.example.ui.components.immersiveTopPadding
import com.example.ui.components.modalBlurBackdrop
import com.example.ui.components.recordBackdropLayer
import com.example.ui.components.rememberCoverBitmap
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.adaptiveSp
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryScreen(
    books: List<BookEntity>,
    allBooksCount: Int,
    categories: List<CategoryEntity>,
    preferences: UserPreferencesState,
    activeFilterTab: LibraryFilterTab,
    isShuffled: Boolean,
    continueReadingBook: BookEntity?,
    libraryStats: LibraryStats,
    searchQuery: String,
    isScanning: Boolean,
    scanNotice: String?,
    isMultiSelectMode: Boolean,
    selectedBookKeys: Set<String>,
    onToggleMultiSelectMode: (Boolean) -> Unit,
    onToggleBookSelection: (String) -> Unit,
    onSelectAllBooks: (List<String>) -> Unit,
    onClearBookSelection: () -> Unit,
    onDeleteSelectedBooks: () -> Unit,
    onMoveSelectedBooksToCategory: (Long?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectFilterTab: (LibraryFilterTab) -> Unit,
    onToggleShuffle: () -> Unit,
    onPickRandomBook: () -> Unit,
    onDismissScanNotice: () -> Unit,
    onSelectBook: (BookEntity) -> Unit,
    onResumeBook: (BookEntity) -> Unit,
    onScanDevice: () -> Unit,
    onOpenFolderPicker: () -> Unit,
    onOpenFilePicker: () -> Unit,
    onSetSortOption: (SortOption) -> Unit,
    onToggleDarkMode: () -> Unit,
    onSelectAppLanguage: (AppLanguage) -> Unit = {},
    onSelectCategory: (Long?, Boolean) -> Unit,
    onCreateCategory: (String, Long) -> Unit,
    onDeleteCategory: (Long) -> Unit,
    onUpdateAppearance: (LibraryAppearanceSettings) -> Unit,
    onOpenQuote: (com.example.data.model.SavedQuote) -> Unit,
    onDeleteQuote: (String) -> Unit,
    onDeleteVocab: (String) -> Unit,
    onOpenEyeRest: () -> Unit,
    onScrollInProgressChange: (Boolean) -> Unit,
    onOpenAtmosphere: () -> Unit = {},
    activeSoundsCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var showSortMenu by remember { mutableStateOf(false) }
    var showAddMenu by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(false) }
    var isSearchFieldFocused by remember { mutableStateOf(false) }
    var searchFieldBoundsInRoot by remember { mutableStateOf<Rect?>(null) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var showStudioSheet by remember { mutableStateOf(false) }
    var showNewCategoryDialog by remember { mutableStateOf(false) }
    var showMoveCategoryDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    val appearance = preferences.libraryAppearance
    val lazyListState = rememberLazyListState()
    var scrollPulse by remember { mutableIntStateOf(0) }
    var isScrolling by remember { mutableStateOf(false) }

    val shelfScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (abs(available.y) > 2f && abs(available.y) > abs(available.x) * 1.2f) {
                    isScrolling = true
                    scrollPulse++
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                val vy = maxOf(abs(consumed.y), abs(available.y))
                val vx = maxOf(abs(consumed.x), abs(available.x))
                if (vy > 2f && vy > vx * 1.2f) {
                    isScrolling = true
                    scrollPulse++
                }
                return Offset.Zero
            }
        }
    }

    LaunchedEffect(lazyListState.isScrollInProgress, scrollPulse) {
        if (lazyListState.isScrollInProgress) {
            isScrolling = true
        } else if (isScrolling) {
            delay(380L)
            if (!lazyListState.isScrollInProgress) {
                isScrolling = false
            }
        }
    }

    LaunchedEffect(isScrolling) {
        onScrollInProgressChange(isScrolling)
    }

    DisposableEffect(Unit) {
        onDispose { onScrollInProgressChange(false) }
    }

    val density = LocalDensity.current
    var topChromeHeightPx by remember { mutableIntStateOf(0) }
    val topChromeHeightDp = with(density) { topChromeHeightPx.toDp() }.coerceAtLeast(132.dp)

    val isAnyModalOpen = showStudioSheet || showNewCategoryDialog || showMoveCategoryDialog || showDeleteConfirmDialog
    val libraryBackdropLayer = rememberGraphicsLayer()
    var libraryBackdropOrigin by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(showSearchBar) {
        if (!showSearchBar) {
            isSearchFieldFocused = false
            searchFieldBoundsInRoot = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .dismissKeyboardOnTapOutsideOf(
                isInputFocused = isSearchFieldFocused,
                excludeBoundsInRoot = { searchFieldBoundsInRoot }
            )
            .modalBlurBackdrop(isBlurred = isAnyModalOpen, radius = 18.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords -> libraryBackdropOrigin = coords.positionInRoot() }
                .recordBackdropLayer(libraryBackdropLayer)
        ) {
        ReadingRoomBackdrop()

        // Full-Screen Adaptive Bookshelf (4 per row in Portrait filling width edge-to-edge, 6 per row in Landscape)
        if (books.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topChromeHeightDp)
            ) {
                EmptyBookshelfState(
                    isDarkMode = preferences.isDarkMode,
                    hasSearchQuery = searchQuery.isNotBlank() || activeFilterTab != LibraryFilterTab.ALL,
                    isScanning = isScanning,
                    onScanDevice = onScanDevice,
                    onOpenFolderPicker = onOpenFolderPicker,
                    onOpenFilePicker = onOpenFilePicker,
                    onResetFilters = {
                        onSearchQueryChange("")
                        onSelectCategory(null, false)
                        onSelectFilterTab(LibraryFilterTab.ALL)
                    }
                )
            }
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(shelfScrollConnection)
            ) {
                val isLandscape = maxWidth > maxHeight
                val shelfChunkSize = when (appearance.shelfCoverSize) {
                    com.example.data.model.ShelfCoverSize.COMPACT -> if (isLandscape) 7 else 5
                    com.example.data.model.ShelfCoverSize.STANDARD -> if (isLandscape) 6 else 4
                    com.example.data.model.ShelfCoverSize.COLLECTOR -> if (isLandscape) 5 else 3
                }
                val isWide = maxWidth >= 600.dp
                // Portrait uses full available width so rotating leaves zero extra trailing gap
                val shelfContentWidth = if (isLandscape) maxWidth.coerceAtMost(1280.dp) else maxWidth
                val horizontalPad = if (isWide) 18.dp else 12.dp
                val itemGap = if (isWide) 14.dp else 10.dp
                val coverWidth = ((shelfContentWidth - horizontalPad * 2 - itemGap * (shelfChunkSize - 1)) / shelfChunkSize.toFloat())
                    .coerceAtLeast(52.dp)
                val coverHeight = coverWidth * 1.46f

                val shelves = remember(books, shelfChunkSize) {
                    books.chunked(shelfChunkSize)
                }

                LazyColumn(
                    state = lazyListState,
                    contentPadding = PaddingValues(top = topChromeHeightDp + 10.dp, bottom = 140.dp),
                    verticalArrangement = Arrangement.spacedBy(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(shelves.size) { shelfIndex ->
                        Interactive3DCoverShelfRow(
                            books = shelves[shelfIndex],
                            isDarkMode = preferences.isDarkMode,
                            showBadges = appearance.showCoverBadges,
                            coverWidth = coverWidth,
                            coverHeight = coverHeight,
                            itemGap = itemGap,
                            horizontalPad = horizontalPad,
                            shelfContentWidth = shelfContentWidth,
                            isMultiSelectMode = isMultiSelectMode,
                            selectedBookKeys = selectedBookKeys,
                            onSelectBook = onSelectBook,
                            onToggleSelectBook = { book -> onToggleBookSelection(book.uniqueKey) },
                            onLongClickBook = { book ->
                                if (!isMultiSelectMode) onToggleMultiSelectMode(true)
                                onToggleBookSelection(book.uniqueKey)
                            }
                        )
                    }
                }
            }
        }
        }

        // Top Toolbars Overlay: live blurry frosted glass header that fades smoothly out on scroll
        AnimatedVisibility(
            visible = !isScrolling,
            enter = fadeIn(tween(340)),
            exit = fadeOut(tween(130)),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            BlurryGlassPanel(
                backdropLayer = libraryBackdropLayer,
                backdropOriginInRoot = libraryBackdropOrigin,
                shape = RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp),
                blurRadius = 24.dp,
                elevation = 14.dp,
                topAlpha = 0.66f,
                bottomAlpha = 0.50f,
                modifier = Modifier.fillMaxWidth()
            ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .immersiveTopPadding()
                    .padding(bottom = 6.dp)
                    .onSizeChanged { size ->
                        if (size.height > 0) topChromeHeightPx = size.height
                    }
            ) {
                val isPhoneHeader = maxWidth < 600.dp

                Column(modifier = Modifier.fillMaxWidth()) {
                    // Minimalist Glass Library Header with Adaptive App Logo & Full Title on Phones
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = if (isPhoneHeader) 14.dp else 16.dp,
                                end = if (isPhoneHeader) 4.dp else 6.dp,
                                top = if (isPhoneHeader) 6.dp else 8.dp,
                                bottom = if (isPhoneHeader) 2.dp else 4.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.marginalia_logo),
                            contentDescription = stringResource(id = R.string.cd_marginalia_logo),
                            modifier = Modifier
                                .size(if (isPhoneHeader) 22.dp else 32.dp)
                                .testTag("main_screen_app_logo"),
                            colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onBackground)
                        )
                        Spacer(modifier = Modifier.width(if (isPhoneHeader) 8.dp else 12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(id = R.string.app_name),
                                fontFamily = PlayfairDisplayFontFamily,
                                fontSize = adaptiveSp(if (isPhoneHeader) 20f else 27f),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = strings.volumeCountLabel(books.size),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        IconButton(
                            onClick = {
                                showSearchBar = !showSearchBar
                                if (!showSearchBar) {
                                    focusManager.clearFocus(force = true)
                                    keyboardController?.hide()
                                    onSearchQueryChange("")
                                }
                            },
                            modifier = Modifier.testTag("library_search_button")
                        ) {
                            Icon(
                                imageVector = if (showSearchBar) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = strings.librarySearchCd,
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        if (!isPhoneHeader) {
                            IconButton(
                                onClick = { onToggleMultiSelectMode(!isMultiSelectMode) },
                                modifier = Modifier.testTag("multiselect_toggle_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Checklist,
                                    contentDescription = strings.libraryMultiSelectCd,
                                    tint = if (isMultiSelectMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }

                        IconButton(
                            onClick = onOpenAtmosphere,
                            modifier = Modifier.testTag("library_atmosphere_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (activeSoundsCount > 0) {
                                        Badge(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ) {
                                            Text("$activeSoundsCount")
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = strings.libraryAtmosphereCd,
                                    tint = if (activeSoundsCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }

                        if (!isPhoneHeader) {
                            IconButton(
                                onClick = { showStudioSheet = true },
                                modifier = Modifier.testTag("reading_stats_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Build,
                                    contentDescription = strings.libraryStudioCd,
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }

                            Box {
                                IconButton(
                                    onClick = { showSortMenu = true },
                                    modifier = Modifier.testTag("sort_menu_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Sort,
                                        contentDescription = strings.librarySortCd,
                                        tint = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                                SortOptionsDropdown(
                                    expanded = showSortMenu,
                                    currentSort = preferences.sortOption,
                                    sortAscending = preferences.sortAscending,
                                    isShuffled = isShuffled,
                                    isDarkMode = preferences.isDarkMode,
                                    onDismissRequest = { showSortMenu = false },
                                    onSelect = onSetSortOption,
                                    onToggleShuffle = onToggleShuffle,
                                    onPickRandomBook = onPickRandomBook,
                                    onToggleDarkMode = onToggleDarkMode
                                )
                            }
                        }

                        Box {
                            IconButton(
                                onClick = { showAddMenu = true },
                                modifier = Modifier.testTag("add_books_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = strings.libraryAddCd,
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            DropdownMenu(
                                expanded = showAddMenu,
                                onDismissRequest = { showAddMenu = false },
                                shape = RoundedCornerShape(18.dp),
                                containerColor = glassSheetContainerColor(),
                                shadowElevation = 16.dp,
                                tonalElevation = 0.dp,
                                border = BorderStroke(1.dp, glassBorderBrush())
                            ) {
                                val menuItemColors = MenuDefaults.itemColors(
                                    textColor = MaterialTheme.colorScheme.onSurface,
                                    leadingIconColor = MaterialTheme.colorScheme.onSurface
                                )
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    text = {
                                        Text(
                                            strings.libraryScanDevice,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    colors = menuItemColors,
                                    onClick = {
                                        showAddMenu = false
                                        onScanDevice()
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.CreateNewFolder,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    text = {
                                        Text(
                                            strings.libraryScanFolder,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    colors = menuItemColors,
                                    onClick = {
                                        showAddMenu = false
                                        onOpenFolderPicker()
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.FileOpen,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    text = {
                                        Text(
                                            strings.libraryOpenAnyFile,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    colors = menuItemColors,
                                    onClick = {
                                        showAddMenu = false
                                        onOpenFilePicker()
                                    }
                                )
                            }
                        }
                    }

                    if (isPhoneHeader) {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            TextButton(
                                onClick = { onToggleMultiSelectMode(!isMultiSelectMode) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("multiselect_toggle_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Checklist,
                                    contentDescription = strings.libraryMultiSelectCd,
                                    tint = if (isMultiSelectMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.librarySelectShort,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isMultiSelectMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            TextButton(
                                onClick = { showStudioSheet = true },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("reading_stats_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Build,
                                    contentDescription = strings.libraryStudioCd,
                                    tint = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.libraryStudioShort,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            Box {
                                TextButton(
                                    onClick = { showSortMenu = true },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("sort_menu_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Sort,
                                        contentDescription = strings.librarySortCd,
                                        tint = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = strings.librarySortShort,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                SortOptionsDropdown(
                                    expanded = showSortMenu,
                                    currentSort = preferences.sortOption,
                                    sortAscending = preferences.sortAscending,
                                    isShuffled = isShuffled,
                                    isDarkMode = preferences.isDarkMode,
                                    onDismissRequest = { showSortMenu = false },
                                    onSelect = onSetSortOption,
                                    onToggleShuffle = onToggleShuffle,
                                    onPickRandomBook = onPickRandomBook,
                                    onToggleDarkMode = onToggleDarkMode
                                )
                            }
                        }
                    }

                // Multi-Select Frosted Glass Action Bar
                AnimatedVisibility(visible = isMultiSelectMode) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .glassSurface(
                                shape = RoundedCornerShape(18.dp),
                                elevation = 8.dp,
                                topAlpha = 0.86f,
                                bottomAlpha = 0.72f
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = strings.selectedCountLabel(selectedBookKeys.size),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false
                            )
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = {
                                        if (selectedBookKeys.size == books.size) {
                                            onClearBookSelection()
                                        } else {
                                            onSelectAllBooks(books.map { it.uniqueKey })
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        if (selectedBookKeys.size == books.size) strings.actionDeselect else strings.actionAll,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                Button(
                                    onClick = { showMoveCategoryDialog = true },
                                    enabled = selectedBookKeys.isNotEmpty(),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(strings.actionMove, maxLines = 1, softWrap = false)
                                }
                                Button(
                                    onClick = { showDeleteConfirmDialog = true },
                                    enabled = selectedBookKeys.isNotEmpty(),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(strings.actionDelete, maxLines = 1, softWrap = false)
                                }
                                IconButton(onClick = { onToggleMultiSelectMode(false) }) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = strings.libraryExitMultiSelectCd,
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                // Expandable Live Search Bar
                AnimatedVisibility(visible = showSearchBar) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = {
                            Text(
                                strings.librarySearchPlaceholder,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedContainerColor = glassCardColor(0.50f),
                            unfocusedContainerColor = glassCardColor(0.38f),
                            cursorColor = MaterialTheme.colorScheme.primary,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                        ),
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                focusManager.clearFocus(force = true)
                                keyboardController?.hide()
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .onGloballyPositioned { coords ->
                                searchFieldBoundsInRoot = coords.boundsInRoot()
                            }
                            .onFocusChanged { focusState ->
                                isSearchFieldFocused = focusState.isFocused
                            }
                    )
                }

                AnimatedVisibility(visible = scanNotice != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .glassSurface(
                                shape = RoundedCornerShape(16.dp),
                                elevation = 6.dp,
                                topAlpha = 0.82f,
                                bottomAlpha = 0.66f
                            )
                            .clickable { onDismissScanNotice() }
                    ) {
                        Text(
                            text = scanNotice.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }

                // Custom Categories + Format & Shuffle Filter Row
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = preferences.selectedCategoryId == null && !preferences.favoritesOnly && activeFilterTab == LibraryFilterTab.ALL,
                            onClick = {
                                onSelectCategory(null, false)
                                onSelectFilterTab(LibraryFilterTab.ALL)
                            },
                            colors = glassFilterChipColors(),
                            label = { Text(strings.libraryAllBooksChip, maxLines = 1, softWrap = false) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = preferences.favoritesOnly,
                            onClick = { onSelectCategory(null, !preferences.favoritesOnly) },
                            colors = glassFilterChipColors(),
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Favorite,
                                    contentDescription = null,
                                    tint = if (preferences.favoritesOnly) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            label = { Text(strings.libraryFavoritesChip, maxLines = 1, softWrap = false) }
                        )
                    }
                    items(LibraryFilterTab.entries.filter { it != LibraryFilterTab.ALL }) { tab ->
                        FilterChip(
                            selected = activeFilterTab == tab,
                            onClick = {
                                onSelectFilterTab(if (activeFilterTab == tab) LibraryFilterTab.ALL else tab)
                            },
                            colors = glassFilterChipColors(),
                            label = { Text(strings.filterTabLabel(tab), maxLines = 1, softWrap = false) }
                        )
                    }
                    items(categories, key = { it.id }) { cat ->
                        FilterChip(
                            selected = preferences.selectedCategoryId == cat.id,
                            onClick = { onSelectCategory(cat.id, false) },
                            colors = glassFilterChipColors(),
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color(cat.colorArgb))
                                )
                            },
                            label = { Text(cat.name, maxLines = 1, softWrap = false) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = false,
                            onClick = { showNewCategoryDialog = true },
                            colors = glassFilterChipColors(),
                            leadingIcon = {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text(strings.libraryCategoryChip, maxLines = 1, softWrap = false) },
                            modifier = Modifier.testTag("add_category_chip")
                        )
                    }
                }

                if (continueReadingBook != null && searchQuery.isBlank()) {
                    ContinueReadingBanner(
                        book = continueReadingBook,
                        isDarkMode = preferences.isDarkMode,
                        onResume = { onResumeBook(continueReadingBook) },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
                }
            }
            }
        }
    }

    if (showStudioSheet) {
        LibraryStudioSheet(
            preferences = preferences,
            libraryStats = libraryStats,
            books = books,
            onToggleDarkMode = onToggleDarkMode,
            onSelectAppLanguage = onSelectAppLanguage,
            onUpdateAppearance = onUpdateAppearance,
            onPickRandomBook = onPickRandomBook,
            onOpenQuote = onOpenQuote,
            onDeleteQuote = onDeleteQuote,
            onOpenEyeRest = onOpenEyeRest,
            onDismiss = { showStudioSheet = false }
        )
    }

    if (showNewCategoryDialog) {
        NewCategoryDialog(
            categories = categories,
            onDismiss = { showNewCategoryDialog = false },
            onCreate = { name, color ->
                onCreateCategory(name, color)
                showNewCategoryDialog = false
            },
            onDeleteCategory = onDeleteCategory
        )
    }

    if (showMoveCategoryDialog) {
        MoveCategoryDialog(
            categories = categories,
            onDismiss = { showMoveCategoryDialog = false },
            onMove = { catId ->
                onMoveSelectedBooksToCategory(catId)
                showMoveCategoryDialog = false
            }
        )
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            containerColor = glassDialogContainerColor(),
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            title = {
                Text(
                    strings.libraryDeleteSelectedTitle,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    strings.deleteSelectedBody(selectedBookKeys.size),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirmDialog = false
                    onDeleteSelectedBooks()
                }) {
                    Text(strings.actionDelete, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text(strings.actionCancel, color = MaterialTheme.colorScheme.primary)
                }
            }
        )
    }
}

@Composable
private fun Interactive3DCoverShelfRow(
    books: List<BookEntity>,
    isDarkMode: Boolean,
    showBadges: Boolean,
    coverWidth: Dp,
    coverHeight: Dp,
    itemGap: Dp,
    horizontalPad: Dp,
    shelfContentWidth: Dp,
    isMultiSelectMode: Boolean,
    selectedBookKeys: Set<String>,
    onSelectBook: (BookEntity) -> Unit,
    onToggleSelectBook: (BookEntity) -> Unit,
    onLongClickBook: (BookEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.width(shelfContentWidth)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPad),
            horizontalArrangement = Arrangement.spacedBy(itemGap, Alignment.Start),
            verticalAlignment = Alignment.Bottom
        ) {
            books.forEach { book ->
                Book3DCoverItem(
                    book = book,
                    coverWidth = coverWidth,
                    coverHeight = coverHeight,
                    showBadges = showBadges,
                    isMultiSelectMode = isMultiSelectMode,
                    isSelected = selectedBookKeys.contains(book.uniqueKey),
                    onSelectToggle = onToggleSelectBook,
                    onPullSelect = onSelectBook,
                    onLongClick = { onLongClickBook(book) }
                )
            }
        }

        GlassBookshelfPlank(
            isDarkMode = isDarkMode,
            modifier = Modifier.padding(horizontal = 10.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmptyBookshelfState(
    isDarkMode: Boolean,
    hasSearchQuery: Boolean,
    isScanning: Boolean,
    onScanDevice: () -> Unit,
    onOpenFolderPicker: () -> Unit,
    onOpenFilePicker: () -> Unit,
    onResetFilters: () -> Unit
) {
    val strings = LocalAppStrings.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Book,
            contentDescription = null,
            modifier = Modifier.size(54.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = if (hasSearchQuery) strings.libraryEmptyFilteredTitle else strings.libraryEmptyTitle,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (hasSearchQuery) strings.libraryEmptyFilteredBody else strings.libraryEmptyBody,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(22.dp))

        GlassBookshelfPlank(
            isDarkMode = isDarkMode,
            modifier = Modifier.fillMaxWidth()
        )

        if (hasSearchQuery) {
            Spacer(modifier = Modifier.height(18.dp))
            OutlinedButton(onClick = onResetFilters) {
                Text(strings.libraryResetSearchFilters)
            }
        } else {
            Spacer(modifier = Modifier.height(22.dp))
            Button(
                onClick = onScanDevice,
                enabled = !isScanning,
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (isScanning) strings.libraryScanningStorage else strings.libraryScanDeviceButton,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onOpenFolderPicker,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(strings.libraryScanFolderButton, maxLines = 1, softWrap = false)
                }
                OutlinedButton(
                    onClick = onOpenFilePicker,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(strings.libraryOpenFileButton, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewCategoryDialog(
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onCreate: (String, Long) -> Unit,
    onDeleteCategory: (Long) -> Unit
) {
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf("") }
    val palette = listOf(
        0xFF3A4F63L, 0xFF4C6358L, 0xFF5D4638L, 0xFF6B3E4AL, 0xFF2D4356L,
        0xFF4A3B6CL, 0xFF6C3B55L, 0xFF315C52L, 0xFF5E5236L, 0xFF683838L,
        0xFF354856L, 0xFF523D64L, 0xFF44583EL, 0xFF634A3AL, 0xFF2B6CB0L,
        0xFF2F855AL, 0xFFB7791FL, 0xFF97266DL
    )
    var selectedColor by remember { mutableLongStateOf(palette.first()) }
    var red by remember { mutableIntStateOf(((selectedColor shr 16) and 0xFF).toInt()) }
    var green by remember { mutableIntStateOf(((selectedColor shr 8) and 0xFF).toInt()) }
    var blue by remember { mutableIntStateOf((selectedColor and 0xFF).toInt()) }

    val customColorArgb = (0xFFL shl 24) or ((red.toLong() and 0xFFL) shl 16) or ((green.toLong() and 0xFFL) shl 8) or (blue.toLong() and 0xFFL)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = glassDialogContainerColor(),
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        title = {
            Text(
                strings.libraryCategoriesTitle,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .dismissKeyboardOnTapOutside()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.libraryNewCategoryLabel) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedLabelColor = MaterialTheme.colorScheme.primary,
                        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        cursorColor = MaterialTheme.colorScheme.primary,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    strings.libraryPresetSwatches,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    palette.forEach { argb ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .border(
                                    width = if (customColorArgb == argb) 3.dp else 1.dp,
                                    color = if (customColorArgb == argb) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable {
                                    selectedColor = argb
                                    red = ((argb shr 16) and 0xFF).toInt()
                                    green = ((argb shr 8) and 0xFF).toInt()
                                    blue = (argb and 0xFF).toInt()
                                }
                        )
                    }
                }

                // Custom Category Color Mixer (RGB)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = glassCardColor(0.52f),
                    border = BorderStroke(1.dp, glassBorderBrush()),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                strings.libraryCustomColorMixer,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(Color(customColorArgb))
                                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                )
                                Text(
                                    text = String.format("#%02X%02X%02X", red, green, blue),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text("${strings.colorRed}: $red", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Slider(value = red.toFloat(), onValueChange = { red = it.roundToInt() }, valueRange = 0f..255f)
                        Text("${strings.colorGreen}: $green", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Slider(value = green.toFloat(), onValueChange = { green = it.roundToInt() }, valueRange = 0f..255f)
                        Text("${strings.colorBlue}: $blue", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Slider(value = blue.toFloat(), onValueChange = { blue = it.roundToInt() }, valueRange = 0f..255f)
                    }
                }

                if (categories.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        strings.libraryExistingCategoriesHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    categories.forEach { cat ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onDeleteCategory(cat.id) }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(Color(cat.colorArgb)))
                                Text(
                                    cat.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(strings.actionRemove, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (name.isNotBlank()) onCreate(name, customColorArgb) },
                enabled = name.isNotBlank()
            ) { Text(strings.actionCreate) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.actionClose) }
        }
    )
}

@Composable
private fun MoveCategoryDialog(
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onMove: (Long?) -> Unit
) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = glassDialogContainerColor(),
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        title = {
            Text(
                strings.libraryMoveCategoryTitle,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = glassCardColor(0.48f),
                    border = BorderStroke(1.dp, glassBorderBrush()),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onMove(null) }
                ) {
                    Text(
                        text = strings.libraryUnassignedCategory,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(14.dp)
                    )
                }
                categories.forEach { cat ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = glassCardColor(0.48f),
                        border = BorderStroke(1.dp, glassBorderBrush()),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onMove(cat.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(Color(cat.colorArgb)))
                            Text(cat.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.actionCancel) }
        }
    )
}

@Composable
private fun ContinueReadingBanner(
    book: BookEntity,
    isDarkMode: Boolean = false,
    onResume: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val coverBitmap = rememberCoverBitmap(book.coverImagePath)
    val accentOrWhite = MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier
            .fillMaxWidth()
            .glassSurface(
                shape = RoundedCornerShape(18.dp),
                elevation = 8.dp,
                topAlpha = 0.78f,
                bottomAlpha = 0.58f
            )
            .clickable { onResume() }
            .testTag("continue_reading_banner")
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (coverBitmap != null) {
                Image(
                    bitmap = coverBitmap,
                    contentDescription = book.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp, 64.dp)
                        .clip(RoundedCornerShape(6.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(44.dp, 64.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(book.spineColorArgb)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = book.format.label,
                        fontSize = adaptiveSp(9f),
                        color = Color(book.spineAccentArgb),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.libraryContinueReading,
                    style = MaterialTheme.typography.labelSmall,
                    color = accentOrWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = PlayfairDisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = strings.pagesLeftLabel(book.pagesLeft),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                contentDescription = strings.libraryResumeReadingCd,
                tint = accentOrWhite
            )
        }
    }
}

@Composable
private fun SortOptionsDropdown(
    expanded: Boolean,
    currentSort: SortOption,
    sortAscending: Boolean,
    isShuffled: Boolean,
    isDarkMode: Boolean,
    onDismissRequest: () -> Unit,
    onSelect: (SortOption) -> Unit,
    onToggleShuffle: () -> Unit,
    onPickRandomBook: () -> Unit,
    onToggleDarkMode: () -> Unit
) {
    val strings = LocalAppStrings.current
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(18.dp),
        containerColor = glassSheetContainerColor(),
        shadowElevation = 16.dp,
        tonalElevation = 0.dp,
        border = BorderStroke(1.dp, glassBorderBrush())
    ) {
        val menuItemColors = MenuDefaults.itemColors(
            textColor = MaterialTheme.colorScheme.onSurface,
            leadingIconColor = MaterialTheme.colorScheme.onSurface
        )
        SortOption.entries.forEach { option ->
            val isSelected = currentSort == option && !isShuffled
            val suffix = if (isSelected) {
                if (sortAscending) strings.librarySortAscSuffix else strings.librarySortDescSuffix
            } else {
                ""
            }
            DropdownMenuItem(
                leadingIcon = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Sort,
                        contentDescription = null,
                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                text = {
                    Text(
                        text = "${strings.sortOptionLabel(option)}$suffix",
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                },
                colors = menuItemColors,
                onClick = {
                    onDismissRequest()
                    onSelect(option)
                }
            )
        }
        DropdownMenuItem(
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = null,
                    tint = if (isShuffled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            text = {
                Text(
                    text = if (isShuffled) strings.libraryUnshuffleShelf else strings.libraryShuffleShelf,
                    color = if (isShuffled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
            },
            colors = menuItemColors,
            onClick = {
                onDismissRequest()
                onToggleShuffle()
            }
        )
        DropdownMenuItem(
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Casino,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            text = {
                Text(
                    text = strings.libraryBookRoulette,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            colors = menuItemColors,
            onClick = {
                onDismissRequest()
                onPickRandomBook()
            }
        )
        DropdownMenuItem(
            leadingIcon = {
                Icon(
                    imageVector = if (isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            text = {
                Text(
                    text = if (isDarkMode) strings.librarySwitchToLight else strings.librarySwitchToDark,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            colors = menuItemColors,
            onClick = {
                onDismissRequest()
                onToggleDarkMode()
            }
        )
    }
}

