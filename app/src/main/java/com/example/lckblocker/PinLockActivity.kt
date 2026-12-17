package com.example.lckblocker

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class PinLockActivity : AppCompatActivity() {

    companion object {
        // የአንተ Master PIN (በቀላሉ ለመሞከር '4829' ተደርጓል፤ ለደንበኞች ስታዘጋጅ ቀይረው)
        const val MASTER_PIN = "4829"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pin_lock)

        val etPinInput = findViewById<EditText>(R.id.etPinInput)
        val btnUnlockPin = findViewById<Button>(R.id.btnUnlockPin)
        val btnGoHome = findViewById<Button>(R.id.btnGoHome)

        btnUnlockPin.setOnClickListener {
            val enteredPin = etPinInput.text?.toString()?.trim().orEmpty()
            if (enteredPin == MASTER_PIN) {
                Toast.makeText(this, "PIN ተረጋግጧል", Toast.LENGTH_SHORT).show()
                finish()
            } else {
                Toast.makeText(this, "የተሳሳተ PIN ነው!", Toast.LENGTH_SHORT).show()
                etPinInput.text?.clear()
                goHome()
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
