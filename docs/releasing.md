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
- 已复制的正式包：`D:\LrcHud-keys\lrchud-0.14.3-release.apk`（同目录还保留着 0.14.2、0.14.1、0.14.0、0.13.2、0.13.1、0.13.0、0.12.0、0.11.0、0.10.5、0.10.4、0.10.2、0.10.1、0.10.0 和 0.9.0 的正式包）
- 本地 Gradle 签名配置：仓库根目录的 `keystore.properties`
- 当前手机仍安装 debug 0.14.3；正式签名包已构建，尚未替换安装。
