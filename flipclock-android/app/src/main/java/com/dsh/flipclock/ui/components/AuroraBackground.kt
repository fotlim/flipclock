package com.dsh.flipclock.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.dsh.flipclock.ui.theme.FlipPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 纯背景层：极光铺满画布，位于两张时钟卡和媒体卡后方。
 * 不占前台空间，不画底部频谱条；暂停时只保留低亮度呼吸。
 */
@Composable
fun AuroraBackground(
    palette: FlipPalette,
    playing: Boolean,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "aurora")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(34000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "drift",
    )
    val breath by transition.animateFloat(
        initialValue = 0.78f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "breath",
    )

    Canvas(modifier) {
        val energy = if (playing) 0.15f * breath else 0.07f
        // 环境底光
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(palette.primary.copy(alpha = 0.05f), Color.Transparent),
                center = Offset(size.width * 0.12f, size.height * 0.08f),
                radius = size.width * 0.55f,
            ),
        )
        // 四团缓慢漂移的极光
        for (i in 0 until 4) {
            val phase = drift + i * (PI / 2).toFloat()
            val cx = size.width * (0.16f + 0.23f * i) + sin(phase) * size.width * 0.045f
            val cy = size.height * (0.34f + 0.15f * (i % 2)) + cos(phase * 0.8f) * size.height * 0.09f
            val radius = size.minDimension * (0.34f + 0.06f * sin(phase * 1.3f))
            val color = if (i % 2 == 0) palette.primary else palette.tertiary
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = energy), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = radius,
                ),
                radius = radius,
                center = Offset(cx, cy),
            )
        }
    }
}
