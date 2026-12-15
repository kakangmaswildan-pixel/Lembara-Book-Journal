package com.example.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.data.local.converter.Converters
import com.example.data.local.dao.BookDao
import com.example.data.local.dao.CategoryDao
import com.example.data.local.dao.JournalEntryDao
import com.example.data.local.dao.ReadingSessionDao
import com.example.data.local.dao.ReminderDao
import com.example.data.local.dao.UserProfileDao
import com.example.data.local.dao.UserSettingsDao
import com.example.data.local.entity.BookEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.JournalEntryEntity
import com.example.data.local.entity.ReadingSessionEntity
import com.example.data.local.entity.ReminderEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.data.local.entity.UserSettingsEntity

@Database(
    entities = [
        UserProfileEntity::class,
        CategoryEntity::class,
        BookEntity::class,
        JournalEntryEntity::class,
        ReadingSessionEntity::class,
        ReminderEntity::class,
        UserSettingsEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class LembaraDatabase : RoomDatabase() {

    abstract fun userProfileDao(): UserProfileDao
    abstract fun categoryDao(): CategoryDao
    abstract fun bookDao(): BookDao
    abstract fun journalEntryDao(): JournalEntryDao
    abstract fun readingSessionDao(): ReadingSessionDao
    abstract fun reminderDao(): ReminderDao
    abstract fun userSettingsDao(): UserSettingsDao

    companion object {
        const val DATABASE_NAME = "lembara_clean.db"

        @Volatile
        private var INSTANCE: LembaraDatabase? = null

        fun getInstance(context: Context): LembaraDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LembaraDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(*DatabaseMigrations.ALL_MIGRATIONS)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
