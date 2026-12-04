# FlipClock 审查与修复闭环（2026-12-04）

审查方式：3 个只读子代理，分别用 `evidence/logic/selfheal/preaction/local` 与 `human/aesthetic/detail` 镜头审查 Android 核心、UI、Windows 助手。原始报告：

- [ANDROID-CORE.md](ANDROID-CORE.md)
- [UI-UX.md](UI-UX.md)
- [WINDOWS-HELPER.md](WINDOWS-HELPER.md)

本次没有修改 Downloads 下的提示词文档；只把其中的检查方法用于本项目。

## 已修

| 来源 | 问题 | 修复 |
|---|---|---|
| helper P0 | 未认证连接可直接发 command、读 state | 非 `hello` 消息一律 `auth required` 并断开；实测通过 |
| helper P1 | 同 AUMID 新会话不重订阅；SelectSession 并发 | 改用 `ReferenceEquals`；`_session` 加锁，Refresh/命令取本地快照 |
| helper P1 | 端口非法/端口占用导致 WinExe 静默退出 | Config 校验 1..65535；TrayApp 捕获启动异常并弹托盘提示 |
| helper P1 | seek 未加回 timeline StartTime | 命令加 `_timelineStartMs` 后再转 100ns |
| helper P1 | 托盘把未认证 TCP 连接算作“已连接” | 改为只统计认证客户端 |
| core P0 | 助手端口 99999 导致 URL 异常崩溃 | 端口限 1..65535，`newWebSocket` 包 runCatching |
| core P1 | 旧 socket 回调清空新连接 | generation 守卫，旧回调不再改状态 |
| core P1 | HID 超时把 `registerApp()==true` 谎报为已注册 | 超时只尝试下一 SDP；`appRegistered` 只由系统回调/连接置位 |
| core P1 | HID false 回调在后台反复重试 | 记录 `disposed`，非前台时停止重试并提示 |
| core P1 | 通知监听 `lateinit` 可能未初始化 | 改为 lazy 获取 MediaSessionManager |
| core P1 | 自动进入默认 true，首启无通知权限也起 FGS | 默认 false；在设置里手动开启时才申请通知权限 |
| core P1 | HID 已连接却显示手机曲目，按键却控制电脑 | HID 无助手时显示“电脑媒体 / 由 HID 媒体键控制”，不再显示手机曲目 |
| UI P0 | 竖屏播放键被纵向压成椭圆 | 自绘 22dp 进度条释放 44dp Slider 高度；竖屏媒体卡最小 226dp |
| UI P0 | 助手弹窗键盘遮挡、不可滚 | `imePadding()` + 垂直滚动 |
| UI P1 | 横屏 6–9sp 小字不可读 | 歌名/歌手/状态/时间设可读下限 |
| UI P1 | 设置里 Windows 助手在 HID 之后、要滚很久 | PcBlock 提到 HidBlock 之前 |

## 已验证

- `assembleDebug`、`assembleRelease` 均通过；release 已重新签名。
- helper Release 构建通过；WS 未认证命令实测被拒，正确 token 仍返回 welcome/state。
- 模拟器竖屏截图：播放键已恢复正圆，控件完整；横屏截图：22dp 进度条、按钮不再被圆角裁切。
- 模拟器通过 `10.0.2.2:47823` 连接助手，媒体卡显示“Windows 助手”。

## 仍未解决 / 需真机

- HID 在 MIUI/HyperOS 的真实配对仍未复测；蓝牙连上不等于助手连上。
- 真机同 Wi‑Fi 的助手连接、PC 歌名/封面、命令闭环仍需手机在线验证。
- 设置 3 列滚动区仍有底部硬切；2 列布局没有新截图。
- ClockCard 数字 sx/sy 独立缩放，仍可能非等比；Play 通知使用权/明文 WS 的政策风险未拆 flavor。
- 助手仍是 6 位 token + 明文局域网；已拒绝未认证命令，但未做失败限速/Origin 白名单。
