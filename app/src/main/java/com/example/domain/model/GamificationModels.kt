package com.example.domain.model

data class ReadingStreak(
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val totalSessions: Int = 0,
    val uniqueReadingDays: Int = 0,
    val readToday: Boolean = false,
    val lastSessionDate: Long? = null
)

data class LibraryLevel(
    val tierNumber: Int,
    val royalTitle: String,
    val nextLevelTitle: String?,
    val currentPoints: Int,
    val nextLevelPoints: Int?,
    val progressFraction: Float
)

data class RoyalAchievement(
    val id: String,
    val title: String,
    val royalTitle: String,
    val description: String,
    val currentProgress: Int,
    val targetProgress: Int,
    val progressLabel: String,
    val isUnlocked: Boolean,
    val iconKey: String
) {
    val progressPercent: Int
        get() = if (targetProgress <= 0) 0 else ((currentProgress.toFloat() / targetProgress) * 100f)
            .toInt()
            .coerceIn(0, 100)
}

data class LibraryStats(
    val totalBooks: Int = 0,
    val wantToReadCount: Int = 0,
    val currentlyReadingCount: Int = 0,
    val completedBooksCount: Int = 0,
    val pausedCount: Int = 0,
    val totalPagesRead: Int = 0,
    val totalJournalsCount: Int = 0,
    val totalQuotesCount: Int = 0,
    val favoriteJournalsCount: Int = 0,
    val readingStreak: ReadingStreak = ReadingStreak(),
    val libraryLevel: LibraryLevel = LibraryLevel(
        tierNumber = 1,
        royalTitle = "Pembaca Pemula",
        nextLevelTitle = "Juru Tulis Kerajaan",
        currentPoints = 0,
        nextLevelPoints = 100,
        progressFraction = 0f
    ),
    val achievements: List<RoyalAchievement> = emptyList()
)
