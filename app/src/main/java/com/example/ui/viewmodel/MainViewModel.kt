package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.auth.AuthManager
import com.example.data.local.SessionManager
import com.example.data.local.UserSession
import com.example.data.repository.LembaraRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MainUiState(
    val currentScreen: String = "beranda", // beranda, koleksi, jurnal, book-detail, journal-editor, quotes, add-book, profile, auth
    val activeTab: String = "beranda", // beranda, koleksi, jurnal
    val selectedBookId: String? = null,
    val editingJournalId: String? = null,
    val editorPresetBookId: String? = null,
    val previousScreen: String = "beranda",
    val toastMessage: String? = null
)

class MainViewModel(
    private val authManager: AuthManager,
    private val sessionManager: SessionManager,
    private val repository: LembaraRepository
) : ViewModel() {

    val session: StateFlow<UserSession> = sessionManager.sessionFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = UserSession(null, null, null)
        )

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    fun navigateTab(tab: String) {
        _uiState.update {
            it.copy(
                activeTab = tab,
                currentScreen = tab,
                previousScreen = it.currentScreen
            )
        }
    }

    fun navigateScreen(screen: String, bookId: String? = null, journalId: String? = null, presetBookId: String? = null) {
        _uiState.update {
            it.copy(
                previousScreen = it.currentScreen,
                currentScreen = screen,
                selectedBookId = bookId ?: it.selectedBookId,
                editingJournalId = journalId,
                editorPresetBookId = presetBookId,
                activeTab = if (screen in listOf("beranda", "koleksi", "jurnal")) screen else it.activeTab
            )
        }
    }

    fun navigateBack() {
        _uiState.update {
            val target = when {
                it.previousScreen in listOf("beranda", "koleksi", "jurnal") -> it.previousScreen
                else -> it.activeTab
            }
            it.copy(currentScreen = target)
        }
    }

    fun showToast(msg: String) {
        _uiState.update { it.copy(toastMessage = msg) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            sessionManager.saveThemeMode(mode)
            val currentUserId = session.value.userId
            if (currentUserId != null) {
                repository.updateThemeMode(currentUserId, mode)
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            authManager.signOut()
            sessionManager.clearSession()
            _uiState.update {
                it.copy(
                    currentScreen = "auth",
                    activeTab = "beranda",
                    selectedBookId = null,
                    editingJournalId = null,
                    editorPresetBookId = null
                )
            }
        }
    }
}
