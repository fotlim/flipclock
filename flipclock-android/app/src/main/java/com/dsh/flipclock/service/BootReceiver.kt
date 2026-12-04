package com.dsh.flipclock.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        if (!DockPrefs.isAutoEnterEnabled(context)) return
        runCatching {
            ContextCompat.startForegroundService(
                context,
                Intent(context, ChargingDockService::class.java),
            )
        }.onFailure {
            Log.w("ChargingDock", "start after boot failed", it)
        }
    }
}
