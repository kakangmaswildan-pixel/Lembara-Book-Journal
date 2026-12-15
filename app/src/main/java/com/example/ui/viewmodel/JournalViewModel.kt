package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.Book
import com.example.data.local.entity.JournalEntry
import com.example.data.local.entity.UserBookWithBook
import com.example.data.repository.LembaraRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

private data class JournalFilterState(
    val query: String,
    val bookId: String,
    val type: String,
    val isGridView: Boolean
)

data class JournalUiState(
    val journals: List<JournalEntry> = emptyList(),
    val filteredJournals: List<JournalEntry> = emptyList(),
    val userBooks: List<UserBookWithBook> = emptyList(),
    val searchQuery: String = "",
    val bookFilter: String = "Semua",
    val typeFilter: String = "Semua",
    val latestDraft: JournalEntry? = null,
    val isGridView: Boolean = false,
    val isLoading: Boolean = false
)

class JournalViewModel(
    private val repository: LembaraRepository,
    private val userId: String,
    private val onMessage: ((String) -> Unit)? = null
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _bookFilter = MutableStateFlow("Semua")
    private val _typeFilter = MutableStateFlow("Semua")
    private val _isGridView = MutableStateFlow(false)

    private val filterStateFlow = combine(
        _searchQuery,
        _bookFilter,
        _typeFilter,
        _isGridView
    ) { query, bookId, type, isGrid ->
        JournalFilterState(query, bookId, type, isGrid)
    }

    val uiState: StateFlow<JournalUiState> = combine(
        repository.getPublishedJournals(userId),
        repository.getUserBooks(userId, "Semua"),
        repository.getLatestDraft(userId),
        filterStateFlow
    ) { allJournals, books, draft, filters ->
        val filtered = allJournals.filter { j ->
            val matchBook = filters.bookId == "Semua" || j.bookId == filters.bookId
            val matchType = filters.type == "Semua" || j.entryType == filters.type
            val matchQuery = filters.query.isBlank() ||
                j.title.contains(filters.query, ignoreCase = true) ||
                j.content.contains(filters.query, ignoreCase = true) ||
                j.quoteText.contains(filters.query, ignoreCase = true) ||
                j.chapter.contains(filters.query, ignoreCase = true)
            matchBook && matchType && matchQuery
        }
        JournalUiState(
            journals = allJournals,
            filteredJournals = filtered,
            userBooks = books,
            searchQuery = filters.query,
            bookFilter = filters.bookId,
            typeFilter = filters.type,
            latestDraft = draft,
            isGridView = filters.isGridView,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = JournalUiState(isLoading = true)
    )

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setBookFilter(bookId: String) {
        _bookFilter.value = bookId
    }

    fun setTypeFilter(type: String) {
        _typeFilter.value = type
    }

    fun setGridView(isGrid: Boolean) {
        _isGridView.value = isGrid
    }

    fun saveDraft(
        journalId: String?,
        bookId: String,
        title: String,
        entryType: String,
        chapter: String,
        page: String,
        content: String,
        quoteText: String
    ) {
        if (title.isBlank() && content.isBlank()) return
        viewModelScope.launch {
            try {
                val draft = JournalEntry(
                    id = journalId ?: UUID.randomUUID().toString(),
                    userId = userId,
                    bookId = bookId,
                    title = title.trim(),
                    entryType = entryType,
                    chapter = chapter.trim(),
                    page = page.trim(),
                    content = content.trim(),
                    quoteText = quoteText.trim(),
                    isDraft = true,
                    updatedAt = System.currentTimeMillis()
                )
                repository.saveJournal(draft)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onMessage?.invoke("Gagal menyimpan draf: ${e.localizedMessage ?: "Kesalahan penyimpanan"}")
            }
        }
    }

    fun savePublishedJournal(
        journalId: String?,
        bookId: String,
        title: String,
        entryType: String,
        chapter: String,
        page: String,
        content: String,
        quoteText: String,
        onSuccess: () -> Unit
    ) {
        val normalizedType = if (entryType.trim() == "Kutipan" || entryType.trim() == "Kutipan Menarik") {
            "Kutipan"
        } else {
            "Catatan Bab"
        }
        val cleanQuote = quoteText.trim()
        val cleanContent = if (normalizedType == "Kutipan") {
            content.trim().ifBlank { cleanQuote }
        } else {
            content.trim()
        }
        val cleanTitle = if (normalizedType == "Kutipan") {
            title.trim().ifBlank {
                val base = cleanQuote.ifBlank { cleanContent }
                if (base.length > 48) "${base.take(48)}..." else base
            }
        } else {
            title.trim()
        }

        if (bookId.isBlank() || cleanTitle.isBlank() || cleanContent.isBlank()) return
        if (normalizedType == "Kutipan" && cleanQuote.isBlank() && content.isBlank()) return

        viewModelScope.launch {
            try {
                val entry = JournalEntry(
                    id = journalId ?: UUID.randomUUID().toString(),
                    userId = userId,
                    bookId = bookId,
                    title = cleanTitle,
                    entryType = normalizedType,
                    chapter = chapter.trim(),
                    page = page.trim(),
                    content = cleanContent,
                    quoteText = cleanQuote,
                    isDraft = false,
                    updatedAt = System.currentTimeMillis()
                )
                repository.saveJournal(entry)
                // Discard any remaining draft for this session
                repository.discardDrafts(userId)
                onMessage?.invoke("Catatan jurnal disimpan")
                onSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onMessage?.invoke("Gagal menyimpan jurnal: ${e.localizedMessage ?: "Kesalahan penyimpanan"}")
            }
        }
    }

    fun discardDraft() {
        viewModelScope.launch {
            try {
                repository.discardDrafts(userId)
                onMessage?.invoke("Draf dihapus")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onMessage?.invoke("Gagal menghapus draf: ${e.localizedMessage ?: "Kesalahan penyimpanan"}")
            }
        }
    }

    fun deleteJournal(id: String) {
        viewModelScope.launch {
            try {
                repository.deleteJournal(id)
                onMessage?.invoke("Catatan jurnal dihapus")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onMessage?.invoke("Gagal menghapus jurnal: ${e.localizedMessage ?: "Kesalahan penyimpanan"}")
            }
        }
    }

    fun getJournalByIdFlow(id: String) = repository.getJournalById(id)
}
