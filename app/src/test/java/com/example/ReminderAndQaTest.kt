package com.example

import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.lifecycle.ViewModelProvider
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
import com.example.domain.model.ReadingStatus
import com.example.notifications.ReminderNotificationHelper
import com.example.notifications.ReminderTimeCalculator
import com.example.notifications.ReminderWeekday
import com.example.presentation.bookform.BookFormViewModel
import com.example.presentation.common.SessionViewModel
import com.example.presentation.profile.ProfileViewModel
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.ChipGroup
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = TestLembaraApplication::class)
class ReminderAndQaTest {

    private lateinit var context: Context
    private lateinit var database: LembaraDatabase
    private lateinit var sessionPreferences: SessionPreferences
    private lateinit var userRepository: UserRepository
    private lateinit var authRepository: AuthRepository
    private lateinit var bookRepository: BookRepository
    private lateinit var journalRepository: JournalRepository
    private lateinit var readingSessionRepository: ReadingSessionRepository
    private lateinit var reminderRepository: ReminderRepository
    private lateinit var reminderScheduler: RecordingReadingReminderScheduler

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
                uid = "uid_tari@lembara.id",
                email = "tari@lembara.id",
                displayName = "Tari"
            )
        }
        authRepository = AuthRepository(
            gateway,
            sessionPreferences,
            userRepository
        )
        bookRepository = BookRepository(database.bookDao())
        journalRepository = JournalRepository(database.journalEntryDao())
        readingSessionRepository = ReadingSessionRepository(
            database = database,
            readingSessionDao = database.readingSessionDao(),
            bookDao = database.bookDao()
        )
        reminderRepository = ReminderRepository(database.reminderDao())
        reminderScheduler = RecordingReadingReminderScheduler()
        runBlocking {
            authRepository.signInWithGoogleIdToken("fake_token_tari")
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
    fun reminderTimeCalculator_computesFutureAndWeekdayRolloverAccurately() {
        val tz = TimeZone.getTimeZone("Asia/Jakarta")
        // Monday, Dec 14, 2026 at 10:00 WIB
        val mondayMorning = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 14, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        // Same-day evening reminder 20:30 on MON,WED -> triggers Monday 20:30
        val sameDayTrigger = ReminderTimeCalculator.computeNextTriggerMillis(
            reminderTime = "20:30",
            repeatDaysCsv = "MON,WED",
            nowMillis = mondayMorning,
            timeZone = tz
        )
        assertNotNull(sameDayTrigger)
        val sameDayCal = Calendar.getInstance(tz).apply { timeInMillis = sameDayTrigger!! }
        assertEquals(Calendar.MONDAY, sameDayCal.get(Calendar.DAY_OF_WEEK))
        assertEquals(14, sameDayCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(20, sameDayCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, sameDayCal.get(Calendar.MINUTE))

        // Past time 08:00 on Monday with MON,WED -> skips today and picks Wednesday Dec 16 at 08:00
        val nextDayTrigger = ReminderTimeCalculator.computeNextTriggerMillis(
            reminderTime = "08:00",
            repeatDaysCsv = "MON,WED",
            nowMillis = mondayMorning,
            timeZone = tz
        )
        assertNotNull(nextDayTrigger)
        val nextDayCal = Calendar.getInstance(tz).apply { timeInMillis = nextDayTrigger!! }
        assertEquals(Calendar.WEDNESDAY, nextDayCal.get(Calendar.DAY_OF_WEEK))
        assertEquals(16, nextDayCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(8, nextDayCal.get(Calendar.HOUR_OF_DAY))

        // Invalid inputs return null
        assertNull(ReminderTimeCalculator.computeNextTriggerMillis("25:00", "MON", mondayMorning, tz))
        assertNull(ReminderTimeCalculator.computeNextTriggerMillis("20:00", "", mondayMorning, tz))
        assertEquals("Setiap hari", ReminderWeekday.formatRepeatDaysSummary("MON,TUE,WED,THU,FRI,SAT,SUN"))
        assertEquals("Sen, Rab", ReminderWeekday.formatRepeatDaysSummary("WED,MON"))
    }

    @Test
    fun profileViewModel_reminderCrudToggleAndSchedulerSync() = runBlocking {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val profileVm = ProfileViewModel(
            authRepository = authRepository,
            userRepository = userRepository,
            bookRepository = bookRepository,
            journalRepository = journalRepository,
            readingSessionRepository = readingSessionRepository,
            reminderRepository = reminderRepository,
            reminderScheduler = reminderScheduler
        )
        val job = launch { profileVm.uiState.collect {} }
        waitUntilSuspend { !profileVm.uiState.value.isLoading }

        // Save reminder while notifications are disabled -> persisted, not scheduled yet
        profileVm.saveReminder(existingId = 0L, reminderTime = "21:15", repeatDaysCsv = "MON,FRI")
        waitUntilSuspend { profileVm.uiState.value.reminders.size == 1 }
        assertTrue(reminderScheduler.scheduledReminders.isEmpty())

        // Enable notifications -> syncs reminders to scheduler
        profileVm.setNotificationsEnabled(true)
        waitUntilSuspend {
            profileVm.uiState.value.notificationEnabled && reminderScheduler.syncCalls.isNotEmpty()
        }
        val lastSync = reminderScheduler.syncCalls.last()
        assertTrue(lastSync.second)
        assertEquals(1, lastSync.third.size)

        // Toggle reminder off -> cancels unique work
        val savedReminder = profileVm.uiState.value.reminders.first()
        profileVm.toggleReminderItem(savedReminder, false)
        waitUntilSuspend {
            profileVm.uiState.value.reminders.first().isEnabled == false &&
                reminderScheduler.cancelledIds.contains(savedReminder.id)
        }

        // Delete reminder -> removed from DB and cancelled
        profileVm.deleteReminder(savedReminder)
        waitUntilSuspend { profileVm.uiState.value.reminders.isEmpty() }

        // Disable master notification toggle -> syncs disabled state
        profileVm.setNotificationsEnabled(false)
        waitUntilSuspend { !profileVm.uiState.value.notificationEnabled }
        assertFalse(reminderScheduler.syncCalls.last().second)

        job.cancel()
    }

    @Test
    fun reminderNotificationHelper_createsNotificationChannel() {
        ReminderNotificationHelper.ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = manager.getNotificationChannel(ReminderNotificationHelper.CHANNEL_ID)
            assertNotNull(channel)
            assertEquals(NotificationManager.IMPORTANCE_DEFAULT, channel.importance)
        }
    }

    @Test
    fun mainActivity_preservesCollectionFilterAcrossRotationAndCancelsRemindersOnLogout() {
        val app = ApplicationProvider.getApplicationContext<TestLembaraApplication>()
        app.fakeAuthGateway.seedActiveUser(null)
        app.fakeAuthGateway.nextFailure = null
        app.fakeAuthGateway.nextUser = AuthUser(
            uid = "uid_tari@lembara.id",
            email = "tari@lembara.id",
            displayName = "Tari"
        )
        app.fakeGoogleSignInClient.reset()
        app.fakeGoogleSignInClient.nextInteractiveResult = GoogleSignInResult.Success("token_tari")
        app.fakeReminderScheduler.reset()
        runBlocking { app.sessionPreferences.clearSession() }

        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        ShadowLooper.idleMainLooper()

        val navHost = activity.supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHost.navController

        // Sign in with Google
        activity.findViewById<MaterialButton>(R.id.btn_google_sign_in).performClick()

        waitUntil { navController.currentDestination?.id == R.id.homeFragment }
        waitUntil { app.fakeReminderScheduler.syncCalls.isNotEmpty() }

        // Seed 2 books with different statuses directly into app database
        runBlocking {
            val formVm = BookFormViewModel(app.authRepository, app.bookRepository)
            formVm.setSelectedStatus(ReadingStatus.CURRENTLY_READING)
            formVm.saveBook("Laut Bercerita", "Leila S. Chudori", "KPG", "379", "120", "")
            waitUntilSuspend { formVm.uiState.value.savedBookId != null }

            val formVm2 = BookFormViewModel(app.authRepository, app.bookRepository)
            formVm2.setSelectedStatus(ReadingStatus.COMPLETED)
            formVm2.saveBook("Pulang", "Leila S. Chudori", "KPG", "462", "462", "")
            waitUntilSuspend { formVm2.uiState.value.savedBookId != null }
        }

        // Go to Koleksi and select COMPLETED filter
        val bottomNav = activity.findViewById<BottomNavigationView>(R.id.bottom_navigation)
        bottomNav.selectedItemId = R.id.collectionFragment
        waitUntil {
            navController.currentDestination?.id == R.id.collectionFragment &&
                (activity.findViewById<RecyclerView>(R.id.rv_collection_books)?.adapter?.itemCount ?: 0) == 2
        }

        activity.findViewById<ChipGroup>(R.id.chip_group_collection_status).check(R.id.chip_status_completed)
        waitUntil {
            (activity.findViewById<RecyclerView>(R.id.rv_collection_books)?.adapter?.itemCount ?: 0) == 1
        }

        // Simulate configuration change / rotation
        controller.recreate()
        val recreatedActivity = controller.get()
        ShadowLooper.idleMainLooper()

        val recreatedNavHost = recreatedActivity.supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        waitUntil {
            recreatedNavHost.navController.currentDestination?.id == R.id.collectionFragment &&
                recreatedActivity.findViewById<ChipGroup>(R.id.chip_group_collection_status)
                    ?.checkedChipId == R.id.chip_status_completed &&
                (recreatedActivity.findViewById<RecyclerView>(R.id.rv_collection_books)?.adapter?.itemCount ?: 0) == 1
        }

        // Logout -> cancels all scheduled reminders
        val cancelsBefore = app.fakeReminderScheduler.cancelAllCount
        val sessionVm = ViewModelProvider(recreatedActivity)[SessionViewModel::class.java]
        sessionVm.logout()

        waitUntil {
            recreatedNavHost.navController.currentDestination?.id == R.id.loginFragment &&
                app.fakeReminderScheduler.cancelAllCount > cancelsBefore
        }

        controller.pause().stop().destroy()
    }
}
