package com.example.selfcontrol

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton

class PinLockActivity : AppCompatActivity() {
    private lateinit var lockManager: LockManager
    private var lockMode: String = MODE_EXPIRED
    private var keywordToDelete: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pin_lock)
        lockManager = LockManager(this)
        configureForIntent(intent)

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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureForIntent(intent)
    }

    private fun configureForIntent(newIntent: Intent) {
        lockMode = newIntent.getStringExtra(EXTRA_LOCK_MODE) ?: MODE_EXPIRED
        keywordToDelete = newIntent.getStringExtra(EXTRA_KEYWORD)
        findViewById<EditText>(R.id.etPinInput).text?.clear()
        val subtitle = when (lockMode) {
            MODE_MASTER -> R.string.pin_subtitle_master
            MODE_KEYWORD_DELETE -> R.string.pin_subtitle_delete_keyword
            MODE_ACCESSIBILITY_DISABLE -> R.string.pin_subtitle_disable_accessibility
            MODE_MANAGE_PERMISSIONS -> R.string.pin_subtitle_manage_permissions
            MODE_DEVICE_ADMIN_DISABLE -> R.string.pin_subtitle_turn_off_device_admin
            MODE_SUBSCRIPTION -> R.string.pin_subtitle_subscription
            else -> R.string.pin_subtitle_expired
        }
        val keyHint = when (lockMode) {
            MODE_KEYWORD_DELETE,
            MODE_DEVICE_ADMIN_DISABLE -> R.string.hint_turn_off_key
            MODE_MASTER,
            MODE_ACCESSIBILITY_DISABLE,
            MODE_MANAGE_PERMISSIONS -> R.string.hint_master_key
            MODE_SUBSCRIPTION,
            MODE_EXPIRED -> R.string.hint_subscription_key
            else -> R.string.hint_enter_key
        }
        findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.tilPinInput)
            .hint = getString(keyHint)
        val subtitleView = findViewById<TextView>(R.id.tvLockSubtitle)
        findViewById<MaterialButton>(R.id.btnGoHome).visibility =
            if (lockMode == MODE_EXPIRED) View.VISIBLE else View.GONE
        val subtitleText = getString(subtitle)
        val handle = "@infulanceET"
        val handleStart = subtitleText.indexOf(handle)
        if (handleStart < 0) {
            subtitleView.text = subtitleText
        } else {
            subtitleView.text = SpannableString(subtitleText).apply {
                setSpan(object : ClickableSpan() {
                    override fun onClick(widget: View) {
                        TelegramSupport.open(this@PinLockActivity)
                    }

                    override fun updateDrawState(drawState: android.text.TextPaint) {
                        super.updateDrawState(drawState)
                        drawState.color = getColor(R.color.primary)
                        drawState.isUnderlineText = true
                    }
                }, handleStart, handleStart + handle.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            subtitleView.movementMethod = LinkMovementMethod.getInstance()
            subtitleView.highlightColor = Color.TRANSPARENT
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
            MODE_KEYWORD_DELETE -> keywordToDelete != null && lockManager.verifyTurnOffKey(entered)
            MODE_ACCESSIBILITY_DISABLE -> lockManager.verifyMasterPin(entered)
            MODE_MANAGE_PERMISSIONS -> lockManager.verifyMasterPin(entered)
            MODE_DEVICE_ADMIN_DISABLE -> lockManager.verifyTurnOffKey(entered)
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
        } else if (lockMode == MODE_MANAGE_PERMISSIONS) {
            lockManager.grantMasterSession()
            Toast.makeText(this, R.string.msg_permissions_unlocked, Toast.LENGTH_SHORT).show()
        } else if (lockMode == MODE_KEYWORD_DELETE) {
            keywordToDelete?.let(lockManager::removeKeyword)
            Toast.makeText(this, R.string.msg_keyword_deleted, Toast.LENGTH_SHORT).show()
        } else if (lockMode == MODE_DEVICE_ADMIN_DISABLE) {
            setResult(RESULT_OK, Intent().putExtra(EXTRA_LOCK_MODE, lockMode))
            finish()
            return
        } else if (lockMode == MODE_ACCESSIBILITY_DISABLE) {
            lockManager.grantAccessibilityDisableSession()
            Toast.makeText(this, R.string.msg_accessibility_disable_authorized, Toast.LENGTH_LONG).show()
        } else {
            Toast.makeText(this, R.string.msg_key_accepted, Toast.LENGTH_SHORT).show()
        }
        setResult(RESULT_OK)
        finish()
    }

    companion object {
        const val EXTRA_LOCK_MODE = "LOCK_MODE"
        const val EXTRA_KEYWORD = "KEYWORD_TO_DELETE"
        const val MODE_EXPIRED = "EXPIRED"
        const val MODE_MASTER = "MASTER"
        const val MODE_KEYWORD_DELETE = "KEYWORD_DELETE"
        const val MODE_ACCESSIBILITY_DISABLE = "ACCESSIBILITY_DISABLE"
        const val MODE_MANAGE_PERMISSIONS = "MANAGE_PERMISSIONS"
        const val MODE_DEVICE_ADMIN_DISABLE = "DEVICE_ADMIN_DISABLE"
        const val MODE_SUBSCRIPTION = "SUBSCRIPTION"
    }
}
