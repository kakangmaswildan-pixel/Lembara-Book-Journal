package com.example.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.BookEntity
import com.example.data.local.entity.JournalWithBook
import com.example.data.repository.AuthRepository
import com.example.data.repository.BookRepository
import com.example.data.repository.JournalRepository
import com.example.data.repository.ReadingSessionRepository
import com.example.data.repository.UserRepository
import com.example.domain.model.LibraryStats
import com.example.domain.model.ReadingStatus
import com.example.domain.usecase.CalculateReadingStatsUseCase
import com.example.presentation.common.UiState
import com.example.utils.DateUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeContent(
    val displayName: String,
    val greetingPeriod: String,
    val stats: LibraryStats,
    val currentlyReadingBooks: List<BookEntity>,
    val recentJournals: List<JournalWithBook>
)

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val bookRepository: BookRepository,
    private val journalRepository: JournalRepository,
    private val readingSessionRepository: ReadingSessionRepository,
    private val calculateReadingStatsUseCase: CalculateReadingStatsUseCase = CalculateReadingStatsUseCase()
) : ViewModel() {

    val uiState: StateFlow<UiState<HomeContent>> = authRepository.sessionFlow
        .flatMapLatest { session ->
            val userId = session.userId
            if (userId.isNullOrBlank()) {
                flowOf<UiState<HomeContent>>(UiState.Loading)
            } else {
                combine(
                    userRepository.observeProfile(userId),
                    bookRepository.observeBooks(userId),
                    journalRepository.observeJournalsWithBook(userId),
                    readingSessionRepository.observeSessionsWithBook(userId)
                ) { profile, books, journalsWithBook, sessionsWithBook ->
                    val journalEntities = journalsWithBook.map { it.journal }
                    val sessionEntities = sessionsWithBook.map { it.session }
                    val stats = calculateReadingStatsUseCase.calculate(
                        books = books,
                        journals = journalEntities,
                        sessions = sessionEntities
                    )
                    val readingBooks = books
                        .filter { it.readingStatus == ReadingStatus.CURRENTLY_READING }
                        .take(5)
                    val recentJournals = journalsWithBook.take(4)
                    val resolvedName = profile?.displayName?.takeIf { it.isNotBlank() }
                        ?: session.displayName?.takeIf { it.isNotBlank() }
                        ?: "Pembaca Lembara"

                    UiState.Success(
                        HomeContent(
                            displayName = resolvedName,
                            greetingPeriod = DateUtils.formatGreetingPeriod(),
                            stats = stats,
                            currentlyReadingBooks = readingBooks,
                            recentJournals = recentJournals
                        )
                    ) as UiState<HomeContent>
                }.catch { throwable ->
                    emit(UiState.Error(throwable.message ?: "Gagal memuat ringkasan beranda."))
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UiState.Loading
        )

    fun toggleJournalFavorite(item: JournalWithBook) {
        viewModelScope.launch {
            journalRepository.toggleFavorite(
                journalId = item.journal.id,
                userId = item.journal.userId,
                isFavorite = !item.journal.isFavorite
            )
        }
    }
}
