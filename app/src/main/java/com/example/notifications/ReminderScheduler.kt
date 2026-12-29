package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.db.ReminderConfigEntity
import com.example.data.db.ReminderIds
import java.util.Calendar

/**
 * Schedules discrete, privacy-preserving local Android notifications without internet access.
 * Uses inexact repeating alarms compatible with Android 14 (no restricted exact-alarm permission).
 */
class ReminderScheduler(private val context: Context) {

    fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Cycle & Care Reminders",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Gentle, private offline reminders for tracking and wellbeing."
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun applyConfig(config: ReminderConfigEntity) {
        ensureChannel()
        if (config.enabled) {
            scheduleDaily(config)
        } else {
            cancel(config.id)
        }
    }

    private fun scheduleDaily(config: ReminderConfigEntity) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_REMINDER
            putExtra(EXTRA_REMINDER_ID, config.id)
            putExtra(EXTRA_TITLE, "Cycle & Care")
            putExtra(EXTRA_MESSAGE, config.discreteMessage)
        }
        val requestCode = requestCodeFor(config.id)
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val triggerCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, config.hour.coerceIn(0, 23))
            set(Calendar.MINUTE, config.minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis() + 5_000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            triggerCal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pending
        )
    }

    fun cancel(reminderId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_REMINDER
        }
        val pending = PendingIntent.getBroadcast(
            context,
            requestCodeFor(reminderId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pending)
    }

    companion object {
        const val CHANNEL_ID = "cycle_care_private_reminders"
        const val ACTION_REMINDER = "com.example.ACTION_CYCLE_CARE_REMINDER"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_MESSAGE = "extra_message"

        fun requestCodeFor(id: String): Int = when (id) {
            ReminderIds.PERIOD_TRACKING -> 1001
            ReminderIds.DAILY_CHECK_IN -> 1002
            ReminderIds.WELLNESS -> 1003
            else -> id.hashCode()
        }
    }
}
