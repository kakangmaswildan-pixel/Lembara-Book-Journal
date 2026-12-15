package com.example.presentation.common

import android.content.Context
import com.example.R
import com.example.domain.model.JournalEntryType
import com.example.domain.model.ReadingStatus

object StatusLabelMapper {

    fun readingStatusLabel(context: Context, status: ReadingStatus): String {
        val resId = when (status) {
            ReadingStatus.WANT_TO_READ -> R.string.status_want_to_read
            ReadingStatus.CURRENTLY_READING -> R.string.status_currently_reading
            ReadingStatus.COMPLETED -> R.string.status_completed
            ReadingStatus.PAUSED -> R.string.status_paused
        }
        return context.getString(resId)
    }

    fun journalTypeLabel(context: Context, type: JournalEntryType): String {
        val resId = when (type) {
            JournalEntryType.REFLECTION -> R.string.entry_type_reflection
            JournalEntryType.BOOK_NOTES -> R.string.entry_type_book_notes
            JournalEntryType.FAVORITE_QUOTE -> R.string.entry_type_favorite_quote
            JournalEntryType.READING_SUMMARY -> R.string.entry_type_reading_summary
        }
        return context.getString(resId)
    }

    fun achievementIconRes(iconKey: String, isUnlocked: Boolean): Int {
        if (!isUnlocked) return R.drawable.ic_royal_locked
        return when (iconKey) {
            "scroll" -> R.drawable.ic_royal_scroll
            "bookmark" -> R.drawable.ic_royal_bookmark
            "crown" -> R.drawable.ic_royal_crown
            "laurel" -> R.drawable.ic_royal_laurel
            "medal" -> R.drawable.ic_royal_medal
            "library" -> R.drawable.ic_royal_library
            else -> R.drawable.ic_royal_book_shield
        }
    }
}
