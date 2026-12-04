# FlipClock Windows 助手（MVP）

轻量托盘小工具：读取 Windows 当前媒体会话（SMTC），通过局域网 WebSocket 把歌名/歌手/进度发给手机。没有主窗口、没有安装器、没有 Electron。

- 单文件：`FlipClockHelper.exe`（24.4 MB，framework-dependent，需要 .NET 8 Desktop Runtime x64）
- 托盘常驻；无主界面；配置在 `%APPDATA%\FlipClock\`
- 默认端口 `47823`
- 无管理员权限；开机自启可选（写 HKCU Run）

> 24 MB 主要来自 .NET 的 Windows SDK / WinRT 投影。功能上已经“轻量”（托盘、无窗口、空闲 CPU 接近 0）；后续可换 C++/WinRT 或 Rust 把体积压到 <5 MB。

## 运行

1. 安装 [.NET 8 Desktop Runtime (x64)](https://dotnet.microsoft.com/download/dotnet/8.0)。
2. 双击 `FlipClockHelper.exe`。
3. 托盘出现图标；菜单里有：
   - 配对码（点击复制）
   - 本机 `ws://<IP>:47823/`（点击复制）
   - 开机自动启动
   - 打开日志目录
   - 退出
4. 首次运行时 Windows 可能弹出防火墙提示，请允许“专用网络”；否则手机连不上。

## 手机连接（协议）

手机 → 助手：

```json
{"type":"hello","token":"<PAIRING_CODE>","version":1}
{"type":"ping"}
```

助手 → 手机：

```json
{"type":"welcome","version":1}
{"type":"state","title":"sample.mp3","artist":"","album":"","playing":true,
 "positionMs":137,"durationMs":6391,"sourceApp":"MSEdge","canSeek":true}
{"type":"pong","t":1796369752225}
```

- 除 `hello` 外，未认证连接发任何消息都会收到 `{"type":"error","message":"auth required"}` 并断开。
- 配对码即 token，6 位数字；在 `%APPDATA%\FlipClock\config.json` 里。
- 状态变化即时推送；播放中每秒推一次进度。
- 手机发控制命令：

```json
{"type":"command","action":"playPause"}
{"type":"command","action":"next"}
{"type":"command","action":"previous"}
{"type":"command","action":"seek","positionMs":102000}
```

- 当前不传封面，也不做真实 FFT；这两项在后续版本。

## 为什么托盘显示“已连接 0 台”

它只统计 **WebSocket 客户端**。蓝牙 HID 配对成功不会让这个数字变化：HID 只是手机→PC 的媒体键通道，不走 TCP。需要手机在 FlipClock 设置里连接“Windows 助手”（同一局域网 + IP/端口/配对码），数字才会变成 1。

## 安全边界

- 只做媒体控制，不执行 shell、不读写任意文件。
- 默认绑定 `0.0.0.0:47823`，`ws://` 明文，仅适合家庭/可信局域网；不要做公网端口映射。
- 6 位配对码只保护媒体状态与命令，不防同网段嗅探；已强制 `hello` 后才能发命令，未认证消息会断开。
- 上架/长期使用建议：换 8–12 位 token、加失败限速/Origin 白名单、或改 TLS + 证书指纹。

## 已验证

- 用 Edge 打开本地 `sample.mp3`，手机端协议收到：
  - `title: sample.mp3`
  - `playing: true`
  - `positionMs / durationMs`
  - `sourceApp: MSEdge`
- 单文件发布版可独立启动，托盘 + WebSocket 正常。
- Android 端已接入：模拟器通过 `10.0.2.2:47823` 连接成功，手机媒体卡显示“Windows 助手”；托盘连接数变为 1。
- Windows 防火墙已为本机添加专用网络 TCP 47823 入站规则（`FlipClock Helper`）。

## 构建

```powershell
dotnet build -c Release
dotnet publish -c Release -r win-x64 --self-contained false `
  -p:PublishSingleFile=true -p:DebugType=None -p:DebugSymbols=false
```

产物：`bin\Release\net8.0-windows10.0.19041.0\win-x64\publish\FlipClockHelper.exe`。

## 后续

- 手机端 WebSocket 客户端 + 配对页（输入 IP/配对码）。
- 封面缩略图 / 真实 FFT。
- 体积优化（C++/WinRT 或 Rust）。
- 多设备记忆、自动发现（mDNS）。

