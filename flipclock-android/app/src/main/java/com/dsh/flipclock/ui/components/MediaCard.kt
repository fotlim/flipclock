package com.dsh.flipclock.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dsh.flipclock.ui.theme.FlipPalette

@Composable
fun MediaCard(
    title: String,
    artist: String,
    art: ImageBitmap?,
    hasSession: Boolean,
    sourceLabel: String,
    playing: Boolean,
    positionMs: Long,
    durationMs: Long,
    palette: FlipPalette,
    corner: Dp,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(corner)
    BoxWithConstraints(
        modifier = modifier
            .shadow(elevation = corner * 0.55f, shape = shape, clip = false)
            .clip(shape)
            .background(palette.surfaceHigh.copy(alpha = 0.62f))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.09f), Color.White.copy(alpha = 0.02f)),
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.14f), shape),
    ) {
        val w = maxWidth
        val h = maxHeight
        val compact = h < 480.dp
        val density = LocalDensity.current
        val padH = w * (if (compact) 0.055f else 0.067f)
        val padTop = h * (if (compact) 0.028f else 0.043f)
        val padBottom = h * (if (compact) 0.055f else 0.039f)
        val artSize = if (compact) minOf(w * 0.60f, h * 0.30f) else w * 0.66f
        val ring = artSize * 0.02f
        val titleSize = (h.value * (if (compact) 0.048f else 0.052f) / density.fontScale)
            .coerceAtLeast(16f).sp
        val artistSize = (h.value * (if (compact) 0.028f else 0.030f) / density.fontScale)
            .coerceIn(10.5f, 14f).sp
        val statusSize = (h.value * (if (compact) 0.0205f else 0.022f) / density.fontScale)
            .coerceIn(10f, 12f).sp
        val timeSize = (h.value * (if (compact) 0.018f else 0.0194f) / density.fontScale)
            .coerceIn(9.5f, 11f).sp
        val playSize = w * (if (compact) 0.190f else 0.187f)
        val sideSize = w * (if (compact) 0.135f else 0.137f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = padH, end = padH, top = padTop, bottom = padBottom),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(h * (if (compact) 0.016f else 0.043f)))

            // 封面
            Box(
                modifier = Modifier
                    .size(artSize)
                    .background(
                        Brush.linearGradient(listOf(palette.tertiary, Color.White.copy(alpha = 0.08f))),
                        CircleShape,
                    )
                    .border(2.dp, palette.tertiary.copy(alpha = 0.35f), CircleShape)
                    .padding(ring),
            ) {
                if (art != null) {
                    Image(
                        bitmap = art,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                    ) {
                        Canvas(Modifier.fillMaxSize()) {
                            drawCircle(
                                brush = Brush.linearGradient(
                                    colors = listOf(palette.artA, palette.artB),
                                    start = Offset.Zero,
                                    end = Offset(size.width, size.height),
                                ),
                            )
                            drawOval(
                                color = Color.White.copy(alpha = 0.10f),
                                topLeft = Offset(-size.width * 0.24f, size.height * 0.24f),
                                size = Size(size.width * 0.95f, size.height * 0.30f),
                            )
                            drawCircle(
                                color = Color.Black.copy(alpha = 0.18f),
                                radius = size.width * 0.38f,
                                center = Offset(size.width * 0.70f, size.height * 0.72f),
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.14f),
                                radius = size.width * 0.15f,
                                center = Offset(size.width * 0.30f, size.height * 0.27f),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(h * (if (compact) 0.014f else 0.037f)))
            Text(
                text = title,
                color = palette.onSurface,
                fontSize = titleSize,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(h * (if (compact) 0.006f else 0.010f)))
            Text(
                text = artist,
                color = palette.onSurfaceVariant,
                fontSize = artistSize,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(h * (if (compact) 0.012f else 0.019f)))
            Text(
                text = when {
                    !hasSession -> "$sourceLabel · 待播放"
                    playing -> "$sourceLabel · 播放中"
                    else -> "$sourceLabel · 已暂停"
                },
                color = palette.onSurfaceVariant,
                fontSize = statusSize,
                maxLines = 1,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.weight(1f))

            // 进度
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatTime(positionMs),
                    color = palette.onSurfaceVariant,
                    fontSize = timeSize,
                )
                Text(
                    text = formatTime(durationMs),
                    color = palette.onSurfaceVariant,
                    fontSize = timeSize,
                )
            }
            Spacer(Modifier.height(h * (if (compact) 0.014f else 0.020f)))
            ProgressSlider(
                value = positionMs.toFloat().coerceIn(0f, durationMs.toFloat()),
                valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
                onValueChange = { onSeek(it.toLong()) },
                palette = palette,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
            )

            Spacer(Modifier.height(h * (if (compact) 0.050f else 0.012f)))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                MediaButton(
                    size = sideSize,
                    background = palette.secondaryContainer,
                    onClick = onPrevious,
                    contentDescription = "上一首",
                ) {
                    MediaGlyph(
                        glyph = MediaGlyphType.Previous,
                        color = palette.onSecondaryContainer,
                        modifier = Modifier.size(sideSize * 0.42f),
                    )
                }
                MediaButton(
                    size = playSize,
                    background = palette.primary,
                    onClick = onPlayPause,
                    contentDescription = if (playing) "暂停" else "播放",
                ) {
                    MediaGlyph(
                        glyph = if (playing) MediaGlyphType.Pause else MediaGlyphType.Play,
                        color = palette.onPrimary,
                        modifier = Modifier.size(playSize * 0.38f),
                    )
                }
                MediaButton(
                    size = sideSize,
                    background = palette.secondaryContainer,
                    onClick = onNext,
                    contentDescription = "下一首",
                ) {
                    MediaGlyph(
                        glyph = MediaGlyphType.Next,
                        color = palette.onSecondaryContainer,
                        modifier = Modifier.size(sideSize * 0.42f),
                    )
                }
            }
        }
    }
}

@Composable
internal fun MediaButton(
    size: Dp,
    background: Color,
    onClick: () -> Unit,
    contentDescription: String,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(background)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

internal fun formatTime(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}

internal enum class MediaGlyphType { Play, Pause, Previous, Next }

@Composable
internal fun MediaGlyph(
    glyph: MediaGlyphType,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        when (glyph) {
            MediaGlyphType.Play -> {
                val path = Path().apply {
                    moveTo(w * 0.28f, h * 0.16f)
                    lineTo(w * 0.86f, h * 0.50f)
                    lineTo(w * 0.28f, h * 0.84f)
                    close()
                }
                drawPath(path, color)
            }
            MediaGlyphType.Pause -> {
                drawRect(color, Offset(w * 0.26f, h * 0.16f), Size(w * 0.16f, h * 0.68f))
                drawRect(color, Offset(w * 0.58f, h * 0.16f), Size(w * 0.16f, h * 0.68f))
            }
            MediaGlyphType.Previous -> {
                drawRect(color, Offset(w * 0.16f, h * 0.16f), Size(w * 0.12f, h * 0.68f))
                val path = Path().apply {
                    moveTo(w * 0.84f, h * 0.16f)
                    lineTo(w * 0.32f, h * 0.50f)
                    lineTo(w * 0.84f, h * 0.84f)
                    close()
                }
                drawPath(path, color)
            }
            MediaGlyphType.Next -> {
                val path = Path().apply {
                    moveTo(w * 0.16f, h * 0.16f)
                    lineTo(w * 0.68f, h * 0.50f)
                    lineTo(w * 0.16f, h * 0.84f)
                    close()
                }
                drawPath(path, color)
                drawRect(color, Offset(w * 0.72f, h * 0.16f), Size(w * 0.12f, h * 0.68f))
            }
        }
    }
}



