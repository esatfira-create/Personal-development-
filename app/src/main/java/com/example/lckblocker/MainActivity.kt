package com.example.lckblocker

import android.Manifest
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var prayerAlertManager: PrayerAlertManager
    private lateinit var devicePolicyManager: DevicePolicyManager
    private lateinit var adminComponent: ComponentName

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prayerAlertManager = PrayerAlertManager(this)
        devicePolicyManager = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        adminComponent = ComponentName(this, LckDeviceAdminReceiver::class.java)

        recordStartTimeIfNeeded()
        requestNotificationPermissionIfNeeded()

        val btnEnableAccessibility = findViewById<Button>(R.id.btnEnableAccessibility)
        val btnEnableDeviceAdmin = findViewById<Button>(R.id.btnEnableDeviceAdmin)
        val btnBatterySettings = findViewById<Button>(R.id.btnBatterySettings)
        val btnTestPrayer = findViewById<Button>(R.id.btnTestPrayer)

        btnEnableAccessibility.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        btnEnableDeviceAdmin.setOnClickListener {
            if (devicePolicyManager.isAdminActive(adminComponent)) {
                Toast.makeText(this, "Device Admin አስቀድሞ በርቷል", Toast.LENGTH_SHORT).show()
            } else {
                val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                    putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
                    putExtra(
                        DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                        "lckblocker በቀላሉ እንዳይጠፋ እና ራስ-ቁጥጥር እንዲቀጥል Device Admin ይፈልጋል።"
                    )
                }
                startActivity(intent)
            }
        }

        btnBatterySettings.setOnClickListener {
            try {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            } catch (_: Exception) {
                startActivity(Intent(Settings.ACTION_SETTINGS))
            }
        }

        btnTestPrayer.setOnClickListener {
            prayerAlertManager.playNextPrayer()
        }

        updateStatusSummary()
    }

    override fun onResume() {
        super.onResume()
        updateStatusSummary()
    }

    private fun recordStartTimeIfNeeded() {
        val prefs = getSharedPreferences("lckblocker_prefs", Context.MODE_PRIVATE)
        if (!prefs.contains("start_time_ms")) {
            prefs.edit().putLong("start_time_ms", System.currentTimeMillis()).apply()
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun isAccessibilityEnabled(): Boolean {
        val enabledServices = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ).orEmpty()
        return enabledServices.contains(packageName, ignoreCase = true)
    }

    private fun updateStatusSummary() {
        val tvStatus = findViewById<TextView>(R.id.tvStatusSummary)
        val accStatus = if (isAccessibilityEnabled()) "በርቷል ✅" else "ጠፍቷል ❌"
        val adminStatus = if (devicePolicyManager.isAdminActive(adminComponent)) "በርቷል ✅" else "ጠፍቷል ❌"
        tvStatus.text = "Accessibility: $accStatus\nDevice Admin (Uninstall Lock): $adminStatus"
    }

    override fun onDestroy() {
        super.onDestroy()
        prayerAlertManager.stopPrayer()
    }
}
