package com.dsh.flipclock.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val BaseFontSize = 200.sp

/**
 * 单张翻页卡：整块数字在分钟变化时绕 X 轴翻一次。
 * 数字用 Canvas + TextMeasurer 按卡片尺寸缩放，保证不同分辨率下始终填满且不裁切。
 */
@Composable
fun ClockCard(
    value: String,
    container: Color,
    onContainer: Color,
    corner: Dp,
    modifier: Modifier = Modifier,
    contentDescription: String,
) {
    val shape = RoundedCornerShape(corner)
    var shown by remember { mutableStateOf(value) }
    val rotation = remember { Animatable(0f) }
    val localDensity = LocalDensity.current

    LaunchedEffect(value) {
        if (value == shown) return@LaunchedEffect
        rotation.animateTo(
            90f,
            animationSpec = tween(150, easing = FastOutLinearInEasing),
        )
        shown = value
        rotation.animateTo(
            0f,
            animationSpec = tween(240, easing = FastOutSlowInEasing),
        )
    }

    Box(
        modifier = modifier
            .shadow(elevation = corner * 0.55f, shape = shape, clip = false)
            .clip(shape)
            .background(container)
            .background(
                Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.13f), Color.Transparent),
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.13f), shape)
            .semantics { this.contentDescription = contentDescription },
    ) {
        val measurer = rememberTextMeasurer(cacheSize = 8)
        val textLayout = remember(shown, onContainer) {
            measurer.measure(
                text = shown,
                style = TextStyle(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Black,
                    fontSize = BaseFontSize,
                    lineHeight = BaseFontSize,
                    letterSpacing = (-4).sp,
                    color = onContainer,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
                maxLines = 1,
                softWrap = false,
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationX = rotation.value
                    cameraDistance = 28f * localDensity.density
                },
        ) {
            if (textLayout.size.width == 0 || textLayout.size.height == 0) return@Canvas
            val fontPx = with(localDensity) { BaseFontSize.toPx() }
            val baseline = textLayout.getLineBaseline(0)
            val glyphCenterY = baseline - fontPx * 0.36f
            val sx = size.width * 0.94f / textLayout.size.width
            val sy = size.height * 0.70f / (fontPx * 0.72f)
            val dx = (size.width - textLayout.size.width * sx) / 2f
            val dy = size.height / 2f - glyphCenterY * sy
            withTransform({
                translate(dx, dy)
                scale(sx, sy, pivot = Offset.Zero)
            }) {
                drawText(textLayout, topLeft = Offset.Zero)
            }
        }

        // 翻页缝：固定不动，数字在其中翻转
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .height(2.dp)
                .background(Color.White.copy(alpha = 0.16f)),
        )
    }
}
