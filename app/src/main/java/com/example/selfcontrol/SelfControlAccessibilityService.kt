package com.example.selfcontrol

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class SelfControlAccessibilityService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var alerts: PrayerAlertManager
    private lateinit var lockManager: LockManager
    private var lastBlockActionTime = 0L
    private var lastLockLaunchTime = 0L
    private var lastAccessibilitySettingsTime = 0L
    private var accessibilityMasterPromptActive = false
    private var pendingBlockPackage: String? = null
    private var pendingBlockAction: Runnable? = null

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
        if (isSelfControlWindow(packageName, event)) {
            cancelPendingBlock()
            return
        }

        val root = rootInActiveWindow
        if (root?.packageName?.toString() == this.packageName) {
            cancelPendingBlock()
            return
        }
        if (pendingBlockPackage != null && pendingBlockPackage != packageName) {
            cancelPendingBlock()
        }

        if (lockManager.isFreePlanExpired()) {
            launchPinLock(PinLockActivity.MODE_EXPIRED)
            return
        }
        if (!lockManager.isProtectionEnabled()) return

        val screenText = extractScreenText(root, event)
        val settingsSignals = extractSettingsSignals(root, event)
        if (screenText.isBlank() && settingsSignals.isBlank()) return
        val now = SystemClock.elapsedRealtime()
        val recentlyOnAccessibilityPage =
            now - lastAccessibilitySettingsTime <= ACCESSIBILITY_NAVIGATION_WINDOW_MILLIS

        val isSetupScreen = lockManager.isSystemPermissionSetupActive()
        val isDeviceAdminSettingsScreen =
            BlockPolicy.isDeviceAdminSettingsScreen(packageName, settingsSignals)
        val isAccessibilitySettingsPage =
            BlockPolicy.isAccessibilitySettingsPage(packageName, settingsSignals)
        val isAccessibilityMasterKeyScreen =
            BlockPolicy.isAccessibilityMasterKeyScreen(
                packageName,
                settingsSignals,
                recentlyOnAccessibilityPage
            )
        val isAccessibilityDisableScreen =
            BlockPolicy.isAccessibilityDisableScreen(packageName, settingsSignals)
        val isDeviceAdminDeactivationScreen =
            BlockPolicy.isDeviceAdminDeactivationScreen(packageName, settingsSignals)
        if (isAccessibilitySettingsPage) {
            lastAccessibilitySettingsTime = now
        }
        val shouldRequireAccessibilityMasterKey =
            isAccessibilityMasterKeyScreen || isAccessibilityDisableScreen
        if (isSetupScreen && (isDeviceAdminSettingsScreen || isAccessibilitySettingsPage)) {
            cancelPendingBlock()
            return
        }

        if (shouldRequireAccessibilityMasterKey) {
            cancelPendingBlock()
            if (lockManager.isMasterSessionActive()) {
                accessibilityMasterPromptActive = false
            } else if (!accessibilityMasterPromptActive) {
                accessibilityMasterPromptActive = true
                launchPinLock(PinLockActivity.MODE_MASTER)
            }
            return
        }
        if (!isAccessibilitySettingsPage && !recentlyOnAccessibilityPage) {
            accessibilityMasterPromptActive = false
        }

        if (isDeviceAdminSettingsScreen || isDeviceAdminDeactivationScreen) {
            cancelPendingBlock()
            if (!lockManager.isMasterSessionActive()) {
                launchPinLock(PinLockActivity.MODE_MASTER)
            }
            return
        }

        if (packageName.contains("settings", ignoreCase = true)) {
            cancelPendingBlock()
            return
        }

        if (BlockPolicy.containsBlockedKeyword(screenText, lockManager.getKeywords())) {
            schedulePrayerIfStillBlocked(packageName)
        } else {
            cancelPendingBlock()
        }
    }

    private fun isSelfControlWindow(
        eventPackageName: String,
        event: AccessibilityEvent
    ): Boolean =
        eventPackageName == packageName ||
            event.className?.toString()?.startsWith("$packageName.") == true

    private fun schedulePrayerIfStillBlocked(packageName: String) {
        if (pendingBlockPackage == packageName && pendingBlockAction != null) return
        cancelPendingBlock()

        val action = Runnable {
            pendingBlockAction = null
            pendingBlockPackage = null
            if (!isRestrictedWordStillVisible(packageName)) return@Runnable
            playNextPrayer()
        }
        pendingBlockPackage = packageName
        pendingBlockAction = action
        handler.postDelayed(action, BLOCK_CONFIRMATION_DELAY_MILLIS)
    }

    private fun isRestrictedWordStillVisible(expectedPackage: String): Boolean {
        if (!lockManager.isProtectionEnabled() ||
            expectedPackage == packageName ||
            expectedPackage.contains("settings", ignoreCase = true)
        ) return false

        val root = rootInActiveWindow ?: return false
        if (root.packageName?.toString() != expectedPackage ||
            root.packageName?.toString() == this.packageName
        ) return false

        return BlockPolicy.containsBlockedKeyword(
            extractNodeText(root),
            lockManager.getKeywords()
        )
    }

    private fun cancelPendingBlock() {
        pendingBlockAction?.let(handler::removeCallbacks)
        pendingBlockAction = null
        pendingBlockPackage = null
    }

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

    private fun extractNodeText(root: AccessibilityNodeInfo): String =
        buildString { appendNodeText(root, this) }

    private fun extractSettingsSignals(
        root: AccessibilityNodeInfo?,
        event: AccessibilityEvent
    ): String = buildString {
        event.text.forEach { text ->
            if (!text.isNullOrBlank()) append(text).append(' ')
        }
        event.contentDescription?.takeIf { it.isNotBlank() }?.let { append(it).append(' ') }
        event.className?.takeIf { it.isNotBlank() }?.let { append(it).append(' ') }
        if (root != null) appendNodeSettingsSignals(root, this)
    }

    private fun appendNodeSettingsSignals(node: AccessibilityNodeInfo, output: StringBuilder) {
        node.text?.takeIf { it.isNotBlank() }?.let { output.append(it).append(' ') }
        node.contentDescription?.takeIf { it.isNotBlank() }?.let { output.append(it).append(' ') }
        node.viewIdResourceName?.takeIf { it.isNotBlank() }?.let { output.append(it).append(' ') }
        node.className?.takeIf { it.isNotBlank() }?.let { output.append(it).append(' ') }
        for (index in 0 until node.childCount) {
            node.getChild(index)?.let { child -> appendNodeSettingsSignals(child, output) }
        }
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
        cancelPendingBlock()
        if (::alerts.isInitialized) alerts.stop()
    }

    override fun onDestroy() {
        cancelPendingBlock()
        if (::alerts.isInitialized) alerts.stop()
        super.onDestroy()
    }

    companion object {
        private const val ACCESSIBILITY_NAVIGATION_WINDOW_MILLIS = 30_000L
        private const val BLOCK_CONFIRMATION_DELAY_MILLIS = 4_000L
        private const val BLOCK_DEBOUNCE_MILLIS = 2_500L
        private const val LOCK_LAUNCH_DEBOUNCE_MILLIS = 1_500L
    }
}
