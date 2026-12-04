# 补充调研：PC 助手共存、Lite/Full 版本与 Play 上架

> 对应问题：最低 Android 版本、Windows 10/11 兼容、PC 助手如何不破坏界面、常亮桌面场景、Google Play 上架。
>
> 结论先行：**主界面按 Material You 大色块重做，布局比例保留参考图；PC 助手的能力放进“右侧抽屉”，默认收起；Play 版先不申请通知使用权，Full 版再加本机媒体元数据。** 这样既能把功能做深，又不会让主屏变成控制台。  
> MD3 设计系统与模块化工程结构见 [DESIGN-ARCH.md](<DESIGN-ARCH.md>)。

---

## 1. 五个问题的直接回答

| 问题 | 结论 |
|---|---|
| 最低 Android 版本 | **Android 9（API 28）**。`BluetoothHidDevice` 从 API 28 开始；低于 9 可以做时钟/电量/低亮度，但没法用标准 HID 控制电脑。 |
| Windows 10 / 11 | **一并支持**。HID Consumer Control 两者都认；PC 助手用 SMTC，要求 **Windows 10 1809+ / Windows 11**。 |
| PC 助手 | **可以加，但主界面不动**。额外功能收进右侧抽屉；提供 Play 版（无通知使用权）和 Full 版（有本机媒体元数据）。 |
| 常亮 | 做 **Dock 模式**：插电常亮、默认低亮度、防烧屏、充电自动进入；可选定时息屏。 |
| 上架 | **可以上架**，但 2026-08-31 起 Play 要求 **target API 36**；通知使用权是唯一高风险权限，Play 版先不声明。 |

---

## 2. 最低 Android 版本为什么是 9

`BluetoothHidDevice` 是 Android 9（API 28）才加入的公开 API。它负责把手机注册成蓝牙 HID 设备，也就是“电脑端零安装控制”的核心。

| minSdk | 时钟 / 电量 / 低亮度 | 本机媒体键 | HID 控制电脑 | 结论 |
|---|---|---|---|---|
| 26（Android 8） | ✅ | ✅ | ❌ | 核心卖点缺失，不建议 |
| 28（Android 9） | ✅ | ✅ | ✅ | **推荐** |
| 29+ | ✅ | ✅ | ✅ | 可以，但没必要放弃 Android 9 用户 |

如果一定要支持 Android 8，只有两条路：

1. 电脑端装助手，用 Wi-Fi 控制（不是蓝牙 HID）；
2. 放弃电脑控制，只做时钟 + 本机媒体。

这两条都会让产品定义变复杂，**不建议为 Android 8 单独做兼容**。minSdk 28 在 2026 年覆盖绝大多数在用设备。

### 2.1 通用 APK 与运行时自检

**不需要为任何手机型号单独编译。** 一个通用 APK 覆盖 Android 9+，兼容性由运行时自检决定：

1. `Build.VERSION.SDK_INT >= 28`；
2. `PackageManager.FEATURE_BLUETOOTH_HID_DEVICE` 是否存在；
3. `BLUETOOTH_CONNECT` 是否授予；
4. `getProfileProxy(..., BluetoothProfile.HID_DEVICE)` 是否回调成功；
5. `registerApp(...)` 是否收到 `onAppStatusChanged(registered = true)`；
6. 配对/连接是否收到 `onConnectionStateChanged(STATE_CONNECTED)`。

任何一步失败，App 不崩溃，而是显示具体原因和降级路径：

| 情况 | 行为 |
|---|---|
| HID 不支持 / 注册失败 | 提示“此手机不支持蓝牙 HID 控制”；如果 PC 助手在线，改用局域网控制 |
| HID 支持但配对失败 | 显示配对排障步骤；可重试 / 换配对方向；仍失败则走助手 |
| HID 正常 | 蓝牙控制优先；助手只负责元数据 |
| 两者都没有 | 只保留时钟、电量、低亮度、本机媒体键 |

型号只在**测试阶段**用来判断风险（比如小米/荣耀的 HID 限制），不进入代码，也不影响通用性。

---

## 3. Windows 10 / 11 一并支持

### 3.1 HID 控制

Windows 10 和 Windows 11 都自带 HID Consumer Control 客户端，标准媒体键（播放/暂停、上一首、下一首）可以直接用。我们不需要为两个系统写两套代码。

需要测试的差异：

- Windows 10 22H2 与 Windows 11 23H2/24H2 的配对 UI 不同；
- 不同蓝牙适配器/驱动对 HID Device 的兼容性不同；
- 多播放器时，媒体键由系统路由到“当前活跃会话”，这是 Windows 行为，不是 App 能指定的。

### 3.2 PC 助手

Windows 助手读取系统媒体会话使用 `GlobalSystemMediaTransportControlsSessionManager`（SMTC），**Windows 10 1809（10.0.17763）起提供**，Windows 11 全系支持。

因此助手的系统要求写成：

> Windows 10 1809 或更高版本 / Windows 11

Windows 10 1809 是 2018 年的版本，实际用户基本都在 22H2，覆盖足够。

---

## 4. PC 助手能加什么，不要加什么

把功能分层，避免“助手一接，界面变成仪表盘”。

| 层级 | 功能 | 无助手（HID） | 有助手 | 放在哪里 |
|---|---|---|---|---|
| L0 | 播放 / 暂停 / 上一首 / 下一首 | ✅ | ✅ | 主界面三个按钮 |
| L1 | 电脑曲名 / 歌手 / 专辑 / 封面 | ❌ | ✅ | 主界面右侧面板 |
| L2 | 精确播放状态 / 进度 | ❌ | ✅ | 只放右侧抽屉，主界面不加进度线 |
| L3 | 拖动进度 / 音量 / 静音 | ❌ | ✅ | 右侧抽屉 |
| L4 | 选择具体播放器（Spotify / 浏览器 / 本地播放器） | ❌ | ✅ | 右侧抽屉的会话列表 |
| L5 | 电脑关机 / 锁屏 / 打开网页 | ❌ | ✅ | **不建议做**，安全风险 + 偏离产品 |

**建议先做 L1–L4。** L5 看起来酷，但会把“桌面时钟”变成“远程控制台”，也会增加安全和审核成本。

---

## 5. 界面共存：三层信息架构

### 5.1 第一层：主屏保持参考图的信息密度（Material You 皮肤）

主屏保留：

- 翻页时钟；
- 电量胶囊；
- 右侧 Material 媒体卡（封面 / 歌名 / 歌手 / 细进度线 / 三个按钮）。

**唯一新增的“控制类”视觉元素：封面圆环上的一个 6–8px 状态点。** 主屏颜色改为 Material You 动态色大色块，但信息密度和布局比例仍按参考图。

| 状态点 | 含义 |
|---|---|
| 灰色 | 当前控制手机媒体 |
| 蓝色 | 当前控制电脑媒体 |
| 蓝色呼吸 | 电脑已连接，助手在线 |
| 无点 | 没有可用媒体源 |

不新增常驻文字、不新增顶部分段控件、不新增第二个播放条。主屏仍然是“时钟为主角”。

### 5.2 第二层：右侧抽屉（默认收起）

**触发方式（任选其一，建议都支持）：**

- 点一下封面圆环：切换“手机 / 电脑”；
- 长按封面圆环：打开右侧抽屉；
- 从右侧面板向左滑：打开抽屉；
- 点状态点：打开抽屉。

**尺寸与位置：**

- 宽约 29% 画布宽（2400 图中约 700px），从时钟右缘开始，**完全覆盖右侧面板，不遮挡时钟卡片**。
- 背景：`#0E0E0E` + 轻微毛玻璃/渐变，左侧圆角 24dp，1px 边框 `#2A2A2A`。
- 动画：从右滑入 250ms，关闭时反向；点击抽屉外关闭；10 秒无操作自动收起。

**抽屉内容（从上到下）：**

1. 标题：`电脑媒体` / `手机媒体` + 连接状态点；
2. 小封面 64dp + 歌名 + 歌手；
3. 进度条 + 当前时间 / 总时长（可拖动）；
4. 音量滑杆 + 静音按钮；
5. 播放器会话列表（当前高亮，点选切换）；
6. 底部：`重新连接` / `助手设置` / `断开`。

**为什么是右侧抽屉，而不是底部弹层：**

- 横屏下，底部弹层会压住时钟数字，破坏主视觉；
- 右侧抽屉只占用原本就属于“媒体控制”的区域，时钟完整保留；
- 抽屉关闭后，主屏回到“Material You 时钟 + 媒体卡”的稳定状态，不残留控制条。

### 5.3 第三层：设置

长按时钟或电量胶囊进入，放所有技术项：

- 24/12 小时制；
- 亮度档位 / 自动亮度 / 定时息屏；
- 常亮 / 防烧屏 / 像素偏移；
- 蓝牙配对向导、重新连接、忘记电脑；
- 通知使用权（仅 Full 版）；
- PC 助手连接（二维码 / IP / 状态）；
- 关于 / 隐私政策 / 开源许可。

设置页可以做得更“工具化”，不需要和主屏完全一致。

### 5.4 无助手 / 有助手的视觉差异

| 场景 | 右侧面板 |
|---|---|
| 电脑已连接 HID，助手未连 | 深灰渐变圆 + 小电脑图标；标题“电脑媒体”；副标题“仅蓝牙控制”；三个按钮可用 |
| 电脑已连接 HID，助手在线 | 真实封面 + 真实歌名/歌手；状态点蓝色呼吸；按钮可用；抽屉里有进度/音量/会话 |
| 手机媒体，无通知使用权 | 深灰渐变圆 + 音符图标；标题“手机媒体”；副标题“媒体键控制”；按钮可用 |
| 手机媒体，有通知使用权 | 真实封面 + 歌名/歌手；按钮可用 |
| 什么都没连 | 暗色占位 + “未连接媒体”；按钮置灰 |

**关键原则：不伪造数据。** 没有元数据就显示通用面板，不要拿上一首的封面冒充当前播放。

### 5.5 同类产品的共通做法

- **iOS StandBy**：时钟/日历是主体，媒体小组件是并列信息，不会在时钟上叠一条常驻控制条。
- **Media Controller Remote / Unified Remote**：媒体控制是独立的远端页面，不和时钟抢主视觉。
- **Spotify 迷你播放器**：主界面只留封面、歌名、播放键；进度、音量、设备选择点开才出现。

结论：**主屏只保留“一眼可读”的信息，复杂控制按需展开。** 右侧抽屉就是这个思路：不打开时，是 Material You 时钟 + 媒体卡；打开时，才进入“控制台”。

---

## 6. 版本策略：一个代码库，两种交付

### 6.1 推荐方案

**一个 Android 工程，两个 build flavor：**

| | `play`（标准版） | `full`（完整版） |
|---|---|---|
| 翻页时钟 / 电量 / 低亮度 | ✅ | ✅ |
| HID 电脑媒体键 | ✅ | ✅ |
| PC 助手元数据 / 抽屉 | ✅ | ✅ |
| 本机媒体元数据 | ❌（只用媒体键） | ✅（通知使用权） |
| 通知监听服务声明 | 不声明 | 声明 |
| 分发 | Google Play | GitHub Releases / 官网 |
| 审核风险 | 低 | 无（侧载） |

两个 flavor 共用 95% 代码，只在 `BuildConfig` 和一个 `MediaMetadataProvider` 接口上分叉。工程上注意：如果两个版本要同时装在手机上，Full 用 `applicationIdSuffix ".full"`，否则 Play App Signing 的签名和侧载 APK 不一致，无法覆盖安装；两版数据也不共享。

```kotlin
interface MediaMetadataProvider {
    val nowPlaying: StateFlow<NowPlaying?>
}

// play: 返回 null，UI 显示通用面板；按钮走 AudioManager.dispatchMediaKeyEvent()
// full: 走 NotificationListenerService + MediaSessionManager
```

**为什么不直接做两个 App：**

- 两个商店列表会分裂评分和用户；
- UI 完全一样，维护两套壳没有意义；
- flavor 可以在同一个工程里跑同一套 UI 测试。

### 6.2 为什么 Play 版先不要通知使用权

`BIND_NOTIFICATION_LISTENER_SERVICE` 是敏感的特殊权限。它本身是 `signature` 级、由系统绑定，但用户要在“通知使用权”里手动开启；Google Play 对读取通知的 App 审核很谨慎，尤其是“请给通知使用权”这种引导。

同类 App 有在 Play 上架的先例（例如 Media Controller Remote 这类 PC 媒体遥控器）。这类应用通常由**电脑端助手**提供元数据，Android 端不需要读取手机通知。这说明：

- “PC 助手 + 本地网络”是 Play 可接受的模式；
- “读取手机所有通知来拿媒体信息”是另一个风险级别。

所以保守策略是：

- **Play 版**：不声明通知监听；本机媒体只做媒体键控制；电脑媒体元数据由 PC 助手提供。
- **Full 版**：声明通知监听，显示本机媒体元数据；放 GitHub / 官网，用户自己侧载。
- 如果以后 Play 审核明确接受，再把 Full 的能力合并进 Play 版。

这样上架不会被一个敏感权限卡死，产品核心（时钟 + 电脑媒体控制）仍然完整。

### 6.3 如果只想维护一个版本

也可以只做 Play 版，放弃“本机媒体元数据”，只保留：

- 本机媒体键控制；
- 电脑媒体完整元数据（助手）；
- 时钟 / 电量 / 低亮度。

这已经覆盖参考图的大部分使用场景：手机放在桌上当时钟，主要控制电脑；手机本机播放时，三个按钮仍然能用，只是不显示封面。

**建议先按两个 flavor 设计，实际发布时再决定要不要 Full。** 代码结构留好接口，后续加不需要重构。

---

## 7. PC 助手技术方案

### 7.1 传输：蓝牙控制 + 局域网元数据（推荐）

| 通道 | 用途 | 技术 |
|---|---|---|
| 蓝牙 HID | 播放 / 暂停 / 切歌 | Android `BluetoothHidDevice` → Windows HID |
| 局域网 WebSocket | 曲名 / 封面 / 状态 / 进度 / 音量 / 会话列表 | Windows 助手本地服务 ↔ Android App |

**为什么元数据不走蓝牙：**

- **BLE GATT**：Windows 可以用 `GattServiceProvider` 做外设，但要求蓝牙适配器/驱动支持 peripheral role；AppX/MSIX 还要声明 `bluetooth` 能力；Windows 控制广播内容；封面图吞吐低。可行，但兼容性和调试成本高。
- **HID output report**：可以把数据塞进 HID 输出报告，但载荷小、要分片、Windows 侧要直接操作 HID 设备，脆弱且难维护。
- **Wi-Fi WebSocket**：带宽足够传封面，Windows 10/11 都稳定，调试简单，不依赖蓝牙外设角色。

**关键点：控制仍然是蓝牙。** 用户要求“蓝牙连接电脑后可以控制电脑媒体播放”，这一点由 HID 满足；Wi-Fi 只是可选的“增强信息通道”。没有 Wi-Fi 时，控制照样工作。

如果以后坚持“元数据也必须走蓝牙”，再做 BLE GATT spike，不阻塞主线。

### 7.2 协议草案

```json
{
  "v": 1,
  "type": "nowPlaying",
  "source": "Spotify",
  "title": "君だけを守りたい",
  "artist": "原文雄",
  "album": "...",
  "state": "playing",
  "positionMs": 42000,
  "durationMs": 245000,
  "artHash": "sha256:...",
  "canSeek": true,
  "canVolume": true
}
```

- 封面单独用二进制帧或 `artUrl`（`http://<pc>:<port>/art/<hash>`）传输；
- 封面下采样到 512×512 JPEG，缓存按 hash；
- 心跳 5s；断线指数退避重连；
- 所有消息带 token；只监听局域网，不暴露公网。
- Android 16 的“本地网络保护”目前是 opt-in；Android 17 起对 target 37 的应用强制 `ACCESS_LOCAL_NETWORK`。现在 target 36 不受强制，但代码里要把这条权限路径留好；Android 16 过渡期可先用 `NEARBY_WIFI_DEVICES`。

### 7.3 Windows 助手功能

| 功能 | API |
|---|---|
| 读取当前会话 | `GlobalSystemMediaTransportControlsSessionManager.RequestAsync()` |
| 监听会话变化 | `SessionsChanged` |
| 曲名 / 歌手 / 封面 | `MediaProperties` / `Thumbnail` |
| 播放状态 | `PlaybackInfo.PlaybackStatus` |
| 进度 | `TimelineProperties` |
| 播放 / 暂停 / 切歌 | `TryPlayAsync` / `TryPauseAsync` / `TrySkipNextAsync` / `TrySkipPreviousAsync` |
| 拖动进度 | `TryChangePlaybackPositionAsync` |
| 会话列表 | `GetSessions()` |
| 音量（可选） | Core Audio `IAudioEndpointVolume` |

**技术栈建议：C# .NET 8 + WinUI 3 或 WPF 托盘应用。**  
C# 调 WinRT 的 SMTC 最顺；打包成便携 exe 或 MSIX 均可。便携 exe 对用户更轻，但 SmartScreen 会提示；MSIX 更规范，但安装步骤多。

**助手 UI 只需要：**

- 托盘图标；
- 一个小窗口：连接状态、二维码、端口、开机自启、防火墙提示；
- 不需要复杂界面。

### 7.4 发现与配对

- 首选：Windows 助手显示二维码，手机扫码得到 `IP:PORT + token`；
- 备选：mDNS `_flipclock._tcp` 自动发现；
- 再备选：手动输入 IP；
- 首次连接后保存，后续自动重连；
- 防火墙弹窗要引导用户允许“专用网络”。

### 7.5 失败回退

| 失败 | 表现 | 回退 |
|---|---|---|
| 助手没开 | 抽屉显示“助手未连接” | HID 控制仍可用；主屏显示通用电脑面板 |
| Wi-Fi 不通 | 同上 | HID 控制仍可用 |
| HID 断了，助手在线 | 抽屉可显示“仅网络控制” | 可用 WebSocket 发送控制命令（可选增强） |
| 两者都断 | 主屏显示未连接 | 按钮控制手机媒体 |

这个回退链让“蓝牙控制”永远是第一通道，助手只是增强。

---

## 8. Play 上架方案

### 8.1 硬性要求

- **target API 36（Android 16）**：2026-08-31 起，新应用和应用更新必须 target 36。当前工作区 SDK 35 已装，需要补装 SDK 36 / build-tools 36。
- **minSdk 28**。
- **AAB + Play App Signing**。
- **隐私政策 URL**：说明蓝牙、局域网、媒体信息的用途；不收集、不上传。
- **Data safety**：不收集/不共享数据；局域网通信属于本地处理。
- **内容分级、广告声明、目标受众**。
- **新个人开发者账号**：如果账号是 2023-11-13 之后注册的个人号，需要 **12 名测试者连续 14 天 opt-in 的封闭测试**，才能申请正式版。企业账号不受此限。
- **商店素材**：横屏截图（2400×1080 或同等比例）、feature graphic、简短描述；说明“需要 Windows 电脑配合蓝牙 HID / 可选助手”。

### 8.2 权限策略

| 权限 | Play 版 | Full 版 | 说明 |
|---|---|---|---|
| `BLUETOOTH_CONNECT` | ✅ | ✅ | 核心功能；运行时申请 |
| `BLUETOOTH_ADVERTISE` | 视实测 | 视实测 | 只用于可被发现；能不用就不用 |
| `INTERNET` | ✅ | ✅ | 局域网助手 + 网络封面 |
| `NEARBY_WIFI_DEVICES` | 预留 | 预留 | Android 16 本地网络 opt-in 时使用；Android 17 改用 `ACCESS_LOCAL_NETWORK` |
| `ACCESS_LOCAL_NETWORK` | 暂不需要 | 暂不需要 | target 37 时启用；现在 target 36 不强制 |
| `POST_NOTIFICATIONS` | 可选 | 可选 | 只有前台服务/连接通知才需要 |
| `BIND_NOTIFICATION_LISTENER_SERVICE` | ❌ | ✅ | Play 版不声明，降低审核风险 |
| `SYSTEM_ALERT_WINDOW` | ❌ | ❌ | 应用内遮罩即可 |
| `ACCESS_FINE_LOCATION` | ❌ | ❌ | 不扫描，不需要 |

### 8.3 审核风险与对策

| 风险 | 对策 |
|---|---|
| 通知使用权审核 | Play 版不声明；Full 版侧载；如果以后要合并，先在应用内做显著说明“仅用于读取当前媒体会话”，并提供隐私政策 |
| 蓝牙权限被质疑 | 商店描述明确“连接电脑作为蓝牙媒体遥控器”；运行时说明用途 |
| 常亮/耗电被质疑 | 说明是桌面时钟 Dock 模式，默认插电使用；提供自动息屏 |
| 局域网助手被质疑 | 说明是可选本地 companion，不收集数据；提供隐私政策 |
| 新账号封闭测试 | 提前准备 12 名真实测试者，连续 14 天；不要用同一网络/小号凑数 |
| target 36 行为变更 | 提前用 Android 16 模拟器/真机测试 edge-to-edge、前台服务、蓝牙权限 |

### 8.4 发布节奏

1. **Internal testing**：自己 + 2–3 台设备，验证安装、HID、常亮。
2. **Closed testing**：12 名真实测试者，14 天；收集 HID 兼容性、配对成功率、耗电、烧屏反馈。
3. **Production**：先发 Play 标准版；Full 版放 GitHub，和 Play 版分开，不在 Play 列表里引导下载 Full APK（避免外部下载政策问题）。
4. **迭代**：如果 Play 审核对通知使用权放行，再把 Full 能力合并；否则长期双轨。

---

## 9. 修订后的路线图

| 阶段 | 内容 | 预估 |
|---|---|---|
| P0 | HID 真机 spike：注册、配对、三个媒体键 | 0.5–1 天 |
| P1 | UI 骨架：时钟、电量、低亮度、Dock 模式 | 3 天 |
| P2 | HID 集成 + Play 版本机媒体键 + 配对向导 | 2–3 天 |
| P3 | PC 助手 v1：SMTC + WebSocket + 封面/进度/音量/会话 | 5–7 天（Windows + Android） |
| P4 | 右侧抽屉 + 源切换 + 失败回退 | 2 天 |
| P5 | Full 版本机媒体元数据（通知使用权） | 2 天 |
| P6 | Play 上架准备：target 36、隐私政策、Data safety、素材、封闭测试 | 3–5 天 + 14 天日历 |
| **合计** | 开发约 **17–22 个工作日**；含封闭测试约 **6–8 周** |  |

可选项：

- BLE GATT 元数据通道：+3–5 天（只在明确要求“蓝牙-only 元数据”时做）；
- 音量/会话列表再细化：+2 天；
- 多语言 / 主题：+2 天。

---

## 10. 最终建议

1. **主屏按 Material You 大色块重做**，保留参考图的布局比例和信息密度，不加常驻控制条；PC 助手能力全部收进右侧抽屉。
2. **一个代码库，两个 flavor**：Play 标准版无通知使用权；Full 版有本机媒体元数据，走 GitHub。
3. **控制走蓝牙 HID，元数据走局域网 WebSocket**；没有 Wi-Fi 也能控制，助手只是增强。
4. **先做 P0 HID 真机验证**，再投入 UI 和助手；如果目标手机 HID 不通，整个产品定义要改。
5. **上架优先 target 36 + 隐私政策 + 12 人/14 天封闭测试**；通知使用权不要放进首个 Play 版本。

---

## 11. 参考

- Google Play target API 要求（2026-08-31 起 API 36）：  
  <https://developer.android.com/google/play/requirements/target-sdk>
- Google Play 新个人开发者账号测试要求（12 人 / 14 天）：  
  <https://support.google.com/googleplay/android-developer/answer/14151465>
- Google Play 敏感权限与 API 政策：  
  <https://support.google.com/googleplay/android-developer/answer/9888170>
- Windows SMTC（Windows 10 1809+）：  
  <https://learn.microsoft.com/en-us/uwp/api/windows.media.control.globalsystemmediatransportcontrolssessionmanager>
- Windows BLE 外设角色限制（`GattServiceProvider`，适配器/驱动需支持 peripheral role）：  
  <https://github.com/simpleble/simpleble/blob/5eab066104f0104ec1c3a4e0f1334ddba98d7d28/docs/content/docs/simpleble/platform_notes.mdx>
- Android 本地网络权限（Android 16 opt-in / Android 17 `ACCESS_LOCAL_NETWORK`）：  
  <https://developer.android.com/privacy-and-security/local-network-permission>
- PC 媒体遥控器在 Play 上的先例（电脑端助手模式）：  
  <https://play.google.com/store/apps/details?id=com.thewizrd.mediacontroller.remote>
- 前一篇调研（HID 描述符、权限、风险）：  
  [SURVEY.md](<SURVEY.md>)
