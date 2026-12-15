# LrcHud · 幕读

LrcHud 是一个开源的 Android 悬浮字幕应用。目标是在使用 DLsite Sound 收听音声作品时，自动跟随播放进度，在屏幕上显示 LRC 字幕。

> 项目处于早期开发阶段。LrcHud 是非官方项目，与 DLsite 没有任何关联。

## 当前进度

阶段 0（读取播放进度的可行性）已经完成验证。在 iQOO Neo10、OriginOS 6、Android 16 上，DLsite Sound 2.26.1 会向系统公开一个 active 的 MediaSession，其中包含：

- 播放状态（播放中、暂停）
- 当前播放位置
- 播放速度
- 媒体操作能力（包括拖动进度和调整倍速）

普通第三方应用在用户授予“通知使用权”后，也可以通过 `MediaSessionManager` 读取这些信息。暂停时位置停止、恢复后继续播放，这些状态变化也已经在应用内验证。详见 [docs/feasibility.md](docs/feasibility.md)。

当前 0.1.0 版本是一个“会话连接测试”页面。代码库中已经加入了 LRC 解析器和单元测试，但还没有接入界面和悬浮字幕。LRC 解析的支持范围见 [docs/lrc-format.md](docs/lrc-format.md)。

## 目标功能

- [x] 确认 DLsite Sound 公开 MediaSession（通过开发者调试通道）
- [x] 普通应用通过通知使用权读取 DLsite Sound 会话
- [x] LRC 解析器（时间戳、元数据、BOM、换行）
- [ ] 从手机导入 LRC 文件（含文件编码识别）
- [ ] 悬浮字幕窗口（可拖动、可调字号、点击穿透）
- [ ] 根据播放状态和位置自动切换字幕
- [ ] 正确处理暂停、继续、拖动进度和倍速变化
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

当前测试覆盖时间戳、多时间戳、小数位数、元数据、offset、BOM、不同换行符、无效行和排序稳定性。

## 安装到手机

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

## 当前版本的使用方法

1. 打开“幕读”。
2. 点击“打开通知使用权设置”，在系统设置里找到“幕读”并打开开关。
3. 打开 DLsite Sound 并播放一段音频。
4. 切回“幕读”，观察是否出现 DLsite Sound 的播放状态和位置。

## 权限与隐私

- 应用没有申请 `INTERNET` 权限。
- “通知使用权”用于通过 `MediaSessionManager` 读取媒体会话。应用不读取通知内容。
- 应用不会修改 DLsite Sound，也不会读取它的私有数据。

## 已知限制

- 自动同步依赖 DLsite Sound 继续公开 MediaSession。它更新版本后，这一行为可能变化。
- LRC 文件由用户自行提供。仓库中不包含任何音频、字幕或用户数据。
- LRC 解析器目前只处理已经解码的文本；GBK、Shift_JIS 等文件编码的自动识别会在文件导入界面实现。
- LRC 的 `offset` 标签会被解析并保存，但暂时不会自动应用到时间轴；具体应用方式会在同步引擎中实现。
- 目前仅在一台设备和一个 DLsite Sound 版本上验证过。
- 请只处理你合法拥有的音频和字幕，不要在仓库中提交受版权保护的内容。

## 开源协议

本项目使用 [GNU General Public License v3.0](LICENSE)（SPDX：`GPL-3.0-only`）。

仓库地址：<https://github.com/Orange-Cat624/LrcHud>
