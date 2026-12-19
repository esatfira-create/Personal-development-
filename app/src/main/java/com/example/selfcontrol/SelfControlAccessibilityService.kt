package com.example.selfcontrol

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class SelfControlAccessibilityService : AccessibilityService() {
    private lateinit var alerts: PrayerAlertManager
    private lateinit var lockManager: LockManager
    private var lastBlockActionTime = 0L
    private var lastLockLaunchTime = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        alerts = PrayerAlertManager(this)
        lockManager = LockManager(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (!::alerts.isInitialized) alerts = PrayerAlertManager(this)
        if (!::lockManager.isInitialized) lockManager = LockManager(this)

        val packageName = event.packageName?.toString() ?: return
        if (isSelfControlWindow(packageName, event)) return

        val root = rootInActiveWindow
        if (root?.packageName?.toString() == this.packageName) return

        if (lockManager.isFreePlanExpired()) {
            launchPinLock(PinLockActivity.MODE_EXPIRED)
            return
        }
        if (!lockManager.isProtectionEnabled()) return

        val screenText = extractScreenText(root, event)
        if (screenText.isBlank()) return

        val isSetupScreen = lockManager.isSystemPermissionSetupActive()
        val isProtectedSettingsScreen =
            BlockPolicy.isProtectedSettingsScreen(packageName, screenText)
        val isAccessibilityDisableScreen =
            BlockPolicy.isAccessibilityDisableScreen(packageName, screenText)
        if (isSetupScreen && isProtectedSettingsScreen) return

        if (isProtectedSettingsScreen) {
            if (isAccessibilityDisableScreen &&
                !lockManager.isMasterSessionActive() &&
                !lockManager.isAccessibilityDisableSessionActive()
            ) {
                launchPinLock(PinLockActivity.MODE_ACCESSIBILITY_DISABLE)
            } else if (!lockManager.isMasterSessionActive()) {
                launchPinLock(PinLockActivity.MODE_MASTER)
            }
            return
        }

        if (packageName.contains("settings", ignoreCase = true)) return

        if (!BlockPolicy.containsBlockedKeyword(screenText, lockManager.getKeywords())) return
        playNextPrayer()
    }

    private fun isSelfControlWindow(
        eventPackageName: String,
        event: AccessibilityEvent
    ): Boolean =
        eventPackageName == packageName ||
            event.className?.toString()?.startsWith("$packageName.") == true

    private fun playNextPrayer() {
        val now = SystemClock.elapsedRealtime()
        if (lastBlockActionTime != 0L &&
            now - lastBlockActionTime < BLOCK_DEBOUNCE_MILLIS
        ) return

        lastBlockActionTime = now
        performGlobalAction(GLOBAL_ACTION_BACK)
        alerts.play(lockManager.getSelectedSound())
    }

    private fun extractScreenText(
        root: AccessibilityNodeInfo?,
        event: AccessibilityEvent
    ): String = buildString {
        event.text.forEach { text ->
            if (!text.isNullOrBlank()) append(text).append(' ')
        }
        if (root != null) appendNodeText(root, this)
    }

    private fun appendNodeText(node: AccessibilityNodeInfo, output: StringBuilder) {
        node.text?.takeIf { it.isNotBlank() }?.let { output.append(it).append(' ') }
        node.contentDescription?.takeIf { it.isNotBlank() }?.let { output.append(it).append(' ') }
        for (index in 0 until node.childCount) {
            node.getChild(index)?.let { child -> appendNodeText(child, output) }
        }
    }

    private fun launchPinLock(mode: String) {
        val now = System.currentTimeMillis()
        if (now - lastLockLaunchTime < LOCK_LAUNCH_DEBOUNCE_MILLIS) return
        lastLockLaunchTime = now
        startActivity(Intent(this, PinLockActivity::class.java).apply {
            putExtra(PinLockActivity.EXTRA_LOCK_MODE, mode)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        })
    }

    override fun onInterrupt() {
        if (::alerts.isInitialized) alerts.stop()
    }

    override fun onDestroy() {
        if (::alerts.isInitialized) alerts.stop()
        super.onDestroy()
    }

    companion object {
        private const val BLOCK_DEBOUNCE_MILLIS = 2_500L
        private const val LOCK_LAUNCH_DEBOUNCE_MILLIS = 1_500L
    }
}
