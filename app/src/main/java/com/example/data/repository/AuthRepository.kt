package com.example.data.repository

import com.example.data.local.datastore.SessionPreferences
import com.example.data.local.datastore.SessionState
import com.example.data.remote.AuthGateway
import com.example.data.remote.AuthGatewayResult
import com.example.domain.model.ThemePreference
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class AuthRepository(
    private val authGateway: AuthGateway,
    private val sessionPreferences: SessionPreferences,
    private val userRepository: UserRepository,
    private val onClearCredentials: (suspend () -> Unit)? = null
) {
    val sessionFlow: Flow<SessionState> = sessionPreferences.sessionFlow

    fun isFirebaseConfigured(): Boolean = authGateway.isConfigured()

    suspend fun hasActiveSession(): Boolean {
        val currentFirebaseUser = authGateway.currentUser()
        if (currentFirebaseUser != null) {
            userRepository.ensureUserInitialized(
                userId = currentFirebaseUser.uid,
                firebaseUid = currentFirebaseUser.uid,
                displayName = currentFirebaseUser.displayName,
                email = currentFirebaseUser.email
            )
            sessionPreferences.saveAuthenticatedUser(
                userId = currentFirebaseUser.uid,
                displayName = currentFirebaseUser.displayName,
                email = currentFirebaseUser.email
            )
            return true
        }

        if (authGateway.isConfigured()) {
            sessionPreferences.clearSession()
            return false
        }

        val saved = sessionPreferences.sessionFlow.first()
        return !saved.userId.isNullOrBlank()
    }

    suspend fun signInWithGoogleIdToken(idToken: String): AuthGatewayResult {
        val result = authGateway.signInWithGoogleIdToken(idToken)
        if (result is AuthGatewayResult.Success) {
            val user = result.user
            userRepository.ensureUserInitialized(
                userId = user.uid,
                firebaseUid = user.uid,
                displayName = user.displayName,
                email = user.email
            )
            sessionPreferences.saveAuthenticatedUser(
                userId = user.uid,
                displayName = user.displayName,
                email = user.email
            )
        }
        return result
    }

    suspend fun updateSessionDisplayName(displayName: String) {
        sessionPreferences.updateDisplayName(displayName)
    }

    suspend fun updateThemePreference(themePreference: ThemePreference) {
        sessionPreferences.saveThemePreference(themePreference)
    }

    suspend fun logout() {
        withContext(NonCancellable) {
            onClearCredentials?.invoke()
            authGateway.logout()
            sessionPreferences.clearSession()
        }
    }
}
