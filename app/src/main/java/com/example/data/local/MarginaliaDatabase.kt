package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.BookEntity
import com.example.data.model.BookFormat
import com.example.data.model.CategoryEntity
import com.example.data.model.NoteEntity
import kotlinx.coroutines.flow.Flow

class MarginaliaConverters {
    @TypeConverter
    fun fromBookFormat(format: BookFormat): String = format.name

    @TypeConverter
    fun toBookFormat(value: String): BookFormat {
        return runCatching { BookFormat.valueOf(value) }.getOrDefault(BookFormat.DOC)
    }
}

@Dao
interface BookDao {
    @Query("SELECT * FROM books ORDER BY addedTimestamp DESC")
    fun observeAllBooks(): Flow<List<BookEntity>>

    @Query("SELECT * FROM books")
    suspend fun getAllBooksOnce(): List<BookEntity>

    @Query("SELECT * FROM books WHERE id = :bookId LIMIT 1")
    suspend fun getBookById(bookId: Long): BookEntity?

    @Query("SELECT * FROM books WHERE id = :bookId LIMIT 1")
    fun observeBookById(bookId: Long): Flow<BookEntity?>

    @Query("SELECT * FROM books WHERE uniqueKey = :uniqueKey LIMIT 1")
    suspend fun getBookByUniqueKey(uniqueKey: String): BookEntity?

    @Query("SELECT * FROM books WHERE fileName = :fileName AND fileSizeBytes = :sizeBytes AND format = :format LIMIT 1")
    suspend fun findMatchingBook(fileName: String, sizeBytes: Long, format: BookFormat): BookEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBook(book: BookEntity): Long

    @Update
    suspend fun updateBook(book: BookEntity)

    @Query("UPDATE books SET currentPage = :currentPage, totalPages = :totalPages, lastReadTimestamp = :timestamp WHERE id = :bookId")
    suspend fun updateReadingProgress(bookId: Long, currentPage: Int, totalPages: Int, timestamp: Long)

    @Query("UPDATE books SET categoryId = :categoryId WHERE id = :bookId")
    suspend fun assignCategory(bookId: Long, categoryId: Long?)

    @Query("UPDATE books SET isFavorite = :favorite WHERE id = :bookId")
    suspend fun setFavorite(bookId: Long, favorite: Boolean)

    @Query("UPDATE books SET categoryId = NULL WHERE categoryId = :categoryId")
    suspend fun clearCategoryAssignments(categoryId: Long)

    @Query("UPDATE books SET title = :title, author = :author, spineColorArgb = :spineColorArgb, spineAccentArgb = :spineAccentArgb WHERE id = :bookId")
    suspend fun updateMetadata(bookId: Long, title: String, author: String, spineColorArgb: Long, spineAccentArgb: Long)

    @Query("UPDATE books SET currentPage = 0, lastReadTimestamp = 0 WHERE id = :bookId")
    suspend fun resetProgress(bookId: Long)

    @Query("UPDATE books SET aiSummary = :aiSummary WHERE id = :bookId")
    suspend fun updateAiSummary(bookId: Long, aiSummary: String?)

    @Query("DELETE FROM books WHERE id = :bookId")
    suspend fun deleteBookById(bookId: Long)

    @Query("DELETE FROM books WHERE format = :format")
    suspend fun deleteBooksByFormat(format: BookFormat)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY createdAt ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategory(category: CategoryEntity): Long

    @Query("DELETE FROM categories WHERE id = :categoryId")
    suspend fun deleteCategoryById(categoryId: Long)
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes WHERE bookId = :bookId ORDER BY pageIndex ASC, createdAt DESC")
    fun observeNotesForBook(bookId: Long): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes ORDER BY createdAt DESC")
    fun observeAllNotes(): Flow<List<NoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: NoteEntity): Long

    @Query("DELETE FROM notes WHERE id = :noteId")
    suspend fun deleteNoteById(noteId: Long)

    @Query("DELETE FROM notes WHERE bookId = :bookId AND pageIndex = :pageIndex AND isBookmark = 1")
    suspend fun removeBookmarkForPage(bookId: Long, pageIndex: Int)

    @Query("DELETE FROM notes WHERE bookId = :bookId")
    suspend fun deleteAllForBook(bookId: Long)
}

@Database(
    entities = [BookEntity::class, CategoryEntity::class, NoteEntity::class],
    version = 3,
    exportSchema = false
)
@TypeConverters(MarginaliaConverters::class)
abstract class MarginaliaDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao
    abstract fun categoryDao(): CategoryDao
    abstract fun noteDao(): NoteDao

    companion object {
        @Volatile
        private var INSTANCE: MarginaliaDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `notes` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `bookId` INTEGER NOT NULL,
                        `pageIndex` INTEGER NOT NULL,
                        `isBookmark` INTEGER NOT NULL,
                        `noteText` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_bookId` ON `notes` (`bookId`)")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `books` ADD COLUMN `aiSummary` TEXT")
            }
        }

        fun getInstance(context: Context): MarginaliaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MarginaliaDatabase::class.java,
                    "marginalia_library.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
