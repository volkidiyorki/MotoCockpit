package com.motocockpit

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class PowerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_POWER_CONNECTED -> {
                PowerState.setConnected(context, true)
                // Android may block background activity launches on some versions.
                // If allowed by the device policy, bring the cockpit back to foreground.
                val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
                launch?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                if (launch != null) runCatching { context.startActivity(launch) }
            }
            Intent.ACTION_POWER_DISCONNECTED -> PowerState.setConnected(context, false)
        }
    }
}
