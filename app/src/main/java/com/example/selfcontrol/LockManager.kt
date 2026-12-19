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

    fun verifyMasterPin(input: String): Boolean = input.trim() == MASTER_PIN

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
        val saved = prefs.getString(KEY_SELECTED_SOUND, AlertSound.CALM_CHIME.name)
        return AlertSound.entries.firstOrNull { it.name == saved } ?: AlertSound.CALM_CHIME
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
        private const val TRIAL_DAYS = 7L
        private val MASTER_SESSION_MILLIS = TimeUnit.MINUTES.toMillis(5)

        const val MASTER_PIN = "4829"
        private val SUBSCRIPTION_KEYS = setOf("SC-PRO-2026", "INFULACERET-VIP")
    }
}
