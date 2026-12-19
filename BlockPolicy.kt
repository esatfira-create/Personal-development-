package com.example.selfcontrol

object BlockPolicy {

    private val defaultBlockedKeywords = listOf(
        "nsfw",
        "porn",
        "xxx",
        "onlyfans",
        "adult video"
    )

    fun containsBlockedKeyword(text: String): Boolean {
        val lower = text.lowercase()
        return defaultBlockedKeywords.any { lower.contains(it) }
    }

    fun isProtectedSettingsScreen(packageName: String?, screenText: String): Boolean {
        if (packageName != "com.android.settings") return false
        val lower = screenText.lowercase()
        return lower.contains("accessibility") ||
            lower.contains("device admin") ||
            lower.contains("self control") ||
            lower.contains("apps")
    }
}
