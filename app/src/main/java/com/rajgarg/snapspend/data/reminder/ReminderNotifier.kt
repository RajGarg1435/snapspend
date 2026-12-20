package com.rajgarg.snapspend.data.reminder

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.rajgarg.snapspend.MainActivity
import com.rajgarg.snapspend.R

const val REMINDER_CHANNEL_ID = "monthly_reminder"
private const val REMINDER_NOTIFICATION_ID = 1001

// Channels exist from Android 8 (API 26), which is our minSdk, so no version check is needed.
fun createReminderChannel(context: Context) {
    val channel = NotificationChannel(
        REMINDER_CHANNEL_ID,
        context.getString(R.string.reminder_channel_name),
        NotificationManager.IMPORTANCE_DEFAULT
    ).apply {
        description = context.getString(R.string.reminder_channel_description)
    }
    context.getSystemService(NotificationManager::class.java)
        .createNotificationChannel(channel)
}

// Permission is checked through areNotificationsEnabled(), so the lint warning is safe to suppress.
@SuppressLint("MissingPermission")
fun showReminderNotification(context: Context, monthTotalText: String?) {
    val manager = NotificationManagerCompat.from(context)
    if (!manager.areNotificationsEnabled()) return

    val openApp = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        },
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    val text = if (monthTotalText != null) {
        context.getString(R.string.reminder_notification_text_total, monthTotalText)
    } else {
        context.getString(R.string.reminder_notification_text)
    }

    val notification = NotificationCompat.Builder(context, REMINDER_CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification)
        .setContentTitle(context.getString(R.string.reminder_notification_title))
        .setContentText(text)
        .setStyle(NotificationCompat.BigTextStyle().bigText(text))
        .setCategory(NotificationCompat.CATEGORY_REMINDER)
        .setContentIntent(openApp)
        .setAutoCancel(true)
        .build()

    manager.notify(REMINDER_NOTIFICATION_ID, notification)
}