package com.example.data.remote

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.MutableContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

sealed interface GoogleSignInResult {
    data class Success(val idToken: String) : GoogleSignInResult
    data object Cancelled : GoogleSignInResult
    data object NoCredential : GoogleSignInResult
    data class Failure(
        val errorType: AuthErrorType,
        val message: String
    ) : GoogleSignInResult
}

interface GoogleSignInClient {
    suspend fun attemptAutoSignIn(context: Context): GoogleSignInResult
    suspend fun signInInteractive(context: Context): GoogleSignInResult
    suspend fun clearCredentialState(context: Context)
}

class CredentialManagerGoogleSignInClient : GoogleSignInClient {

    override suspend fun attemptAutoSignIn(context: Context): GoogleSignInResult {
        val activity = context.findActivity() ?: return GoogleSignInResult.NoCredential
        val clientId = resolveWebClientId(context) ?: return GoogleSignInResult.NoCredential

        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        val credentialManager = CredentialManager.create(activity)
        val mutableContext = MutableContextWrapper(activity)
        return try {
            val response = credentialManager.getCredential(
                context = mutableContext,
                request = request
            )
            extractGoogleIdToken(response.credential)
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Silent Google auto sign-in cancelled: ${e.message}", e)
            GoogleSignInResult.Cancelled
        } catch (_: NoCredentialException) {
            GoogleSignInResult.NoCredential
        } catch (e: Exception) {
            Log.w(TAG, "Silent Google auto sign-in unavailable: ${e.message}", e)
            GoogleSignInResult.NoCredential
        }
    }

    override suspend fun signInInteractive(context: Context): GoogleSignInResult {
        val activity = context.findActivity()
            ?: return GoogleSignInResult.Failure(
                errorType = AuthErrorType.UNKNOWN,
                message = "Tidak dapat membuka dialog Google Sign-In tanpa konteks layar aktif."
            )
        val clientId = resolveWebClientId(context)
            ?: return GoogleSignInResult.Failure(
                errorType = AuthErrorType.NOT_CONFIGURED,
                message = "Konfigurasi Google Sign-In (default_web_client_id) belum tersedia."
            )

        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        val credentialManager = CredentialManager.create(activity)
        val mutableContext = MutableContextWrapper(activity)
        return try {
            val response = credentialManager.getCredential(
                context = mutableContext,
                request = request
            )
            extractGoogleIdToken(response.credential)
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google Sign-In cancelled or dismissed: ${e.message}", e)
            GoogleSignInResult.Cancelled
        } catch (e: CancellationException) {
            throw e
        } catch (e: NoCredentialException) {
            Log.w(TAG, "No Google credential available on device: ${e.message}", e)
            GoogleSignInResult.NoCredential
        } catch (e: Exception) {
            Log.e(TAG, "Google Sign-In failed", e)
            GoogleSignInResult.Failure(
                errorType = AuthErrorType.CREDENTIAL_ERROR,
                message = e.localizedMessage
                    ?: "Gagal memverifikasi akun Google. Pastikan layanan Google Play tersedia."
            )
        }
    }

    override suspend fun clearCredentialState(context: Context) {
        withContext(NonCancellable) {
            try {
                CredentialManager.create(context.applicationContext)
                    .clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear Credential Manager state: ${e.message}")
            }
        }
    }

    private fun extractGoogleIdToken(credential: androidx.credentials.Credential): GoogleSignInResult {
        return if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            try {
                val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
                GoogleSignInResult.Success(googleCred.idToken)
            } catch (e: GoogleIdTokenParsingException) {
                Log.e(TAG, "Failed to parse Google ID token", e)
                GoogleSignInResult.Failure(
                    errorType = AuthErrorType.CREDENTIAL_ERROR,
                    message = "Token Google ID tidak valid. Silakan coba lagi."
                )
            }
        } else {
            GoogleSignInResult.Failure(
                errorType = AuthErrorType.CREDENTIAL_ERROR,
                message = "Jenis kredensial yang diterima tidak didukung."
            )
        }
    }

    private fun resolveWebClientId(context: Context): String? {
        return try {
            context.getString(R.string.default_web_client_id).takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    private tailrec fun Context?.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    private companion object {
        const val TAG = "Auth"
    }
}
