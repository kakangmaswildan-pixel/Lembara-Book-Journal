package com.example.notifications

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.local.entity.ReminderEntity
import java.util.concurrent.TimeUnit

interface ReadingReminderScheduler {
    fun scheduleReminder(userId: String, reminder: ReminderEntity)
    fun cancelReminder(reminderId: Long)
    fun syncReminders(userId: String, notificationsEnabled: Boolean, reminders: List<ReminderEntity>)
    fun cancelAll()
}

class WorkManagerReadingReminderScheduler(
    private val context: Context
) : ReadingReminderScheduler {

    override fun scheduleReminder(userId: String, reminder: ReminderEntity) {
        if (!reminder.isEnabled) {
            cancelReminder(reminder.id)
            return
        }
        val nowMillis = System.currentTimeMillis()
        val nextTriggerMillis = ReminderTimeCalculator.computeNextTriggerMillis(
            reminderTime = reminder.reminderTime,
            repeatDaysCsv = reminder.repeatDays,
            nowMillis = nowMillis
        ) ?: return

        val delayMillis = (nextTriggerMillis - nowMillis).coerceAtLeast(1_000L)
        val input = Data.Builder()
            .putString(ReadingReminderWorker.KEY_USER_ID, userId)
            .putLong(ReadingReminderWorker.KEY_REMINDER_ID, reminder.id)
            .build()

        val request = OneTimeWorkRequestBuilder<ReadingReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(input)
            .addTag(TAG_ALL_REMINDERS)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            uniqueWorkName(reminder.id),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    override fun cancelReminder(reminderId: Long) {
        WorkManager.getInstance(context).cancelUniqueWork(uniqueWorkName(reminderId))
    }

    override fun syncReminders(
        userId: String,
        notificationsEnabled: Boolean,
        reminders: List<ReminderEntity>
    ) {
        if (!notificationsEnabled) {
            cancelAll()
            return
        }
        ReminderNotificationHelper.ensureChannel(context)
        reminders.forEach { reminder ->
            if (reminder.isEnabled) {
                scheduleReminder(userId, reminder)
            } else {
                cancelReminder(reminder.id)
            }
        }
    }

    override fun cancelAll() {
        WorkManager.getInstance(context).cancelAllWorkByTag(TAG_ALL_REMINDERS)
    }

    companion object {
        private const val TAG_ALL_REMINDERS = "lembara_reading_reminders"
        fun uniqueWorkName(reminderId: Long): String = "lembara_reminder_$reminderId"
    }
}
