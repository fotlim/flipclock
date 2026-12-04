package com.dsh.flipclock.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import com.dsh.flipclock.ui.theme.FlipPalette

/**
 * 22dp 高的轻量进度条：比 M3 Slider 的 44dp 触控容器矮一半，
 * 给竖屏/横屏的播放控件留出空间。
 */
@Composable
fun ProgressSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    palette: FlipPalette,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val start = valueRange.start
    val span = (valueRange.endInclusive - start).coerceAtLeast(0.0001f)
    var width by remember { mutableFloatStateOf(1f) }

    fun emit(x: Float) {
        val f = (x / width).coerceIn(0f, 1f)
        onValueChange(start + f * span)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(22.dp)
            .onSizeChanged { width = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(enabled, span) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset -> emit(offset.x) }
            }
            .pointerInput(enabled, span) {
                if (!enabled) return@pointerInput
                detectDragGestures(
                    onDragStart = { offset -> emit(offset.x) },
                    onDrag = { change, _ ->
                        change.consume()
                        emit(change.position.x)
                    },
                )
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val cy = size.height / 2f
            val pad = 6.dp.toPx()
            val track = 3.dp.toPx()
            val thumb = 5.dp.toPx()
            val f = ((value - start) / span).coerceIn(0f, 1f)
            val x = pad + (size.width - pad * 2f) * f
            drawLine(
                color = palette.surfaceHighest,
                start = Offset(pad, cy),
                end = Offset(size.width - pad, cy),
                strokeWidth = track,
                cap = StrokeCap.Round,
            )
            if (f > 0f) {
                drawLine(
                    color = palette.primary,
                    start = Offset(pad, cy),
                    end = Offset(x, cy),
                    strokeWidth = track,
                    cap = StrokeCap.Round,
                )
            }
            drawCircle(
                color = palette.primary,
                radius = thumb,
                center = Offset(x, cy),
            )
            drawCircle(
                color = palette.onPrimary.copy(alpha = 0.55f),
                radius = thumb * 0.42f,
                center = Offset(x, cy),
            )
        }
    }
}
