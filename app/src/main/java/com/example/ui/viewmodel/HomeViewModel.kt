package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.JournalEntry
import com.example.data.local.entity.LocalProfile
import com.example.data.local.entity.UserBookWithBook
import com.example.data.repository.LembaraRepository
import com.example.ui.model.LiteracyBadge
import com.example.ui.model.LiteracyStatistics
import com.example.ui.model.ReadingStreak
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private data class HomeStats(
    val completedCount: Int,
    val totalPages: Int,
    val journalCount: Int,
    val quoteCount: Int
)

private data class HomeGamification(
    val statistics: LiteracyStatistics,
    val badges: List<LiteracyBadge>
)

data class HomeUiState(
    val profile: LocalProfile? = null,
    val currentlyReading: UserBookWithBook? = null,
    val completedBooksCount: Int = 0,
    val totalPagesRead: Int = 0,
    val journalCount: Int = 0,
    val quoteCount: Int = 0,
    val recentJournals: List<JournalEntry> = emptyList(),
    val readingStreak: ReadingStreak = ReadingStreak(),
    val streakDays: Int = 0,
    val readToday: Boolean = false,
    val literacyStatistics: LiteracyStatistics = LiteracyStatistics(),
    val literacyBadges: List<LiteracyBadge> = emptyList(),
    val isLoading: Boolean = false
)

class HomeViewModel(
    private val repository: LembaraRepository,
    private val userId: String,
    private val onMessage: ((String) -> Unit)? = null
) : ViewModel() {

    private val statsFlow = combine(
        repository.getCompletedBooksCount(userId),
        repository.getTotalPagesRead(userId),
        repository.getJournalCount(userId),
        repository.getQuoteCount(userId)
    ) { completed, pages, journals, quotes ->
        HomeStats(completed, pages, journals, quotes)
    }

    private val gamificationFlow = combine(
        repository.getLiteracyStatistics(userId),
        repository.getLiteracyBadges(userId)
    ) { statistics, badges ->
        HomeGamification(statistics, badges)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        repository.getProfile(userId),
        repository.getUserBooks(userId, "Semua"),
        statsFlow,
        repository.getPublishedJournals(userId),
        gamificationFlow
    ) { profile, userBooks, stats, journals, gamification ->
        val current = userBooks.find { it.userBook.status == "Sedang Dibaca" } ?: userBooks.firstOrNull()
        val streak = gamification.statistics.readingStreak
        HomeUiState(
            profile = profile,
            currentlyReading = current,
            completedBooksCount = stats.completedCount,
            totalPagesRead = stats.totalPages,
            journalCount = stats.journalCount,
            quoteCount = stats.quoteCount,
            recentJournals = journals.take(3),
            readingStreak = streak,
            streakDays = streak.currentStreak,
            readToday = streak.readToday,
            literacyStatistics = gamification.statistics,
            literacyBadges = gamification.badges,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState(isLoading = true)
    )

    fun updateReadingProgress(bookId: String, newPage: Int, totalPages: Int) {
        viewModelScope.launch {
            try {
                repository.updateReadingProgress(
                    userId = userId,
                    bookId = bookId,
                    newPage = newPage,
                    totalPages = totalPages
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onMessage?.invoke("Gagal menyimpan progres baca: ${e.localizedMessage ?: "Kesalahan penyimpanan"}")
            }
        }
    }
}
