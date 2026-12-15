package com.example.presentation.journaldetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.JournalWithBook
import com.example.data.repository.AuthRepository
import com.example.data.repository.JournalRepository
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

sealed interface JournalDetailUiState {
    data object Loading : JournalDetailUiState
    data class Content(val item: JournalWithBook) : JournalDetailUiState
    data class Error(val message: String) : JournalDetailUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class JournalDetailViewModel(
    private val journalId: Long,
    private val authRepository: AuthRepository,
    private val journalRepository: JournalRepository
) : ViewModel() {

    val uiState: StateFlow<JournalDetailUiState> = authRepository.sessionFlow
        .flatMapLatest { session ->
            val userId = session.userId
            if (userId.isNullOrBlank() || journalId <= 0L) {
                flowOf<JournalDetailUiState>(JournalDetailUiState.Error("Catatan jurnal tidak ditemukan."))
            } else {
                journalRepository.observeJournalWithBookById(journalId, userId)
                    .map { item ->
                        if (item == null) {
                            JournalDetailUiState.Error("Catatan jurnal tidak ditemukan atau telah dihapus.")
                        } else {
                            JournalDetailUiState.Content(item)
                        }
                    }
                    .catch { throwable ->
                        emit(JournalDetailUiState.Error(throwable.message ?: "Gagal memuat detail jurnal."))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = JournalDetailUiState.Loading
        )

    private val _deletedEvent = MutableStateFlow(false)
    val deletedEvent: StateFlow<Boolean> = _deletedEvent.asStateFlow()

    fun toggleFavorite() {
        val current = (uiState.value as? JournalDetailUiState.Content)?.item?.journal ?: return
        viewModelScope.launch {
            journalRepository.toggleFavorite(
                journalId = current.id,
                userId = current.userId,
                isFavorite = !current.isFavorite
            )
        }
    }

    fun deleteJournal() {
        viewModelScope.launch {
            val userId = authRepository.sessionFlow.first().userId ?: return@launch
            journalRepository.deleteJournal(journalId, userId)
            _deletedEvent.value = true
        }
    }
}
