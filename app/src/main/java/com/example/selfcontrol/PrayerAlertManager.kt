package com.example.selfcontrol

import android.content.Context
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.ToneGenerator
import android.media.AudioAttributes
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
    private var mediaPlayer: MediaPlayer? = null
    private var toneGenerator: ToneGenerator? = null
    private var vibrator: Vibrator? = null

    fun play(sound: AlertSound) {
        stop()
        try {
            if (sound == AlertSound.SILENT_VIBRATE_ONLY) {
                vibrate(longArrayOf(0, 180, 100, 260))
                return
            }

            val recording = when (sound) {
                AlertSound.SOFT_ADHAN_CUE -> R.raw.prayer_1
                AlertSound.FOCUS_BELL -> R.raw.prayer_2
                else -> null
            }

            if (recording != null && playRecording(recording, sound)) return
            playFallbackTone(sound)
        } catch (_: RuntimeException) {
            releaseMediaPlayer()
            playFallbackTone(sound)
        }
    }

    fun stop() {
        handler.removeCallbacksAndMessages(null)
        releaseMediaPlayer()
        releaseTone()
        vibrator?.cancel()
    }

    private fun playRecording(resourceId: Int, fallbackSound: AlertSound): Boolean {
        val player = MediaPlayer.create(appContext, resourceId) ?: return false
        player.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
        )
        mediaPlayer = player
        player.setOnCompletionListener { completedPlayer ->
            if (mediaPlayer === completedPlayer) releaseMediaPlayer()
        }
        player.setOnErrorListener { failedPlayer, _, _ ->
            if (mediaPlayer === failedPlayer) {
                releaseMediaPlayer()
                playFallbackTone(fallbackSound)
            }
            true
        }
        return try {
            player.start()
            true
        } catch (_: RuntimeException) {
            releaseMediaPlayer()
            false
        }
    }

    private fun playFallbackTone(sound: AlertSound) {
        val tone = when (sound) {
            AlertSound.CALM_CHIME,
            AlertSound.SOFT_ADHAN_CUE -> ToneGenerator.TONE_PROP_ACK
            AlertSound.FOCUS_BELL -> ToneGenerator.TONE_PROP_PROMPT
            AlertSound.URGENT_ALERT -> ToneGenerator.TONE_SUP_ERROR
            AlertSound.SILENT_VIBRATE_ONLY -> return
        }
        val duration = if (sound == AlertSound.URGENT_ALERT) 700 else 450
        try {
            toneGenerator = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 70)
            val started = toneGenerator?.startTone(tone, duration) == true
            if (!started) vibrate(longArrayOf(0, 180, 100, 260))
        } catch (_: RuntimeException) {
            releaseTone()
            vibrate(longArrayOf(0, 180, 100, 260))
        }
        handler.postDelayed(::stop, duration.toLong() + 100L)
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
            toneGenerator?.let { tone ->
                try {
                    tone.stopTone()
                } finally {
                    tone.release()
                }
            }
        } catch (_: RuntimeException) {
            // ToneGenerator may already have released its native audio resources.
        } finally {
            toneGenerator = null
        }
    }

    private fun releaseMediaPlayer() {
        mediaPlayer?.let { player ->
            try {
                player.setOnCompletionListener(null)
                player.setOnErrorListener(null)
                if (player.isPlaying) {
                    try {
                        player.stop()
                    } catch (_: RuntimeException) {
                        // Release the player even if playback has already stopped.
                    }
                }
            } catch (_: RuntimeException) {
                // The player may already be in an invalid state.
            } finally {
                try {
                    player.release()
                } catch (_: RuntimeException) {
                    // The player may already have released its native audio resources.
                }
            }
        }
        mediaPlayer = null
    }
}
