package com.example.lckblocker // የራስህን package name አስተካክል

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.google.android.material.switchmaterial.SwitchMaterial

class MainActivity : AppCompatActivity() {

    private lateinit var lockManager: LockManager
    private lateinit var tvPlanBadge: TextView
    private lateinit var tvStatusValue: TextView
    private lateinit var tvKeywordsList: TextView
    private lateinit var switchProtection: SwitchMaterial

    private val masterLockLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                refreshUi()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        lockManager = LockManager(this)

        tvPlanBadge = findViewById(R.id.tvPlanBadge)
        tvStatusValue = findViewById(R.id.tvStatusValue)
        tvKeywordsList = findViewById(R.id.tvKeywordsList)
        switchProtection = findViewById(R.id.switchProtection)

        val btnLanguage = findViewById<Button>(R.id.btnLanguage)
        val btnGrantPermission = findViewById<Button>(R.id.btnGrantPermission)
        val etKeyword = findViewById<EditText>(R.id.etKeyword)
        val btnAddKeyword = findViewById<Button>(R.id.btnAddKeyword)
        val btnRequestMasterKey = findViewById<Button>(R.id.btnRequestMasterKey)
        val btnContactTelegram = findViewById<Button>(R.id.btnContactTelegram)

        btnLanguage.setOnClickListener {
            val currentTags = AppCompatDelegate.getApplicationLocales().toLanguageTags()
            val nextTag = if (currentTags.startsWith("am")) "en" else "am"
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(nextTag))
        }

        btnGrantPermission.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        btnAddKeyword.setOnClickListener {
            val word = etKeyword.text.toString()
            if (word.isNotBlank()) {
                lockManager.addKeyword(word)
                etKeyword.text.clear()
                renderKeywords()
            }
        }

        switchProtection.setOnCheckedChangeListener { _, isChecked ->
            if (!isChecked && lockManager.isProtectionEnabled()) {
                switchProtection.isChecked = true
                openLockScreen("MASTER")
            } else {
                lockManager.setProtectionEnabled(isChecked)
                refreshUi()
            }
        }

        btnRequestMasterKey.setOnClickListener {
            openLockScreen("MASTER")
        }

        btnContactTelegram.setOnClickListener {
            val tgIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://t.me/${LockManager.TELEGRAM_USERNAME}")
            )
            startActivity(tgIntent)
        }

        refreshUi()
    }

    override fun onResume() {
        super.onResume()
        if (lockManager.isFreePlanExpired()) {
            openLockScreen("EXPIRED")
        } else {
            refreshUi()
        }
    }

    private fun openLockScreen(mode: String) {
        val intent = Intent(this, PinLockActivity::class.java).apply {
            putExtra("LOCK_MODE", mode)
        }
        masterLockLauncher.launch(intent)
    }

    private fun refreshUi() {
        val enabled = lockManager.isProtectionEnabled()
        switchProtection.isChecked = enabled
        tvStatusValue.text = if (enabled) getString(R.string.status_active) else getString(R.string.status_paused)
        tvPlanBadge.text = if (lockManager.isFreePlanExpired()) {
            getString(R.string.plan_expired)
        } else {
            getString(R.string.plan_free_trial)
        }
        renderKeywords()
    }

    private fun renderKeywords() {
        val words = lockManager.getKeywords()
        tvKeywordsList.text = if (words.isEmpty()) {
            getString(R.string.no_keywords_yet)
        } else {
            words.joinToString(separator = "  •  ")
        }
    }
}
