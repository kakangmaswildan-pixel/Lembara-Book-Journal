package com.example.data.remote

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class FirebaseAuthGateway(
    private val context: Context
) : AuthGateway {

    private fun resolveFirebaseAuth(): FirebaseAuth? {
        return try {
            if (FirebaseApp.getApps(context).isNotEmpty()) {
                Firebase.auth
            } else {
                val app = FirebaseApp.initializeApp(context)
                if (app != null) Firebase.auth else null
            }
        } catch (_: Exception) {
            null
        }
    }

    override fun isConfigured(): Boolean = resolveFirebaseAuth() != null

    override fun currentUser(): AuthUser? {
        val user = resolveFirebaseAuth()?.currentUser ?: return null
        return user.toAuthUser()
    }

    override suspend fun signInWithGoogleIdToken(idToken: String): AuthGatewayResult {
        val auth = resolveFirebaseAuth()
            ?: return AuthGatewayResult.Failure(
                errorType = AuthErrorType.NOT_CONFIGURED,
                message = NOT_CONFIGURED_MESSAGE
            )
        return try {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val result = auth.signInWithCredential(credential).await()
            val user = result.user ?: return AuthGatewayResult.Failure(
                errorType = AuthErrorType.UNKNOWN,
                message = "Gagal memuat data akun setelah masuk dengan Google."
            )
            AuthGatewayResult.Success(user.toAuthUser())
        } catch (e: CancellationException) {
            throw e
        } catch (_: FirebaseNetworkException) {
            AuthGatewayResult.Failure(
                errorType = AuthErrorType.NETWORK_ERROR,
                message = "Koneksi internet terputus. Periksa jaringanmu lalu coba lagi."
            )
        } catch (e: FirebaseAuthException) {
            mapFirebaseAuthException(e)
        } catch (e: Exception) {
            AuthGatewayResult.Failure(
                errorType = AuthErrorType.UNKNOWN,
                message = e.localizedMessage ?: "Terjadi kesalahan saat masuk ke Firebase."
            )
        }
    }

    override suspend fun logout() {
        withContext(NonCancellable) {
            resolveFirebaseAuth()?.signOut()
        }
    }

    private fun FirebaseUser.toAuthUser(): AuthUser {
        val resolvedEmail = email.orEmpty()
        val fallbackName = resolvedEmail.substringBefore("@").ifBlank { "Pembaca Lembara" }
        return AuthUser(
            uid = uid,
            email = resolvedEmail,
            displayName = displayName?.takeIf { it.isNotBlank() } ?: fallbackName
        )
    }

    private fun mapFirebaseAuthException(exception: FirebaseAuthException): AuthGatewayResult.Failure {
        return when (exception.errorCode) {
            "ERROR_USER_DISABLED" -> AuthGatewayResult.Failure(
                errorType = AuthErrorType.USER_DISABLED,
                message = "Akun Google ini dinonaktifkan pada layanan autentikasi."
            )
            "ERROR_INVALID_CREDENTIAL", "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL" ->
                AuthGatewayResult.Failure(
                    errorType = AuthErrorType.CREDENTIAL_ERROR,
                    message = "Kredensial Google tidak dapat diverifikasi. Silakan coba masuk lagi."
                )
            "ERROR_NETWORK_REQUEST_FAILED" -> AuthGatewayResult.Failure(
                errorType = AuthErrorType.NETWORK_ERROR,
                message = "Koneksi jaringan bermasalah. Coba beberapa saat lagi."
            )
            "ERROR_OPERATION_NOT_ALLOWED" -> AuthGatewayResult.Failure(
                errorType = AuthErrorType.NOT_CONFIGURED,
                message = "Penyedia Google Sign-In belum diaktifkan di proyek Firebase."
            )
            else -> AuthGatewayResult.Failure(
                errorType = AuthErrorType.UNKNOWN,
                message = exception.localizedMessage ?: "Autentikasi Firebase gagal (${exception.errorCode})."
            )
        }
    }

    companion object {
        const val NOT_CONFIGURED_MESSAGE =
            "Konfigurasi Firebase belum aktif. Pastikan file app/google-services.json tersedia."
    }
}
