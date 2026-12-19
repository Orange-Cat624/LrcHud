# 发布构建与签名

正式版 APK 需要一把固定的发布签名密钥。调试版和正式版签名不同，所以正式版不能直接覆盖安装调试版。

## 本地签名配置

仓库根目录需要一个 `keystore.properties` 文件（已被 `.gitignore` 忽略）：

```properties
storeFile=D:/path/to/lrchud-release.jks
storePassword=your-keystore-password
keyAlias=lrchud
keyPassword=your-key-password
```

`app/build.gradle.kts` 会在文件存在时创建 `release` 签名配置；没有该文件时，`assembleRelease` 仍然可以构建，但输出是未签名 APK。

## 生成新的签名密钥

如果还没有密钥，可以使用 JDK 自带的 `keytool`：

```powershell
keytool -genkeypair -v `
  -keystore lrchud-release.jks `
  -storetype PKCS12 `
  -alias lrchud `
  -keyalg RSA -keysize 4096 -validity 10000 `
  -dname "CN=YourName, OU=LrcHud, O=YourName, C=CN"
```

请使用足够强的密码，并把密钥库和密码备份到工程目录之外的安全位置。丢失密钥或密码后，已有正式版用户将无法升级到同一签名的后续版本。

不要提交 `*.jks`、`*.keystore`、`keystore.properties` 或任何密码文件。

## 构建与验证

```powershell
.\gradlew.bat assembleRelease
```

输出：

`app/build/outputs/apk/release/app-release.apk`

验证签名：

```powershell
apksigner verify --print-certs app\build\outputs\apk\release\app-release.apk
```

## 切换安装

当前手机如果安装的是调试版，需要先卸载调试版，再安装正式版。卸载会清除应用数据、通知使用权、悬浮窗权限和通知权限，需要重新授权。

```powershell
adb uninstall io.github.orangecat624.lrchud
adb install app\build\outputs\apk\release\app-release.apk
```

## 当前开发机

- 密钥库：`D:\LrcHud-keys\lrchud-release.jks`
- 密码和别名备份：`D:\LrcHud-keys\CREDENTIALS.txt`
- 可复制的备份压缩包：`D:\LrcHud-keys\lrchud-signing-backup.zip`
- 已复制的正式包：`D:\LrcHud-keys\lrchud-1.20.1-release.apk`（**17,677,886 bytes**，SHA-256 `9698695F5637FB539DEE6C90182FFEEFE5A544D7AD6D1FE2C73BD943D68F0CA0`，已正式发布）。27个历史正式 APK（0.9.0 至1.20.0）已整理到 `D:\LrcHud-keys\archive`，根目录只保留最新候选与签名材料；`D:\LrcHud-keys\SHA256SUMS.txt` 覆盖28个APK。历史图标稿归档为 `D:\LrcHud-keys\archive\design-history\icon-concepts-2026-12-18.zip`。
- 本地 Gradle 签名配置：仓库根目录的 `keystore.properties`
- 当前手机只安装正式版 1.20.1（versionCode 37，同签名覆盖 1.20.0 安装，数据与权限保留；用于录屏的 `.qa` 测试包已卸载）。悬浮字幕为 0.18.0 重做的深色雾面玻璃、16 色与 7 种字体，见 [overlay.md](overlay.md)；0.19.0 重做六页使用教程并更新功能说明，1.20.0 完成稳定性修复、产物整理、兼容性检测、窄屏适配和紫色耳机配色，1.20.1 新增完整封面预览并修复提示条与片头、环境音空档、章节切换时的字幕显示，均见各版本发布说明；0.18.1–0.18.3 修正连接测试的确认/重置、移除异常的更新年龄诊断，并让主入口复用任务，见 [status.md](status.md)。应用体积因内嵌 OFL 霞鹜文楷约 17.6 MB。

## 从 debug 切到正式版时保留数据（0.15.0 已用）

直接 `adb install -r` 正式版会因签名不同被拒绝；`pm uninstall -k` 保留数据后也仍报 `INSTALL_FAILED_UPDATE_INCOMPATIBLE`。先切到官方正式包后，本次通过同签名的临时可调试包恢复了数据，步骤：

1. debug 版仍在时，用 `adb exec-out run-as io.github.orangecat624.lrchud tar -cf - files shared_prefs > lrchud-phone-data-backup.tar` 把数据备份到本地；
2. 彻底卸载 debug 版，安装官方正式 APK（此时按系统预期是全新数据）；确认系统应用信息显示正式签名版本；
3. **临时的恢复步骤**：在 release 构建类型加 `isDebuggable = true`，用**同一把正式发布密钥**构建同 versionCode 的过渡包，`adb install -r -d` 覆盖官方包；
4. `adb push` 备份到 `/data/local/tmp/`，用 `adb shell run-as <包名> tar -xf <备份>` 写回应用私有目录；
5. 去掉 `isDebuggable` 后重建（或使用已留存的官方正式 APK），`adb install -r -d` 覆盖回**非调试包**；数据随同签名更新保留；
6. 重新设置：`adb shell appops set io.github.orangecat624.lrchud SYSTEM_ALERT_WINDOW allow`、`adb shell pm grant io.github.orangecat624.lrchud android.permission.POST_NOTIFICATIONS`；通知使用权监听在重装后仍在，可用 `adb shell settings get secure enabled_notification_listeners` 确认；
7. 验证：`dumpsys package` 显示 versionName 0.15.0、versionCode 25、`pkgFlags` 不含 `DEBUGGABLE`；作品页仍显示已恢复的 3 个作品。

备份：`D:\LrcHud-keys\archive\phone-data-backups\lrchud-0.14.3-phone-data-backup.tar`（SHA-256 `A5293F2077A2EF6370EAC467A60390F0768B8B3334B43FC6CE22704CACE2C7D4`）。此备份和临时调试过渡包不放进仓库。

## 面向用户的文案

- README 只保留产品定位、已实现功能、下载安装、使用注意事项、隐私、限制和相关项目；不写开发阶段、版本进展、未来目标、界面制作过程或内部实现。
- GitHub Release 标题只写版本号，例如 `v1.20.0`，不要附加宣传式副标题。
- 每个版本的 Release 只介绍该版本新增的功能、改进和修复的问题，不重复上一版本已有的功能，也不写测试次数、验证流水或发布前整理过程。
- Release 必须附正式版安装包、适用系统、文件大小和 SHA-256；详细兼容范围可链接 `docs/compatibility.md`。
