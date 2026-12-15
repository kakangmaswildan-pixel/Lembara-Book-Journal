package com.example.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "user_profiles",
    indices = [
        Index(value = ["firebase_uid"], unique = true)
    ]
)
data class UserProfileEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "firebase_uid")
    val firebaseUid: String,
    @ColumnInfo(name = "display_name")
    val displayName: String,
    val email: String,
    @ColumnInfo(name = "profile_image_uri")
    val profileImageUri: String? = null,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis()
)
