package com.dsh.flipclock.integration

import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class PcNowPlaying(
    val title: String = "未在播放",
    val artist: String = "",
    val album: String = "",
    val playing: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val sourceApp: String = "",
    val canSeek: Boolean = false,
)

/** 连接 Windows 助手的 WebSocket，读取 PC 媒体状态并把按键命令发过去。 */
class PcHelperClient {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    private var webSocket: WebSocket? = null
    private var token: String = ""
    private var host: String = ""
    private var port: Int = 47823
    private var generation = 0

    var connected by mutableStateOf(false)
        private set
    var status by mutableStateOf("未连接 Windows 助手")
        private set
    var state by mutableStateOf<PcNowPlaying?>(null)
        private set

    fun connect(host: String, port: Int, token: String) {
        disconnect()
        this.host = host.trim()
        this.port = port
        this.token = token.trim()
        if (this.host.isEmpty()) {
            status = "请填写电脑 IP"
            return
        }

        status = "正在连接 ${this.host}:${this.port}…"
        val url = "ws://${this.host}:${this.port}/"
        val gen = ++generation
        val request = runCatching { Request.Builder().url(url).build() }.getOrElse {
            status = "地址无效：${it.message}"
            connected = false
            return
        }
        runCatching {
            webSocket = client.newWebSocket(request, object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: okhttp3.Response) {
                    if (gen != generation) return
                    val hello = JSONObject()
                        .put("type", "hello")
                        .put("token", this@PcHelperClient.token)
                        .put("version", 1)
                    webSocket.send(hello.toString())
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    if (gen != generation) return
                    handleMessage(text)
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: okhttp3.Response?) {
                    if (gen != generation) return
                    post {
                        connected = false
                        status = "连接失败：${t.message ?: "网络不可达"}"
                        this@PcHelperClient.webSocket = null
                    }
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    if (gen != generation) return
                    post {
                        connected = false
                        status = "助手已断开"
                        this@PcHelperClient.webSocket = null
                    }
                }
            })
        }.onFailure {
            status = "无法建立连接：${it.message}"
            connected = false
        }
    }

    private fun handleMessage(text: String) {
        val json = runCatching { JSONObject(text) }.getOrNull() ?: return
        when (json.optString("type")) {
            "welcome" -> post {
                connected = true
                status = "已连接 Windows 助手"
            }
            "state" -> {
                val pc = PcNowPlaying(
                    title = json.optString("title", "未在播放"),
                    artist = json.optString("artist", ""),
                    album = json.optString("album", ""),
                    playing = json.optBoolean("playing", false),
                    positionMs = json.optLong("positionMs", 0L),
                    durationMs = json.optLong("durationMs", 0L),
                    sourceApp = json.optString("sourceApp", ""),
                    canSeek = json.optBoolean("canSeek", false),
                )
                post { state = pc }
            }
            "error" -> post {
                connected = false
                status = "助手拒绝连接：${json.optString("message")}"
            }
        }
    }

    fun playPause() = sendCommand("playPause")
    fun next() = sendCommand("next")
    fun previous() = sendCommand("previous")
    fun seek(positionMs: Long) = sendCommand("seek", positionMs)

    private fun sendCommand(action: String, positionMs: Long = 0L) {
        val ws = webSocket ?: return
        if (!connected) return
        val json = JSONObject().put("type", "command").put("action", action)
        if (action == "seek") json.put("positionMs", positionMs)
        runCatching { ws.send(json.toString()) }
    }

    fun disconnect() {
        generation++
        runCatching { webSocket?.close(1000, "bye") }
        webSocket = null
        connected = false
        state = null
        status = "未连接 Windows 助手"
    }

    private fun post(block: () -> Unit) {
        mainHandler.post(block)
    }
}
