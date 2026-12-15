package com.example.presentation.common

import androidx.appcompat.app.AppCompatDelegate
import com.example.domain.model.ThemePreference

object ThemeManager {

    fun applyTheme(preference: ThemePreference) {
        val mode = when (preference) {
            ThemePreference.SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            ThemePreference.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
            ThemePreference.DARK -> AppCompatDelegate.MODE_NIGHT_YES
        }
        AppCompatDelegate.setDefaultNightMode(mode)
    }
}
