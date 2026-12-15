package com.example

import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.auth.AuthManager
import com.example.data.local.LembaraDatabase
import com.example.data.local.SessionManager
import com.example.data.local.entity.Book
import com.example.data.local.entity.JournalEntry
import com.example.data.local.entity.LocalProfile
import com.example.data.local.entity.UserBook
import com.example.data.repository.LembaraRepository
import com.example.ui.screens.AddBookDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.JournalEditorScreen
import com.example.ui.screens.JurnalScreen
import com.example.ui.screens.KoleksiScreen
import com.example.ui.screens.OnboardingTutorialScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.LembaraTheme
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.JournalViewModel
import com.example.ui.viewmodel.LembaraViewModelFactory
import com.example.ui.viewmodel.LibraryViewModel
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.QuoteViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: LembaraDatabase
    private lateinit var repository: LembaraRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, LembaraDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = LembaraRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    // -------------------------------------------------------------
    // BUILD, MANIFEST & LIFECYCLE TESTS
    // -------------------------------------------------------------

    @Test
    fun testAppNameAndManifestDeclaration() {
        val appName = context.getString(R.string.app_name)
        assertEquals("Lembara", appName)

        val packageInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_ACTIVITIES
        )
        val activities = packageInfo.activities?.map { it.name }.orEmpty()
        assertTrue(activities.any { it.endsWith("MainActivity") })
    }

    @Test
    fun testMainActivityLifecycleAndConfigurationRecreate() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        assertNotNull(activity)
        assertFalse(activity.isFinishing)

        // Simulate configuration change / screen rotation
        controller.recreate()
        val recreated = controller.get()
        assertNotNull(recreated)
        assertFalse(recreated.isFinishing)
        controller.pause().stop().destroy()
    }

    @Test
    fun testLembaraViewModelFactoryRetainsViewModelInstance() {
        val store = ViewModelStore()
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore: ViewModelStore = store
        }
        val factory = LembaraViewModelFactory {
            MainViewModel(AuthManager(context), SessionManager(context), repository)
        }
        val firstVm = ViewModelProvider(owner, factory)[MainViewModel::class.java]
        val secondVm = ViewModelProvider(owner, factory)[MainViewModel::class.java]
        assertSame(firstVm, secondVm)
        store.clear()
    }

    // -------------------------------------------------------------
    // NAVIGATION & BACKSTACK TESTS
    // -------------------------------------------------------------

    @Test
    fun testMainViewModelBackStackNavigationAndLogoutClear() = runBlocking {
        val vm = MainViewModel(AuthManager(context), SessionManager(context), repository)

        vm.navigateTab("beranda")
        vm.navigateScreen("book-detail", bookId = "lembara-book-1")
        vm.navigateScreen("journal-editor", journalId = null, presetBookId = "lembara-book-1")

        assertEquals("journal-editor", vm.uiState.value.currentScreen)

        vm.navigateBack()
        assertEquals("book-detail", vm.uiState.value.currentScreen)
        assertEquals("lembara-book-1", vm.uiState.value.selectedBookId)

        vm.navigateBack()
        assertEquals("beranda", vm.uiState.value.currentScreen)

        // Deep path from Jurnal -> JournalDetail -> JournalEditor -> Back -> Back
        vm.navigateTab("jurnal")
        vm.navigateToJournalDetail("j-123")
        assertEquals("journal-detail", vm.uiState.value.currentScreen)
        assertEquals("j-123", vm.uiState.value.selectedJournalId)

        vm.navigateScreen("journal-editor", journalId = "j-123", presetBookId = "lembara-book-1")
        assertEquals("journal-editor", vm.uiState.value.currentScreen)

        vm.navigateBack()
        assertEquals("journal-detail", vm.uiState.value.currentScreen)
        assertEquals("j-123", vm.uiState.value.selectedJournalId)

        vm.navigateBack()
        assertEquals("jurnal", vm.uiState.value.currentScreen)
    }

    // -------------------------------------------------------------
    // DATA CRUD & PERSISTENCE TESTS
    // -------------------------------------------------------------

    @Test
    fun testWorkspaceIsolation() = runBlocking {
        val user1 = "uid_user_alpha"
        val user2 = "uid_user_beta"

        repository.seedWorkspaceIfEmpty(user1, "User Alpha")
        repository.seedWorkspaceIfEmpty(user2, "User Beta")

        val profile1 = repository.getProfile(user1).first()
        val profile2 = repository.getProfile(user2).first()

        assertEquals("User Alpha", profile1?.name)
        assertEquals("User Beta", profile2?.name)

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

        val journal = JournalEntry(
            id = "journal-preserve-test",
            userId = user,
            bookId = book.id,
            title = "Refleksi Tetap Abadi",
            content = "Catatan ini harus tetap ada meskipun buku dihapus dari koleksi aktif."
        )
        repository.saveJournal(journal)

        repository.removeBookFromLibrary(user, book.id)

        val userBooks = repository.getUserBooks(user).first()
        assertTrue(userBooks.none { it.book.id == book.id })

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

        val published = recoveredDraft!!.copy(isDraft = false)
        repository.saveJournal(published)
        repository.discardDrafts(user)

        val draftAfterPublish = repository.getLatestDraft(user).first()
        assertEquals(null, draftAfterPublish)
    }

    @Test
    fun testBookDeduplicationOnManualAndPresetAdd() = runBlocking {
        val user = "uid_user_epsilon"
        val firstBook = Book(
            id = "custom-book-1",
            title = "Bumi Manusia",
            author = "Pramoedya Ananta Toer",
            totalPages = 535,
            category = "Umum"
        )
        repository.addBookToUserLibrary(user, firstBook, status = "Sedang Dibaca", currentPage = 120)

        val duplicateBook = Book(
            id = "lembara-book-5",
            title = "  bumi manusia ",
            author = "pramoedya ananta toer",
            totalPages = 535,
            year = "1980",
            publisher = "Lentera Dipantara",
            category = "Sastra Indonesia",
            isbn = "978-979-97312-3-4"
        )
        repository.addBookToUserLibrary(user, duplicateBook, status = "Sedang Dibaca", currentPage = 40)

        val catalog = database.bookDao().getAllBooksOnce()
        val userBooks = repository.getUserBooks(user).first()

        assertEquals(1, catalog.size)
        assertEquals(1, userBooks.size)
        assertEquals(120, userBooks.first().userBook.currentPage)
        assertEquals("Sastra Indonesia", userBooks.first().book.category)
        assertEquals("Lentera Dipantara", userBooks.first().book.publisher)
    }

    @Test
    fun testSyncAndDeduplicateDatabaseMergesDuplicatesAndUnifiesQuotes() = runBlocking {
        val user = "uid_user_zeta"

        val canonicalBook = Book(
            id = "lembara-book-1",
            title = "Filosofi Teras",
            author = "Henry Manampiring",
            totalPages = 320,
            category = "Filsafat Praktis",
            createdAt = 1000L
        )
        val duplicateBook = Book(
            id = "dup-filosofi-teras",
            title = "filosofi teras",
            author = "henry manampiring ",
            totalPages = 320,
            year = "2018",
            createdAt = 2000L
        )
        database.bookDao().insertBooks(listOf(canonicalBook, duplicateBook))
        database.userBookDao().insertUserBooks(
            listOf(
                UserBook(
                    id = "ub-1",
                    userId = user,
                    bookId = canonicalBook.id,
                    status = "Sedang Dibaca",
                    currentPage = 90,
                    updatedAt = 1000L
                ),
                UserBook(
                    id = "ub-2",
                    userId = user,
                    bookId = duplicateBook.id,
                    status = "Sedang Dibaca",
                    currentPage = 160,
                    updatedAt = 2000L
                )
            )
        )

        database.journalEntryDao().insertJournals(
            listOf(
                JournalEntry(
                    id = "j-legacy",
                    userId = user,
                    bookId = duplicateBook.id,
                    title = "Dikotomi Kendali",
                    entryType = "Refleksi",
                    content = "Fokus pada apa yang bisa kita kendalikan.",
                    updatedAt = 1000L
                ),
                JournalEntry(
                    id = "j-legacy-dup",
                    userId = user,
                    bookId = canonicalBook.id,
                    title = "dikotomi kendali",
                    entryType = "Catatan Bab",
                    page = "138",
                    content = "Fokus pada apa yang bisa kita kendalikan.",
                    updatedAt = 2000L
                ),
                JournalEntry(
                    id = "q-1",
                    userId = user,
                    bookId = duplicateBook.id,
                    title = "",
                    entryType = "Kutipan Menarik",
                    quoteText = "Bukan peristiwanya yang mengguncang kita.",
                    content = "Pengingat untuk tetap tenang.",
                    updatedAt = 1500L
                ),
                JournalEntry(
                    id = "q-dup",
                    userId = user,
                    bookId = canonicalBook.id,
                    title = "Kutipan",
                    entryType = "Kutipan",
                    page = "74",
                    quoteText = "bukan peristiwanya yang mengguncang kita.",
                    content = "Pengingat untuk tetap tenang.",
                    updatedAt = 2500L
                ),
                JournalEntry(
                    id = "draft-old",
                    userId = user,
                    bookId = canonicalBook.id,
                    title = "Draf Lama",
                    content = "Lama",
                    isDraft = true,
                    updatedAt = 1000L
                ),
                JournalEntry(
                    id = "draft-new",
                    userId = user,
                    bookId = canonicalBook.id,
                    title = "Draf Terbaru",
                    content = "Baru",
                    isDraft = true,
                    updatedAt = 5000L
                )
            )
        )

        repository.syncAndDeduplicateDatabase(user)

        val books = database.bookDao().getAllBooksOnce()
        val userBooks = repository.getUserBooks(user).first()
        val journals = repository.getPublishedJournals(user).first()
        val quotes = repository.getQuotes(user).first()
        val latestDraft = repository.getLatestDraft(user).first()

        assertEquals(1, books.size)
        assertEquals("lembara-book-1", books.first().id)
        assertEquals("2018", books.first().year)

        assertEquals(1, userBooks.size)
        assertEquals(160, userBooks.first().userBook.currentPage)

        assertEquals(2, journals.size)
        assertEquals(1, quotes.size)
        assertEquals("Kutipan", quotes.first().entryType)
        assertEquals("74", quotes.first().page)
        assertEquals("lembara-book-1", quotes.first().bookId)

        val catatanBab = journals.first { it.entryType == "Catatan Bab" }
        assertEquals("138", catatanBab.page)
        assertEquals("lembara-book-1", catatanBab.bookId)

        assertNotNull(latestDraft)
        assertEquals("Draf Terbaru", latestDraft?.title)
    }

    @Test
    fun testFullCrudAndFileBackedPersistenceAcrossRestart(): Unit = runBlocking {
        val dbFile = File(context.cacheDir, "lembara_persistence_test_${System.currentTimeMillis()}.db")
        val user = "uid_persist"

        val db1 = Room.databaseBuilder(context, LembaraDatabase::class.java, dbFile.absolutePath)
            .allowMainThreadQueries()
            .build()
        val repo1 = LembaraRepository(db1)

        // Create
        repo1.saveProfile(LocalProfile(userId = user, name = "Nadia Lestari", bio = "Pembaca fiksi"))
        val book = Book(id = "persist-book-1", title = "Perahu Kertas", author = "Dee Lestari", totalPages = 444)
        repo1.addBookToUserLibrary(user, book, status = "Sedang Dibaca", currentPage = 25)
        repo1.updateReadingProgress(user, book.id, newPage = 120, totalPages = 444)

        val journal = JournalEntry(
            id = "persist-j-1",
            userId = user,
            bookId = book.id,
            title = "Awal Mimpi Kugy",
            entryType = "Catatan Bab",
            chapter = "Bab 1",
            page = "18",
            content = "Cerita pembuka yang hangat."
        )
        repo1.saveJournal(journal)
        repo1.saveQuote(
            JournalEntry(
                id = "persist-q-1",
                userId = user,
                bookId = book.id,
                title = "Kutipan Uji",
                entryType = "Kutipan",
                quoteText = "Hati tak pernah memilih dengan sembarangan.",
                content = "Sangat puitis."
            )
        )

        // Update journal
        repo1.saveJournal(journal.copy(content = "Cerita pembuka yang hangat dan penuh imajinasi."))
        // Delete quote
        repo1.deleteQuote("persist-q-1")
        db1.close()

        // Reopen database from disk (simulating app restart)
        val db2 = Room.databaseBuilder(context, LembaraDatabase::class.java, dbFile.absolutePath)
            .allowMainThreadQueries()
            .build()
        val repo2 = LembaraRepository(db2)

        val loadedProfile = repo2.getProfile(user).first()
        val loadedBooks = repo2.getUserBooks(user).first()
        val loadedJournals = repo2.getPublishedJournals(user).first()
        val loadedQuotes = repo2.getQuotes(user).first()

        assertEquals("Nadia Lestari", loadedProfile?.name)
        assertEquals(1, loadedBooks.size)
        assertEquals(120, loadedBooks.first().userBook.currentPage)
        assertEquals(1, loadedJournals.size)
        assertEquals("Cerita pembuka yang hangat dan penuh imajinasi.", loadedJournals.first().content)
        assertTrue(loadedQuotes.isEmpty())

        db2.close()
        assertTrue(dbFile.delete())
    }

    @Test
    fun testSessionManagerGuestEmailAndThemePersistence() = runBlocking {
        val sessionManager = SessionManager(context)
        sessionManager.saveSession(
            userId = "guest_offline_workspace",
            userName = "Raka Pratama",
            userEmail = null,
            isOfflineGuest = true
        )
        sessionManager.saveThemeMode("DARK")

        val session = sessionManager.sessionFlow.first()
        assertEquals("guest_offline_workspace", session.userId)
        assertEquals("Raka Pratama", session.userName)
        assertEquals(null, session.userEmail)
        assertEquals("DARK", session.themeMode)
        assertTrue(session.isOfflineGuest)

        sessionManager.clearSession()
    }

    // -------------------------------------------------------------
    // COMPOSE UI TESTS
    // -------------------------------------------------------------

    @Test
    fun testAuthScreenTabSwitchAndFields() {
        val vm = AuthViewModel(AuthManager(context), SessionManager(context), repository)
        composeTestRule.setContent {
            LembaraTheme {
                AuthScreen(viewModel = vm, onAuthenticated = {})
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("submit_auth_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Masuk ke Lembara").assertIsDisplayed()
        composeTestRule.onNodeWithTag("guest_mode_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Lewati Autentikasi").assertIsDisplayed()

        composeTestRule.onNodeWithTag("tab_register").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("name_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_password_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("submit_auth_button").performScrollTo()
        composeTestRule.onNodeWithText("Buat Akun Baru").assertIsDisplayed()
    }

    @Test
    fun testAuthSkipOpensGuestNameDialogAndSavesUser() {
        val sessionManager = SessionManager(context)
        val vm = AuthViewModel(AuthManager(context), sessionManager, repository)
        var authenticated = false

        composeTestRule.setContent {
            LembaraTheme {
                AuthScreen(viewModel = vm, onAuthenticated = { authenticated = true })
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("guest_mode_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("guest_name_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_guest_name_button").assertIsNotEnabled()

        composeTestRule.onNodeWithTag("guest_name_input").performTextInput("Nadia Aksara")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_guest_name_button").assertIsEnabled()
        composeTestRule.onNodeWithTag("confirm_guest_name_button").performClick()

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            authenticated
        }

        val savedSession = runBlocking { sessionManager.sessionFlow.first() }
        assertEquals("Nadia Aksara", savedSession.userName)
        assertTrue(savedSession.isOfflineGuest)
        val savedUserId = savedSession.userId ?: ""
        assertTrue(savedUserId.isNotBlank())
        assertTrue(runBlocking { !repository.hasAnyUserBooks(savedUserId) })

        runBlocking { sessionManager.clearSession() }
    }

    @Test
    fun testAddBookDialogNumericValidationAndPersistence() {
        val user = "ui_test_library_user"
        val libraryVm = LibraryViewModel(repository, user)
        var dismissed = false

        composeTestRule.setContent {
            LembaraTheme {
                AddBookDialog(viewModel = libraryVm, onDismiss = { dismissed = true })
            }
        }
        composeTestRule.waitForIdle()

        // Switch to Input Manual tab
        composeTestRule.onNodeWithText("Input Manual").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("add_book_title_input").performScrollTo().performTextInput("Laskar Pelangi")
        composeTestRule.onNodeWithTag("add_book_author_input").performScrollTo().performTextInput("Andrea Hirata")

        // 0 pages should show validation error and keep Save disabled
        composeTestRule.onNodeWithTag("add_book_pages_input").performScrollTo().performTextInput("0")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Minimal 1 halaman").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_add_book_button").performScrollTo().assertIsNotEnabled()

        // Valid pages > 0 enables Save
        composeTestRule.onNodeWithTag("add_book_pages_input").performScrollTo().performTextReplacement("529")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_add_book_button").performScrollTo().assertIsEnabled()

        composeTestRule.onNodeWithTag("confirm_add_book_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertTrue(dismissed)
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            runBlocking { repository.getUserBooks(user).first().any { it.book.title == "Laskar Pelangi" } }
        }
        val books = runBlocking { repository.getUserBooks(user).first() }
        assertEquals(529, books.first { it.book.title == "Laskar Pelangi" }.book.totalPages)
    }

    @Test
    fun testJurnalScreenSearchTabsAndQuoteDeleteConfirmation() {
        val user = "ui_test_jurnal_user"
        runBlocking { repository.seedWorkspaceIfEmpty(user, "Pembaca UI") }

        val journalVm = JournalViewModel(repository, user)
        val quoteVm = QuoteViewModel(repository, user)

        composeTestRule.setContent {
            LembaraTheme {
                JurnalScreen(
                    journalViewModel = journalVm,
                    quoteViewModel = quoteVm,
                    onOpenEditor = { _, _ -> },
                    onOpenJournalDetail = {}
                )
            }
        }

        // Wait until seeded journals load
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithText("Belajar Memilah Hal yang Ada di Bawah Kendali")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Filter search query
        composeTestRule.onNodeWithTag("journal_search_input").performTextInput("STAR")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Latihan STAR untuk Meredam Emosi Sesaat").assertIsDisplayed()

        // Clear search and switch to Kutipan tab
        composeTestRule.onNodeWithTag("journal_search_input").performTextReplacement("")
        composeTestRule.onNodeWithTag("jurnal_tab_1").performClick()
        composeTestRule.waitForIdle()

        val initialQuotes = runBlocking { repository.getQuotes(user).first() }
        assertTrue(initialQuotes.isNotEmpty())
        val firstQuoteId = initialQuotes.first().id

        // Clicking delete shows confirmation dialog rather than deleting immediately
        composeTestRule.onNodeWithTag("delete_quote_$firstQuoteId").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Hapus Kutipan?").assertIsDisplayed()

        composeTestRule.onNodeWithTag("confirm_delete_quote_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            runBlocking { repository.getQuotes(user).first().size == initialQuotes.size - 1 }
        }
    }

    @Test
    fun testJournalEditorScreenSwitchesFormsAndSavesQuote() {
        val user = "ui_test_editor_user"
        runBlocking { repository.seedWorkspaceIfEmpty(user, "Editor UI") }

        val journalVm = JournalViewModel(repository, user)
        var navigatedBack = false

        composeTestRule.setContent {
            LembaraTheme {
                JournalEditorScreen(
                    journalId = null,
                    presetBookId = "lembara-book-1",
                    viewModel = journalVm,
                    onBack = { navigatedBack = true }
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithText("Filosofi Teras")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Default is Catatan Bab typing area
        composeTestRule.onNodeWithTag("journal_content_input").performScrollTo().assertIsDisplayed()

        // Switch to Kutipan form
        composeTestRule.onNodeWithText("Kutipan").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("journal_quote_input").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("journal_quote_input")
            .performScrollTo()
            .performTextInput("Kebahagiaan bergantung pada kualitas pikiran kita.")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("save_journal_button").assertIsEnabled()
        composeTestRule.onNodeWithTag("save_journal_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            runBlocking {
                repository.getQuotes(user).first().any {
                    it.quoteText == "Kebahagiaan bergantung pada kualitas pikiran kita."
                }
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            navigatedBack
        }
    }

    @Test
    fun testWelcomeScreenCtaAndLoginCallbacks() {
        var getStartedClicks = 0
        var loginClicks = 0

        composeTestRule.setContent {
            LembaraTheme {
                WelcomeScreen(
                    onGetStarted = { getStartedClicks++ },
                    onLogin = { loginClicks++ }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("welcome_title").assertIsDisplayed()
        composeTestRule.onNodeWithText("Catat & Pantau Bacaan").assertIsDisplayed()

        // Advance slide 0 -> 1 -> 2 -> finish
        composeTestRule.onNodeWithTag("welcome_get_started_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Jurnal & Kutipan").assertIsDisplayed()

        composeTestRule.onNodeWithTag("welcome_get_started_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Jejak Literasi Pribadi").assertIsDisplayed()

        composeTestRule.onNodeWithTag("welcome_get_started_button").performClick()
        composeTestRule.onNodeWithTag("welcome_login_button").performClick()

        assertEquals(1, getStartedClicks)
        assertEquals(1, loginClicks)
    }

    @Test
    fun testOnboardingTutorialFlowAddsFirstBookAndJournal() {
        val user = "ui_test_tutorial_user"
        runBlocking { repository.prepareWorkspaceForUser(user, "Nadia") }

        val libraryVm = LibraryViewModel(repository, user)
        val journalVm = JournalViewModel(repository, user)
        var finished = false

        composeTestRule.setContent {
            LembaraTheme {
                OnboardingTutorialScreen(
                    userName = "Nadia",
                    libraryViewModel = libraryVm,
                    journalViewModel = journalVm,
                    onTutorialFinished = { finished = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Step 1: Pick preset book
        composeTestRule.onNodeWithTag("tutorial_step1_title").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tutorial_pick_lembara-book-1").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Step 2: Write first journal
        composeTestRule.onNodeWithTag("tutorial_step2_title").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tutorial_journal_title_input").performTextInput("Kesan Pertama")
        composeTestRule.onNodeWithTag("tutorial_journal_content_input").performTextInput("Membaca bab awal terasa sangat menenangkan.")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("tutorial_finish_button").performScrollTo().assertIsEnabled()
        composeTestRule.onNodeWithTag("tutorial_finish_button").performClick()

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            finished
        }

        val books = runBlocking { repository.getUserBooks(user).first() }
        val journals = runBlocking { repository.getPublishedJournals(user).first() }
        assertTrue(books.any { it.book.id == "lembara-book-1" })
        assertTrue(journals.any { it.title == "Kesan Pertama" })
    }

    @Test
    fun testProfileScreenDisplaysAppInfoSection() {
        val user = "ui_test_profile_user"
        val mainVm = MainViewModel(AuthManager(context), SessionManager(context), repository)
        val session = com.example.data.local.UserSession(
            userId = user,
            userName = "Raka",
            userEmail = null,
            isOfflineGuest = true
        )
        val profile = LocalProfile(userId = user, name = "Raka", bio = "Pecinta buku")

        composeTestRule.setContent {
            LembaraTheme {
                ProfileScreen(
                    profile = profile,
                    session = session,
                    mainViewModel = mainVm,
                    onSaveProfile = {},
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("profile_app_info_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Informasi Aplikasi").assertIsDisplayed()
    }

    @Test
    fun testKoleksiScreenTogglesBetweenListAndGridView() {
        runBlocking<Unit> {
            val book1 = Book(id = "lib_b1", title = "Laskar Pelangi", author = "Andrea Hirata", totalPages = 320, category = "Fiksi")
            val book2 = Book(id = "lib_b2", title = "Filosofi Teras", author = "Henry Manampiring", totalPages = 280, category = "Filsafat")
            database.bookDao().insertBooks(listOf(book1, book2))
            database.userBookDao().insertUserBooks(
                listOf(
                    UserBook(id = "ub_1", userId = "user_grid", bookId = "lib_b1", status = "Sedang Dibaca", currentPage = 100),
                    UserBook(id = "ub_2", userId = "user_grid", bookId = "lib_b2", status = "Selesai", currentPage = 280)
                )
            )
        }

        val libraryVm = LibraryViewModel(repository, "user_grid")

        composeTestRule.setContent {
            LembaraTheme {
                KoleksiScreen(
                    viewModel = libraryVm,
                    onOpenBookDetail = {}
                )
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            libraryVm.uiState.value.books.size == 2
        }

        assertFalse(libraryVm.uiState.value.isGridView)
        composeTestRule.onNodeWithTag("book_card_lib_b1").assertIsDisplayed()

        composeTestRule.onNodeWithTag("library_grid_view_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(libraryVm.uiState.value.isGridView)
        composeTestRule.onNodeWithTag("book_card_lib_b1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("book_card_lib_b2").assertIsDisplayed()

        composeTestRule.onNodeWithTag("library_list_view_button").performClick()
        composeTestRule.waitForIdle()
        assertFalse(libraryVm.uiState.value.isGridView)
        composeTestRule.onNodeWithTag("book_card_lib_b1").assertIsDisplayed()
    }

    @Test
    fun testJurnalAndKutipanTabsToggleListAndGridIndependently() {
        runBlocking<Unit> {
            val book = Book(id = "jq_b1", title = "Laut Bercerita", author = "Leila S. Chudori", totalPages = 379, category = "Fiksi")
            database.bookDao().insertBooks(listOf(book))
            database.userBookDao().insertUserBooks(
                listOf(UserBook(id = "jq_ub1", userId = "user_jq", bookId = "jq_b1", status = "Sedang Dibaca", currentPage = 90))
            )
            database.journalEntryDao().insertJournals(
                listOf(
                    JournalEntry(
                        id = "j_grid_1",
                        userId = "user_jq",
                        bookId = "jq_b1",
                        entryType = "Catatan Bab",
                        title = "Refleksi Awal",
                        content = "Catatan penting mengenai alur pembuka.",
                        chapter = "Bab 1",
                        page = "12"
                    ),
                    JournalEntry(
                        id = "q_grid_1",
                        userId = "user_jq",
                        bookId = "jq_b1",
                        entryType = "Kutipan",
                        title = "Kutipan Buku",
                        content = "Makna mendalam tentang ingatan.",
                        quoteText = "Jangan pernah menyerah pada sunyi.",
                        page = "45"
                    )
                )
            )
        }

        val journalVm = JournalViewModel(repository, "user_jq")
        val quoteVm = QuoteViewModel(repository, "user_jq")

        composeTestRule.setContent {
            LembaraTheme {
                JurnalScreen(
                    journalViewModel = journalVm,
                    quoteViewModel = quoteVm,
                    onOpenEditor = { _, _ -> },
                    onOpenJournalDetail = {}
                )
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            journalVm.uiState.value.journals.isNotEmpty() && quoteVm.uiState.value.quotes.isNotEmpty()
        }

        // Tab 0: Catatan Jurnal List <-> Grid
        assertFalse(journalVm.uiState.value.isGridView)
        composeTestRule.onNodeWithTag("journal_item_j_grid_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("journal_grid_view_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(journalVm.uiState.value.isGridView)
        assertFalse(quoteVm.uiState.value.isGridView)
        composeTestRule.onNodeWithTag("journal_item_j_grid_1").assertIsDisplayed()

        // Switch to Tab 1: Kutipan List <-> Grid independently
        composeTestRule.onNodeWithTag("jurnal_tab_1").performClick()
        composeTestRule.waitForIdle()
        assertFalse(quoteVm.uiState.value.isGridView)
        composeTestRule.onNodeWithTag("quote_card_q_grid_1").assertIsDisplayed()

        composeTestRule.onNodeWithTag("quote_grid_view_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(quoteVm.uiState.value.isGridView)
        assertTrue(journalVm.uiState.value.isGridView)
        composeTestRule.onNodeWithTag("quote_card_q_grid_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("delete_quote_q_grid_1").assertIsDisplayed()

        composeTestRule.onNodeWithTag("quote_list_view_button").performClick()
        composeTestRule.waitForIdle()
        assertFalse(quoteVm.uiState.value.isGridView)
        assertTrue(journalVm.uiState.value.isGridView)
    }
}
