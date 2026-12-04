package com.dsh.flipclock.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dsh.flipclock.ui.theme.FlipPalette

/**
 * 竖屏媒体卡：横向布局（封面在左，歌名/控件在右），适合 353×205dp 这种矮卡。
 */
@Composable
fun MediaCardPortrait(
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
        val pad = (h * 0.05f).coerceIn(8.dp, 14.dp)
        val artSize = (h * 0.42f).coerceIn(78.dp, 140.dp)
        val titleSize = (h.value * 0.088f).coerceIn(16f, 22f).sp
        val artistSize = (h.value * 0.058f).coerceIn(11f, 14f).sp
        val statusSize = (h.value * 0.048f).coerceIn(9.5f, 12f).sp
        val timeSize = (h.value * 0.050f).coerceIn(9f, 11f).sp
        val playSize = (h * 0.20f).coerceIn(38.dp, 48.dp)
        val sideSize = (h * 0.15f).coerceIn(30.dp, 38.dp)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = pad, vertical = pad),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(artSize),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PortraitAlbumArt(palette, artSize, art)
                Spacer(Modifier.size(12.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(artSize),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = title,
                        color = palette.onSurface,
                        fontSize = titleSize,
                        lineHeight = titleSize * 1.15f,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Column {
                        Text(
                            text = artist,
                            color = palette.onSurfaceVariant,
                            fontSize = artistSize,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = when {
                                !hasSession -> "$sourceLabel · 待播放"
                                playing -> "$sourceLabel · 播放中"
                                else -> "$sourceLabel · 已暂停"
                            },
                            color = palette.onSurfaceVariant,
                            fontSize = statusSize,
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(Modifier.weight(1f))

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

            ProgressSlider(
                value = positionMs.toFloat().coerceIn(0f, durationMs.toFloat()),
                valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
                onValueChange = { onSeek(it.toLong()) },
                palette = palette,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
            )

            Spacer(Modifier.height(2.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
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
                        modifier = Modifier.size(sideSize * 0.50f),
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
                        modifier = Modifier.size(playSize * 0.44f),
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
                        modifier = Modifier.size(sideSize * 0.50f),
                    )
                }
            }
        }
    }
}

@Composable
private fun PortraitAlbumArt(palette: FlipPalette, diameter: Dp, art: ImageBitmap?) {
    val ring = diameter * 0.02f
    Box(
        modifier = Modifier
            .size(diameter)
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
}

