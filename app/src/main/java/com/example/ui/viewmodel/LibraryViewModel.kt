package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.Book
import com.example.data.local.entity.JournalEntry
import com.example.data.local.entity.UserBookWithBook
import com.example.data.repository.LembaraRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class LibraryUiState(
    val books: List<UserBookWithBook> = emptyList(),
    val filteredBooks: List<UserBookWithBook> = emptyList(),
    val searchQuery: String = "",
    val statusFilter: String = "Semua", // Semua, Sedang Dibaca, Ingin Dibaca, Selesai, Ditunda
    val isGridView: Boolean = false,
    val isLoading: Boolean = false
)

class LibraryViewModel(
    private val repository: LembaraRepository,
    private val userId: String,
    private val onMessage: ((String) -> Unit)? = null
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _statusFilter = MutableStateFlow("Semua")
    private val _isGridView = MutableStateFlow(false)

    val uiState: StateFlow<LibraryUiState> = combine(
        repository.getUserBooks(userId, "Semua"),
        _searchQuery,
        _statusFilter,
        _isGridView
    ) { allBooks, query, status, isGrid ->
        val filtered = allBooks.filter { item ->
            val matchStatus = status == "Semua" || item.userBook.status == status
            val matchQuery = query.isBlank() ||
                item.book.title.contains(query, ignoreCase = true) ||
                item.book.author.contains(query, ignoreCase = true) ||
                item.book.category.contains(query, ignoreCase = true)
            matchStatus && matchQuery
        }
        LibraryUiState(
            books = allBooks,
            filteredBooks = filtered,
            searchQuery = query,
            statusFilter = status,
            isGridView = isGrid,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LibraryUiState(isLoading = true)
    )

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setStatusFilter(filter: String) {
        _statusFilter.value = filter
    }

    fun setGridView(isGrid: Boolean) {
        _isGridView.value = isGrid
    }

    fun updateProgress(bookId: String, newPage: Int, totalPages: Int) {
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
                onMessage?.invoke("Gagal memperbarui progres baca: ${e.localizedMessage ?: "Kesalahan penyimpanan"}")
            }
        }
    }

    fun addBook(
        title: String,
        author: String,
        totalPages: Int,
        category: String,
        coverTheme: String,
        year: String = "",
        publisher: String = "",
        isbn: String = "",
        status: String = "Sedang Dibaca",
        currentPage: Int = 0
    ) {
        if (title.isBlank() || author.isBlank()) return
        viewModelScope.launch {
            try {
                val book = Book(
                    id = UUID.randomUUID().toString(),
                    title = title.trim(),
                    author = author.trim(),
                    totalPages = totalPages.coerceAtLeast(1),
                    category = category.trim().ifBlank { "Umum" },
                    coverTheme = coverTheme,
                    year = year.trim(),
                    publisher = publisher.trim(),
                    isbn = isbn.trim()
                )
                repository.addBookToUserLibrary(
                    userId = userId,
                    book = book,
                    status = status,
                    currentPage = currentPage
                )
                onMessage?.invoke("Buku ditambahkan ke koleksi")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onMessage?.invoke("Gagal menambahkan buku: ${e.localizedMessage ?: "Kesalahan penyimpanan"}")
            }
        }
    }

    fun addPresetBook(book: Book, status: String = "Sedang Dibaca", currentPage: Int = 0) {
        viewModelScope.launch {
            try {
                repository.addBookToUserLibrary(
                    userId = userId,
                    book = book,
                    status = status,
                    currentPage = currentPage
                )
                onMessage?.invoke("\"${book.title}\" ditambahkan ke koleksi")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onMessage?.invoke("Gagal menambahkan buku: ${e.localizedMessage ?: "Kesalahan penyimpanan"}")
            }
        }
    }

    fun removeBook(bookId: String) {
        viewModelScope.launch {
            try {
                repository.removeBookFromLibrary(userId, bookId)
                onMessage?.invoke("Buku dihapus dari koleksi")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onMessage?.invoke("Gagal menghapus buku: ${e.localizedMessage ?: "Kesalahan penyimpanan"}")
            }
        }
    }

    // Detail Screen Sub-Flows
    fun getBookDetailFlow(bookId: String) = repository.getUserBookDetail(userId, bookId)
    fun getJournalsForBook(bookId: String) = repository.getPublishedJournals(userId, bookIdFilter = bookId)
    fun getQuotesForBook(bookId: String) = repository.getQuotes(userId, bookIdFilter = bookId)
}
