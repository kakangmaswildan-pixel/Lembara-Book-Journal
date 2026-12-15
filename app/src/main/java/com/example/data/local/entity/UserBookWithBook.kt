package com.example.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation
import com.example.ui.model.BookReadStatus

data class UserBookWithBook(
    @Embedded
    val userBook: UserBook,

    @Relation(
        parentColumn = "bookId",
        entityColumn = "id"
    )
    val book: Book
) {
    val progressPercent: Int
        get() {
            if (book.totalPages <= 0) return 0
            return ((userBook.currentPage.toDouble() / book.totalPages.toDouble()) * 100).toInt().coerceIn(0, 100)
        }

    val progressFraction: Float
        get() {
            if (book.totalPages <= 0) return 0f
            return (userBook.currentPage.toFloat() / book.totalPages.toFloat()).coerceIn(0f, 1f)
        }

    val readStatus: BookReadStatus
        get() = BookReadStatus.fromDbValue(userBook.status)
}
