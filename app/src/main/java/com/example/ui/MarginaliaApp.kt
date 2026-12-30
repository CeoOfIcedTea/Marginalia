package com.example.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.AiStreamState
import com.example.ui.components.BookDetailModal
import com.example.ui.components.HomeTab
import com.example.ui.components.PreloaderOverlay
import com.example.ui.components.dismissKeyboardOnTapOutside
import com.example.ui.components.glassDialogContainerColor
import com.example.ui.components.modalBlurBackdrop
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.appStringsFor
import com.example.ui.screens.EyeRestBreathingOverlay
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.ReaderScreen
import com.example.ui.screens.SoundscapeScreen
import com.example.ui.theme.MarginaliaTheme

@Composable
fun MarginaliaApp(
    viewModel: MainViewModel = viewModel()
) {
    val context = LocalContext.current
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val allBooks by viewModel.allBooks.collectAsStateWithLifecycle()
    val visibleBooks by viewModel.visibleBooks.collectAsStateWithLifecycle()
    val activeFilterTab by viewModel.libraryFilter.collectAsStateWithLifecycle()
    val isShuffled by viewModel.isShuffledOrder.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val continueReadingBook by viewModel.continueReadingBook.collectAsStateWithLifecycle()
    val libraryStats by viewModel.libraryStats.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val preloader by viewModel.preloader.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val scanNotice by viewModel.scanNotice.collectAsStateWithLifecycle()
    val selectedBook by viewModel.selectedBook.collectAsStateWithLifecycle()
    val readingBook by viewModel.readingBook.collectAsStateWithLifecycle()
    val pendingStartPageIndex by viewModel.pendingStartPageIndex.collectAsStateWithLifecycle()
    val ambientState by viewModel.ambientState.collectAsStateWithLifecycle()
    val musicState by viewModel.musicState.collectAsStateWithLifecycle()
    val isMultiSelectMode by viewModel.isMultiSelectMode.collectAsStateWithLifecycle()
    val selectedBookKeys by viewModel.selectedBookKeys.collectAsStateWithLifecycle()
    val summaryStates by viewModel.summaryStates.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(HomeTab.LIBRARY) }
    var isLibraryScrolling by rememberSaveable { mutableStateOf(false) }
    var showStoragePermissionDialog by rememberSaveable { mutableStateOf(false) }
    var hasPromptedStartupPermission by rememberSaveable { mutableStateOf(false) }
    var showEyeRestOverlay by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(currentTab) {
        if (currentTab != HomeTab.LIBRARY) {
            isLibraryScrolling = false
        }
    }

    // Universal file picker (*/*) so user can try opening any document file
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importFiles(uris)
        }
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            viewModel.registerFolderAndScan(treeUri)
        }
    }

    val storagePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        viewModel.triggerDeviceScan()
    }

    val manageStorageSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.triggerDeviceScan()
    }

    val launchSystemStoragePermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val appIntent = Intent(
                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.parse("package:${context.packageName}")
            )
            runCatching {
                manageStorageSettingsLauncher.launch(appIntent)
            }.onFailure {
                runCatching {
                    manageStorageSettingsLauncher.launch(
                        Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                    )
                }
            }
        } else {
            storagePermLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    val triggerScanWithPermissionCheck: () -> Unit = {
        if (hasStorageScanPermission(context)) {
            viewModel.triggerDeviceScan()
        } else {
            showStoragePermissionDialog = true
        }
    }

    LaunchedEffect(preloader.isVisible) {
        if (!preloader.isVisible && !hasPromptedStartupPermission) {
            hasPromptedStartupPermission = true
            if (!hasStorageScanPermission(context)) {
                showStoragePermissionDialog = true
            }
        }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(ambientState.isActivelyPlaying) {
        if (ambientState.isActivelyPlaying && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasNotif = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasNotif) {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(preferences.isDarkMode) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            com.example.util.AppIconSwitcher.syncIcon(context.applicationContext, preferences.isDarkMode)
        }
    }

    val appLanguage = preferences.appLanguage
    val appStrings = appStringsFor(appLanguage)
    val layoutDirection = if (appLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        MarginaliaTheme(
            isDarkMode = preferences.isDarkMode,
            availableWidthDp = maxWidth.value,
            availableHeightDp = maxHeight.value
        ) {
            CompositionLocalProvider(
                LocalAppLanguage provides appLanguage,
                LocalAppStrings provides appStrings,
                LocalLayoutDirection provides layoutDirection
            ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .dismissKeyboardOnTapOutside()
            ) {
            // Main content + Floating Pill Bottom Toolbar (identical centered floating pill across phones & tablets)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .modalBlurBackdrop(
                        isBlurred = selectedBook != null || showStoragePermissionDialog || showEyeRestOverlay,
                        radius = 18.dp
                    )
            ) {
                when (currentTab) {
                    HomeTab.LIBRARY -> {
                        LibraryScreen(
                            books = visibleBooks,
                            allBooksCount = allBooks.size,
                            categories = categories,
                            preferences = preferences,
                            activeFilterTab = activeFilterTab,
                            isShuffled = isShuffled,
                            continueReadingBook = continueReadingBook,
                            libraryStats = libraryStats,
                            searchQuery = searchQuery,
                            isScanning = isScanning,
                            scanNotice = scanNotice,
                            onSearchQueryChange = viewModel::setSearchQuery,
                            onSelectFilterTab = viewModel::setLibraryFilter,
                            onToggleShuffle = viewModel::toggleShuffleBooks,
                            onPickRandomBook = { viewModel.pickRandomBook() },
                            onDismissScanNotice = viewModel::clearScanNotice,
                            onSelectBook = viewModel::selectBook,
                            onResumeBook = viewModel::openReader,
                            onScanDevice = triggerScanWithPermissionCheck,
                            onOpenFolderPicker = { folderPickerLauncher.launch(null) },
                            onOpenFilePicker = { filePickerLauncher.launch(arrayOf("application/*", "text/*")) },
                            onSetSortOption = viewModel::setSortOption,
                            onToggleDarkMode = viewModel::toggleDarkMode,
                            onSelectAppLanguage = viewModel::setAppLanguage,
                            onSelectCategory = viewModel::selectCategory,
                            onCreateCategory = viewModel::createCategory,
                            onDeleteCategory = viewModel::deleteCategory,
                            onUpdateAppearance = viewModel::updateLibraryAppearance,
                            onOpenQuote = viewModel::openBookFromQuote,
                            onDeleteQuote = viewModel::deleteQuote,
                            onDeleteVocab = viewModel::deleteVocabWord,
                            onOpenEyeRest = { showEyeRestOverlay = true },
                            onScrollInProgressChange = { isLibraryScrolling = it },
                            onOpenAtmosphere = { currentTab = HomeTab.ATMOSPHERE },
                            activeSoundsCount = ambientState.activeSoundsCount,
                            isMultiSelectMode = isMultiSelectMode,
                            selectedBookKeys = selectedBookKeys,
                            onToggleMultiSelectMode = viewModel::toggleMultiSelectMode,
                            onToggleBookSelection = viewModel::toggleBookSelection,
                            onSelectAllBooks = { viewModel.selectAllBooks(it) },
                            onClearBookSelection = viewModel::clearBookSelection,
                            onDeleteSelectedBooks = viewModel::deleteSelectedBooks,
                            onMoveSelectedBooksToCategory = viewModel::moveSelectedBooksToCategory
                        )
                    }
                    HomeTab.ATMOSPHERE -> {
                        SoundscapeScreen(
                            ambientState = ambientState,
                            musicState = musicState,
                            musicPlayerFace = preferences.musicPlayerFace,
                            onSelectMusicPlayerFace = viewModel::setMusicPlayerFace,
                            onSetSoundVolume = viewModel::setAmbientSoundVolume,
                            onToggleSound = viewModel::toggleAmbientSound,
                            onApplyPreset = viewModel::applySoundPreset,
                            onStartSleepTimer = viewModel::startSleepTimer,
                            onCancelSleepTimer = viewModel::cancelSleepTimer,
                            onToggleMasterPause = viewModel::toggleMasterAmbientPause,
                            onSetMasterVolume = viewModel::setMasterAmbientVolume,
                            onStopAllAmbient = viewModel::stopAllAmbient,
                            onOpenNotificationAccessSettings = viewModel::openNotificationAccessSettings,
                            onRefreshMusicStatus = viewModel::refreshPhoneMusic,
                            onToggleMusicPlayPause = viewModel::togglePhoneMusicPlayPause,
                            onSkipNextMusic = viewModel::skipNextPhoneMusic,
                            onSkipPrevMusic = viewModel::skipPreviousPhoneMusic,
                            onSeekMusic = viewModel::seekPhoneMusic,
                            onOpenEyeRest = { showEyeRestOverlay = true },
                            onBackToLibrary = { currentTab = HomeTab.LIBRARY }
                        )
                    }
                }
            }

            BookDetailModal(
                book = selectedBook,
                categories = categories,
                isDarkMode = preferences.isDarkMode,
                summaryState = selectedBook?.let { summaryStates[it.id] } ?: AiStreamState.Idle,
                onGenerateSummary = { viewModel.generateAiSummaryForBook(it, force = true) },
                onDismiss = viewModel::dismissBookDetail,
                onReadBook = viewModel::openReader,
                onOpenAtPage = viewModel::openBookAtPage,
                onToggleFavorite = viewModel::toggleFavorite,
                onAssignCategory = viewModel::assignBookCategory,
                onUpdateMetadata = viewModel::updateBookMetadata,
                onResetProgress = viewModel::resetBookProgress,
                onDeleteBook = viewModel::removeBook
            )

            AnimatedVisibility(
                visible = readingBook != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                val activeBook = readingBook
                if (activeBook != null) {
                    val notes by viewModel.observeNotesForBook(activeBook.id)
                        .collectAsStateWithLifecycle(initialValue = emptyList())

                    ReaderScreen(
                        book = activeBook,
                        notes = notes,
                        vocabVault = preferences.vocabVault,
                        initialPageOverride = pendingStartPageIndex,
                        onConsumeInitialPageOverride = viewModel::consumePendingStartPage,
                        readerSettings = preferences.readerSettings,
                        ambientState = ambientState,
                        musicState = musicState,
                        musicPlayerFace = preferences.musicPlayerFace,
                        onSelectMusicPlayerFace = viewModel::setMusicPlayerFace,
                        onUpdateReaderSettings = viewModel::updateReaderSettings,
                        onUpdateProgress = viewModel::updateReadingProgress,
                        onRecordReadingSeconds = viewModel::recordReadingSeconds,
                        onToggleBookmark = viewModel::toggleBookmark,
                        onAddMarginNote = viewModel::addMarginNote,
                        onDeleteNote = viewModel::deleteNote,
                        onSaveQuote = viewModel::saveQuote,
                        onAddVocabWord = viewModel::addVocabWord,
                        onSetSoundVolume = viewModel::setAmbientSoundVolume,
                        onToggleMasterAudio = viewModel::toggleMasterAmbientPause,
                        onToggleMusicPlayPause = viewModel::togglePhoneMusicPlayPause,
                        onSkipNextMusic = viewModel::skipNextPhoneMusic,
                        onSkipPrevMusic = viewModel::skipPreviousPhoneMusic,
                        onSeekMusic = viewModel::seekPhoneMusic,
                        onClose = viewModel::closeReader
                    )
                }
            }

            AnimatedVisibility(
                visible = showEyeRestOverlay,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                EyeRestBreathingOverlay(
                    onDismiss = { showEyeRestOverlay = false }
                )
            }

            PreloaderOverlay(
                visible = preloader.isVisible,
                progress = preloader.progress,
                statusMessage = preloader.message
            )

            if (showStoragePermissionDialog) {
                AlertDialog(
                    onDismissRequest = { showStoragePermissionDialog = false },
                    containerColor = glassDialogContainerColor(),
                    titleContentColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                    textContentColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                    title = {
                        Text(
                            text = appStrings.storagePermTitle,
                            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
                        )
                    },
                    text = {
                        Text(
                            text = appStrings.storagePermBody,
                            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                showStoragePermissionDialog = false
                                launchSystemStoragePermission()
                            },
                            modifier = Modifier.testTag("grant_storage_permission_button")
                        ) {
                            Text(appStrings.storagePermAllow)
                        }
                    },
                    dismissButton = {
                        Row {
                            TextButton(
                                onClick = {
                                    showStoragePermissionDialog = false
                                    folderPickerLauncher.launch(null)
                                }
                            ) { Text(appStrings.storagePermPickFolder) }
                            TextButton(
                                onClick = { showStoragePermissionDialog = false }
                            ) { Text(appStrings.storagePermNotNow) }
                        }
                    }
                )
            }
        }
        }
    }
    }
}

private fun hasStorageScanPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Environment.isExternalStorageManager()
    } else {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_EXTERNAL_STORAGE
        ) == PackageManager.PERMISSION_GRANTED
    }
}
