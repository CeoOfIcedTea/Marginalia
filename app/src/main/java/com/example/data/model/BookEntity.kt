package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "books",
    indices = [Index(value = ["uniqueKey"], unique = true)]
)
data class BookEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val uniqueKey: String,
    val uriString: String,
    val filePath: String? = null,
    val fileName: String,
    val title: String,
    val author: String = "Unknown Author",
    val format: BookFormat,
    val fileSizeBytes: Long = 0L,
    val totalPages: Int = 1,
    val currentPage: Int = 0,
    val coverImagePath: String? = null,
    val spineColorArgb: Long = 0xFF5D4037L,
    val spineAccentArgb: Long = 0xFFF5EBD8L,
    val categoryId: Long? = null,
    val isFavorite: Boolean = false,
    val addedTimestamp: Long = System.currentTimeMillis(),
    val lastReadTimestamp: Long = 0L,
    val isAvailable: Boolean = true,
    val aiSummary: String? = null
) {
    val hasStarted: Boolean
        get() = lastReadTimestamp > 0L || currentPage > 0

    val safeTotalPages: Int
        get() = totalPages.coerceAtLeast(1)

    val pagesRead: Int
        get() = if (!hasStarted) 0 else (currentPage + 1).coerceIn(1, safeTotalPages)

    val pagesLeft: Int
        get() = (safeTotalPages - pagesRead).coerceAtLeast(0)

    val progressFraction: Float
        get() = (pagesRead.toFloat() / safeTotalPages.toFloat()).coerceIn(0f, 1f)

    val progressPercent: Int
        get() = (progressFraction * 100f).toInt().coerceIn(0, 100)

    fun formattedFileSize(): String {
        return when {
            fileSizeBytes < 1024L -> "$fileSizeBytes B"
            fileSizeBytes < 1024L * 1024L -> "${fileSizeBytes / 1024L} KB"
            else -> String.format("%.1f MB", fileSizeBytes / (1024.0 * 1024.0))
        }
    }
}
