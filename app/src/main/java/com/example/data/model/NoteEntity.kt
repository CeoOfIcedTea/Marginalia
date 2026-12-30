package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "notes",
    indices = [Index(value = ["bookId"])]
)
data class NoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val bookId: Long,
    val pageIndex: Int,
    val isBookmark: Boolean = false,
    val noteText: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
