# LrcHud · 幕读

LrcHud 是一个开源的 Android 悬浮字幕应用。目标是在使用 DLsite Sound 收听音声作品时，自动跟随播放进度，在屏幕上显示 LRC 字幕。

> 项目处于早期开发阶段。LrcHud 是非官方项目，与 DLsite 没有任何关联。
>
> 项目当前状态、近期验证结果和后续计划见 [docs/status.md](docs/status.md)。

## 当前进度

阶段 0（读取播放进度的可行性）已经完成验证。在 iQOO Neo10、OriginOS 6、Android 16 上，DLsite Sound 2.26.1 会向系统公开一个 active 的 MediaSession，其中包含：

- 播放状态（播放中、暂停）
- 当前播放位置
- 播放速度
- 媒体操作能力（包括拖动进度和调整倍速）

普通第三方应用在用户授予“通知使用权”后，也可以通过 `MediaSessionManager` 读取这些信息。暂停时位置停止、恢复后继续播放，这些状态变化也已经在应用内验证。详见 [docs/feasibility.md](docs/feasibility.md)。

当前 0.5.0 版本可以选择手机里的 LRC 文件、预览解析结果，在应用内开启“实时同步”，并通过前台服务在其他应用上方显示悬浮字幕。悬浮字幕支持字号、点击穿透和位置记忆，已在 iQOO Neo10 / Android 16 真机上验证了显示、拖动、暂停与继续、拖动进度、倍速变化、通知栏停止、字号调整、点击穿透和位置记忆；实现细节和验证记录见 [docs/overlay.md](docs/overlay.md)。原来的“会话连接测试”页面保留在右上角。LRC 解析的支持范围见 [docs/lrc-format.md](docs/lrc-format.md)。

## 目标功能

- [x] 确认 DLsite Sound 公开 MediaSession（通过开发者调试通道）
- [x] 普通应用通过通知使用权读取 DLsite Sound 会话
- [x] LRC 解析器（时间戳、元数据、BOM、换行）
- [x] 从手机导入 LRC 文件（含文件编码识别）
- [x] LRC 字幕预览
- [x] 同步引擎（播放位置到当前字幕行）
- [x] 应用内实时同步预览
- [x] 悬浮字幕窗口（基础样式，可拖动）
- [x] 前台服务持续同步（MediaSession 回调 + 位置外推）
- [x] 根据播放状态和位置自动切换悬浮字幕
- [x] 悬浮字幕设置（字号、点击穿透、位置记忆）
- [x] 拖动进度和倍速变化的完整真机验证
- [ ] 权限引导、电池优化提示和长时间运行稳定性

## 环境要求

- Android 8.0（API 26）及以上
- Android SDK 36
- JDK 17

## 构建

在 Windows 上：

```powershell
.\gradlew.bat assembleDebug
```

生成的 APK 位于 `app/build/outputs/apk/debug/app-debug.apk`。

也可以直接用 Android Studio 打开仓库并运行。`local.properties` 由本机生成，不提交到 Git。

> Windows 上请把项目放在纯英文路径下（例如 `D:\LrcHud`）。工程位于中文路径时，Android 的 JVM 单元测试可能无法加载测试类。

## 运行测试

```powershell
.\gradlew.bat testDebugUnitTest
```

当前测试覆盖时间戳、多时间戳、小数位数、元数据、offset、BOM、不同换行符、无效行、排序稳定性，UTF-8、UTF-16、GB18030、Shift_JIS 的解码，播放位置外推，以及播放位置与当前字幕行的对应关系。

## 安装到手机

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

## 当前版本的使用方法

### 预览 LRC 字幕

1. 打开“幕读”。
2. 点击“选择 LRC 文件”，在系统文件选择器中选择一个 `.lrc` 文件。
3. 查看解析后的时间轴和字幕。列表上方会显示识别到的文件编码和字幕行数。

在部分手机的系统文件选择器里，“打开”按钮只是用其他应用预览文件；需要勾选文件后点“完成”才会交给幕读。

### 实时同步

1. 加载 LRC 文件后，打开“实时同步”开关。
2. 如果提示缺少权限，点击“打开通知使用权设置”，找到“幕读”并打开开关。
3. 在 DLsite Sound 中播放音频，再切回“幕读”。
4. 页面上方会显示当前字幕，列表中的当前行会高亮。

### 悬浮字幕

1. 加载 LRC 文件后，点击“显示悬浮字幕”。
2. 按提示授予“显示在其他应用上层”和“通知使用权”；Android 13 及以上还需要通知权限才能在通知栏看到停止按钮。
3. 打开 DLsite Sound 并播放音频。悬浮字幕会显示在播放器上方，可以按住字幕拖动位置。
4. 可以通过通知栏的“停止”按钮或幕读中的“停止”按钮关闭悬浮字幕。
5. 点击“悬浮设置”可以调整字号（14–30 sp）和点击穿透。开启点击穿透后悬浮窗不能拖动，触摸会直接交给下方应用；关闭后才能继续拖动。
6. 拖动后的悬浮窗位置会自动记住。

更换 LRC 文件后，需要重新点击“显示悬浮字幕”来更新悬浮窗使用的字幕。

### 连接测试

1. 点击右上角的“连接测试”。
2. 点击“打开通知使用权设置”，在系统设置里找到“幕读”并打开开关。
3. 打开 DLsite Sound 并播放一段音频，再切回“幕读”，观察是否出现播放状态和位置。

## 权限与隐私

- 应用没有申请 `INTERNET` 权限。
- “通知使用权”用于通过 `MediaSessionManager` 读取媒体会话。应用不读取通知内容。
- 应用不会修改 DLsite Sound，也不会读取它的私有数据。
- 应用通过 Android 的系统文件选择器读取 LRC 文件，只能访问用户主动选择的文件。
- “显示在其他应用上层”用于绘制悬浮字幕；“前台服务”和通知用于让字幕服务持续运行并提供停止入口。

## 已知限制

- 自动同步依赖 DLsite Sound 继续公开 MediaSession。它更新版本后，这一行为可能变化。
- LRC 文件由用户自行提供。仓库中不包含任何音频、字幕或用户数据。
- 应用内的实时同步目前每 100 ms 查询一次媒体会话；悬浮窗使用 MediaSession 回调和每秒刷新，并以 50 ms 间隔更新当前字幕行。
- 开启点击穿透后悬浮窗不能拖动，需要回到幕读的“悬浮设置”关闭后才能继续拖动。
- 屏幕旋转、分屏和复杂多窗口场景下，悬浮窗的位置和尺寸还没有做专门适配。
- 更换 LRC 文件后，需要重新点击“显示悬浮字幕”以更新悬浮窗。
- Android 13 及以上如果没有允许通知权限，悬浮字幕仍可通过幕读内的按钮停止，但通知栏不会显示停止入口。
- 文件编码识别在导入时自动进行；极短或极少见的编码文件可能识别失败。
- 目前仅在一台设备和一个 DLsite Sound 版本上验证过。
- 请只处理你合法拥有的音频和字幕，不要在仓库中提交受版权保护的内容。

## 第三方组件

- [juniversalchardet](https://github.com/albfernandez/juniversalchardet) 2.5.2：用于 GBK、Shift_JIS 等文件编码的检测。它采用 MPL-1.1、GPL-3.0、LGPL-3.0 三选一许可；本项目按 GPL-3.0 使用。详见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。

## 开源协议

本项目使用 [GNU General Public License v3.0](LICENSE)（SPDX：`GPL-3.0-only`）。

仓库地址：<https://github.com/Orange-Cat624/LrcHud>
