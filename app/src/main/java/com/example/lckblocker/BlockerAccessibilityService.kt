package com.example.lckblocker

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class BlockerAccessibilityService : AccessibilityService() {

    private lateinit var prayerAlertManager: PrayerAlertManager
    private lateinit var lockManager: LockManager
    private var lastTriggerTime = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        prayerAlertManager = PrayerAlertManager(this)
        lockManager = LockManager(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (!::prayerAlertManager.isInitialized) {
            prayerAlertManager = PrayerAlertManager(this)
        }
        if (!::lockManager.isInitialized) {
            lockManager = LockManager(this)
        }

        val packageName = event.packageName?.toString()
        if (packageName == this.packageName) return

        // የነጻ ጊዜ ካለቀ ወይም ጥበቃው በMaster Key ከጠፋ አይከልክልም
        if (!lockManager.isProtectionEnabled() || lockManager.isFreePlanExpired()) return

        val collectedText = extractScreenText(rootInActiveWindow, event)
        if (collectedText.isBlank()) return

        // የተጠበቀ የSettings ገጽ ከተከፈተ Master Key ይጠይቃል
        if (BlockPolicy.isProtectedSettingsScreen(packageName, collectedText)) {
            openPinLockScreen("MASTER")
            return
        }

        // ከBlockPolicy ወይም ተጠቃሚው ከUI የጨመረው ቃል ካለ ይፈትሻል
        val lowerText = collectedText.lowercase()
        val hasUserKeyword = lockManager.getKeywords().any { word ->
            word.isNotBlank() && lowerText.contains(word)
        }

        if (BlockPolicy.containsBlockedKeyword(collectedText) || hasUserKeyword) {
            val now = System.currentTimeMillis()
            if (now - lastTriggerTime > 2500L) {
                lastTriggerTime = now
                prayerAlertManager.playNextPrayer()
                goHomeScreen()
            }
        }
    }

    private fun extractScreenText(root: AccessibilityNodeInfo?, event: AccessibilityEvent): String {
        val sb = StringBuilder()

        event.text?.forEach { charSeq ->
            if (!charSeq.isNullOrBlank()) {
                sb.append(charSeq).append(' ')
            }
        }

        if (root != null) {
            collectNodeText(root, sb)
        }
        return sb.toString()
    }

    private fun collectNodeText(node: AccessibilityNodeInfo, sb: StringBuilder) {
        node.text?.let {
            if (it.isNotBlank()) sb.append(it).append(' ')
        }
        node.contentDescription?.let {
            if (it.isNotBlank()) sb.append(it).append(' ')
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            collectNodeText(child, sb)
        }
    }

    private fun openPinLockScreen(mode: String) {
        val intent = Intent(this, PinLockActivity::class.java).apply {
            putExtra("LOCK_MODE", mode)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        startActivity(intent)
    }

    private fun goHomeScreen() {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)
    }

    override fun onInterrupt() {
        if (::prayerAlertManager.isInitialized) {
            prayerAlertManager.stopPrayer()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::prayerAlertManager.isInitialized) {
            prayerAlertManager.stopPrayer()
        }
    }
}

