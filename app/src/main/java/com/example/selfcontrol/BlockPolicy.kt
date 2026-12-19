package com.example.selfcontrol

object BlockPolicy {
    val defaultKeywords: Set<String> = setOf(
        "nsfw",
        "porn",
        "xxx",
        "onlyfans",
        "adult video"
    )

    fun containsBlockedKeyword(text: String, customKeywords: Collection<String> = emptyList()): Boolean {
        val normalizedText = text.lowercase()
        return (defaultKeywords + customKeywords.map(String::lowercase))
            .any { keyword -> keyword.isNotBlank() && normalizedText.contains(keyword) }
    }

    fun isDeviceAdminSettingsScreen(packageName: String?, screenText: String): Boolean {
        if (!isSettingsPackage(packageName)) return false
        val text = normalizeSettingsSignals(screenText)
        return text.contains("device admin") || text.contains("device administrator")
    }

    fun isAccessibilitySettingsPage(packageName: String?, screenSignals: String): Boolean {
        if (!isSettingsPackage(packageName)) return false
        val text = normalizeSettingsSignals(screenSignals)
        return text.contains("accessibility") || text.contains("accessibility service")
    }

    fun isAccessibilityMasterKeyScreen(
        packageName: String?,
        screenSignals: String,
        recentlyOnAccessibilityPage: Boolean
    ): Boolean {
        if (!isSettingsPackage(packageName)) return false
        val text = normalizeSettingsSignals(screenSignals)
        val selfControlEntry = text.contains("self control") &&
            (text.contains("accessibility") || text.contains("service"))
        val installedAppsPage = listOf(
            "app info",
            "installed apps",
            "downloaded apps",
            "installed services",
            "downloaded services",
            "apps with accessibility",
            "accessibility service settings"
        ).any(text::contains)
        val accessibilityContext = text.contains("accessibility") ||
            text.contains("accessibility service") ||
            recentlyOnAccessibilityPage
        return selfControlEntry ||
            (installedAppsPage && accessibilityContext)
    }

    fun isAccessibilityDisableScreen(packageName: String?, screenSignals: String): Boolean {
        if (!isSettingsPackage(packageName)) return false
        val text = normalizeSettingsSignals(screenSignals)
        val isSelfControlAccessibilityEntry = text.contains("self control") &&
            (text.contains("accessibility") || text.contains("service"))
        return isSelfControlAccessibilityEntry && isDeactivationAction(text)
    }

    fun isDeviceAdminDeactivationScreen(packageName: String?, screenText: String): Boolean {
        if (!isSettingsPackage(packageName)) return false
        val text = normalizeSettingsSignals(screenText)
        val isDeviceAdminPage =
            text.contains("device admin") || text.contains("device administrator")
        return isDeviceAdminPage && isDeactivationAction(text)
    }

    private fun isSettingsPackage(packageName: String?): Boolean =
        packageName.orEmpty().contains("settings", ignoreCase = true)

    private fun normalizeSettingsSignals(signals: String): String =
        signals.lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()

    private fun isDeactivationAction(text: String): Boolean =
        listOf("turn off", "disable", "deactivate", "deactivate this", "stop")
            .any(text::contains)
}
