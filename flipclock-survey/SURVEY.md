# 翻页时钟 × 蓝牙媒体控制 · Android 应用调研与制作方向

> 目标：复刻参考图的横屏桌面时钟，显示时间 / 电量 / 媒体信息，支持低亮度模式，并在蓝牙连接电脑后控制电脑媒体播放。
>
> 调研时间：2026-12-02  
> 参考图：2400 × 1080，横屏，纯黑底、双翻页卡片、右侧圆形封面与播放控件、左上电量胶囊。左下彩色圆球已按后续设计决定删除。  
> 后续补充：PC 助手共存、Lite/Full 版本策略与 Play 上架方案见 [SUPPLEMENT.md](<SUPPLEMENT.md>)；MD3 设计系统与模块化架构见 [DESIGN-ARCH.md](<DESIGN-ARCH.md>)。

---

## 0. 结论先行

**这个应用能做，而且电脑端可以做到“零安装”控制。**  
但必须先把一件事拆开：

> **“控制电脑播放”** 和 **“显示电脑正在播放的曲名 / 封面 / 进度”** 不是同一种能力。

- **控制**：Android 手机可以把自己注册成标准蓝牙 HID 设备（媒体键盘），向 Windows 发送播放 / 暂停 / 上一首 / 下一首。电脑不需要装任何软件。
- **元数据**：HID 媒体键只负责把按键发给电脑，电脑不会回传曲名、封面、播放状态。要完整复刻截图右侧的信息，必须在 Windows 端跑一个小助手，通过蓝牙 GATT 或局域网把信息回传给手机。

因此建议分两档做：

| 档位 | 能力 | 电脑端软件 | 开发成本 | 建议 |
|---|---|---|---|---|
| **A. 桌面时钟版（MVP）** | 翻页时钟 + 电量 + 低亮度 + 手机媒体信息 + 电脑媒体键控制 | 不需要 | 低 | **先做这个** |
| **B. 完整媒体版** | 在 A 之上，显示电脑曲名 / 歌手 / 封面 / 播放状态 | 需要一个小助手 | 中高 | 确认需要后再加 |

**最大的技术风险不在 UI，而在“目标手机是否允许第三方 App 注册 HID Device”。**  
这件事必须先用真机做 1 天验证，再投入完整开发。部分小米 / 红米 / POCO / 荣耀机型对 HID Device 有额外限制，甚至会出现配对失败。

**推荐技术栈：原生 Android，Kotlin + Jetpack Compose。**  
不建议用 Flutter / React Native / Capacitor 硬套：HID Device、MediaSession、窗口亮度、沉浸式横屏这些能力都更贴近原生，单屏应用用 Compose 反而更快、更可控。

---

## 1. 需求拆解

| 模块 | 具体需求 | 技术难度 | 主要风险 | MVP 是否必须 |
|---|---|---|---|---|
| 翻页时钟 | 横屏大字、整分钟翻页、24/12 小时制 | 中 | 字体与翻页动画的还原度 | 是 |
| 电量状态 | 左上角胶囊、百分比、充电闪电 | 低 | 无 | 是 |
| 低亮度模式 | 低于系统最低亮度、常亮、防烧屏 | 低 | OLED 烧屏、耗电 | 是 |
| 手机媒体 | 显示本机当前歌曲 / 封面，控制播放 | 中 | 通知使用权、部分 App 不暴露会话 | 是（可降级） |
| 电脑媒体控制 | 蓝牙连电脑，控制播放 / 暂停 / 切歌 | 中高 | 手机 ROM 是否支持 HID Device | 是 |
| 电脑媒体信息 | 显示电脑曲名 / 封面 / 状态 | 高 | 标准蓝牙做不到，需要 PC 助手 | 否 |
| 设置 / 引导 | 配对向导、权限引导、亮度设置 | 中 | 隐藏入口的发现性 | 是 |

---

## 2. 关键调研：怎么控制电脑媒体

### 2.1 三条路线对比

| 方案 | 原理 | 能拿电脑元数据 | 需要 PC 软件 | 兼容性 | 结论 |
|---|---|---|---|---|---|
| **Android HID Device** | 手机模拟标准蓝牙键盘 / 多媒体键，向电脑发送 Consumer Control 报告 | ❌ | ❌ | Windows / macOS / Linux 普遍支持；部分国产 ROM 有限制 | **MVP 首选** |
| **AVRCP Controller** | 蓝牙音频遥控协议，理论上可控制播放并回传元数据 | ✅ | ❌ | Android 第三方 App 无公开 API | **不可行，放弃** |
| **PC 小助手 + BLE / 局域网** | Windows 端读系统媒体会话（SMTC），把曲名 / 封面 / 状态发给手机 | ✅ | ✅ | 取决于网络 / 蓝牙 GATT 实现 | **完整版可选** |

### 2.2 为什么 AVRCP 走不通

Android 的 AVRCP Controller 角色（`BluetoothAvrcpController`）是系统蓝牙栈内部实现，属于 `@hide` API，并且需要 `BLUETOOTH_PRIVILEGED` 签名权限。普通第三方 App 即使反射调用，也会被 hidden API 限制或权限校验拦住；只有系统 App、Root、定制 ROM 才能稳定使用。

网上能搜到“把 `BluetoothAvrcpController` 加进 SDK 编译”的帖子，但那是给自定义 ROM / 系统集成用的，不是普通 APK 的可行路径。**不要在这个方向投入时间。**

另外，即使 Android 侧能拿到 AVRCP Controller，Windows 在“电脑作为播放源、手机作为控制器”这个方向上的角色支持也并不稳定。HID 是更确定的路。

### 2.3 HID Device 能做到什么

Android 从 **API 28（Android 9）** 开始提供公开的 `BluetoothHidDevice` API。手机注册成一个 HID 设备后，Windows 会把它识别为“蓝牙键盘 / 消费者控制设备”，标准媒体键可以直接作用于当前活跃的媒体应用（Spotify、浏览器、Windows 媒体播放器、PotPlayer 等）。

**能做到：**

- 播放 / 暂停（`0xCD`）
- 下一首（`0xB5`）
- 上一首（`0xB6`）
- 可选：音量加 / 减 / 静音（`0xE9` / `0xEA` / `0xE2`）
- 电脑端零安装，配对一次后可主动重连（Windows 通常也会自动回连）
- 跨平台：Windows、macOS、Linux 基本都认标准 Consumer Control

**做不到：**

- 读取电脑的曲名、歌手、封面、播放进度、播放状态
- 精确控制某一个指定播放器（媒体键会发给系统当前活跃的媒体会话）
- 在 App 退到后台后继续稳定工作（系统会在应用不在前台时自动注销 HID 注册；前台 Service 可能延长，但需要实测）
- 与手机自身的“蓝牙 HID Host”同时使用：注册 HID Device 期间，手机的 HID Host 会被禁用，也就是暂时不能用蓝牙键盘 / 鼠标连手机

### 2.4 推荐组合

**MVP：HID 控制 + 手机本机媒体信息。**

右侧面板按“当前控制源”显示：

| 状态 | 标题区域 | 封面 | 三个按钮 |
|---|---|---|---|
| 未连接电脑 / 选择“手机” | 手机当前歌曲名、歌手 | 手机专辑封面 | 控制手机媒体 |
| 已连接电脑 / 选择“电脑” | “电脑媒体” + “蓝牙已连接” | 显示器图标或暗色渐变 | 发送 HID 媒体键 |

切换方式建议做得轻一点：**点一下圆形封面切换“手机 / 电脑”**，连接状态用封面下方一行小字提示，不破坏原图布局。也可以在设置里固定控制源。

**完整版：HID 控制 + Windows 小助手回传元数据。**  
小助手读取 Windows 的 `GlobalSystemMediaTransportControlsSessionManager`（SMTC），把曲名、歌手、封面、播放状态通过 BLE GATT 或局域网 WebSocket 发给手机。控制仍然走 HID，元数据走小助手；这样即使小助手没开，控制也不受影响。

---

## 3. 界面还原规格

> 注：最终主屏按已确认的 **Material You 大色块**方案，见 [DESIGN-ARCH.md](<DESIGN-ARCH.md>)；下面的尺寸/比例仍作为布局基线，颜色改为动态 tonal 容器。

### 3.1 画布与栅格

参考图是 2400 × 1080。不要写死 px，按百分比 + `BoxWithConstraints` 做响应式；下面是从参考图量出的比例。

| 元素 | 位置 / 尺寸（相对画布） | 说明 |
|---|---|---|
| 时钟卡片区 | 左 3.33%，上 7.04%，高 85.9% | 2026-12-03 从参考图的 10.6% / 76.9% 上调，填满上下空白；左右边距仍严格对称 |
| 单张卡片 | 宽 31.67%，高 85.9% | Material You 28dp 圆角 |
| 卡片间距 | 2.5% 画布宽 | 约 60px |
| 右侧媒体卡 | 左 71.67%，宽 25% | 与右侧留 3.33% |
| 封面圆 | 直径约 12% 画布宽 | 位于媒体卡内 |
| 标题 | 封面下方 | 16sp 左右，单行省略 |
| 歌手 | 标题下方 | 12–13sp，次级灰 |
| 控制按钮 | 媒体卡底部 | 播放键 44dp，两侧 24dp |
| 电量胶囊 | 左 3.33%，上 5.4%，高 5.6% | 与卡片左缘对齐 |


**卡片内部：**

- 数字字号约为卡片高度的 **77%**，字重 Black，字距略收紧。
- 数字整体在卡片内水平居中、垂直略偏下；用 `Canvas` + `TextMeasurer` 精确控制基线，避免 Compose `Text` 默认行高导致偏上。
- 卡片正中间有一条 1–2px 的分割线（翻页缝），颜色比卡片背景略亮。
- 上半数字和下半数字可以有极轻微的明度差，模拟翻页纸的受光。

### 3.2 颜色与字体

| Token | 建议值 | 用途 |
|---|---|---|
| `bg` | `#000000` | 全屏背景 |
| `cardTop` | `#1C1C1C` | 卡片顶部 |
| `cardBottom` | `#161616` | 卡片底部（轻微渐变） |
| `cardBorder` | `#242424` | 卡片 1dp 描边 |
| `digit` | `#9C9C9C` | 数字主色，避免纯白 |
| `digitShadow` | `#8A8A8A` | 下半数字略暗 |
| `seam` | `#2E2E2E` | 翻页缝 |
| `textPrimary` | `#B4B4B4` | 歌名 |
| `textSecondary` | `#6F6F73` | 歌手 / 状态 |
| `batteryPill` | `#1C1C1E` | 电量胶囊底 |
| `playButton` | `#8E8E93` | 播放圆底 |
| `albumRing` | `#3A3A3C` | 封面外圈 |
| `accent` | 封面主色 / 动态色 | 状态点、封面外圈 |

**字体：**

- 数字优先 **D-DIN / DIN 2014 / DIN Alternate** 这类 DIN 风格；免费 fallback 可用 **Barlow ExtraBold** 或 **Archivo Black**。参考图的 `3` 是平顶、`2` 是平底，DIN 系最接近。
- 中文 / 日文歌名用系统字体即可（MiSans / HarmonyOS Sans / Noto Sans SC），不要为了几行标题打包几 MB 的 CJK 字体。
- 数字不要用纯白，`#9C9C9C` 更接近参考图，也更适合夜间和防烧屏。

### 3.3 组件树

```text
MainActivity (landscape, immersive)
└─ ClockScreen
   ├─ FlipClockRow
   │  ├─ FlipCard(hour)
   │  └─ FlipCard(minute)
   ├─ NowPlayingPanel
   │  ├─ AlbumArt (circle + ring)
   │  ├─ TrackInfo (title / artist / source)
   │  └─ TransportControls (prev / play-pause / next)
   ├─ BatteryPill
   └─ DimOverlay (topmost, no pointer input)
```

状态集中在一个 `ClockUiState`：

```kotlin
data class ClockUiState(
    val time: LocalTime,
    val batteryPercent: Int,
    val isCharging: Boolean,
    val nowPlaying: NowPlaying?,
    val source: MediaSource,       // PHONE / PC
    val pcConnected: Boolean,
    val dimLevel: Float,
)
```

### 3.4 交互设计

- **点状态点 / 长按封面**：打开右侧抽屉；抽屉里有亮度滑杆和「常亮 / 自动变暗 / 防烧屏」开关。
- **点圆形封面**：切换“手机 / 电脑”控制源；电脑未连接时打开配对向导。
- **点电量胶囊**：可选，弹出电量 / 充电详情。
- **长按时钟**：进入设置（24/12 小时制、常亮、防烧屏、重新配对、通知使用权）。
- **返回手势**：退出应用；使用 immersive sticky，不要拦截系统返回。
- **无操作 60 秒**：自动降到设定亮度；触摸后恢复。

---

## 4. 技术方案

### 4.1 技术栈

| 项 | 选择 | 理由 |
|---|---|---|
| 语言 | Kotlin 2.x | 原生、协程、Compose |
| UI | Jetpack Compose + Material3（定制主题） | MD3 负责交互/组件/无障碍；主屏时钟与播放区自定义绘制 |
| 架构 | 单 Activity + MVVM + StateFlow | 规模小，避免过度分层 |
| 持久化 | DataStore Preferences | 亮度、控制源、配对地址 |
| 图片 | Coil | 专辑封面（Bitmap / URI） |
| 时间 | `java.time` | 整分钟对齐、时区安全 |
| 最低版本 | minSdk 28（Android 9） | HID Device API 起点 |
| 编译 / 目标 | compileSdk 36，targetSdk 36 | Play 从 2026-08-31 起要求新应用/更新 target API 36；当前工具链已有 SDK 35，需补装 36 |
| 构建 | Gradle 8.11 + AGP 8.x + JDK 21 | 工作区已有 JDK 21 / SDK 35 |

### 4.2 模块关系

```mermaid
flowchart LR
    UI[Compose UI] --> VM[ClockViewModel]
    VM --> TIME[TimeTicker]
    VM --> BAT[BatteryRepository]
    VM --> MEDIA[MediaSessionRepository]
    VM --> REMOTE[HidRemoteRepository]
    VM --> SET[SettingsRepository]
    MEDIA --> NLS[NotificationListenerService]
    REMOTE --> HID[BluetoothHidDevice]
    HID --> PC[Windows PC]
    SET --> DS[(DataStore)]
```

### 4.3 HID Device 实现要点

**能力检查：**

```kotlin
val hasHidDevice = packageManager.hasSystemFeature(
    PackageManager.FEATURE_BLUETOOTH_HID_DEVICE
)
```

**获取代理：**

```kotlin
adapter.getProfileProxy(context, listener, BluetoothProfile.HID_DEVICE)
```

**SDP + 报告描述符：**

```kotlin
val sdp = BluetoothHidDeviceAppSdpSettings(
    "FlipClock Remote",
    "Media control",
    "FlipClock",
    BluetoothHidDevice.SUBCLASS1_NONE,
    CONSUMER_REPORT_DESCRIPTOR
)
```

Consumer Control 报告描述符（3 个按键 + 5 位 padding，Report ID = 1）：

```kotlin
val CONSUMER_REPORT_DESCRIPTOR = byteArrayOf(
    0x05, 0x0C,        // Usage Page (Consumer)
    0x09, 0x01,        // Usage (Consumer Control)
    0xA1, 0x01,        // Collection (Application)
    0x85, 0x01,        //   Report ID (1)
    0x15, 0x00,        //   Logical Minimum (0)
    0x25, 0x01,        //   Logical Maximum (1)
    0x75, 0x01,        //   Report Size (1)
    0x95, 0x03,        //   Report Count (3)
    0x09, 0xB5,        //   Usage (Scan Next Track)
    0x09, 0xB6,        //   Usage (Scan Previous Track)
    0x09, 0xCD,        //   Usage (Play/Pause)
    0x81, 0x02,        //   Input (Data, Var, Abs)
    0x95, 0x05,        //   Report Count (5)
    0x81, 0x01,        //   Input (Const) padding
    0xC0               // End Collection
)
```

数据字节的位约定：

| bit | 功能 |
|---|---|
| 0 | 下一首 |
| 1 | 上一首 |
| 2 | 播放 / 暂停 |
| 3–7 | 保留 |

发送时先发按下报告，隔 30–50ms 再发全 0 释放报告：

```kotlin
suspend fun tap(bit: Int) {
    hid.sendReport(device, REPORT_ID, byteArrayOf(bit.toByte()))
    delay(40)
    hid.sendReport(device, REPORT_ID, byteArrayOf(0))
}
```

**配对流程：**

1. 申请 `BLUETOOTH_CONNECT`（Android 12+）并打开蓝牙。
2. 检查 `FEATURE_BLUETOOTH_HID_DEVICE`。
3. `registerApp(...)`，等待 `onAppStatusChanged(registered = true)`。
4. 让手机进入可被发现状态（`ACTION_REQUEST_DISCOVERABLE`，建议 120 秒）。
5. Windows：设置 → 蓝牙和设备 → 添加设备 → 蓝牙 → 选择手机名称。  
   配对时 Windows 会把它识别为“输入设备 / 键盘”，不是音频设备；不要走“连接音频”的入口。  
   Windows 列表里显示的是手机蓝牙名称，不是 App 名称；配对向导要直接告诉用户“选你自己的手机”。
6. 手机确认配对；App 收到 `onConnectionStateChanged(STATE_CONNECTED)`。
7. 保存电脑的 `BluetoothDevice.address`，下次 `registerApp` 后调用 `hid.connect(device)` 主动重连。
8. 退出“电脑控制”模式时 `unregisterApp()`，避免占用 HID Host。

**生命周期注意：**

- `BluetoothHidDevice` 的注册是“应用在前台才有效”的；App 退到后台会被系统自动注销。
- 同一时间只允许一个 App 注册 HID Device；如果系统里已有别的 HID 工具占用，`registerApp` 会失败，需要提示用户先退出那个 App。
- 注册期间手机的 HID Host 被禁用。
- 因此**只在“电脑控制”模式注册**，不要一启动就常驻注册。
- 如果以后要做“锁屏 / 息屏也控制”，需要前台 Service（`connectedDevice` 类型）并实测系统是否允许；MVP 不做。

### 4.4 媒体信息

**本机媒体：**

- 注册一个空的 `NotificationListenerService`，manifest 中声明 `BIND_NOTIFICATION_LISTENER_SERVICE`。
- 用 `MediaSessionManager.getActiveSessions(component)` 拿到 `MediaController` 列表。
- 监听 `MediaController.Callback`，读取 `MediaMetadata` 和 `PlaybackState`。
- 封面优先取 `METADATA_KEY_ALBUM_ART` / `METADATA_KEY_ART` 的 Bitmap；没有就取 URI 用 Coil 加载；再没有就显示基于歌曲名的渐变色占位。
- 多会话时优先选 `STATE_PLAYING` 的；没有播放中的就保留上一个；设置里可手动选。

**没有通知使用权时：**

- 元数据不可用，但可以用 `AudioManager.dispatchMediaKeyEvent()` 发送媒体键，控制当前活跃播放器。
- UI 显示“手机媒体”通用面板，不显示假歌名。
- 这样权限不是硬门槛，用户体验是渐进增强。

**电脑模式：**

- 不显示假封面 / 假歌名；显示显示器图标或暗色渐变 + “电脑媒体 / 蓝牙已连接”。
- 按钮走 HID；如果电脑未连接，按钮置灰并提示配对。
- 如果以后加 PC 助手，再把真实元数据填进同一块面板。

### 4.5 低亮度模式

参考图是夜间桌面时钟，低亮度是核心体验，不是附加功能。

- **窗口亮度**：`window.attributes.screenBrightness = 0.01f`，退出时恢复 `BRIGHTNESS_OVERRIDE_NONE`。
- **黑色遮罩**：在最上层放一个无指针事件的 `Box`，黑色 alpha 0–0.9；触摸会穿透，不影响按钮。
- **不需要悬浮窗权限**：App 是全屏前台，应用内遮罩就够；不要用 `SYSTEM_ALERT_WINDOW`，Android 15+ 对侧载应用的悬浮窗权限限制很麻烦。
- **常亮**：`FLAG_KEEP_SCREEN_ON`；只在充电 / 桌面模式下开启，避免日常使用耗电。
- **防烧屏**：整块内容每分钟偏移 ±2dp；60 秒无操作自动降亮；避免纯白；黑色背景。
- **自动亮度**：可选接 `TYPE_LIGHT` 传感器，在 1%–30% 之间平滑调整；手动档位优先。

### 4.6 电量

不需要权限，读 sticky broadcast 即可：

```kotlin
val intent = context.registerReceiver(
    null,
    IntentFilter(Intent.ACTION_BATTERY_CHANGED)
)
val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
val percent = level * 100 / scale
val charging = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    in listOf(BatteryManager.BATTERY_STATUS_CHARGING, BatteryManager.BATTERY_STATUS_FULL)
```

前台时再注册一个 `ACTION_BATTERY_CHANGED` 接收器，保证百分比和充电状态实时更新。

### 4.7 翻页动画

推荐真正的 3D 分半翻转，而不是简单淡入淡出：

- 每张卡片拆成“上半张”和“下半张”，数字用 `Canvas` + `TextMeasurer` 绘制，按卡片中线裁剪。
- 翻页时：
  - 旧数字的上半张绕底边向下旋转 0° → -90°；
  - 新数字的下半张绕顶边向上旋转 90° → 0°；
  - 到 90° 时交换内容，避免背面反字。
- `graphicsLayer { rotationX = ...; cameraDistance = 12 * density }`，时长约 450ms，`FastOutSlowInEasing`。
- 翻页缝上叠一条 1px 线，并给翻转的半张加一点阴影 / 渐变，机械感会更接近参考图。
- 分钟对齐：不要用 `delay(60_000)` 死循环，按当前秒数算到下一分钟的毫秒差；`onResume` 立即刷新一次，避免后台回来时间漂移。

开源参考：[OpenFlip](https://github.com/devonstee/openflip)（Canvas + 3D transform 的翻页时钟），可以参考它的分半与光影处理；不必照搬整个架构。

### 4.8 权限清单

| 权限 / 授权 | 何时需要 | 说明 |
|---|---|---|
| `BLUETOOTH_CONNECT` | Android 12+ | HID 注册、连接、发送报告 |
| `BLUETOOTH_ADVERTISE` | 可能需要 | 让手机可被发现；以目标系统实测为准，若 `ACTION_REQUEST_DISCOVERABLE` 不要求可去掉 |
| `BLUETOOTH` / `BLUETOOTH_ADMIN` | Android 11 及以下 | `maxSdkVersion="30"` |
| `POST_NOTIFICATIONS` | 如果做前台 Service / 连接通知 | MVP 可不申请 |
| `INTERNET` | 加载网络专辑封面 | 可选；本地 Bitmap 不需要 |
| 通知使用权 | 读取本机媒体元数据 | 特殊权限，设置页跳转授权；拒绝也能用 |
| `SYSTEM_ALERT_WINDOW` | 不需要 | 应用内遮罩即可，避免 Android 15+ 限制 |
| `FOREGROUND_SERVICE_CONNECTED_DEVICE` | 可选 | 只有做后台 HID 才需要，MVP 不做 |

---

## 5. 风险清单与对策

| # | 风险 | 概率 | 影响 | 对策 |
|---|---|---|---|---|
| 1 | 目标手机 ROM 限制 HID Device，注册失败 | 中 | 高 | 先做真机 spike；检查 `FEATURE_BLUETOOTH_HID_DEVICE`；失败则转 PC 助手 / 局域网方案 |
| 2 | 小米 / 红米 / POCO / 荣耀 HID 配对失败 | 中高 | 高 | 换配对方向、清配对记录、升级系统；仍失败则明确告知不支持，提供替代方案 |
| 3 | 电脑端拿不到曲名 / 封面 | 确定 | 高 | MVP 接受通用面板；完整版加 Windows 小助手 |
| 4 | App 退后台 HID 自动注销 | 确定 | 中 | 只在桌面常亮模式使用；需要后台则做前台 Service 并实测 |
| 5 | 注册 HID 期间手机不能用蓝牙键鼠 | 确定 | 低 | 只在“电脑控制”模式注册，退出即注销 |
| 6 | 通知使用权被拒绝 / 部分 App 不暴露会话 | 中 | 低 | 降级为通用媒体键；设置里引导授权 |
| 7 | OLED 烧屏 / 发热 / 耗电 | 中 | 中 | 低亮度、像素偏移、自动降亮、建议插电使用 |
| 8 | Windows 媒体键被多个播放器争抢 | 低 | 低 | 标准系统行为；文档说明“发给当前活跃播放器” |
| 9 | Android 15/16 边到边、沉浸式适配 | 低 | 低 | `enableEdgeToEdge` + `WindowInsetsControllerCompat`，真机验证手势条 |
| 10 | 上架 Google Play 的通知使用权审核 | 中（仅上架） | 中 | 个人侧载无影响；上架需把媒体控制作为核心功能说明，或改用可选授权 |

---

## 6. 制作路线

### Phase 0：HID 可行性验证（0.5–1 天）

**先不写 UI。** 做一个只有一个按钮的测试 App：

- 检查 HID Device 能力；
- 注册 Consumer Control；
- 让手机可被发现；
- 和你的 Windows 电脑配对；
- 点按钮发送播放 / 暂停、上一首、下一首；
- 用 Spotify / Chrome / Windows 媒体播放器验证。

**验收标准：** 电脑能在 200ms 内响应；App 重启后能重连；屏幕熄灭再亮起后仍能控制。  
**如果这一步失败，整个方案要改，所以不要先做界面。**

### Phase 1：界面骨架 + 时钟 + 电量 + 低亮度（2–3 天）

- 横屏、沉浸式、常亮；
- 双卡片布局、数字字体、分割线；
- 整分钟刷新 + 基础翻页动画；
- 电量胶囊；
- 亮度档位 + 黑色遮罩 + 防烧屏偏移。

**验收标准：** 2400×1080 和 1080×2400 横屏都不裁切；连续运行 24 小时不崩、不明显偏移。

### Phase 2：本机媒体（1–2 天）

- 通知使用权引导；
- `MediaSessionManager` + `MediaController`；
- 封面、歌名、歌手、播放状态；
- 三个按钮控制本机媒体；
- 无权限时降级为通用媒体键。

### Phase 3：HID 电脑控制（2 天）

- 配对向导（图文步骤 + 可被发现倒计时）；
- 记住电脑、主动重连；
- 手机 / 电脑控制源切换；
- 连接状态、失败提示、重试；
- 退出模式自动注销。

### Phase 4：打磨与设置（2–3 天）

- 3D 翻页动画细化；
- 设置页（24/12h、亮度、常亮、防烧屏、重新配对、通知使用权）；
- 启动引导；
- 真机测试矩阵：Windows 10/11、Spotify / Chrome / 本地播放器、蓝牙开关、重启、配对失败；
- 打包签名 APK。

**核心 MVP 约 8–12 个工作日**（不含 PC 小助手与 Play 上架准备；完整版见 [SUPPLEMENT.md](<SUPPLEMENT.md>)）。

### Phase 5（可选）：Windows 小助手（4–7 天）

- Windows 端读 SMTC：曲名、歌手、封面、播放状态；
- 传输：优先 BLE GATT；如果 Windows 蓝牙外设角色不稳定，退回局域网 WebSocket；
- 手机端把元数据填进右侧面板；
- HID 仍然是控制通道，助手挂了也不影响控制。

---

## 7. 需要你确认的 6 件事

1. **手机型号和 Android 版本？**  
   这是 HID 方案能否成立的关键。小米 / 红米 / POCO / 荣耀需要特别注意。
2. **电脑是 Windows 10 还是 11？蓝牙适配器是什么？**  
   标准 Consumer Control 一般都支持，但配对行为会有差异。
3. **能不能接受在电脑上装一个很小的助手？**  
   接受 → 可以完整显示电脑曲名 / 封面；不接受 → 电脑模式只能做通用控制面板。
4. **电脑端的“曲名 / 封面”是必须，还是“能控制”就够？**  
   这决定做 A 档还是 B 档。
5. **使用场景是“插电放在桌上常亮”，还是“平时放口袋、偶尔拿出来”？**  
   前者可以常亮 + 低亮度 + 防烧屏；后者要弱化常亮和耗电。
6. **只自己侧载，还是要上架？**  
   通知使用权、悬浮窗、蓝牙权限在上架审核时的要求不同；个人侧载可以更自由。

---

## 8. 调研来源

- Android `BluetoothHidDevice` 官方 API（API 28+，注册 / 发送报告 / 连接）：  
  <https://developer.android.com/reference/android/bluetooth/BluetoothHidDevice>
- AOSP `BluetoothHidDevice` 源码说明（同一时间只允许一个 App 注册、注册期间 HID Host 被禁用、App 不在前台会自动注销）：  
  <https://github.com/GrapheneOS/platform_frameworks_base/blob/5f19508083c66ee98e37c7ac5ca47a7e27b13d41/core/java/android/bluetooth/BluetoothHidDevice.java>
- Microsoft `BluetoothHidDevice` API 绑定（确认 `ApiSince=28`、`connect` / `disconnect` / `sendReport`）：  
  <https://learn.microsoft.com/en-us/dotnet/api/android.bluetooth.bluetoothhiddevice?view=net-android-35.0>
- Windows 支持的 HID 顶层集合（Consumer Control，Usage Page `0x0C` / Usage `0x01`）：  
  <https://learn.microsoft.com/en-us/windows-hardware/drivers/hid/top-level-collections-opened-by-windows-for-system-use>
- Android `MediaSessionManager`（通知使用权 / 活跃会话）：  
  <https://developer.android.com/reference/android/media/session/MediaSessionManager>
- Android `AudioManager.dispatchMediaKeyEvent`（无通知使用权时的降级控制）：  
  <https://developer.android.com/reference/android/media/AudioManager#dispatchMediaKeyEvent(android.view.KeyEvent)>
- Android `WindowManager.LayoutParams.screenBrightness`（0–1 窗口亮度）：  
  <https://developer.android.com/reference/android/view/WindowManager.LayoutParams#screenBrightness>
- AVRCP Controller 在第三方 App 中不可用的社区验证：  
  <https://stackoverflow.com/questions/43763552/bluetootha2dpsink-bluetoothavrcpcontroller-classes-are-not-accessible-how-to/43771317>
- 小米 / HyperOS HID 配对问题的开发者说明（Cordless 应用商店页，作为案例而非绝对结论）：  
  <https://play.google.com/store/apps/details?id=com.cordless.app>
- Compose 翻页时钟参考实现（OpenFlip）：  
  <https://github.com/devonstee/openflip>

---

## 9. 附：建议的第一个可运行版本

如果方向确认，建议第一个 APK 只做四件事：

1. 横屏黑底、双卡片、当前时间（先不做 3D 翻页，用淡入）；
2. 左上电量胶囊；
3. 右侧抽屉里的亮度滑杆 + 自动变暗开关；
4. 一个“测试电脑媒体键”的隐藏按钮（长按电量胶囊进入）。

这个版本可以在 1–2 天内装到你的手机上，先验证：

- 你的手机能不能注册 HID；
- 你的 Windows 能不能配对；
- 媒体键能不能控制 Spotify / 浏览器；
- 低亮度在夜间是否足够暗。

**这四件事验证完，再决定要不要投入完整 UI 和 PC 小助手。**
