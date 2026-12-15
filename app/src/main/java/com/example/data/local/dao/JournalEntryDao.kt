package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.local.entity.JournalEntryEntity
import com.example.data.local.entity.JournalWithBook
import com.example.domain.model.JournalEntryType
import kotlinx.coroutines.flow.Flow

@Dao
interface JournalEntryDao {

    @Transaction
    @Query("SELECT * FROM journal_entries WHERE user_id = :userId ORDER BY journal_date DESC, updated_at DESC")
    fun observeJournalsWithBook(userId: String): Flow<List<JournalWithBook>>

    @Transaction
    @Query(
        """
        SELECT * FROM journal_entries
        WHERE user_id = :userId
          AND (:entryType IS NULL OR entry_type = :entryType)
          AND (:favoritesOnly = 0 OR is_favorite = 1)
          AND (:bookId IS NULL OR book_id = :bookId)
          AND (
            :query = ''
            OR title LIKE '%' || :query || '%'
            OR content LIKE '%' || :query || '%'
            OR quote_text LIKE '%' || :query || '%'
          )
        ORDER BY journal_date DESC, updated_at DESC
        """
    )
    fun searchAndFilterJournals(
        userId: String,
        query: String,
        entryType: JournalEntryType?,
        favoritesOnly: Boolean,
        bookId: Long?
    ): Flow<List<JournalWithBook>>

    @Transaction
    @Query(
        """
        SELECT * FROM journal_entries
        WHERE user_id = :userId
          AND journal_date >= :dayStartMillis
          AND journal_date < :dayEndMillis
        ORDER BY journal_date DESC
        """
    )
    fun observeJournalsByDateRange(
        userId: String,
        dayStartMillis: Long,
        dayEndMillis: Long
    ): Flow<List<JournalWithBook>>

    @Transaction
    @Query("SELECT * FROM journal_entries WHERE id = :journalId AND user_id = :userId LIMIT 1")
    fun observeJournalWithBookById(journalId: Long, userId: String): Flow<JournalWithBook?>

    @Query("SELECT * FROM journal_entries WHERE id = :journalId AND user_id = :userId LIMIT 1")
    suspend fun getJournalById(journalId: Long, userId: String): JournalEntryEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertJournal(entry: JournalEntryEntity): Long

    @Update
    suspend fun updateJournal(entry: JournalEntryEntity)

    @Query("UPDATE journal_entries SET is_favorite = :isFavorite, updated_at = :updatedAt WHERE id = :journalId AND user_id = :userId")
    suspend fun updateFavorite(journalId: Long, userId: String, isFavorite: Boolean, updatedAt: Long)

    @Delete
    suspend fun deleteJournal(entry: JournalEntryEntity)

    @Query("DELETE FROM journal_entries WHERE id = :journalId AND user_id = :userId")
    suspend fun deleteJournalById(journalId: Long, userId: String)
}
