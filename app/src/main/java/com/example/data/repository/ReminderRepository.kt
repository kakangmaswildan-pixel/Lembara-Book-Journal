package com.example.data.repository

import com.example.data.local.dao.ReminderDao
import com.example.data.local.entity.ReminderEntity
import kotlinx.coroutines.flow.Flow

class ReminderRepository(
    private val reminderDao: ReminderDao
) {
    fun observeReminders(userId: String): Flow<List<ReminderEntity>> =
        reminderDao.observeReminders(userId)

    suspend fun getEnabledReminders(userId: String): List<ReminderEntity> =
        reminderDao.getEnabledReminders(userId)

    suspend fun saveReminder(reminder: ReminderEntity): Long {
        require(isValidTimeFormat(reminder.reminderTime)) {
            "Format waktu pengingat harus HH:mm."
        }
        require(reminder.repeatDays.isNotBlank()) {
            "Pilih minimal satu hari pengulangan pengingat."
        }
        return if (reminder.id == 0L) {
            reminderDao.insertReminder(reminder)
        } else {
            reminderDao.updateReminder(reminder)
            reminder.id
        }
    }

    suspend fun deleteReminder(reminderId: Long, userId: String) {
        reminderDao.deleteReminderById(reminderId, userId)
    }

    private fun isValidTimeFormat(time: String): Boolean {
        val parts = time.split(":")
        if (parts.size != 2) return false
        val hour = parts[0].toIntOrNull() ?: return false
        val minute = parts[1].toIntOrNull() ?: return false
        return hour in 0..23 && minute in 0..59
    }
}
