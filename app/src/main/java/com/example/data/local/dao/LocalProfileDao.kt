package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.LocalProfile
import kotlinx.coroutines.flow.Flow

@Dao
interface LocalProfileDao {
    @Query("SELECT * FROM local_profiles WHERE userId = :userId LIMIT 1")
    fun getProfile(userId: String): Flow<LocalProfile?>

    @Query("SELECT * FROM local_profiles WHERE userId = :userId LIMIT 1")
    suspend fun getProfileOnce(userId: String): LocalProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(profile: LocalProfile)

    @Update
    suspend fun update(profile: LocalProfile)

    @Query("DELETE FROM local_profiles WHERE userId = :userId")
    suspend fun deleteProfile(userId: String)
}
