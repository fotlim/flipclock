package com.dsh.flipclock.service

import android.content.Context

object DockPrefs {
    private const val NAME = "flipclock_prefs"
    private const val KEY_AUTO_WIRELESS = "auto_enter_wireless"
    private const val KEY_PC_HOST = "pc_helper_host"
    private const val KEY_PC_PORT = "pc_helper_port"
    private const val KEY_PC_TOKEN = "pc_helper_token"

    private fun prefs(context: Context) =
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun pcHost(context: Context): String = prefs(context).getString(KEY_PC_HOST, "") ?: ""
    fun pcPort(context: Context): Int = prefs(context).getInt(KEY_PC_PORT, 47823)
    fun pcToken(context: Context): String = prefs(context).getString(KEY_PC_TOKEN, "") ?: ""

    fun setPcConfig(context: Context, host: String, port: Int, token: String) {
        prefs(context).edit()
            .putString(KEY_PC_HOST, host)
            .putInt(KEY_PC_PORT, port)
            .putString(KEY_PC_TOKEN, token)
            .apply()
    }

    fun isAutoEnterEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_AUTO_WIRELESS, false)

    fun setAutoEnterEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_AUTO_WIRELESS, enabled).apply()
    }
}
