package com.example.lckblocker

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast

class LckDeviceAdminReceiver : DeviceAdminReceiver() {

    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        Toast.makeText(context, "Uninstall Protection (Device Admin) በርቷል", Toast.LENGTH_SHORT).show()
    }

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        return "ይህንን አፕ ማጥፋት ወይም Device Admin ማጥፋት የራስ-ቁጥጥር ጥበቃዎን ያቋርጣል።"
    }

    override fun onDisabled(context: Context, intent: Intent) {
        super.onDisabled(context, intent)
        Toast.makeText(context, "Device Admin ተዘግቷል", Toast.LENGTH_SHORT).show()
    }
}
