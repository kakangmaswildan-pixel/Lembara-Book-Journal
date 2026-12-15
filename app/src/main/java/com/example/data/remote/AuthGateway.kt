package com.example.data.remote

data class AuthUser(
    val uid: String,
    val email: String,
    val displayName: String
)

enum class AuthErrorType {
    NOT_CONFIGURED,
    CANCELLED,
    NO_CREDENTIAL,
    CREDENTIAL_ERROR,
    USER_DISABLED,
    NETWORK_ERROR,
    UNKNOWN
}

sealed class AuthGatewayResult {
    data class Success(val user: AuthUser) : AuthGatewayResult()
    data class Failure(
        val errorType: AuthErrorType,
        val message: String
    ) : AuthGatewayResult()
}

interface AuthGateway {
    fun isConfigured(): Boolean
    fun currentUser(): AuthUser?
    suspend fun signInWithGoogleIdToken(idToken: String): AuthGatewayResult
    suspend fun logout()
}
