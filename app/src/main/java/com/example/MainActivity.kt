package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.ui.screens.JournalEditorScreen
import com.example.ui.screens.JurnalScreen
import com.example.ui.screens.KoleksiScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QuotesScreen
import com.example.ui.theme.LembaraTheme
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.HomeViewModel
import com.example.ui.viewmodel.JournalViewModel
import com.example.ui.viewmodel.LibraryViewModel
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.QuoteViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = LembaraDatabase.getInstance(applicationContext)
        val repository = LembaraRepository(database)
        val sessionManager = SessionManager(applicationContext)
        val authManager = AuthManager(applicationContext)

        setContent {
            val mainViewModel = remember {
                MainViewModel(authManager, sessionManager, repository)
            }
            val authViewModel = remember {
                AuthViewModel(authManager, sessionManager, repository)
            }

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
                    // Unauthenticated state: show Firebase Authentication screen
                    AuthScreen(
                        viewModel = authViewModel,
                        onAuthenticated = {
                            mainViewModel.navigateTab("beranda")
                        }
                    )
                } else {
                    // Authenticated state: resolve isolated local workspace for current UID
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
    val scope = rememberCoroutineScope()

    val profile by repository.getProfile(userId).collectAsStateWithLifecycle(initialValue = null)

    // ViewModels scoped to this workspace
    val homeViewModel = remember(userId) { HomeViewModel(repository, userId) }
    val libraryViewModel = remember(userId) { LibraryViewModel(repository, userId) }
    val journalViewModel = remember(userId) { JournalViewModel(repository, userId) }
    val quoteViewModel = remember(userId) { QuoteViewModel(repository, userId) }

    // Intercept hardware back button when on sub-screens
    BackHandler(enabled = uiState.currentScreen !in listOf("beranda", "auth")) {
        mainViewModel.navigateBack()
    }

    Scaffold(
        bottomBar = {
            // Keep bottom nav bar visible on primary tabs; hide in distraction-free journal editor
            if (uiState.currentScreen != "journal-editor") {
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
                .padding(innerPadding)
        ) {
            when (uiState.currentScreen) {
                "beranda" -> {
                    BerandaScreen(
                        viewModel = homeViewModel,
                        onNavigateToLibrary = { mainViewModel.navigateTab("koleksi") },
                        onNavigateToJournals = { mainViewModel.navigateTab("jurnal") },
                        onNavigateToQuotes = { mainViewModel.navigateScreen("quotes") },
                        onNavigateToProfile = { mainViewModel.navigateScreen("profile") },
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
                        viewModel = journalViewModel,
                        onOpenEditor = { journalId, bookId ->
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
                "quotes" -> {
                    QuotesScreen(
                        viewModel = quoteViewModel,
                        onBack = { mainViewModel.navigateBack() }
                    )
                }
                "profile" -> {
                    ProfileScreen(
                        profile = profile,
                        session = session,
                        mainViewModel = mainViewModel,
                        onSaveProfile = { updated ->
                            scope.launch { repository.saveProfile(updated) }
                        },
                        onBack = { mainViewModel.navigateBack() }
                    )
                }
            }
        }
    }
}
