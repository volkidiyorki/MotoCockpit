package com.motocockpit

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.BatteryManager

class PowerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_POWER_CONNECTED -> PowerState.setConnected(context, true)
            Intent.ACTION_POWER_DISCONNECTED -> PowerState.setConnected(context, false)
        }
    }
}
