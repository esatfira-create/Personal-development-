package com.example.selfcontrol

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.accessibility.AccessibilityManager
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup

class MainActivity : AppCompatActivity() {
    private lateinit var lockManager: LockManager
    private lateinit var soundSpinner: Spinner
    private var updatingSoundSelection = false
    private var keywordsVisible = false
    private var notificationPermissionFlowReady = false
    private var accessibilityPromptShowing = false
    private val notificationPermissionRequest = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        TrialReminderScheduler.ensureScheduled(this)
        notificationPermissionFlowReady = true
        maybeShowAccessibilitySetupPrompt()
    }
    private val deviceAdminDisableResult = registerForActivityResult(StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK &&
            result.data?.getStringExtra(PinLockActivity.EXTRA_LOCK_MODE) ==
            PinLockActivity.MODE_DEVICE_ADMIN_DISABLE
        ) {
            val component = ComponentName(this, SelfControlDeviceAdminReceiver::class.java)
            val manager = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
            if (manager.isAdminActive(component)) manager.removeActiveAdmin(component)
        }
        refreshUi()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        lockManager = LockManager(this)
        TrialReminderScheduler.ensureScheduled(this)
        requestNotificationPermissionIfNeeded()

        findViewById<MaterialButton>(R.id.btnDeviceAdmin).setOnClickListener {
            requestDeviceAdmin()
        }
        findViewById<MaterialButton>(R.id.btnUnlockScreen).setOnClickListener {
            startActivity(Intent(this, PinLockActivity::class.java).apply {
                putExtra(
                    PinLockActivity.EXTRA_LOCK_MODE,
                    if (lockManager.isFreePlanExpired()) {
                        PinLockActivity.MODE_EXPIRED
                    } else {
                        PinLockActivity.MODE_SUBSCRIPTION
                    }
                )
            })
        }
        findViewById<MaterialButton>(R.id.btnAddKeyword).setOnClickListener {
            addKeyword()
        }
        findViewById<MaterialButton>(R.id.btnSeeKeywords).setOnClickListener {
            keywordsVisible = !keywordsVisible
            refreshKeywords()
        }
        findViewById<TextView>(R.id.tvContactHandle).setOnClickListener {
            TelegramSupport.open(this)
        }
        configureSoundPicker()
    }

    override fun onResume() {
        super.onResume()
        lockManager.clearSystemPermissionSetup()
        TrialReminderScheduler.ensureScheduled(this)
        maybeShowAccessibilitySetupPrompt()
        refreshUi()
    }

    private fun configureSoundPicker() {
        soundSpinner = findViewById(R.id.spinnerSound)
        val labels = AlertSound.entries.map { getString(it.labelResource) }
        soundSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            labels
        )
        soundSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: android.widget.AdapterView<*>?,
                view: android.view.View?,
                position: Int,
                id: Long
            ) {
                if (!updatingSoundSelection) {
                    lockManager.setSelectedSound(AlertSound.entries[position])
                }
            }

            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
        }
        selectSavedSound()
    }

    private fun selectSavedSound() {
        updatingSoundSelection = true
        soundSpinner.setSelection(AlertSound.entries.indexOf(lockManager.getSelectedSound()))
        updatingSoundSelection = false
    }

    private fun requestDeviceAdmin() {
        val adminComponent = ComponentName(this, SelfControlDeviceAdminReceiver::class.java)
        val policyManager = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        if (policyManager.isAdminActive(adminComponent)) {
            deviceAdminDisableResult.launch(Intent(this, PinLockActivity::class.java).apply {
                putExtra(
                    PinLockActivity.EXTRA_LOCK_MODE,
                    PinLockActivity.MODE_DEVICE_ADMIN_DISABLE
                )
            })
            return
        }
        lockManager.beginSystemPermissionSetup()
        try {
            startActivity(Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
                putExtra(
                    DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                    getString(R.string.msg_admin_desc)
                )
            })
        } catch (_: android.content.ActivityNotFoundException) {
            lockManager.clearSystemPermissionSetup()
            Toast.makeText(this, R.string.msg_admin_settings_unavailable, Toast.LENGTH_LONG).show()
        } catch (_: SecurityException) {
            lockManager.clearSystemPermissionSetup()
            Toast.makeText(this, R.string.msg_admin_settings_unavailable, Toast.LENGTH_LONG).show()
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionFlowReady = true
            return
        }
        val permission = android.Manifest.permission.POST_NOTIFICATIONS
        if (ContextCompat.checkSelfPermission(this, permission) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            notificationPermissionFlowReady = true
            return
        }
        if (lockManager.hasRequestedNotificationPermission()) {
            notificationPermissionFlowReady = true
            return
        }
        lockManager.markNotificationPermissionRequested()
        notificationPermissionRequest.launch(permission)
    }

    private fun maybeShowAccessibilitySetupPrompt() {
        if (!::lockManager.isInitialized || !notificationPermissionFlowReady) return
        if (accessibilityPromptShowing || lockManager.hasShownAccessibilitySetupPrompt() ||
            isAccessibilityServiceEnabled()
        ) return

        accessibilityPromptShowing = true
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(R.string.accessibility_setup_title)
            .setMessage(R.string.accessibility_setup_message)
            .setPositiveButton(R.string.accessibility_setup_allow) { _, _ ->
                lockManager.markAccessibilitySetupPromptShown()
                lockManager.beginSystemPermissionSetup()
                try {
                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                } catch (_: android.content.ActivityNotFoundException) {
                    lockManager.clearSystemPermissionSetup()
                    Toast.makeText(
                        this,
                        R.string.msg_accessibility_settings_unavailable,
                        Toast.LENGTH_LONG
                    ).show()
                } catch (_: SecurityException) {
                    lockManager.clearSystemPermissionSetup()
                    Toast.makeText(
                        this,
                        R.string.msg_accessibility_settings_unavailable,
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
            .setNegativeButton(R.string.accessibility_setup_not_now, null)
            .show()
            .setOnDismissListener { accessibilityPromptShowing = false }
    }

    private fun addKeyword() {
        val field = findViewById<EditText>(R.id.etKeyword)
        val word = field.text?.toString()?.trim().orEmpty()
        if (word.isEmpty()) {
            Toast.makeText(this, R.string.msg_keyword_empty, Toast.LENGTH_SHORT).show()
            return
        }
        if (word.length > MAX_KEYWORD_LENGTH) {
            Toast.makeText(this, R.string.msg_keyword_too_long, Toast.LENGTH_SHORT).show()
            return
        }
        if (!lockManager.addKeyword(word)) {
            Toast.makeText(this, R.string.msg_keyword_duplicate, Toast.LENGTH_SHORT).show()
            return
        }
        field.text?.clear()
        Toast.makeText(this, R.string.msg_keyword_added, Toast.LENGTH_SHORT).show()
        refreshKeywords()
    }

    private fun refreshUi() {
        val status = findViewById<TextView>(R.id.tvStatus)
        val trialInfo = findViewById<TextView>(R.id.tvTrialInfo)
        when {
            lockManager.isSubscriptionActive() -> {
                status.setText(R.string.status_active)
                trialInfo.setText(R.string.trial_info_active)
            }
            lockManager.isFreePlanExpired() -> {
                status.setText(R.string.status_locked)
                trialInfo.setText(R.string.trial_info_expired)
            }
            else -> {
                val daysLeft = lockManager.remainingTrialDays().toInt()
                if (daysLeft <= 1) {
                    status.text = getString(R.string.status_trial, daysLeft)
                    trialInfo.text = resources.getQuantityString(
                        R.plurals.trial_days_remaining,
                        daysLeft,
                        daysLeft
                    )
                } else {
                    status.setText(R.string.status_active)
                    trialInfo.text = ""
                }
            }
        }
        val subscriptionEntry = findViewById<MaterialButton>(R.id.btnUnlockScreen)
        subscriptionEntry.visibility = when {
            lockManager.isSubscriptionActive() -> View.GONE
            lockManager.isFreePlanExpired() || lockManager.remainingTrialDays() <= 1L -> View.VISIBLE
            else -> View.GONE
        }
        subscriptionEntry.setText(R.string.btn_enter_subscription)

        val adminEnabled = isDeviceAdminEnabled()
        findViewById<View>(R.id.adminControls).visibility = View.VISIBLE
        findViewById<TextView>(R.id.tvAdminStatus).setText(
            if (adminEnabled) R.string.permission_admin_enabled
            else R.string.permission_admin_disabled
        )
        findViewById<MaterialButton>(R.id.btnDeviceAdmin).setText(
            if (adminEnabled) R.string.btn_turn_off_device_admin
            else R.string.btn_turn_on_device_admin
        )
        refreshKeywords()
        if (::soundSpinner.isInitialized) selectSavedSound()
    }

    private fun refreshKeywords() {
        val group = findViewById<ChipGroup>(R.id.chipGroupKeywords)
        val toggle = findViewById<MaterialButton>(R.id.btnSeeKeywords)
        group.removeAllViews()
        val keywords = lockManager.getKeywords().sorted()
        group.visibility = if (keywordsVisible) View.VISIBLE else View.GONE
        toggle.setText(
            if (keywordsVisible) R.string.btn_hide_keywords else R.string.btn_see_keywords
        )
        toggle.isEnabled = keywords.isNotEmpty()
        if (keywords.isEmpty()) {
            keywordsVisible = false
            group.visibility = View.GONE
            toggle.setText(R.string.btn_see_keywords)
        }
        keywords.forEach { keyword ->
            val chip = Chip(this).apply {
                text = keyword
                isCloseIconVisible = true
                setOnCloseIconClickListener {
                    startActivity(Intent(this@MainActivity, PinLockActivity::class.java).apply {
                        putExtra(PinLockActivity.EXTRA_LOCK_MODE, PinLockActivity.MODE_KEYWORD_DELETE)
                        putExtra(PinLockActivity.EXTRA_KEYWORD, keyword)
                    })
                }
            }
            group.addView(chip)
        }
    }

    private fun isDeviceAdminEnabled(): Boolean {
        val manager = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        return manager.isAdminActive(ComponentName(this, SelfControlDeviceAdminReceiver::class.java))
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val manager = getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        return manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { service ->
                val info = service.resolveInfo.serviceInfo
                info.packageName == packageName &&
                    info.name.endsWith(".SelfControlAccessibilityService")
            }
    }

    companion object {
        private const val MAX_KEYWORD_LENGTH = 48
    }
}
