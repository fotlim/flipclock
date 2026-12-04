# FlipClock · UI/UX 审查（横屏媒体卡 / 竖屏 / 设置 / 助手弹窗）

只读代码 + 截图比对，未改源码。镜头：human / aesthetic / detail / logic。
证据：〔码〕代码推断（dp 手算，主依据）〔模〕模拟器〔机〕真机。

**时效**：源码最后改于 15:05；最新主屏截图 14:26（ctrl7）、设置 15:00、弹窗 15:01–15:05，**全部早于源码** → 几何以〔码〕为准，截图只作上一版参照。真机仅 chip2/phone-final（1440×3200，11:04–11:08，旧构建；边距 0.05W 与现状一致，状态行仍是"手机媒体键"）；README:54 的《Eutopia》图不在仓库。README:11 把 3 列图标成"双列"（与 rel3col 同哈希）→ **2 列无截图**。

## P0

| # | 证据 | 问题 | 改法 |
|---|---|---|---|
| P0-1 | 〔机〕phone-final（1440×3200）播放键 145×99px 椭圆、左右键 100×100 正圆；〔码〕MediaCardPortrait.kt:77-89 | 只有播放键被纵向压掉 ≈32%，是 Column 溢出后 `Modifier.size()` 被父约束压扁的典型特征。预算：固定项 = 0.72h（pad .05×2 + 封面 .42h + 播放键 .20h）+ Slider 硬 44dp + 时间行 ≈14dp + 2dp，要 mediaH≥214dp，即 **H≥840dp 才不溢出**；fontScale>1 再吃掉 4–8dp。 | mediaH `max(0.255H, 214.dp)`；artSize 用 `weight` 而非 `.42h`；进度条自绘 20dp；播放键 `heightIn(min=38.dp)`。 |
| P0-2 | 〔码〕DockScreen.kt:523-557 | 弹窗无 `imePadding()`、text 区不可滚；标题+说明+3×56dp 框已占满 411dp 高横屏，IME（≈200dp）必压住"配对码/连接"；模拟器无软键盘，**待真机复测**。 | text 区 `.verticalScroll().imePadding()`；三字段压一行（IP 权重 2/端口 1/码 1）；说明 11sp×2 行。 |

## P1

| # | 证据 | 问题 | 改法 |
|---|---|---|---|
| P1-1 | 〔码〕MediaCard.kt:86-88 | 字级全按卡高算：h=323–369dp 时 artist 9.0–10.3sp、状态 6.6–7.6sp、时间 5.8–6.6sp（均 <11sp 可读线）；封面 `min(0.60w,0.30h)` 仅 97–111dp，封面→歌名→歌手→状态的层级撑不住。 | status/time `coerceIn(10f,12f)`、artist `(11f,14f)`、title `(16f,20f)`；artSize `min(0.62w,0.34h)`。 |
| P1-2 | 〔码〕MediaCard.kt:207-224 | **圆角裁切已消除**：prev 键左缘 14.1+4+25.5≈43.6dp > 圆角 24.2dp，底距 20.3dp。但 M3 `Slider` 容器硬 44dp（轨道上下各 20dp 压不动）+ spacer 0.014h/0.050h → 时间到轨道 25dp、轨道到按钮 38.5dp，间距失控且偏下。 | 自绘进度条（4dp 轨道+12dp 拇指，总高 22dp）；spacer 0.026h/0.014h；padTop/bottom 统一 0.040h（现 0.028/0.055 差 2 倍）。 |
| P1-3 | 〔码〕ClockCard.kt:119-120 | sx、sy 各自独立 → 非等比拉伸：2400×1080@160dpi 卡 760×928 时 sy/sx≈1.39（纵向拉长 39%），竖屏反向横拉；同字体随方向变字重。 | `k=min(sx,sy)` 后 `scale(k,k)`；竖屏 cardH 0.29H→0.27H。 |
| P1-4 | 〔模〕pc-settings.png 局部 | 滚动视口底硬切：第三列"蓝牙设置"被削半行、直接贴"完成"（已裁图确认）；三列各自 `verticalScroll`，滚动后列首基线不对齐。视口仅 ≈247dp（chrome ≈164dp：header 60+完成 40+版本 32+间距 32），PcBlock/HidBlock 要滚 ≈200dp 才见且无提示。 | 滚动列外包 Box + 上下 24dp 渐变遮罩、`contentPadding(bottom=12.dp)`；HID+Pc 合并"连接电脑"放第二列；完成改 header 文字按钮，回收 ≈72dp。 |
| P1-5 | 〔模〕pc-music.png；〔码〕DockScreen.kt:166-188 | 空标题时 `displayTitle` 落成"未在播放"，而 `displayHasSession = title != "未在播放"` 对空串为 true → 同屏显示"未在播放 / Windows 助手·已暂停"。 | `displayHasSession = pcState.title.isNotBlank()`；空标题时 status 用"待播放"、artist 置空。 |

## P2

- **列数配比**：DockScreen.kt:120 `>=820 -> 3` 偏激进（每列 ≈250dp、视口 ≈247dp、内容量 1:1.7:2.4）。建议 ≥1000dp 才 3 列，2 列按"外观｜连接"重排。
- **双主色**：连接（:557）与完成（:306）都是 `palette.primary` 全宽实心，主操作不明；完成改 tonal。
- **弹窗反馈**：点"连接"立即关窗（:561-567），无 loading/失败态，错误只在 PcBlock 的 11sp 灰字、要滚才见。
- **电量胶囊**：BatteryPill.kt:48-57 未充电也画 ⚡（仅变灰），字号 0.43h≈10.3sp；compact 下 pill 底 29dp 压卡片顶 27dp（DockScreen.kt:366-374）。
- **触控/文案/主题**：齿轮 24dp（:387）与 35dp（PortraitDock:76）<48dp；AdaptiveSettingsPanel.kt:769 仍写"HID、Windows 助手、通知监听下一阶段接入"（已实现）；Theme.kt:155-166 Mono 时分卡近同色难分辨。

## Top 5

1. **P0-1** 竖屏卡预算：唯一"控件变形"实证，改 3 个常量即可。
2. **P0-2** 弹窗 IME + 滚动：真机必现，1 修饰符 + 1 行布局。
3. **P1-2** 自绘 22dp 进度条：同修间距与 44dp 硬占位。
4. **P1-4** 设置视口：遮罩 + 回收 72dp + 连接块前移。
5. **P1-1** 字级下限：6–9sp 是最刺眼的信息不可读。