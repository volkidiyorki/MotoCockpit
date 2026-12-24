package com.motocockpit

import android.content.Context

object PowerState {
    private const val PREFS = "motocockpit_power"
    private const val KEY_CONNECTED = "usb_connected"
    private const val KEY_DISCONNECTED_AT = "disconnected_at"
    private const val KEY_STANDBY = "standby"

    fun setConnected(context: Context, connected: Boolean) {
        val edit = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_CONNECTED, connected)
            .putBoolean(KEY_STANDBY, false)
        if (connected) edit.putLong(KEY_DISCONNECTED_AT, 0L)
        else edit.putLong(KEY_DISCONNECTED_AT, System.currentTimeMillis())
        edit.apply()
    }
    fun setStandby(context: Context) { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_STANDBY, true).apply() }
    fun clearStandby(context: Context) { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_STANDBY, false).apply() }
    fun isStandby(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_STANDBY, false)
    fun disconnectedAt(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY_DISCONNECTED_AT, 0L)
}
