# 音乐可视化调研与取舍

> 目标：给横屏 Material You 翻页时钟加一层“有音乐感”的背景动效，同时满足左右对称、低亮度、常亮、Play 上架和手机/电脑两种媒体源。
>
> 结论：**可视化是纯背景层，不占前台空间。默认做“无麦克风权限的合成律动 + 极光”，PC 助手在线时切换为真实 FFT；Full 版再提供可选的真机音频可视化。不做底部频谱条，也不做左侧专属条。**

---

## 1. 先明确约束

| 约束 | 影响 |
|---|---|
| 主屏是时钟，媒体卡在右侧 | 动效只能做背景/边缘，不能抢数字和封面 |
| 左右必须对称 | 放弃“左侧专属频谱条”；改全屏背景层，卡片上方不出现条带 |
| 插电常亮、低亮度 | 动效必须能降帧/降透明度/关闭，避免烧屏和耗电 |
| 手机 + 电脑两种源 | 手机音频、电脑音频、纯控制三种情况要分别处理 |
| 要上架 Google Play | `RECORD_AUDIO` 和通知使用权都是敏感权限，默认不能申请 |
| 电脑控制走 HID | HID 只传按键，不传音频；电脑真实频谱必须靠 PC 助手 |

---

## 2. 开源实现地图

### 2.1 真实音频采集

| 方案 / 项目 | 数据 | 权限 / 限制 | 适合我们吗 |
|---|---|---|---|
| Android `Visualizer` | 波形 + FFT | `RECORD_AUDIO`；session 0 是输出混音，但 Android 10+ 部分设备/ROM 失效 | 可选，Full 版 |
| `AudioPlaybackCapture` | 其他 App 播放的音频 | `RECORD_AUDIO` + MediaProjection 用户授权；只捕获允许捕获的媒体 | 可选，但授权太重 |
| 麦克风采集 + 自算 FFT | 环境声 | `RECORD_AUDIO`；会把环境噪声也画进去 | 不适合桌面时钟 |

参考：
- Android `Visualizer` 官方文档：<https://developer.android.com/reference/android/media/audiofx/Visualizer>
- `AudioPlaybackCapture` 官方文档：<https://developer.android.com/media/platform/av-capture>

### 2.2 Android 开源可视化库

| 项目 | 技术 | 风格 | 可借鉴点 |
|---|---|---|---|
| **Nier Visualizer** | Kotlin，独立渲染线程 | FFT 柱状、线、圆环等 6 种 | 独立线程 + 多 renderer 结构，适合长时间常亮 |
| **hannesa2/audio-visualizer** | 自定义 View，FFT/波形 | 频段柱、线、圆、组合 | 模块化 renderer；FFT 与波形分开 |
| **nekocode/MusicVisualization** | OpenGL ES + Shadertoy 移植 | 流体、霓虹、Shader 视觉 | Shader 很美，但 GPU/耗电/适配成本高 |
| **WaveInApp / Cleveroad** | OpenGL ES 2.0 | 波浪、均衡器 | 波浪缓动和“暂停后平静”的呼吸感 |
| **gautamchibde/android-audio-visualizer** | 自定义 View | 柱、圆、线 | 轻量、API 19+；适合参考基础绘制 |
| **NextVisualizer / N-Zik** | Jetpack Compose + Canvas | FFT bars、waves、particles | 和我们的 Compose 技术栈最接近 |
| **compose-audiowaveform** | Compose Canvas | 静态波形/进度 | 只适合“已解码音频”的波形，不是实时频谱 |
| **audioMotion-analyzer** | Web Audio + Canvas | 高分辨率频谱、多频段/多尺度 | 频段映射、平滑、对数刻度的最佳参考 |

参考：
- Nier Visualizer：<https://github.com/bogerchan/Nier-Visualizer>
- hannesa2/audio-visualizer：<https://github.com/hannesa2/audio-visualizer>
- nekocode/MusicVisualization：<https://github.com/nekocode/MusicVisualization>
- WaveInApp：<https://github.com/Cleveroad/WaveInApp>
- gautamchibde/android-audio-visualizer：<https://github.com/gautamchibde/android-audio-visualizer>
- NextVisualizer / N-Zik：<https://github.com/N-Zik-Group/N-Zik>
- compose-audiowaveform：<https://github.com/thedroiddiv/compose-audiowaveform>
- audioMotion：<https://audiomotion.dev/>

### 2.3 类似产品的设计做法

| 产品 / 类型 | 做法 | 对我们的启发 |
|---|---|---|
| iOS StandBy | 时钟/日历是主角，媒体/环境信息是次要层 | 动效必须退到背景，不抢时间 |
| N-Zik / Liber Music 等 Material 3 播放器 | 封面取色 + 动态色 + 局部可视化 | 用专辑封面色驱动动效颜色，而不是随机霓虹 |
| audioMotion | 高分辨率频谱，支持对数/线性/感知刻度 | 不要直接画 120 根原始 FFT；先做频段聚合和平滑 |
| Shader 类可视化（nekocode 等） | 全屏流体/霓虹 | 好看但容易过曝、耗电，不适合常亮时钟默认 |

---

## 3. 视觉风格取舍

| 风格 | 观感 | 实现难度 | 时钟可读性 | 建议 |
|---|---|---|---|---|
| **全屏 Aurora 极光** | 柔和、氛围感强，透过玻璃卡片 | 中 | 高 | **默认** |
| **全屏 Spectrum 光柱墙** | 纵向光柱，整屏呼吸 | 低中 | 高（低透明度时） | 可切换 |
| **全屏 Ribbon 声浪** | 一条流动波形，优雅 | 低中 | 高 | 可切换 |
| **粒子/星尘** | 轻盈、节拍感 | 低 | 高 | 可切换 |
| **底部横向 Bars** | 一条声谱带 | 低 | 中（形成前台条带） | **放弃** |
| **圆环/径向频谱** | 围绕封面，视觉集中 | 中 | 中（会抢封面） | 放抽屉或媒体卡，不放主屏 |
| **Shader 流体/霓虹** | 最强视觉冲击 | 高（OpenGL/AGSL） | 低（容易过曝） | 不做默认，最多做彩蛋 |
| **左侧专属竖条** | 填左侧空白 | 低 | 中 | **放弃**，破坏左右对称 |

**结论：**
- 主屏默认 **全屏 Aurora**；动效铺满画布、位于卡片后方，只做环境光和节拍呼吸。
- 不设底部频谱条、不预留任何“可视化区域”；任何模式都不得改变卡片布局或压缩上下边距。
- Spectrum / Ribbon / Particles 也按全屏背景绘制，透明度低、无硬边基线。
- 圆环频谱只放在右侧抽屉/媒体卡里，作为“正在播放”的细节，不放到主屏。
- Shader 流体不做默认；如果以后做，必须限制亮度/透明度，并提供关闭开关。

---

## 4. 数据源取舍

| 数据源 | 真实感 | 权限/依赖 | 手机本机 | 电脑音乐 | Play 风险 | 建议 |
|---|---|---|---|---|---|---|
| **合成律动**（播放状态/进度驱动） | 中 | 无 | ✅ | ✅（仅控制时也有） | 无 | **默认** |
| **手机 `Visualizer`** | 高 | `RECORD_AUDIO`，session 0 兼容性不稳 | ✅ | ❌ | 高 | Full 可选 |
| **`AudioPlaybackCapture`** | 高 | `RECORD_AUDIO` + MediaProjection 授权 | ✅（受 App 捕获策略限制） | ❌ | 高 | 不推荐默认 |
| **PC 助手 FFT**（WASAPI loopback） | 高 | 需 Windows 助手 + 局域网 | ❌ | ✅ | 低（本地网络） | **增强推荐** |
| **PC 音频回传**（把音频流回手机） | 最高 | 带宽/延迟/隐私都重 | ❌ | ✅ | 中 | 不做 |

**推荐组合：**

1. **默认**：合成律动，不需要任何麦克风权限；暂停时缓慢呼吸，播放时起伏。
2. **PC 助手在线**：Windows 端用 WASAPI loopback 算 16–32 段 FFT，通过 WebSocket 发能量值；手机只负责画。
3. **Full 版可选**：用户主动开启“真实频谱”，再请求 `RECORD_AUDIO`；设置里明确说明用途，关闭即释放 `Visualizer`。
4. **Play 标准版**：不申请 `RECORD_AUDIO`，只做合成 + PC 助手 FFT。

---

## 5. 渲染与性能取舍

| 方案 | 优点 | 缺点 | 建议 |
|---|---|---|---|
| Compose `Canvas` | 简单、和 UI 同栈、易做圆角/渐变 | 高频重绘要注意分配 | **默认** |
| OpenGL ES | 高帧率、Shader 效果强 | 复杂、耗电、适配成本 | 不做默认 |
| AGSL RuntimeShader（Android 13+） | 流体/折射效果漂亮 | 版本限制、耗电、调参难 | 彩蛋/后续 |
| 静态图 + 位移动画 | 极省电 | 不像频谱 | 极低亮度档可用 |

**绘制建议：**
- 30fps 上限，不追求 60fps；常亮时钟不需要游戏级帧率。
- 只用一个 Canvas；预计算渐变/路径，避免每帧 new 对象。
- FFT 先聚合为 **24–32 个对数频段**，再做 attack/decay 平滑；不要直接画 120 根原始 bin。
- 低频用 `tertiary`、高频用 `primary`，透明度 0.03–0.2；动效在卡片后方，通过半透明玻璃和卡片间隙露出，不占前台。
- 低亮度档：透明度减半、帧率降到 15fps；极暗档关闭。
- 暂停/无媒体：降到“呼吸”模式，不要停止不动。
- 尊重系统“减少动画”：直接画静态低透明度频谱。

---

## 6. 推荐方案（给这个应用）

### 6.1 MVP

- **默认样式：全屏 Aurora**，位于两张时钟卡和媒体卡后方，透过玻璃卡片形成环境色。  
  不设底部条带、不占前台空间；切换样式时卡片位置完全不变。
- **可切换：** Aurora / Spectrum 光柱墙 / Ribbon 声浪 / Particles 粒子，全部为全屏背景层。
- **数据：合成律动**，不申请麦克风；暂停时缓慢呼吸。
- **设置**：四选一；低亮度自动降级；可关闭。
- **颜色**：跟随 Material You 动态色；低频 `tertiary`，高频 `primary`。
- **透明度**：背景层峰值不超过约 20%，不遮数字、不改变卡片底色可读性。

### 6.2 增强

- PC 助手在线：接收真实 FFT 频段，替换合成包络；视觉不变，只是“真反应”。
- Full 版：可选 `Visualizer` 真机频谱，明确权限说明；Play 标准版不提供。

### 6.3 不做

- 不做底部横向频谱条（会形成前台条带，压缩上下空间）。
- 不做左侧专属频谱条（破坏对称）。
- 不做默认全屏高饱和 Shader（抢时钟、耗电）。
- 不做 120 根原始 FFT 细条（视觉噪音，像纹理不像音乐）。
- 不做“把电脑音频流回手机”的方案（带宽、延迟、隐私都重）。

---

## 7. 风险

| 风险 | 说明 | 对策 |
|---|---|---|
| `Visualizer` session 0 失效 | Android 10+ 部分设备/ROM 不允许输出混音 | 真机验证；失败则只用合成/PC FFT |
| `AudioPlaybackCapture` 授权重 | 需要 MediaProjection 弹窗，且不是所有 App 允许捕获 | 不做默认；最多 Full 可选 |
| PC 助手依赖 | 没装助手就没有真实电脑频谱 | 合成律动兜底；HID 控制不受影响 |
| 常亮耗电/烧屏 | 动效长时间运行 | 30fps、低透明度、低亮度降级、极暗关闭 |
| 视觉噪音 | 频谱太密/太亮会透过玻璃抢数字 | 24–32 段、低透明度、背景层峰值 ≤20% |

---

## 8. 参考

- Android `Visualizer`：<https://developer.android.com/reference/android/media/audiofx/Visualizer>
- `AudioPlaybackCapture`：<https://developer.android.com/media/platform/av-capture>
- Nier Visualizer：<https://github.com/bogerchan/Nier-Visualizer>
- hannesa2/audio-visualizer：<https://github.com/hannesa2/audio-visualizer>
- nekocode/MusicVisualization：<https://github.com/nekocode/MusicVisualization>
- WaveInApp：<https://github.com/Cleveroad/WaveInApp>
- gautamchibde/android-audio-visualizer：<https://github.com/gautamchibde/android-audio-visualizer>
- NextVisualizer / N-Zik：<https://github.com/N-Zik-Group/N-Zik>
- audioMotion-analyzer：<https://audiomotion.dev/>
- Compose AudioWaveform：<https://github.com/thedroiddiv/compose-audiowaveform>
- 当前可交互设计稿：<design/index.html>
- Android 实现：[../flipclock-android](../flipclock-android/README.md)（全屏极光，默认开启）
