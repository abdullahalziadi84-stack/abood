package com.example.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val type = intent.getStringExtra("reminder_type") ?: "general"
        val title = intent.getStringExtra("reminder_title") ?: "Time to check in!"
        val message = intent.getStringExtra("reminder_message") ?: "Keep track of your health goals with AI."

        showNotification(context, type, title, message)

        // Reschedule for tomorrow to ensure clean recurrence
        val hour = intent.getIntExtra("reminder_hour", 8)
        val minute = intent.getIntExtra("reminder_minute", 0)
        NotificationHelper.scheduleDailyAlarm(context, type, title, message, hour, minute)
    }

    private fun showNotification(context: Context, type: String, title: String, message: String) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "daily_nutri_reminders"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Daily AI Calorie & Health Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Reminds you to track meals, drink water, and stay active."
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        // Tap on notification opens the MainActivity
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("navigate_to", type)
        }
        
        val pendingIntent = PendingIntent.getActivity(
            context,
            type.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Get matching accent color or small icon
        // We use android.R.drawable.ic_dialog_info if custom resource isn't accessible
        val appIcon = context.applicationInfo.icon
        val iconRes = if (appIcon != 0) appIcon else android.R.drawable.ic_dialog_info

        val notification = NotificationCompat.Builder(context, channelId)
            .setContentTitle(title)
            .setContentText(message)
            .setSmallIcon(iconRes)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .build()

        notificationManager.notify(type.hashCode(), notification)
    }
}
