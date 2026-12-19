package com.example.selfcontrol

import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton

class PinLockActivity : AppCompatActivity() {
    private lateinit var lockManager: LockManager
    private var lockMode: String = MODE_EXPIRED

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pin_lock)
        lockManager = LockManager(this)
        lockMode = intent.getStringExtra(EXTRA_LOCK_MODE) ?: MODE_EXPIRED

        findViewById<TextView>(R.id.tvLockSubtitle).setText(
            if (lockMode == MODE_MASTER) R.string.pin_subtitle_master else R.string.pin_subtitle_expired
        )
        findViewById<MaterialButton>(R.id.btnUnlockPin).setOnClickListener {
            validateEnteredKey()
        }
        findViewById<MaterialButton>(R.id.btnGoHome).setOnClickListener {
            startActivity(Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
            finish()
        }
    }

    private fun validateEnteredKey() {
        val input = findViewById<EditText>(R.id.etPinInput)
        val entered = input.text?.toString()?.trim().orEmpty()
        if (entered.isEmpty()) {
            Toast.makeText(this, R.string.msg_wrong_key, Toast.LENGTH_SHORT).show()
            return
        }

        val accepted = when (lockMode) {
            MODE_MASTER -> lockManager.verifyMasterPin(entered)
            else -> lockManager.verifyAndUnlockPlan(entered)
        }
        if (!accepted) {
            input.text?.clear()
            Toast.makeText(this, R.string.msg_wrong_key, Toast.LENGTH_SHORT).show()
            return
        }

        if (lockMode == MODE_MASTER) {
            lockManager.grantMasterSession()
            Toast.makeText(this, R.string.msg_master_unlocked, Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, R.string.msg_key_accepted, Toast.LENGTH_SHORT).show()
        }
        setResult(RESULT_OK)
        finish()
    }

    companion object {
        const val EXTRA_LOCK_MODE = "LOCK_MODE"
        const val MODE_EXPIRED = "EXPIRED"
        const val MODE_MASTER = "MASTER"
    }
}
