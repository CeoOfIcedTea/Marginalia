package com.example.ui.i18n

import androidx.compose.runtime.compositionLocalOf
import com.example.audio.AmbientCategory
import com.example.data.model.AppLanguage
import com.example.data.model.BlueLightFilterPreset
import com.example.data.model.LibraryFilterTab
import com.example.data.model.PageFlipStyle
import com.example.data.model.ReaderFontChoice
import com.example.data.model.ReaderMarginSize
import com.example.data.model.ReaderPaperTheme
import com.example.data.model.ShelfCoverSize
import com.example.data.model.SortOption
import com.example.data.model.TapZoneMode
import com.example.reader.SupportedLanguage

val LocalAppLanguage = compositionLocalOf { AppLanguage.ENGLISH }
val LocalAppStrings = compositionLocalOf<AppStrings> { EnglishAppStrings }

fun appStringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.ENGLISH -> EnglishAppStrings
    AppLanguage.ARABIC -> ArabicAppStrings
}

interface AppStrings {
    val language: AppLanguage

    // Common actions
    val actionCancel: String
    val actionClose: String
    val actionSave: String
    val actionDelete: String
    val actionDone: String
    val actionApply: String
    val actionReset: String
    val actionRetry: String
    val actionRefresh: String
    val actionCopy: String
    val actionShare: String
    val actionRemove: String
    val actionCreate: String
    val actionMove: String
    val actionAll: String
    val actionDeselect: String
    val actionBack: String
    val actionOpen: String
    val actionDefine: String
    val actionSelectAll: String
    val actionLookup: String
    val actionClear: String
    val actionNext: String
    val actionPrevious: String
    val actionUndo: String
    val actionRedo: String
    val actionEdit: String
    val actionSearch: String
    val actionTranslate: String
    val actionGo: String
    val actionOk: String
    val actionAdd: String
    val actionStop: String
    val actionPause: String
    val actionPlay: String
    val actionResume: String
    val actionCustom: String

    // App Shell & Navigation
    val tabLibrary: String
    val tabAtmosphere: String
    val storagePermTitle: String
    val storagePermBody: String
    val storagePermAllow: String
    val storagePermPickFolder: String
    val storagePermNotNow: String

    // Library & Header
    val librarySearchCd: String
    val libraryMultiSelectCd: String
    val libraryAtmosphereCd: String
    val libraryStudioCd: String
    val librarySortCd: String
    val libraryAddCd: String
    val librarySelectShort: String
    val libraryStudioShort: String
    val librarySortShort: String
    val librarySearchPlaceholder: String
    val libraryAllBooksChip: String
    val libraryFavoritesChip: String
    val libraryCategoryChip: String
    val libraryScanDevice: String
    val libraryScanFolder: String
    val libraryOpenAnyFile: String
    val libraryExitMultiSelectCd: String
    val libraryContinueReading: String
    val libraryResumeReadingCd: String
    val libraryShuffleShelf: String
    val libraryUnshuffleShelf: String
    val libraryBookRoulette: String
    val librarySwitchToLight: String
    val librarySwitchToDark: String
    val librarySortAscSuffix: String
    val librarySortDescSuffix: String
    val libraryDeleteSelectedTitle: String
    val libraryEmptyTitle: String
    val libraryEmptyFilteredTitle: String
    val libraryEmptyBody: String
    val libraryEmptyFilteredBody: String
    val libraryResetSearchFilters: String
    val libraryScanningStorage: String
    val libraryScanDeviceButton: String
    val libraryScanFolderButton: String
    val libraryOpenFileButton: String
    val libraryCategoriesTitle: String
    val libraryNewCategoryLabel: String
    val libraryPresetSwatches: String
    val libraryCustomColorMixer: String
    val libraryExistingCategoriesHint: String
    val libraryMoveCategoryTitle: String
    val libraryUnassignedCategory: String
    val colorRed: String
    val colorGreen: String
    val colorBlue: String

    fun volumeCountLabel(count: Int): String
    fun pagesLeftLabel(pages: Int): String
    fun selectedCountLabel(count: Int): String
    fun deleteSelectedBody(count: Int): String

    // ViewModel notices
    val noticeScanLimited: String
    val noticeImagesRejected: String
    val noticeImportFailed: String
    val noticeNoDocsFound: String
    fun noticeAddedDocs(added: Int, skippedImages: Boolean): String
    fun noticeScanAdded(added: Int, total: Int): String
    fun noticeScanUpToDate(total: Int): String
    fun noticeBookNotFoundForQuote(title: String): String

    // Reader Studio Sheet (Main Menu)
    val studioTitle: String
    val studioSubtitle: String
    val studioTabStudio: String
    val studioTabStats: String
    val studioTabQuotes: String
    val studioAppearanceLabel: String
    val studioThemeTitle: String
    val studioThemeLightLabel: String
    val studioThemeDarkLabel: String
    val studioThemeDarkSubtitle: String
    val studioThemeLightSubtitle: String
    val studioLanguageTitle: String
    val studioLanguageSubtitle: String
    val studioCoverSizeTitle: String
    val studioCoverBadgesTitle: String
    val studioCoverBadgesSubtitle: String
    val studioDiscoveryWellnessLabel: String
    val studioRouletteSubtitle: String
    val studioEyeBreakTitle: String
    val studioEyeBreakSubtitle: String
    val studioStatTotalBooks: String
    val studioStatFinished: String
    val studioStatPagesRead: String
    val studioStatTimeSpent: String
    val studioStatBookmarks: String
    val studioStatMarginNotes: String
    val studioQuotesEmptyTitle: String
    val studioQuotesEmptyBody: String
    val studioShareQuoteTitle: String
    val studioOpenBookCd: String
    val studioShareQuoteCd: String
    val studioDeleteQuoteCd: String
    val studioMinutesShort: String
    val studioHoursShort: String
    fun studioPageLabel(page: Int): String

    // Book Detail Modal & Edit Dialog
    val detailUnknownAuthor: String
    val detailFavoriteCd: String
    val detailUnfavoriteCd: String
    val detailEditCd: String
    val detailShareCd: String
    val detailAiOverviewTitle: String
    val detailAiOverviewRefreshCd: String
    val detailAiOverviewGenerating: String
    val detailAiOverviewPlaceholder: String
    val detailAiOverviewGenerate: String
    val detailReadingProgress: String
    val detailStatusCompleted: String
    val detailStatusInProgress: String
    val detailStatusNotStarted: String
    val detailPagesReadLabel: String
    val detailPagesLeftLabel: String
    val detailTotalPagesLabel: String
    val detailEstTimeLeft: String
    val detailReadNow: String
    val detailContinueReading: String
    val detailReadAgain: String
    val detailQuickJump: String
    val detailStartPage: String
    val detailMiddlePage: String
    val detailLastReadPage: String
    val detailShelfCategory: String
    val detailNoCategory: String
    val detailFileDetails: String
    val detailFormatLabel: String
    val detailSizeLabel: String
    val detailLocationLabel: String
    val detailResetProgress: String
    val detailRemoveFromLibrary: String
    val detailResetConfirmTitle: String
    val detailResetConfirmBody: String
    val detailDeleteConfirmTitle: String
    val detailDeleteConfirmBody: String
    val detailShareSubject: String
    val detailEditDialogTitle: String
    val detailEditTitleLabel: String
    val detailEditAuthorLabel: String
    val detailEditSpineColor: String
    val detailEditAccentColor: String
    val detailEditCustomSpine: String
    val detailEditCustomAccent: String
    val detailEditSave: String
    fun detailMinutesEstimate(minutes: Int): String
    fun detailHoursMinutesEstimate(hours: Int, minutes: Int): String
    fun detailPageOfTotal(current: Int, total: Int): String

    // Soundscape / Atmosphere Screen
    val soundscapeTitle: String
    val soundscapeSubtitle: String
    val soundscapeBackCd: String
    val soundscapeEyeBreakCd: String
    val soundscapePhoneMusicTitle: String
    val soundscapeNoAccessTitle: String
    val soundscapeNoAccessBody: String
    val soundscapeGrantAccess: String
    val soundscapeNothingPlaying: String
    val soundscapeNothingPlayingBody: String
    val soundscapeRefreshPlayer: String
    val soundscapePrevTrackCd: String
    val soundscapeNextTrackCd: String
    val soundscapePlayCd: String
    val soundscapePauseCd: String
    val soundscapeFaceClassic: String
    val soundscapeFaceVinyl: String
    val soundscapeFaceMp3: String
    val soundscapeStatusPlaying: String
    val soundscapeStatusPaused: String
    val soundscapeAmbientPauseCd: String
    val soundscapeAmbientPlayCd: String
    val soundscapeMasterMixer: String
    val soundscapeActiveSoundsNone: String
    val soundscapeStopAll: String
    val soundscapeMasterVolume: String
    val soundscapeSleepTimer: String
    val soundscapeSleepOff: String
    val soundscapePresetsTitle: String
    val soundscapeAllCategories: String
    val soundscapeSoundLibrary: String
    val soundscapeMiniActive: String
    val soundscapeMiniPaused: String
    val soundscapeMiniTapHint: String
    fun soundscapeActiveCount(count: Int): String
    fun soundscapeSleepRemaining(formatted: String): String
    fun soundscapeMinutesPreset(minutes: Int): String

    // Diagnostics Dialog
    val diagTitle: String
    val diagSubtitle: String
    val diagStatusLabel: String
    val diagModeLabel: String
    val diagProjectLabel: String
    val diagAppIdLabel: String
    val diagTokenStatusOk: String
    val diagTokenStatusError: String
    val diagTokenPreviewLabel: String
    val diagRefreshToken: String
    val diagRefreshing: String
    val diagCopyReport: String
    val diagCopiedNotice: String
    val diagClose: String
    val diagSetupHint: String

    // Reader Screen HUD & States
    val readerLoadingDocument: String
    val readerCouldNotOpen: String
    val readerCloseReader: String
    val readerBackCd: String
    val readerRotateLeftCd: String
    val readerRotateRightCd: String
    val readerRotateCd: String
    val readerSinglePageCd: String
    val readerDualPageCd: String
    val readerListenCd: String
    val readerStopListeningCd: String
    val readerMarkupCd: String
    val readerSnippetCd: String
    val snippetTitle: String
    val snippetCropTool: String
    val snippetPenTool: String
    val snippetHighlightTool: String
    val snippetEraserTool: String
    val snippetReset: String
    val snippetUndo: String
    val snippetClearInk: String
    val snippetSave: String
    val snippetSaving: String
    val snippetSavedMessage: String
    val snippetSaveFailedMessage: String
    val snippetHint: String
    val snippetBarLabel: String
    val snippetBarOff: String
    val snippetBarWhite: String
    val snippetBarBlack: String
    val snippetReadInMarginalia: String
    val snippetFreehandMode: String
    val snippetStraightLineMode: String
    val snippetPickCustomColor: String
    val readerToolsCd: String
    val readerBookmarkCd: String
    val readerRemoveBookmarkCd: String
    val readerSearchCd: String
    val readerDictionaryCd: String
    val readerNotesCd: String
    val readerSettingsCd: String
    val readerProgressLeftLabel: String
    val readerProgressDone: String
    val readerSpeakingLabel: String
    val readerResetZoom: String
    val readerStickyNoteAdded: String
    val readerBookmarkAdded: String
    val readerBookmarkRemoved: String
    val readerQuoteSaved: String
    val readerWordSaved: String
    val readerNoteSaved: String
    val readerNoteDeleted: String
    val readerCopiedText: String
    val readerTtsUnavailable: String
    val readerHighlightAdded: String
    val readerDrawingSaved: String
    val readerDualSpreadLabel: String
    val readerSinglePageLabel: String
    val readerTapToSelectHint: String
    val readerPageLabel: String
    fun readerPageOfTotal(current: Int, total: Int): String
    fun readerSpreadOfTotal(start: Int, end: Int, total: Int): String
    fun readerZoomPercent(percent: Int): String

    // Reader Options Sheet
    val optionsTitle: String
    val optionsPaperToneUi: String
    val optionsPaperToneUiHint: String
    val optionsPdfBackground: String
    val optionsPdfBackgroundHint: String
    val optionsBrightness: String
    val optionsBrightnessSystem: String
    val optionsBlueLightFilter: String
    val optionsTypography: String
    val optionsFontSize: String
    val optionsLineSpacing: String
    val optionsLetterSpacing: String
    val optionsParagraphSpacing: String
    val optionsMargins: String
    val optionsJustifyText: String
    val optionsPageTurn: String
    val optionsPageFlipStyle: String
    val optionsTapZones: String
    val optionsVolumeKeys: String
    val optionsHapticTurn: String
    val optionsDualPageMode: String
    val optionsReadingComfort: String
    val optionsBionicFocus: String
    val optionsBionicFocusSubtitle: String
    val optionsReadingRuler: String
    val optionsReadingRulerSubtitle: String
    val optionsRulerDark: String
    val optionsRulerLight: String
    val optionsEInkMode: String
    val optionsEInkModeSubtitle: String
    val optionsInvertPdf: String
    val optionsInvertPdfSubtitle: String
    val optionsKeepScreenOn: String
    val optionsShowPageChrome: String
    val optionsShowPageChromeSubtitle: String
    val optionsTtsSpeed: String
    val optionsResetDefaults: String

    // Reader Contents / Bookmarks / Notes / Search / Jump Sheets
    val sheetTabContents: String
    val sheetTabBookmarks: String
    val sheetTabNotes: String
    val sheetNoContents: String
    val sheetNoBookmarks: String
    val sheetNoNotes: String
    val sheetAddNotePlaceholder: String
    val sheetAddNoteButton: String
    val sheetDeleteNoteCd: String
    val sheetGoToPageTitle: String
    val sheetGoToPageHint: String
    val sheetJumpButton: String
    val sheetSearchBookTitle: String
    val sheetSearchBookPlaceholder: String
    val sheetSearchEmpty: String
    val sheetSearching: String
    fun sheetSearchMatchesCount(count: Int): String

    // Reader Tools Dock, Collect Quote & Eye Rest
    val toolsTitle: String
    val toolsSubtitle: String
    val toolsListenTts: String
    val toolsStopTts: String
    val toolsAddStickyNote: String
    val toolsMarkupDraw: String
    val toolsCollectQuote: String
    val toolsDictionaryWeb: String
    val toolsSearchBook: String
    val toolsJumpToPage: String
    val toolsEyeBreak: String
    val toolsAmbientSound: String
    val toolsHighlightSelection: String
    val toolsRotatePage: String
    val quoteDialogTitle: String
    val quoteDialogHint: String
    val quoteDialogSave: String
    val eyeRestTitle: String
    val eyeRestSubtitle: String
    val eyeRestInhale: String
    val eyeRestHold: String
    val eyeRestExhale: String
    val eyeRestDone: String
    fun eyeRestSecondsLeft(seconds: Int): String

    // Dictionary & In-App Browser
    val dictTitle: String
    val dictTabDictionary: String
    val dictTabWeb: String
    val dictTabVocab: String
    val dictSearchPlaceholder: String
    val dictLanguageLabel: String
    val dictAutoDetected: String
    val dictSaveToVocab: String
    val dictSavedToVocab: String
    val dictTranslationsTitle: String
    val dictDefinitionsTitle: String
    val dictExampleTitle: String
    val dictSynonymsTitle: String
    val dictAiContextTitle: String
    val dictAiContextButton: String
    val dictLookingUp: String
    val dictNoResultTitle: String
    val dictNoResultBody: String
    val dictVocabEmptyTitle: String
    val dictVocabEmptyBody: String
    val dictOpenInWeb: String
    val dictModeAuto: String
    val dictModeEnToAr: String
    val dictModeArToEn: String
    val dictModeArToAr: String
    val dictArabicEquivalentsTitle: String
    val dictPlaceholderEnToAr: String
    val dictPlaceholderArToEn: String
    val dictPlaceholderArToAr: String
    val dictBtnToArabic: String
    val dictBtnToEnglish: String
    val dictBtnArDefinition: String
    val dictBtnArToAr: String
    val browserUrlPlaceholder: String
    val browserBackCd: String
    val browserForwardCd: String
    val browserReloadCd: String
    val browserExternalCd: String
    val browserTranslateCd: String
    val browserCloseCd: String
    val browserLoading: String
    val browserSearchEngineTitle: String
    val browserOpenInBrowser: String

    // Annotations, Highlights, Color Picker, Sticky Notes
    val markupTitle: String
    val markupPen: String
    val markupHighlighter: String
    val markupEraser: String
    val markupColor: String
    val markupThickness: String
    val markupClearPage: String
    val markupDone: String
    val stickyNoteTitle: String
    val stickyNoteHint: String
    val stickyNoteColorLabel: String
    val stickyNoteDelete: String
    val highlightDialogTitle: String
    val highlightDialogColorLabel: String
    val highlightDialogNoteHint: String
    val highlightDialogApply: String
    val colorPickerTitle: String
    val colorPickerHexLabel: String
    val colorPickerHue: String
    val colorPickerSat: String
    val colorPickerBright: String
    val colorPickerOpacity: String
    val colorPickerPresets: String
    val colorPickerApply: String
    val colorPickerPickFromScreen: String
    val colorPickerScreenHint: String
    val colorPickerReleaseToSelect: String

    // Visual Lens Search
    val readerLensCd: String
    val lensTitle: String
    val lensSubtitleHint: String
    val lensScanArea: String
    val lensRescanArea: String
    val lensFullPage: String
    val lensResetFrame: String
    val lensScanning: String
    val lensAnalyzingHint: String
    val lensExtractedText: String
    val lensCopyText: String
    val lensCopiedToast: String
    val lensWebMatches: String
    val lensRelatedSearches: String
    val lensSearchWeb: String
    val lensSearchImages: String
    val lensSearchWiki: String
    val lensNoDirectMatches: String
    val lensRetry: String
    val lensExpandSheetCd: String
    val lensCollapseSheetCd: String
    val lensOpenInAppNote: String
    val lensOfflineError: String
    val lensSaveCrop: String
    val lensSavedToast: String
    val lensSaveImageAction: String
    val lensPickImageTitle: String
    val lensNoImagesFound: String

    // Enum & Catalog mappers
    fun sortOptionLabel(option: SortOption): String
    fun fontChoiceLabel(choice: ReaderFontChoice): String
    fun paperThemeLabel(theme: ReaderPaperTheme): String
    fun marginSizeLabel(size: ReaderMarginSize): String
    fun coverSizeLabel(size: ShelfCoverSize): String
    fun filterTabLabel(tab: LibraryFilterTab): String
    fun flipStyleLabel(style: PageFlipStyle): String
    fun blueLightLabel(preset: BlueLightFilterPreset): String
    fun tapZoneLabel(mode: TapZoneMode): String
    fun supportedLanguageLabel(lang: SupportedLanguage): String
    fun ambientCategoryLabel(category: AmbientCategory): String
    fun soundName(id: String, fallback: String): String
    fun soundSubtitle(id: String, fallback: String): String
    fun presetTitle(id: String, fallback: String): String
    fun presetSubtitle(id: String, fallback: String): String
    fun browserTabLabel(tabKey: String, fallback: String): String
}
