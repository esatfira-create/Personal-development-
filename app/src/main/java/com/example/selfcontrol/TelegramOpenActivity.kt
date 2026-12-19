package com.example.selfcontrol

import android.app.Activity
import android.os.Bundle

class TelegramOpenActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        TelegramSupport.open(this)
        finish()
    }
}
