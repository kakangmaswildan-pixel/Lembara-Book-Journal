package com.example.ui.model

import androidx.annotation.DrawableRes

enum class BookReadStatus(
    val dbValue: String,
    val label: String,
    val royalSubtitle: String
) {
    SEDANG_DIBACA(
        dbValue = "Sedang Dibaca",
        label = "Sedang Dibaca",
        royalSubtitle = "Dalam Telaah"
    ),
    SELESAI(
        dbValue = "Selesai",
        label = "Selesai",
        royalSubtitle = "Tamat Paripurna"
    ),
    INGIN_DIBACA(
        dbValue = "Ingin Dibaca",
        label = "Ingin Dibaca",
        royalSubtitle = "Daftar Pustaka"
    ),
    DITUNDA(
        dbValue = "Ditunda",
        label = "Ditunda",
        royalSubtitle = "Ditangguhkan"
    );

    companion object {
        fun fromDbValue(status: String): BookReadStatus {
            return entries.firstOrNull {
                it.dbValue.equals(status.trim(), ignoreCase = true)
            } ?: INGIN_DIBACA
        }
    }
}

data class ReadingStreak(
    val totalSessions: Int = 0,
    val uniqueReadingDays: Int = 0,
    val currentStreak: Int = 0,
    val readToday: Boolean = false,
    val lastSessionDate: Long? = null
)

data class LiteracyStatistics(
    val readingStreak: ReadingStreak = ReadingStreak(),
    val totalSessions: Int = 0,
    val consecutiveDays: Int = 0,
    val completedBooksCount: Int = 0,
    val validJournalEntriesCount: Int = 0
)

data class LiteracyBadge(
    val id: String,
    val title: String,
    val royalTitle: String,
    val description: String,
    val requirementText: String,
    val progressLabel: String,
    val progressFraction: Float,
    val isUnlocked: Boolean,
    @DrawableRes val iconResource: Int,
    @DrawableRes val secondaryIconResource: Int? = null
)
