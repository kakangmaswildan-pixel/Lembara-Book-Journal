package com.example.domain.usecase

import com.example.data.local.entity.BookEntity
import com.example.data.local.entity.JournalEntryEntity
import com.example.data.local.entity.ReadingSessionEntity
import com.example.domain.model.JournalEntryType
import com.example.domain.model.LibraryLevel
import com.example.domain.model.LibraryStats
import com.example.domain.model.ReadingStatus
import com.example.domain.model.ReadingStreak
import com.example.utils.DateUtils
import java.util.Calendar
import java.util.TimeZone

class CalculateReadingStatsUseCase(
    private val evaluateAchievementsUseCase: EvaluateAchievementsUseCase = EvaluateAchievementsUseCase()
) {

    fun calculate(
        books: List<BookEntity>,
        journals: List<JournalEntryEntity>,
        sessions: List<ReadingSessionEntity>,
        timeZone: TimeZone = TimeZone.getDefault(),
        nowMillis: Long = System.currentTimeMillis()
    ): LibraryStats {
        val streak = calculateReadingStreak(sessions, timeZone, nowMillis)
        val completedCount = books.count { it.readingStatus == ReadingStatus.COMPLETED }
        val totalPagesRead = books.sumOf { it.currentPage.coerceAtLeast(0) }
        val quoteCount = journals.count { it.entryType == JournalEntryType.FAVORITE_QUOTE }
        val favoriteCount = journals.count { it.isFavorite }

        val level = calculateLibraryLevel(
            completedBooks = completedCount,
            totalJournals = journals.size,
            totalSessions = sessions.size,
            totalPagesRead = totalPagesRead
        )

        val baseStats = LibraryStats(
            totalBooks = books.size,
            wantToReadCount = books.count { it.readingStatus == ReadingStatus.WANT_TO_READ },
            currentlyReadingCount = books.count { it.readingStatus == ReadingStatus.CURRENTLY_READING },
            completedBooksCount = completedCount,
            pausedCount = books.count { it.readingStatus == ReadingStatus.PAUSED },
            totalPagesRead = totalPagesRead,
            totalJournalsCount = journals.size,
            totalQuotesCount = quoteCount,
            favoriteJournalsCount = favoriteCount,
            readingStreak = streak,
            libraryLevel = level
        )

        return baseStats.copy(
            achievements = evaluateAchievementsUseCase.evaluate(baseStats)
        )
    }

    fun calculateReadingStreak(
        sessions: List<ReadingSessionEntity>,
        timeZone: TimeZone = TimeZone.getDefault(),
        nowMillis: Long = System.currentTimeMillis()
    ): ReadingStreak {
        if (sessions.isEmpty()) {
            return ReadingStreak()
        }

        val uniqueDaysSet = sessions.map { DateUtils.localDayKey(it.sessionDate, timeZone) }.toSortedSet()
        val lastSessionDate = sessions.maxOfOrNull { it.sessionDate }

        val todayCal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
        val todayKey = DateUtils.localDayKey(todayCal.timeInMillis, timeZone)
        val readToday = todayKey in uniqueDaysSet

        val yesterdayCal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, -1)
        }
        val yesterdayKey = DateUtils.localDayKey(yesterdayCal.timeInMillis, timeZone)

        var currentStreak = 0
        val cursor = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
        if (!readToday) {
            if (yesterdayKey !in uniqueDaysSet) {
                currentStreak = 0
            } else {
                cursor.add(Calendar.DAY_OF_YEAR, -1)
                while (DateUtils.localDayKey(cursor.timeInMillis, timeZone) in uniqueDaysSet) {
                    currentStreak++
                    cursor.add(Calendar.DAY_OF_YEAR, -1)
                }
            }
        } else {
            while (DateUtils.localDayKey(cursor.timeInMillis, timeZone) in uniqueDaysSet) {
                currentStreak++
                cursor.add(Calendar.DAY_OF_YEAR, -1)
            }
        }

        val longestStreak = calculateLongestStreak(uniqueDaysSet, timeZone)

        return ReadingStreak(
            currentStreak = currentStreak,
            longestStreak = maxOf(longestStreak, currentStreak),
            totalSessions = sessions.size,
            uniqueReadingDays = uniqueDaysSet.size,
            readToday = readToday,
            lastSessionDate = lastSessionDate
        )
    }

    private fun calculateLongestStreak(
        sortedDayKeys: Set<Int>,
        timeZone: TimeZone
    ): Int {
        if (sortedDayKeys.isEmpty()) return 0
        var longest = 0
        var run = 0
        var expectedNextDayKey: Int? = null

        for (dayKey in sortedDayKeys) {
            if (expectedNextDayKey == null || dayKey == expectedNextDayKey) {
                run++
            } else {
                run = 1
            }
            if (run > longest) longest = run

            val year = dayKey / 10_000
            val month = (dayKey % 10_000) / 100 - 1
            val day = dayKey % 100
            val nextCal = Calendar.getInstance(timeZone).apply {
                set(year, month, day, 12, 0, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.DAY_OF_YEAR, 1)
            }
            expectedNextDayKey = DateUtils.localDayKey(nextCal.timeInMillis, timeZone)
        }
        return longest
    }

    private fun calculateLibraryLevel(
        completedBooks: Int,
        totalJournals: Int,
        totalSessions: Int,
        totalPagesRead: Int
    ): LibraryLevel {
        val points = (completedBooks * 100) +
            (totalJournals * 25) +
            (totalSessions * 15) +
            (totalPagesRead / 5)

        return when {
            points < 100 -> LibraryLevel(
                tierNumber = 1,
                royalTitle = "Pembaca Pemula",
                nextLevelTitle = "Juru Tulis Kerajaan",
                currentPoints = points,
                nextLevelPoints = 100,
                progressFraction = (points / 100f).coerceIn(0f, 1f)
            )
            points < 300 -> LibraryLevel(
                tierNumber = 2,
                royalTitle = "Juru Tulis Kerajaan",
                nextLevelTitle = "Penjaga Gulungan",
                currentPoints = points,
                nextLevelPoints = 300,
                progressFraction = ((points - 100) / 200f).coerceIn(0f, 1f)
            )
            points < 600 -> LibraryLevel(
                tierNumber = 3,
                royalTitle = "Penjaga Gulungan",
                nextLevelTitle = "Arsiparis Kebijaksanaan",
                currentPoints = points,
                nextLevelPoints = 600,
                progressFraction = ((points - 300) / 300f).coerceIn(0f, 1f)
            )
            points < 1000 -> LibraryLevel(
                tierNumber = 4,
                royalTitle = "Arsiparis Kebijaksanaan",
                nextLevelTitle = "Pustakawan Agung Kerajaan",
                currentPoints = points,
                nextLevelPoints = 1000,
                progressFraction = ((points - 600) / 400f).coerceIn(0f, 1f)
            )
            else -> LibraryLevel(
                tierNumber = 5,
                royalTitle = "Pustakawan Agung Kerajaan",
                nextLevelTitle = null,
                currentPoints = points,
                nextLevelPoints = null,
                progressFraction = 1f
            )
        }
    }
}
