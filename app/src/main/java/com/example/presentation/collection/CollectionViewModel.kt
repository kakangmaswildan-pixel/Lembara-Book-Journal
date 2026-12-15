package com.example.presentation.collection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.BookEntity
import com.example.data.repository.AuthRepository
import com.example.data.repository.BookRepository
import com.example.domain.model.ReadingStatus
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

sealed interface CollectionUiState {
    data object Loading : CollectionUiState
    data object EmptyLibrary : CollectionUiState
    data object NoSearchResults : CollectionUiState
    data class Content(val books: List<BookEntity>) : CollectionUiState
    data class Error(val message: String) : CollectionUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class CollectionViewModel(
    private val authRepository: AuthRepository,
    private val bookRepository: BookRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedStatus = MutableStateFlow<ReadingStatus?>(null)
    val selectedStatus: StateFlow<ReadingStatus?> = _selectedStatus.asStateFlow()

    val uiState: StateFlow<CollectionUiState> = authRepository.sessionFlow
        .flatMapLatest { session ->
            val userId = session.userId
            if (userId.isNullOrBlank()) {
                flowOf<CollectionUiState>(CollectionUiState.Loading)
            } else {
                combine(_searchQuery, _selectedStatus) { query, status ->
                    query to status
                }.flatMapLatest { (query, status) ->
                    combine(
                        bookRepository.observeBooks(userId),
                        bookRepository.searchAndFilterBooks(userId, query, status)
                    ) { allBooks, filteredBooks ->
                        when {
                            allBooks.isEmpty() -> CollectionUiState.EmptyLibrary
                            filteredBooks.isEmpty() -> CollectionUiState.NoSearchResults
                            else -> CollectionUiState.Content(filteredBooks)
                        }
                    }
                }.catch { throwable ->
                    emit(CollectionUiState.Error(throwable.message ?: "Gagal memuat koleksi buku."))
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = CollectionUiState.Loading
        )

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectStatusFilter(status: ReadingStatus?) {
        _selectedStatus.value = status
    }
}
