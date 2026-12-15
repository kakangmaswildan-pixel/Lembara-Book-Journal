package com.example.presentation.auth

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.remote.AuthErrorType
import com.example.data.remote.AuthGatewayResult
import com.example.data.remote.GoogleSignInClient
import com.example.data.remote.GoogleSignInResult
import com.example.data.repository.AuthRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val isCheckingSession: Boolean = false,
    val isFirebaseConfigured: Boolean = true,
    val generalError: String? = null,
    val isAuthenticated: Boolean = false
)

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AuthUiState(isFirebaseConfigured = authRepository.isFirebaseConfigured())
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var hasCheckedStartupSession = false

    fun checkExistingSession(
        context: Context? = null,
        googleSignInClient: GoogleSignInClient? = null
    ) {
        if (hasCheckedStartupSession) return
        hasCheckedStartupSession = true

        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingSession = true) }
            val configured = authRepository.isFirebaseConfigured()
            if (authRepository.hasActiveSession()) {
                _uiState.update {
                    it.copy(
                        isCheckingSession = false,
                        isFirebaseConfigured = configured,
                        isAuthenticated = true,
                        generalError = null
                    )
                }
                return@launch
            }

            if (configured && context != null && googleSignInClient != null) {
                try {
                    when (val silent = googleSignInClient.attemptAutoSignIn(context)) {
                        is GoogleSignInResult.Success -> {
                            when (val authResult = authRepository.signInWithGoogleIdToken(silent.idToken)) {
                                is AuthGatewayResult.Success -> {
                                    _uiState.update {
                                        it.copy(
                                            isCheckingSession = false,
                                            isFirebaseConfigured = true,
                                            isAuthenticated = true,
                                            generalError = null
                                        )
                                    }
                                    return@launch
                                }
                                is AuthGatewayResult.Failure -> {
                                    _uiState.update {
                                        it.copy(
                                            isCheckingSession = false,
                                            isFirebaseConfigured = authResult.errorType != AuthErrorType.NOT_CONFIGURED,
                                            isAuthenticated = false
                                        )
                                    }
                                    return@launch
                                }
                            }
                        }
                        else -> Unit
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Fall through to interactive Sign in with Google button
                }
            }

            _uiState.update {
                it.copy(
                    isCheckingSession = false,
                    isFirebaseConfigured = configured,
                    isAuthenticated = false
                )
            }
        }
    }

    fun signInWithGoogle(context: Context, googleSignInClient: GoogleSignInClient) {
        if (_uiState.value.isLoading || _uiState.value.isCheckingSession) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, generalError = null) }
            try {
                when (val credentialResult = googleSignInClient.signInInteractive(context)) {
                    is GoogleSignInResult.Success -> {
                        completeFirebaseSignIn(credentialResult.idToken)
                    }
                    GoogleSignInResult.Cancelled -> {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                isAuthenticated = false,
                                generalError = ERROR_SIGN_IN_CANCELLED
                            )
                        }
                    }
                    GoogleSignInResult.NoCredential -> {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                isAuthenticated = false,
                                generalError = ERROR_NO_CREDENTIAL
                            )
                        }
                    }
                    is GoogleSignInResult.Failure -> {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                isAuthenticated = false,
                                isFirebaseConfigured = credentialResult.errorType != AuthErrorType.NOT_CONFIGURED,
                                generalError = credentialResult.message
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isAuthenticated = false,
                        generalError = e.localizedMessage ?: "Gagal memproses autentikasi Google."
                    )
                }
            }
        }
    }

    private suspend fun completeFirebaseSignIn(idToken: String) {
        when (val result = authRepository.signInWithGoogleIdToken(idToken)) {
            is AuthGatewayResult.Success -> {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isAuthenticated = true,
                        generalError = null
                    )
                }
            }
            is AuthGatewayResult.Failure -> {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isAuthenticated = false,
                        isFirebaseConfigured = result.errorType != AuthErrorType.NOT_CONFIGURED,
                        generalError = result.message
                    )
                }
            }
        }
    }

    fun clearErrors() {
        _uiState.update { it.copy(generalError = null) }
    }

    fun resetNavigationState() {
        _uiState.update { it.copy(isAuthenticated = false) }
    }

    companion object {
        const val ERROR_SIGN_IN_CANCELLED =
            "Proses masuk dengan Google dibatalkan. Pilih akun Google untuk masuk atau mendaftar."
        const val ERROR_NO_CREDENTIAL =
            "Tidak ada akun Google yang tersedia di perangkat ini. Tambahkan akun Google di setelan perangkat lalu coba lagi."
    }
}
