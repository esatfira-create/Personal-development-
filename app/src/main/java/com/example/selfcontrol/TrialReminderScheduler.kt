package com.example.selfcontrol

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.concurrent.TimeUnit

object TrialReminderScheduler {
    private val oneDayMillis = TimeUnit.DAYS.toMillis(1)

    fun ensureScheduled(context: Context) {
        val lockManager = LockManager(context)
        if (lockManager.isSubscriptionActive() ||
            lockManager.isFreePlanExpired() ||
            lockManager.isTrialReminderSent()
        ) {
            cancel(context)
            return
        }

        val now = System.currentTimeMillis()
        val reminderAt = lockManager.trialEndsAtMillis() - oneDayMillis
        val triggerAt = if (reminderAt <= now) now + MINIMUM_DELAY_MILLIS else reminderAt
        schedule(context, triggerAt)
    }

    fun retryIfStillNeeded(context: Context) {
        val lockManager = LockManager(context)
        if (lockManager.isSubscriptionActive() ||
            lockManager.isFreePlanExpired() ||
            lockManager.isTrialReminderSent()
        ) {
            cancel(context)
            return
        }

        val retryAt = minOf(
            System.currentTimeMillis() + RETRY_DELAY_MILLIS,
            lockManager.trialEndsAtMillis()
        )
        schedule(context, retryAt)
    }

    fun cancel(context: Context) {
        alarmManager(context)?.cancel(pendingIntent(context))
    }

    private fun schedule(context: Context, triggerAtMillis: Long) {
        alarmManager(context)?.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent(context)
        )
    }

    private fun alarmManager(context: Context): AlarmManager? =
        context.getSystemService(AlarmManager::class.java)

    private fun pendingIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            Intent(context, TrialReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private const val REQUEST_CODE = 7614
    private const val MINIMUM_DELAY_MILLIS = 1_000L
    private val RETRY_DELAY_MILLIS = TimeUnit.HOURS.toMillis(4)
}
