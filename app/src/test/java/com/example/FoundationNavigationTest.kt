package com.example

import android.content.Context
import android.view.View
import androidx.navigation.fragment.NavHostFragment
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.datastore.SessionPreferences
import com.example.domain.model.ThemePreference
import com.google.android.material.bottomnavigation.BottomNavigationView
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FoundationNavigationTest {

    @Test
    fun mainActivity_startsAtLoginWhenUnauthenticatedAndSurvivesRotation() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()

        assertNotNull(activity)
        assertFalse(activity.isFinishing)

        val navHost = activity.supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        assertEquals(R.id.loginFragment, navHost.navController.currentDestination?.id)

        val bottomNav = activity.findViewById<BottomNavigationView>(R.id.bottom_navigation)
        assertNotNull(bottomNav)
        assertEquals(4, bottomNav.menu.size())
        assertEquals(View.GONE, bottomNav.visibility)

        // Simulate configuration change / rotation
        controller.recreate()
        val recreated = controller.get()
        assertNotNull(recreated)
        assertFalse(recreated.isFinishing)

        controller.pause().stop().destroy()
    }

    @Test
    fun sessionPreferences_persistsNonSensitiveSessionAndClearsOnLogout() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = SessionPreferences(context)

        prefs.saveAuthenticatedUser(
            userId = "uid_test_1",
            displayName = "Raka",
            email = "raka@example.com"
        )
        prefs.saveThemePreference(ThemePreference.DARK)

        val saved = prefs.sessionFlow.first()
        assertEquals("uid_test_1", saved.userId)
        assertEquals("Raka", saved.displayName)
        assertEquals("raka@example.com", saved.email)
        assertEquals(ThemePreference.DARK, saved.themePreference)

        prefs.clearSession()
        val cleared = prefs.sessionFlow.first()
        assertNull(cleared.userId)
        assertNull(cleared.displayName)
        assertNull(cleared.email)
        assertTrue(cleared.themePreference == ThemePreference.DARK)
    }
}
