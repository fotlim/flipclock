# Windows 助手：轻量方案

> **2026-12-04 MVP 已落地**：`flipclock-helper/FlipClockHelper.exe`（C# .NET 8 WinForms 托盘，24.4 MB framework-dependent，需 .NET 8 Desktop Runtime）。已用 Edge 本地媒体验证 SMTC 歌名/进度/来源 App，WebSocket + 配对码可用；Android 端已接入连接与播放/切歌/seek 命令。体积未达到 <5 MB 目标，下一轮可换 C++/WinRT 或 Rust；详见 [flipclock-helper/README.md](../flipclock-helper/README.md)。
>
> 约束：**单文件、托盘常驻、无主窗口、无 Electron、无安装器**。它只做手机做不到的事：读取 Windows 媒体会话元数据，可选提供真实 FFT。
>
> 媒体键控制仍然走蓝牙 HID（手机 → PC，零安装）；助手不是控制链路的必需项，只是“歌名/歌手/进度/频谱”的增强。

---

## 1. 目标体积与资源

| 指标 | 目标 |
|---|---|
| 分发 | 单个 `.exe`，便携版，解压即用 |
| 体积 | **< 5 MB**（不含可选的 PFF） |
| 内存 | 常驻 < 40 MB |
| 空闲 CPU | < 0.5% |
| 启动 | < 1 s 进入托盘 |
| 窗口 | 无主窗口；只有托盘菜单和首次配对小弹窗 |
| 权限 | 不需要管理员；不写 Program Files；配置放 `%APPDATA%\FlipClock` |

## 2. 技术选型

**首选：Rust + `windows` crate（WinRT SMTC）+ `tungstenite`（WebSocket）+ `tray-icon`（Win32 托盘）。**

- 无运行时依赖，release 单文件约 3–6 MB；
- WinRT 直接调用 `GlobalSystemMediaTransportControlsSessionManager`，不需要 UI 线程；
- WebSocket 和托盘都可以在同一个进程里用少量线程完成；
- 后续 WASAPI loopback 可用 `windows` crate 的 `IAudioClient` 实现，不引入额外框架。

备选：

- **C++/WinRT + Win32 + IXWebSocket**：体积最小（1–2 MB），但开发/构建成本更高。
- **.NET 8 + NativeAOT**：开发快，但 CsWinRT + AOT 组合仍有坑，产物体积不稳定。
- **Electron / Tauri / .NET 自包含**：不满足“轻量”，不作为首选。

> 本机已有 .NET 8 SDK、VS2022 BuildTools + MSVC 14.44；Rust 未安装。若坚持 <5 MB 的目标走 Rust，需要先装 rustup；若想立刻开工，C++/WinRT 不需要新增工具链。

## 3. 进程模型

```
┌─────────────────────────────────────────────┐
│ FlipClockHelper.exe                         │
│                                             │
│  [WinRT SMTC 事件线程]  ──状态快照──┐        │
│                                     ▼        │
│  [WebSocket 服务线程]  ◀── 共享状态 / 命令队列 │
│                                     │        │
│  [托盘消息循环]  ── 退出/配对/开机自启 ──┘    │
└─────────────────────────────────────────────┘
```

- 单实例：命名互斥量 `Global\FlipClockHelper`；第二次启动只唤起托盘气泡。
- 无窗口：托盘用 `Shell_NotifyIcon`；配对弹窗用 Win32 小对话框，关闭即销毁。
- 事件驱动：订阅 SMTC 的 `MediaPropertiesChanged` / `PlaybackInfoChanged` / `TimelinePropertiesChanged`；没有事件时不轮询。
- 断线重连：手机端负责重连；助手只维持一个 WS 监听端口。

## 4. 协议（极简 JSON）

手机 → 助手：

```json
{"type":"hello","token":"482913","version":1}
{"type":"ping","t":1730000000}
{"type":"fft","enabled":false}
```

助手 → 手机：

```json
{"type":"state","title":"...","artist":"...","album":"...","playing":true,
 "positionMs":102000,"durationMs":245000,"sourceApp":"Spotify.exe",
 "artUrl":null,"canSeek":true}
{"type":"pong","t":1730000000}
{"type":"fft","bands":[0.1,0.3,...],"ts":1730000000}
```

- 默认端口 `47823`，仅监听局域网；配对码 6 位数字，托盘菜单显示/重置。
- 状态变化即时推送；同一首歌的进度每 1 s 推一次；暂停时停止进度推送。
- 封面默认不传原图，只传 `artUrl`/颜色；需要封面时再单独拉取，避免大包。
- 手机未连接时助手不录音、不算 FFT、CPU 接近 0。

## 5. 元数据

优先 `GlobalSystemMediaTransportControlsSessionManager`：

1. 取当前会话（有 `IsCurrent` 的会话优先）；
2. `TryGetMediaPropertiesAsync()` 读 Title/Artist/Album/缩略图；
3. `GetPlaybackInfo()` 读 Playing/Position；
4. `GetTimelineProperties()` 读 Start/End/Position；
5. 订阅上述事件，做 200 ms 去抖。

兼容性：

- Windows 10 1809+ / Windows 11；SMTC 对 Spotify、Chrome、Edge、foobar2000、PotPlayer 等主流播放器有效；
- 某些播放器只暴露 SMTC 不暴露 timeline，则 `canSeek=false`，手机端进度条回退到本地模拟；
- 不做 UI Automation、不读注册表、不注入进程。

## 6. 可选真实 FFT

- 默认 **关闭**；托盘菜单勾选“发送频谱”才启动 WASAPI loopback。
- 只取 16–32 个对数频段，30 fps 上限；没有音频时发 0。
- 不做音频回传，不保存音频，不写磁盘。
- 关闭后立即释放 `IAudioClient`，回到空闲 0% CPU。

## 7. 配对与安全

- 首次运行生成随机 token，写入 `%APPDATA%\FlipClock\config.json`；托盘显示 6 位配对码。
- 手机端输入配对码后，助手把 token 返回；后续 `hello` 必须带 token。
- 只接受私有网段来源；不开放公网；不要求路由器端口映射。
- 可选 mDNS 广播 `_flipclock._tcp.local`，手机自动发现；关闭时手动填 IP。
- 不做云同步、不上传任何数据。

## 8. 托盘菜单

```
FlipClock 助手
────────────────
状态：已连接 · 1 台手机
配对码：482913（点击复制）
────────────────
[ ] 开机自动启动
[ ] 发送真实频谱
[ ] 允许局域网发现
────────────────
打开日志文件夹
退出
```

- 菜单只有 6–8 项，没有设置窗口；
- 配置全部在 `config.json`，高级用户可手改；
- 日志滚动，单文件 1 MB，默认只记录连接/错误。

## 9. 构建与分发

- Rust `--release`，`strip = true`，`lto = true`，`panic = "abort"`；
- 单 exe 直接分发，不签名也能运行（正式分发建议代码签名）；
- 开机自启写 `HKCU\Software\Microsoft\Windows\CurrentVersion\Run`，卸载时删除；
- 版本号与手机端协议版本分开：`protocol: 1`。

## 10. 实施顺序

1. 托盘 + 单实例 + 配置/日志（无网络）。
2. SMTC 读取 + 控制台 JSON 打印。
3. WebSocket + 配对码 + 状态推送。
4. 手机端连接页/自动发现。
5. 可选 FFT（默认关闭）。
6. 代码签名、安装说明、Play 隐私政策补充。

> 这个助手的定位是“**后台小工具**”，不是第二个客户端。没有主界面、没有账号、没有云、没有安装器；用户甚至可以不装，只失去 PC 歌名/封面/真实频谱。
