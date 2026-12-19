package com.example.selfcontrol

import android.content.Context

class LockManager(context: Context) {

    private val prefs = context.getSharedPreferences("self_control_prefs", Context.MODE_PRIVATE)

    init {
        if (!prefs.contains(KEY_FIRST_RUN)) {
            prefs.edit().putLong(KEY_FIRST_RUN, System.currentTimeMillis()).apply()
        }
    }

    fun isProtectionEnabled(): Boolean = prefs.getBoolean(KEY_PROTECTION_ENABLED, true)

    fun setProtectionEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PROTECTION_ENABLED, enabled).apply()
    }

    fun isSubscriptionActive(): Boolean = prefs.getBoolean(KEY_SUB_ACTIVE, false)

    fun remainingTrialDays(): Long {
        if (isSubscriptionActive()) return 999L
        val firstRun = prefs.getLong(KEY_FIRST_RUN, System.currentTimeMillis())
        val elapsedDays = (System.currentTimeMillis() - firstRun) / (1000L * 60L * 60L * 24L)
        return (TRIAL_DAYS - elapsedDays).coerceAtLeast(0L)
    }

    fun isFreePlanExpired(): Boolean = remainingTrialDays() <= 0L

    fun verifyMasterKey(input: String): Boolean = input.trim() == PinLockActivity.MASTER_PIN

    fun verifyAndUnlockPlan(input: String): Boolean {
        val cleaned = input.trim().uppercase()
        val valid = cleaned == "SC-PRO-2026" || cleaned == "INFULACERET-VIP" || verifyMasterKey(input)
        if (valid) {
            prefs.edit()
                .putBoolean(KEY_SUB_ACTIVE, true)
                .putBoolean(KEY_PROTECTION_ENABLED, true)
                .apply()
        }
        return valid
    }

    fun addKeyword(keyword: String) {
        val cleaned = keyword.trim().lowercase()
        if (cleaned.isEmpty()) return
        val current = getKeywords().toMutableSet()
        current.add(cleaned)
        prefs.edit().putStringSet(KEY_KEYWORDS, current).apply()
    }

    fun getKeywords(): Set<String> =
        prefs.getStringSet(KEY_KEYWORDS, emptySet())?.toSet() ?: emptySet()

    companion object {
        private const val TRIAL_DAYS = 7L
        private const val KEY_FIRST_RUN = "first_run_ts"
        private const val KEY_SUB_ACTIVE = "sub_active"
        private const val KEY_PROTECTION_ENABLED = "protection_enabled"
        private const val KEY_KEYWORDS = "user_keywords"
    }
}
