package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "book_quotes",
    indices = [
        Index(value = ["userId"]),
        Index(value = ["bookId"]),
        Index(value = ["createdAt"])
    ]
)
data class BookQuote(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val bookId: String,
    val quote: String,
    val page: String = "",
    val reflection: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
