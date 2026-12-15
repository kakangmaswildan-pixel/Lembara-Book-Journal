package com.example.data.local.converter

import androidx.room.TypeConverter
import com.example.domain.model.JournalEntryType
import com.example.domain.model.ReadingStatus
import com.example.domain.model.ThemePreference

class Converters {

    @TypeConverter
    fun fromReadingStatus(status: ReadingStatus): String = status.name

    @TypeConverter
    fun toReadingStatus(value: String): ReadingStatus =
        ReadingStatus.entries.firstOrNull { it.name == value } ?: ReadingStatus.WANT_TO_READ

    @TypeConverter
    fun fromJournalEntryType(type: JournalEntryType): String = type.name

    @TypeConverter
    fun toJournalEntryType(value: String): JournalEntryType =
        JournalEntryType.entries.firstOrNull { it.name == value } ?: JournalEntryType.REFLECTION

    @TypeConverter
    fun fromThemePreference(preference: ThemePreference): String = preference.name

    @TypeConverter
    fun toThemePreference(value: String): ThemePreference =
        ThemePreference.entries.firstOrNull { it.name == value } ?: ThemePreference.SYSTEM
}
