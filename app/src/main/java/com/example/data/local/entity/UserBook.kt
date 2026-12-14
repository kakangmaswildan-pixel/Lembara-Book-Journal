package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "user_books",
    foreignKeys = [
        ForeignKey(
            entity = Book::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["userId", "bookId"], unique = true),
        Index(value = ["userId"]),
        Index(value = ["bookId"]),
        Index(value = ["status"])
    ]
)
data class UserBook(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val bookId: String,
    val status: String = "Sedang Dibaca", // Sedang Dibaca, Selesai, Ingin Dibaca, Ditunda
    val currentPage: Int = 0,
    val startDate: Long? = null,
    val finishDate: Long? = null,
    val rating: Int = 0,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)
