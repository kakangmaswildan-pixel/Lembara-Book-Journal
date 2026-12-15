package com.example.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.local.database.LembaraDatabase

class ReadingReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val userId = inputData.getString(KEY_USER_ID) ?: return Result.success()
        val reminderId = inputData.getLong(KEY_REMINDER_ID, -1L)
        if (reminderId <= 0L) return Result.success()

        val db = LembaraDatabase.getInstance(applicationContext)
        val settings = db.userSettingsDao().getSettings(userId)
        if (settings?.notificationEnabled != true) {
            return Result.success()
        }

        val activeReminder = db.reminderDao().getEnabledReminders(userId)
            .firstOrNull { it.id == reminderId }
            ?: return Result.success()

        ReminderNotificationHelper.showReadingReminderNotification(
            context = applicationContext,
            reminderId = activeReminder.id
        )

        // Schedule the next occurrence for this repeating reminder
        WorkManagerReadingReminderScheduler(applicationContext)
            .scheduleReminder(userId, activeReminder)

        return Result.success()
    }

    companion object {
        const val KEY_USER_ID = "key_user_id"
        const val KEY_REMINDER_ID = "key_reminder_id"
    }
}
