package com.example

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.database.DatabaseMigrations
import com.example.data.local.database.LembaraDatabase
import com.example.data.local.entity.BookEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.JournalEntryEntity
import com.example.data.local.entity.ReminderEntity
import com.example.data.repository.BookRepository
import com.example.data.repository.JournalRepository
import com.example.data.repository.ReadingSessionRepository
import com.example.data.repository.ReminderRepository
import com.example.data.repository.UserRepository
import com.example.domain.model.JournalEntryType
import com.example.domain.model.ReadingStatus
import com.example.domain.model.ThemePreference
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LembaraDatabaseTest {

    private lateinit var context: Context
    private lateinit var database: LembaraDatabase
    private lateinit var userRepository: UserRepository
    private lateinit var bookRepository: BookRepository
    private lateinit var journalRepository: JournalRepository
    private lateinit var sessionRepository: ReadingSessionRepository
    private lateinit var reminderRepository: ReminderRepository

    private val userAlpha = "uid_alpha"
    private val userBeta = "uid_beta"

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, LembaraDatabase::class.java)
            .allowMainThreadQueries()
            .addMigrations(*DatabaseMigrations.ALL_MIGRATIONS)
            .build()

        userRepository = UserRepository(
            userProfileDao = database.userProfileDao(),
            userSettingsDao = database.userSettingsDao(),
            categoryDao = database.categoryDao()
        )
        bookRepository = BookRepository(database.bookDao())
        journalRepository = JournalRepository(database.journalEntryDao())
        sessionRepository = ReadingSessionRepository(
            database = database,
            readingSessionDao = database.readingSessionDao(),
            bookDao = database.bookDao()
        )
        reminderRepository = ReminderRepository(database.reminderDao())

        runBlocking {
            userRepository.ensureUserInitialized(userAlpha, userAlpha, "Raka", "raka@example.com")
            userRepository.ensureUserInitialized(userBeta, userBeta, "Nadia", "nadia@example.com")
        }
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun bookCrud_insertReadUpdateDelete_worksCorrectly() = runBlocking {
        val categoryId = userRepository.createCategory(
            CategoryEntity(userId = userAlpha, name = "Filsafat", color = "#46543A", icon = "scroll")
        )

        val bookId = bookRepository.addBook(
            BookEntity(
                userId = userAlpha,
                categoryId = categoryId,
                title = "Filosofi Teras",
                author = "Henry Manampiring",
                publisher = "Kompas",
                totalPages = 320,
                currentPage = 40,
                readingStatus = ReadingStatus.CURRENTLY_READING
            )
        )

        val initialBooks = bookRepository.observeBooks(userAlpha).first()
        assertEquals(1, initialBooks.size)
        assertEquals("Filosofi Teras", initialBooks.first().title)

        // Update book and complete pages -> automatically resolves COMPLETED status
        bookRepository.updateBook(
            initialBooks.first().copy(currentPage = 320, publisher = "Penerbit Buku Kompas")
        )
        val updated = bookRepository.getBookById(bookId, userAlpha)
        assertNotNull(updated)
        assertEquals(ReadingStatus.COMPLETED, updated?.readingStatus)
        assertEquals("Penerbit Buku Kompas", updated?.publisher)

        // Delete
        bookRepository.deleteBook(bookId, userAlpha)
        assertTrue(bookRepository.observeBooks(userAlpha).first().isEmpty())
    }

    @Test
    fun bookSearchAndStatusFilter_returnsDynamicResults() = runBlocking {
        bookRepository.addBook(
            BookEntity(
                userId = userAlpha,
                title = "Laut Bercerita",
                author = "Leila S. Chudori",
                totalPages = 379,
                currentPage = 100,
                readingStatus = ReadingStatus.CURRENTLY_READING
            )
        )
        bookRepository.addBook(
            BookEntity(
                userId = userAlpha,
                title = "Bumi Manusia",
                author = "Pramoedya Ananta Toer",
                totalPages = 535,
                currentPage = 0,
                readingStatus = ReadingStatus.WANT_TO_READ
            )
        )

        val searchResult = bookRepository.searchAndFilterBooks(
            userId = userAlpha,
            query = "Chudori",
            status = null
        ).first()
        assertEquals(1, searchResult.size)
        assertEquals("Laut Bercerita", searchResult.first().title)

        val statusResult = bookRepository.searchAndFilterBooks(
            userId = userAlpha,
            query = "",
            status = ReadingStatus.WANT_TO_READ
        ).first()
        assertEquals(1, statusResult.size)
        assertEquals("Bumi Manusia", statusResult.first().title)
    }

    @Test
    fun journalCrud_searchFilterFavoritesAndBookRelation() = runBlocking {
        val bookId = bookRepository.addBook(
            BookEntity(
                userId = userAlpha,
                title = "Perahu Kertas",
                author = "Dee Lestari",
                totalPages = 444,
                currentPage = 50,
                readingStatus = ReadingStatus.CURRENTLY_READING
            )
        )

        val reflectionId = journalRepository.saveJournal(
            JournalEntryEntity(
                userId = userAlpha,
                bookId = bookId,
                title = "Bab Pembuka",
                content = "Pengenalan karakter Kugy dan Keenan sangat kuat.",
                entryType = JournalEntryType.BOOK_NOTES,
                chapter = "Bab 1",
                page = 14
            )
        )
        val quoteId = journalRepository.saveJournal(
            JournalEntryEntity(
                userId = userAlpha,
                bookId = bookId,
                title = "Kutipan Hati",
                content = "Pengingat untuk percaya pada intuisi.",
                entryType = JournalEntryType.FAVORITE_QUOTE,
                quoteText = "Hati tidak pernah memilih dengan sembarangan.",
                page = 88,
                isFavorite = true
            )
        )

        val bookWithDetails = bookRepository.observeBookWithDetails(bookId, userAlpha).first()
        assertNotNull(bookWithDetails)
        assertEquals(2, bookWithDetails?.journalEntries?.size)

        val favoriteQuotes = journalRepository.searchAndFilterJournals(
            userId = userAlpha,
            query = "intuisi",
            entryType = JournalEntryType.FAVORITE_QUOTE,
            favoritesOnly = true
        ).first()
        assertEquals(1, favoriteQuotes.size)
        assertEquals("Perahu Kertas", favoriteQuotes.first().book?.title)

        journalRepository.toggleFavorite(reflectionId, userAlpha, true)
        val updatedReflection = journalRepository.observeJournalWithBookById(reflectionId, userAlpha).first()
        assertTrue(updatedReflection?.journal?.isFavorite == true)

        // Deleting book preserves journal entry with bookId set to null (ForeignKey.SET_NULL)
        bookRepository.deleteBook(bookId, userAlpha)
        val preservedQuote = journalRepository.observeJournalWithBookById(quoteId, userAlpha).first()
        assertNotNull(preservedQuote)
        assertNull(preservedQuote?.journal?.bookId)

        journalRepository.deleteJournal(quoteId, userAlpha)
        assertNull(journalRepository.observeJournalWithBookById(quoteId, userAlpha).first())
    }

    @Test
    fun readingSession_updatesProgressTransactionallyAndSupportsDateFilter() = runBlocking {
        val bookId = bookRepository.addBook(
            BookEntity(
                userId = userAlpha,
                title = "Negeri 5 Menara",
                author = "Ahmad Fuadi",
                totalPages = 423,
                currentPage = 20,
                readingStatus = ReadingStatus.WANT_TO_READ
            )
        )

        val sessionStart = 1_765_700_000_000L
        val sessionEnd = sessionStart + 1_800_000L

        val sessionId = sessionRepository.recordSessionAndProgress(
            userId = userAlpha,
            bookId = bookId,
            newCurrentPage = 65,
            startTime = sessionStart,
            endTime = sessionEnd,
            sessionDate = sessionStart
        )
        assertTrue(sessionId > 0)

        val updatedBook = bookRepository.getBookById(bookId, userAlpha)
        assertEquals(65, updatedBook?.currentPage)
        assertEquals(ReadingStatus.CURRENTLY_READING, updatedBook?.readingStatus)

        val sessionsInRange = sessionRepository.observeSessionsByDateRange(
            userId = userAlpha,
            dayStartMillis = sessionStart - 10_000L,
            dayEndMillis = sessionStart + 10_000L
        ).first()
        assertEquals(1, sessionsInRange.size)
        assertEquals(45, sessionsInRange.first().session.pagesRead)
        assertEquals("Negeri 5 Menara", sessionsInRange.first().book.title)
    }

    @Test
    fun userIsolation_preventsCrossUserAccess() = runBlocking {
        val alphaBookId = bookRepository.addBook(
            BookEntity(
                userId = userAlpha,
                title = "Buku Khusus Alpha",
                author = "Penulis A",
                totalPages = 150
            )
        )
        journalRepository.saveJournal(
            JournalEntryEntity(
                userId = userAlpha,
                bookId = alphaBookId,
                title = "Catatan Pribadi Alpha",
                content = "Hanya terlihat oleh Alpha."
            )
        )

        assertEquals(1, bookRepository.observeBooks(userAlpha).first().size)
        assertTrue(bookRepository.observeBooks(userBeta).first().isEmpty())
        assertTrue(journalRepository.observeJournalsWithBook(userBeta).first().isEmpty())
        assertNull(bookRepository.getBookById(alphaBookId, userBeta))
    }

    @Test(expected = SQLiteConstraintException::class)
    fun foreignKeyEnforcement_rejectsUnknownUserBookInsert(): Unit = runBlocking {
        database.bookDao().insertBook(
            BookEntity(
                userId = "non_existent_user",
                title = "Orphan Book",
                author = "Nobody",
                totalPages = 100
            )
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun validation_rejectsCurrentPageExceedingTotalPages(): Unit = runBlocking {
        bookRepository.addBook(
            BookEntity(
                userId = userAlpha,
                title = "Valid Title",
                author = "Author",
                totalPages = 100,
                currentPage = 101
            )
        )
    }

    @Test
    fun reminderAndSettingsPersistence_acrossDatabaseReopen() = runBlocking {
        val dbFile = File(context.cacheDir, "lembara_reopen_${System.currentTimeMillis()}.db")
        val db1 = Room.databaseBuilder(context, LembaraDatabase::class.java, dbFile.absolutePath)
            .allowMainThreadQueries()
            .addMigrations(*DatabaseMigrations.ALL_MIGRATIONS)
            .build()

        val userRepo1 = UserRepository(db1.userProfileDao(), db1.userSettingsDao(), db1.categoryDao())
        val reminderRepo1 = ReminderRepository(db1.reminderDao())

        userRepo1.ensureUserInitialized(userAlpha, userAlpha, "Raka", "raka@example.com")
        userRepo1.updateNotificationEnabled(userAlpha, true)
        userRepo1.updateThemePreference(userAlpha, ThemePreference.DARK)
        reminderRepo1.saveReminder(
            ReminderEntity(
                userId = userAlpha,
                reminderTime = "20:30",
                repeatDays = "MON,WED,FRI",
                isEnabled = true
            )
        )
        db1.close()

        val db2 = Room.databaseBuilder(context, LembaraDatabase::class.java, dbFile.absolutePath)
            .allowMainThreadQueries()
            .addMigrations(*DatabaseMigrations.ALL_MIGRATIONS)
            .build()

        val settings = db2.userSettingsDao().getSettings(userAlpha)
        val reminders = db2.reminderDao().observeReminders(userAlpha).first()

        assertNotNull(settings)
        assertTrue(settings?.notificationEnabled == true)
        assertEquals(ThemePreference.DARK, settings?.themePreference)
        assertEquals(1, reminders.size)
        assertEquals("20:30", reminders.first().reminderTime)

        db2.close()
        assertTrue(dbFile.delete())
    }
}
