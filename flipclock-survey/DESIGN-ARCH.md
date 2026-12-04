# MD3 设计系统 + 模块化架构

> 目标：整体采用 Material Design 3 的设计系统、组件、状态与无障碍规范；主屏采用 **Material You 大色块 / 动态色 / Material 卡片**，参考图保留布局比例与翻页钟的内容骨架。
>
> 已确认取向（2026-12-02）：**Material You 优先**，不再做纯黑灰的“参考图复刻”。可交互 HTML 设计稿：  
> [design/index.html](<design/index.html>)  
> ![Material You 主屏](<design/screen-main.png>)
>
> 模块按 `app / core / feature / integration` 分层，MVP 控制在 8–9 个模块。

---

## 1. 设计原则

1. **Material You 是主视觉，翻页钟是内容主角。**  
   主屏采用 MD3 大色块卡片、动态色、Material 媒体卡；参考图提供布局比例和翻页钟的骨架。数字与翻页动画仍然自定义，不套默认 `displayLarge`。

2. **动态色默认开启，单色作为降级。**  
   主屏颜色由壁纸 / 封面 / 系统动态色生成 tonal palette；如果没有动态色或对比度不足，回退到 `Midnight` 单色方案。

3. **渐进披露。**  
   主屏只有时间、电量、封面、三个按钮、一条细进度线和状态点。完整 seek、音量、播放器选择、配对、权限都收进右侧抽屉或设置。

4. **物理动效和 UI 动效分开。**  
   翻页时钟用自定义 3D 机械动画；抽屉、按钮、设置用 MD3 的 spatial/effects 动效。两者不混用同一套曲线。

5. **暗色是产品定义，不是主题选项。**  
   这是夜间桌面时钟，不提供浅色主屏。设置页也保持暗色，避免半夜切换时刺眼。

6. **模块边界按“变化原因”划分。**  
   时钟动画、媒体源、蓝牙 HID、PC 助手、设置、设计系统各自独立变化；不按“Activity / Fragment / Util”这种技术层拆。

---

## 2. MD3 主题：`FlipClockTheme`

### 2.1 颜色角色

主屏默认使用 `dynamicDarkColorScheme(context)`（Android 12+），或从封面 Bitmap 用 Material Color Utilities 生成 tonal palette；下面是**回退用的 `Midnight` 单色调色板**，当动态色不可用或对比度不足时使用。

| MD3 role | 值 | 用途 |
|---|---|---|
| `primary` | `#E6E6E6` | 播放按钮容器、主操作 |
| `onPrimary` | `#111111` | 播放按钮图标 |
| `primaryContainer` | `#2A2A2A` | 次级主操作、选中态 |
| `onPrimaryContainer` | `#F5F5F5` | 选中态文字 |
| `secondary` | `#A8A8A8` | 次级操作 |
| `onSecondary` | `#111111` | 次级操作图标 |
| `secondaryContainer` | `#222222` | Chip / 选中背景 |
| `onSecondaryContainer` | `#E8E8E8` | Chip 文字 |
| `tertiary` | `#8FA8FF` | PC 连接点、少量状态强调 |
| `onTertiary` | `#0A0A0A` | 强调上的文字 |
| `background` | `#000000` | 全屏背景 |
| `onBackground` | `#EDEDED` | 主文字 |
| `surface` | `#000000` | 主屏表面 |
| `onSurface` | `#EDEDED` | 主屏文字 |
| `surfaceVariant` | `#1A1A1A` | 卡片、输入框 |
| `onSurfaceVariant` | `#9A9A9A` | 次级文字、图标 |
| `outline` | `#2E2E2E` | 卡片描边、分割线 |
| `outlineVariant` | `#1F1F1F` | 弱分割线 |
| `surfaceContainerLowest` | `#050505` | 最底层 |
| `surfaceContainerLow` | `#0C0C0C` | 抽屉背景 |
| `surfaceContainer` | `#141414` | 设置卡片 |
| `surfaceContainerHigh` | `#1A1A1A` | 时钟卡片、电量胶囊 |
| `surfaceContainerHighest` | `#222222` | 浮层 / 高亮 |
| `error` | `#FFB4AB` | 错误提示 |
| `onError` | `#690005` | 错误上的文字 |

**主屏专用 token（不属于 MD3 角色，但由主题统一提供）：**

| Token | 值 | 用途 |
|---|---|---|
| `clockCardTop` | `#1C1C1C` | 翻页卡片渐变顶 |
| `clockCardBottom` | `#161616` | 翻页卡片渐变底 |
| `clockDigit` | `#9C9C9C` | 数字主色 |
| `clockDigitLower` | `#8A8A8A` | 下半数字略暗 |
| `clockSeam` | `#2E2E2E` | 翻页缝 |

**动态色：**

- 默认开启。优先使用系统动态色；没有系统动态色时（Android 11 及以下），从当前封面生成 tonal palette。
- 主屏两张时钟卡片分别使用 `primaryContainer` 和 `tertiaryContainer`（或 `secondaryContainer`），数字用对应的 `on*Container`；媒体卡用 `surfaceContainerHigh`。
- 动态色必须过对比度检查：数字与卡片背景的对比度低于 4.5:1 时，自动加深/减淡容器色，或回退到 `Midnight`。
- 设置里提供“跟随壁纸 / 跟随封面 / 固定 Midnight”三种取色来源。

### 2.2 字体

MD3 的 type scale 负责 UI；翻页数字用独立字体。

| MD3 style | 字号 / 行高 | 用途 |
|---|---|---|
| `headlineSmall` | 24 / 32 sp | 抽屉标题、设置分组标题 |
| `titleLarge` | 22 / 28 sp | 设置页大标题 |
| `titleMedium` | 16 / 24 sp | 歌曲名、列表主文字 |
| `bodyMedium` | 14 / 20 sp | 歌手、说明文字 |
| `bodySmall` | 12 / 16 sp | 辅助说明 |
| `labelLarge` | 14 / 20 sp | 按钮文字 |
| `labelMedium` | 12 / 16 sp | 电量、Chip、状态 |
| `labelSmall` | 11 / 16 sp | 极次级信息 |

- UI 字体用系统 sans（Android 默认 Roboto / 厂商字体），中文自动回退 MiSans / HarmonyOS Sans / Noto Sans SC。
- 时钟数字用 **D-DIN / DIN 2014 / Barlow ExtraBold** 这类 DIN 风格，单独定义 `ClockDigitStyle`，不塞进 `Typography.displayLarge`。
- 数字大小由卡片高度计算（字形高约 69%），用 `TextMeasurer` 精确测量，`includeFontPadding = false`。

### 2.3 形状

| MD3 shape | 值 | 用途 |
|---|---|---|
| `extraSmall` | 4dp | 小徽标 |
| `small` | 8dp | Chip、输入框 |
| `medium` | 12dp | 设置卡片 |
| `large` | 20dp | 时钟卡片、抽屉内部卡片 |
| `extraLarge` | 28dp | 抽屉左侧圆角、Bottom Sheet |

- 时钟卡片用 `extraLarge`（28dp），更接近 Material You 的大卡片；参考图约 20dp，按已确认的 MD3 优先取 28dp。
- 媒体卡、设置卡用 `large`（20dp）。
- 电量胶囊、播放按钮、封面用 `CircleShape`。
- 抽屉用 `RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp)`。

### 2.4 高度与状态层

- 主屏时钟卡片：MD3 大色块 + `tonalElevation`（1–2dp）+ 极轻投影；参考图的纯平面感让位于 Material You 的层次。
- 媒体卡：`surfaceContainerHigh` + `tonalElevation = 2.dp`。
- 抽屉：`tonalElevation = 3.dp`，`surfaceContainerLow`，不用重阴影。
- 设置卡片：`tonalElevation = 1.dp` 或 2.dp。
- 所有可点击元素使用 MD3 ripple / state layer；自定义 Canvas 翻页卡片手动加 `MutableInteractionSource` 的按压态。
- 触控目标至少 48dp；主屏两侧切歌按钮视觉 24dp，但可点击区域 48dp。

### 2.5 动效

| 场景 | 动效 |
|---|---|
| 翻页数字 | 自定义 3D 分半翻转，约 450ms，`FastOutSlowInEasing` |
| 抽屉开合 | MD3 spatial motion，约 250–300ms，右侧滑入 + 淡入 |
| 源切换 | 150ms 交叉淡化 + 状态点颜色过渡 |
| 按钮 | MD3 ripple / pressed state layer |
| 设置项 | 标准 MD3 过渡，不自定义花哨动画 |
| 低亮度 | 亮度值 300ms 平滑过渡，遮罩 alpha 同步 |

- 尊重系统“减少动画”：当 `MotionDurationScale` 为 0 时，翻页直接切数字，抽屉直接显示。
- 翻页动画只在分钟变化时触发；不每秒重绘。

### 2.6 暗色与对比度

- 只提供暗色主题；`isSystemInDarkTheme()` 不强制切换。
- 大数字颜色跟随 `onPrimaryContainer` / `onTertiaryContainer`，不固定灰阶；数字与卡片背景对比度低于 4.5:1 时自动调整容器色。
- 小字 `onSurfaceVariant` 不低于 4.5:1。
- 低亮度模式下，遮罩会降低对比度；电量/歌名等关键信息不能低于可读阈值，可在极低亮度档隐藏次级文字。

---

## 3. MD3 组件映射

| 参考图元素 | 实现 | 说明 |
|---|---|---|
| 电量胶囊 | `Surface(shape = CircleShape, color = surfaceContainerHigh)` + `Icon` + `Text` | MD3 色彩 token，不用默认 Card |
| 翻页卡片 | 自定义 `Canvas` + `Surface` 背景 | MD3 只提供色彩/形状 token，卡片外观自定义 |
| 大数字 | 自定义 `TextMeasurer` + `graphicsLayer` | 不用 `displayLarge`，避免行高/字体缩放破坏布局 |
| 播放按钮 | `FilledIconButton` 48dp | `primary` 容器，`onPrimary` 图标 |
| 上一首/下一首 | `IconButton` 48dp | `onSurfaceVariant` 图标 |
| 圆形封面 | `Surface(shape = CircleShape, border = BorderStroke(1.dp, outline))` + `AsyncImage` | 无封面时显示渐变色 + 音符 |
| 媒体卡 | `Surface(shape = RoundedCornerShape(28.dp), color = surfaceContainerHigh, tonalElevation = 2.dp)` | Material 卡片承载封面/标题/进度/按钮 |
| 手机/电脑状态点 | 自定义 `Box` 8dp + `tertiary` | 加 `semantics` 描述，不靠颜色单独传达 |
| 右侧抽屉 | 自定义 `Surface` 侧滑面板 + MD3 `Slider` / `LinearProgressIndicator` / `AssistChip` | 横屏右侧，覆盖媒体面板，不遮时钟 |
| 抽屉标题 | `headlineSmall` + `IconButton` 关闭 | 标准 MD3 排版 |
| 进度条 | 主屏媒体卡底部 4px 细线；抽屉里 `Slider` + 时间标签 | 主屏只读，抽屉可拖动 |
| 音量 | `Slider` + `IconButton` 静音 | 仅在抽屉里出现 |
| 播放器会话 | `FilterChip` / `ListItem` | 当前会话选中态 |
| 设置页 | `Scaffold` + `TopAppBar` + `ListItem` + `Switch` + `Slider` + `SegmentedButton` | 标准 MD3 设置页 |
| 配对向导 | `ModalBottomSheet` + 步骤标题 + `Button` | 不跳转外部网页完成配对 |
| 权限说明 | `ModalBottomSheet` / `AlertDialog` | 先说明再请求，不首次启动连弹 |
| 错误提示 | `SnackbarHost` | 蓝牙失败、助手断开、配对失败 |
| 低亮度遮罩 | 自定义全屏 `Box` | 不适用 MD3 组件；亮度控制放右侧抽屉/设置 |

**保留的自定义边界：**

- 时钟卡片用 MD3 大圆角 / tonal 容器，但数字排版和翻页动画仍用自定义 `Canvas`，不套默认 `Card` 内容布局；
- 播放控件用 MD3 图标按钮，不做文字按钮；
- 主屏不放 `TopAppBar`、`NavigationBar`、FAB，避免把时钟挤成普通列表页；
- 动态色只用于容器/强调，不把整屏做成高饱和色块拼接。

---

## 4. 屏幕结构

### 4.1 主屏

布局比例沿用前一篇调研，但已把上下留白压到与左右一致：

- 画布 2400 × 1080；左右边距严格对称：各 **80px（3.33%）**；
- 时钟卡片区：上 **76px（7.04%）**，高 **928px（85.9%）**，下边距同为 76px；
- 单卡宽 760px（31.67%），双卡间距 60px（2.5%）；分钟卡左 900px；
- 右侧媒体卡：左 1720px，宽 600px（25%），与右缘留 80px；
- 电量胶囊：左 80px、上 14px、高 46px，与卡片左缘对齐，且与卡片顶留 16px 安全距；
- 数字：字号 900px、字形高约卡片高的 69%；`font-stretch: 75%` + `scaleX(.86)` 收窄到卡片宽约 84%，垂直用 116px 顶部补偿校正字形重心，使翻页缝正好落在数字中线；
- 抽屉与两张时钟卡同顶同高：top 76px、height 928px，宽 700px。

> 这组数值是“填满屏幕”的基准：上下 76px 与左右 80px 基本等宽，卡片高度从旧的 830px 提到 928px，避免主屏上下出现两条明显空白带。平板 16:10 / 4:3 时由 `BoxWithConstraints` 重算，不硬编码像素。

**Material You 主屏配色：**

- 背景 `surface`（动态暗色），叠加低透明度 `primary` / `tertiary` 径向渐变，形成 Material You 的环境光。
- 小时卡 `primaryContainer`，分钟卡 `tertiaryContainer`（或 `secondaryContainer`，由动态色决定）；数字分别用 `onPrimaryContainer` / `onTertiaryContainer`。
- 媒体卡 `surfaceContainerHigh`，封面外圈 `tertiary`；媒体卡内包含封面、歌名、歌手、连接状态、细进度线、三个按钮。
- 电量胶囊 `surfaceContainerHigh`，图标 `primary`；状态点 `tertiary`。
- 两张时钟卡片 28dp 圆角、tonal elevation 1–2dp；媒体卡 28dp 圆角、tonal elevation 2dp。
- 数字仍然用自定义 DIN 字体 + `TextMeasurer`，不套 MD3 `displayLarge`。

**布局与系统 UI：**

- 主屏外层用 `Box` + `WindowInsets.safeDrawing`，不用 `Scaffold` 的 top bar；
- 横屏沉浸式：`enableEdgeToEdge` + `WindowInsetsControllerCompat` 隐藏系统栏；
- 用 `BoxWithConstraints` 计算卡片/字体，用 `WindowSizeClass` 调抽屉宽度；
- 动态色对比度不足时，回退到 `Midnight` 单色，不允许深色数字落在深色容器上。

### 4.2 右侧抽屉

- 宽约 29% 画布宽，从时钟右缘开始；
- `surfaceContainerLow`，左侧 28dp 圆角，`tonalElevation = 3.dp`；
- 内容：标题、封面、歌名、进度、音量、会话列表、显示/亮度（滑杆 + 常亮/自动变暗/防烧屏）、连接按钮；
- 打开：点状态点 / 长按封面 / 从右侧左滑；
- 关闭：点外部 / 关闭按钮 / 10 秒无操作；
- 抽屉里用标准 MD3 `Slider`、`FilterChip`、`IconButton`、`LinearProgressIndicator`。

### 4.3 设置页

- 标准 MD3 `Scaffold` + `TopAppBar("设置")`；
- 分组：显示、亮度、蓝牙、电脑助手、权限、关于；
- 控件：`ListItem` + `Switch` / `Slider` / `SegmentedButton`；
- 危险操作（忘记电脑、清除配对）用 `AlertDialog` 确认；
- 设置页可以更“Material”，因为用户进入的是工具界面，不是时钟主视觉。

### 4.4 首次启动 / 权限

- 第一屏直接显示时钟，不挡一个全屏引导；
- 仅在“尚未配置电脑”时，底部出现一个 MD3 `AssistChip`：“连接电脑”；配置完成后自动消失，之后从设置进入；
- 点击后 `ModalBottomSheet` 分步引导：
  1. 打开蓝牙；
  2. 允许“附近的设备”；
  3. 让手机可被发现；
  4. 在 Windows 添加设备；
  5. 测试媒体键。
- 通知使用权只在 Full 版、用户主动点“显示本机歌曲信息”时请求，并先解释用途。

### 4.5 背景动态特效

> 可视化专项调研、开源项目对比与取舍见 [VISUALIZER.md](<VISUALIZER.md>)。

- **定位：纯背景层。** 动效只铺在卡片后方，不设底部频谱条、不用独立前台区域，不改变时钟/媒体卡布局。
- **默认 Aurora**：低透明度极光缓慢漂移，透过玻璃卡片形成环境色；暂停时降为呼吸。
- **可切换**：Aurora（默认）/ Spectrum（全屏光柱墙）/ Ribbon（声浪）/ Particles；全部作为背景，不占前台空间。
- **数据源**：默认用播放状态驱动的合成律动，不申请麦克风；PC 助手在线时可由 Windows 端回传真实 FFT。
- **低亮度降级**：亮度越低，动效透明度和帧率越低；极暗档关闭动效，避免分散注意力和烧屏。
- **性能**：单个 `Canvas` 逐帧绘制，30fps 上限；后台/息屏暂停。

> 之前“底部横向 Bars”方案已被否决：即使铺在卡片下方，也会形成一条前台声谱带，压缩上下空间。

---

## 5. 模块化架构

### 5.1 模块图

```mermaid
flowchart TD
    APP[:app] --> CLOCK[:feature:clock]
    APP --> NOW[:feature:nowplaying]
    APP --> SET[:feature:settings]
    APP --> REMOTE[:integration:remote]
    APP --> FULL[:integration:media-full<br/>full flavor only]

    CLOCK --> DS[:core:designsystem]
    CLOCK --> MODEL[:core:model]
    NOW --> DS
    NOW --> MODEL
    SET --> DS
    SET --> MODEL

    DS --> MODEL
    DATA --> MODEL
    REMOTE --> MODEL
    FULL --> MODEL

    APP --> DATA
    APP --> DS
    APP --> MODEL
```

### 5.2 模块职责

| 模块 | 职责 | 对外 API | 依赖 |
|---|---|---|---|
| `:app` | `MainActivity`、主屏组合、`DockViewModel`、`AppContainer`、flavor | 无（应用入口） | 全部 |
| `:core:model` | 纯 Kotlin 数据模型、仓库接口、枚举 | `NowPlaying`、`BatteryState`、`MediaSource`、`RemoteControlRepository` 等 | 无 |
| `:core:designsystem` | `FlipClockTheme`、颜色/字体/形状 token、通用组件（电量胶囊、状态点、遮罩） | `FlipClockTheme`、`BatteryPill`、`SourceDot`、`DimOverlay` | `:core:model` |
| `:core:data` | DataStore 设置、电量监听、时间对齐、格式化 | `SettingsRepository`、`BatteryRepository`、`TimeProvider` | `:core:model` |
| `:feature:clock` | 翻页卡片、数字测量、3D 翻页动画 | `FlipClockRow`、`FlipClockState` | `:core:designsystem`、`:core:model` |
| `:feature:nowplaying` | 右侧媒体面板、抽屉、进度/音量/会话 | `NowPlayingPanel`、`NowPlayingDrawer`、`NowPlayingUiState` | `:core:designsystem`、`:core:model` |
| `:feature:settings` | 设置页、首次连接向导、权限说明 | `SettingsScreen`、`PairingSheet` | `:core:designsystem`、`:core:model` |
| `:integration:remote` | HID 蓝牙、PC 助手 WebSocket、本机媒体键；组合控制 | `HidRemoteController`、`PcHelperClient`、`MediaKeyController`、`CompositeRemoteController` | `:core:model` |
| `:integration:media-full` | 通知监听 + `MediaSessionManager`，仅 Full flavor | `FullMediaRepository` | `:core:model` |
| `build-logic` | Gradle convention plugins、版本目录 | 无 | 无 |

**MVP 先做 8 个模块（含 `:app`），Full 版再加第 9 个。**  
不要为了“模块化”拆到 15–20 个；这个应用只有一个主屏，模块太多会让构建和导航变复杂。等 `:integration:remote` 超过约 500–800 行，或 HID/PC/媒体开始由不同人维护，再拆成 `:integration:hid`、`:integration:pc`、`:integration:media`。

### 5.3 依赖规则

1. `:app` 是唯一组合根，只有它可以同时依赖 feature + integration。
2. `:feature:*` 只依赖 `:core:*`，**不依赖** `:integration:*`；按钮事件通过接口回调。
3. `:core:*` 不依赖任何 feature / integration。
4. `:integration:*` 只依赖 `:core:model`，不依赖 UI。
5. 禁止 feature 之间互相依赖；需要共享的 UI 放 `:core:designsystem`，需要共享的数据模型放 `:core:model`。
6. 公共 API 尽量窄：feature 暴露“状态 + 回调”的无状态 Composable；integration 暴露接口实现。
7. 不在 feature 里硬编码颜色/字体/圆角；全部走 `MaterialTheme` 或 `FlipClockTokens`。

### 5.4 状态管理

`DockViewModel` 在 `:app`，把多个仓库的 Flow 组合成 `DockUiState`：

```kotlin
data class DockUiState(
    val time: LocalTime,
    val battery: BatteryState,
    val nowPlaying: NowPlaying?,
    val source: MediaSource,        // PHONE / PC
    val pcConnection: PcConnection, // DISCONNECTED / HID_ONLY / HELPER_ONLINE
    val hidConnection: HidConnection,
    val settings: AppSettings,
    val dimLevel: Float,
)
```

动作：

```kotlin
sealed interface DockAction {
    data object PlayPause : DockAction
    data object Next : DockAction
    data object Previous : DockAction
    data class Seek(val positionMs: Long) : DockAction
    data class SetVolume(val volume: Float) : DockAction
    data class SelectSession(val id: String) : DockAction
    data object ToggleSource : DockAction
    data object CycleDim : DockAction
    data class SetDim(val level: Float) : DockAction
    data object OpenPairing : DockAction
}
```

- `RemoteControlRepository` 在 `:core:model` 定义，`CompositeRemoteController` 在 `:integration:remote` 实现：
  - 当前源是 PC 且 HID 已连接 → 走 HID；
  - 当前源是 PC 且助手在线但 HID 断开 → 可选走 WebSocket；
  - 当前源是手机 → 走 Full 的 MediaSession，或 Play 版的 `AudioManager` 媒体键。
- feature 层只发动作，不关心底层是蓝牙还是 Wi-Fi。

### 5.5 构建配置

- `compileSdk 36`、`targetSdk 36`、`minSdk 28`、JVM 17。
- 版本目录 `gradle/libs.versions.toml`。
- `build-logic` 里放 convention plugins：
  - `flipclock.android.library`
  - `flipclock.android.compose`
  - `flipclock.android.feature`
  - `flipclock.android.application`
- `:app` 两个 flavor：

```kotlin
flavorDimensions += "edition"

productFlavors {
    create("play") {
        dimension = "edition"
    }
    create("full") {
        dimension = "edition"
        applicationIdSuffix = ".full"
        versionNameSuffix = "-full"
    }
}
```

- `play` 不引入 `:integration:media-full`；`full` 引入。
- `:integration:media-full` 在自己的 manifest 里声明 `NotificationListenerService`，通过 manifest merger 只在 Full 版出现。
- Full 版用不同 `applicationId`，可以和 Play 版共存；数据不共享。

### 5.6 依赖注入

- MVP 用手写 `AppContainer`，不引入 Hilt：
  - `:app` 创建仓库/控制器；
  - `DockViewModel` 通过构造函数拿接口；
  - 测试用 fake 实现。
- 如果模块数量继续增长，再迁移到 Hilt；不要为了“模块化”先加一套 KSP/DI 复杂度。
- Composable 预览用 fake state，不启动真实蓝牙/网络。

### 5.7 测试策略

| 模块 | 测试 |
|---|---|
| `:core:model` | 纯 JVM 单元测试（数据、格式化、状态机） |
| `:core:data` | DataStore、电量解析、整分钟对齐的单元测试 |
| `:feature:clock` | Compose screenshot：00:00、09:05、23:59、12h；翻页动画用 `mainClock` 控制 |
| `:feature:nowplaying` | Screenshot：手机 / PC / 无媒体 / 抽屉打开 |
| `:feature:settings` | 关键设置项交互测试 |
| `:integration:remote` | HID 报告描述符字节测试、PC 协议 JSON 测试、假 WebSocket server |
| `:app` | Instrumentation：2400×1080、1080×2400、字体放大 2.0、边到边、深色 |
| 手动 | 真机 HID 配对、Windows 10/11、Spotify/Chrome、断线重连、低亮度烧屏观察 |

### 5.8 为什么不是更多模块

- 这是一个单屏应用，核心价值在时钟/媒体/蓝牙，不在“模块数量”。
- 每多一个模块，就多一份 Gradle 配置、构建时间、跨模块导航和版本管理成本。
- 8–9 个模块已经能表达 `core / feature / integration / app` 的边界；后续按变化拆分，而不是一开始拆碎。

---

## 6. 实施顺序

1. **`:core:designsystem`**：主题、颜色、字体、形状、`BatteryPill`、`SourceDot`、`DimOverlay`、预览。
2. **`:feature:clock`**：静态双卡片 → 字体测量 → 整分钟 → 3D 翻页 → screenshot 测试。
3. **`:app` 主屏**：把 clock、电量、右侧媒体卡拼起来；2400×1080 对齐。
4. **`:feature:nowplaying`**：手机/PC/无媒体三种状态；MD3 按钮；状态点；抽屉骨架。
5. **`:feature:settings`**：MD3 设置页、配对向导、权限说明。
6. **`:integration:remote`**：先 HID，再 PC WebSocket，再本机媒体键。
7. **`:integration:media-full`**：Full 版通知监听 + MediaSession。
8. **Play/Full flavor**：manifest、applicationId、AAB、target 36、隐私政策。

---

## 7. 已确认的设计取向

1. **主屏 Material You 优先（已确认）。**  
   两张时钟卡片用动态色的大色块容器，媒体区用 Material 卡片，播放控件用 MD3 图标按钮。会明显偏离参考图的纯黑灰观感，这是预期取舍。

2. **主屏保留一条细进度线。**  
   MD3 媒体卡自带进度信息；主屏媒体卡底部放 4px 细进度线 + 时间，完整 seek、音量、播放器会话放右侧抽屉。

3. **动态色默认开启，`Midnight` 作为回退。**  
   如果壁纸/封面取色导致数字对比度不足，自动切回单色；不为了“彩色”牺牲可读性。

4. **数字与翻页动画保持自定义。**  
   卡片可以是 Material，数字不能变成普通 `Text`；否则翻页时钟的机械感会丢失。

---

## 8. 参考

- Material Design 3 颜色角色：  
  <https://m3.material.io/styles/color/roles>
- Material Design 3 排版：  
  <https://m3.material.io/styles/typography/type-scale-tokens>
- Material Design 3 形状：  
  <https://m3.material.io/styles/shape/shape-scale-tokens>
- Compose Material 3 文档：  
  <https://developer.android.com/develop/ui/compose/designsystems/material3>
- Compose 自适应布局 / WindowSizeClass：  
  <https://developer.android.com/develop/ui/compose/layouts/adaptive>
- 前一篇调研（HID、PC 助手、Play 上架）：  
  [SURVEY.md](<SURVEY.md>)  
  [SUPPLEMENT.md](<SUPPLEMENT.md>)

---

## 9. 代码实现状态（2026-12-03）

Android MVP 已落地，路径：[`../flipclock-android`](../flipclock-android/README.md)。

![APK 主屏](<../flipclock-android/screenshots/app-main-release.png>)

**已实现：**

- 横屏主屏：上/下 7.04%、左右 3.33%、760×928 时钟卡 ×2、600×928 媒体卡；手机横屏媒体卡加宽到 28%，顶部电量/齿轮加大。
- 竖屏主屏：两张时钟卡上下堆叠 + 底部横向媒体卡（封面左、标题/进度/控件右），见 [竖屏截图](../flipclock-android/screenshots/app-main-portrait.png)。
- 翻页数字：`Canvas + TextMeasurer` 按卡片缩放；分钟变化触发 X 轴翻转；翻页缝固定。
- 电量胶囊（`ACTION_BATTERY_CHANGED`）、沉浸式横屏、常亮。
- 媒体卡：封面、歌名、歌手、进度、播放/暂停/上一首/下一首；本机媒体键。进度条使用 **Material 3 原生 `Slider`**，可拖动 seek。
- 无线充电自动进入：前台服务每 4 秒轮询电池状态 + `POWER_CONNECTED` 广播；识别 `BATTERY_PLUGGED_WIRELESS` 后拉起主界面；App 已在前台时跳过重复启动（`AppVisibility`）。
- 全屏极光背景（纯背景层）、5 套色板、亮度遮罩、设置侧栏。
- `assembleDebug` / `assembleRelease`（R8）均通过；API 35 模拟器 2400×1080 验证启动与交互。

**与设计稿的差异（MVP 取舍）：**

- 设置不再是单一侧栏，改为三模式自适应（见下）；完整三列设置页仍作为后续“大屏版”目标。
- 玻璃目前用半透明渐变 + 描边模拟，没有真实背景模糊（Android 12+ 可再加）。
- 色板固定 5 套，未接系统动态色；后续加“跟随壁纸”。
- 蓝牙 HID、Windows 助手、通知监听、DataStore 持久化尚未接入。

**可安装包：** [`FlipClock-0.1.0-release.apk`](../flipclock-android/FlipClock-0.1.0-release.apk)（1.66 MB，测试签名，不能直接上架）。

**已实现的系统集成：**

- 无线充电监听使用 `foregroundServiceType="specialUse"` 前台服务，常驻通知“正在监听无线充电”。
- 后台单线程每 4 秒检查 `BATTERY_PLUGGED_WIRELESS`，并额外注册 `PowerConnectionReceiver` 广播兜底。
- App 已在前台时跳过 `startActivity`，避免启动瞬间重复 launch 导致输入焦点超时/ANR。
- Android 10+ 后台启动 Activity 受限：授予 `SYSTEM_ALERT_WINDOW` 后自动弹出；未授予时发高优先级可点通知。
- 设置里提供开关、当前充电方式、悬浮窗授权、系统自启动入口；开关写入 `SharedPreferences`。
- `BOOT_COMPLETED` 后恢复服务（系统若限制 FGS 启动则静默失败）。

**自适应（2026-12-03 实机反馈后补）：**

- Manifest 改为 `screenOrientation="sensor"`：手机竖持自动切竖屏，横持切回横屏。
- 横屏主屏：手机/平板按 20:9 比例缩放；手机横屏媒体卡加宽到 28%，控件不再被裁切。
- 竖屏主屏：两张 0.9W×0.30H 时钟卡上下堆叠，底部 0.9W×0.235H 横向媒体卡；在 1080×2400 / 400dpi 验证。
- 设置面板三模式：
  - 竖屏 / 窄屏：全屏单列 + Hero 卡（设备/电量/充电状态）；
  - `screenHeightDp < 560`（手机横屏）：全屏双列（左主题/亮度/动效，右充电），Done 固定；
  - 其余（平板 / 桌面）：右侧 30% 单列抽屉，内容可滚动。
- 主题色板按列宽自动从 38dp 缩到 32dp、间距 14dp 缩到 8dp，避免第 5 个色块被裁切。
- 实机截图发灰时先排除系统“灰度/阅读模式”；App 色板本身是 Ocean 蓝紫，adb 截图验证为彩色。

**Windows 助手：** 轻量方案（Rust + WinRT SMTC + 单文件托盘）见 [WINDOWS-HELPER.md](<WINDOWS-HELPER.md>)。
