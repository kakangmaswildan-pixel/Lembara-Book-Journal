package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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

data class QuoteUiState(
    val quotes: List<JournalEntry> = emptyList(),
    val filteredQuotes: List<JournalEntry> = emptyList(),
    val userBooks: List<UserBookWithBook> = emptyList(),
    val searchQuery: String = "",
    val bookFilter: String = "Semua",
    val isGridView: Boolean = false,
    val isLoading: Boolean = false
)

class QuoteViewModel(
    private val repository: LembaraRepository,
    private val userId: String,
    private val onMessage: ((String) -> Unit)? = null
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _bookFilter = MutableStateFlow("Semua")
    private val _isGridView = MutableStateFlow(false)

    val uiState: StateFlow<QuoteUiState> = combine(
        repository.getQuotes(userId),
        repository.getUserBooks(userId, "Semua"),
        _searchQuery,
        _bookFilter,
        _isGridView
    ) { allQuotes, books, query, bookId, isGrid ->
        val filtered = allQuotes.filter { q ->
            val matchBook = bookId == "Semua" || q.bookId == bookId
            val matchQuery = query.isBlank() ||
                q.quoteText.contains(query, ignoreCase = true) ||
                q.content.contains(query, ignoreCase = true) ||
                q.title.contains(query, ignoreCase = true)
            matchBook && matchQuery
        }
        QuoteUiState(
            quotes = allQuotes,
            filteredQuotes = filtered,
            userBooks = books,
            searchQuery = query,
            bookFilter = bookId,
            isGridView = isGrid,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = QuoteUiState(isLoading = true)
    )

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setBookFilter(bookId: String) {
        _bookFilter.value = bookId
    }

    fun setGridView(isGrid: Boolean) {
        _isGridView.value = isGrid
    }

    fun addQuote(
        bookId: String,
        quote: String,
        page: String,
        reflection: String,
        onSuccess: () -> Unit
    ) {
        val cleanQuote = quote.trim()
        if (cleanQuote.isBlank() || bookId.isBlank()) return
        viewModelScope.launch {
            try {
                val autoTitle = if (cleanQuote.length > 48) "${cleanQuote.take(48)}..." else cleanQuote
                val entry = JournalEntry(
                    id = UUID.randomUUID().toString(),
                    userId = userId,
                    bookId = bookId,
                    title = autoTitle,
                    entryType = "Kutipan",
                    page = page.trim(),
                    quoteText = cleanQuote,
                    content = reflection.trim().ifBlank { cleanQuote },
                    isDraft = false,
                    createdAt = System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis()
                )
                repository.saveQuote(entry)
                onMessage?.invoke("Kutipan berhasil disimpan")
                onSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onMessage?.invoke("Gagal menyimpan kutipan: ${e.localizedMessage ?: "Kesalahan penyimpanan"}")
            }
        }
    }

    fun deleteQuote(id: String) {
        viewModelScope.launch {
            try {
                repository.deleteQuote(id)
                onMessage?.invoke("Kutipan dihapus")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onMessage?.invoke("Gagal menghapus kutipan: ${e.localizedMessage ?: "Kesalahan penyimpanan"}")
            }
        }
    }
}
