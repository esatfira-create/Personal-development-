package com.example.selfcontrol

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup

class MainActivity : AppCompatActivity() {
    private lateinit var lockManager: LockManager
    private lateinit var soundSpinner: Spinner
    private var updatingSoundSelection = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        lockManager = LockManager(this)

        findViewById<MaterialButton>(R.id.btnAccessibility).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        findViewById<MaterialButton>(R.id.btnDeviceAdmin).setOnClickListener {
            requestDeviceAdmin()
        }
        findViewById<MaterialButton>(R.id.btnUnlockScreen).setOnClickListener {
            startActivity(Intent(this, PinLockActivity::class.java).apply {
                putExtra(PinLockActivity.EXTRA_LOCK_MODE, PinLockActivity.MODE_EXPIRED)
            })
        }
        findViewById<MaterialButton>(R.id.btnAddKeyword).setOnClickListener {
            addKeyword()
        }
        configureSoundPicker()
    }

    override fun onResume() {
        super.onResume()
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
            Toast.makeText(this, R.string.msg_admin_enabled, Toast.LENGTH_SHORT).show()
            return
        }
        startActivity(Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                getString(R.string.msg_admin_desc)
            )
        })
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
                status.text = getString(R.string.status_trial, lockManager.remainingTrialDays())
                trialInfo.setText(R.string.trial_info_remaining)
            }
        }

        findViewById<TextView>(R.id.tvAccessibilityStatus).setText(
            if (isAccessibilityServiceEnabled()) {
                R.string.accessibility_status_on
            } else {
                R.string.accessibility_status_off
            }
        )
        findViewById<TextView>(R.id.tvAdminStatus).setText(
            if (isDeviceAdminEnabled()) R.string.admin_status_on else R.string.admin_status_off
        )
        refreshKeywords()
        if (::soundSpinner.isInitialized) selectSavedSound()
    }

    private fun refreshKeywords() {
        val group = findViewById<ChipGroup>(R.id.chipGroupKeywords)
        group.removeAllViews()
        lockManager.getKeywords().sorted().forEach { keyword ->
            val chip = Chip(this).apply {
                text = keyword
                isCloseIconVisible = true
                setOnCloseIconClickListener {
                    lockManager.removeKeyword(keyword)
                    Toast.makeText(this@MainActivity, R.string.msg_keyword_deleted, Toast.LENGTH_SHORT).show()
                    refreshKeywords()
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
                info.packageName == packageName && info.name.endsWith(".SelfControlAccessibilityService")
            }
    }

    companion object {
        private const val MAX_KEYWORD_LENGTH = 48
    }
}
