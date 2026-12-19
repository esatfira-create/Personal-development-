package com.example.selfcontrol

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var lockManager: LockManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        lockManager = LockManager(this)

        val btnAccessibility = findViewById<Button>(R.id.btnAccessibility)
        val btnDeviceAdmin = findViewById<Button>(R.id.btnDeviceAdmin)
        val btnUnlockScreen = findViewById<Button>(R.id.btnUnlockScreen)
        val etKeyword = findViewById<EditText>(R.id.etKeyword)
        val btnAddKeyword = findViewById<Button>(R.id.btnAddKeyword)

        btnAccessibility.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        btnDeviceAdmin.setOnClickListener {
            val adminComponent = ComponentName(this, SelfControlDeviceAdminReceiver::class.java)
            val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
                putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, getString(R.string.msg_admin_desc))
            }
            startActivity(intent)
        }

        btnUnlockScreen.setOnClickListener {
            val intent = Intent(this, PinLockActivity::class.java).apply {
                putExtra("LOCK_MODE", "EXPIRED")
            }
            startActivity(intent)
        }

        btnAddKeyword.setOnClickListener {
            val word = etKeyword.text?.toString()?.trim().orEmpty()
            if (word.isEmpty()) {
                Toast.makeText(this, getString(R.string.msg_keyword_empty), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            lockManager.addKeyword(word)
            etKeyword.text?.clear()
            Toast.makeText(this, getString(R.string.msg_keyword_added), Toast.LENGTH_SHORT).show()
            refreshUi()
        }
    }

    override fun onResume() {
        super.onResume()
        refreshUi()
    }

    private fun refreshUi() {
        val tvStatus = findViewById<TextView>(R.id.tvStatus)
        val tvTrialInfo = findViewById<TextView>(R.id.tvTrialInfo)
        val tvKeywordsList = findViewById<TextView>(R.id.tvKeywordsList)

        tvStatus.text = when {
            lockManager.isFreePlanExpired() -> getString(R.string.status_expired)
            lockManager.isProtectionEnabled() -> getString(R.string.status_active)
            else -> getString(R.string.status_disabled)
        }

        tvTrialInfo.text = if (lockManager.isSubscriptionActive()) {
            "Plan: Active Subscription"
        } else {
            "Free Trial Remaining: ${lockManager.remainingTrialDays()} days"
        }

        val words = lockManager.getKeywords()
        tvKeywordsList.text = if (words.isEmpty()) {
            "Custom keywords: none"
        } else {
            "Custom keywords: ${words.joinToString(", ")}"
        }
    }
}
