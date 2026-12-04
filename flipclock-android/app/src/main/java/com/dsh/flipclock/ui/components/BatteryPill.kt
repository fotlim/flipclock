package com.dsh.flipclock.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dsh.flipclock.ui.theme.FlipPalette

@Composable
fun BatteryPill(
    percent: Int,
    charging: Boolean,
    palette: FlipPalette,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    val fontScale = LocalDensity.current.fontScale
    Row(
        modifier = modifier
            .height(height)
            .clip(CircleShape)
            .background(palette.surfaceHigh.copy(alpha = 0.55f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
            .padding(horizontal = height * 0.41f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(height * 0.20f),
    ) {
        Canvas(modifier = Modifier.size(height * 0.44f)) {
            val w = size.width
            val h = size.height
            val bolt = Path().apply {
                moveTo(w * 0.58f, 0f)
                lineTo(w * 0.16f, h * 0.57f)
                lineTo(w * 0.46f, h * 0.57f)
                lineTo(w * 0.38f, h)
                lineTo(w * 0.84f, h * 0.42f)
                lineTo(w * 0.53f, h * 0.42f)
                close()
            }
            drawPath(bolt, color = if (charging) palette.primary else palette.onSurfaceVariant)
        }
        Text(
            text = "$percent%",
            color = palette.onSurface,
            fontSize = (height.value * 0.43f / fontScale).sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
