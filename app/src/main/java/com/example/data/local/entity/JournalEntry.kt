package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "journal_entries",
    indices = [
        Index(value = ["userId"]),
        Index(value = ["bookId"]),
        Index(value = ["entryType"]),
        Index(value = ["createdAt"])
    ]
)
data class JournalEntry(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val bookId: String,
    val title: String,
    val entryType: String = "Refleksi", // Refleksi, Catatan Bab, Kutipan, Ulasan
    val chapter: String = "",
    val page: String = "",
    val content: String,
    val quoteText: String = "",
    val isDraft: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
