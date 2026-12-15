package com.example

import android.content.Context
import android.view.View
import android.widget.TextView
import androidx.navigation.fragment.NavHostFragment
import androidx.recyclerview.widget.RecyclerView
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.database.LembaraDatabase
import com.example.data.local.datastore.SessionPreferences
import com.example.data.remote.AuthUser
import com.example.data.remote.GoogleSignInResult
import com.example.data.repository.AuthRepository
import com.example.data.repository.BookRepository
import com.example.data.repository.JournalRepository
import com.example.data.repository.ReadingSessionRepository
import com.example.data.repository.ReminderRepository
import com.example.data.repository.UserRepository
import com.example.domain.model.JournalEntryType
import com.example.domain.model.ReadingStatus
import com.example.domain.model.ThemePreference
import com.example.presentation.bookdetail.BookDetailUiState
import com.example.presentation.bookdetail.BookDetailViewModel
import com.example.presentation.bookform.BookFormViewModel
import com.example.presentation.calendar.CalendarViewModel
import com.example.presentation.collection.CollectionUiState
import com.example.presentation.collection.CollectionViewModel
import com.example.presentation.journal.JournalFilterOption
import com.example.presentation.journal.JournalListUiState
import com.example.presentation.journal.JournalViewModel
import com.example.presentation.journaldetail.JournalDetailViewModel
import com.example.presentation.journaleditor.JournalEditorViewModel
import com.example.presentation.profile.ProfileViewModel
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.util.Calendar

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = TestLembaraApplication::class)
class CoreFeaturesRobolectricTest {

    private lateinit var context: Context
    private lateinit var database: LembaraDatabase
    private lateinit var sessionPreferences: SessionPreferences
    private lateinit var userRepository: UserRepository
    private lateinit var authRepository: AuthRepository
    private lateinit var bookRepository: BookRepository
    private lateinit var journalRepository: JournalRepository
    private lateinit var readingSessionRepository: ReadingSessionRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, LembaraDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        sessionPreferences = SessionPreferences(context)
        runBlocking { sessionPreferences.clearSession() }
        userRepository = UserRepository(
            database.userProfileDao(),
            database.userSettingsDao(),
            database.categoryDao()
        )
        val gateway = FakeAuthGateway(configured = true).apply {
            nextUser = AuthUser(
                uid = "uid_nadia@lembara.id",
                email = "nadia@lembara.id",
                displayName = "Nadia"
            )
        }
        authRepository = AuthRepository(gateway, sessionPreferences, userRepository)
        bookRepository = BookRepository(database.bookDao())
        journalRepository = JournalRepository(database.journalEntryDao())
        readingSessionRepository = ReadingSessionRepository(
            database = database,
            readingSessionDao = database.readingSessionDao(),
            bookDao = database.bookDao()
        )
        runBlocking {
            authRepository.signInWithGoogleIdToken("fake_token_nadia")
        }
    }

    @After
    fun tearDown() {
        runBlocking { sessionPreferences.clearSession() }
        database.close()
        Dispatchers.resetMain()
    }

    private fun waitUntil(timeoutMs: Long = 5_000L, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            ShadowLooper.idleMainLooper()
            if (condition()) return
            Thread.sleep(25)
        }
        ShadowLooper.idleMainLooper()
        assertTrue("Timed out waiting for condition", condition())
    }

    private suspend fun waitUntilSuspend(timeoutMs: Long = 5_000L, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            ShadowLooper.idleMainLooper()
            if (condition()) return
            delay(25)
        }
        ShadowLooper.idleMainLooper()
        assertTrue("Timed out waiting for condition", condition())
    }

    @Test
    fun collectionAndBookForm_crudSearchAndFilterWorkEndToEnd() = runBlocking {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val collectionVm = CollectionViewModel(authRepository, bookRepository)
        val job = launch { collectionVm.uiState.collect {} }

        waitUntilSuspend { collectionVm.uiState.value is CollectionUiState.EmptyLibrary }

        val formVm = BookFormViewModel(authRepository, bookRepository)
        formVm.setSelectedStatus(ReadingStatus.CURRENTLY_READING)
        formVm.saveBook(
            title = "Negeri 5 Menara",
            author = "Ahmad Fuadi",
            publisher = "Gramedia",
            totalPagesText = "423",
            currentPageText = "80",
            description = "Kisah persahabatan di pondok."
        )
        waitUntilSuspend { formVm.uiState.value.savedBookId != null }

        waitUntilSuspend {
            val state = collectionVm.uiState.value
            state is CollectionUiState.Content && state.books.size == 1
        }

        // Filter mismatch triggers NoSearchResults
        collectionVm.updateSearchQuery("TidakAdaBukuIni")
        waitUntilSuspend { collectionVm.uiState.value is CollectionUiState.NoSearchResults }

        // Clear query and filter by COMPLETED (should be NoSearchResults)
        collectionVm.updateSearchQuery("")
        collectionVm.selectStatusFilter(ReadingStatus.COMPLETED)
        waitUntilSuspend { collectionVm.uiState.value is CollectionUiState.NoSearchResults }

        // Reset filter to all
        collectionVm.selectStatusFilter(null)
        waitUntilSuspend {
            val state = collectionVm.uiState.value
            state is CollectionUiState.Content && state.books.first().title == "Negeri 5 Menara"
        }

        job.cancel()
    }

    @Test
    fun bookDetail_logsProgressAndReadingSessionAndUpdatesStats() = runBlocking {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val formVm = BookFormViewModel(authRepository, bookRepository)
        formVm.saveBook("Filosofi Teras", "Henry Manampiring", "Kompas", "300", "0", "")
        waitUntilSuspend { formVm.uiState.value.savedBookId != null }
        val bookId = formVm.uiState.value.savedBookId!!

        val detailVm = BookDetailViewModel(
            bookId = bookId,
            authRepository = authRepository,
            bookRepository = bookRepository,
            readingSessionRepository = readingSessionRepository,
            journalRepository = journalRepository
        )
        val detailJob = launch { detailVm.uiState.collect {} }

        waitUntilSuspend { detailVm.uiState.value is BookDetailUiState.Content }
        detailVm.recordReadingProgress(newCurrentPage = 300, durationMinutes = 45)

        waitUntilSuspend {
            val state = detailVm.uiState.value as? BookDetailUiState.Content
            state != null &&
                state.details.book.currentPage == 300 &&
                state.details.book.readingStatus == ReadingStatus.COMPLETED &&
                state.sessionItems.size == 1 &&
                state.sessionItems.first().session.pagesRead == 300
        }

        val profileVm = ProfileViewModel(
            authRepository = authRepository,
            userRepository = userRepository,
            bookRepository = bookRepository,
            journalRepository = journalRepository,
            readingSessionRepository = readingSessionRepository,
            reminderRepository = ReminderRepository(database.reminderDao()),
            reminderScheduler = RecordingReadingReminderScheduler()
        )
        val profileJob = launch { profileVm.uiState.collect {} }
        waitUntilSuspend { profileVm.uiState.value.stats.completedBooksCount == 1 }

        val stats = profileVm.uiState.value.stats
        assertEquals(300, stats.totalPagesRead)
        assertEquals(1, stats.readingStreak.totalSessions)
        assertTrue(stats.achievements.first { it.id == "lembar_pertama" }.isUnlocked)

        detailJob.cancel()
        profileJob.cancel()
    }

    @Test
    fun journalAndCalendar_createFilterFavoriteAndDateRangeQueryWork() = runBlocking {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val journalVm = JournalViewModel(authRepository, journalRepository)
        val journalJob = launch { journalVm.uiState.collect {} }
        waitUntilSuspend { journalVm.uiState.value is JournalListUiState.EmptyAll }

        val calDayOne = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 10, 14, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val editorVm = JournalEditorViewModel(authRepository, journalRepository, bookRepository)
        editorVm.initialize(journalId = -1L, presetBookId = -1L)
        waitUntilSuspend { !editorVm.uiState.value.isLoading }

        editorVm.setEntryType(JournalEntryType.FAVORITE_QUOTE)
        editorVm.setJournalDate(calDayOne)
        editorVm.setFavorite(true)
        editorVm.saveJournal(
            title = "Kutipan Senja",
            chapter = "Bab 2",
            pageText = "44",
            quoteText = "Membaca membuka cakrawala.",
            content = "Catatan penting hari itu."
        )
        waitUntilSuspend { editorVm.uiState.value.savedJournalId != null }
        val savedJournalId = editorVm.uiState.value.savedJournalId!!

        waitUntilSuspend {
            val state = journalVm.uiState.value
            state is JournalListUiState.Content && state.journals.size == 1
        }

        journalVm.selectFilter(JournalFilterOption.FAVORITES)
        waitUntilSuspend {
            val state = journalVm.uiState.value
            state is JournalListUiState.Content && state.journals.size == 1
        }

        val calendarVm = CalendarViewModel(authRepository, readingSessionRepository, journalRepository)
        val calendarJob = launch { calendarVm.uiState.collect {} }

        // Select Dec 10, 2026 -> expects 1 journal
        calendarVm.selectDate(2026, Calendar.DECEMBER, 10)
        waitUntilSuspend { calendarVm.uiState.value.journals.size == 1 }

        // Select Dec 11, 2026 -> strictly empty, no fabricated data
        calendarVm.selectDate(2026, Calendar.DECEMBER, 11)
        waitUntilSuspend { calendarVm.uiState.value.journals.isEmpty() && calendarVm.uiState.value.sessions.isEmpty() }

        // Delete journal
        val detailVm = JournalDetailViewModel(savedJournalId, authRepository, journalRepository)
        detailVm.deleteJournal()
        waitUntilSuspend { detailVm.deletedEvent.value }

        waitUntilSuspend { journalVm.uiState.value is JournalListUiState.EmptyAll }

        journalJob.cancel()
        calendarJob.cancel()
    }

    @Test
    fun profileViewModel_updatesNameAndThemePreference() = runBlocking {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val profileVm = ProfileViewModel(
            authRepository = authRepository,
            userRepository = userRepository,
            bookRepository = bookRepository,
            journalRepository = journalRepository,
            readingSessionRepository = readingSessionRepository,
            reminderRepository = ReminderRepository(database.reminderDao()),
            reminderScheduler = RecordingReadingReminderScheduler()
        )
        val job = launch { profileVm.uiState.collect {} }
        waitUntilSuspend { !profileVm.uiState.value.isLoading }

        profileVm.updateDisplayName("Nadia Pustakawan")
        profileVm.updateThemePreference(ThemePreference.DARK)

        waitUntilSuspend {
            profileVm.uiState.value.displayName == "Nadia Pustakawan" &&
                profileVm.uiState.value.themePreference == ThemePreference.DARK
        }
        assertEquals(ThemePreference.DARK, sessionPreferences.sessionFlow.first().themePreference)
        job.cancel()
    }

    @Test
    fun mainActivity_uiFlowAddsBookAndNavigatesBetweenDestinations() {
        val app = ApplicationProvider.getApplicationContext<TestLembaraApplication>()
        app.fakeAuthGateway.seedActiveUser(null)
        app.fakeAuthGateway.nextFailure = null
        app.fakeAuthGateway.nextUser = AuthUser(
            uid = "uid_raka@lembara.id",
            email = "raka@lembara.id",
            displayName = "raka"
        )
        app.fakeGoogleSignInClient.reset()
        app.fakeGoogleSignInClient.nextInteractiveResult = GoogleSignInResult.Success("token_raka")
        runBlocking { app.sessionPreferences.clearSession() }

        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        ShadowLooper.idleMainLooper()

        val navHost = activity.supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHost.navController
        val bottomNav = activity.findViewById<BottomNavigationView>(R.id.bottom_navigation)
        val fab = activity.findViewById<FloatingActionButton>(R.id.fab_quick_action)

        // Sign in with Google
        activity.findViewById<MaterialButton>(R.id.btn_google_sign_in).performClick()

        waitUntil { navController.currentDestination?.id == R.id.homeFragment }
        assertTrue(
            activity.findViewById<TextView>(R.id.tv_home_greeting).text.toString().contains("raka")
        )

        // Navigate to Koleksi tab and verify FAB opens BookFormFragment
        bottomNav.selectedItemId = R.id.collectionFragment
        waitUntil { navController.currentDestination?.id == R.id.collectionFragment }
        assertEquals(View.VISIBLE, fab.visibility)
        fab.performClick()

        waitUntil { navController.currentDestination?.id == R.id.bookFormFragment }
        assertEquals(View.GONE, bottomNav.visibility)

        // Create a book via UI and verify backstack pops to Collection with 1 RecyclerView item
        activity.findViewById<TextInputEditText>(R.id.et_book_title).setText("Perahu Kertas")
        activity.findViewById<TextInputEditText>(R.id.et_book_author).setText("Dee Lestari")
        activity.findViewById<TextInputEditText>(R.id.et_book_total_pages).setText("444")
        activity.findViewById<TextInputEditText>(R.id.et_book_current_page).setText("45")
        activity.findViewById<MaterialButton>(R.id.btn_save_book).performClick()

        waitUntil {
            navController.currentDestination?.id == R.id.collectionFragment &&
                (activity.findViewById<RecyclerView>(R.id.rv_collection_books)?.adapter?.itemCount ?: 0) == 1
        }

        // Navigate to Journal tab -> open ReadingCalendarFragment
        bottomNav.selectedItemId = R.id.journalFragment
        waitUntil { navController.currentDestination?.id == R.id.journalFragment }
        activity.findViewById<MaterialButton>(R.id.btn_journal_calendar).performClick()
        waitUntil { navController.currentDestination?.id == R.id.readingCalendarFragment }
        assertFalse(activity.isFinishing)

        controller.pause().stop().destroy()
    }
}
