package com.example.lckblocker

object BlockPolicy {

    private val blockedKeywords = listOf(
        "porn",
        "xxx",
        "xnxx",
        "xvideos",
        "sex",
        "nsfw",
        "18+",
        "erotic"
    )

    private val protectedSettingKeywords = listOf(
        "device admin",
        "device administrators",
        "accessibility",
        "app info",
        "application info",
        "uninstall",
        "lckblocker"
    )

    fun containsBlockedKeyword(text: String?): Boolean {
        if (text.isNullOrBlank()) return false
        val normalized = text.lowercase()
        return blockedKeywords.any { normalized.contains(it) }
    }

    fun isProtectedSettingsScreen(packageName: String?, screenText: String?): Boolean {
        val pkg = packageName?.lowercase().orEmpty()
        val text = screenText?.lowercase().orEmpty()
        val isSettingsPackage = pkg.contains("settings") || pkg.contains("packageinstaller")
        if (!isSettingsPackage && text.isBlank()) return false
        return protectedSettingKeywords.any { text.contains(it) }
    }
}
