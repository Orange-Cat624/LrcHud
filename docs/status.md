# 项目状态与交接

> 更新于 2026-12-15。会话上下文被压缩或换人接手时，先读这份文档，再看 [README](../README.md) 和 [overlay.md](overlay.md)。

## 基本信息

- 应用：幕读（LrcHud），包名 `io.github.orangecat624.lrchud`
- 仓库：<https://github.com/Orange-Cat624/LrcHud>
- 当前版本：0.5.0（versionCode 5）
- 开发工程路径：`D:\LrcHud`（不要在中文路径下作为主工程构建，JVM 单元测试会出问题）
- 测试设备：iQOO Neo10（V2425A），Android 16，OriginOS 6
- 目标播放器：DLsite Sound 2.26.1，包名 `jp.co.eisys.dlsitesound`
- 开源协议：GPL-3.0-only

## 已完成的功能

- MediaSession 可行性验证，以及普通应用通过“通知使用权”读取 DLsite Sound 播放状态；
- LRC 导入：系统文件选择器、编码识别（UTF-8、UTF-16、GB18030、Shift_JIS 等）、解析与预览；
- 同步引擎：时间戳、`offset`、额外提前量、播放位置到当前字幕行；
- 应用内实时同步预览（当前每 100 ms 查询一次媒体会话）；
- 悬浮字幕前台服务：MediaSession 回调、活动会话监听、每秒刷新、50 ms 界面时钟、位置外推；
- 悬浮窗：在其他应用上方显示、可拖动、暂停冻结、继续推进、通知栏停止；
- 悬浮设置：字号（默认 18 sp，14–30 sp）、点击穿透、位置记忆；设置可即时生效。

## 最近真机验证

使用临时生成的测试字幕和 DLsite Sound 音频验证过：

- 悬浮字幕显示在幕读页面和桌面上方；
- 播放中字幕随进度推进，暂停后保持、恢复后继续；
- 通过通知栏停止悬浮字幕；
- 字号从 18 sp 调到 29 sp 后即时生效；
- 点击穿透开启后窗口标记为不可触摸，无法拖动；
- 拖动后的位置在停止并重新启动悬浮字幕后恢复。
- 在 DLsite Sound 中 seek 到 09:11 后，悬浮字幕从 `SEC=701` 跳到 `SEC=551`；
- 把播放速度设为 1.75x，在约 5.03 秒内悬浮字幕从 `SEC=609` 推进到 `SEC=618`，与倍速一致。

测试通过 adb 授予了悬浮窗和通知权限。通过系统设置页手动授权、屏幕旋转、分屏和长时间运行还没有完整验证。

## 构建与测试

```powershell
$env:JAVA_HOME='D:\Android\Jdk17'
$env:ANDROID_HOME='D:\Android\Sdk'
$env:ANDROID_SDK_ROOT='D:\Android\Sdk'
.\gradlew.bat --console=plain --no-daemon testDebugUnitTest assembleDebug
```

- 当前 40 个 JVM 单元测试通过；
- AGP 9.0.1、Gradle 9.1.0、Kotlin 2.3.20、compileSdk/targetSdk 36、minSdk 26；
- 应用没有申请 `INTERNET` 权限。

## 已知限制与下一步

未完成/未验证：

- 权限引导页面、电池优化提示和长时间运行稳定性；
- 屏幕旋转、分屏、多窗口的位置与尺寸适配；
- 更换 LRC 后自动更新正在运行的悬浮窗（目前需要重新点击“显示悬浮字幕”）；
- 发布签名、正式版 APK 和 GitHub Release。

下一步建议按这个顺序做：

1. 做权限引导和电池优化提示；
2. 处理旋转/分屏；
3. 准备发布签名和安装包；
4. 最后再做界面美化。

## 注意

- 仓库中不包含任何私人音频或 LRC 字幕；
- 测试用字幕请放在被 Git 忽略的目录或手机临时目录，测试后清理；
- 用户手机上的 ASMR 文件位置和内容不应写入仓库或公开日志；
- 如果会话被自动压缩，代码、文档和 Git 提交仍然是可靠记录，不要依赖聊天记忆恢复细节。
