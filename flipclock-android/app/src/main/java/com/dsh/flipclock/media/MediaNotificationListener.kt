package com.dsh.flipclock.media

import android.app.Notification
import android.content.ComponentName
import android.media.session.MediaController
import android.media.MediaMetadata
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.ui.graphics.asImageBitmap

/**
 * 读取手机当前播放的媒体会话。需要用户在系统里授予“通知使用权”。
 * 这是 Full/本机媒体信息能力；Play 标准版后续可拆成可选 flavor。
 */
class MediaNotificationListener : NotificationListenerService() {

    private val sessionManager: MediaSessionManager by lazy {
        getSystemService(MediaSessionManager::class.java)
    }
    private var controller: MediaController? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    private val callback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = publish()
        override fun onPlaybackStateChanged(state: PlaybackState?) = publish()
        override fun onSessionDestroyed() = refreshSessions()
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        refreshSessions()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        detach()
        NowPlayingBus.clear()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        // 只在媒体通知变化时刷新，避免每条通知都触发会话扫描。
        if (sbn?.notification?.extras?.containsKey(Notification.EXTRA_MEDIA_SESSION) == true) {
            refreshSessions()
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refreshSessions()
    }

    override fun onDestroy() {
        detach()
        super.onDestroy()
    }

    private fun refreshSessions() {
        val sessions = runCatching {
            sessionManager.getActiveSessions(
                ComponentName(this, MediaNotificationListener::class.java),
            )
        }.getOrNull().orEmpty()

        if (sessions.isEmpty()) {
            detach()
            NowPlayingBus.clear()
            return
        }

        val selected = sessions.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: sessions.first()

        if (selected.sessionToken != controller?.sessionToken) {
            detach()
            controller = selected
            selected.registerCallback(callback, mainHandler)
            NowPlayingBus.controller = selected
        }
        publish()
    }

    private fun publish() {
        val c = controller ?: run {
            NowPlayingBus.clear()
            return
        }
        val metadata = c.metadata
        val playback = c.playbackState

        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: "未在播放"
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            ?: ""
        val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
        val position = playback?.position ?: 0L
        val artBitmap = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)

        NowPlayingBus.publish(
            NowPlaying(
                title = title,
                artist = artist,
                playing = playback?.state == PlaybackState.STATE_PLAYING,
                positionMs = position.coerceAtLeast(0L),
                durationMs = duration.coerceAtLeast(0L),
                art = artBitmap?.asImageBitmap(),
                hasSession = true,
                sourcePackage = c.packageName,
            ),
        )
    }

    private fun detach() {
        controller?.let {
            runCatching { it.unregisterCallback(callback) }
        }
        controller = null
        NowPlayingBus.controller = null
    }
}

