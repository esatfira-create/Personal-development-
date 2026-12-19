package com.example.selfcontrol

import android.content.Context
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.ToneGenerator
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

enum class AlertSound(val labelResource: Int) {
    RANDOM_PRAYER(R.string.sound_random_prayer),
    MUTED(R.string.sound_muted)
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
            if (sound == AlertSound.MUTED) {
                return
            }

            val recording = listOf(R.raw.prayer_1, R.raw.prayer_2).random()
            if (!playRecording(recording)) playFallbackTone()
        } catch (_: RuntimeException) {
            releaseMediaPlayer()
            playFallbackTone()
        }
    }

    fun stop() {
        handler.removeCallbacksAndMessages(null)
        releaseMediaPlayer()
        releaseTone()
        vibrator?.cancel()
    }

    private fun playRecording(resourceId: Int): Boolean {
        val player = MediaPlayer.create(appContext, resourceId) ?: return false
        mediaPlayer = player
        player.setOnCompletionListener { completedPlayer ->
            if (mediaPlayer === completedPlayer) releaseMediaPlayer()
        }
        player.setOnErrorListener { failedPlayer, _, _ ->
            if (mediaPlayer === failedPlayer) {
                releaseMediaPlayer()
                playFallbackTone()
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

    private fun playFallbackTone() {
        val duration = 450
        try {
            toneGenerator = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 70)
            val started = toneGenerator?.startTone(ToneGenerator.TONE_PROP_ACK, duration) == true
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
