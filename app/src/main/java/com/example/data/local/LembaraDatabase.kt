package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.local.dao.BookDao
import com.example.data.local.dao.BookQuoteDao
import com.example.data.local.dao.JournalEntryDao
import com.example.data.local.dao.LocalProfileDao
import com.example.data.local.dao.ReadingSessionDao
import com.example.data.local.dao.UserBookDao
import com.example.data.local.dao.UserPreferencesDao
import com.example.data.local.entity.Book
import com.example.data.local.entity.BookQuote
import com.example.data.local.entity.JournalEntry
import com.example.data.local.entity.LocalProfile
import com.example.data.local.entity.ReadingSession
import com.example.data.local.entity.UserBook
import com.example.data.local.entity.UserPreferences

@Database(
    entities = [
        LocalProfile::class,
        Book::class,
        UserBook::class,
        ReadingSession::class,
        JournalEntry::class,
        BookQuote::class,
        UserPreferences::class
    ],
    version = 1,
    exportSchema = false
)
abstract class LembaraDatabase : RoomDatabase() {
    abstract fun localProfileDao(): LocalProfileDao
    abstract fun bookDao(): BookDao
    abstract fun userBookDao(): UserBookDao
    abstract fun readingSessionDao(): ReadingSessionDao
    abstract fun journalEntryDao(): JournalEntryDao
    abstract fun bookQuoteDao(): BookQuoteDao
    abstract fun userPreferencesDao(): UserPreferencesDao

    companion object {
        @Volatile
        private var INSTANCE: LembaraDatabase? = null

        fun getInstance(context: Context): LembaraDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    LembaraDatabase::class.java,
                    "lembara_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
