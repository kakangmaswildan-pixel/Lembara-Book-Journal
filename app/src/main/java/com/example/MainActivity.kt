package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.AuthManager
import com.example.data.local.LembaraDatabase
import com.example.data.local.SessionManager
import com.example.data.repository.LembaraRepository
import com.example.ui.components.BottomNavBar
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BerandaScreen
import com.example.ui.screens.BookDetailScreen
import com.example.ui.screens.JournalDetailScreen
import com.example.ui.screens.JournalEditorScreen
import com.example.ui.screens.JurnalScreen
import com.example.ui.screens.KoleksiScreen
import com.example.ui.screens.OnboardingTutorialScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.LembaraTheme
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.HomeViewModel
import com.example.ui.viewmodel.JournalViewModel
import com.example.ui.viewmodel.LembaraViewModelFactory
import com.example.ui.viewmodel.LibraryViewModel
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.QuoteViewModel

class MainActivity : ComponentActivity() {

    private val database by lazy { LembaraDatabase.getInstance(applicationContext) }
    private val repository by lazy { LembaraRepository(database) }
    private val sessionManager by lazy { SessionManager(applicationContext) }
    private val authManager by lazy { AuthManager(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val mainViewModel: MainViewModel = viewModel(
                factory = LembaraViewModelFactory {
                    MainViewModel(authManager, sessionManager, repository)
                }
            )
            val authViewModel: AuthViewModel = viewModel(
                factory = LembaraViewModelFactory {
                    AuthViewModel(authManager, sessionManager, repository)
                }
            )

            val session by mainViewModel.session.collectAsStateWithLifecycle()
            val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()

            val isSystemDark = isSystemInDarkTheme()
            val isDarkTheme = when (session.themeMode) {
                "DARK" -> true
                "LIGHT" -> false
                else -> isSystemDark
            }

            val context = LocalContext.current
            LaunchedEffect(uiState.toastMessage) {
                uiState.toastMessage?.let {
                    Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
                    mainViewModel.clearToast()
                }
            }

            LembaraTheme(darkTheme = isDarkTheme) {
                val userId = session.userId

                if (userId == null) {
                    AnimatedContent(
                        targetState = !session.hasSeenWelcome,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "welcome_to_auth_transition"
                    ) { showWelcome ->
                        if (showWelcome) {
                            WelcomeScreen(
                                onGetStarted = {
                                    authViewModel.setTab(false)
                                    mainViewModel.setWelcomeSeen(true)
                                },
                                onLogin = {
                                    authViewModel.setTab(true)
                                    mainViewModel.setWelcomeSeen(true)
                                }
                            )
                        } else {
                            AuthScreen(
                                viewModel = authViewModel,
                                onAuthenticated = {
                                    mainViewModel.navigateTab("beranda")
                                },
                                onBackToWelcome = {
                                    mainViewModel.setWelcomeSeen(false)
                                }
                            )
                        }
                    }
                } else {
                    LembaraWorkspaceApp(
                        userId = userId,
                        repository = repository,
                        mainViewModel = mainViewModel
                    )
                }
            }
        }
    }
}

@Composable
fun LembaraWorkspaceApp(
    userId: String,
    repository: LembaraRepository,
    mainViewModel: MainViewModel
) {
    val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()
    val session by mainViewModel.session.collectAsStateWithLifecycle()

    val profile by repository.getProfile(userId).collectAsStateWithLifecycle(initialValue = null)

    var isPreparingWorkspace by remember(userId) { mutableStateOf(true) }
    var shouldShowTutorial by remember(userId) { mutableStateOf(false) }

    LaunchedEffect(userId) {
        try {
            val isNewEmptyUser = repository.prepareWorkspaceForUser(userId, session.userName ?: "Pembaca Lembara")
            val tutorialAlreadyDone = userId in session.completedTutorialUsers
            if (!tutorialAlreadyDone && isNewEmptyUser) {
                shouldShowTutorial = true
            } else {
                if (!tutorialAlreadyDone) {
                    mainViewModel.completeTutorial(userId)
                }
                shouldShowTutorial = false
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            mainViewModel.showToast("Gagal memuat koleksi bacaanmu")
        } finally {
            isPreparingWorkspace = false
        }
    }

    val homeViewModel: HomeViewModel = viewModel(
        key = "home_$userId",
        factory = LembaraViewModelFactory { HomeViewModel(repository, userId, mainViewModel::showToast) }
    )
    val libraryViewModel: LibraryViewModel = viewModel(
        key = "library_$userId",
        factory = LembaraViewModelFactory { LibraryViewModel(repository, userId, mainViewModel::showToast) }
    )
    val journalViewModel: JournalViewModel = viewModel(
        key = "journal_$userId",
        factory = LembaraViewModelFactory { JournalViewModel(repository, userId, mainViewModel::showToast) }
    )
    val quoteViewModel: QuoteViewModel = viewModel(
        key = "quote_$userId",
        factory = LembaraViewModelFactory { QuoteViewModel(repository, userId, mainViewModel::showToast) }
    )
    val homeUiState by homeViewModel.uiState.collectAsStateWithLifecycle()

    if (isPreparingWorkspace) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    if (shouldShowTutorial) {
        OnboardingTutorialScreen(
            userName = profile?.name ?: session.userName ?: "Pembaca",
            libraryViewModel = libraryViewModel,
            journalViewModel = journalViewModel,
            onTutorialFinished = {
                mainViewModel.completeTutorial(userId)
                shouldShowTutorial = false
                mainViewModel.navigateTab("beranda")
            }
        )
        return
    }

    val isTopLevelTab = uiState.currentScreen in listOf("beranda", "koleksi", "jurnal", "profile")

    BackHandler(enabled = !isTopLevelTab && uiState.currentScreen != "auth") {
        mainViewModel.navigateBack()
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (isTopLevelTab) {
                BottomNavBar(
                    activeTab = uiState.activeTab,
                    onTabSelected = { tab ->
                        mainViewModel.navigateTab(tab)
                    }
                )
            }
        },
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            when (uiState.currentScreen) {
                "beranda" -> {
                    BerandaScreen(
                        viewModel = homeViewModel,
                        onNavigateToLibrary = { mainViewModel.navigateTab("koleksi") },
                        onNavigateToJournals = { mainViewModel.navigateTab("jurnal") },
                        onNavigateToQuotes = { mainViewModel.navigateTab("jurnal") },
                        onOpenBookDetail = { bookId ->
                            mainViewModel.navigateScreen("book-detail", bookId = bookId)
                        },
                        onOpenJournalEditor = { journalId, bookId ->
                            mainViewModel.navigateScreen(
                                screen = "journal-editor",
                                journalId = journalId,
                                presetBookId = bookId
                            )
                        }
                    )
                }
                "koleksi" -> {
                    KoleksiScreen(
                        viewModel = libraryViewModel,
                        onOpenBookDetail = { bookId ->
                            mainViewModel.navigateScreen("book-detail", bookId = bookId)
                        }
                    )
                }
                "jurnal" -> {
                    JurnalScreen(
                        journalViewModel = journalViewModel,
                        quoteViewModel = quoteViewModel,
                        onOpenEditor = { journalId, bookId ->
                            mainViewModel.navigateScreen(
                                screen = "journal-editor",
                                journalId = journalId,
                                presetBookId = bookId
                            )
                        },
                        onOpenJournalDetail = { journalId ->
                            mainViewModel.navigateToJournalDetail(journalId)
                        }
                    )
                }
                "journal-detail" -> {
                    val jId = uiState.selectedJournalId ?: ""
                    JournalDetailScreen(
                        journalId = jId,
                        viewModel = journalViewModel,
                        onBack = { mainViewModel.navigateBack() },
                        onEditJournal = { journalId, bookId ->
                            mainViewModel.navigateScreen(
                                screen = "journal-editor",
                                journalId = journalId,
                                presetBookId = bookId
                            )
                        }
                    )
                }
                "book-detail" -> {
                    val selectedId = uiState.selectedBookId ?: ""
                    BookDetailScreen(
                        bookId = selectedId,
                        viewModel = libraryViewModel,
                        onBack = { mainViewModel.navigateBack() },
                        onOpenJournalEditor = { journalId, bookId ->
                            mainViewModel.navigateScreen(
                                screen = "journal-editor",
                                journalId = journalId,
                                presetBookId = bookId
                            )
                        }
                    )
                }
                "journal-editor" -> {
                    JournalEditorScreen(
                        journalId = uiState.editingJournalId,
                        presetBookId = uiState.editorPresetBookId,
                        viewModel = journalViewModel,
                        onBack = { mainViewModel.navigateBack() }
                    )
                }
                "profile" -> {
                    ProfileScreen(
                        profile = profile,
                        session = session,
                        mainViewModel = mainViewModel,
                        onSaveProfile = { updated ->
                            mainViewModel.saveProfile(updated)
                        },
                        onBack = { mainViewModel.navigateBack() },
                        badges = homeUiState.literacyBadges,
                        statistics = homeUiState.literacyStatistics
                    )
                }
            }
        }
    }
}
