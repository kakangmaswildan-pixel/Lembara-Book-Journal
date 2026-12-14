package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.auth.AuthManager
import com.example.auth.AuthResult
import com.example.data.local.SessionManager
import com.example.data.repository.LembaraRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val isLoginTab: Boolean = true,
    val isPasswordResetMode: Boolean = false
)

class AuthViewModel(
    private val authManager: AuthManager,
    private val sessionManager: SessionManager,
    private val repository: LembaraRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun setTab(isLogin: Boolean) {
        _uiState.update { it.copy(isLoginTab = isLogin, errorMessage = null, successMessage = null, isPasswordResetMode = false) }
    }

    fun setPasswordResetMode(enabled: Boolean) {
        _uiState.update { it.copy(isPasswordResetMode = enabled, errorMessage = null, successMessage = null) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }

    fun signInWithEmail(email: String, pass: String, onAuthenticated: () -> Unit) {
        if (email.isBlank() || pass.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Mohon isi email dan kata sandi dengan lengkap.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = authManager.signInWithEmail(email, pass)) {
                is AuthResult.Success -> {
                    val name = result.displayName ?: email.substringBefore("@")
                    sessionManager.saveSession(
                        userId = result.userId,
                        userName = name,
                        userEmail = result.email,
                        isOfflineGuest = false
                    )
                    repository.seedWorkspaceIfEmpty(result.userId, name)
                    _uiState.update { it.copy(isLoading = false, successMessage = "Selamat datang kembali!") }
                    onAuthenticated()
                }
                is AuthResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
                }
                AuthResult.Cancelled -> {
                    _uiState.update { it.copy(isLoading = false) }
                }
            }
        }
    }

    fun signUpWithEmail(name: String, email: String, pass: String, confirmPass: String, onAuthenticated: () -> Unit) {
        if (name.isBlank() || email.isBlank() || pass.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Semua kolom wajib diisi.") }
            return
        }
        if (pass.length < 6) {
            _uiState.update { it.copy(errorMessage = "Kata sandi minimal 6 karakter.") }
            return
        }
        if (pass != confirmPass) {
            _uiState.update { it.copy(errorMessage = "Konfirmasi kata sandi tidak cocok.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = authManager.signUpWithEmail(name, email, pass)) {
                is AuthResult.Success -> {
                    sessionManager.saveSession(
                        userId = result.userId,
                        userName = result.displayName ?: name,
                        userEmail = result.email,
                        isOfflineGuest = false
                    )
                    repository.seedWorkspaceIfEmpty(result.userId, name)
                    _uiState.update { it.copy(isLoading = false, successMessage = "Pendaftaran berhasil!") }
                    onAuthenticated()
                }
                is AuthResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
                }
                AuthResult.Cancelled -> {
                    _uiState.update { it.copy(isLoading = false) }
                }
            }
        }
    }

    fun sendPasswordReset(email: String) {
        if (email.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Masukkan alamat email Anda terlebih dahulu.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = authManager.sendPasswordReset(email)) {
                is AuthResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            successMessage = "Tautan reset kata sandi telah dikirim ke $email.",
                            isPasswordResetMode = false
                        )
                    }
                }
                is AuthResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
                }
                AuthResult.Cancelled -> {
                    _uiState.update { it.copy(isLoading = false) }
                }
            }
        }
    }

    fun signInWithGoogle(onAuthenticated: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = authManager.signInWithGoogle()) {
                is AuthResult.Success -> {
                    val name = result.displayName ?: "Pembaca Google"
                    sessionManager.saveSession(
                        userId = result.userId,
                        userName = name,
                        userEmail = result.email,
                        isOfflineGuest = false
                    )
                    repository.seedWorkspaceIfEmpty(result.userId, name)
                    _uiState.update { it.copy(isLoading = false, successMessage = "Berhasil masuk dengan Google!") }
                    onAuthenticated()
                }
                is AuthResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
                }
                AuthResult.Cancelled -> {
                    _uiState.update { it.copy(isLoading = false) }
                }
            }
        }
    }

    fun continueAsOfflineGuest(onAuthenticated: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val offlineId = "guest_offline_workspace"
            val defaultName = "Raka Pratama"
            sessionManager.saveSession(
                userId = offlineId,
                userName = defaultName,
                userEmail = null,
                isOfflineGuest = true
            )
            repository.seedWorkspaceIfEmpty(offlineId, defaultName)
            _uiState.update { it.copy(isLoading = false) }
            onAuthenticated()
        }
    }
}
