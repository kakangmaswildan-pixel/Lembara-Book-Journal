package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "lembara_user_prefs")

data class UserSession(
    val userId: String?,
    val userName: String?,
    val userEmail: String?,
    val isOfflineGuest: Boolean = false,
    val themeMode: String = "SYSTEM" // SYSTEM, LIGHT, DARK
)

class SessionManager(private val context: Context) {

    companion object {
        val KEY_USER_ID = stringPreferencesKey("user_id")
        val KEY_USER_NAME = stringPreferencesKey("user_name")
        val KEY_USER_EMAIL = stringPreferencesKey("user_email")
        val KEY_IS_OFFLINE = booleanPreferencesKey("is_offline")
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val sessionFlow: Flow<UserSession> = context.dataStore.data.map { prefs ->
        UserSession(
            userId = prefs[KEY_USER_ID],
            userName = prefs[KEY_USER_NAME],
            userEmail = prefs[KEY_USER_EMAIL],
            isOfflineGuest = prefs[KEY_IS_OFFLINE] ?: false,
            themeMode = prefs[KEY_THEME_MODE] ?: "SYSTEM"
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
            prefs[KEY_USER_NAME] = userName ?: ""
            prefs[KEY_USER_EMAIL] = userEmail ?: ""
            prefs[KEY_IS_OFFLINE] = isOfflineGuest
        }
    }

    suspend fun saveThemeMode(themeMode: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = themeMode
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
