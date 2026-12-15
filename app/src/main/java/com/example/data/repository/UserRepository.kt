package com.example.data.repository

import com.example.data.local.dao.CategoryDao
import com.example.data.local.dao.UserProfileDao
import com.example.data.local.dao.UserSettingsDao
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.data.local.entity.UserSettingsEntity
import com.example.domain.model.ThemePreference
import kotlinx.coroutines.flow.Flow

class UserRepository(
    private val userProfileDao: UserProfileDao,
    private val userSettingsDao: UserSettingsDao,
    private val categoryDao: CategoryDao
) {
    fun observeProfile(userId: String): Flow<UserProfileEntity?> =
        userProfileDao.observeProfile(userId)

    fun observeSettings(userId: String): Flow<UserSettingsEntity?> =
        userSettingsDao.observeSettings(userId)

    fun observeCategories(userId: String): Flow<List<CategoryEntity>> =
        categoryDao.observeCategories(userId)

    suspend fun ensureUserInitialized(
        userId: String,
        firebaseUid: String,
        displayName: String,
        email: String
    ) {
        val now = System.currentTimeMillis()
        val existing = userProfileDao.getProfileById(userId)
        if (existing == null) {
            userProfileDao.upsertProfile(
                UserProfileEntity(
                    id = userId,
                    firebaseUid = firebaseUid,
                    displayName = displayName.ifBlank { "Pembaca Lembara" },
                    email = email,
                    createdAt = now,
                    updatedAt = now
                )
            )
        } else if (existing.displayName != displayName && displayName.isNotBlank()) {
            userProfileDao.updateProfile(
                existing.copy(
                    displayName = displayName,
                    email = email.ifBlank { existing.email },
                    updatedAt = now
                )
            )
        }

        if (userSettingsDao.getSettings(userId) == null) {
            userSettingsDao.upsertSettings(
                UserSettingsEntity(
                    userId = userId,
                    notificationEnabled = false,
                    themePreference = ThemePreference.SYSTEM,
                    updatedAt = now
                )
            )
        }
    }

    suspend fun updateProfile(profile: UserProfileEntity) {
        userProfileDao.updateProfile(profile.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun updateNotificationEnabled(userId: String, enabled: Boolean) {
        val existing = userSettingsDao.getSettings(userId)
        val updated = existing?.copy(
            notificationEnabled = enabled,
            updatedAt = System.currentTimeMillis()
        ) ?: UserSettingsEntity(
            userId = userId,
            notificationEnabled = enabled,
            updatedAt = System.currentTimeMillis()
        )
        userSettingsDao.upsertSettings(updated)
    }

    suspend fun updateThemePreference(userId: String, themePreference: ThemePreference) {
        val existing = userSettingsDao.getSettings(userId)
        val updated = existing?.copy(
            themePreference = themePreference,
            updatedAt = System.currentTimeMillis()
        ) ?: UserSettingsEntity(
            userId = userId,
            themePreference = themePreference,
            updatedAt = System.currentTimeMillis()
        )
        userSettingsDao.upsertSettings(updated)
    }

    suspend fun createCategory(category: CategoryEntity): Long =
        categoryDao.insertCategory(category)

    suspend fun deleteCategory(category: CategoryEntity) =
        categoryDao.deleteCategory(category)
}
