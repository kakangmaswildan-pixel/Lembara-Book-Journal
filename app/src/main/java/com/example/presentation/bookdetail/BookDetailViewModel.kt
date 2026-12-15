package com.example.presentation.bookdetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.BookWithDetails
import com.example.data.local.entity.JournalWithBook
import com.example.data.local.entity.ReadingSessionWithBook
import com.example.data.repository.AuthRepository
import com.example.data.repository.BookRepository
import com.example.data.repository.JournalRepository
import com.example.data.repository.ReadingSessionRepository
import com.example.domain.model.ReadingStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface BookDetailUiState {
    data object Loading : BookDetailUiState
    data class Content(
        val details: BookWithDetails,
        val journalItems: List<JournalWithBook>,
        val sessionItems: List<ReadingSessionWithBook>
    ) : BookDetailUiState
    data class Error(val message: String) : BookDetailUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class BookDetailViewModel(
    private val bookId: Long,
    private val authRepository: AuthRepository,
    private val bookRepository: BookRepository,
    private val readingSessionRepository: ReadingSessionRepository,
    private val journalRepository: JournalRepository
) : ViewModel() {

    val uiState: StateFlow<BookDetailUiState> = authRepository.sessionFlow
        .flatMapLatest { session ->
            val userId = session.userId
            if (userId.isNullOrBlank() || bookId <= 0L) {
                flowOf<BookDetailUiState>(BookDetailUiState.Error("Buku tidak ditemukan."))
            } else {
                bookRepository.observeBookWithDetails(bookId, userId)
                    .map { details ->
                        if (details == null) {
                            BookDetailUiState.Error("Buku tidak ditemukan atau telah dihapus.")
                        } else {
                            val sortedJournals = details.journalEntries
                                .sortedByDescending { it.journalDate }
                                .map { JournalWithBook(journal = it, book = details.book) }
                            val sortedSessions = details.readingSessions
                                .sortedByDescending { it.sessionDate }
                                .map { ReadingSessionWithBook(session = it, book = details.book) }
                            BookDetailUiState.Content(
                                details = details,
                                journalItems = sortedJournals,
                                sessionItems = sortedSessions
                            )
                        }
                    }
                    .catch { throwable ->
                        emit(BookDetailUiState.Error(throwable.message ?: "Gagal memuat detail buku."))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = BookDetailUiState.Loading
        )

    private val _messageEvent = MutableStateFlow<String?>(null)
    val messageEvent: StateFlow<String?> = _messageEvent.asStateFlow()

    private val _deletedEvent = MutableStateFlow(false)
    val deletedEvent: StateFlow<Boolean> = _deletedEvent.asStateFlow()

    fun updateStatus(newStatus: ReadingStatus) {
        viewModelScope.launch {
            val content = uiState.value as? BookDetailUiState.Content ?: return@launch
            val book = content.details.book
            if (book.readingStatus == newStatus) return@launch
            bookRepository.updateProgress(
                bookId = book.id,
                userId = book.userId,
                currentPage = book.currentPage,
                statusOverride = newStatus
            )
        }
    }

    fun recordReadingProgress(newCurrentPage: Int, durationMinutes: Int) {
        viewModelScope.launch {
            try {
                val userId = authRepository.sessionFlow.first().userId ?: return@launch
                val endTime = System.currentTimeMillis()
                val startTime = endTime - (durationMinutes.coerceAtLeast(1) * 60_000L)
                readingSessionRepository.recordSessionAndProgress(
                    userId = userId,
                    bookId = bookId,
                    newCurrentPage = newCurrentPage,
                    startTime = startTime,
                    endTime = endTime,
                    sessionDate = endTime
                )
                _messageEvent.value = "Progres dan sesi membaca berhasil dicatat."
            } catch (e: Exception) {
                _messageEvent.value = e.message ?: "Gagal mencatat progres membaca."
            }
        }
    }

    fun toggleJournalFavorite(item: JournalWithBook) {
        viewModelScope.launch {
            journalRepository.toggleFavorite(
                journalId = item.journal.id,
                userId = item.journal.userId,
                isFavorite = !item.journal.isFavorite
            )
        }
    }

    fun deleteBook() {
        viewModelScope.launch {
            try {
                val userId = authRepository.sessionFlow.first().userId ?: return@launch
                bookRepository.deleteBook(bookId, userId)
                _deletedEvent.value = true
            } catch (e: Exception) {
                _messageEvent.value = e.message ?: "Gagal menghapus buku."
            }
        }
    }

    fun consumeMessageEvent() {
        _messageEvent.value = null
    }
}
