package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "books",
    indices = [
        Index(value = ["title"]),
        Index(value = ["author"])
    ]
)
data class Book(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val author: String,
    val totalPages: Int,
    val year: String = "",
    val publisher: String = "",
    val category: String = "Umum",
    val isbn: String = "",
    val coverTheme: String = "terracotta", // terracotta, navy, sage, ocean, amber, charcoal
    val createdAt: Long = System.currentTimeMillis()
)
