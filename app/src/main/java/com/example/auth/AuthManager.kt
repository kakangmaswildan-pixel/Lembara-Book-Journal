package com.example.auth

import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.util.UUID

sealed class AuthResult {
    data class Success(val userId: String, val email: String?, val displayName: String?) : AuthResult()
    data class Error(val message: String) : AuthResult()
    object Cancelled : AuthResult()
}

class AuthManager(
    private val context: Context
) {
    companion object {
        private const val TAG = "AuthManager"
    }

    private val firebaseAuth: FirebaseAuth?
        get() = try {
            if (com.google.firebase.FirebaseApp.getApps(context).isNotEmpty()) {
                FirebaseAuth.getInstance()
            } else {
                try {
                    com.google.firebase.FirebaseApp.initializeApp(context)
                    FirebaseAuth.getInstance()
                } catch (e: Exception) {
                    null
                }
            }
        } catch (e: Exception) {
            null
        }

    val currentUser: FirebaseUser?
        get() = try {
            firebaseAuth?.currentUser
        } catch (e: Exception) {
            null
        }

    suspend fun signInWithEmail(email: String, pass: String): AuthResult {
        val auth = firebaseAuth ?: return AuthResult.Error("Layanan masuk dengan email belum tersedia saat ini. Silakan pilih 'Lewati Autentikasi' untuk langsung membaca.")
        return try {
            val result = auth.signInWithEmailAndPassword(email.trim(), pass).await()
            val user = result.user ?: throw Exception("Akun tidak ditemukan. Periksa kembali emailmu.")
            AuthResult.Success(
                userId = user.uid,
                email = user.email,
                displayName = user.displayName ?: email.substringBefore("@")
            )
        } catch (e: Exception) {
            Log.e(TAG, "signInWithEmail failed", e)
            AuthResult.Error(e.localizedMessage ?: "Gagal masuk. Periksa email dan kata sandi Anda.")
        }
    }

    suspend fun signUpWithEmail(name: String, email: String, pass: String): AuthResult {
        val auth = firebaseAuth ?: return AuthResult.Error("Pendaftaran akun belum tersedia saat ini. Silakan pilih 'Lewati Autentikasi' untuk langsung mulai.")
        return try {
            val result = auth.createUserWithEmailAndPassword(email.trim(), pass).await()
            val user = result.user ?: throw Exception("Pendaftaran gagal.")
            
            // Set Display Name
            val profileUpdates = userProfileChangeRequest {
                displayName = name.trim()
            }
            user.updateProfile(profileUpdates).await()

            AuthResult.Success(
                userId = user.uid,
                email = user.email,
                displayName = name.trim()
            )
        } catch (e: Exception) {
            Log.e(TAG, "signUpWithEmail failed", e)
            AuthResult.Error(e.localizedMessage ?: "Gagal mendaftar akun baru.")
        }
    }

    suspend fun sendPasswordReset(email: String): AuthResult {
        val auth = firebaseAuth ?: return AuthResult.Error("Layanan atur ulang kata sandi belum tersedia saat ini.")
        return try {
            auth.sendPasswordResetEmail(email.trim()).await()
            AuthResult.Success(
                userId = "",
                email = email.trim(),
                displayName = null
            )
        } catch (e: Exception) {
            Log.e(TAG, "sendPasswordReset failed", e)
            AuthResult.Error(e.localizedMessage ?: "Gagal mengirim tautan atur ulang kata sandi.")
        }
    }

    suspend fun signInWithGoogle(activityContext: Context): AuthResult {
        val auth = firebaseAuth ?: return AuthResult.Error("Layanan masuk dengan Google belum tersedia saat ini. Silakan pilih 'Lewati Autentikasi'.")
        return try {
            val rawClientId = try {
                context.getString(R.string.default_web_client_id)
            } catch (e: Exception) {
                ""
            }
            if (rawClientId.isBlank()) {
                return AuthResult.Error("Masuk dengan Google belum tersedia saat ini. Silakan pilih 'Lewati Autentikasi'.")
            }
            val serverClientId = rawClientId.trim()

            // Generate nonce
            val rawNonce = UUID.randomUUID().toString()
            val bytes = rawNonce.toByteArray()
            val md = MessageDigest.getInstance("SHA-256")
            val digest = md.digest(bytes)
            val hashedNonce = digest.fold("") { str, it -> str + "%02x".format(it) }

            val googleIdOption = GetSignInWithGoogleOption.Builder(serverClientId)
                .setNonce(hashedNonce)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val credentialManager = CredentialManager.create(activityContext)
            val result = credentialManager.getCredential(
                request = request,
                context = activityContext
            )

            when (val credential = result.credential) {
                is CustomCredential -> {
                    if (credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                        val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data)
                        val authCredential = GoogleAuthProvider.getCredential(googleIdToken.idToken, null)
                        val authResult = auth.signInWithCredential(authCredential).await()
                        val user = authResult.user ?: throw Exception("Gagal memproses kredensial Google.")
                        AuthResult.Success(
                            userId = user.uid,
                            email = user.email,
                            displayName = user.displayName ?: googleIdToken.displayName ?: "Pembaca Google"
                        )
                    } else {
                        AuthResult.Error("Tipe kredensial tidak didukung.")
                    }
                }
                else -> AuthResult.Error("Format kredensial tidak dikenali.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google Sign-In was cancelled by user", e)
            AuthResult.Cancelled
        } catch (e: Exception) {
            Log.e(TAG, "Google Sign-In failed", e)
            AuthResult.Error(e.localizedMessage ?: "Gagal masuk dengan Google.")
        }
    }

    fun signOut() {
        try {
            firebaseAuth?.signOut()
        } catch (e: Exception) {
            Log.e(TAG, "Error during signOut", e)
        }
    }
}
