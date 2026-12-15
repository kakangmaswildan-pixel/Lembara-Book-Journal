package com.example.utils

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object DateUtils {

    private val indonesianLocale = Locale("id", "ID")

    fun startOfDayMillis(
        timestampMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = timestampMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun endOfDayExclusiveMillis(
        timestampMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = startOfDayMillis(timestampMillis, timeZone)
            add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    fun localDayKey(
        timestampMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Int {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = timestampMillis
        }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return (year * 10_000) + (month * 100) + day
    }

    fun formatDate(timestampMillis: Long): String {
        val formatter = SimpleDateFormat("dd MMM yyyy", indonesianLocale)
        return formatter.format(Date(timestampMillis))
    }

    fun formatDateTime(timestampMillis: Long): String {
        val formatter = SimpleDateFormat("dd MMM yyyy, HH:mm", indonesianLocale)
        return formatter.format(Date(timestampMillis))
    }

    fun formatGreetingPeriod(
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        val hour = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
        }.get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 4..10 -> "Selamat pagi"
            in 11..14 -> "Selamat siang"
            in 15..18 -> "Selamat sore"
            else -> "Selamat malam"
        }
    }
}
