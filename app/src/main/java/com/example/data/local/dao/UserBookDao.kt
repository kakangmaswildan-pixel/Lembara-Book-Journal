package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.local.entity.UserBook
import com.example.data.local.entity.UserBookWithBook
import kotlinx.coroutines.flow.Flow

@Dao
interface UserBookDao {
    @Transaction
    @Query("SELECT * FROM user_books WHERE userId = :userId ORDER BY updatedAt DESC")
    fun getAllUserBooks(userId: String): Flow<List<UserBookWithBook>>

    @Query("SELECT * FROM user_books WHERE userId = :userId ORDER BY updatedAt DESC")
    suspend fun getAllUserBooksRawOnce(userId: String): List<UserBook>

    @Query("SELECT * FROM user_books WHERE bookId = :bookId")
    suspend fun getUserBooksByBookIdOnce(bookId: String): List<UserBook>

    @Transaction
    @Query("SELECT * FROM user_books WHERE userId = :userId AND status = :status ORDER BY updatedAt DESC")
    fun getUserBooksByStatus(userId: String, status: String): Flow<List<UserBookWithBook>>

    @Transaction
    @Query("SELECT * FROM user_books WHERE userId = :userId AND bookId = :bookId LIMIT 1")
    fun getUserBookWithBook(userId: String, bookId: String): Flow<UserBookWithBook?>

    @Transaction
    @Query("SELECT * FROM user_books WHERE userId = :userId AND bookId = :bookId LIMIT 1")
    suspend fun getUserBookWithBookOnce(userId: String, bookId: String): UserBookWithBook?

    @Query("SELECT * FROM user_books WHERE userId = :userId AND bookId = :bookId LIMIT 1")
    suspend fun getUserBookOnce(userId: String, bookId: String): UserBook?

    @Query("SELECT COUNT(*) FROM user_books WHERE userId = :userId AND status = 'Selesai'")
    fun getCompletedBooksCount(userId: String): Flow<Int>

    @Query("SELECT SUM(currentPage) FROM user_books WHERE userId = :userId")
    fun getTotalPagesRead(userId: String): Flow<Int?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserBook(userBook: UserBook)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUserBooks(userBooks: List<UserBook>)

    @Update
    suspend fun updateUserBook(userBook: UserBook)

    @Query("""
        UPDATE user_books 
        SET currentPage = :currentPage, 
            status = :status, 
            updatedAt = :updatedAt 
        WHERE userId = :userId AND bookId = :bookId
    """)
    suspend fun updateProgress(
        userId: String,
        bookId: String,
        currentPage: Int,
        status: String,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM user_books WHERE userId = :userId AND bookId = :bookId")
    suspend fun deleteUserBook(userId: String, bookId: String)

    @Query("DELETE FROM user_books WHERE id = :id")
    suspend fun deleteUserBookById(id: String)
}
