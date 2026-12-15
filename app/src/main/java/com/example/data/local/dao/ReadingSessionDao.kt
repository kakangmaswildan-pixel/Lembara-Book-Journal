package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.ReadingSession
import kotlinx.coroutines.flow.Flow

@Dao
interface ReadingSessionDao {
    @Query("SELECT * FROM reading_sessions WHERE userId = :userId ORDER BY sessionDate DESC")
    fun getSessionsForUser(userId: String): Flow<List<ReadingSession>>

    @Query("SELECT * FROM reading_sessions WHERE userId = :userId AND bookId = :bookId ORDER BY sessionDate DESC")
    fun getSessionsForBook(userId: String, bookId: String): Flow<List<ReadingSession>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: ReadingSession)

    @Query("UPDATE reading_sessions SET bookId = :newBookId WHERE bookId = :oldBookId")
    suspend fun repointBookId(oldBookId: String, newBookId: String)

    @Query("DELETE FROM reading_sessions WHERE id = :id")
    suspend fun deleteSession(id: String)
}
