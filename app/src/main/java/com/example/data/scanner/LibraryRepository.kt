package com.example.data.scanner

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.local.BookDao
import com.example.data.local.CategoryDao
import com.example.data.local.NoteDao
import com.example.data.model.BookEntity
import com.example.data.model.BookFormat
import com.example.data.model.BookScanSummary
import com.example.data.model.CategoryEntity
import com.example.data.model.NoteEntity
import kotlinx.coroutines.flow.Flow

class LibraryRepository(
    private val context: Context,
    private val bookDao: BookDao,
    private val categoryDao: CategoryDao,
    private val noteDao: NoteDao
) {
    private val scanner = DeviceBookScanner(context, bookDao)

    val allBooks: Flow<List<BookEntity>> = bookDao.observeAllBooks()
    val allCategories: Flow<List<CategoryEntity>> = categoryDao.observeCategories()
    val allNotes: Flow<List<NoteEntity>> = noteDao.observeAllNotes()

    fun observeNotesForBook(bookId: Long): Flow<List<NoteEntity>> = noteDao.observeNotesForBook(bookId)

    suspend fun scanDeviceForBooks(): BookScanSummary {
        return scanner.scanAllSources()
    }

    suspend fun importBookUri(uri: Uri): BookEntity? {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        return scanner.importSingleUri(uri)
    }

    suspend fun importBookUriWithResult(uri: Uri): DeviceBookScanner.ImportUriResult {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        return scanner.importUriWithResult(uri)
    }

    suspend fun registerFolderTreeAndScan(treeUri: Uri): BookScanSummary {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        return scanner.scanAllSources()
    }

    suspend fun updateReadingProgress(bookId: Long, currentPage: Int, totalPages: Int) {
        bookDao.updateReadingProgress(
            bookId = bookId,
            currentPage = currentPage.coerceAtLeast(0),
            totalPages = totalPages.coerceAtLeast(1),
            timestamp = System.currentTimeMillis()
        )
    }

    suspend fun createCategory(name: String, colorArgb: Long): Long {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return -1L
        return categoryDao.insertCategory(
            CategoryEntity(name = trimmed, colorArgb = colorArgb)
        )
    }

    suspend fun deleteCategory(categoryId: Long) {
        bookDao.clearCategoryAssignments(categoryId)
        categoryDao.deleteCategoryById(categoryId)
    }

    suspend fun assignBookCategory(bookId: Long, categoryId: Long?) {
        bookDao.assignCategory(bookId, categoryId)
    }

    suspend fun toggleFavorite(bookId: Long, isFavorite: Boolean) {
        bookDao.setFavorite(bookId, isFavorite)
    }

    suspend fun updateBookMetadata(
        bookId: Long,
        title: String,
        author: String,
        spineColorArgb: Long,
        spineAccentArgb: Long
    ) {
        val cleanTitle = title.trim().ifBlank { "Untitled Volume" }
        val cleanAuthor = author.trim().ifBlank { "Unknown Author" }
        bookDao.updateMetadata(bookId, cleanTitle, cleanAuthor, spineColorArgb, spineAccentArgb)
    }

    suspend fun resetBookProgress(bookId: Long) {
        bookDao.resetProgress(bookId)
    }

    suspend fun updateBookAiSummary(bookId: Long, aiSummary: String?) {
        bookDao.updateAiSummary(bookId, aiSummary)
    }

    suspend fun removeBookFromLibrary(bookId: Long) {
        noteDao.deleteAllForBook(bookId)
        bookDao.deleteBookById(bookId)
    }

    suspend fun removeImageBooksFromLibrary() {
        bookDao.deleteBooksByFormat(BookFormat.IMAGE)
    }

    suspend fun addNoteOrBookmark(bookId: Long, pageIndex: Int, isBookmark: Boolean, noteText: String = "") {
        noteDao.insertNote(
            NoteEntity(
                bookId = bookId,
                pageIndex = pageIndex,
                isBookmark = isBookmark,
                noteText = noteText.trim()
            )
        )
    }

    suspend fun removeBookmark(bookId: Long, pageIndex: Int) {
        noteDao.removeBookmarkForPage(bookId, pageIndex)
    }

    suspend fun deleteNoteById(noteId: Long) {
        noteDao.deleteNoteById(noteId)
    }
}
