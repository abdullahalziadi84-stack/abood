package com.example.notification

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import java.util.Calendar

object NotificationHelper {

    private const val TAG = "NotificationHelper"

    /**
     * Schedules a single recurring-like alarm that reschedules itself daily when fired.
     */
    @SuppressLint("ScheduleExactAlarm")
    fun scheduleDailyAlarm(
        context: Context,
        type: String,
        title: String,
        message: String,
        hour: Int,
        minute: Int
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra("reminder_type", type)
            putExtra("reminder_title", title)
            putExtra("reminder_message", message)
            putExtra("reminder_hour", hour)
            putExtra("reminder_minute", minute)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            type.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val calendar = Calendar.getInstance().apply {
            timeInMillis = System.currentTimeMillis()
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        // If the calculated alarm time is already in the past today, schedule it for tomorrow instead
        if (calendar.timeInMillis <= System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        calendar.timeInMillis,
                        pendingIntent
                    )
                } else {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        calendar.timeInMillis,
                        pendingIntent
                    )
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    pendingIntent
                )
            }
            Log.d(TAG, "Scheduled $type alarm successfully for ${calendar.time}")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to schedule exact alarm for $type, fallback to inexact: ${e.message}")
            alarmManager.set(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                pendingIntent
            )
        }
    }

    /**
     * Cancels any active alarms scheduled for this type.
     */
    fun cancelAlarm(context: Context, type: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            type.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
            Log.d(TAG, "Cancelled alarm for type: $type")
        }
    }

    /**
     * Set default reminders (useful for initial onboarding / toggling active state)
     */
    fun scheduleAllDefaultReminders(context: Context) {
        // Breakfast reminder at 8:30 AM
        scheduleDailyAlarm(
            context,
            "breakfast",
            "Time for Breakfast! 🍳",
            "Start your day right! Log your breakfast to fuel your body and keep your AI macros precise.",
            8,
            30
        )

        // Lunch reminder at 1:15 PM
        scheduleDailyAlarm(
            context,
            "lunch",
            "Lunch Time Check-in 🥗",
            "Don't lose your healthy streak! Log your lunch and analyze your nutrition breakdown.",
            13,
            15
        )

        // Dinner reminder at 7:30 PM
        scheduleDailyAlarm(
            context,
            "dinner",
            "Delicious Dinner Reminder 🍲",
            "Ready for dinner? Snap a photo or type to log your dinner and view final goals for today.",
            19,
            30
        )

        // Water reminder at 11:00 AM
        scheduleDailyAlarm(
            context,
            "water_morning",
            "Hydration Alert 💧",
            "A glass of water boosts metabolism! Keep hydrated and log your intake.",
            11,
            0
        )

        // Water reminder at 4:00 PM
        scheduleDailyAlarm(
            context,
            "water_afternoon",
            "Stay Hydrated! 💧",
            "Time to drink some fresh water and meet your hydration target for today.",
            16,
            0
        )

        // Activity reminder at 5:45 PM
        scheduleDailyAlarm(
            context,
            "fitness",
            "Time to Stay Active! 👟",
            "Ready for a quick walk or exercise? Keep up your fitness level and meet your steps target.",
            17,
            45
        )
    }

    /**
     * Clear all scheduled reminders
     */
    fun cancelAllReminders(context: Context) {
        cancelAlarm(context, "breakfast")
        cancelAlarm(context, "lunch")
        cancelAlarm(context, "dinner")
        cancelAlarm(context, "water_morning")
        cancelAlarm(context, "water_afternoon")
        cancelAlarm(context, "fitness")
        Log.d(TAG, "All reminders cleared successfully.")
    }

    /**
     * Show an immediate notification for authentications/OTPs.
     */
    fun showImmediateNotification(context: Context, id: Int, title: String, message: String) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        val channelId = "auth_verification"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = android.app.NotificationChannel(
                channelId,
                "Authentication Verification",
                android.app.NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Verification codes sent to Gmail or Phone."
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val openIntent = Intent(context, com.example.MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        
        val pendingIntent = PendingIntent.getActivity(
            context,
            id,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val appIcon = context.applicationInfo.icon
        val iconRes = if (appIcon != 0) appIcon else android.R.drawable.ic_dialog_info

        val notification = androidx.core.app.NotificationCompat.Builder(context, channelId)
            .setContentTitle(title)
            .setContentText(message)
            .setSmallIcon(iconRes)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(androidx.core.app.NotificationCompat.PRIORITY_HIGH)
            .setDefaults(androidx.core.app.NotificationCompat.DEFAULT_ALL)
            .build()

        notificationManager.notify(id, notification)
    }
}
