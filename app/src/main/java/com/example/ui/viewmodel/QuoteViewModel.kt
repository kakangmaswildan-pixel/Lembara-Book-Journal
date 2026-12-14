package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.BookQuote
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

data class QuoteUiState(
    val quotes: List<BookQuote> = emptyList(),
    val filteredQuotes: List<BookQuote> = emptyList(),
    val userBooks: List<UserBookWithBook> = emptyList(),
    val searchQuery: String = "",
    val bookFilter: String = "Semua",
    val isLoading: Boolean = false
)

class QuoteViewModel(
    private val repository: LembaraRepository,
    private val userId: String
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _bookFilter = MutableStateFlow("Semua")

    val uiState: StateFlow<QuoteUiState> = combine(
        repository.getQuotes(userId),
        repository.getUserBooks(userId, "Semua"),
        _searchQuery,
        _bookFilter
    ) { allQuotes, books, query, bookId ->
        val filtered = allQuotes.filter { q ->
            val matchBook = bookId == "Semua" || q.bookId == bookId
            val matchQuery = query.isBlank() ||
                q.quote.contains(query, ignoreCase = true) ||
                q.reflection.contains(query, ignoreCase = true)
            matchBook && matchQuery
        }
        QuoteUiState(
            quotes = allQuotes,
            filteredQuotes = filtered,
            userBooks = books,
            searchQuery = query,
            bookFilter = bookId,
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

    fun addQuote(bookId: String, quote: String, page: String, reflection: String, onSuccess: () -> Unit) {
        if (quote.isBlank() || bookId.isBlank()) return
        viewModelScope.launch {
            val q = BookQuote(
                id = UUID.randomUUID().toString(),
                userId = userId,
                bookId = bookId,
                quote = quote.trim(),
                page = page.trim(),
                reflection = reflection.trim(),
                createdAt = System.currentTimeMillis()
            )
            repository.saveQuote(q)
            onSuccess()
        }
    }

    fun deleteQuote(id: String) {
        viewModelScope.launch {
            repository.deleteQuote(id)
        }
    }
}
