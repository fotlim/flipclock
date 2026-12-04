package com.dsh.flipclock.hid

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.dsh.flipclock.AppVisibility

enum class HidStatus { IDLE, WAITING, REGISTERED, CONNECTED, ERROR }

/**
 * 把手机注册成蓝牙 HID Consumer Control（媒体键）。
 * 电脑配对后，手机发出的播放/暂停/上一首/下一首会作为标准 HID 报告送达 Windows。
 */
class HidRemoteController(private val context: Context) {

    private val handler = Handler(Looper.getMainLooper())
    private var hid: BluetoothHidDevice? = null
    private var connectedDevice: BluetoothDevice? = null
    private var pendingRegister = false
    private var registering = false
    private var appRegistered = false
    private var attempt = 0
    private var attemptSeq = 0
    private var disposed = false

    var status by mutableStateOf(HidStatus.IDLE)
        private set
    var message by mutableStateOf("蓝牙 HID 未启用")
        private set

    val isConnected: Boolean
        get() = status == HidStatus.CONNECTED

    private val callback = object : BluetoothHidDevice.Callback() {
        override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
            if (disposed) return
            appRegistered = registered
            registering = false
            if (registered) {
                status = HidStatus.REGISTERED
                message = "HID 已注册，等待电脑配对"
            } else {
                Log.w(TAG, "onAppStatusChanged registered=false, attempt=$attempt")
                if (!AppVisibility.foreground) {
                    status = HidStatus.IDLE
                    message = "HID 已注销：App 不在前台时系统会收回 HID"
                    return
                }
                status = HidStatus.WAITING
                message = "系统未确认 HID 注册，尝试其他配置…"
                handler.postDelayed({
                    if (!disposed && !appRegistered && status != HidStatus.CONNECTED) {
                        tryRegister(attempt + 1)
                    }
                }, 400L)
            }
        }

        override fun onConnectionStateChanged(device: BluetoothDevice?, state: Int) {
            if (disposed) return
            when (state) {
                BluetoothProfile.STATE_CONNECTED -> {
                    connectedDevice = device
                    appRegistered = true
                    status = HidStatus.CONNECTED
                    message = "已连接 ${safeName(device)}"
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    connectedDevice = null
                    status = if (appRegistered) HidStatus.REGISTERED else HidStatus.IDLE
                    message = "电脑已断开，等待重连"
                }
            }
        }
    }

    fun startAndRegister() {
        disposed = false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            status = HidStatus.ERROR
            message = "系统版本低于 Android 9，无法使用 HID"
            return
        }
        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
        if (adapter == null) {
            status = HidStatus.ERROR
            message = "没有蓝牙适配器"
            return
        }
        val enabled = runCatching { adapter.isEnabled }.getOrDefault(false)
        if (!enabled) {
            status = HidStatus.ERROR
            message = "蓝牙未开启，请先打开蓝牙"
            return
        }

        pendingRegister = true
        status = HidStatus.WAITING
        message = "正在准备蓝牙 HID…"
        runCatching {
            adapter.getProfileProxy(
                context,
                object : BluetoothProfile.ServiceListener {
                    override fun onServiceConnected(profile: Int, proxy: BluetoothProfile?) {
                        if (profile != BluetoothProfile.HID_DEVICE || proxy !is BluetoothHidDevice) {
                            return
                        }
                        hid = proxy
                        if (pendingRegister) {
                            pendingRegister = false
                            doRegister()
                        }
                    }

                    override fun onServiceDisconnected(profile: Int) {
                        hid = null
                        status = HidStatus.IDLE
                        message = "HID 服务断开"
                    }
                },
                BluetoothProfile.HID_DEVICE,
            )
        }.onFailure {
            status = HidStatus.ERROR
            message = "HID 服务不可用：${it.message}"
        }
    }

    private val variants: List<Pair<String, BluetoothHidDeviceAppSdpSettings>> = listOf(
        "generic" to BluetoothHidDeviceAppSdpSettings(
            NAME, DESCRIPTION, PROVIDER, 0x00, REPORT_DESCRIPTOR,
        ),
        "remote" to BluetoothHidDeviceAppSdpSettings(
            NAME, DESCRIPTION, PROVIDER,
            BluetoothHidDevice.SUBCLASS2_REMOTE_CONTROL, REPORT_DESCRIPTOR,
        ),
        "combo" to BluetoothHidDeviceAppSdpSettings(
            NAME, DESCRIPTION, PROVIDER,
            BluetoothHidDevice.SUBCLASS1_COMBO, REPORT_DESCRIPTOR,
        ),
    )

    private fun doRegister() {
        if (hid == null) {
            status = HidStatus.ERROR
            message = "HID 服务尚未就绪"
            return
        }
        tryRegister(0)
    }

    private fun tryRegister(index: Int) {
        if (disposed) return
        if (appRegistered || status == HidStatus.CONNECTED) return
        val h = hid ?: run {
            status = HidStatus.ERROR
            message = "HID 服务尚未就绪"
            return
        }
        if (index >= variants.size) {
            registering = false
            status = HidStatus.ERROR
            message = "系统未确认 HID 注册；HID 槽位可能被其他 App 占用，或 MIUI/ColorOS 禁用了第三方 HID"
            Log.w(TAG, "all HID registration variants were not confirmed")
            return
        }

        attempt = index
        appRegistered = false
        registering = true
        attemptSeq++
        val seq = attemptSeq

        status = HidStatus.WAITING
        message = "等待系统确认 HID 注册…（${variants[index].first}）"

        val accepted = runCatching {
            h.registerApp(variants[index].second, null, null, context.mainExecutor, callback)
        }.getOrElse {
            Log.w(TAG, "registerApp(${variants[index].first}) threw", it)
            false
        }
        Log.i(TAG, "registerApp(${variants[index].first}) -> $accepted")

        handler.postDelayed({
            if (!registering || attemptSeq != seq || appRegistered || status == HidStatus.CONNECTED) {
                return@postDelayed
            }
            registering = false
            Log.w(TAG, "registerApp(${variants[index].first}) not confirmed, trying next")
            tryRegister(index + 1)
        }, 3_500L)
    }

    fun send(usage: Int) {
        val device = connectedDevice
        val h = hid
        if (device == null || h == null) return
        val payload = byteArrayOf(
            (usage and 0xFF).toByte(),
            ((usage ushr 8) and 0xFF).toByte(),
        )
        val ok = runCatching { h.sendReport(device, REPORT_ID, payload) }.getOrDefault(false)
        if (!ok) {
            message = "HID 报告发送失败"
            return
        }
        handler.postDelayed({
            runCatching {
                h.sendReport(device, REPORT_ID, ByteArray(2))
            }
        }, 40L)
    }

    fun makeDiscoverable() {
        val intent = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
            putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 120)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }.onFailure {
            message = "无法打开可发现请求：${it.message}"
        }
    }

    fun openBluetoothSettings() {
        val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun close() {
        disposed = true
        registering = false
        pendingRegister = false
        connectedDevice = null
        val h = hid
        if (h != null) {
            runCatching { h.unregisterApp() }
            context.getSystemService(BluetoothManager::class.java)?.adapter?.let { adapter ->
                runCatching { adapter.closeProfileProxy(BluetoothProfile.HID_DEVICE, h) }
            }
        }
        hid = null
    }

    private fun safeName(device: BluetoothDevice?): String = runCatching {
        device?.name ?: "电脑"
    }.getOrDefault("电脑")

    companion object {
        private const val TAG = "HidRemote"
        private const val NAME = "FlipClock Remote"
        private const val DESCRIPTION = "FlipClock media remote"
        private const val PROVIDER = "FlipClock"
        private const val REPORT_ID = 1

        // Consumer Control：16-bit usage array。
        private val REPORT_DESCRIPTOR = byteArrayOf(
            0x05, 0x0C,
            0x09, 0x01,
            0xA1.toByte(), 0x01,
            0x85.toByte(), 0x01,
            0x15, 0x00,
            0x26.toByte(), 0xFF.toByte(), 0x03,
            0x19, 0x00,
            0x2A.toByte(), 0xFF.toByte(), 0x03,
            0x75, 0x10,
            0x95.toByte(), 0x01,
            0x81.toByte(), 0x00,
            0xC0.toByte(),
        )
    }
}

object HidUsage {
    const val PLAY_PAUSE = 0x00CD
    const val NEXT = 0x00B5
    const val PREVIOUS = 0x00B6
    const val VOLUME_UP = 0x00E9
    const val VOLUME_DOWN = 0x00EA
    const val MUTE = 0x00E2
}
