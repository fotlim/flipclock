package com.dsh.flipclock.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
 import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.dsh.flipclock.AppVisibility
import com.dsh.flipclock.MainActivity
import com.dsh.flipclock.R
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * 轻量常驻监听：只监听电源连接事件，判断是否无线充电。
 * 无线充电开始后尝试把 MainActivity 拉到前台；没有悬浮窗权限时发可点通知兜底。
 */
class ChargingDockService : Service() {

    private var receiver: BroadcastReceiver? = null
    private var lastLaunchAt = 0L
    private var lastWireless: Boolean? = null
    private val executor = Executors.newSingleThreadScheduledExecutor()

    override fun onCreate() {
        super.onCreate()
        createChannels()
        startAsForeground("正在监听无线充电")

        receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_POWER_CONNECTED -> executor.execute {
                        runCatching { handlePowerChanged(force = true) }
                    }
                    Intent.ACTION_POWER_DISCONNECTED -> updateNotification("等待无线充电")
                }
            }
        }.also {
            registerReceiver(
                it,
                IntentFilter().apply {
                    addAction(Intent.ACTION_POWER_CONNECTED)
                    addAction(Intent.ACTION_POWER_DISCONNECTED)
                },
            )
        }

        executor.scheduleWithFixedDelay(
            { runCatching { handlePowerChanged() } },
            1L,
            4L,
            TimeUnit.SECONDS,
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val force = intent?.action == ACTION_CHECK
        executor.execute { runCatching { handlePowerChanged(force) } }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        executor.shutdownNow()
        receiver?.let { runCatching { unregisterReceiver(it) } }
        receiver = null
        super.onDestroy()
    }

    private fun handlePowerChanged(force: Boolean = false) {
        val wireless = isWirelessCharging()
        if (!force && wireless == lastWireless) return
        lastWireless = wireless

        if (!DockPrefs.isAutoEnterEnabled(this)) {
            updateNotification("自动进入已关闭")
            return
        }
        if (!wireless) {
            updateNotification("等待无线充电")
            return
        }

        updateNotification("无线充电已连接")
        val now = SystemClock.elapsedRealtime()
        if (now - lastLaunchAt < 8_000L) return
        lastLaunchAt = now
        launchClock()
    }

    private fun isWirelessCharging(): Boolean {
        val battery = registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
        ) ?: return false
        val plugged = battery.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        return plugged == BatteryManager.BATTERY_PLUGGED_WIRELESS
    }

    private fun launchClock() {
        if (isAppInForeground()) {
            Log.i(TAG, "wireless charging: app already visible, skip launch")
            return
        }
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP,
            )
        }
        val overlay = Settings.canDrawOverlays(this)
        try {
            startActivity(intent)
            Log.i(TAG, "wireless charging launch requested, overlay=$overlay")
        } catch (t: Throwable) {
            Log.w(TAG, "wireless charging launch failed", t)
            notifyOpen()
        }

        // Android 10+ 没有悬浮窗权限时，后台启动 Activity 可能被系统拦截。
        // 发一条可点通知，至少让用户一键进入。
        if (!overlay) notifyOpen()
    }

    private fun isAppInForeground(): Boolean = AppVisibility.foreground

    private fun createChannels() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                "充电自动进入",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "无线充电时自动打开 FlipClock"
                setShowBadge(false)
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(
                ALERT_CHANNEL_ID,
                "充电提示",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "无法自动弹出时提醒进入桌面时钟"
            },
        )
    }

    private fun contentIntent(): PendingIntent = PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun builder(channel: String) = NotificationCompat.Builder(this, channel)
        .setSmallIcon(R.drawable.ic_stat_clock)
        .setContentTitle("FlipClock")
        .setContentIntent(contentIntent())
        .setShowWhen(false)

    private fun startAsForeground(text: String) {
        val notification = builder(CHANNEL_ID)
            .setContentText(text)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(text: String) {
        val notification = builder(CHANNEL_ID)
            .setContentText(text)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification)
    }

    private fun notifyOpen() {
        val notification = builder(ALERT_CHANNEL_ID)
            .setContentText("无线充电已连接，点按进入桌面时钟")
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        getSystemService(NotificationManager::class.java).notify(ALERT_ID, notification)
    }

    companion object {
        private const val TAG = "ChargingDock"
        private const val CHANNEL_ID = "dock_wireless_charging"
        private const val ALERT_CHANNEL_ID = "dock_wireless_alert"
        private const val NOTIFICATION_ID = 1001
        private const val ALERT_ID = 1002
        const val ACTION_CHECK = "com.dsh.flipclock.action.CHECK_CHARGING"

        /** 设置变化或应用启动时调用：开启则确保服务在跑，关闭则停止。 */
        fun sync(context: Context) {
            val intent = Intent(context, ChargingDockService::class.java)
            if (DockPrefs.isAutoEnterEnabled(context)) {
                ContextCompat.startForegroundService(context, intent)
            } else {
                context.stopService(intent)
            }
        }
    }
}
