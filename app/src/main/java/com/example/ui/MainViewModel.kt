package com.example.ui

import android.app.Application
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.MarginaliaApplication
import com.example.ai.AiBookAssistant
import com.example.ai.AiStreamState
import com.example.audio.AmbientMixerState
import com.example.audio.ConnectedMusicState
import com.example.data.local.UserPreferencesState
import com.example.data.model.AppLanguage
import com.example.data.model.BookEntity
import com.example.data.model.BookFormat
import com.example.data.model.BookScanSummary
import com.example.data.model.CategoryEntity
import com.example.data.model.LibraryAppearanceSettings
import com.example.data.model.LibraryFilterTab
import com.example.data.model.NoteEntity
import com.example.data.model.ReaderSettings
import com.example.data.model.SavedQuote
import com.example.data.model.SortOption
import com.example.data.model.VocabEntry
import com.example.ui.i18n.appStringsFor
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class PreloaderUiState(
    val isVisible: Boolean = true,
    val progress: Float = 0.15f,
    val message: String = "Welcome to Marginalia"
)

data class LibraryStats(
    val totalBooks: Int = 0,
    val finishedBooks: Int = 0,
    val totalPagesRead: Int = 0,
    val totalReadingMinutes: Long = 0L,
    val totalBookmarks: Int = 0,
    val totalNotes: Int = 0
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as MarginaliaApplication
    private val libraryRepo = app.libraryRepository
    private val prefsRepo = app.preferencesRepository
    private val audioEngine = app.ambientAudioEngine
    private val mediaMonitor = app.mediaSessionMonitor

    val preferences: StateFlow<UserPreferencesState> = prefsRepo.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserPreferencesState()
    )

    val categories: StateFlow<List<CategoryEntity>> = libraryRepo.allCategories.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val allBooks: StateFlow<List<BookEntity>> = libraryRepo.allBooks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val allNotes: StateFlow<List<NoteEntity>> = libraryRepo.allNotes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _libraryFilter = MutableStateFlow(LibraryFilterTab.ALL)
    val libraryFilter: StateFlow<LibraryFilterTab> = _libraryFilter.asStateFlow()

    private val _isMultiSelectMode = MutableStateFlow(false)
    val isMultiSelectMode: StateFlow<Boolean> = _isMultiSelectMode.asStateFlow()

    private val _selectedBookKeys = MutableStateFlow<Set<String>>(emptySet())
    val selectedBookKeys: StateFlow<Set<String>> = _selectedBookKeys.asStateFlow()

    fun toggleMultiSelectMode(enabled: Boolean) {
        _isMultiSelectMode.value = enabled
        if (!enabled) {
            _selectedBookKeys.value = emptySet()
        }
    }

    fun toggleBookSelection(uniqueKey: String) {
        val current = _selectedBookKeys.value
        _selectedBookKeys.value = if (current.contains(uniqueKey)) {
            current - uniqueKey
        } else {
            current + uniqueKey
        }
    }

    fun selectAllBooks(keys: List<String>) {
        _selectedBookKeys.value = keys.toSet()
    }

    fun clearBookSelection() {
        _selectedBookKeys.value = emptySet()
    }

    fun deleteSelectedBooks() {
        viewModelScope.launch {
            val keys = _selectedBookKeys.value
            val booksToDelete = allBooks.value.filter { it.uniqueKey in keys }
            for (b in booksToDelete) {
                libraryRepo.removeBookFromLibrary(b.id)
            }
            _selectedBookKeys.value = emptySet()
            _isMultiSelectMode.value = false
        }
    }

    fun moveSelectedBooksToCategory(categoryId: Long?) {
        viewModelScope.launch {
            val keys = _selectedBookKeys.value
            val booksToMove = allBooks.value.filter { it.uniqueKey in keys }
            for (b in booksToMove) {
                libraryRepo.assignBookCategory(b.id, categoryId)
            }
            _selectedBookKeys.value = emptySet()
            _isMultiSelectMode.value = false
        }
    }

    private val _shuffleSeed = MutableStateFlow<Long?>(null)
    val isShuffledOrder: StateFlow<Boolean> = _shuffleSeed.combine(_searchQuery) { seed, _ -> seed != null }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val visibleBooks: StateFlow<List<BookEntity>> = combine(
        libraryRepo.allBooks,
        preferences,
        _searchQuery,
        _libraryFilter,
        _shuffleSeed
    ) { books, prefs, query, filterTab, shuffleSeed ->
        val nonImageBooks = books.filter { it.format != BookFormat.IMAGE }
        val categoryFiltered = when {
            prefs.favoritesOnly -> nonImageBooks.filter { it.isFavorite }
            prefs.selectedCategoryId != null -> nonImageBooks.filter { it.categoryId == prefs.selectedCategoryId }
            else -> nonImageBooks
        }

        val tabFiltered = when (filterTab) {
            LibraryFilterTab.ALL -> categoryFiltered
            LibraryFilterTab.IN_PROGRESS -> categoryFiltered.filter { it.hasStarted && it.pagesLeft > 0 }
            LibraryFilterTab.UNREAD -> categoryFiltered.filter { !it.hasStarted }
            LibraryFilterTab.COMPLETED -> categoryFiltered.filter { it.hasStarted && it.pagesLeft == 0 }
            LibraryFilterTab.PDF -> categoryFiltered.filter { it.format == BookFormat.PDF }
            LibraryFilterTab.EPUB -> categoryFiltered.filter { it.format == BookFormat.EPUB }
            LibraryFilterTab.VISUAL -> categoryFiltered.filter { it.format == BookFormat.CBZ }
            LibraryFilterTab.TEXT -> categoryFiltered.filter {
                it.format in setOf(BookFormat.TXT, BookFormat.DOCX, BookFormat.RTF, BookFormat.MD, BookFormat.HTML, BookFormat.FB2, BookFormat.DOC)
            }
        }

        val q = query.trim()
        val searchFiltered = if (q.isBlank()) {
            tabFiltered
        } else {
            tabFiltered.filter { book ->
                book.title.contains(q, ignoreCase = true) ||
                    book.author.contains(q, ignoreCase = true) ||
                    book.format.label.contains(q, ignoreCase = true)
            }
        }

        if (shuffleSeed != null) {
            searchFiltered.shuffled(kotlin.random.Random(shuffleSeed))
        } else {
            val comparator: Comparator<BookEntity> = when (prefs.sortOption) {
                SortOption.NAME -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.title }
                SortOption.SIZE -> compareBy { it.fileSizeBytes }
                SortOption.PAGES -> compareBy { it.safeTotalPages }
                SortOption.PROGRESS -> compareBy<BookEntity> { it.progressFraction }.thenBy { it.lastReadTimestamp }
                SortOption.RECENT -> compareBy<BookEntity> { it.lastReadTimestamp }.thenBy { it.addedTimestamp }
                SortOption.RECENTLY_ADDED -> compareBy<BookEntity> { it.addedTimestamp }.thenBy { it.title }
            }
            val sorted = searchFiltered.sortedWith(comparator)
            if (prefs.sortAscending) sorted else sorted.reversed()
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val continueReadingBook: StateFlow<BookEntity?> = allBooks.combine(preferences) { books, _ ->
        books.filter { it.hasStarted && it.pagesLeft > 0 }
            .maxByOrNull { it.lastReadTimestamp }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val libraryStats: StateFlow<LibraryStats> = combine(allBooks, preferences, allNotes) { books, prefs, notes ->
        LibraryStats(
            totalBooks = books.size,
            finishedBooks = books.count { it.hasStarted && it.pagesLeft == 0 },
            totalPagesRead = books.sumOf { it.pagesRead },
            totalReadingMinutes = prefs.totalReadingSeconds / 60L,
            totalBookmarks = notes.count { it.isBookmark },
            totalNotes = notes.count { !it.isBookmark }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LibraryStats()
    )

    val ambientState: StateFlow<AmbientMixerState> = audioEngine.state
    val musicState: StateFlow<ConnectedMusicState> = mediaMonitor.musicState

    private val _preloader = MutableStateFlow(PreloaderUiState())
    val preloader: StateFlow<PreloaderUiState> = _preloader.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _scanNotice = MutableStateFlow<String?>(null)
    val scanNotice: StateFlow<String?> = _scanNotice.asStateFlow()

    private val _selectedBookId = MutableStateFlow<Long?>(null)
    val selectedBook: StateFlow<BookEntity?> = combine(allBooks, _selectedBookId) { books, id ->
        if (id == null) null else books.firstOrNull { it.id == id }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    private val _readingBookId = MutableStateFlow<Long?>(null)
    private val _pendingStartPageIndex = MutableStateFlow<Int?>(null)
    val pendingStartPageIndex: StateFlow<Int?> = _pendingStartPageIndex.asStateFlow()
    val readingBook: StateFlow<BookEntity?> = combine(allBooks, _readingBookId) { books, id ->
        if (id == null) null else books.firstOrNull { it.id == id }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    private val _summaryStates = MutableStateFlow<Map<Long, AiStreamState>>(emptyMap())
    val summaryStates: StateFlow<Map<Long, AiStreamState>> = _summaryStates.asStateFlow()

    private val summaryJobs = mutableMapOf<Long, Job>()

    init {
        mediaMonitor.startObserving()
        runStartupSequence()
    }

    private fun runStartupSequence() {
        viewModelScope.launch {
            _preloader.value = PreloaderUiState(true, 0.35f, "Welcome to Marginalia")
            runCatching { libraryRepo.removeImageBooksFromLibrary() }
            val initialPrefs = prefsRepo.preferencesFlow.first()
            audioEngine.restoreSavedVolumes(initialPrefs.soundVolumes)

            delay(350)
            _preloader.value = PreloaderUiState(true, 1.0f, "Welcome to Marginalia")
            delay(280)
            _preloader.value = PreloaderUiState(false, 1.0f, "Welcome to Marginalia")
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setLibraryFilter(tab: LibraryFilterTab) {
        _libraryFilter.value = tab
    }

    fun toggleShuffleBooks() {
        _shuffleSeed.value = if (_shuffleSeed.value == null) System.currentTimeMillis() else null
    }

    fun pickRandomBook(): BookEntity? {
        val pool = visibleBooks.value.ifEmpty { allBooks.value }
        if (pool.isEmpty()) return null
        val unreadOrPartial = pool.filter { it.pagesLeft > 0 }
        val chosen = (if (unreadOrPartial.isNotEmpty()) unreadOrPartial else pool).random()
        _selectedBookId.value = chosen.id
        return chosen
    }

    fun toggleDarkMode() {
        val next = !preferences.value.isDarkMode
        com.example.util.AppIconSwitcher.syncIcon(getApplication(), next)
        viewModelScope.launch {
            prefsRepo.setDarkMode(next)
        }
    }

    fun setAppLanguage(language: AppLanguage) {
        viewModelScope.launch {
            prefsRepo.setAppLanguage(language)
        }
    }

    fun updateLibraryAppearance(appearance: LibraryAppearanceSettings) {
        viewModelScope.launch {
            prefsRepo.updateLibraryAppearance(appearance)
        }
    }

    fun saveQuote(bookTitle: String, author: String, pageNumber: Int, text: String) {
        val clean = text.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            prefsRepo.addQuote(
                SavedQuote(
                    id = UUID.randomUUID().toString(),
                    bookTitle = bookTitle,
                    author = author,
                    pageNumber = pageNumber,
                    text = clean
                )
            )
        }
    }

    fun deleteQuote(quoteId: String) {
        viewModelScope.launch {
            prefsRepo.deleteQuote(quoteId)
        }
    }

    fun addVocabWord(word: String, bookTitle: String, note: String = "") {
        val clean = word.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            prefsRepo.addVocabWord(
                VocabEntry(
                    id = UUID.randomUUID().toString(),
                    word = clean,
                    bookTitle = bookTitle,
                    note = note.trim()
                )
            )
        }
    }

    fun deleteVocabWord(entryId: String) {
        viewModelScope.launch {
            prefsRepo.deleteVocabWord(entryId)
        }
    }

    fun triggerDeviceScan() {
        if (_isScanning.value) return
        viewModelScope.launch {
            _isScanning.value = true
            runCatching { libraryRepo.scanDeviceForBooks() }
                .onSuccess {
                    _scanNotice.value = formatScanSummary(it)
                    autoSummarizeUnsummarizedBooks()
                }
                .onFailure { _scanNotice.value = appStringsFor(preferences.value.appLanguage).noticeScanLimited }
            _isScanning.value = false
        }
    }

    fun importFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isScanning.value = true
            var added = 0
            var rejectedImages = 0
            val newlyImported = mutableListOf<BookEntity>()
            for (uri in uris) {
                when (val result = runCatching { libraryRepo.importBookUriWithResult(uri) }.getOrNull()) {
                    is com.example.data.scanner.DeviceBookScanner.ImportUriResult.Imported -> {
                        added++
                        newlyImported += result.book
                    }
                    com.example.data.scanner.DeviceBookScanner.ImportUriResult.RejectedImage -> {
                        rejectedImages++
                    }
                    else -> Unit
                }
            }
            val s = appStringsFor(preferences.value.appLanguage)
            _scanNotice.value = when {
                added > 0 && rejectedImages > 0 -> s.noticeAddedDocs(added, skippedImages = true)
                added > 0 -> s.noticeAddedDocs(added, skippedImages = false)
                rejectedImages > 0 -> s.noticeImagesRejected
                else -> s.noticeImportFailed
            }
            _isScanning.value = false
            newlyImported.filter { it.aiSummary.isNullOrBlank() }.forEach { book ->
                generateAiSummaryForBook(book, force = false)
            }
        }
    }

    fun registerFolderAndScan(treeUri: Uri) {
        viewModelScope.launch {
            _isScanning.value = true
            runCatching { libraryRepo.registerFolderTreeAndScan(treeUri) }
                .onSuccess {
                    _scanNotice.value = formatScanSummary(it)
                    autoSummarizeUnsummarizedBooks()
                }
            _isScanning.value = false
        }
    }

    private fun autoSummarizeUnsummarizedBooks() {
        if (!AiBookAssistant.isInternetAvailable(app)) return
        viewModelScope.launch {
            val missing = libraryRepo.allBooks.first()
                .filter { it.aiSummary.isNullOrBlank() }
                .take(4)
            for (book in missing) {
                if (summaryJobs[book.id]?.isActive == true) continue
                val res = AiBookAssistant.generateBookSummaryOnce(
                    context = app,
                    title = book.title,
                    author = book.author,
                    formatLabel = book.format.label,
                    language = preferences.value.appLanguage
                )
                res.onSuccess { summary ->
                    libraryRepo.updateBookAiSummary(book.id, summary)
                }
            }
        }
    }

    fun generateAiSummaryForBook(book: BookEntity, force: Boolean = false) {
        if (!force && !book.aiSummary.isNullOrBlank()) return
        if (!force && summaryJobs[book.id]?.isActive == true) return
        summaryJobs[book.id]?.cancel()
        val targetLanguage = preferences.value.appLanguage
        summaryJobs[book.id] = viewModelScope.launch {
            AiBookAssistant.streamBookSummary(
                context = app,
                title = book.title,
                author = book.author,
                formatLabel = book.format.label,
                language = targetLanguage
            ).collect { state ->
                _summaryStates.value = _summaryStates.value + (book.id to state)
                if (state is AiStreamState.Success) {
                    libraryRepo.updateBookAiSummary(book.id, state.text)
                }
            }
        }
    }

    fun clearScanNotice() {
        _scanNotice.value = null
    }

    fun selectBook(book: BookEntity) {
        _selectedBookId.value = book.id
        if (book.aiSummary.isNullOrBlank()) {
            generateAiSummaryForBook(book, force = false)
        }
    }

    fun dismissBookDetail() {
        _selectedBookId.value = null
    }

    fun openReader(book: BookEntity) {
        _pendingStartPageIndex.value = null
        _selectedBookId.value = null
        _readingBookId.value = book.id
    }

    fun openBookAtPage(book: BookEntity, pageIndex: Int) {
        viewModelScope.launch {
            val safeTarget = pageIndex.coerceAtLeast(0)
            _pendingStartPageIndex.value = safeTarget
            libraryRepo.updateReadingProgress(
                book.id,
                safeTarget.coerceIn(0, (book.safeTotalPages - 1).coerceAtLeast(safeTarget)),
                book.safeTotalPages.coerceAtLeast(safeTarget + 1)
            )
            _selectedBookId.value = null
            _readingBookId.value = book.id
        }
    }

    fun openBookFromQuote(quote: SavedQuote) {
        viewModelScope.launch {
            val books = allBooks.value.ifEmpty { libraryRepo.allBooks.first() }
            val matched = findBookForQuote(books, quote)
            if (matched == null) {
                Toast.makeText(
                    app,
                    appStringsFor(preferences.value.appLanguage).noticeBookNotFoundForQuote(quote.bookTitle),
                    Toast.LENGTH_SHORT
                ).show()
                return@launch
            }
            val targetPageIndex = (quote.pageNumber - 1).coerceAtLeast(0)
            openBookAtPage(matched, targetPageIndex)
        }
    }

    fun consumePendingStartPage() {
        _pendingStartPageIndex.value = null
    }

    fun closeReader() {
        _pendingStartPageIndex.value = null
        _readingBookId.value = null
    }

    fun updateReadingProgress(bookId: Long, currentPage: Int, totalPages: Int) {
        viewModelScope.launch {
            libraryRepo.updateReadingProgress(bookId, currentPage, totalPages)
        }
    }

    fun updateBookMetadata(
        bookId: Long,
        title: String,
        author: String,
        spineColorArgb: Long,
        spineAccentArgb: Long
    ) {
        viewModelScope.launch {
            libraryRepo.updateBookMetadata(bookId, title, author, spineColorArgb, spineAccentArgb)
        }
    }

    fun resetBookProgress(bookId: Long) {
        viewModelScope.launch {
            libraryRepo.resetBookProgress(bookId)
        }
    }

    fun recordReadingSeconds(deltaSeconds: Long) {
        viewModelScope.launch {
            prefsRepo.addReadingSeconds(deltaSeconds)
        }
    }

    fun observeNotesForBook(bookId: Long): Flow<List<NoteEntity>> {
        return libraryRepo.observeNotesForBook(bookId)
    }

    fun toggleBookmark(bookId: Long, pageIndex: Int, currentlyBookmarked: Boolean) {
        viewModelScope.launch {
            if (currentlyBookmarked) {
                libraryRepo.removeBookmark(bookId, pageIndex)
            } else {
                libraryRepo.addNoteOrBookmark(bookId, pageIndex, isBookmark = true)
            }
        }
    }

    fun addMarginNote(bookId: Long, pageIndex: Int, noteText: String) {
        if (noteText.isBlank()) return
        viewModelScope.launch {
            libraryRepo.addNoteOrBookmark(bookId, pageIndex, isBookmark = false, noteText = noteText)
        }
    }

    fun deleteNote(noteId: Long) {
        viewModelScope.launch {
            libraryRepo.deleteNoteById(noteId)
        }
    }

    fun setSortOption(option: SortOption) {
        _shuffleSeed.value = null
        viewModelScope.launch {
            val current = preferences.value
            val ascending = if (current.sortOption == option) !current.sortAscending else option == SortOption.NAME
            prefsRepo.setSort(option, ascending)
        }
    }

    fun selectCategory(categoryId: Long?, favoritesOnly: Boolean = false) {
        viewModelScope.launch {
            prefsRepo.setSelectedCategory(categoryId, favoritesOnly)
        }
    }

    fun createCategory(name: String, colorArgb: Long) {
        viewModelScope.launch {
            libraryRepo.createCategory(name, colorArgb)
        }
    }

    fun deleteCategory(categoryId: Long) {
        viewModelScope.launch {
            if (preferences.value.selectedCategoryId == categoryId) {
                prefsRepo.setSelectedCategory(null, false)
            }
            libraryRepo.deleteCategory(categoryId)
        }
    }

    fun assignBookCategory(bookId: Long, categoryId: Long?) {
        viewModelScope.launch {
            libraryRepo.assignBookCategory(bookId, categoryId)
        }
    }

    fun toggleFavorite(book: BookEntity) {
        viewModelScope.launch {
            libraryRepo.toggleFavorite(book.id, !book.isFavorite)
        }
    }

    fun removeBook(book: BookEntity) {
        viewModelScope.launch {
            libraryRepo.removeBookFromLibrary(book.id)
        }
    }

    fun updateReaderSettings(settings: ReaderSettings) {
        viewModelScope.launch {
            prefsRepo.updateReaderSettings(settings)
        }
    }

    fun setAmbientSoundVolume(soundId: String, volume: Float) {
        audioEngine.setSoundVolume(soundId, volume)
        viewModelScope.launch {
            prefsRepo.saveSoundVolumes(audioEngine.state.value.volumes)
        }
    }

    fun toggleAmbientSound(soundId: String) {
        audioEngine.toggleSound(soundId)
        viewModelScope.launch {
            prefsRepo.saveSoundVolumes(audioEngine.state.value.volumes)
        }
    }

    fun applySoundPreset(volumes: Map<String, Float>) {
        audioEngine.applyPreset(volumes)
        viewModelScope.launch {
            prefsRepo.saveSoundVolumes(audioEngine.state.value.volumes)
        }
    }

    fun startSleepTimer(minutes: Int) {
        audioEngine.startSleepTimer(minutes)
    }

    fun cancelSleepTimer() {
        audioEngine.cancelSleepTimer()
    }

    fun toggleMasterAmbientPause() {
        audioEngine.toggleMasterPause()
    }

    fun setMasterAmbientVolume(volume: Float) {
        audioEngine.setMasterVolume(volume)
    }

    fun stopAllAmbient() {
        audioEngine.stopAll()
        viewModelScope.launch {
            prefsRepo.saveSoundVolumes(emptyMap())
        }
    }

    fun refreshPhoneMusic() {
        mediaMonitor.startObserving()
    }

    fun openNotificationAccessSettings() {
        mediaMonitor.openNotificationAccessSettings()
    }

    fun togglePhoneMusicPlayPause() {
        mediaMonitor.togglePlayPause()
    }

    fun skipNextPhoneMusic() {
        mediaMonitor.skipNext()
    }

    fun skipPreviousPhoneMusic() {
        mediaMonitor.skipPrevious()
    }

    fun seekPhoneMusic(positionMs: Long) {
        mediaMonitor.seekTo(positionMs)
    }

    fun setMusicPlayerFace(face: com.example.data.model.MusicPlayerFace) {
        viewModelScope.launch {
            prefsRepo.setMusicPlayerFace(face)
        }
    }

    private fun formatScanSummary(summary: BookScanSummary): String {
        val s = appStringsFor(preferences.value.appLanguage)
        return when {
            summary.newlyAdded > 0 -> s.noticeScanAdded(summary.newlyAdded, summary.totalInLibrary)
            summary.totalInLibrary > 0 -> s.noticeScanUpToDate(summary.totalInLibrary)
            else -> s.noticeNoDocsFound
        }
    }

    override fun onCleared() {
        super.onCleared()
        mediaMonitor.stopObserving()
    }
}

internal fun findBookForQuote(
    books: List<BookEntity>,
    quote: SavedQuote
): BookEntity? {
    fun normalize(text: String): String = text.trim().replace(Regex("\\s+"), " ")
    val targetTitle = normalize(quote.bookTitle)
    if (targetTitle.isBlank()) return null
    val targetAuthor = normalize(quote.author)

    if (targetAuthor.isNotBlank()) {
        books.firstOrNull { book ->
            normalize(book.title).equals(targetTitle, ignoreCase = true) &&
                normalize(book.author).equals(targetAuthor, ignoreCase = true)
        }?.let { return it }
    }

    return books.firstOrNull { book ->
        normalize(book.title).equals(targetTitle, ignoreCase = true)
    }
}

