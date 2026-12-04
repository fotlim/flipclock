package com.dsh.flipclock.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.dp
import com.dsh.flipclock.ui.components.BatteryPill
import com.dsh.flipclock.ui.components.ClockCard
import com.dsh.flipclock.ui.components.MediaCardPortrait
import com.dsh.flipclock.ui.theme.FlipPalette

/**
 * 竖屏布局：两张时钟卡上下堆叠，媒体卡横向铺在底部。
 * 没有把横屏三列硬挤成竖屏，避免 393dp 宽下媒体卡只剩 98dp。
 */
@Composable
fun PortraitDock(
    hour: String,
    minute: String,
    batteryPercent: Int,
    batteryCharging: Boolean,
    palette: FlipPalette,
    playing: Boolean,
    positionMs: Long,
    durationMs: Long,
    title: String,
    artist: String,
    art: ImageBitmap?,
    hasSession: Boolean,
    sourceLabel: String,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val margin = maxWidth * 0.05f
        val top = maxHeight * 0.065f
        val cardH = maxHeight * 0.290f
        val mediaH = (maxHeight * 0.255f).coerceAtLeast(226.dp)
        val gap = maxHeight * 0.015f
        val cardW = maxWidth - margin * 2f
        val corner = (maxHeight * 0.055f).coerceIn(24.dp, 40.dp)
        val batteryH = (maxHeight * 0.042f).coerceIn(32.dp, 48.dp)
        val stripTop = maxHeight * 0.014f
        val minuteY = top + cardH + gap
        val mediaY = minuteY + cardH + gap

        BatteryPill(
            percent = batteryPercent,
            charging = batteryCharging,
            palette = palette,
            height = batteryH,
            modifier = Modifier.offset(x = margin, y = stripTop),
        )

        Box(
            modifier = Modifier
                .offset(x = maxWidth - margin - batteryH, y = stripTop)
                .size(batteryH)
                .clip(CircleShape)
                .background(palette.surfaceHigh.copy(alpha = 0.55f))
                .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                .clickable(onClick = onOpenSettings),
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
            value = hour,
            container = palette.primaryContainer.copy(alpha = 0.86f),
            onContainer = palette.onPrimaryContainer,
            corner = corner,
            contentDescription = "小时 $hour",
            modifier = Modifier
                .offset(x = margin, y = top)
                .size(width = cardW, height = cardH),
        )

        ClockCard(
            value = minute,
            container = palette.tertiaryContainer.copy(alpha = 0.84f),
            onContainer = palette.onTertiaryContainer,
            corner = corner,
            contentDescription = "分钟 $minute",
            modifier = Modifier
                .offset(x = margin, y = minuteY)
                .size(width = cardW, height = cardH),
        )

        MediaCardPortrait(
            title = title,
            artist = artist,
            art = art,
            hasSession = hasSession,
            sourceLabel = sourceLabel,
            playing = playing,
            positionMs = positionMs,
            durationMs = durationMs,
            palette = palette,
            corner = corner,
            onPlayPause = onPlayPause,
            onPrevious = onPrevious,
            onNext = onNext,
            onSeek = onSeek,
            modifier = Modifier
                .offset(x = margin, y = mediaY)
                .size(width = cardW, height = mediaH),
        )
    }
}
