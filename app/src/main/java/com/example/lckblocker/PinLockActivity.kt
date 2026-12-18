
package com.example.lckblocker

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class PinLockActivity : AppCompatActivity() {

    companion object {
        const val MASTER_PIN = "4829"
    }

    private lateinit var lockManager: LockManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pin_lock)

        lockManager = LockManager(this)
        val mode = intent.getStringExtra("LOCK_MODE") ?: "EXPIRED"

        val tvSubtitle = findViewById<TextView>(R.id.tvLockSubtitle)
        val etPinInput = findViewById<EditText>(R.id.etPinInput)
        val btnUnlockPin = findViewById<Button>(R.id.btnUnlockPin)
        val btnGoHome = findViewById<Button>(R.id.btnGoHome)

        tvSubtitle.text = if (mode == "MASTER") {
            getString(R.string.pin_subtitle_master)
        } else {
            getString(R.string.pin_subtitle_expired)
        }

        btnUnlockPin.setOnClickListener {
            val entered = etPinInput.text?.toString()?.trim().orEmpty()
            if (entered.isEmpty()) {
                Toast.makeText(this, getString(R.string.msg_wrong_key), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val unlocked = if (mode == "MASTER") {
                entered == MASTER_PIN || lockManager.verifyMasterKey(entered)
            } else {
                lockManager.verifyAndUnlockPlan(entered)
            }

            if (unlocked) {
                Toast.makeText(this, getString(R.string.msg_key_accepted), Toast.LENGTH_SHORT).show()
                if (mode == "MASTER") {
                    lockManager.setProtectionEnabled(false)
                }
                setResult(RESULT_OK)
                finish()
            } else {
                etPinInput.text?.clear()
                Toast.makeText(this, getString(R.string.msg_wrong_key), Toast.LENGTH_SHORT).show()
            }
        }

        btnGoHome.setOnClickListener {
            goHome()
        }
    }

    private fun goHome() {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)
        finish()
    }
}
