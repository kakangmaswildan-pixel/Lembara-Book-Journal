package com.example

import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.navigateUp
import androidx.navigation.ui.setupActionBarWithNavController
import androidx.navigation.ui.setupWithNavController
import com.example.databinding.ActivityMainBinding
import com.example.presentation.common.LembaraViewModelFactory
import com.example.presentation.common.SessionViewModel
import com.example.presentation.common.ThemeManager
import com.example.presentation.common.safeNavigate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var navController: NavController
    private lateinit var appBarConfiguration: AppBarConfiguration
    private var lastSyncedReminderUserId: String? = null

    private val sessionViewModel: SessionViewModel by viewModels {
        val app = application as LembaraApplication
        LembaraViewModelFactory { SessionViewModel(app.authRepository) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.topAppBar)

        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        navController = navHostFragment.navController

        val primaryDestinations = setOf(
            R.id.homeFragment,
            R.id.collectionFragment,
            R.id.journalFragment,
            R.id.profileFragment
        )
        appBarConfiguration = AppBarConfiguration(primaryDestinations)

        setupActionBarWithNavController(navController, appBarConfiguration)
        binding.bottomNavigation.setupWithNavController(navController)

        navController.addOnDestinationChangedListener { _, destination, _ ->
            val isAuthLogin = destination.id == R.id.loginFragment
            val isPrimary = destination.id in primaryDestinations

            binding.appBarLayout.visibility = if (isAuthLogin) View.GONE else View.VISIBLE
            binding.bottomNavigation.visibility = if (isPrimary) View.VISIBLE else View.GONE
            binding.fabQuickAction.visibility = when (destination.id) {
                R.id.collectionFragment, R.id.journalFragment -> View.VISIBLE
                else -> View.GONE
            }
        }

        binding.fabQuickAction.setOnClickListener {
            when (navController.currentDestination?.id) {
                R.id.collectionFragment -> navController.safeNavigate(
                    destinationId = R.id.bookFormFragment,
                    expectedCurrentId = R.id.collectionFragment
                )
                R.id.journalFragment -> navController.safeNavigate(
                    destinationId = R.id.journalEditorFragment,
                    expectedCurrentId = R.id.journalFragment
                )
            }
        }

        observeSessionAndTheme()
        applyWindowInsets()
    }

    private fun observeSessionAndTheme() {
        val app = application as LembaraApplication
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    sessionViewModel.loggedOutEvent.collect { loggedOut ->
                        if (loggedOut) {
                            sessionViewModel.consumeLoggedOutEvent()
                            lastSyncedReminderUserId = null
                            app.readingReminderScheduler.cancelAll()
                            viewModelStore.clear()
                            if (navController.currentDestination?.id != R.id.loginFragment) {
                                navController.navigate(R.id.action_global_to_login)
                            }
                        }
                    }
                }
                launch {
                    sessionViewModel.sessionState
                        .map { it.userId }
                        .distinctUntilChanged()
                        .collect { userId ->
                            if (!userId.isNullOrBlank() && userId != lastSyncedReminderUserId) {
                                lastSyncedReminderUserId = userId
                                val enabled = app.userRepository.observeSettings(userId).first()?.notificationEnabled ?: false
                                val reminders = app.reminderRepository.observeReminders(userId).first()
                                app.readingReminderScheduler.syncReminders(userId, enabled, reminders)
                            }
                        }
                }
                launch {
                    sessionViewModel.sessionState
                        .map { it.themePreference }
                        .distinctUntilChanged()
                        .collect { preference ->
                            ThemeManager.applyTheme(preference)
                        }
                }
            }
        }
    }

    private fun applyWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.appBarLayout) { view, insets ->
            val topInset = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
            view.updatePadding(top = topInset)
            insets
        }
        ViewCompat.setOnApplyWindowInsetsListener(binding.navHostFragment) { view, insets ->
            val topInset = if (binding.appBarLayout.visibility == View.GONE) {
                insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
            } else {
                0
            }
            view.updatePadding(top = topInset)
            insets
        }
        ViewCompat.setOnApplyWindowInsetsListener(binding.bottomNavigation) { view, insets ->
            val bottomInset = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            view.updatePadding(bottom = bottomInset)
            insets
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        return navController.navigateUp(appBarConfiguration) || super.onSupportNavigateUp()
    }
}
