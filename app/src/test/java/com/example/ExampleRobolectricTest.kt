package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.LembaraDatabase
import com.example.data.local.entity.Book
import com.example.data.local.entity.JournalEntry
import com.example.data.local.entity.LocalProfile
import com.example.data.local.entity.UserBook
import com.example.data.repository.LembaraRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    private lateinit var database: LembaraDatabase
    private lateinit var repository: LembaraRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, LembaraDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = LembaraRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun testAppName() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Lembara", appName)
    }

    @Test
    fun testWorkspaceIsolation() = runBlocking {
        val user1 = "uid_user_alpha"
        val user2 = "uid_user_beta"

        // Seed workspace 1
        repository.seedWorkspaceIfEmpty(user1, "User Alpha")
        // Seed workspace 2
        repository.seedWorkspaceIfEmpty(user2, "User Beta")

        val profile1 = repository.getProfile(user1).first()
        val profile2 = repository.getProfile(user2).first()

        assertEquals("User Alpha", profile1?.name)
        assertEquals("User Beta", profile2?.name)

        // Save custom journal for User 1 only
        val journal1 = JournalEntry(
            id = "j1",
            userId = user1,
            bookId = "lembara-book-1",
            title = "Catatan Khusus Alpha",
            content = "Hanya milik Alpha."
        )
        repository.saveJournal(journal1)

        val journals1 = repository.getPublishedJournals(user1).first()
        val journals2 = repository.getPublishedJournals(user2).first()

        assertTrue(journals1.any { it.title == "Catatan Khusus Alpha" })
        assertTrue(journals2.none { it.title == "Catatan Khusus Alpha" })
    }

    @Test
    fun testPreserveJournalsWhenBookRemovedFromUserCollection() = runBlocking {
        val user = "uid_user_gamma"
        val book = Book(
            id = "test-book-id",
            title = "Buku Uji",
            author = "Penulis Uji",
            totalPages = 200
        )
        repository.addBookToUserLibrary(user, book, status = "Sedang Dibaca", currentPage = 50)

        // Add journal entry for this book
        val journal = JournalEntry(
            id = "journal-preserve-test",
            userId = user,
            bookId = book.id,
            title = "Refleksi Tetap Abadi",
            content = "Catatan ini harus tetap ada meskipun buku diarsipkan/dihapus dari koleksi aktif."
        )
        repository.saveJournal(journal)

        // Remove book from user's collection
        repository.removeBookFromLibrary(user, book.id)

        // Verify book is removed from user's active library
        val userBooks = repository.getUserBooks(user).first()
        assertTrue(userBooks.none { it.book.id == book.id })

        // Verify journal entry is PRESERVED!
        val preservedJournal = repository.getJournalById("journal-preserve-test").first()
        assertNotNull(preservedJournal)
        assertEquals("Refleksi Tetap Abadi", preservedJournal?.title)
    }

    @Test
    fun testDraftAutoRecovery() = runBlocking {
        val user = "uid_user_delta"
        val draft = JournalEntry(
            id = "draft-1",
            userId = user,
            bookId = "lembara-book-1",
            title = "Draf Pemikiran Pagi",
            content = "Belum selesai ditulis...",
            isDraft = true
        )
        repository.saveJournal(draft)

        val recoveredDraft = repository.getLatestDraft(user).first()
        assertNotNull(recoveredDraft)
        assertEquals("Draf Pemikiran Pagi", recoveredDraft?.title)
        assertTrue(recoveredDraft?.isDraft == true)

        // When published
        val published = recoveredDraft!!.copy(isDraft = false)
        repository.saveJournal(published)
        repository.discardDrafts(user)

        val draftAfterPublish = repository.getLatestDraft(user).first()
        assertEquals(null, draftAfterPublish)
    }
}
