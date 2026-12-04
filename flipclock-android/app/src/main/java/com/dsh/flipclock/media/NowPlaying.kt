package com.dsh.flipclock.media

import android.media.session.MediaController
import android.media.session.PlaybackState
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class NowPlaying(
    val title: String = "未在播放",
    val artist: String = "在手机上播放音乐",
    val playing: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val art: ImageBitmap? = null,
    val hasSession: Boolean = false,
    val sourcePackage: String? = null,
)

/** 通知监听服务与 Compose 之间的共享状态。 */
object NowPlayingBus {
    private val _state = MutableStateFlow(NowPlaying())
    val state: StateFlow<NowPlaying> = _state.asStateFlow()

    var controller: MediaController? = null

    fun publish(value: NowPlaying) {
        _state.value = value
    }

    fun clear() {
        controller = null
        _state.value = NowPlaying()
    }

    fun playPause(): Boolean {
        val c = controller ?: return false
        val playing = c.playbackState?.state == PlaybackState.STATE_PLAYING
        return runCatching {
            if (playing) c.transportControls.pause() else c.transportControls.play()
            true
        }.getOrDefault(false)
    }

    fun next(): Boolean = runCatching {
        controller?.transportControls?.skipToNext()
        controller != null
    }.getOrDefault(false)

    fun previous(): Boolean = runCatching {
        controller?.transportControls?.skipToPrevious()
        controller != null
    }.getOrDefault(false)

    fun seek(positionMs: Long): Boolean = runCatching {
        controller?.transportControls?.seekTo(positionMs)
        controller != null
    }.getOrDefault(false)
}

