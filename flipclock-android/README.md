# FlipClock · Android 桌面时钟（MVP）

横屏翻页时钟 + 手机电量 + 媒体控制。设计稿见 [`../flipclock-survey/design/index.html`](../flipclock-survey/design/index.html)。

![主屏](screenshots/app-main-release.png)

![竖屏主屏](screenshots/app-main-portrait.png)

![设置侧栏（宽屏）](screenshots/app-settings.png)

![设置全屏双列（矮屏 / 手机横屏）](screenshots/app-settings-compact.png)

![设置全屏单列（竖屏）](screenshots/app-settings-portrait.png)

## 安装

已构建并签名（debug keystore）的可安装包：

- [`FlipClock-0.1.0-release.apk`](FlipClock-0.1.0-release.apk) — 2.24 MB，`minSdk 28`，`targetSdk 36`。

```powershell
adb install -r FlipClock-0.1.0-release.apk
```

> 这是 MVP 测试签名，不能直接上架 Google Play；正式发布需要换成自己的 upload keystore。

## 当前已实现

- Kotlin + Jetpack Compose，`minSdk 28`、`compileSdk / targetSdk 36`。
- 2400×1080 比例的主屏自适布局：上/下 7.04%、左右 3.33%，两张 760×928 时钟卡 + 600×928 媒体卡。
- 翻页数字：`Canvas + TextMeasurer` 按卡片尺寸缩放；分钟变化时绕 X 轴翻页；翻页缝固定。
- 电量胶囊：监听 `ACTION_BATTERY_CHANGED`，显示电量与充电状态。
- 媒体信息改为**真实读取手机当前媒体会话**：`NotificationListenerService` + `MediaSessionManager` 读取歌名、歌手、时长、进度、专辑封面；控件通过 `MediaController` 控制当前播放器（无会话时回退本机媒体键）。
- 媒体卡封面/歌名已加大；封面支持真实专辑图，没封面时用渐变占位。没有授权/没有播放时显示“未在播放”。
- 进度条改为 **22dp 自绘轻量进度条**（比 M3 Slider 44dp 容器矮一半），竖屏播放键不再被父约束压成椭圆，横屏底部留白也更稳定。
- 媒体卡文字设置可读下限（歌名 ≥16sp、歌手 ≥10.5sp、状态 ≥10sp），避免小卡上出现 6–9sp 的不可读文字。
- 进度条使用 **Material 3 原生 `Slider`** 的旧实现已移除；播放控制保持全宽 `SpaceEvenly` 三等分布局，主播放键更大、左右切歌键对称，横竖屏都重新排过。
- 来源胶囊已移除：来源改由状态行显示（“手机媒体”或“蓝牙 HID” · 播放中/已暂停/待播放）。
- **蓝牙 HID**：注册为 Consumer Control 媒体遥控器，电脑配对后播放/暂停/上一首/下一首走标准 HID 报告；设置里提供“启用/注册”“让电脑发现”“蓝牙设置”。
- **无线充电自动进入**：前景服务每 4 秒轮询电池状态 + `POWER_CONNECTED` 广播；识别 `BATTERY_PLUGGED_WIRELESS` 后把主界面拉到前台。App 已在前台时跳过重复启动，避免启动瞬间 ANR。
- 设置新增“充电 / 媒体 / 电脑连接”分区：自动进入开关、当前充电方式、后台弹出界面、系统自启动、通知使用权、HID 注册。
- **自适应布局**：
  - 横屏：手机/平板按 20:9 比例缩放；手机横屏下媒体卡加宽到 28%，控件不再被裁切，顶部电量/齿轮加大；
  - 竖屏：重新设计为两张时钟卡上下堆叠 + 横向媒体卡（封面左、信息/控件右）；
  - 设置自适应：竖屏全屏单列；手机横屏全屏 3 列（宽 ≥820dp）或 2 列；平板右侧 30% 抽屉；主题色板按宽度自动缩放；
  - Manifest 使用 `screenOrientation="sensor"`，跟随重力方向自动切换横竖屏。
- 背景极光：全屏 Canvas，位于卡片后方；暂停时降为低亮度呼吸。
- 设置侧栏：5 套 Material You 暗色主题、亮度遮罩、背景动效、媒体授权、HID 连接。
- 沉浸式横屏、常亮、隐藏系统栏。

## 已验证

- Android 15（API 35）模拟器 2400×1080 / 160dpi：横屏、竖屏（1080×2400）、手机横屏（960×432dp）三种布局。
- 竖屏主屏、竖屏单列设置、手机横屏 3 列设置、宽屏侧栏均已截图验证；色板不裁切，Done 固定。
- 无线充电：`dumpsys battery set wireless 1` + App 退到后台，4 秒内自动拉起 `MainActivity`（`BAL_ALLOW_SAW_PERMISSION`）；App 已在前台时不会重复启动。
- 真实歌曲信息、真实封面已在一台小米真机上验证（截图里的《Eutopia（竹笛版）》/元白菜）；需要通知使用权。
- HID 注册改为等待系统回调并尝试 3 种 SDP 配置；`registerApp()` 返回 true 也不再直接当成功，避免 UI 谎报“已注册”。
- Windows 助手 WebSocket：模拟器已连上本机助手（设置里的“Windows 助手”显示已连接），PC 无播放时卡片显示“未在播放”；真实 PC 歌名/控制待真机同 Wi‑Fi 复测。
- 助手鉴权实测：未发 `hello` 直接发命令会被拒绝（`auth required` 并断开）；托盘“已连接”只统计已认证客户端。
- 横屏/竖屏主屏已按新进度条和字号重新截图；设置 3 列图仍是旧版，未重排。

## 权限说明

| 权限 | 用途 | 备注 |
|---|---|---|
| `INTERNET` / `ACCESS_NETWORK_STATE` | 连接 Windows 助手 | 局域网明文 WebSocket；MVP 已开 `usesCleartextTraffic` |
| `BLUETOOTH_CONNECT` / `BLUETOOTH_ADVERTISE` | 注册 HID、让电脑发现 | Android 12+ 运行时申请；旧版用 `BLUETOOTH` / `BLUETOOTH_ADMIN` |
| 通知使用权（系统特殊权限） | 读取当前媒体会话的歌名/歌手/封面 | 设置 → 媒体 → 去授权；Play 敏感权限，Full 版用 |
| `POST_NOTIFICATIONS` | 无线充电监听的前景服务通知 | Android 13+ 运行时申请 |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` | 常驻监听无线充电 | `specialUse` 子类型：`dock_clock_wireless_charging` |
| `SYSTEM_ALERT_WINDOW` | 后台自动拉起界面 | 可选；不授权时用可点通知兜底 |
| `RECEIVE_BOOT_COMPLETED` | 重启后恢复监听 | 可在设置关闭自动进入 |

> `SYSTEM_ALERT_WINDOW` 在 Google Play 属于敏感权限，正式上架前需要评估；如果只做个人/ sideload 版本则不受此限。

## 无线充电自动进入：使用条件

1. 打开应用 → 右上角设置 → “充电” → 开启“无线充电自动进入”。
2. 首次开启时允许通知权限（前台服务需要常驻通知）。
3. 点“后台弹出界面” → 允许“显示在其他应用上层”。
4. 点“系统自启动” → 在 MIUI/HyperOS 里允许自启动，并把省电策略设为“无限制”。
   - Android 10+ 默认禁止后台启动 Activity；悬浮窗权限是系统认可的豁免方式。
   - MIUI / HyperOS / ColorOS 如果杀掉监听服务，需要上述自启动/无省电限制。
5. 把手机放到无线充电器上；应用会在 4 秒内尝试回到前台。
6. 如果没有授予悬浮窗权限，系统会拦截启动，但会发一条“无线充电已连接，点按进入”的高优先级通知兜底。

> 读不到无线充电状态时（部分改装充电器/车载支架），可以先用 `adb shell dumpsys battery` 确认 `Wireless powered: true`。有线充电不会触发。

## 手机歌曲信息：使用条件

1. 设置 → “媒体” → “通知使用权” → 点“去授权”。
2. 在系统“通知使用权”列表里允许 FlipClock。
3. 在手机上播放音乐（Spotify、YouTube Music、本地播放器等），回到 FlipClock。
4. 歌名、歌手、时长、进度、专辑封面会自动更新；没有播放时显示“未在播放”。

> 之前固定歌名是因为 MVP 用的是占位数据，没有申请通知使用权。读取媒体会话必须由系统授予通知使用权；这是 Play 上的敏感权限，正式版计划只在 Full flavor 开启。

## 蓝牙 HID：使用条件

1. 设置 → “电脑连接” → “启用 / 注册”；首次会申请附近设备权限。
   - 注册时先等 3–5 秒：`registerApp()` 的返回值不能直接代表成功，要以系统 `onAppStatusChanged` 回调为准；App 会自动尝试 generic / remote / combo 三种 SDP 配置。
   - 状态变成“HID 已注册”后再进行配对。
2. 点“让电脑发现”，允许手机可被发现 120 秒。
3. 在 Windows 蓝牙设置里添加设备 **FlipClock Remote**。
4. 配对成功后，播放/暂停/上一首/下一首会作为标准 HID 媒体键发送；媒体卡状态行会显示“蓝牙 HID”。

如果电脑找不到手机：

- 先确认手机蓝牙已开启，且 FlipClock 仍在前台（HID 应用退到后台会被系统自动注销）。
- 系统同一时间只允许一个 HID Device App；如果装过其他“手机当蓝牙键盘/鼠标”的 App，先停用它。
- Windows 端要打开蓝牙（设置 → 蓝牙和设备）；本机已启动 `bthserv`。
- MIUI/HyperOS 可能直接禁用第三方 HID Device profile；如果三种配置都收不到系统确认，只能用 Windows 助手 WebSocket 控制（不依赖 HID）。
- 抓日志：`adb logcat -s HidRemote BluetoothHidDevice`。

> HID 只负责控制键，不传歌名/封面；PC 歌名/封面需要 Windows 助手（见下）。

## Windows 助手

助手已落地：[`flipclock-helper/FlipClockHelper.exe`](../flipclock-helper/FlipClockHelper.exe)（托盘 + SMTC + WebSocket，24.4 MB，需要 .NET 8 Desktop Runtime）。手机端已接入 WebSocket 客户端。

使用：

1. 电脑运行 `FlipClockHelper.exe`，托盘菜单里复制“配对码”和 `ws://<IP>:47823/`。
2. 手机和电脑连到**同一个局域网/Wi‑Fi**。
3. 手机设置 → 向下滚到 **Windows 助手** → **连接 Windows 助手**，输入电脑 IP、端口 `47823`、配对码。
4. 连接成功后，助手托盘显示“已连接：1 台”，手机媒体卡状态变为“Windows 助手”，显示 PC 的歌名/歌手/进度，播放/切歌/拖动进度直接控制 PC。

> 蓝牙 HID 配对成功 ≠ 助手已连接：HID 只是媒体键通道，助手是另一条 WebSocket 数据通道。助手托盘里的“已连接 0 台”只统计 WebSocket 客户端。
>
> 如果连不上：确认同一 Wi‑Fi、Windows 防火墙允许 `FlipClockHelper.exe` 专用网络，且电脑 IP 不是写错（托盘菜单里的“本机”就是）。

## 尚未实现（下一阶段）

- PC 封面缩略图 / 真实 FFT；当前助手只传歌名、歌手、进度和播放状态。
- Play / Full flavor 拆分（通知使用权、HID、动态色/持久化）。
- 真实低亮度时段、防烧屏像素偏移、设置持久化（除无线充电开关外）。
- HID 配对向导的完整步骤页，以及 Windows 10/11 多设备记忆。

## 构建

本机工具链：

- JDK 17：`$env:USERPROFILE\android-toolchain\jdk\jdk-17.0.2`
- Android SDK：`$env:USERPROFILE\android-toolchain\sdk`
- Gradle 8.11.1：`$env:USERPROFILE\android-toolchain\gradle\gradle-8.11.1`

```powershell
.\build-debug.ps1
```

产物：`app\build\outputs\apk\debug\app-debug.apk`（脚本会另存一份 `FlipClock-debug.apk`）。

release（R8 + 资源压缩，使用 debug keystore 签名，仅供测试）：

```powershell
.\build-release.ps1
```

产物：`FlipClock-0.1.0-release.apk`。

> 项目路径包含中文，`gradle.properties` 里已打开 `android.overridePathCheck=true`。如果遇到 aapt/adb 的路径编码问题，把 APK 复制到纯 ASCII 路径再安装。

## 结构

```
app/src/main/java/com/dsh/flipclock/
  MainActivity.kt              沉浸式入口（sensor 横竖屏）
  AppVisibility.kt             Activity 前后台状态
  ui/DockScreen.kt             横屏主屏 + 媒体状态 + 设置调度
  ui/PortraitDock.kt           竖屏主屏（堆叠时钟卡 + 横向媒体卡）
  ui/AdaptiveSettingsPanel.kt  1/2/3 列自适应设置
  ui/components/ClockCard.kt   翻页卡与数字缩放
  ui/components/MediaCard.kt   横屏媒体卡
  ui/components/MediaCardPortrait.kt 竖屏媒体卡
  ui/components/BatteryPill.kt 电量胶囊
  ui/components/AuroraBackground.kt 全屏极光
  ui/theme/Theme.kt            5 套色板与 MD3 Theme
  media/NowPlaying.kt          媒体状态总线
  media/MediaNotificationListener.kt 通知监听读取歌曲/封面
  hid/HidRemoteController.kt   蓝牙 HID 媒体遥控器
  service/ChargingDockService.kt 无线充电监听
```

