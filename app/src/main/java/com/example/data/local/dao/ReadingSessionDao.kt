package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.data.local.entity.ReadingSessionEntity
import com.example.data.local.entity.ReadingSessionWithBook
import kotlinx.coroutines.flow.Flow

@Dao
interface ReadingSessionDao {

    @Transaction
    @Query("SELECT * FROM reading_sessions WHERE user_id = :userId ORDER BY session_date DESC, end_time DESC")
    fun observeSessionsWithBook(userId: String): Flow<List<ReadingSessionWithBook>>

    @Query("SELECT * FROM reading_sessions WHERE user_id = :userId AND book_id = :bookId ORDER BY session_date DESC, end_time DESC")
    fun observeSessionsForBook(userId: String, bookId: Long): Flow<List<ReadingSessionEntity>>

    @Transaction
    @Query(
        """
        SELECT * FROM reading_sessions
        WHERE user_id = :userId
          AND session_date >= :dayStartMillis
          AND session_date < :dayEndMillis
        ORDER BY start_time DESC
        """
    )
    fun observeSessionsByDateRange(
        userId: String,
        dayStartMillis: Long,
        dayEndMillis: Long
    ): Flow<List<ReadingSessionWithBook>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSession(session: ReadingSessionEntity): Long

    @Query("DELETE FROM reading_sessions WHERE id = :sessionId AND user_id = :userId")
    suspend fun deleteSessionById(sessionId: Long, userId: String)
}
