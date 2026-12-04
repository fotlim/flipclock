# 磨砂玻璃 + MIUIX 风格落地规范

> 目标：在 Material You 主屏上叠一层“HyperOS 柔光玻璃”质感，让时钟、媒体卡、抽屉、设置页、弹层、按钮共用同一套材质与圆角语言。
>
> 参考：[MIUIX Compose 组件库](https://github.com/compose-miuix-ui/miuix)、[HyperLight 柔光玻璃参数](https://github.com/KiminonawaResa/HyperLight)、HyperOS 主题的玻璃质感描述。
>
> 可交互设计稿：[design/index.html](<design/index.html>)

---

## 1. 三层材质体系

| 层 | 用途 | 材质 | 圆角 | 边框 |
|---|---|---|---|---|
| **Glass-A（主卡）** | 时钟卡、媒体卡 | 动态色容器 62–76% 不透明 + 顶部白色高光渐变 + 30px 模糊 | 64px | 1px `rgba(255,255,255,.13–.15)` |
| **Glass-B（面板块）** | 设置卡片、抽屉 | 白色 7–10% → 3% 渐变 + 30px 模糊 + 饱和 145% | 28px | 1px `rgba(255,255,255,.12)` |
| **Glass-C（浮层）** | 配对弹层、Toast、电量胶囊 | 白色 9% → 2% + 38px 模糊 + 饱和 145% | 36px / 胶囊 | 1px `rgba(255,255,255,.14)` |

**统一细节：**

- 内侧顶部高光：`inset 0 1px 0 rgba(255,255,255,.13–.18)`，模拟玻璃上缘反光。
- 外投影：主卡 `0 22px 55px rgba(0,0,0,.3)`；面板块 `0 18px 50px rgba(0,0,0,.28)`。
- 不使用纯黑阴影堆叠，避免“塑料感”。
- 所有玻璃容器都必须有 1px 亮边，否则在纯黑背景上会消失。

---

## 2. 颜色与动态色

- 玻璃层不固定色值，全部基于 Material You tonal palette：
  - 时钟卡：`primaryContainer` / `tertiaryContainer`，透明度 0.74–0.76；
  - 媒体卡、设置卡：`surfaceHigh`，透明度 0.62；
  - 抽屉：`surfaceLow`，透明度 0.78。
- 动态色切换时，玻璃底色、边框高光、动效颜色同步变化（已实现：CSS 变量 `--primary-container-rgb` 等）。
- 新增 **Hyper** 主题：`#6cb8ff` 蓝 + `#ffb26b` 暖橙，最接近 HyperOS 默认观感。

---

## 3. 组件规范

### 3.1 按钮

统一为 `.btn` 基类，三种变体，尺寸三档：

| 变体 | 用途 | 样式 |
|---|---|---|
| `btn-filled` | 主操作（配对、播放） | `primary` 实底 + 柔和外发光 |
| `btn-tonal` | 次操作（设置、重新连接） | 白色 7.5% + 18px 模糊 + 亮边 |
| `btn-text` | 取消、轻操作 | 透明底 + `primary` 文字 |

- 尺寸：标准 52px 高、`btn-sm` 40px、`btn-icon` 52×52 圆形、`btn-icon.btn-sm` 40×40。
- 圆角：全胶囊 `999px`（MIUIX 风格）。
- 状态：hover 提亮，active 缩到 0.97。
- 所有可点区域 ≥ 40px，主操作 ≥ 52px。

### 3.2 设置页

- 顶部统一栏：返回圆钮 + 标题 + 副标题 + 右侧「完成」。
- **Hero 卡**：显示设备名、连接状态、电量/时间/动效三个指标、重新连接按钮。
- 三列自适应：≥1700px 三列，1100–1700px 两列，<1100px 单列。
- 分组标题带图标胶囊（24×24 圆角方块），统一 13px 大写字距。
- 行高 52px，分隔线 `rgba(255,255,255,.065)`，最后一行无线。
- 滑杆、开关、分段控件、主题色板全部复用同一套样式。

### 3.3 抽屉

- 右侧 700px、28px 左圆角、`surfaceLow` 78% + 36px 模糊。
- 头部：标题 + 副标题 + 40px 圆形关闭钮。
- 内容顺序：曲目 → 进度 → 音量 → 显示（亮度/常亮/自动变暗/防烧屏）→ 播放器 → 操作。
- 底部按钮：`btn-filled` 占满剩余宽度，`btn-tonal` 固定宽度。

### 3.4 弹层

- 遮罩 `rgba(0,0,0,.45)` + 10px 模糊。
- 面板：900px 宽、36px 圆角、Glass-C 材质、顶部拖拽条。
- 操作区右对齐：`btn-text` 取消 + `btn-filled` 主操作。

---

## 4. 与 Material You 的关系

| 维度 | Material You | MIUIX / HyperOS | 本方案 |
|---|---|---|---|
| 基础色 | 动态色 tonal palette | 蓝橙冷暖对比 | 保留动态色，新增 Hyper 主题 |
| 圆角 | 20–28dp | 更大、更连续 | 主卡 64px、面板 28px |
| 材质 | tonal surface | 柔光玻璃 | 玻璃 + 动态色底 |
| 按钮 | 全胶囊 | 全胶囊 | 全胶囊，统一 `.btn` |
| 阴影 | 轻 tonal elevation | 内高光 + 柔和外投影 | 内高光为主，外投影为辅 |
| 图标 | Material Symbols | 线性圆角图标 | 24px 线性，统一 `fill` |

**结论：Material You 提供色彩系统与无障碍，MIUIX 提供材质与圆角语言。** 两者不冲突，玻璃层只是给 tonal 容器加高光、模糊和亮边。

---

## 5. 性能与兼容

| 项 | 做法 |
|---|---|
| 模糊成本 | 静态玻璃层只渲染一次；滚动/动画不重算 backdrop |
| 低端机降级 | 检测 `Build.VERSION.SDK_INT < 31` 或低端 GPU 时，关闭 `backdrop-filter`，改用半透明纯色 |
| 低亮度 | 玻璃透明度不变，但降低高光强度，避免夜间刺眼 |
| 烧屏 | 玻璃层不参与像素偏移；只有内容层偏移 |
| 功耗 | 模糊层数量控制在 6–8 个，动态频谱 30fps |

**Android 实现建议：**

- Compose 里用 `Modifier.blur()` 或 `RenderEffect`（API 31+）；低版本用半透明 `Surface` 兜底。
- 玻璃卡片封装为 `GlassSurface` Composable，参数：`tint`、`blurRadius`、`borderAlpha`、`highlightAlpha`、`shape`。
- 按钮封装为 `FlipButton(variant, size)`，禁止在页面里直接写 `Button` 样式。

---

## 6. 设计稿状态

已更新：

- 主屏：玻璃时钟卡 + 玻璃媒体卡 + 玻璃电量胶囊 + 全屏极光背景（不占前台）。
- 抽屉：玻璃面板 + 统一按钮。
- 设置：Hero 卡 + 三列自适应 + 玻璃分组卡 + 统一按钮。
- 配对弹层：玻璃面板 + 统一按钮。
- 新增 Hyper 主题色板。
- Android MVP 已按主屏版式实现（Compose，minSdk 28）：[代码](../flipclock-android/README.md) · [APK 主屏](../flipclock-android/screenshots/app-main-release.png)。当前设置用右侧单列侧栏，玻璃以半透明渐变 + 描边模拟，未做真实背景模糊。

截图：

- [主屏](<design/screen-main.png>)
- [主屏 · Hyper](<design/screen-main-hyper.png>)
- [抽屉](<design/screen-drawer.png>)
- [设置](<design/screen-settings.png>)

后续可加：

- 玻璃强度三档（柔和/标准/通透）实际联动。
- 深浅两套玻璃参数（夜间更暗、更弱高光）。
- 圆角连续性（squircle）——MIUIX 的 squircle 更接近 HyperOS，可在 Compose 里用 `RoundedPolygon` 或 MIUIX 的 squircle 模块。
