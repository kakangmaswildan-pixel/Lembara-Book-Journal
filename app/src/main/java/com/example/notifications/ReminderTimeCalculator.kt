package com.example.notifications

import java.util.Calendar
import java.util.TimeZone

enum class ReminderWeekday(
    val code: String,
    val calendarDay: Int,
    val shortLabel: String
) {
    MON("MON", Calendar.MONDAY, "Sen"),
    TUE("TUE", Calendar.TUESDAY, "Sel"),
    WED("WED", Calendar.WEDNESDAY, "Rab"),
    THU("THU", Calendar.THURSDAY, "Kam"),
    FRI("FRI", Calendar.FRIDAY, "Jum"),
    SAT("SAT", Calendar.SATURDAY, "Sab"),
    SUN("SUN", Calendar.SUNDAY, "Min");

    companion object {
        fun parseRepeatDays(csv: String): Set<ReminderWeekday> {
            val tokens = csv.split(",")
                .map { it.trim().uppercase() }
                .filter { it.isNotEmpty() }
            return entries.filter { it.code in tokens }.toSet()
        }

        fun toCsv(days: Set<ReminderWeekday>): String {
            return entries.filter { it in days }.joinToString(",") { it.code }
        }

        fun formatRepeatDaysSummary(csv: String): String {
            val selected = parseRepeatDays(csv)
            if (selected.isEmpty()) return "-"
            if (selected.size == entries.size) return "Setiap hari"
            return entries.filter { it in selected }.joinToString(", ") { it.shortLabel }
        }
    }
}

object ReminderTimeCalculator {

    fun parseHourMinute(reminderTime: String): Pair<Int, Int>? {
        val parts = reminderTime.trim().split(":")
        if (parts.size != 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return hour to minute
    }

    fun formatTime(hour: Int, minute: Int): String {
        val clampedHour = hour.coerceIn(0, 23)
        val clampedMinute = minute.coerceIn(0, 59)
        return String.format("%02d:%02d", clampedHour, clampedMinute)
    }

    /**
     * Computes the next trigger timestamp strictly after [nowMillis] matching [reminderTime] (HH:mm)
     * and one of the [repeatDaysCsv] weekdays in [timeZone]. Returns null if inputs are invalid.
     */
    fun computeNextTriggerMillis(
        reminderTime: String,
        repeatDaysCsv: String,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long? {
        val (hour, minute) = parseHourMinute(reminderTime) ?: return null
        val allowedDays = ReminderWeekday.parseRepeatDays(repeatDaysCsv)
            .map { it.calendarDay }
            .toSet()
        if (allowedDays.isEmpty()) return null

        for (dayOffset in 0..7) {
            val candidate = Calendar.getInstance(timeZone).apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, dayOffset)
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val dayOfWeek = candidate.get(Calendar.DAY_OF_WEEK)
            if (dayOfWeek in allowedDays && candidate.timeInMillis > nowMillis) {
                return candidate.timeInMillis
            }
        }
        return null
    }
}
