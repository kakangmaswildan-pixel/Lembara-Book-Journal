package com.example

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.LembaraDatabase
import com.example.data.local.entity.Book
import com.example.data.local.entity.JournalEntry
import com.example.data.local.entity.ReadingSession
import com.example.data.local.entity.UserBook
import com.example.data.repository.LembaraRepository
import com.example.ui.components.AchievementShelf
import com.example.ui.components.BookStatusBadge
import com.example.ui.components.BookmarkStreakBadge
import com.example.ui.model.LiteracyStatistics
import com.example.ui.model.ReadingStreak
import com.example.ui.theme.LembaraTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoyalGamificationTest {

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

    private fun epochAtLocal(
        year: Int,
        monthZeroBased: Int,
        day: Int,
        hour: Int,
        minute: Int,
        timeZone: TimeZone
    ): Long {
        return Calendar.getInstance(timeZone).apply {
            set(year, monthZeroBased, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun sessionAt(id: String, timestamp: Long): ReadingSession {
        return ReadingSession(
            id = id,
            userId = "user_streak",
            bookId = "book_1",
            startPage = 1,
            endPage = 15,
            durationMinutes = 20,
            sessionDate = timestamp,
            createdAt = timestamp
        )
    }

    // -------------------------------------------------------------
    // READING STREAK UNIT TESTS
    // -------------------------------------------------------------
    @Test
    fun readingStreak_neverRead_returnsZeroAndNullLastSession() {
        val tz = TimeZone.getTimeZone("Asia/Jakarta")
        val now = epochAtLocal(2026, Calendar.DECEMBER, 14, 10, 0, tz)
        val streak = LembaraRepository.calculateReadingStreak(emptyList(), tz, now)

        assertEquals(0, streak.totalSessions)
        assertEquals(0, streak.uniqueReadingDays)
        assertEquals(0, streak.currentStreak)
        assertFalse(streak.readToday)
        assertNull(streak.lastSessionDate)
    }

    @Test
    fun readingStreak_readToday_returnsStreakOneAndReadTodayTrue() {
        val tz = TimeZone.getTimeZone("Asia/Jakarta")
        val now = epochAtLocal(2026, Calendar.DECEMBER, 14, 20, 0, tz)
        val todaySession = epochAtLocal(2026, Calendar.DECEMBER, 14, 8, 30, tz)

        val streak = LembaraRepository.calculateReadingStreak(
            sessions = listOf(sessionAt("s1", todaySession)),
            timeZone = tz,
            nowMillis = now
        )

        assertEquals(1, streak.totalSessions)
        assertEquals(1, streak.uniqueReadingDays)
        assertEquals(1, streak.currentStreak)
        assertTrue(streak.readToday)
        assertEquals(todaySession, streak.lastSessionDate)
    }

    @Test
    fun readingStreak_readYesterdayOnly_keepsStreakActiveWithReadTodayFalse() {
        val tz = TimeZone.getTimeZone("Asia/Jakarta")
        val now = epochAtLocal(2026, Calendar.DECEMBER, 14, 9, 0, tz)
        val yesterday = epochAtLocal(2026, Calendar.DECEMBER, 13, 21, 0, tz)

        val streak = LembaraRepository.calculateReadingStreak(
            sessions = listOf(sessionAt("s1", yesterday)),
            timeZone = tz,
            nowMillis = now
        )

        assertEquals(1, streak.currentStreak)
        assertFalse(streak.readToday)
        assertEquals(1, streak.uniqueReadingDays)
    }

    @Test
    fun readingStreak_sevenConsecutiveDays_returnsSeven() {
        val tz = TimeZone.getTimeZone("Asia/Jakarta")
        val now = epochAtLocal(2026, Calendar.DECEMBER, 14, 18, 0, tz)
        val sessions = (0..6).map { offset ->
            val ts = epochAtLocal(2026, Calendar.DECEMBER, 14 - offset, 19, 0, tz)
            sessionAt("s_$offset", ts)
        }

        val streak = LembaraRepository.calculateReadingStreak(sessions, tz, now)

        assertEquals(7, streak.totalSessions)
        assertEquals(7, streak.uniqueReadingDays)
        assertEquals(7, streak.currentStreak)
        assertTrue(streak.readToday)
    }

    @Test
    fun readingStreak_multipleSessionsSameDay_countsOnceTowardStreak() {
        val tz = TimeZone.getTimeZone("Asia/Jakarta")
        val now = epochAtLocal(2026, Calendar.DECEMBER, 14, 21, 0, tz)
        val sessions = listOf(
            sessionAt("s1", epochAtLocal(2026, Calendar.DECEMBER, 14, 7, 0, tz)),
            sessionAt("s2", epochAtLocal(2026, Calendar.DECEMBER, 14, 13, 0, tz)),
            sessionAt("s3", epochAtLocal(2026, Calendar.DECEMBER, 14, 20, 30, tz))
        )

        val streak = LembaraRepository.calculateReadingStreak(sessions, tz, now)

        assertEquals(3, streak.totalSessions)
        assertEquals(1, streak.uniqueReadingDays)
        assertEquals(1, streak.currentStreak)
        assertTrue(streak.readToday)
    }

    @Test
    fun readingStreak_missedDay_resetsStreakAppropriately() {
        val tz = TimeZone.getTimeZone("Asia/Jakarta")
        val now = epochAtLocal(2026, Calendar.DECEMBER, 14, 15, 0, tz)

        // Read 2 days ago and 3 days ago, missed yesterday & today -> streak resets to 0
        val twoDaysAgo = epochAtLocal(2026, Calendar.DECEMBER, 12, 18, 0, tz)
        val threeDaysAgo = epochAtLocal(2026, Calendar.DECEMBER, 11, 18, 0, tz)
        val resetStreak = LembaraRepository.calculateReadingStreak(
            sessions = listOf(sessionAt("s1", twoDaysAgo), sessionAt("s2", threeDaysAgo)),
            timeZone = tz,
            nowMillis = now
        )
        assertEquals(0, resetStreak.currentStreak)
        assertFalse(resetStreak.readToday)

        // Read today and 2 days ago, missed yesterday -> streak is only 1
        val today = epochAtLocal(2026, Calendar.DECEMBER, 14, 10, 0, tz)
        val brokenStreak = LembaraRepository.calculateReadingStreak(
            sessions = listOf(sessionAt("s1", twoDaysAgo), sessionAt("s3", today)),
            timeZone = tz,
            nowMillis = now
        )
        assertEquals(1, brokenStreak.currentStreak)
        assertTrue(brokenStreak.readToday)
    }

    @Test
    fun readingStreak_respectsLocalTimeZoneDateBoundary() {
        val utc = TimeZone.getTimeZone("UTC")
        val jakarta = TimeZone.getTimeZone("Asia/Jakarta") // UTC+7

        // Session at 2026-12-14 20:00 UTC -> already 2026-12-15 03:00 in Jakarta!
        val sessionUtc = epochAtLocal(2026, Calendar.DECEMBER, 14, 20, 0, utc)
        // Current moment: 2026-12-15 04:00 UTC -> 2026-12-15 11:00 in Jakarta (same local day in Jakarta, next day in UTC)
        val nowUtc = epochAtLocal(2026, Calendar.DECEMBER, 15, 4, 0, utc)

        val streakInJakarta = LembaraRepository.calculateReadingStreak(listOf(sessionAt("s1", sessionUtc)), jakarta, nowUtc)
        val streakInUtc = LembaraRepository.calculateReadingStreak(listOf(sessionAt("s1", sessionUtc)), utc, nowUtc)

        assertTrue(streakInJakarta.readToday)
        assertFalse(streakInUtc.readToday)
        assertEquals(1, streakInJakarta.currentStreak)
        assertEquals(1, streakInUtc.currentStreak)
    }

    // -------------------------------------------------------------
    // ACHIEVEMENT & REPOSITORY REACTIVE TESTS
    // -------------------------------------------------------------
    @Test
    fun achievements_zeroSessions_lembarPertamaLocked() {
        val badges = LembaraRepository.buildRoyalBadges(LiteracyStatistics())
        val firstBadge = badges.first { it.id == "lembar_pertama" }

        assertFalse(firstBadge.isUnlocked)
        assertEquals(0f, firstBadge.progressFraction, 0.001f)
        assertEquals("0/1 sesi", firstBadge.progressLabel)
    }

    @Test
    fun achievements_oneSession_unlocksLembarPertama() {
        val badges = LembaraRepository.buildRoyalBadges(
            LiteracyStatistics(
                readingStreak = ReadingStreak(totalSessions = 1, uniqueReadingDays = 1, currentStreak = 1, readToday = true),
                totalSessions = 1,
                consecutiveDays = 1
            )
        )
        val firstBadge = badges.first { it.id == "lembar_pertama" }

        assertTrue(firstBadge.isUnlocked)
        assertEquals("The Royal Scribe", firstBadge.royalTitle)
        assertEquals(1f, firstBadge.progressFraction, 0.001f)
    }

    @Test
    fun achievements_journalCountLessThanFiveVsFiveAndDraftsExcluded() = runBlocking<Unit> {
        val user = "user_ach_journal"
        val book = Book(id = "b_ach_1", title = "Filosofi Teras", author = "Henry Manampiring", totalPages = 320, category = "Filsafat")
        database.bookDao().insertBooks(listOf(book))
        database.userBookDao().insertUserBooks(
            listOf(UserBook(id = "ub_ach_1", userId = user, bookId = book.id, status = "Sedang Dibaca", currentPage = 50))
        )

        // Insert 3 published entries + 3 drafts -> only 3 valid entries should count (< 5)
        val initialEntries = (1..3).map { idx ->
            JournalEntry(
                id = "pub_$idx",
                userId = user,
                bookId = book.id,
                title = "Catatan $idx",
                entryType = "Catatan Bab",
                content = "Isi refleksi $idx",
                isDraft = false
            )
        } + (1..3).map { idx ->
            JournalEntry(
                id = "draft_$idx",
                userId = user,
                bookId = book.id,
                title = "Draf $idx",
                entryType = "Catatan Bab",
                content = "Draf tidak dihitung",
                isDraft = true
            )
        }
        database.journalEntryDao().insertJournals(initialEntries)

        val statsUnderFive = repository.getLiteracyStatistics(user).first()
        val badgesUnderFive = repository.getLiteracyBadges(user).first()
        val chroniclerUnderFive = badgesUnderFive.first { it.id == "perangkai_refleksi" }

        assertEquals(3, statsUnderFive.validJournalEntriesCount)
        assertFalse(chroniclerUnderFive.isUnlocked)
        assertEquals("3/5 entri", chroniclerUnderFive.progressLabel)
        assertEquals(0.6f, chroniclerUnderFive.progressFraction, 0.001f)

        // Add 2 valid Kutipan entries -> total valid entries reaches 5 -> unlocks Perangkai Refleksi!
        database.journalEntryDao().insertJournals(
            listOf(
                JournalEntry(
                    id = "pub_4",
                    userId = user,
                    bookId = book.id,
                    title = "Kutipan 4",
                    entryType = "Kutipan",
                    quoteText = "Kendali ada pada diri kita.",
                    content = "Makna kutipan 4",
                    isDraft = false
                ),
                JournalEntry(
                    id = "pub_5",
                    userId = user,
                    bookId = book.id,
                    title = "Kutipan 5",
                    entryType = "Kutipan",
                    quoteText = "Tenang menghadapi hal tak terduga.",
                    content = "Makna kutipan 5",
                    isDraft = false
                )
            )
        )

        val statsAtFive = repository.getLiteracyStatistics(user).first()
        val badgesAtFive = repository.getLiteracyBadges(user).first()
        val chroniclerAtFive = badgesAtFive.first { it.id == "perangkai_refleksi" }

        assertEquals(5, statsAtFive.validJournalEntriesCount)
        assertTrue(chroniclerAtFive.isUnlocked)
        assertEquals("5/5 entri", chroniclerAtFive.progressLabel)
        assertEquals(1f, chroniclerAtFive.progressFraction, 0.001f)
    }

    @Test
    fun achievements_completedBooks_zeroVsOne() = runBlocking<Unit> {
        val user = "user_ach_books"
        val book = Book(id = "b_comp_1", title = "The Little Prince", author = "Saint-Exupéry", totalPages = 112, category = "Klasik")
        database.bookDao().insertBooks(listOf(book))
        database.userBookDao().insertUserBooks(
            listOf(UserBook(id = "ub_comp_1", userId = user, bookId = book.id, status = "Sedang Dibaca", currentPage = 40))
        )

        val badgesIncomplete = repository.getLiteracyBadges(user).first()
        val talesLocked = badgesIncomplete.first { it.id == "penuntas_kisah" }
        assertFalse(talesLocked.isUnlocked)
        assertEquals("0/1 buku", talesLocked.progressLabel)

        // Complete the book via repository
        repository.updateReadingProgress(user, book.id, newPage = 112, totalPages = 112)

        val badgesCompleted = repository.getLiteracyBadges(user).first()
        val talesUnlocked = badgesCompleted.first { it.id == "penuntas_kisah" }
        val scribeUnlocked = badgesCompleted.first { it.id == "lembar_pertama" }

        assertTrue(talesUnlocked.isUnlocked)
        assertEquals("1/1 buku", talesUnlocked.progressLabel)
        assertTrue(scribeUnlocked.isUnlocked)
    }

    // -------------------------------------------------------------
    // COMPOSE UI TESTS: BADGES, PROGRESS, BOTTOM SHEET, LIGHT & DARK
    // -------------------------------------------------------------
    @Test
    fun ui_achievementShelfShowsUnlockedLockedAndOpensBottomSheet() {
        val badges = LembaraRepository.buildRoyalBadges(
            LiteracyStatistics(
                readingStreak = ReadingStreak(totalSessions = 2, uniqueReadingDays = 2, currentStreak = 2, readToday = true),
                totalSessions = 2,
                consecutiveDays = 2,
                completedBooksCount = 0,
                validJournalEntriesCount = 3
            )
        )

        composeTestRule.setContent {
            LembaraTheme(darkTheme = false) {
                AchievementShelf(badges = badges)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Jejak Literasi").assertIsDisplayed()
        composeTestRule.onNodeWithText("Perjalananmu di Perpustakaan Kerajaan").assertIsDisplayed()
        composeTestRule.onNodeWithTag("achievement_badge_lembar_pertama").assertIsDisplayed()
        composeTestRule.onNodeWithTag("achievement_badge_penjaga_ritme").assertIsDisplayed()
        composeTestRule.onNodeWithText("Terbuka").assertIsDisplayed()
        composeTestRule.onNodeWithText("2/7 hari").assertIsDisplayed()

        // Tap unlocked badge -> opens ModalBottomSheet
        composeTestRule.onNodeWithTag("achievement_badge_lembar_pertama").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("achievement_bottom_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithText("Terbuka • The Royal Scribe").assertIsDisplayed()
        composeTestRule.onNodeWithText("Catat minimal 1 sesi membaca.").assertIsDisplayed()
        composeTestRule.onNodeWithTag("close_achievement_sheet_button").performClick()
        composeTestRule.waitForIdle()

        // Tap locked badge -> opens ModalBottomSheet showing locked state & progress
        composeTestRule.onNodeWithTag("achievement_badge_penuntas_kisah").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Terkunci • The Master of Tales").assertIsDisplayed()
        composeTestRule.onNodeWithText("Progres: 0/1 buku").assertIsDisplayed()
    }

    @Test
    fun ui_bookStatusBadgeUpdatesProgressAndStatusReactively() {
        var currentPage by mutableIntStateOf(100)
        var status by mutableStateOf("Sedang Dibaca")

        composeTestRule.setContent {
            LembaraTheme(darkTheme = false) {
                Column(modifier = Modifier.padding(16.dp)) {
                    BookStatusBadge(
                        status = status,
                        currentPage = currentPage,
                        totalPages = 200
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = {
                        currentPage = 200
                        status = "Selesai"
                    }) {
                        Text("Tamatkan")
                    }
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Sedang Dibaca").assertIsDisplayed()
        composeTestRule.onNodeWithText("50%").assertIsDisplayed()
        composeTestRule.onNodeWithText("Hal. 100 dari 200").assertIsDisplayed()

        composeTestRule.onNodeWithText("Tamatkan").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Selesai").assertIsDisplayed()
        composeTestRule.onNodeWithText("100%").assertIsDisplayed()
        composeTestRule.onNodeWithText("Hal. 200 dari 200").assertIsDisplayed()
    }

    @Test
    fun ui_royalComponentsRenderInLightAndDarkMode() {
        val badges = LembaraRepository.buildRoyalBadges(
            LiteracyStatistics(
                readingStreak = ReadingStreak(totalSessions = 4, uniqueReadingDays = 3, currentStreak = 3, readToday = true),
                totalSessions = 4,
                consecutiveDays = 3,
                completedBooksCount = 1,
                validJournalEntriesCount = 5
            )
        )
        val streak = ReadingStreak(totalSessions = 4, uniqueReadingDays = 3, currentStreak = 3, readToday = true)

        // Light mode check
        var isDark by mutableStateOf(false)
        composeTestRule.setContent {
            LembaraTheme(darkTheme = isDark) {
                Column(modifier = Modifier.padding(16.dp)) {
                    BookmarkStreakBadge(streak = streak)
                    Spacer(modifier = Modifier.height(12.dp))
                    BookStatusBadge(status = "Selesai", currentPage = 320, totalPages = 320)
                    Spacer(modifier = Modifier.height(12.dp))
                    AchievementShelf(badges = badges)
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bookmark_streak_badge").assertIsDisplayed()
        composeTestRule.onNodeWithText("Tercatat hari ini").assertIsDisplayed()
        composeTestRule.onNodeWithTag("royal_status_chip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("achievement_shelf_card").assertIsDisplayed()

        // Switch to Dark mode
        isDark = true
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bookmark_streak_badge").assertIsDisplayed()
        composeTestRule.onNodeWithText("3").assertIsDisplayed()
        composeTestRule.onNodeWithTag("achievement_shelf_card").assertIsDisplayed()
    }
}
