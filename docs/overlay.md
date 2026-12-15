# 悬浮字幕实现说明

悬浮字幕由 `OverlayService` 提供，入口在字幕预览页的“显示悬浮字幕”按钮。

## 启动流程

1. 用户点击“显示悬浮字幕”。
2. 应用检查“显示在其他应用上层”和“通知使用权”；缺少权限时会打开对应的系统设置页。
3. Android 13 及以上会请求通知权限。即使拒绝通知权限，悬浮字幕仍会启动，但通知栏不显示停止入口。
4. 应用把当前 LRC 的已解码 UTF-8 文本保存到私有文件 `filesDir/overlay.lrc`。
5. 应用启动前台服务 `OverlayService`。

## 媒体会话监听

`DlsiteSessionTracker` 使用以下机制跟踪 DLsite Sound：

- `MediaSessionManager.addOnActiveSessionsChangedListener` 监听活动会话变化；
- 只选择包名 `jp.co.eisys.dlsitesound` 的会话；
- 通过 `MediaController.Callback` 接收播放状态和元数据变化；
- 每秒调用一次 `refresh()`，作为部分设备丢失或延迟回调时的安全补丁。

服务同时注册一个 50 ms 的界面时钟。它使用 `PlaybackPositionCalculator`，根据最近一次 `PlaybackState` 的基准位置、更新时刻和播放速度推算当前进度，再交给 `LrcSynchronizer` 找到当前字幕行。

这样字幕行切换可以发生在媒体会话自己的状态更新之间，而不必依赖高频轮询。

## 前台服务与悬浮窗

- 服务使用 Android 的 `specialUse` 前台服务类型，并声明了对应权限和说明。
- 前台服务通知提供“停止”按钮。
- 悬浮窗使用 `TYPE_APPLICATION_OVERLAY`，初始位置在屏幕高度约 72% 处，水平居中。
- 窗口可拖动；拖动范围会限制在屏幕内。
- 当前字幕为空、没有可显示的视频会话或未到第一句时，悬浮窗隐藏。

## 当前限制

- 字号固定为 18sp，最多显示 4 行，尚未提供设置界面。
- 尚未实现点击穿透开关和悬浮窗位置记忆。
- 更换 LRC 文件后，需要重新点击“显示悬浮字幕”以把新字幕写入悬浮窗。
- 尚未处理屏幕旋转后悬浮窗位置的重置和复杂的多窗口/分屏场景。
- 悬浮窗的视觉效果仍然是基础版本，后续再做样式和交互优化。
