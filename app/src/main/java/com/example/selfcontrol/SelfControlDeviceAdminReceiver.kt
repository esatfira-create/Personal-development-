package com.example.selfcontrol

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast

class SelfControlDeviceAdminReceiver : DeviceAdminReceiver() {
    override fun onEnabled(context: Context, intent: Intent) {
        Toast.makeText(context, R.string.msg_admin_enabled, Toast.LENGTH_SHORT).show()
    }

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence =
        context.getString(R.string.msg_admin_disable_warning)

    override fun onDisabled(context: Context, intent: Intent) {
        Toast.makeText(context, R.string.msg_admin_disabled, Toast.LENGTH_SHORT).show()
    }
}
