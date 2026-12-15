package com.example

import android.content.Context
import android.view.View
import android.widget.TextView
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.NavHostFragment
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.database.LembaraDatabase
import com.example.data.local.datastore.SessionPreferences
import com.example.data.local.entity.ReminderEntity
import com.example.data.remote.AuthErrorType
import com.example.data.remote.AuthGateway
import com.example.data.remote.AuthGatewayResult
import com.example.data.remote.AuthUser
import com.example.data.remote.GoogleSignInClient
import com.example.data.remote.GoogleSignInResult
import com.example.data.repository.AuthRepository
import com.example.data.repository.UserRepository
import com.example.notifications.ReadingReminderScheduler
import com.example.presentation.auth.AuthViewModel
import com.example.presentation.common.SessionViewModel
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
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

class FakeAuthGateway(
    private var configured: Boolean = true
) : AuthGateway {

    private var activeUser: AuthUser? = null
    var nextUser: AuthUser = AuthUser(
        uid = "uid_raka@lembara.id",
        email = "raka@lembara.id",
        displayName = "raka"
    )
    var nextFailure: AuthGatewayResult.Failure? = null

    fun seedActiveUser(user: AuthUser?) {
        activeUser = user
    }

    override fun isConfigured(): Boolean = configured

    override fun currentUser(): AuthUser? = activeUser

    override suspend fun signInWithGoogleIdToken(idToken: String): AuthGatewayResult {
        if (!configured) {
            return AuthGatewayResult.Failure(
                AuthErrorType.NOT_CONFIGURED,
                "Konfigurasi Firebase belum aktif."
            )
        }
        nextFailure?.let { return it }
        val user = nextUser
        activeUser = user
        return AuthGatewayResult.Success(user)
    }

    override suspend fun logout() {
        activeUser = null
    }
}

class FakeGoogleSignInClient : GoogleSignInClient {
    var nextAutoResult: GoogleSignInResult = GoogleSignInResult.NoCredential
    var nextInteractiveResult: GoogleSignInResult = GoogleSignInResult.Success("fake_google_id_token")
    var clearCredentialCount = 0
        private set

    override suspend fun attemptAutoSignIn(context: Context): GoogleSignInResult = nextAutoResult

    override suspend fun signInInteractive(context: Context): GoogleSignInResult = nextInteractiveResult

    override suspend fun clearCredentialState(context: Context) {
        clearCredentialCount++
    }

    fun reset() {
        nextAutoResult = GoogleSignInResult.NoCredential
        nextInteractiveResult = GoogleSignInResult.Success("fake_google_id_token")
        clearCredentialCount = 0
    }
}

class RecordingReadingReminderScheduler : ReadingReminderScheduler {
    val scheduledReminders = mutableListOf<Pair<String, ReminderEntity>>()
    val cancelledIds = mutableListOf<Long>()
    val syncCalls = mutableListOf<Triple<String, Boolean, List<ReminderEntity>>>()
    var cancelAllCount = 0
        private set

    override fun scheduleReminder(userId: String, reminder: ReminderEntity) {
        scheduledReminders.add(userId to reminder)
    }

    override fun cancelReminder(reminderId: Long) {
        cancelledIds.add(reminderId)
    }

    override fun syncReminders(
        userId: String,
        notificationsEnabled: Boolean,
        reminders: List<ReminderEntity>
    ) {
        syncCalls.add(Triple(userId, notificationsEnabled, reminders))
    }

    override fun cancelAll() {
        cancelAllCount++
    }

    fun reset() {
        scheduledReminders.clear()
        cancelledIds.clear()
        syncCalls.clear()
        cancelAllCount = 0
    }
}

class TestLembaraApplication : LembaraApplication() {
    val fakeAuthGateway = FakeAuthGateway(configured = true)
    val fakeGoogleSignInClient = FakeGoogleSignInClient()
    val fakeReminderScheduler = RecordingReadingReminderScheduler()

    override val authGateway: AuthGateway
        get() = fakeAuthGateway

    override val googleSignInClient: GoogleSignInClient
        get() = fakeGoogleSignInClient

    override val readingReminderScheduler: ReadingReminderScheduler
        get() = fakeReminderScheduler
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = TestLembaraApplication::class)
class AuthTests {

    private lateinit var context: Context
    private lateinit var database: LembaraDatabase
    private lateinit var sessionPreferences: SessionPreferences
    private lateinit var userRepository: UserRepository
    private lateinit var fakeGateway: FakeAuthGateway
    private lateinit var fakeGoogleClient: FakeGoogleSignInClient
    private lateinit var authRepository: AuthRepository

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
        fakeGateway = FakeAuthGateway(configured = true)
        fakeGoogleClient = FakeGoogleSignInClient()
        authRepository = AuthRepository(
            authGateway = fakeGateway,
            sessionPreferences = sessionPreferences,
            userRepository = userRepository,
            onClearCredentials = { fakeGoogleClient.clearCredentialState(context) }
        )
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

    @Test
    fun authViewModel_googleSignInSuccess_initializesRoomProfileAndPersistsSession() = runBlocking {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val viewModel = AuthViewModel(authRepository)
        viewModel.signInWithGoogle(context, fakeGoogleClient)

        waitUntil { viewModel.uiState.value.isAuthenticated }

        val state = viewModel.uiState.value
        assertTrue(state.isAuthenticated)
        assertFalse(state.isLoading)
        assertNull(state.generalError)

        val session = sessionPreferences.sessionFlow.first()
        assertEquals("uid_raka@lembara.id", session.userId)
        assertEquals("raka@lembara.id", session.email)

        val profile = userRepository.observeProfile("uid_raka@lembara.id").first()
        assertNotNull(profile)
        assertEquals("raka", profile?.displayName)
    }

    @Test
    fun authViewModel_cancelledOrFailedGoogleSignIn_showsClearErrorWithoutSession() = runBlocking {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val viewModel = AuthViewModel(authRepository)

        fakeGoogleClient.nextInteractiveResult = GoogleSignInResult.Cancelled
        viewModel.signInWithGoogle(context, fakeGoogleClient)
        waitUntil { !viewModel.uiState.value.isLoading && viewModel.uiState.value.generalError != null }
        assertEquals(AuthViewModel.ERROR_SIGN_IN_CANCELLED, viewModel.uiState.value.generalError)
        assertFalse(viewModel.uiState.value.isAuthenticated)
        assertNull(sessionPreferences.sessionFlow.first().userId)

        fakeGoogleClient.nextInteractiveResult = GoogleSignInResult.NoCredential
        viewModel.signInWithGoogle(context, fakeGoogleClient)
        waitUntil { viewModel.uiState.value.generalError == AuthViewModel.ERROR_NO_CREDENTIAL }
        assertFalse(viewModel.uiState.value.isAuthenticated)

        fakeGoogleClient.nextInteractiveResult = GoogleSignInResult.Success("token")
        fakeGateway.nextFailure = AuthGatewayResult.Failure(
            AuthErrorType.NETWORK_ERROR,
            "Koneksi internet terputus. Periksa jaringanmu lalu coba lagi."
        )
        viewModel.signInWithGoogle(context, fakeGoogleClient)
        waitUntil {
            viewModel.uiState.value.generalError ==
                "Koneksi internet terputus. Periksa jaringanmu lalu coba lagi."
        }
        assertFalse(viewModel.uiState.value.isAuthenticated)
        assertNull(sessionPreferences.sessionFlow.first().userId)
    }

    @Test
    fun authViewModel_missingFirebaseConfig_showsBoundaryNotice() = runBlocking {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val unconfiguredRepo = AuthRepository(
            FakeAuthGateway(configured = false),
            sessionPreferences,
            userRepository
        )
        val viewModel = AuthViewModel(unconfiguredRepo)
        viewModel.signInWithGoogle(context, fakeGoogleClient)

        waitUntil { viewModel.uiState.value.generalError != null }

        val state = viewModel.uiState.value
        assertFalse(state.isFirebaseConfigured)
        assertFalse(state.isAuthenticated)
        assertNotNull(state.generalError)
    }

    @Test
    fun authRepository_sessionPersistenceAndLogoutClearsCredentialsAndSession() = runBlocking {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        fakeGateway.seedActiveUser(
            AuthUser(uid = "uid_saved", email = "nadia@lembara.id", displayName = "Nadia")
        )
        assertTrue(authRepository.hasActiveSession())
        assertEquals("uid_saved", sessionPreferences.sessionFlow.first().userId)

        val sessionVm = SessionViewModel(authRepository)
        sessionVm.logout()

        waitUntil { sessionVm.loggedOutEvent.value }

        assertTrue(sessionVm.loggedOutEvent.value)
        assertNull(fakeGateway.currentUser())
        assertNull(sessionPreferences.sessionFlow.first().userId)
        assertEquals(1, fakeGoogleClient.clearCredentialCount)
        assertFalse(authRepository.hasActiveSession())
    }

    @Test
    fun authFlowUi_googleSignInToHomeAndProfileLogoutReturnsToLogin() {
        val app = ApplicationProvider.getApplicationContext<TestLembaraApplication>()
        app.fakeAuthGateway.seedActiveUser(null)
        app.fakeAuthGateway.nextFailure = null
        app.fakeAuthGateway.nextUser = AuthUser(
            uid = "uid_nadia@lembara.id",
            email = "nadia@lembara.id",
            displayName = "nadia"
        )
        app.fakeGoogleSignInClient.reset()
        runBlocking { app.sessionPreferences.clearSession() }

        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        ShadowLooper.idleMainLooper()

        val navHost = activity.supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHost.navController
        val bottomNav = activity.findViewById<BottomNavigationView>(R.id.bottom_navigation)

        // Starts at LoginFragment
        assertEquals(R.id.loginFragment, navController.currentDestination?.id)
        assertEquals(View.GONE, bottomNav.visibility)

        // Tap Sign in with Google -> navigates to HomeFragment
        activity.findViewById<MaterialButton>(R.id.btn_google_sign_in).performClick()

        waitUntil { navController.currentDestination?.id == R.id.homeFragment }
        assertEquals(View.VISIBLE, bottomNav.visibility)

        // Navigate to Profile tab and verify user identity shown
        bottomNav.selectedItemId = R.id.profileFragment
        waitUntil {
            navController.currentDestination?.id == R.id.profileFragment &&
                activity.findViewById<TextView>(R.id.tv_profile_display_name)?.text?.toString() == "nadia"
        }

        // Trigger logout and verify credential state cleared + navigation back to LoginFragment
        val clearsBefore = app.fakeGoogleSignInClient.clearCredentialCount
        val sessionVm = ViewModelProvider(activity)[SessionViewModel::class.java]
        sessionVm.logout()
        waitUntil {
            navController.currentDestination?.id == R.id.loginFragment &&
                app.fakeGoogleSignInClient.clearCredentialCount > clearsBefore
        }
        assertEquals(View.GONE, bottomNav.visibility)

        controller.pause().stop().destroy()
    }

    @Test
    fun authFlowUi_persistedSessionSkipsLoginOnStartup() {
        val app = ApplicationProvider.getApplicationContext<TestLembaraApplication>()
        app.fakeAuthGateway.seedActiveUser(
            AuthUser(
                uid = "uid_persisted",
                email = "sinta@lembara.id",
                displayName = "Sinta"
            )
        )
        app.fakeGoogleSignInClient.reset()
        runBlocking { app.sessionPreferences.clearSession() }

        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        ShadowLooper.idleMainLooper()

        val navHost = activity.supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHost.navController

        waitUntil {
            navController.currentDestination?.id == R.id.homeFragment &&
                activity.findViewById<TextView>(R.id.tv_home_greeting)
                    ?.text?.toString()?.contains("Sinta") == true
        }

        controller.pause().stop().destroy()
    }
}
