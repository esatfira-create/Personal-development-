package com.example.selfcontrol

import android.content.Context
import java.util.concurrent.TimeUnit

class LockManager(context: Context) {
    private val prefs = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    init {
        if (!prefs.contains(KEY_FIRST_RUN)) {
            prefs.edit().putLong(KEY_FIRST_RUN, System.currentTimeMillis()).apply()
        }
    }

    fun isProtectionEnabled(): Boolean = prefs.getBoolean(KEY_PROTECTION_ENABLED, true)

    fun setProtectionEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PROTECTION_ENABLED, enabled).apply()
    }

    fun isSubscriptionActive(): Boolean = prefs.getBoolean(KEY_SUBSCRIPTION_ACTIVE, false)

    fun remainingTrialDays(): Long {
        if (isSubscriptionActive()) return Long.MAX_VALUE
        val firstRun = prefs.getLong(KEY_FIRST_RUN, System.currentTimeMillis())
        val elapsed = System.currentTimeMillis() - firstRun
        val remaining = TimeUnit.DAYS.toMillis(TRIAL_DAYS) - elapsed
        if (remaining <= 0L) return 0L
        return (remaining + TimeUnit.DAYS.toMillis(1) - 1L) / TimeUnit.DAYS.toMillis(1)
    }

    fun isFreePlanExpired(): Boolean = !isSubscriptionActive() && remainingTrialDays() == 0L

    fun trialEndsAtMillis(): Long {
        val firstRun = prefs.getLong(KEY_FIRST_RUN, System.currentTimeMillis())
        return firstRun + TimeUnit.DAYS.toMillis(TRIAL_DAYS)
    }

    fun isTrialReminderSent(): Boolean = prefs.getBoolean(KEY_TRIAL_REMINDER_SENT, false)

    fun markTrialReminderSent() {
        prefs.edit().putBoolean(KEY_TRIAL_REMINDER_SENT, true).apply()
    }

    fun hasRequestedNotificationPermission(): Boolean =
        prefs.getBoolean(KEY_NOTIFICATION_PERMISSION_REQUESTED, false)

    fun markNotificationPermissionRequested() {
        prefs.edit().putBoolean(KEY_NOTIFICATION_PERMISSION_REQUESTED, true).apply()
    }

    fun hasShownAccessibilitySetupPrompt(): Boolean =
        prefs.getBoolean(KEY_ACCESSIBILITY_SETUP_PROMPT_SHOWN, false)

    fun markAccessibilitySetupPromptShown() {
        prefs.edit().putBoolean(KEY_ACCESSIBILITY_SETUP_PROMPT_SHOWN, true).apply()
    }

    fun beginSystemPermissionSetup() {
        prefs.edit()
            .putLong(KEY_PERMISSION_SETUP_UNTIL, System.currentTimeMillis() + PERMISSION_SETUP_MILLIS)
            .apply()
    }

    fun clearSystemPermissionSetup() {
        prefs.edit().remove(KEY_PERMISSION_SETUP_UNTIL).apply()
    }

    fun isSystemPermissionSetupActive(): Boolean =
        System.currentTimeMillis() < prefs.getLong(KEY_PERMISSION_SETUP_UNTIL, 0L)

    fun grantAccessibilityDisableSession() {
        prefs.edit()
            .putLong(KEY_ACCESSIBILITY_DISABLE_UNTIL, System.currentTimeMillis() + ACCESSIBILITY_DISABLE_MILLIS)
            .apply()
    }

    fun isAccessibilityDisableSessionActive(): Boolean =
        System.currentTimeMillis() < prefs.getLong(KEY_ACCESSIBILITY_DISABLE_UNTIL, 0L)

    fun verifyMasterPin(input: String): Boolean = input.trim() == MASTER_PIN
    fun verifyTurnOffKey(input: String): Boolean = input.trim() == TURN_OFF_KEY

    fun verifyAndUnlockPlan(input: String): Boolean {
        val normalized = input.trim().uppercase()
        if (normalized !in SUBSCRIPTION_KEYS) return false
        prefs.edit()
            .putBoolean(KEY_SUBSCRIPTION_ACTIVE, true)
            .putBoolean(KEY_PROTECTION_ENABLED, true)
            .apply()
        return true
    }

    fun grantMasterSession() {
        prefs.edit()
            .putLong(KEY_MASTER_SESSION_UNTIL, System.currentTimeMillis() + MASTER_SESSION_MILLIS)
            .apply()
    }

    fun isMasterSessionActive(): Boolean =
        System.currentTimeMillis() < prefs.getLong(KEY_MASTER_SESSION_UNTIL, 0L)

    fun getKeywords(): Set<String> =
        prefs.getStringSet(KEYWORDS, emptySet())?.toSet() ?: emptySet()

    fun addKeyword(keyword: String): Boolean {
        val cleaned = keyword.trim().lowercase()
        if (cleaned.isEmpty()) return false
        val keywords = getKeywords().toMutableSet()
        if (!keywords.add(cleaned)) return false
        prefs.edit().putStringSet(KEYWORDS, keywords).apply()
        return true
    }

    fun removeKeyword(keyword: String) {
        val keywords = getKeywords().toMutableSet()
        if (keywords.remove(keyword)) {
            prefs.edit().putStringSet(KEYWORDS, keywords).apply()
        }
    }

    fun getSelectedSound(): AlertSound {
        val saved = prefs.getString(KEY_SELECTED_SOUND, AlertSound.RANDOM_PRAYER.name)
        return AlertSound.entries.firstOrNull { it.name == saved } ?: AlertSound.RANDOM_PRAYER
    }

    fun setSelectedSound(sound: AlertSound) {
        prefs.edit().putString(KEY_SELECTED_SOUND, sound.name).apply()
    }

    companion object {
        private const val PREFERENCES_NAME = "self_control_prefs"
        private const val KEY_FIRST_RUN = "first_run_ts"
        private const val KEY_SUBSCRIPTION_ACTIVE = "subscription_active"
        private const val KEY_PROTECTION_ENABLED = "protection_enabled"
        private const val KEYWORDS = "user_keywords"
        private const val KEY_SELECTED_SOUND = "selected_sound"
        private const val KEY_MASTER_SESSION_UNTIL = "master_session_until"
        private const val KEY_TRIAL_REMINDER_SENT = "trial_reminder_sent"
        private const val KEY_NOTIFICATION_PERMISSION_REQUESTED = "notification_permission_requested"
        private const val KEY_ACCESSIBILITY_SETUP_PROMPT_SHOWN = "accessibility_setup_prompt_shown"
        private const val KEY_PERMISSION_SETUP_UNTIL = "permission_setup_until"
        private const val KEY_ACCESSIBILITY_DISABLE_UNTIL = "accessibility_disable_until"
        private const val TRIAL_DAYS = 6L
        private val MASTER_SESSION_MILLIS = TimeUnit.MINUTES.toMillis(5)
        private val PERMISSION_SETUP_MILLIS = TimeUnit.MINUTES.toMillis(10)
        private val ACCESSIBILITY_DISABLE_MILLIS = TimeUnit.SECONDS.toMillis(45)

        const val MASTER_PIN = "4829"
        const val TURN_OFF_KEY = "2948"
        private val SUBSCRIPTION_KEYS = setOf("SC-PRO-2026", "INFULACERET-VIP")
    }
}
