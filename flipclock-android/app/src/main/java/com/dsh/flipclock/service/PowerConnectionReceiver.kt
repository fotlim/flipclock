package com.dsh.flipclock.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat

/**
 * 电源连接的 manifest receiver：即使前台服务被系统回收，也尝试把它拉起来做一次检查。
 * MIUI/ColorOS 仍需允许“自启动”，否则系统会拦截后台启动。
 */
class PowerConnectionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_POWER_CONNECTED) return
        if (!DockPrefs.isAutoEnterEnabled(context)) return
        runCatching {
            ContextCompat.startForegroundService(
                context,
                Intent(context, ChargingDockService::class.java)
                    .setAction(ChargingDockService.ACTION_CHECK),
            )
        }.onFailure {
            Log.w("ChargingDock", "start from power receiver failed", it)
        }
    }
}
