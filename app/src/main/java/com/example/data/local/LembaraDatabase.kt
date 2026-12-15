package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.BookDao
import com.example.data.local.dao.JournalEntryDao
import com.example.data.local.dao.LocalProfileDao
import com.example.data.local.dao.ReadingSessionDao
import com.example.data.local.dao.UserBookDao
import com.example.data.local.dao.UserPreferencesDao
import com.example.data.local.entity.Book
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
        UserPreferences::class
    ],
    version = 2,
    exportSchema = false
)
abstract class LembaraDatabase : RoomDatabase() {
    abstract fun localProfileDao(): LocalProfileDao
    abstract fun bookDao(): BookDao
    abstract fun userBookDao(): UserBookDao
    abstract fun readingSessionDao(): ReadingSessionDao
    abstract fun journalEntryDao(): JournalEntryDao
    abstract fun userPreferencesDao(): UserPreferencesDao

    companion object {
        @Volatile
        private var INSTANCE: LembaraDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 1. Normalize legacy entryType values in journal_entries
                db.execSQL(
                    """
                    UPDATE journal_entries
                    SET entryType = 'Kutipan'
                    WHERE entryType = 'Kutipan Menarik'
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    UPDATE journal_entries
                    SET entryType = 'Catatan Bab'
                    WHERE entryType NOT IN ('Catatan Bab', 'Kutipan')
                    """.trimIndent()
                )

                // 2. Migrate any existing rows from book_quotes into journal_entries without duplicating
                val cursor = db.query(
                    "SELECT name FROM sqlite_master WHERE type='table' AND name='book_quotes'"
                )
                val hasBookQuotesTable = cursor.use { it.moveToFirst() }
                if (hasBookQuotesTable) {
                    db.execSQL(
                        """
                        INSERT INTO journal_entries (
                            id, userId, bookId, title, entryType, chapter, page, content, quoteText, isDraft, createdAt, updatedAt
                        )
                        SELECT
                            bq.id,
                            bq.userId,
                            bq.bookId,
                            CASE
                                WHEN LENGTH(TRIM(bq.quote)) > 48 THEN SUBSTR(TRIM(bq.quote), 1, 48) || '...'
                                ELSE TRIM(bq.quote)
                            END,
                            'Kutipan',
                            '',
                            COALESCE(bq.page, ''),
                            CASE
                                WHEN TRIM(COALESCE(bq.reflection, '')) != '' THEN TRIM(bq.reflection)
                                ELSE TRIM(bq.quote)
                            END,
                            TRIM(bq.quote),
                            0,
                            bq.createdAt,
                            bq.createdAt
                        FROM book_quotes bq
                        WHERE NOT EXISTS (
                            SELECT 1 FROM journal_entries je
                            WHERE je.id = bq.id
                               OR (
                                   je.userId = bq.userId
                                   AND je.bookId = bq.bookId
                                   AND je.entryType = 'Kutipan'
                                   AND LOWER(TRIM(je.quoteText)) = LOWER(TRIM(bq.quote))
                               )
                        )
                        """.trimIndent()
                    )
                    db.execSQL("DROP TABLE IF EXISTS book_quotes")
                }
            }
        }

        fun getInstance(context: Context): LembaraDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    LembaraDatabase::class.java,
                    "lembara_database"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
