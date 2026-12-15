package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.dao.BookDao
import com.example.data.local.dao.ReadingSessionDao
import com.example.data.local.database.LembaraDatabase
import com.example.data.local.entity.ReadingSessionEntity
import com.example.data.local.entity.ReadingSessionWithBook
import com.example.domain.model.ReadingStatus
import kotlinx.coroutines.flow.Flow

class ReadingSessionRepository(
    private val database: LembaraDatabase,
    private val readingSessionDao: ReadingSessionDao,
    private val bookDao: BookDao
) {
    fun observeSessionsWithBook(userId: String): Flow<List<ReadingSessionWithBook>> =
        readingSessionDao.observeSessionsWithBook(userId)

    fun observeSessionsForBook(userId: String, bookId: Long): Flow<List<ReadingSessionEntity>> =
        readingSessionDao.observeSessionsForBook(userId, bookId)

    fun observeSessionsByDateRange(
        userId: String,
        dayStartMillis: Long,
        dayEndMillis: Long
    ): Flow<List<ReadingSessionWithBook>> =
        readingSessionDao.observeSessionsByDateRange(userId, dayStartMillis, dayEndMillis)

    suspend fun recordSessionAndProgress(
        userId: String,
        bookId: Long,
        newCurrentPage: Int,
        startTime: Long,
        endTime: Long,
        sessionDate: Long = endTime
    ): Long {
        require(endTime >= startTime) { "Waktu selesai harus setelah waktu mulai." }
        return database.withTransaction {
            val book = bookDao.getBookById(bookId, userId)
                ?: throw IllegalArgumentException("Buku tidak ditemukan.")
            require(newCurrentPage in 0..book.totalPages) {
                "Halaman saat ini harus antara 0 dan ${book.totalPages}."
            }
            val pagesRead = (newCurrentPage - book.currentPage).coerceAtLeast(0)
            val newStatus = when {
                newCurrentPage >= book.totalPages -> ReadingStatus.COMPLETED
                newCurrentPage > 0 && book.readingStatus == ReadingStatus.WANT_TO_READ -> ReadingStatus.CURRENTLY_READING
                else -> book.readingStatus
            }
            bookDao.updateProgressAndStatus(
                bookId = bookId,
                userId = userId,
                currentPage = newCurrentPage,
                status = newStatus,
                updatedAt = System.currentTimeMillis()
            )
            readingSessionDao.insertSession(
                ReadingSessionEntity(
                    userId = userId,
                    bookId = bookId,
                    startTime = startTime,
                    endTime = endTime,
                    pagesRead = pagesRead,
                    sessionDate = sessionDate
                )
            )
        }
    }
}
