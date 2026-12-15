package com.example.presentation.journal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.JournalWithBook
import com.example.data.repository.AuthRepository
import com.example.data.repository.JournalRepository
import com.example.domain.model.JournalEntryType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class JournalFilterOption {
    ALL,
    FAVORITES,
    REFLECTION,
    BOOK_NOTES,
    FAVORITE_QUOTE,
    READING_SUMMARY
}

sealed interface JournalListUiState {
    data object Loading : JournalListUiState
    data object EmptyAll : JournalListUiState
    data object NoSearchResults : JournalListUiState
    data class Content(val journals: List<JournalWithBook>) : JournalListUiState
    data class Error(val message: String) : JournalListUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class JournalViewModel(
    private val authRepository: AuthRepository,
    private val journalRepository: JournalRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _filterOption = MutableStateFlow(JournalFilterOption.ALL)
    val filterOption: StateFlow<JournalFilterOption> = _filterOption.asStateFlow()

    val uiState: StateFlow<JournalListUiState> = authRepository.sessionFlow
        .flatMapLatest { session ->
            val userId = session.userId
            if (userId.isNullOrBlank()) {
                flowOf<JournalListUiState>(JournalListUiState.Loading)
            } else {
                combine(_searchQuery, _filterOption) { query, option ->
                    query to option
                }.flatMapLatest { (query, option) ->
                    val entryType = when (option) {
                        JournalFilterOption.REFLECTION -> JournalEntryType.REFLECTION
                        JournalFilterOption.BOOK_NOTES -> JournalEntryType.BOOK_NOTES
                        JournalFilterOption.FAVORITE_QUOTE -> JournalEntryType.FAVORITE_QUOTE
                        JournalFilterOption.READING_SUMMARY -> JournalEntryType.READING_SUMMARY
                        else -> null
                    }
                    val favoritesOnly = option == JournalFilterOption.FAVORITES

                    combine(
                        journalRepository.observeJournalsWithBook(userId),
                        journalRepository.searchAndFilterJournals(
                            userId = userId,
                            query = query,
                            entryType = entryType,
                            favoritesOnly = favoritesOnly
                        )
                    ) { allJournals, filtered ->
                        when {
                            allJournals.isEmpty() -> JournalListUiState.EmptyAll
                            filtered.isEmpty() -> JournalListUiState.NoSearchResults
                            else -> JournalListUiState.Content(filtered)
                        }
                    }
                }.catch { throwable ->
                    emit(JournalListUiState.Error(throwable.message ?: "Gagal memuat jurnal membaca."))
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = JournalListUiState.Loading
        )

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectFilter(option: JournalFilterOption) {
        _filterOption.value = option
    }

    fun toggleFavorite(item: JournalWithBook) {
        viewModelScope.launch {
            journalRepository.toggleFavorite(
                journalId = item.journal.id,
                userId = item.journal.userId,
                isFavorite = !item.journal.isFavorite
            )
        }
    }
}
