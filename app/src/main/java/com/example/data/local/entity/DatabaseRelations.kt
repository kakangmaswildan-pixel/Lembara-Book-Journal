package com.example.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation

data class BookWithDetails(
    @Embedded val book: BookEntity,
    @Relation(
        parentColumn = "category_id",
        entityColumn = "id"
    )
    val category: CategoryEntity?,
    @Relation(
        parentColumn = "id",
        entityColumn = "book_id"
    )
    val journalEntries: List<JournalEntryEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "book_id"
    )
    val readingSessions: List<ReadingSessionEntity>
)

data class JournalWithBook(
    @Embedded val journal: JournalEntryEntity,
    @Relation(
        parentColumn = "book_id",
        entityColumn = "id"
    )
    val book: BookEntity?
)

data class ReadingSessionWithBook(
    @Embedded val session: ReadingSessionEntity,
    @Relation(
        parentColumn = "book_id",
        entityColumn = "id"
    )
    val book: BookEntity
)
