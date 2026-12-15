package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore by preferencesDataStore(name = "lembara_user_prefs")

data class UserSession(
    val userId: String?,
    val userName: String?,
    val userEmail: String?,
    val isOfflineGuest: Boolean = false,
    val themeMode: String = "SYSTEM", // SYSTEM, LIGHT, DARK
    val hasSeenWelcome: Boolean = false,
    val completedTutorialUsers: Set<String> = emptySet()
)

class SessionManager(private val context: Context) {

    companion object {
        val KEY_USER_ID = stringPreferencesKey("user_id")
        val KEY_USER_NAME = stringPreferencesKey("user_name")
        val KEY_USER_EMAIL = stringPreferencesKey("user_email")
        val KEY_IS_OFFLINE = booleanPreferencesKey("is_offline")
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_HAS_SEEN_WELCOME = booleanPreferencesKey("has_seen_welcome")
        val KEY_COMPLETED_TUTORIAL_USERS = stringSetPreferencesKey("completed_tutorial_users")
    }

    val sessionFlow: Flow<UserSession> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            UserSession(
                userId = prefs[KEY_USER_ID]?.takeIf { it.isNotBlank() },
                userName = prefs[KEY_USER_NAME]?.takeIf { it.isNotBlank() },
                userEmail = prefs[KEY_USER_EMAIL]?.takeIf { it.isNotBlank() },
                isOfflineGuest = prefs[KEY_IS_OFFLINE] ?: false,
                themeMode = prefs[KEY_THEME_MODE] ?: "SYSTEM",
                hasSeenWelcome = prefs[KEY_HAS_SEEN_WELCOME] ?: false,
                completedTutorialUsers = prefs[KEY_COMPLETED_TUTORIAL_USERS] ?: emptySet()
            )
        }

    suspend fun saveSession(
        userId: String,
        userName: String?,
        userEmail: String?,
        isOfflineGuest: Boolean = false
    ) {
        context.dataStore.edit { prefs ->
            prefs[KEY_USER_ID] = userId
            if (!userName.isNullOrBlank()) {
                prefs[KEY_USER_NAME] = userName.trim()
            } else {
                prefs.remove(KEY_USER_NAME)
            }
            if (!userEmail.isNullOrBlank()) {
                prefs[KEY_USER_EMAIL] = userEmail.trim()
            } else {
                prefs.remove(KEY_USER_EMAIL)
            }
            prefs[KEY_IS_OFFLINE] = isOfflineGuest
            prefs[KEY_HAS_SEEN_WELCOME] = true
        }
    }

    suspend fun saveThemeMode(themeMode: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = themeMode
        }
    }

    suspend fun setHasSeenWelcome(seen: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_HAS_SEEN_WELCOME] = seen
        }
    }

    suspend fun markTutorialCompleted(userId: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[KEY_COMPLETED_TUTORIAL_USERS] ?: emptySet()
            prefs[KEY_COMPLETED_TUTORIAL_USERS] = current + userId
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(KEY_USER_ID)
            prefs.remove(KEY_USER_NAME)
            prefs.remove(KEY_USER_EMAIL)
            prefs.remove(KEY_IS_OFFLINE)
        }
    }
}
