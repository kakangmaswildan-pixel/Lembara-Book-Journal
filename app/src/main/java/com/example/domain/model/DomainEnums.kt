package com.example.domain.model

enum class ReadingStatus {
    WANT_TO_READ,
    CURRENTLY_READING,
    COMPLETED,
    PAUSED
}

enum class JournalEntryType {
    REFLECTION,
    BOOK_NOTES,
    FAVORITE_QUOTE,
    READING_SUMMARY
}

enum class ThemePreference {
    SYSTEM,
    LIGHT,
    DARK
}
