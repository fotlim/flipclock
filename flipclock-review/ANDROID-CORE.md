# Android 核心审查（HID / 媒体 / PC 助手 / 前台服务）

方式：静态阅读 9 个指定文件；未重跑 Gradle、未装机复测。`FlipClock-0.1.0-release.apk`（15:10）晚于最新源码（15:05），仅证明产物存在；README 的模拟器/真机结论属项目自述，未复核。镜头：evidence / logic / selfheal / preaction / local。

## P0

| # | 证据 | 问题与影响 | 最小修复 |
|---|---|---|---|
| P0-1 | DockScreen.kt:542,562；PcHelperClient.kt:59-60 | 端口输入允许 5 位（≤99999）且 `toIntOrNull` 不校验范围，`ws://host:99999/` 会让 `Request.Builder().url()` 抛 IllegalArgumentException；connect() 在点击回调主线程执行、未捕获 → 必崩。 | 端口 `takeIf { it in 1..65535 } ?: 47823`；request/newWebSocket 包 runCatching 并回写 status。 |

## P1

| # | 证据 | 问题与影响 | 最小修复 |
|---|---|---|---|
| P1-1 | HidRemoteController.kt:188-203,156 | 3.5s 看门狗把 `registerApp()==true` 直接当注册成功（appRegistered/REGISTERED），与 README「以回调为准」相反；此后 tryRegister 因 appRegistered 早退，SDP 回退与「启用/注册」重试全部失效，UI 谎报已注册。 | 超时只 `tryRegister(index+1)`；appRegistered 仅由 onAppStatusChanged(true)/CONNECTED 置位。 |
| P1-2 | PcHelperClient.kt:60-88,131-137 | connect() 先 disconnect() 再建新 socket，但旧 socket 的 onClosed/onFailure 无条件 `webSocket=null`（77,85）；旧回调晚到即清空新引用 → connected 仍 true、命令被静默丢弃。 | 监听器内闭包捕获本 socket，仅 `if (field === ws)` 才清空/改状态。 |
| P1-3 | DockScreen.kt:163-189,206-242 | HID 已连接但助手未连时，媒体卡显示手机曲目，按键却走 HID 发给电脑 → 显示对象与操作对象不一致（logic 矛盾）。 | HID 连接时标题/来源改「控制电脑」，或改为本地会话优先、HID 仅作无会话回退。 |
| P1-4 | DockPrefs.kt:28；MainActivity.kt:37；DockScreen.kt:275-282 | 自动进入默认 true，首启即 `startForegroundService`；而 POST_NOTIFICATIONS 只在手动拨开关时才申请 → Android 13+ 常驻通知不可见，用户无感知地多一个 FGS。 | 默认改 false，或首次 sync 前申请通知权限；拒绝则不发 FGS。 |
| P1-5 | MediaNotificationListener.kt:21,33,43-52,60-64 | `lateinit sessionManager` 仅在 onListenerConnected 赋值；部分 ROM（MIUI/ColorOS）通知回调先到会触发 UninitializedPropertyAccessException（推断，未实测）。 | onCreate/init 中赋值，getActiveSessions 前 `?: return`。 |
| P1-6 | AndroidManifest.xml:19,29；PcHelperClient.kt:58 | 全局 `usesCleartextTraffic` + SYSTEM_ALERT_WINDOW + 通知使用权，Play 审核敏感组合；`ws://` 明文传 6 位配对码，同网段可嗅探，helper 侧未见失败计数。 | connect 前校验 host 属私网段；上架版关全局明文（flavor）；补失败计数/锁定。 |

## P2

| # | 证据 | 问题与影响 | 最小修复 |
|---|---|---|---|
| P2-1 | MediaNotificationListener.kt:50-52,59-64 | `onNotificationRemoved` 无条件在主线程做 binder `getActiveSessions`，通知频繁时掉帧/卡顿。 | 与 posted 一样先判媒体，加 200ms 去抖。 |
| P2-2 | MediaNotificationListener.kt:54-57 | onDestroy 只 detach 不 clear，服务被停后 UI 仍显示上一首。 | 补 `NowPlayingBus.clear()`。 |
| P2-3 | MediaNotificationListener.kt:102-112；NowPlaying.kt:16 | 全尺寸封面 Bitmap 直接进全局 StateFlow，无缩放 → 大图常驻内存。 | 取样到 ≤256px 后再 publish。 |
| P2-4 | ChargingDockService.kt:61-66,105-112 | 每 4s 轮询 + 每次 `registerReceiver(null)` 读 sticky，仅为判断无线充电。 | 服务内注册 ACTION_BATTERY_CHANGED 动态接收器，事件驱动。 |
| P2-5 | ChargingDockService.kt:126-138 | 有悬浮窗权限但 Android 14 BAL 仍拒绝时 startActivity 不抛异常 → 既不拉起也不走通知兜底（推断）。 | 启动后 1.5s 查 `AppVisibility.foreground`，未前台则 notifyOpen。 |
| P2-6 | PcHelperClient.kt:73-79,118-129 | 断线无重连/退避，Wi-Fi 切换后只能手填重连。 | onFailure 退避重连 ≤3 次，成功后恢复。 |
| P2-7 | HidRemoteController.kt:100-115,171,180,243-253 | 每次点「启用」都 getProfileProxy 且不 closeProfileProxy；后台/进程重建后不自动重注册，需手动再点。 | hid 非空时只 doRegister；start/onResume 时重注册。 |

## Top 5 最小修复

1. **P0-1** 端口限 1..65535 + connect 全程 runCatching（唯一确定崩溃点，改动 <10 行）。
2. **P1-1** 删掉「超时即注册成功」分支，恢复 3 种 SDP 回退与重试。
3. **P1-2** 回调内比对 socket 实例，避免旧连接清空新连接。
4. **P1-4** 自动进入默认 false + 先申请通知权限，再启动前台服务。
5. **P1-3** HID 连接时明确「控制电脑」状态，消除显示/操作目标不一致。

未发现可确认的 ANR 代码路径；无线充电与 HID 的 ROM 行为均属推断，需真机（MIUI/HyperOS）复测。