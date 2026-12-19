package com.example.selfcontrol

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

enum class AlertSound(val labelResource: Int) {
    CALM_CHIME(R.string.sound_calm_chime),
    SOFT_ADHAN_CUE(R.string.sound_soft_adhan),
    FOCUS_BELL(R.string.sound_focus_bell),
    URGENT_ALERT(R.string.sound_urgent),
    SILENT_VIBRATE_ONLY(R.string.sound_silent)
}

class PrayerAlertManager(context: Context) {
    private val appContext = context.applicationContext
    private val handler = Handler(Looper.getMainLooper())
    private var toneGenerator: ToneGenerator? = null
    private var vibrator: Vibrator? = null

    fun play(sound: AlertSound) {
        stop()
        try {
            if (sound == AlertSound.SILENT_VIBRATE_ONLY) {
                vibrate(longArrayOf(0, 180, 100, 260))
                return
            }

            val tone = when (sound) {
                AlertSound.CALM_CHIME -> ToneGenerator.TONE_PROP_ACK
                AlertSound.SOFT_ADHAN_CUE -> ToneGenerator.TONE_PROP_BEEP
                AlertSound.FOCUS_BELL -> ToneGenerator.TONE_PROP_PROMPT
                AlertSound.URGENT_ALERT -> ToneGenerator.TONE_SUP_ERROR
                AlertSound.SILENT_VIBRATE_ONLY -> return
            }
            toneGenerator = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 70)
            val duration = if (sound == AlertSound.URGENT_ALERT) 700 else 450
            val started = toneGenerator?.startTone(tone, duration) == true
            if (!started) vibrate(longArrayOf(0, 180, 100, 260))
            handler.postDelayed(::stop, duration.toLong() + 100L)
        } catch (_: RuntimeException) {
            releaseTone()
            vibrate(longArrayOf(0, 180, 100, 260))
            handler.postDelayed(::stop, 700L)
        }
    }

    fun stop() {
        handler.removeCallbacksAndMessages(null)
        releaseTone()
        vibrator?.cancel()
    }

    private fun vibrate(pattern: LongArray) {
        try {
            val service = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Vibrator::class.java)
            }
            vibrator = service
            if (service?.hasVibrator() == true) {
                service.vibrate(VibrationEffect.createWaveform(pattern, -1))
            }
        } catch (_: RuntimeException) {
            vibrator = null
        }
    }

    private fun releaseTone() {
        try {
            toneGenerator?.stopTone()
            toneGenerator?.release()
        } catch (_: RuntimeException) {
            // ToneGenerator may already have released its native audio resources.
        } finally {
            toneGenerator = null
        }
    }
}
