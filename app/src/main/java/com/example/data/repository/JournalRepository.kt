package com.example.data.repository

import com.example.data.local.dao.JournalEntryDao
import com.example.data.local.entity.JournalEntryEntity
import com.example.data.local.entity.JournalWithBook
import com.example.domain.model.JournalEntryType
import kotlinx.coroutines.flow.Flow

class JournalRepository(
    private val journalEntryDao: JournalEntryDao
) {
    fun observeJournalsWithBook(userId: String): Flow<List<JournalWithBook>> =
        journalEntryDao.observeJournalsWithBook(userId)

    fun searchAndFilterJournals(
        userId: String,
        query: String,
        entryType: JournalEntryType?,
        favoritesOnly: Boolean,
        bookId: Long? = null
    ): Flow<List<JournalWithBook>> =
        journalEntryDao.searchAndFilterJournals(
            userId = userId,
            query = query.trim(),
            entryType = entryType,
            favoritesOnly = favoritesOnly,
            bookId = bookId
        )

    fun observeJournalsByDateRange(
        userId: String,
        dayStartMillis: Long,
        dayEndMillis: Long
    ): Flow<List<JournalWithBook>> =
        journalEntryDao.observeJournalsByDateRange(userId, dayStartMillis, dayEndMillis)

    fun observeJournalWithBookById(journalId: Long, userId: String): Flow<JournalWithBook?> =
        journalEntryDao.observeJournalWithBookById(journalId, userId)

    suspend fun saveJournal(entry: JournalEntryEntity): Long {
        require(entry.content.isNotBlank() || !entry.quoteText.isNullOrBlank()) {
            "Isi jurnal atau teks kutipan tidak boleh kosong."
        }
        val now = System.currentTimeMillis()
        val sanitized = entry.copy(
            title = entry.title.trim().ifBlank { defaultTitleFor(entry.entryType) },
            content = entry.content.trim(),
            chapter = entry.chapter.trim(),
            quoteText = entry.quoteText?.trim()?.ifBlank { null },
            updatedAt = now
        )
        return if (sanitized.id == 0L) {
            journalEntryDao.insertJournal(sanitized.copy(createdAt = now))
        } else {
            journalEntryDao.updateJournal(sanitized)
            sanitized.id
        }
    }

    suspend fun toggleFavorite(journalId: Long, userId: String, isFavorite: Boolean) {
        journalEntryDao.updateFavorite(
            journalId = journalId,
            userId = userId,
            isFavorite = isFavorite,
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun deleteJournal(journalId: Long, userId: String) {
        journalEntryDao.deleteJournalById(journalId, userId)
    }

    private fun defaultTitleFor(entryType: JournalEntryType): String = when (entryType) {
        JournalEntryType.REFLECTION -> "Refleksi Bacaan"
        JournalEntryType.BOOK_NOTES -> "Catatan Buku"
        JournalEntryType.FAVORITE_QUOTE -> "Kutipan Favorit"
        JournalEntryType.READING_SUMMARY -> "Ringkasan Bacaan"
    }
}
