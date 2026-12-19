package com.example.selfcontrol

import android.content.Context
import android.media.ToneGenerator
import android.media.AudioManager
import android.os.Handler
import android.os.Looper

class PrayerAlertManager(private val context: Context) {

    private val handler = Handler(Looper.getMainLooper())
    private var toneGenerator: ToneGenerator? = null

    fun playNextPrayer() {
        stopPrayer()
        try {
            toneGenerator = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 85).apply {
                startTone(ToneGenerator.TONE_PROP_BEEP, 400)
            }
            handler.postDelayed({ stopPrayer() }, 500L)
        } catch (_: Exception) {
        }
    }

    fun stopPrayer() {
        handler.removeCallbacksAndMessages(null)
        try {
            toneGenerator?.release()
        } catch (_: Exception) {
        }
        toneGenerator = null
    }
}
