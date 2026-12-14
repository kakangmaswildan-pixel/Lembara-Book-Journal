package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.JournalEntry
import com.example.data.local.entity.LocalProfile
import com.example.data.local.entity.UserBookWithBook
import com.example.data.repository.LembaraRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private data class HomeStats(
    val completedCount: Int,
    val totalPages: Int,
    val journalCount: Int,
    val quoteCount: Int
)

data class HomeUiState(
    val profile: LocalProfile? = null,
    val currentlyReading: UserBookWithBook? = null,
    val completedBooksCount: Int = 0,
    val totalPagesRead: Int = 0,
    val journalCount: Int = 0,
    val quoteCount: Int = 0,
    val recentJournals: List<JournalEntry> = emptyList(),
    val isLoading: Boolean = false
)

class HomeViewModel(
    private val repository: LembaraRepository,
    private val userId: String
) : ViewModel() {

    private val statsFlow = combine(
        repository.getCompletedBooksCount(userId),
        repository.getTotalPagesRead(userId),
        repository.getJournalCount(userId),
        repository.getQuoteCount(userId)
    ) { completed, pages, journals, quotes ->
        HomeStats(completed, pages, journals, quotes)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        repository.getProfile(userId),
        repository.getUserBooks(userId, "Semua"),
        statsFlow,
        repository.getPublishedJournals(userId)
    ) { profile, userBooks, stats, journals ->
        val current = userBooks.find { it.userBook.status == "Sedang Dibaca" } ?: userBooks.firstOrNull()
        HomeUiState(
            profile = profile,
            currentlyReading = current,
            completedBooksCount = stats.completedCount,
            totalPagesRead = stats.totalPages,
            journalCount = stats.journalCount,
            quoteCount = stats.quoteCount,
            recentJournals = journals.take(3),
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState(isLoading = true)
    )

    fun updateReadingProgress(bookId: String, newPage: Int, totalPages: Int) {
        viewModelScope.launch {
            repository.updateReadingProgress(
                userId = userId,
                bookId = bookId,
                newPage = newPage,
                totalPages = totalPages
            )
        }
    }
}
