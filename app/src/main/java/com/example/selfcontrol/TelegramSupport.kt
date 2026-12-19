package com.example.selfcontrol

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

object TelegramSupport {
    fun open(context: Context) {
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("tg://resolve?domain=infulanceET"))
            )
        } catch (_: ActivityNotFoundException) {
            try {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/infulanceET"))
                )
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(context, R.string.msg_telegram_unavailable, Toast.LENGTH_LONG).show()
            }
        }
    }
}
