package com.example

import com.example.data.local.entity.BookEntity
import com.example.data.local.entity.JournalEntryEntity
import com.example.data.local.entity.ReadingSessionEntity
import com.example.domain.model.JournalEntryType
import com.example.domain.model.LibraryStats
import com.example.domain.model.ReadingStatus
import com.example.domain.model.ReadingStreak
import com.example.domain.usecase.CalculateReadingStatsUseCase
import com.example.domain.usecase.EvaluateAchievementsUseCase
import com.example.domain.usecase.ValidateContentInputUseCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class GamificationAndValidationTest {

    private val statsUseCase = CalculateReadingStatsUseCase()
    private val achievementsUseCase = EvaluateAchievementsUseCase()
    private val contentValidator = ValidateContentInputUseCase()

    private fun utcMillis(year: Int, monthOneBased: Int, day: Int, hour: Int = 10, tz: TimeZone = TimeZone.getTimeZone("Asia/Jakarta")): Long {
        return Calendar.getInstance(tz).apply {
            set(year, monthOneBased - 1, day, hour, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun sessionAt(id: Long, timestamp: Long, pages: Int = 12): ReadingSessionEntity {
        return ReadingSessionEntity(
            id = id,
            userId = "u1",
            bookId = 1L,
            startTime = timestamp - 15 * 60_000L,
            endTime = timestamp,
            pagesRead = pages,
            sessionDate = timestamp
        )
    }

    @Test
    fun calculateStats_emptyData_returnsZeroStreakAndInitialTier() {
        val stats = statsUseCase.calculate(
            books = emptyList(),
            journals = emptyList(),
            sessions = emptyList(),
            timeZone = TimeZone.getTimeZone("Asia/Jakarta"),
            nowMillis = utcMillis(2026, 12, 15, 9)
        )

        assertEquals(0, stats.totalBooks)
        assertEquals(0, stats.readingStreak.currentStreak)
        assertEquals(0, stats.readingStreak.longestStreak)
        assertFalse(stats.readingStreak.readToday)
        assertEquals(1, stats.libraryLevel.tierNumber)
        assertEquals("Pembaca Pemula", stats.libraryLevel.royalTitle)
        assertEquals(6, stats.achievements.size)
        assertTrue(stats.achievements.none { it.isUnlocked })
    }

    @Test
    fun calculateStreak_countsConsecutiveDaysTodayAndYesterdayCorrectly() {
        val tz = TimeZone.getTimeZone("Asia/Jakarta")
        val now = utcMillis(2026, 12, 15, 20, tz)
        val sessions = listOf(
            sessionAt(1L, utcMillis(2026, 12, 13, 8, tz)),
            sessionAt(2L, utcMillis(2026, 12, 14, 19, tz)),
            sessionAt(3L, utcMillis(2026, 12, 14, 21, tz)), // same day shouldn't double count
            sessionAt(4L, utcMillis(2026, 12, 15, 9, tz))
        )

        val streak = statsUseCase.calculateReadingStreak(sessions, tz, now)
        assertEquals(3, streak.currentStreak)
        assertEquals(3, streak.longestStreak)
        assertTrue(streak.readToday)
        assertEquals(3, streak.uniqueReadingDays)
        assertEquals(4, streak.totalSessions)
    }

    @Test
    fun calculateStreak_gracePeriodYesterdayAndResetAfterMissedDay() {
        val tz = TimeZone.getTimeZone("Asia/Jakarta")
        val now = utcMillis(2026, 12, 15, 10, tz)

        val yesterdayActive = listOf(
            sessionAt(1L, utcMillis(2026, 12, 13, 9, tz)),
            sessionAt(2L, utcMillis(2026, 12, 14, 21, tz))
        )
        val streakGrace = statsUseCase.calculateReadingStreak(yesterdayActive, tz, now)
        assertEquals(2, streakGrace.currentStreak)
        assertFalse(streakGrace.readToday)

        val brokenCurrent = listOf(
            sessionAt(1L, utcMillis(2026, 12, 10, 9, tz)),
            sessionAt(2L, utcMillis(2026, 12, 11, 9, tz)),
            sessionAt(3L, utcMillis(2026, 12, 12, 9, tz)),
            sessionAt(4L, utcMillis(2026, 12, 13, 9, tz)) // missed 14th and 15th
        )
        val streakBroken = statsUseCase.calculateReadingStreak(brokenCurrent, tz, now)
        assertEquals(0, streakBroken.currentStreak)
        assertEquals(4, streakBroken.longestStreak)
    }

    @Test
    fun calculateStreak_respectsTimezoneDayBoundary() {
        val jakartaTz = TimeZone.getTimeZone("Asia/Jakarta") // UTC+7
        val utcTz = TimeZone.getTimeZone("UTC")

        // 2026-12-15 01:00 Asia/Jakarta == 2026-12-14 18:00 UTC
        val nowJakarta = utcMillis(2026, 12, 15, 1, jakartaTz)
        val sessionDec14MorningJakarta = utcMillis(2026, 12, 14, 10, jakartaTz)
        val sessionDec15EarlyJakarta = utcMillis(2026, 12, 15, 0, jakartaTz)

        val jakartaStreak = statsUseCase.calculateReadingStreak(
            listOf(sessionAt(1L, sessionDec14MorningJakarta), sessionAt(2L, sessionDec15EarlyJakarta)),
            jakartaTz,
            nowJakarta
        )
        assertEquals(2, jakartaStreak.currentStreak)
        assertTrue(jakartaStreak.readToday)

        // In UTC, both timestamps are on Dec 14, so only 1 day in UTC
        val utcStreak = statsUseCase.calculateReadingStreak(
            listOf(sessionAt(1L, sessionDec14MorningJakarta), sessionAt(2L, sessionDec15EarlyJakarta)),
            utcTz,
            nowJakarta
        )
        assertEquals(1, utcStreak.uniqueReadingDays)
    }

    @Test
    fun evaluateAchievements_unlocksBadgesBasedOnRealThresholds() {
        val books = (1..5).map { idx ->
            BookEntity(
                id = idx.toLong(),
                userId = "u1",
                title = "Buku $idx",
                author = "Penulis $idx",
                totalPages = 300,
                currentPage = if (idx <= 3) 300 else 50,
                readingStatus = if (idx <= 3) ReadingStatus.COMPLETED else ReadingStatus.CURRENTLY_READING
            )
        }
        val journals = (1..5).map { idx ->
            JournalEntryEntity(
                id = idx.toLong(),
                userId = "u1",
                title = "Jurnal $idx",
                content = "Refleksi $idx",
                entryType = if (idx <= 3) JournalEntryType.FAVORITE_QUOTE else JournalEntryType.REFLECTION,
                quoteText = if (idx <= 3) "Kutipan $idx" else null
            )
        }
        val tz = TimeZone.getTimeZone("Asia/Jakarta")
        val now = utcMillis(2026, 12, 15, 18, tz)
        val sessions = (0..6).map { offset ->
            sessionAt((offset + 1).toLong(), utcMillis(2026, 12, 15 - offset, 12, tz))
        }

        val stats = statsUseCase.calculate(books, journals, sessions, tz, now)
        // Points: 3*100 (300) + 5*25 (125) + 7*15 (105) + 1000/5 (200) = 730 -> Tier 4 Arsiparis Kebijaksanaan
        assertEquals(4, stats.libraryLevel.tierNumber)
        assertEquals("Arsiparis Kebijaksanaan", stats.libraryLevel.royalTitle)
        assertTrue(stats.achievements.all { it.isUnlocked })
    }

    @Test
    fun evaluateAchievements_partialProgressRemainsLocked() {
        val stats = LibraryStats(
            totalBooks = 2,
            completedBooksCount = 0,
            totalJournalsCount = 2,
            totalQuotesCount = 1,
            readingStreak = ReadingStreak(currentStreak = 3, longestStreak = 4, totalSessions = 3)
        )
        val achievements = achievementsUseCase.evaluate(stats).associateBy { it.id }
        assertTrue(achievements.getValue("lembar_pertama").isUnlocked)
        assertFalse(achievements.getValue("penjaga_ritme").isUnlocked)
        assertFalse(achievements.getValue("penuntas_kisah").isUnlocked)
        assertFalse(achievements.getValue("perangkai_refleksi").isUnlocked)
        assertFalse(achievements.getValue("kolektor_kutipan").isUnlocked)
        assertFalse(achievements.getValue("pustakawan_agung").isUnlocked)
    }

    @Test
    fun validateContentInput_enforcesBookAndJournalRules() {
        val invalidBook = contentValidator.validateBookForm(
            title = " ",
            author = "",
            totalPagesText = "100",
            currentPageText = "120"
        )
        assertFalse(invalidBook.isValid)
        assertNotNull(invalidBook.titleError)
        assertNotNull(invalidBook.authorError)
        assertNull(invalidBook.totalPagesError)
        assertNotNull(invalidBook.currentPageError)

        val validBook = contentValidator.validateBookForm(
            title = "Bumi Manusia",
            author = "Pramoedya Ananta Toer",
            totalPagesText = "535",
            currentPageText = "120"
        )
        assertTrue(validBook.isValid)

        val invalidQuote = contentValidator.validateJournalForm(
            entryType = JournalEntryType.FAVORITE_QUOTE,
            content = "Catatan",
            quoteText = "",
            pageText = "-2"
        )
        assertFalse(invalidQuote.isValid)
        assertNotNull(invalidQuote.quoteError)
        assertNotNull(invalidQuote.pageError)

        val validQuote = contentValidator.validateJournalForm(
            entryType = JournalEntryType.FAVORITE_QUOTE,
            content = "",
            quoteText = "Hidup adalah keberanian.",
            pageText = "42"
        )
        assertTrue(validQuote.isValid)
    }
}
