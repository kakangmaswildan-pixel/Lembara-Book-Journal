package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.Book
import com.example.data.local.entity.JournalEntry
import com.example.data.local.entity.UserBookWithBook
import com.example.data.repository.LembaraRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

private data class JournalFilterState(
    val query: String,
    val bookId: String,
    val type: String
)

data class JournalUiState(
    val journals: List<JournalEntry> = emptyList(),
    val filteredJournals: List<JournalEntry> = emptyList(),
    val userBooks: List<UserBookWithBook> = emptyList(),
    val searchQuery: String = "",
    val bookFilter: String = "Semua",
    val typeFilter: String = "Semua",
    val latestDraft: JournalEntry? = null,
    val isLoading: Boolean = false
)

class JournalViewModel(
    private val repository: LembaraRepository,
    private val userId: String
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _bookFilter = MutableStateFlow("Semua")
    private val _typeFilter = MutableStateFlow("Semua")

    private val filterStateFlow = combine(
        _searchQuery,
        _bookFilter,
        _typeFilter
    ) { query, bookId, type ->
        JournalFilterState(query, bookId, type)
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
        if (title.isBlank() || content.isBlank() || bookId.isBlank()) return
        viewModelScope.launch {
            val entry = JournalEntry(
                id = journalId ?: UUID.randomUUID().toString(),
                userId = userId,
                bookId = bookId,
                title = title.trim(),
                entryType = entryType,
                chapter = chapter.trim(),
                page = page.trim(),
                content = content.trim(),
                quoteText = quoteText.trim(),
                isDraft = false,
                updatedAt = System.currentTimeMillis()
            )
            repository.saveJournal(entry)
            // Discard any remaining draft for this session
            repository.discardDrafts(userId)
            onSuccess()
        }
    }

    fun discardDraft() {
        viewModelScope.launch {
            repository.discardDrafts(userId)
        }
    }

    fun deleteJournal(id: String) {
        viewModelScope.launch {
            repository.deleteJournal(id)
        }
    }

    fun getJournalByIdFlow(id: String) = repository.getJournalById(id)
}
