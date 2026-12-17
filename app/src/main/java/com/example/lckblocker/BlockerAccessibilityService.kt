package com.example.lckblocker

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class BlockerAccessibilityService : AccessibilityService() {

    private lateinit var prayerAlertManager: PrayerAlertManager
    private var lastTriggerTime = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        prayerAlertManager = PrayerAlertManager(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (!::prayerAlertManager.isInitialized) {
            prayerAlertManager = PrayerAlertManager(this)
        }

        val packageName = event.packageName?.toString()
        if (packageName == this.packageName) return

        val collectedText = extractScreenText(rootInActiveWindow, event)
        if (collectedText.isBlank()) return

        if (BlockPolicy.isProtectedSettingsScreen(packageName, collectedText)) {
            openPinLockScreen()
            return
        }

        if (BlockPolicy.containsBlockedKeyword(collectedText)) {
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

    private fun openPinLockScreen() {
        val intent = Intent(this, PinLockActivity::class.java).apply {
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
        prayerAlertManager.stopPrayer()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::prayerAlertManager.isInitialized) {
            prayerAlertManager.stopPrayer()
        }
    }
}
