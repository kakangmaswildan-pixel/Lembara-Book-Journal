package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.auth.AuthManager
import com.example.data.local.SessionManager
import com.example.data.local.UserSession
import com.example.data.local.entity.LocalProfile
import com.example.data.repository.LembaraRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MainUiState(
    val currentScreen: String = "beranda", // beranda, koleksi, jurnal, book-detail, journal-editor, journal-detail, profile, auth
    val activeTab: String = "beranda", // beranda, koleksi, jurnal, profile
    val selectedBookId: String? = null,
    val selectedJournalId: String? = null,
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

    private val backStack = mutableListOf<MainUiState>()

    fun navigateTab(tab: String) {
        backStack.clear()
        _uiState.update {
            it.copy(
                activeTab = tab,
                currentScreen = tab,
                previousScreen = it.currentScreen
            )
        }
    }

    fun navigateScreen(
        screen: String,
        bookId: String? = null,
        journalId: String? = null,
        presetBookId: String? = null,
        selectedJournalId: String? = null
    ) {
        _uiState.update { current ->
            if (screen in listOf("beranda", "koleksi", "jurnal", "profile")) {
                backStack.clear()
            } else if (current.currentScreen != screen) {
                backStack.add(current.copy(toastMessage = null))
            }
            current.copy(
                previousScreen = current.currentScreen,
                currentScreen = screen,
                selectedBookId = bookId ?: current.selectedBookId,
                selectedJournalId = selectedJournalId ?: current.selectedJournalId,
                editingJournalId = journalId,
                editorPresetBookId = presetBookId,
                activeTab = if (screen in listOf("beranda", "koleksi", "jurnal", "profile")) screen else current.activeTab
            )
        }
    }

    fun navigateToJournalDetail(journalId: String) {
        _uiState.update { current ->
            if (current.currentScreen != "journal-detail" || current.selectedJournalId != journalId) {
                backStack.add(current.copy(toastMessage = null))
            }
            current.copy(
                previousScreen = current.currentScreen,
                currentScreen = "journal-detail",
                selectedJournalId = journalId
            )
        }
    }

    fun navigateBack() {
        _uiState.update { current ->
            if (backStack.isNotEmpty()) {
                val popped = backStack.removeAt(backStack.lastIndex)
                popped.copy(toastMessage = current.toastMessage)
            } else {
                val target = when {
                    current.previousScreen in listOf("beranda", "koleksi", "jurnal", "profile") -> current.previousScreen
                    else -> current.activeTab
                }
                current.copy(currentScreen = target)
            }
        }
    }

    fun showToast(msg: String) {
        _uiState.update { it.copy(toastMessage = msg) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun saveProfile(profile: LocalProfile) {
        viewModelScope.launch {
            try {
                repository.saveProfile(profile)
                showToast("Profil berhasil disimpan")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showToast("Gagal menyimpan profil: ${e.localizedMessage ?: "Kesalahan penyimpanan"}")
            }
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            try {
                sessionManager.saveThemeMode(mode)
                val currentUserId = session.value.userId
                if (currentUserId != null) {
                    repository.updateThemeMode(currentUserId, mode)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showToast("Gagal mengubah tema: ${e.localizedMessage ?: "Kesalahan penyimpanan"}")
            }
        }
    }

    fun setWelcomeSeen(seen: Boolean) {
        viewModelScope.launch {
            try {
                sessionManager.setHasSeenWelcome(seen)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showToast("Gagal memperbarui preferensi sambutan")
            }
        }
    }

    fun completeTutorial(userId: String) {
        viewModelScope.launch {
            try {
                sessionManager.markTutorialCompleted(userId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showToast("Gagal menyimpan status panduan awal")
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            try {
                authManager.signOut()
                sessionManager.clearSession()
                backStack.clear()
                _uiState.update {
                    it.copy(
                        currentScreen = "auth",
                        activeTab = "beranda",
                        selectedBookId = null,
                        selectedJournalId = null,
                        editingJournalId = null,
                        editorPresetBookId = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showToast("Gagal keluar dari sesi: ${e.localizedMessage ?: "Kesalahan sesi"}")
            }
        }
    }
}
