package com.dsh.flipclock.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dsh.flipclock.ui.theme.FlipPalette
import com.dsh.flipclock.ui.theme.FlipPalettes

/**
 * 自适应设置面板：
 * - 宽屏（平板 / 桌面）：右侧单列抽屉；
 * - 矮屏（手机横屏，<560dp 高）：全屏 + 双列，避免单列每屏只能看到两三行。
 */
@Composable
fun AdaptiveSettingsPanel(
    compact: Boolean,
    columns: Int,
    palette: FlipPalette,
    onPaletteChange: (FlipPalette) -> Unit,
    dim: Float,
    onDimChange: (Float) -> Unit,
    auroraEnabled: Boolean,
    onAuroraChange: (Boolean) -> Unit,
    autoEnter: Boolean,
    onAutoEnterChange: (Boolean) -> Unit,
    overlayGranted: Boolean,
    onRequestOverlay: () -> Unit,
    onRequestAutoStart: () -> Unit,
    batteryPercent: Int,
    notificationAccess: Boolean,
    onRequestNotificationAccess: () -> Unit,
    hidMessage: String,
    hidConnected: Boolean,
    onEnableHid: () -> Unit,
    onHidDiscoverable: () -> Unit,
    onOpenBluetooth: () -> Unit,
    pcConnected: Boolean,
    pcStatus: String,
    onOpenPcDialog: () -> Unit,
    onDisconnectPc: () -> Unit,
    chargingLabel: String,
    onClose: () -> Unit,
) {
    val shape = if (compact) {
        RoundedCornerShape(0.dp)
    } else {
        RoundedCornerShape(topStart = 32.dp, bottomStart = 32.dp)
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (compact) {
                    Modifier
                } else {
                    Modifier
                        .shadow(elevation = 24.dp, shape = shape)
                        .clip(shape)
                }
            )
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.surfaceLow, palette.background),
                )
            )
            .then(
                if (compact) {
                    Modifier
                } else {
                    Modifier.border(1.dp, Color.White.copy(alpha = 0.10f), shape)
                }
            )
            .padding(
                start = if (compact) 20.dp else 24.dp,
                end = if (compact) 20.dp else 24.dp,
                top = if (compact) 12.dp else 16.dp,
                bottom = 10.dp,
            ),
    ) {
        SettingsHeader(
            compact = compact,
            palette = palette,
            onClose = onClose,
        )

        Spacer(Modifier.height(if (compact) 10.dp else 16.dp))

        if (columns == 1) {
            HeroCard(
                palette = palette,
                batteryPercent = batteryPercent,
                chargingLabel = chargingLabel,
            )
            Spacer(Modifier.height(14.dp))
        }

        if (columns == 3) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                ) {
                    ThemeBlock(palette, onPaletteChange)
                    Spacer(Modifier.height(18.dp))
                    BrightnessBlock(palette, dim, onDimChange)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                ) {
                    AuroraBlock(palette, auroraEnabled, onAuroraChange)
                    Spacer(Modifier.height(18.dp))
                    ChargeBlock(
                        palette = palette,
                        autoEnter = autoEnter,
                        onAutoEnterChange = onAutoEnterChange,
                        overlayGranted = overlayGranted,
                        onRequestOverlay = onRequestOverlay,
                        onRequestAutoStart = onRequestAutoStart,
                        chargingLabel = chargingLabel,
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                ) {
                    MediaBlock(
                        palette = palette,
                        granted = notificationAccess,
                        onRequest = onRequestNotificationAccess,
                    )
                    Spacer(Modifier.height(18.dp))
                    PcBlock(
                        palette = palette,
                        connected = pcConnected,
                        status = pcStatus,
                        onConnect = onOpenPcDialog,
                        onDisconnect = onDisconnectPc,
                    )
                    Spacer(Modifier.height(18.dp))
                    HidBlock(
                        palette = palette,
                        connected = hidConnected,
                        message = hidMessage,
                        onEnable = onEnableHid,
                        onDiscoverable = onHidDiscoverable,
                        onOpenBluetooth = onOpenBluetooth,
                    )
                }
            }
        } else if (columns == 2) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(28.dp),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                ) {
                    ThemeBlock(palette, onPaletteChange)
                    Spacer(Modifier.height(18.dp))
                    BrightnessBlock(palette, dim, onDimChange)
                    Spacer(Modifier.height(18.dp))
                    AuroraBlock(palette, auroraEnabled, onAuroraChange)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                ) {
                    ChargeBlock(
                        palette = palette,
                        autoEnter = autoEnter,
                        onAutoEnterChange = onAutoEnterChange,
                        overlayGranted = overlayGranted,
                        onRequestOverlay = onRequestOverlay,
                        onRequestAutoStart = onRequestAutoStart,
                        chargingLabel = chargingLabel,
                    )
                    Spacer(Modifier.height(18.dp))
                    MediaBlock(
                        palette = palette,
                        granted = notificationAccess,
                        onRequest = onRequestNotificationAccess,
                    )
                    Spacer(Modifier.height(18.dp))
                    PcBlock(
                        palette = palette,
                        connected = pcConnected,
                        status = pcStatus,
                        onConnect = onOpenPcDialog,
                        onDisconnect = onDisconnectPc,
                    )
                    Spacer(Modifier.height(18.dp))
                    HidBlock(
                        palette = palette,
                        connected = hidConnected,
                        message = hidMessage,
                        onEnable = onEnableHid,
                        onDiscoverable = onHidDiscoverable,
                        onOpenBluetooth = onOpenBluetooth,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                ThemeBlock(palette, onPaletteChange)
                Spacer(Modifier.height(22.dp))
                BrightnessBlock(palette, dim, onDimChange)
                Spacer(Modifier.height(18.dp))
                AuroraBlock(palette, auroraEnabled, onAuroraChange)
                Spacer(Modifier.height(18.dp))
                ChargeBlock(
                    palette = palette,
                    autoEnter = autoEnter,
                    onAutoEnterChange = onAutoEnterChange,
                    overlayGranted = overlayGranted,
                    onRequestOverlay = onRequestOverlay,
                    onRequestAutoStart = onRequestAutoStart,
                    chargingLabel = chargingLabel,
                )
                Spacer(Modifier.height(18.dp))
                MediaBlock(
                    palette = palette,
                    granted = notificationAccess,
                    onRequest = onRequestNotificationAccess,
                )
                Spacer(Modifier.height(18.dp))
                PcBlock(
                    palette = palette,
                    connected = pcConnected,
                    status = pcStatus,
                    onConnect = onOpenPcDialog,
                    onDisconnect = onDisconnectPc,
                )
                Spacer(Modifier.height(18.dp))
                HidBlock(
                    palette = palette,
                    connected = hidConnected,
                    message = hidMessage,
                    onEnable = onEnableHid,
                    onDiscoverable = onHidDiscoverable,
                    onOpenBluetooth = onOpenBluetooth,
                )
                Spacer(Modifier.height(18.dp))
                AboutBlock(palette)
                Spacer(Modifier.height(12.dp))
                MvpNote(palette)
            }
        }

        Spacer(Modifier.height(8.dp))
        Button(
            onClick = onClose,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.primary,
                contentColor = palette.onPrimary,
            ),
        ) {
            Text("完成", fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "FlipClock 0.1.0 · minSdk 28",
            color = palette.onSurfaceVariant,
            fontSize = 11.sp,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun SettingsHeader(
    compact: Boolean,
    palette: FlipPalette,
    onClose: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "设置",
                color = palette.onSurface,
                fontSize = if (compact) 22.sp else 26.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "桌面时钟 · 外观与连接",
                color = palette.onSurfaceVariant,
                fontSize = 12.sp,
            )
        }
        Box(
            modifier = Modifier
                .size(if (compact) 38.dp else 42.dp)
                .clip(CircleShape)
                .background(palette.surfaceHighest)
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "关闭",
                tint = palette.onSurface,
                modifier = Modifier.size(if (compact) 18.dp else 20.dp),
            )
        }
    }
}

@Composable
private fun ThemeBlock(
    palette: FlipPalette,
    onPaletteChange: (FlipPalette) -> Unit,
) {
    Column {
        SectionLabel("主题", palette)
        Spacer(Modifier.height(10.dp))
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val swatchSize = if (maxWidth < 340.dp) 32.dp else 38.dp
            val swatchGap = if (maxWidth < 340.dp) 8.dp else 12.dp
            Row(horizontalArrangement = Arrangement.spacedBy(swatchGap)) {
                FlipPalettes.forEach { item ->
                    val selected = item.id == palette.id
                    Box(
                        modifier = Modifier
                            .size(swatchSize)
                            .clip(CircleShape)
                            .background(item.primary)
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) Color.White else Color.White.copy(alpha = 0.18f),
                                shape = CircleShape,
                            )
                            .clickable { onPaletteChange(item) },
                    )
                }
            }
        }
    }
}

@Composable
private fun BrightnessBlock(
    palette: FlipPalette,
    dim: Float,
    onDimChange: (Float) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("亮度", color = palette.onSurface, fontSize = 15.sp)
            Text(
                text = "遮罩 ${(dim * 100).toInt()}%",
                color = palette.onSurfaceVariant,
                fontSize = 13.sp,
            )
        }
        Slider(
            value = dim,
            onValueChange = onDimChange,
            valueRange = 0f..0.72f,
            colors = SliderDefaults.colors(
                thumbColor = palette.primary,
                activeTrackColor = palette.primary,
                inactiveTrackColor = palette.surfaceHighest,
            ),
        )
    }
}

@Composable
private fun AuroraBlock(
    palette: FlipPalette,
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("背景动效", color = palette.onSurface, fontSize = 15.sp)
            Text(
                text = "极光背景 · 不占前台",
                color = palette.onSurfaceVariant,
                fontSize = 12.sp,
            )
        }
        Switch(
            checked = enabled,
            onCheckedChange = onEnabledChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onPrimary,
                checkedTrackColor = palette.primary,
                uncheckedThumbColor = palette.onSurfaceVariant,
                uncheckedTrackColor = palette.surfaceHighest,
            ),
        )
    }
}

@Composable
private fun ChargeBlock(
    palette: FlipPalette,
    autoEnter: Boolean,
    onAutoEnterChange: (Boolean) -> Unit,
    overlayGranted: Boolean,
    onRequestOverlay: () -> Unit,
    onRequestAutoStart: () -> Unit,
    chargingLabel: String,
) {
    Column {
        SectionLabel("充电", palette)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("无线充电自动进入", color = palette.onSurface, fontSize = 15.sp)
                Text(
                    text = "放到无线充电器上自动打开",
                    color = palette.onSurfaceVariant,
                    fontSize = 12.sp,
                )
            }
            Switch(
                checked = autoEnter,
                onCheckedChange = onAutoEnterChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = palette.onPrimary,
                    checkedTrackColor = palette.primary,
                    uncheckedThumbColor = palette.onSurfaceVariant,
                    uncheckedTrackColor = palette.surfaceHighest,
                ),
            )
        }
        Spacer(Modifier.height(14.dp))
        InfoRow("当前充电", chargingLabel, palette)
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("后台弹出界面", color = palette.onSurfaceVariant, fontSize = 13.sp)
            Text(
                text = if (overlayGranted) "已允许" else "去允许",
                color = if (overlayGranted) palette.onSurface else palette.primary,
                fontSize = 13.sp,
                fontWeight = if (overlayGranted) FontWeight.Normal else FontWeight.SemiBold,
                modifier = Modifier.clickable {
                    if (!overlayGranted) onRequestOverlay()
                },
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("系统自启动", color = palette.onSurfaceVariant, fontSize = 13.sp)
            Text(
                text = "去设置",
                color = palette.primary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable(onClick = onRequestAutoStart),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "MIUI / HyperOS / ColorOS 还需允许“自启动”和“无省电限制”，否则系统会杀掉监听服务。",
            color = palette.onSurfaceVariant,
            fontSize = 11.sp,
            lineHeight = 16.sp,
        )
    }
}

@Composable
private fun PcBlock(
    palette: FlipPalette,
    connected: Boolean,
    status: String,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
) {
    Column {
        SectionLabel("Windows 助手", palette)
        Spacer(Modifier.height(8.dp))
        InfoRow("PC 媒体", if (connected) "已连接" else "未连接", palette)
        Spacer(Modifier.height(4.dp))
        Text(
            text = status,
            color = palette.onSurfaceVariant,
            fontSize = 11.sp,
            lineHeight = 16.sp,
        )
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = if (connected) onDisconnect else onConnect,
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp),
            contentPadding = PaddingValues(0.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (connected) palette.secondaryContainer else palette.primary,
                contentColor = if (connected) palette.onSecondaryContainer else palette.onPrimary,
            ),
        ) {
            Text(if (connected) "断开 Windows 助手" else "连接 Windows 助手", fontSize = 12.sp)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "手机与电脑需在同一局域网；先运行 FlipClockHelper.exe。",
            color = palette.onSurfaceVariant,
            fontSize = 11.sp,
            lineHeight = 16.sp,
        )
    }
}

@Composable
private fun HidBlock(
    palette: FlipPalette,
    connected: Boolean,
    message: String,
    onEnable: () -> Unit,
    onDiscoverable: () -> Unit,
    onOpenBluetooth: () -> Unit,
) {
    Column {
        SectionLabel("电脑连接", palette)
        Spacer(Modifier.height(8.dp))
        InfoRow("蓝牙 HID", if (connected) "已连接" else "未连接", palette)
        Spacer(Modifier.height(4.dp))
        Text(
            text = message,
            color = palette.onSurfaceVariant,
            fontSize = 11.sp,
            lineHeight = 16.sp,
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onEnable,
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp),
                contentPadding = PaddingValues(0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primary,
                    contentColor = palette.onPrimary,
                ),
            ) {
                Text("启用 / 注册", fontSize = 12.sp)
            }
            Button(
                onClick = onDiscoverable,
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp),
                contentPadding = PaddingValues(0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.secondaryContainer,
                    contentColor = palette.onSecondaryContainer,
                ),
            ) {
                Text("让电脑发现", fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "蓝牙设置",
            color = palette.primary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clickable(onClick = onOpenBluetooth),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "在电脑蓝牙中添加 FlipClock Remote；配对后播放/切歌键直接控制 Windows 媒体。",
            color = palette.onSurfaceVariant,
            fontSize = 11.sp,
            lineHeight = 16.sp,
        )
    }
}

@Composable
private fun MediaBlock(
    palette: FlipPalette,
    granted: Boolean,
    onRequest: () -> Unit,
) {
    Column {
        SectionLabel("媒体", palette)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("通知使用权", color = palette.onSurfaceVariant, fontSize = 13.sp)
            Text(
                text = if (granted) "已授权" else "去授权",
                color = if (granted) palette.onSurface else palette.primary,
                fontSize = 13.sp,
                fontWeight = if (granted) FontWeight.Normal else FontWeight.SemiBold,
                modifier = Modifier.clickable { if (!granted) onRequest() },
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "用于读取手机当前播放的歌曲、歌手和封面；仅本地使用。",
            color = palette.onSurfaceVariant,
            fontSize = 11.sp,
            lineHeight = 16.sp,
        )
    }
}

@Composable
private fun HeroCard(
    palette: FlipPalette,
    batteryPercent: Int,
    chargingLabel: String,
) {
    val shape = RoundedCornerShape(22.dp)
    val manufacturer = Build.MANUFACTURER.takeIf { !it.equals("unknown", ignoreCase = true) }
    val modelName = Build.MODEL.takeIf {
        !it.startsWith("unknown", ignoreCase = true) && !it.contains("sdk", ignoreCase = true)
    }
    val model = listOfNotNull(manufacturer, modelName).joinToString(" ").ifBlank { "Android 设备" }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.surfaceHighest.copy(alpha = 0.45f))
            .border(1.dp, Color.White.copy(alpha = 0.09f), shape)
            .padding(14.dp),
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(palette.primary, palette.tertiary))),
                )
                Spacer(Modifier.size(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "FlipClock",
                        color = palette.onSurface,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "$model · Android ${Build.VERSION.RELEASE}",
                        color = palette.onSurfaceVariant,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.size(10.dp))
                Text(
                    text = "$batteryPercent%",
                    color = palette.onSurface,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                Text(
                    text = chargingLabel,
                    color = palette.onSurfaceVariant,
                    fontSize = 10.sp,
                )
            }
        }
    }
}

@Composable
private fun AboutBlock(palette: FlipPalette) {
    Column {
        SectionLabel("关于", palette)
        Spacer(Modifier.height(8.dp))
        InfoRow("版本", "0.1.0", palette)
        Spacer(Modifier.height(8.dp))
        InfoRow("最低系统", "Android 9 · API 28", palette)
        Spacer(Modifier.height(8.dp))
        InfoRow("编译 / 目标", "SDK 36", palette)
    }
}

@Composable
private fun MvpNote(palette: FlipPalette) {
    Text(
        text = "当前为界面 MVP：本机媒体键与主题已完成；蓝牙 HID、Windows 助手与通知监听在下一阶段接入。",
        color = palette.onSurfaceVariant,
        fontSize = 11.sp,
        lineHeight = 16.sp,
    )
}

@Composable
private fun SectionLabel(text: String, palette: FlipPalette) {
    Text(
        text = text,
        color = palette.primary,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun InfoRow(label: String, value: String, palette: FlipPalette) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = palette.onSurfaceVariant, fontSize = 13.sp)
        Text(value, color = palette.onSurface, fontSize = 13.sp)
    }
}
