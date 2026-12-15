# 项目状态与交接

> 更新于 2026-12-15。会话上下文被压缩或换人接手时，先读这份文档，再看 [README](../README.md) 和 [overlay.md](overlay.md)。
>
> 当前进行中的界面/字幕/体验更新见 [ui-refresh.md](ui-refresh.md)。该批次完成前，正式签名 APK 仍是更新前的构建，不要当作最新版本发布。

## 基本信息

- 应用：幕读（LrcHud），包名 `io.github.orangecat624.lrchud`
- 仓库：<https://github.com/Orange-Cat624/LrcHud>
- 当前版本：0.9.0（versionCode 9）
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
- 悬浮设置：字号（默认 18 sp，14–30 sp）、点击穿透、位置记忆；设置可即时生效；
- 权限与后台运行页面：检查悬浮窗、通知使用权、通知权限和电池优化，并可跳转到对应系统设置；
- 通知使用权被撤销后隐藏悬浮窗，恢复后自动重建 MediaSession 会话监听；
- 屏幕旋转适配：每秒检查显示尺寸，按比例调整悬浮窗位置、限制在屏幕内并更新文本最大宽度；
- 更换 LRC 时自动通知运行中的悬浮服务重新加载字幕文件；
- 发布签名配置与正式签名的 release APK 构建。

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
- 权限页能正确显示四项权限的状态；通过权限页实际撤销并重新授予了悬浮窗、通知使用权和通知权限，返回后状态均能自动刷新；
- 通过权限页触发电池优化请求，允许后显示“已允许”；测试结束后已移除该白名单项；
- 在悬浮字幕运行中撤销通知使用权后，悬浮窗隐藏且服务保持前台运行；重新授予后自动恢复显示（测试中从 `SEC=693` 继续推进）；
- 在悬浮字幕运行时从 1260×2800 竖屏切到 2800×1260 横屏：悬浮窗 y 位置从 2016 缩放到 907，保持可见；幕读中已加载的 LRC 状态保留；悬浮字幕继续显示并推进（测试中显示 `SEC=805`）；
- 旋转回竖屏后悬浮窗 y 位置约为 2015；测试后已恢复 `accelerometer_rotation=1`、`user_rotation=0`。
- 悬浮字幕运行中把字幕文件从 `LrcHud-A.lrc` 切换到 `LrcHud-B.lrc` 后，没有再次点击“显示悬浮字幕”，悬浮窗自动从 `AAA=862` 切换为 `BBB=888`。
- 手动终止幕读进程后，在这台设备等待一段时间没有观察到悬浮服务自动重启。`OverlayService` 已返回 `START_STICKY`，但这台 OriginOS 设备没有自动拉起它。

权限页的手动设置流程、通知使用权恢复和屏幕旋转已经验证。分屏、进程被终止后的自动恢复和长时间运行还没有完整验证。

## 构建与测试

```powershell
$env:JAVA_HOME='D:\Android\Jdk17'
$env:ANDROID_HOME='D:\Android\Sdk'
$env:ANDROID_SDK_ROOT='D:\Android\Sdk'
.\gradlew.bat --console=plain --no-daemon testDebugUnitTest assembleDebug
```

- 当前 46 个 JVM 单元测试通过（新增 6 个悬浮窗几何测试）；
- `assembleRelease` 构建成功；`apksigner` 验证通过，证书为 RSA 4096、Subject 为 `CN=Orange-Cat624, OU=LrcHud, O=Orange-Cat624, C=CN`；
- 当前手机安装的是 debug 0.9.0；release APK 已生成但尚未替换安装；
- AGP 9.0.1、Gradle 9.1.0、Kotlin 2.3.20、compileSdk/targetSdk 36、minSdk 26；
- 应用没有申请 `INTERNET` 权限。

## 已知限制与下一步

未完成/未验证：

- 长时间运行稳定性，尤其是进程被系统终止后的恢复；
- 分屏、自由窗口和复杂多窗口场景；
- GitHub Release 发布，以及把手机切换为正式签名版本。

下一步建议按这个顺序做：

1. 完成界面与体验更新（主题和主界面已经完成；字幕 UI、教程、息屏退出进行中）；
2. 将手机切换到正式签名版本并重新授予权限；
3. 发布 GitHub Release；
4. 继续处理进程恢复、分屏等已知限制。

## 注意

- 仓库中不包含任何私人音频或 LRC 字幕；
- 测试用字幕请放在被 Git 忽略的目录或手机临时目录，测试后清理；
- 用户手机上的 ASMR 文件位置和内容不应写入仓库或公开日志；
- 测试期间如果临时修改了系统权限或电池优化白名单，结束后要恢复；
- 发布签名材料位于工程外的 `D:\LrcHud-keys`：
  - 密钥库：`lrchud-release.jks`
  - 密码备份：`CREDENTIALS.txt`
  - 一键备份压缩包：`lrchud-signing-backup.zip`
  - 已复制的 0.9.0 正式包：`lrchud-0.9.0-release.apk`
  - Gradle 本地签名配置：工程根目录的 `keystore.properties`（已被 Git 忽略）
  - 这些文件不能提交到仓库，也不能丢失；丢失后将无法给已发布的 APK 做同签名升级。
- 如果会话被自动压缩，代码、文档和 Git 提交仍然是可靠记录，不要依赖聊天记忆恢复细节。
