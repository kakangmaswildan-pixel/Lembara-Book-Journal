package com.example.data.repository

import com.example.data.local.dao.BookDao
import com.example.data.local.entity.BookEntity
import com.example.data.local.entity.BookWithDetails
import com.example.domain.model.ReadingStatus
import kotlinx.coroutines.flow.Flow

class BookRepository(
    private val bookDao: BookDao
) {
    fun observeBooks(userId: String): Flow<List<BookEntity>> =
        bookDao.observeBooks(userId)

    fun searchAndFilterBooks(
        userId: String,
        query: String,
        status: ReadingStatus?
    ): Flow<List<BookEntity>> =
        bookDao.searchAndFilterBooks(userId, query.trim(), status)

    fun observeBookWithDetails(bookId: Long, userId: String): Flow<BookWithDetails?> =
        bookDao.observeBookWithDetails(bookId, userId)

    suspend fun getBookById(bookId: Long, userId: String): BookEntity? =
        bookDao.getBookById(bookId, userId)

    suspend fun addBook(book: BookEntity): Long {
        require(book.title.isNotBlank()) { "Judul buku tidak boleh kosong." }
        require(book.totalPages > 0) { "Jumlah halaman harus lebih dari 0." }
        require(book.currentPage in 0..book.totalPages) {
            "Halaman saat ini harus berada di antara 0 dan total halaman."
        }
        val now = System.currentTimeMillis()
        val resolvedStatus = resolveStatus(book.currentPage, book.totalPages, book.readingStatus)
        return bookDao.insertBook(
            book.copy(
                title = book.title.trim(),
                author = book.author.trim(),
                publisher = book.publisher.trim(),
                description = book.description.trim(),
                readingStatus = resolvedStatus,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun updateBook(book: BookEntity) {
        require(book.title.isNotBlank()) { "Judul buku tidak boleh kosong." }
        require(book.totalPages > 0) { "Jumlah halaman harus lebih dari 0." }
        require(book.currentPage in 0..book.totalPages) {
            "Halaman saat ini harus berada di antara 0 dan total halaman."
        }
        val resolvedStatus = resolveStatus(book.currentPage, book.totalPages, book.readingStatus)
        bookDao.updateBook(
            book.copy(
                title = book.title.trim(),
                author = book.author.trim(),
                publisher = book.publisher.trim(),
                description = book.description.trim(),
                readingStatus = resolvedStatus,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateProgress(
        bookId: Long,
        userId: String,
        currentPage: Int,
        statusOverride: ReadingStatus? = null
    ) {
        val book = bookDao.getBookById(bookId, userId)
            ?: throw IllegalArgumentException("Buku tidak ditemukan.")
        require(currentPage in 0..book.totalPages) {
            "Halaman saat ini tidak boleh melebihi total halaman (${book.totalPages})."
        }
        val newStatus = statusOverride ?: resolveStatus(currentPage, book.totalPages, book.readingStatus)
        bookDao.updateProgressAndStatus(
            bookId = bookId,
            userId = userId,
            currentPage = currentPage,
            status = newStatus,
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun deleteBook(bookId: Long, userId: String) {
        bookDao.deleteBookById(bookId, userId)
    }

    private fun resolveStatus(
        currentPage: Int,
        totalPages: Int,
        requestedStatus: ReadingStatus
    ): ReadingStatus {
        return when {
            currentPage >= totalPages -> ReadingStatus.COMPLETED
            currentPage > 0 && requestedStatus == ReadingStatus.WANT_TO_READ -> ReadingStatus.CURRENTLY_READING
            else -> requestedStatus
        }
    }
}
