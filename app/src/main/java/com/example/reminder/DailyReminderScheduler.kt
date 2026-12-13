package com.example.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.settings.PaisaPreferencesManager
import java.util.Calendar
import java.util.Locale

object DailyReminderScheduler {

    const val CHANNEL_ID = "paisa_daily_reminder"
    private const val NOTIFICATION_ID = 4201
    private const val ALARM_REQUEST_CODE = 4202
    const val ACTION_DAILY_REMINDER = "com.example.reminder.ACTION_DAILY_REMINDER"

    fun scheduleDailyReminder(context: Context, hour: Int, minute: Int) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val triggerCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis() + 5_000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val pendingIntent = buildAlarmPendingIntent(appContext)
        alarmManager.cancel(pendingIntent)

        // Uses battery-friendly inexact alarm (Play Policy compliant; no SCHEDULE_EXACT_ALARM needed)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerCal.timeInMillis,
                pendingIntent
            )
        } else {
            alarmManager.set(
                AlarmManager.RTC_WAKEUP,
                triggerCal.timeInMillis,
                pendingIntent
            )
        }
    }

    fun cancelDailyReminder(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildAlarmPendingIntent(appContext))
    }

    fun formatReminderTime(hour: Int, minute: Int): String {
        val h12 = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        val amPm = if (hour < 12) "AM" else "PM"
        return String.format(Locale.US, "%d:%02d %s", h12, minute, amPm)
    }

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Daily Expense Reminder",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Gentle daily reminder to log today's expenses and income in Paisa"
            }
            manager.createNotificationChannel(channel)
        }
    }

    internal fun showReminderNotification(context: Context) {
        ensureNotificationChannel(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            context,
            4203,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Log today's expenses in Paisa")
            .setContentText("Take 10 seconds to record today's spending or money given so your ledger stays accurate.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Ignored if permission was revoked at OS level
        }
    }

    private const val BACKUP_CHANNEL_ID = "paisa_backup_reminder"
    private const val BACKUP_NOTIFICATION_ID = 4211
    private const val BACKUP_ALARM_REQUEST_CODE = 4212
    const val ACTION_MONTHLY_BACKUP_REMINDER = "com.example.reminder.ACTION_MONTHLY_BACKUP_REMINDER"
    const val BACKUP_INTERVAL_DAYS = 30L
    private const val DAY_MILLIS = 86_400_000L

    fun scheduleMonthlyBackupReminder(context: Context, lastBackupMillis: Long = 0L) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val now = System.currentTimeMillis()
        val intervalMillis = BACKUP_INTERVAL_DAYS * DAY_MILLIS
        val triggerAtMillis = if (lastBackupMillis > 0L && (lastBackupMillis + intervalMillis) > (now + 60_000L)) {
            lastBackupMillis + intervalMillis
        } else {
            Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, BACKUP_INTERVAL_DAYS.toInt())
                set(Calendar.HOUR_OF_DAY, 10)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }

        val pendingIntent = buildBackupAlarmPendingIntent(appContext)
        alarmManager.cancel(pendingIntent)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        } else {
            alarmManager.set(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    fun cancelMonthlyBackupReminder(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildBackupAlarmPendingIntent(appContext))
    }

    fun ensureBackupNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                BACKUP_CHANNEL_ID,
                "Monthly Backup Reminder",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Monthly reminder to export a fresh offline JSON backup of your Paisa ledger"
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun daysSinceLastBackup(lastBackupMillis: Long, nowMillis: Long = System.currentTimeMillis()): Long? {
        if (lastBackupMillis <= 0L) return null
        return ((nowMillis - lastBackupMillis).coerceAtLeast(0L)) / DAY_MILLIS
    }

    fun isBackupOverdue(lastBackupMillis: Long, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val days = daysSinceLastBackup(lastBackupMillis, nowMillis) ?: return false
        return days >= BACKUP_INTERVAL_DAYS
    }

    fun formatLastBackupLabel(lastBackupMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val days = daysSinceLastBackup(lastBackupMillis, nowMillis) ?: return "Never backed up yet"
        return when (days) {
            0L -> "Last backed up: Today"
            1L -> "Last backed up: Yesterday"
            else -> "Last backed up: $days days ago"
        }
    }

    internal fun showMonthlyBackupNotification(context: Context) {
        ensureBackupNotificationChannel(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            context,
            4213,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val settings = PaisaPreferencesManager.getInstance(context).settings.value
        val statusSnippet = if (settings.lastBackupTimestampMillis > 0L) {
            "${formatLastBackupLabel(settings.lastBackupTimestampMillis)}. Export a fresh JSON backup in Settings."
        } else {
            "Keep your offline ledger safe by exporting a fresh JSON backup in Settings."
        }

        val notification = NotificationCompat.Builder(context, BACKUP_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Time for your monthly Paisa backup")
            .setContentText(statusSnippet)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(BACKUP_NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Ignored if permission was revoked at OS level
        }
    }

    private fun buildBackupAlarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, BackupReminderReceiver::class.java).apply {
            action = ACTION_MONTHLY_BACKUP_REMINDER
        }
        return PendingIntent.getBroadcast(
            context,
            BACKUP_ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildAlarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, DailyReminderReceiver::class.java).apply {
            action = ACTION_DAILY_REMINDER
        }
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class DailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val settings = PaisaPreferencesManager.getInstance(context).settings.value
        if (!settings.dailyReminderEnabled) return

        DailyReminderScheduler.showReminderNotification(context)
        // Re-schedule for tomorrow at the user's preferred time
        DailyReminderScheduler.scheduleDailyReminder(
            context = context,
            hour = settings.dailyReminderHour,
            minute = settings.dailyReminderMinute
        )
    }
}

class BackupReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val settings = PaisaPreferencesManager.getInstance(context).settings.value
        if (!settings.monthlyBackupReminderEnabled) return

        DailyReminderScheduler.showMonthlyBackupNotification(context)
        // Re-schedule for the next 30-day cycle
        DailyReminderScheduler.scheduleMonthlyBackupReminder(
            context = context,
            lastBackupMillis = System.currentTimeMillis()
        )
    }
}
