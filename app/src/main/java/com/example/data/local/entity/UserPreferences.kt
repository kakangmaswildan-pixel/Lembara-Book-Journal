package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_preferences")
data class UserPreferences(
    @PrimaryKey
    val userId: String,
    val themeMode: String = "SYSTEM", // SYSTEM, LIGHT, DARK
    val fontScale: Float = 1.0f,
    val notificationsEnabled: Boolean = true,
    val lastActiveWorkspace: String = userId,
    val updatedAt: Long = System.currentTimeMillis()
)
