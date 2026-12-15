package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.JournalEntry
import kotlinx.coroutines.flow.Flow

@Dao
interface JournalEntryDao {
    @Query("SELECT * FROM journal_entries WHERE userId = :userId AND isDraft = 0 ORDER BY createdAt DESC")
    fun getPublishedJournals(userId: String): Flow<List<JournalEntry>>

    @Query("SELECT * FROM journal_entries WHERE userId = :userId AND bookId = :bookId AND isDraft = 0 ORDER BY createdAt DESC")
    fun getJournalsForBook(userId: String, bookId: String): Flow<List<JournalEntry>>

    @Query("SELECT * FROM journal_entries WHERE userId = :userId AND entryType = 'Kutipan' AND isDraft = 0 ORDER BY createdAt DESC")
    fun getQuotesForUser(userId: String): Flow<List<JournalEntry>>

    @Query("SELECT * FROM journal_entries WHERE userId = :userId AND bookId = :bookId AND entryType = 'Kutipan' AND isDraft = 0 ORDER BY createdAt DESC")
    fun getQuotesForBook(userId: String, bookId: String): Flow<List<JournalEntry>>

    @Query("SELECT COUNT(*) FROM journal_entries WHERE userId = :userId AND entryType = 'Kutipan' AND isDraft = 0")
    fun getQuoteCount(userId: String): Flow<Int>

    @Query("SELECT * FROM journal_entries WHERE userId = :userId ORDER BY updatedAt DESC")
    suspend fun getAllJournalsForUserOnce(userId: String): List<JournalEntry>

    @Query("SELECT * FROM journal_entries WHERE userId = :userId AND isDraft = 1 ORDER BY updatedAt DESC LIMIT 1")
    fun getLatestDraft(userId: String): Flow<JournalEntry?>

    @Query("SELECT * FROM journal_entries WHERE userId = :userId AND isDraft = 1 ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getLatestDraftOnce(userId: String): JournalEntry?

    @Query("SELECT * FROM journal_entries WHERE id = :id LIMIT 1")
    fun getJournalById(id: String): Flow<JournalEntry?>

    @Query("SELECT * FROM journal_entries WHERE id = :id LIMIT 1")
    suspend fun getJournalByIdOnce(id: String): JournalEntry?

    @Query("SELECT COUNT(*) FROM journal_entries WHERE userId = :userId AND isDraft = 0")
    fun getJournalCount(userId: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJournal(journal: JournalEntry)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertJournals(journals: List<JournalEntry>)

    @Update
    suspend fun updateJournal(journal: JournalEntry)

    @Query("UPDATE journal_entries SET bookId = :newBookId WHERE bookId = :oldBookId")
    suspend fun repointBookId(oldBookId: String, newBookId: String)

    @Query("DELETE FROM journal_entries WHERE id = :id")
    suspend fun deleteJournalById(id: String)

    @Query("DELETE FROM journal_entries WHERE id IN (:ids)")
    suspend fun deleteJournalsByIds(ids: List<String>)

    @Query("DELETE FROM journal_entries WHERE userId = :userId AND isDraft = 1")
    suspend fun discardDrafts(userId: String)
}
