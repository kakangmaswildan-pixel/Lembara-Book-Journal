package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.local.entity.BookEntity
import com.example.data.local.entity.BookWithDetails
import com.example.domain.model.ReadingStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface BookDao {

    @Query("SELECT * FROM books WHERE user_id = :userId ORDER BY updated_at DESC")
    fun observeBooks(userId: String): Flow<List<BookEntity>>

    @Query(
        """
        SELECT * FROM books
        WHERE user_id = :userId
          AND (:status IS NULL OR reading_status = :status)
          AND (
            :query = ''
            OR title LIKE '%' || :query || '%'
            OR author LIKE '%' || :query || '%'
            OR publisher LIKE '%' || :query || '%'
          )
        ORDER BY updated_at DESC
        """
    )
    fun searchAndFilterBooks(
        userId: String,
        query: String,
        status: ReadingStatus?
    ): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE id = :bookId AND user_id = :userId LIMIT 1")
    fun observeBookById(bookId: Long, userId: String): Flow<BookEntity?>

    @Transaction
    @Query("SELECT * FROM books WHERE id = :bookId AND user_id = :userId LIMIT 1")
    fun observeBookWithDetails(bookId: Long, userId: String): Flow<BookWithDetails?>

    @Query("SELECT * FROM books WHERE id = :bookId AND user_id = :userId LIMIT 1")
    suspend fun getBookById(bookId: Long, userId: String): BookEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertBook(book: BookEntity): Long

    @Update
    suspend fun updateBook(book: BookEntity)

    @Query(
        """
        UPDATE books
        SET current_page = :currentPage,
            reading_status = :status,
            updated_at = :updatedAt
        WHERE id = :bookId AND user_id = :userId
        """
    )
    suspend fun updateProgressAndStatus(
        bookId: Long,
        userId: String,
        currentPage: Int,
        status: ReadingStatus,
        updatedAt: Long
    )

    @Delete
    suspend fun deleteBook(book: BookEntity)

    @Query("DELETE FROM books WHERE id = :bookId AND user_id = :userId")
    suspend fun deleteBookById(bookId: Long, userId: String)
}
