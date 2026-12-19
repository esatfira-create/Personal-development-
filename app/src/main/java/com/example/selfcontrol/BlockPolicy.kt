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
        val settingsPackage = packageName.orEmpty().lowercase()
        if (!settingsPackage.contains("settings")) return false
        val text = screenText.lowercase()
        return text.contains("device admin") || text.contains("device administrator")
    }

    fun isAccessibilityDisableScreen(packageName: String?, screenText: String): Boolean {
        val settingsPackage = packageName.orEmpty().lowercase()
        if (!settingsPackage.contains("settings")) return false
        val text = screenText.lowercase()
        val isSelfControlAccessibilityPage = text.contains("self control") &&
            (text.contains("accessibility") || text.contains("downloaded apps") ||
                text.contains("downloaded services") || text.contains("installed services"))
        return isSelfControlAccessibilityPage && isDeactivationAction(text)
    }

    fun isDeviceAdminDeactivationScreen(packageName: String?, screenText: String): Boolean {
        val settingsPackage = packageName.orEmpty().lowercase()
        if (!settingsPackage.contains("settings")) return false
        val text = screenText.lowercase()
        val isDeviceAdminPage =
            text.contains("device admin") || text.contains("device administrator")
        return isDeviceAdminPage && isDeactivationAction(text)
    }

    private fun isDeactivationAction(text: String): Boolean =
        listOf("turn off", "disable", "deactivate", "deactivate this", "stop")
            .any(text::contains)
}
