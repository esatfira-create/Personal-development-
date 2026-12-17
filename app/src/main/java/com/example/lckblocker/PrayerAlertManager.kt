package com.example.lckblocker

import android.content.Context
import android.media.MediaPlayer
import android.widget.Toast

class PrayerAlertManager(private val context: Context) {

    private var mediaPlayer: MediaPlayer? = null
    private var currentIndex = 0

    fun playNextPrayer() {
        stopPrayer()
        val resId = getPrayerResourceId(currentIndex)
        currentIndex = (currentIndex + 1) % 3

        if (resId == 0) {
            Toast.makeText(
                context,
                "የጸሎት MP3 ፋይሎች (prayer_1.mp3..3) በ res/raw ውስጥ አልተገኙም",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        try {
            mediaPlayer = MediaPlayer.create(context, resId)?.apply {
                setOnCompletionListener {
                    stopPrayer()
                }
                start()
            }
        } catch (_: Exception) {
            Toast.makeText(context, "የጸሎት ድምጽ ማጫወት አልተቻለም", Toast.LENGTH_SHORT).show()
        }
    }

    fun stopPrayer() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {
        } finally {
            mediaPlayer = null
        }
    }

    private fun getPrayerResourceId(index: Int): Int {
        val name = when (index) {
            0 -> "prayer_1"
            1 -> "prayer_2"
            else -> "prayer_3"
        }
        return context.resources.getIdentifier(name, "raw", context.packageName)
    }
}
