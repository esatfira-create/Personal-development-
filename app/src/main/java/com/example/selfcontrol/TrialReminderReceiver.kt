package com.example.selfcontrol

import android.Manifest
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

class TrialReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val lockManager = LockManager(context)
        if (lockManager.isSubscriptionActive() ||
            lockManager.isFreePlanExpired() ||
            lockManager.isTrialReminderSent()
        ) {
            TrialReminderScheduler.cancel(context)
            return
        }

        if (!canPostNotifications(context)) {
            TrialReminderScheduler.retryIfStillNeeded(context)
            return
        }

        createNotificationChannel(context)
        val subscribeIntent = PendingIntent.getActivity(
            context,
            SUBSCRIBE_REQUEST_CODE,
            Intent(context, TelegramOpenActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val openAppIntent = PendingIntent.getActivity(
            context,
            OPEN_APP_REQUEST_CODE,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.trial_reminder_title))
            .setContentText(context.getString(R.string.trial_reminder_message))
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(context.getString(R.string.trial_reminder_message))
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .addAction(
                0,
                context.getString(R.string.trial_reminder_subscribe),
                subscribeIntent
            )
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            lockManager.markTrialReminderSent()
            TrialReminderScheduler.cancel(context)
        } catch (_: SecurityException) {
            TrialReminderScheduler.retryIfStillNeeded(context)
        }
    }

    private fun canPostNotifications(context: Context): Boolean {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
    }

    private fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.trial_reminder_channel),
            NotificationManager.IMPORTANCE_HIGH
        )
        context.getSystemService(NotificationManager::class.java)
            ?.createNotificationChannel(channel)
    }

    companion object {
        private const val CHANNEL_ID = "trial_reminders"
        private const val NOTIFICATION_ID = 7001
        private const val OPEN_APP_REQUEST_CODE = 7002
        private const val SUBSCRIBE_REQUEST_CODE = 7003
    }
}

class TrialReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            TrialReminderScheduler.ensureScheduled(context)
        }
    }
}
