package com.example.lckblocker // የራስህን package name አስተካክል

import android.content.Context
import java.util.concurrent.TimeUnit

class LockManager(context: Context) {

    private val prefs = context.getSharedPreferences("lckblocker_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_FIRST_RUN = "first_run_ts"
        private const val KEY_PLAN_UNLOCKED = "plan_unlocked"
        private const val KEY_PROTECTION_ENABLED = "protection_enabled"
        private const val KEY_KEYWORDS = "blocked_keywords"

        // የነጻ ጊዜ 3 ቀን (ለሙከራ 1 ደቂቃ ማድረግ ትችላለህ)
        private val FREE_PLAN_DURATION_MS = TimeUnit.DAYS.toMillis(3)

        // የቴሌግራም አድራሻህ
        const val TELEGRAM_USERNAME = "InfulacerET"

        // ለሙከራ የተቀመጡ Keys (በኋላ እንደፍላጎትህ ቀይራቸው)
        private const val VALID_SUBSCRIPTION_KEY = "PRO2026"
        private const val VALID_MASTER_KEY = "MASTER999"
    }

    init {
        if (!prefs.contains(KEY_FIRST_RUN)) {
            prefs.edit().putLong(KEY_FIRST_RUN, System.currentTimeMillis()).apply()
        }
    }

    fun isFreePlanExpired(): Boolean {
        if (prefs.getBoolean(KEY_PLAN_UNLOCKED, false)) return false
        val firstRun = prefs.getLong(KEY_FIRST_RUN, System.currentTimeMillis())
        return (System.currentTimeMillis() - firstRun) >= FREE_PLAN_DURATION_MS
    }

    fun verifyAndUnlockPlan(inputKey: String): Boolean {
        val clean = inputKey.trim()
        if (clean.equals(VALID_SUBSCRIPTION_KEY, ignoreCase = false)) {
            prefs.edit().putBoolean(KEY_PLAN_UNLOCKED, true).apply()
            return true
        }
        return false
    }

    fun verifyMasterKey(inputKey: String): Boolean {
        return inputKey.trim().equals(VALID_MASTER_KEY, ignoreCase = false)
    }

    fun setProtectionEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PROTECTION_ENABLED, enabled).apply()
    }

    fun isProtectionEnabled(): Boolean {
        return prefs.getBoolean(KEY_PROTECTION_ENABLED, true)
    }

    fun addKeyword(word: String) {
        val cleaned = word.trim().lowercase()
        if (cleaned.isEmpty()) return
        val current = getKeywords().toMutableSet()
        current.add(cleaned)
        prefs.edit().putStringSet(KEY_KEYWORDS, current).apply()
    }

    fun getKeywords(): Set<String> {
        return prefs.getStringSet(KEY_KEYWORDS, emptySet()) ?: emptySet()
    }
}
