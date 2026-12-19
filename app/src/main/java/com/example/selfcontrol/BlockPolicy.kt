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

    fun isProtectedSettingsScreen(packageName: String?, screenText: String): Boolean {
        val settingsPackage = packageName.orEmpty().lowercase()
        if (!settingsPackage.contains("settings")) return false
        val text = screenText.lowercase()
        return listOf(
            "accessibility",
            "device admin",
            "device administrator",
            "self control",
            "apps",
            "app info",
            "uninstall",
            "applications"
        ).any(text::contains)
    }

    fun isAccessibilityDisableScreen(packageName: String?, screenText: String): Boolean {
        val settingsPackage = packageName.orEmpty().lowercase()
        if (!settingsPackage.contains("settings")) return false
        val text = screenText.lowercase()
        return text.contains("self control") &&
            (text.contains("accessibility") || text.contains("downloaded apps") ||
                text.contains("downloaded services") || text.contains("installed services"))
    }
}
