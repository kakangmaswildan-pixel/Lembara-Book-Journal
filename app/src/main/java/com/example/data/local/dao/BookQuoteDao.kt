package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.BookQuote
import kotlinx.coroutines.flow.Flow

@Dao
interface BookQuoteDao {
    @Query("SELECT * FROM book_quotes WHERE userId = :userId ORDER BY createdAt DESC")
    fun getQuotesForUser(userId: String): Flow<List<BookQuote>>

    @Query("SELECT * FROM book_quotes WHERE userId = :userId AND bookId = :bookId ORDER BY createdAt DESC")
    fun getQuotesForBook(userId: String, bookId: String): Flow<List<BookQuote>>

    @Query("SELECT COUNT(*) FROM book_quotes WHERE userId = :userId")
    fun getQuoteCount(userId: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuote(quote: BookQuote)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertQuotes(quotes: List<BookQuote>)

    @Query("DELETE FROM book_quotes WHERE id = :id")
    suspend fun deleteQuoteById(id: String)
}
