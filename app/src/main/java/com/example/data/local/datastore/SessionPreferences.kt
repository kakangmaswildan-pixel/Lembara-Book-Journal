package com.example.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.lembaraDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "lembara_session_prefs"
)

data class SessionState(
    val userId: String? = null,
    val displayName: String? = null,
    val email: String? = null,
    val themePreference: ThemePreference = ThemePreference.SYSTEM
)

/**
 * Stores non-sensitive session metadata and UI theme preferences in DataStore.
 * Never stores plaintext passwords or authentication secrets.
 */
class SessionPreferences(private val context: Context) {

    private object Keys {
        val USER_ID = stringPreferencesKey("user_id")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val EMAIL = stringPreferencesKey("email")
        val THEME_PREFERENCE = stringPreferencesKey("theme_preference")
    }

    val sessionFlow: Flow<SessionState> = context.lembaraDataStore.data.map { prefs ->
        val themeName = prefs[Keys.THEME_PREFERENCE] ?: ThemePreference.SYSTEM.name
        val theme = ThemePreference.entries.firstOrNull { it.name == themeName }
            ?: ThemePreference.SYSTEM

        SessionState(
            userId = prefs[Keys.USER_ID],
            displayName = prefs[Keys.DISPLAY_NAME],
            email = prefs[Keys.EMAIL],
            themePreference = theme
        )
    }

    suspend fun saveAuthenticatedUser(
        userId: String,
        displayName: String,
        email: String
    ) {
        context.lembaraDataStore.edit { prefs ->
            prefs[Keys.USER_ID] = userId
            prefs[Keys.DISPLAY_NAME] = displayName
            prefs[Keys.EMAIL] = email
        }
    }

    suspend fun saveThemePreference(themePreference: ThemePreference) {
        context.lembaraDataStore.edit { prefs ->
            prefs[Keys.THEME_PREFERENCE] = themePreference.name
        }
    }

    suspend fun updateDisplayName(displayName: String) {
        context.lembaraDataStore.edit { prefs ->
            prefs[Keys.DISPLAY_NAME] = displayName
        }
    }

    suspend fun clearSession() {
        context.lembaraDataStore.edit { prefs ->
            prefs.remove(Keys.USER_ID)
            prefs.remove(Keys.DISPLAY_NAME)
            prefs.remove(Keys.EMAIL)
        }
    }
}
