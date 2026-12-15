package com.example.presentation.journaleditor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.BookEntity
import com.example.data.local.entity.JournalEntryEntity
import com.example.data.repository.AuthRepository
import com.example.data.repository.BookRepository
import com.example.data.repository.JournalRepository
import com.example.domain.model.JournalEntryType
import com.example.domain.usecase.ValidateContentInputUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class JournalEditorUiState(
    val isEditMode: Boolean = false,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val availableBooks: List<BookEntity> = emptyList(),
    val selectedBookId: Long? = null,
    val selectedEntryType: JournalEntryType = JournalEntryType.REFLECTION,
    val journalDateMillis: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false,
    val loadedJournal: JournalEntryEntity? = null,
    val contentError: String? = null,
    val quoteError: String? = null,
    val pageError: String? = null,
    val generalError: String? = null,
    val savedJournalId: Long? = null
)

class JournalEditorViewModel(
    private val authRepository: AuthRepository,
    private val journalRepository: JournalRepository,
    private val bookRepository: BookRepository,
    private val validateContentInputUseCase: ValidateContentInputUseCase = ValidateContentInputUseCase()
) : ViewModel() {

    private val _uiState = MutableStateFlow(JournalEditorUiState())
    val uiState: StateFlow<JournalEditorUiState> = _uiState.asStateFlow()

    private var initialized = false

    fun initialize(journalId: Long, presetBookId: Long) {
        if (initialized) return
        initialized = true

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, isEditMode = journalId > 0L) }
            try {
                val userId = authRepository.sessionFlow.first().userId
                if (userId.isNullOrBlank()) {
                    _uiState.update { it.copy(isLoading = false, generalError = "Sesi pengguna tidak ditemukan.") }
                    return@launch
                }

                val books = bookRepository.observeBooks(userId).first()
                if (journalId > 0L) {
                    val existing = journalRepository.observeJournalWithBookById(journalId, userId).first()?.journal
                    if (existing == null) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                availableBooks = books,
                                generalError = "Catatan jurnal tidak ditemukan."
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                isEditMode = true,
                                availableBooks = books,
                                loadedJournal = existing,
                                selectedBookId = existing.bookId,
                                selectedEntryType = existing.entryType,
                                journalDateMillis = existing.journalDate,
                                isFavorite = existing.isFavorite
                            )
                        }
                    }
                } else {
                    val initialBookId = if (presetBookId > 0L && books.any { it.id == presetBookId }) {
                        presetBookId
                    } else {
                        null
                    }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            availableBooks = books,
                            selectedBookId = initialBookId
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, generalError = e.message ?: "Gagal memuat editor jurnal.")
                }
            }
        }
    }

    fun setSelectedBookId(bookId: Long?) {
        _uiState.update { it.copy(selectedBookId = bookId) }
    }

    fun setEntryType(entryType: JournalEntryType) {
        _uiState.update { it.copy(selectedEntryType = entryType) }
    }

    fun setJournalDate(dateMillis: Long) {
        _uiState.update { it.copy(journalDateMillis = dateMillis) }
    }

    fun setFavorite(favorite: Boolean) {
        _uiState.update { it.copy(isFavorite = favorite) }
    }

    fun saveJournal(
        title: String,
        chapter: String,
        pageText: String,
        quoteText: String,
        content: String
    ) {
        val currentState = _uiState.value
        val validation = validateContentInputUseCase.validateJournalForm(
            entryType = currentState.selectedEntryType,
            content = content,
            quoteText = quoteText,
            pageText = pageText
        )
        if (!validation.isValid) {
            _uiState.update {
                it.copy(
                    contentError = validation.contentError,
                    quoteError = validation.quoteError,
                    pageError = validation.pageError,
                    generalError = null
                )
            }
            return
        }

        val parsedPage = pageText.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSaving = true,
                    contentError = null,
                    quoteError = null,
                    pageError = null,
                    generalError = null
                )
            }
            try {
                val userId = authRepository.sessionFlow.first().userId
                if (userId.isNullOrBlank()) {
                    _uiState.update { it.copy(isSaving = false, generalError = "Sesi pengguna tidak aktif.") }
                    return@launch
                }

                val existing = currentState.loadedJournal
                val entry = if (existing == null) {
                    JournalEntryEntity(
                        userId = userId,
                        bookId = currentState.selectedBookId,
                        title = title,
                        content = content,
                        entryType = currentState.selectedEntryType,
                        chapter = chapter,
                        page = parsedPage,
                        quoteText = quoteText,
                        journalDate = currentState.journalDateMillis,
                        isFavorite = currentState.isFavorite
                    )
                } else {
                    existing.copy(
                        bookId = currentState.selectedBookId,
                        title = title,
                        content = content,
                        entryType = currentState.selectedEntryType,
                        chapter = chapter,
                        page = parsedPage,
                        quoteText = quoteText,
                        journalDate = currentState.journalDateMillis,
                        isFavorite = currentState.isFavorite
                    )
                }
                val savedId = journalRepository.saveJournal(entry)
                _uiState.update { it.copy(isSaving = false, savedJournalId = savedId) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isSaving = false, generalError = e.message ?: "Gagal menyimpan catatan jurnal.")
                }
            }
        }
    }
}
