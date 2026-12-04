package com.dsh.flipclock.ui

import android.Manifest
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.Settings
import android.view.KeyEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.dsh.flipclock.hid.HidRemoteController
import com.dsh.flipclock.hid.HidUsage
import com.dsh.flipclock.integration.PcHelperClient
import com.dsh.flipclock.media.NowPlayingBus
import com.dsh.flipclock.service.ChargingDockService
import com.dsh.flipclock.service.DockPrefs
import com.dsh.flipclock.ui.components.AuroraBackground
import com.dsh.flipclock.ui.components.BatteryPill
import com.dsh.flipclock.ui.components.ClockCard
import com.dsh.flipclock.ui.components.MediaCard
import com.dsh.flipclock.ui.theme.FlipClockTheme
import com.dsh.flipclock.ui.theme.FlipPalette
import com.dsh.flipclock.ui.theme.FlipPalettes
import com.dsh.flipclock.ui.theme.OceanPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.time.LocalTime

@Composable
fun FlipClockApp() {
    var palette by remember { mutableStateOf(OceanPalette) }
    FlipClockTheme(palette = palette) {
        DockScreen(
            palette = palette,
            onPaletteChange = { palette = it },
        )
    }
}

@Composable
private fun DockScreen(
    palette: FlipPalette,
    onPaletteChange: (FlipPalette) -> Unit,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val screenWidthDp = configuration.screenWidthDp
    val screenHeightDp = configuration.screenHeightDp
    val settingsMode = when {
        screenWidthDp < screenHeightDp -> SettingsMode.FULL_ONE_COLUMN
        screenHeightDp < 560 -> SettingsMode.FULL_TWO_COLUMN
        else -> SettingsMode.SIDE
    }
    val fullScreenSettings = settingsMode != SettingsMode.SIDE
    val settingsColumns = when {
        settingsMode != SettingsMode.FULL_TWO_COLUMN -> 1
        screenWidthDp >= 820 -> 3
        else -> 2
    }
    val time = rememberClockTime()
    val battery = rememberBatteryInfo()
    val nowPlaying by NowPlayingBus.state.collectAsState()
    var playing by remember { mutableStateOf(nowPlaying.playing) }
    var positionMs by remember { mutableLongStateOf(nowPlaying.positionMs) }
    val durationMs = nowPlaying.durationMs.takeIf { it > 0L } ?: 1L
    var showSettings by remember { mutableStateOf(false) }
    var dim by remember { mutableFloatStateOf(0f) }
    var auroraEnabled by remember { mutableStateOf(true) }
    var autoEnter by remember { mutableStateOf(DockPrefs.isAutoEnterEnabled(context)) }
    var overlayGranted by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var notificationAccess by remember {
        mutableStateOf(isNotificationAccessGranted(context))
    }
    val hid = remember { HidRemoteController(context) }
    val pc = remember { PcHelperClient() }
    var showPcDialog by remember { mutableStateOf(false) }
    var pcHost by remember { mutableStateOf(DockPrefs.pcHost(context)) }
    var pcPort by remember { mutableStateOf(DockPrefs.pcPort(context).toString()) }
    var pcToken by remember { mutableStateOf(DockPrefs.pcToken(context)) }
    DisposableEffect(Unit) {
        onDispose {
            hid.close()
            pc.disconnect()
        }
    }
    LaunchedEffect(Unit) {
        val savedHost = DockPrefs.pcHost(context)
        val savedToken = DockPrefs.pcToken(context)
        if (savedHost.isNotBlank() && savedToken.isNotBlank()) {
            pc.connect(savedHost, DockPrefs.pcPort(context), savedToken)
        }
    }

    val trackTitle = if (nowPlaying.hasSession) nowPlaying.title else "未在播放"
    val trackArtist = if (nowPlaying.hasSession) {
        nowPlaying.artist.ifBlank { "手机播放器" }
    } else {
        "在手机上播放音乐"
    }
    val sourceLabel = if (hid.isConnected) "蓝牙 HID" else "手机媒体"
    val pcState = pc.state
    val pcActive = pc.connected && pcState != null
    val hidPcMode = hid.isConnected && !pcActive
    val displayTitle = when {
        pcActive -> pcState!!.title.ifBlank { "未在播放" }
        hidPcMode -> "电脑媒体"
        else -> trackTitle
    }
    val displayArtist = when {
        pcActive -> pcState!!.artist.ifBlank { "Windows 媒体" }
        hidPcMode -> "由 HID 媒体键控制"
        else -> trackArtist
    }
    val displayPlaying = if (pcActive) pcState!!.playing else if (hidPcMode) false else playing
    val displayPosition = if (pcActive) pcState!!.positionMs else if (hidPcMode) 0L else positionMs
    val displayDuration = when {
        pcActive -> pcState!!.durationMs.takeIf { it > 0L } ?: 1L
        hidPcMode -> 1L
        else -> durationMs
    }
    val displayArt = if (pcActive || hidPcMode) null else nowPlaying.art
    val displayHasSession = when {
        pcActive -> pcState!!.title.isNotBlank() && pcState!!.title != "未在播放"
        hidPcMode -> false
        else -> nowPlaying.hasSession
    }
    val displaySource = when {
        pcActive -> "Windows 助手"
        hidPcMode -> "蓝牙 HID"
        else -> sourceLabel
    }

    LaunchedEffect(nowPlaying) {
        playing = nowPlaying.playing
        positionMs = nowPlaying.positionMs
    }

    LaunchedEffect(playing) {
        while (playing && isActive) {
            delay(1000)
            positionMs = (positionMs + 1000).coerceAtMost(durationMs)
            if (positionMs >= durationMs) {
                playing = false
            }
        }
    }

    val mediaPlayPause: () -> Unit = {
        if (pcActive) {
            pc.playPause()
        } else if (hid.isConnected) {
            hid.send(HidUsage.PLAY_PAUSE)
        } else {
            val handled = NowPlayingBus.playPause()
            if (!handled) {
                sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            }
            playing = !playing
        }
    }
    val mediaPrevious: () -> Unit = {
        if (pcActive) {
            pc.previous()
        } else {
            positionMs = 0L
            if (hid.isConnected) {
                hid.send(HidUsage.PREVIOUS)
            } else if (!NowPlayingBus.previous()) {
                sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            }
        }
    }
    val mediaNext: () -> Unit = {
        if (pcActive) {
            pc.next()
        } else {
            positionMs = 0L
            if (hid.isConnected) {
                hid.send(HidUsage.NEXT)
            } else if (!NowPlayingBus.next()) {
                sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
            }
        }
    }
    val mediaSeek: (Long) -> Unit = {
        if (pcActive) {
            pc.seek(it)
        } else if (!hidPcMode) {
            positionMs = it.coerceIn(0L, durationMs)
            NowPlayingBus.seek(positionMs)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }
    val overlayLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        overlayGranted = Settings.canDrawOverlays(context)
    }
    val notificationAccessLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        notificationAccess = isNotificationAccessGranted(context)
    }
    val hidPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        if (grants.values.all { it }) hid.startAndRegister()
    }

    fun setAutoEnter(enabled: Boolean) {
        autoEnter = enabled
        DockPrefs.setAutoEnterEnabled(context, enabled)
        ChargingDockService.sync(context)
        if (enabled && Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun enableHid() {
        if (Build.VERSION.SDK_INT >= 31) {
            val permissions = arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_ADVERTISE,
            )
            val missing = permissions.filter {
                ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
            }
            if (missing.isNotEmpty()) {
                hidPermissionLauncher.launch(missing.toTypedArray())
                return
            }
        }
        hid.startAndRegister()
    }

    val openSettings: () -> Unit = {
        overlayGranted = Settings.canDrawOverlays(context)
        notificationAccess = isNotificationAccessGranted(context)
        showSettings = true
    }
    val openAutoStartSettings: () -> Unit = {
        val miui = Intent().setComponent(
            ComponentName(
                "com.miui.securitycenter",
                "com.miui.permcenter.autostart.AutoStartManagementActivity",
            )
        )
        val details = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}"),
        )
        val opened = runCatching {
            context.startActivity(miui.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.isSuccess
        if (!opened) {
            runCatching {
                context.startActivity(details.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        if (auroraEnabled) {
            AuroraBackground(
                palette = palette,
                playing = playing,
                modifier = Modifier.fillMaxSize(),
            )
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            if (maxWidth < maxHeight) {
                PortraitDock(
                    hour = "%02d".format(time.hour),
                    minute = "%02d".format(time.minute),
                    batteryPercent = battery.percent,
                    batteryCharging = battery.charging,
                    palette = palette,
                    playing = displayPlaying,
                    positionMs = displayPosition,
                    durationMs = displayDuration,
                    title = displayTitle,
                    artist = displayArtist,
                    art = displayArt,
                    hasSession = displayHasSession,
                    sourceLabel = displaySource,
                    onPlayPause = mediaPlayPause,
                    onPrevious = mediaPrevious,
                    onNext = mediaNext,
                    onSeek = mediaSeek,
                    onOpenSettings = openSettings,
                )
            } else {
            val margin = maxWidth * 0.0333f
            val compactLandscape = maxHeight < 560.dp
            val top = maxHeight * (if (compactLandscape) 0.075f else 0.0704f)
            val cardH = maxHeight * (if (compactLandscape) 0.898f else 0.8593f)
            val cardW = maxWidth * (if (compactLandscape) 0.303f else 0.3167f)
            val gap = maxWidth * (if (compactLandscape) 0.022f else 0.025f)
            val mediaW = maxWidth * (if (compactLandscape) 0.28f else 0.25f)
            val corner = maxHeight * 0.059f
            val batteryH = (maxHeight * (if (compactLandscape) 0.055f else 0.0426f))
                .coerceIn(24.dp, 48.dp)
            val stripTop = maxHeight * (if (compactLandscape) 0.014f else 0.013f)

            BatteryPill(
                percent = battery.percent,
                charging = battery.charging,
                palette = palette,
                height = batteryH,
                modifier = Modifier.offset(x = margin, y = stripTop),
            )

            // 设置入口放在右上，和电量胶囊形成左右平衡
            Box(
                modifier = Modifier
                    .offset(x = maxWidth - margin - batteryH, y = stripTop)
                    .size(batteryH)
                    .clip(CircleShape)
                    .background(palette.surfaceHigh.copy(alpha = 0.55f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                    .clickable(onClick = openSettings),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "设置",
                    tint = palette.onSurfaceVariant,
                    modifier = Modifier.size(batteryH * 0.44f),
                )
            }

            ClockCard(
                value = "%02d".format(time.hour),
                container = palette.primaryContainer.copy(alpha = 0.86f),
                onContainer = palette.onPrimaryContainer,
                corner = corner,
                contentDescription = "小时 ${time.hour}",
                modifier = Modifier
                    .offset(x = margin, y = top)
                    .size(width = cardW, height = cardH),
            )

            ClockCard(
                value = "%02d".format(time.minute),
                container = palette.tertiaryContainer.copy(alpha = 0.84f),
                onContainer = palette.onTertiaryContainer,
                corner = corner,
                contentDescription = "分钟 ${time.minute}",
                modifier = Modifier
                    .offset(x = margin + cardW + gap, y = top)
                    .size(width = cardW, height = cardH),
            )

            MediaCard(
                title = displayTitle,
                artist = displayArtist,
                art = displayArt,
                hasSession = displayHasSession,
                sourceLabel = displaySource,
                playing = displayPlaying,
                positionMs = displayPosition,
                durationMs = displayDuration,
                palette = palette,
                corner = corner,
                onPlayPause = mediaPlayPause,
                onPrevious = mediaPrevious,
                onNext = mediaNext,
                onSeek = mediaSeek,
                modifier = Modifier
                    .offset(x = maxWidth - margin - mediaW, y = top)
                    .size(width = mediaW, height = cardH),
            )
            }
        }

        if (dim > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = dim)),
            )
        }

        AnimatedVisibility(
            visible = showSettings,
            enter = if (fullScreenSettings) {
                slideInVertically(initialOffsetY = { it }) + fadeIn()
            } else {
                slideInHorizontally(initialOffsetX = { it }) + fadeIn()
            },
            exit = if (fullScreenSettings) {
                slideOutVertically(targetOffsetY = { it }) + fadeOut()
            } else {
                slideOutHorizontally(targetOffsetX = { it }) + fadeOut()
            },
            modifier = if (fullScreenSettings) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight(0.859f)
                    .fillMaxWidth(0.30f)
            },
        ) {
            AdaptiveSettingsPanel(
                compact = fullScreenSettings,
                columns = settingsColumns,
                palette = palette,
                onPaletteChange = onPaletteChange,
                dim = dim,
                onDimChange = { dim = it },
                auroraEnabled = auroraEnabled,
                onAuroraChange = { auroraEnabled = it },
                autoEnter = autoEnter,
                onAutoEnterChange = ::setAutoEnter,
                overlayGranted = overlayGranted,
                onRequestOverlay = {
                    overlayLauncher.launch(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}"),
                        ),
                    )
                },
                onRequestAutoStart = openAutoStartSettings,
                batteryPercent = battery.percent,
                notificationAccess = notificationAccess,
                onRequestNotificationAccess = {
                    notificationAccessLauncher.launch(
                        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS),
                    )
                },
                hidMessage = hid.message,
                hidConnected = hid.isConnected,
                onEnableHid = ::enableHid,
                onHidDiscoverable = { hid.makeDiscoverable() },
                onOpenBluetooth = { hid.openBluetoothSettings() },
                pcConnected = pc.connected,
                pcStatus = pc.status,
                onOpenPcDialog = { showPcDialog = true },
                onDisconnectPc = { pc.disconnect() },
                chargingLabel = when {
                    battery.wireless -> "无线充电中"
                    battery.charging -> "有线充电中"
                    else -> "未充电"
                },
                onClose = { showSettings = false },
            )
        }

        if (showPcDialog) {
            AlertDialog(
                modifier = Modifier.imePadding(),
                onDismissRequest = { showPcDialog = false },
                title = { Text("连接 Windows 助手") },
                text = {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .imePadding(),
                    ) {
                        Text(
                            "电脑和手机需在同一局域网，先在电脑上运行 FlipClockHelper.exe。",
                            fontSize = 12.sp,
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = pcHost,
                            onValueChange = { pcHost = it },
                            label = { Text("电脑 IP") },
                            singleLine = true,
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = pcPort,
                            onValueChange = { pcPort = it.filter(Char::isDigit).take(5) },
                            label = { Text("端口") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = pcToken,
                            onValueChange = { pcToken = it.filter(Char::isDigit).take(6) },
                            label = { Text("配对码") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(pc.status, fontSize = 12.sp)
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val port = pcPort.toIntOrNull()?.takeIf { it in 1..65535 } ?: 47823
                            DockPrefs.setPcConfig(context, pcHost.trim(), port, pcToken.trim())
                            pc.connect(pcHost, port, pcToken)
                            showPcDialog = false
                        },
                    ) { Text("连接") }
                },
                dismissButton = {
                    TextButton(onClick = { showPcDialog = false }) { Text("取消") }
                },
            )
        }
    }
}

@Composable
private fun rememberClockTime(): LocalTime {
    var time by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (isActive) {
            val now = LocalTime.now()
            val untilNextMinute = 60_000L - (now.second * 1000L + now.nano / 1_000_000L)
            delay(untilNextMinute.coerceAtLeast(200L))
            time = LocalTime.now()
        }
    }
    return time
}

private data class BatteryInfo(
    val percent: Int,
    val charging: Boolean,
    val wireless: Boolean = false,
)

private enum class SettingsMode {
    SIDE,
    FULL_ONE_COLUMN,
    FULL_TWO_COLUMN,
}

@Composable
private fun rememberBatteryInfo(): BatteryInfo {
    val context = LocalContext.current
    var info by remember { mutableStateOf(BatteryInfo(76, true, false)) }

    DisposableEffect(context) {
        fun update(intent: Intent?) {
            if (intent == null) return
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            if (level >= 0 && scale > 0) {
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
                val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
                val wireless = plugged == BatteryManager.BATTERY_PLUGGED_WIRELESS
                info = BatteryInfo(level * 100 / scale, charging, wireless)
            }
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                update(intent)
            }
        }
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val sticky = ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED,
        )
        update(sticky)
        onDispose { context.unregisterReceiver(receiver) }
    }
    return info
}

private fun sendMediaKey(context: Context, keyCode: Int) {
    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
    audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
}

private fun isNotificationAccessGranted(context: Context): Boolean =
    NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)


