package com.example.presentation.bookform

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.BookEntity
import com.example.data.repository.AuthRepository
import com.example.data.repository.BookRepository
import com.example.domain.model.ReadingStatus
import com.example.domain.usecase.ValidateContentInputUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BookFormUiState(
    val isEditMode: Boolean = false,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val loadedBook: BookEntity? = null,
    val coverUri: String? = null,
    val selectedStatus: ReadingStatus = ReadingStatus.WANT_TO_READ,
    val titleError: String? = null,
    val authorError: String? = null,
    val totalPagesError: String? = null,
    val currentPageError: String? = null,
    val generalError: String? = null,
    val savedBookId: Long? = null
)

class BookFormViewModel(
    private val authRepository: AuthRepository,
    private val bookRepository: BookRepository,
    private val validateContentInputUseCase: ValidateContentInputUseCase = ValidateContentInputUseCase()
) : ViewModel() {

    private val _uiState = MutableStateFlow(BookFormUiState())
    val uiState: StateFlow<BookFormUiState> = _uiState.asStateFlow()

    private var hasLoadedInitialBook = false

    fun loadBookIfNeeded(bookId: Long) {
        if (bookId <= 0L || hasLoadedInitialBook) return
        hasLoadedInitialBook = true
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, isEditMode = true) }
            try {
                val userId = authRepository.sessionFlow.first().userId
                if (userId.isNullOrBlank()) {
                    _uiState.update { it.copy(isLoading = false, generalError = "Sesi pengguna tidak ditemukan.") }
                    return@launch
                }
                val book = bookRepository.getBookById(bookId, userId)
                if (book == null) {
                    _uiState.update { it.copy(isLoading = false, generalError = "Buku tidak ditemukan.") }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isEditMode = true,
                            loadedBook = book,
                            coverUri = book.coverUri,
                            selectedStatus = book.readingStatus
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, generalError = e.message ?: "Gagal memuat data buku.")
                }
            }
        }
    }

    fun setCoverUri(uri: String?) {
        _uiState.update { it.copy(coverUri = uri) }
    }

    fun setSelectedStatus(status: ReadingStatus) {
        _uiState.update { it.copy(selectedStatus = status) }
    }

    fun saveBook(
        title: String,
        author: String,
        publisher: String,
        totalPagesText: String,
        currentPageText: String,
        description: String
    ) {
        val validation = validateContentInputUseCase.validateBookForm(
            title = title,
            author = author,
            totalPagesText = totalPagesText,
            currentPageText = currentPageText
        )
        if (!validation.isValid) {
            _uiState.update {
                it.copy(
                    titleError = validation.titleError,
                    authorError = validation.authorError,
                    totalPagesError = validation.totalPagesError,
                    currentPageError = validation.currentPageError,
                    generalError = null
                )
            }
            return
        }

        val totalPages = totalPagesText.trim().toInt()
        val currentPage = if (currentPageText.trim().isEmpty()) 0 else currentPageText.trim().toInt()

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSaving = true,
                    titleError = null,
                    authorError = null,
                    totalPagesError = null,
                    currentPageError = null,
                    generalError = null
                )
            }
            try {
                val userId = authRepository.sessionFlow.first().userId
                if (userId.isNullOrBlank()) {
                    _uiState.update { it.copy(isSaving = false, generalError = "Sesi pengguna tidak aktif.") }
                    return@launch
                }

                val existing = _uiState.value.loadedBook
                val savedId = if (existing == null) {
                    bookRepository.addBook(
                        BookEntity(
                            userId = userId,
                            title = title.trim(),
                            author = author.trim(),
                            publisher = publisher.trim(),
                            description = description.trim(),
                            coverUri = _uiState.value.coverUri,
                            totalPages = totalPages,
                            currentPage = currentPage,
                            readingStatus = _uiState.value.selectedStatus
                        )
                    )
                } else {
                    bookRepository.updateBook(
                        existing.copy(
                            title = title.trim(),
                            author = author.trim(),
                            publisher = publisher.trim(),
                            description = description.trim(),
                            coverUri = _uiState.value.coverUri,
                            totalPages = totalPages,
                            currentPage = currentPage,
                            readingStatus = _uiState.value.selectedStatus
                        )
                    )
                    existing.id
                }
                _uiState.update { it.copy(isSaving = false, savedBookId = savedId) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isSaving = false, generalError = e.message ?: "Gagal menyimpan buku.")
                }
            }
        }
    }
}
