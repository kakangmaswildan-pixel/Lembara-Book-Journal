package com.example.domain.usecase

import com.example.domain.model.LibraryStats
import com.example.domain.model.RoyalAchievement

class EvaluateAchievementsUseCase {

    fun evaluate(stats: LibraryStats): List<RoyalAchievement> {
        val totalSessions = stats.readingStreak.totalSessions
        val bestStreak = maxOf(stats.readingStreak.currentStreak, stats.readingStreak.longestStreak)
        val completedBooks = stats.completedBooksCount
        val totalJournals = stats.totalJournalsCount
        val totalQuotes = stats.totalQuotesCount
        val totalBooks = stats.totalBooks

        return listOf(
            RoyalAchievement(
                id = "lembar_pertama",
                title = "Lembar Pertama",
                royalTitle = "The Royal Scribe",
                description = "Catat minimal 1 sesi membaca pada buku koleksimu.",
                currentProgress = totalSessions.coerceAtMost(1),
                targetProgress = 1,
                progressLabel = "${totalSessions.coerceAtMost(1)}/1 sesi",
                isUnlocked = totalSessions >= 1,
                iconKey = "scroll"
            ),
            RoyalAchievement(
                id = "penjaga_ritme",
                title = "Penjaga Ritme",
                royalTitle = "Keeper of the Flame",
                description = "Pertahankan kebiasaan membaca 7 hari berturut-turut.",
                currentProgress = bestStreak.coerceAtMost(7),
                targetProgress = 7,
                progressLabel = "${bestStreak.coerceAtMost(7)}/7 hari",
                isUnlocked = bestStreak >= 7,
                iconKey = "bookmark"
            ),
            RoyalAchievement(
                id = "penuntas_kisah",
                title = "Penuntas Kisah",
                royalTitle = "Master of Tales",
                description = "Selesaikan pembacaan minimal 1 buku hingga halaman terakhir.",
                currentProgress = completedBooks.coerceAtMost(1),
                targetProgress = 1,
                progressLabel = "${completedBooks.coerceAtMost(1)}/1 buku",
                isUnlocked = completedBooks >= 1,
                iconKey = "crown"
            ),
            RoyalAchievement(
                id = "perangkai_refleksi",
                title = "Perangkai Refleksi",
                royalTitle = "Royal Chronicler",
                description = "Tulis minimal 5 catatan jurnal atau refleksi bacaan.",
                currentProgress = totalJournals.coerceAtMost(5),
                targetProgress = 5,
                progressLabel = "${totalJournals.coerceAtMost(5)}/5 entri",
                isUnlocked = totalJournals >= 5,
                iconKey = "laurel"
            ),
            RoyalAchievement(
                id = "kolektor_kutipan",
                title = "Kolektor Kutipan",
                royalTitle = "Keeper of Proverbs",
                description = "Abadikan minimal 3 kutipan favorit yang berkesan.",
                currentProgress = totalQuotes.coerceAtMost(3),
                targetProgress = 3,
                progressLabel = "${totalQuotes.coerceAtMost(3)}/3 kutipan",
                isUnlocked = totalQuotes >= 3,
                iconKey = "medal"
            ),
            RoyalAchievement(
                id = "pustakawan_agung",
                title = "Pustakawan Agung",
                royalTitle = "Grand Archivist",
                description = "Kumpulkan minimal 5 buku di perpustakaan pribadimu.",
                currentProgress = totalBooks.coerceAtMost(5),
                targetProgress = 5,
                progressLabel = "${totalBooks.coerceAtMost(5)}/5 buku",
                isUnlocked = totalBooks >= 5,
                iconKey = "library"
            )
        )
    }
}
