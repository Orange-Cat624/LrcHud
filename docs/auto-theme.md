# 24 小时自动色带主题（0.16.0）

自动外观不再跟随系统深浅色，而是**按系统本地时间进入七段色带之一**。它只有颜色：主界面是一条柔和的三色对角渐变加一层同色系光晕和细圆环，没有角色、插画或场景图案。

白昼 / 夜间手动主题保持原来的固定配色。主界面的太阳 / 月亮按钮仍然是在「白昼 / 夜间」间切换；要恢复自动，进入设置 →「应用外观」选择「自动」。

## 时段

分钟边界属于后一个时段，例如 `05:00` 属于清晨。

| 时段 | 名称 | 明暗 | 渐变：左上 → 中间 → 右下 | 强调色 / 强强调 | 光晕 |
|---|---|---|---|---|---|
| 00:00–05:00 | 凌晨 | 深色 | `#10142F → #1A1D3F → #242046` | `#E9AD79` / `#F0B17C` | `#8D78CD` |
| 05:00–08:00 | 清晨 | 浅色 | `#B8C4F0 → #E7D2E8 → #FFE4C5` | `#80394F` / `#6E2C42` | `#FFF2D8` |
| 08:00–12:00 | 上午 | 浅色 | `#FFF3D4 → #FCE5BE → #DDEDE3` | `#995127` / `#884620` | `#FFF9E4` |
| 12:00–13:00 | 正午 | 浅色 | `#FFEDCC → #FAD8BE → #DBE8DD` | `#9A3F25` / `#83321E` | `#FFF3D0` |
| 13:00–18:00 | 午后 | 浅色 | `#FCEBCB → #F3D7C6 → #DCD1EB` | `#8C3F5A` / `#79344D` | `#FFE5C5` |
| 18:00–20:00 | 傍晚 | 浅色 | `#F5C79F → #EDB6A5 → #D9BFDF` | `#82333E` / `#712935` | `#FFD6AC` |
| 20:00–24:00 | 夜晚 | 深色 | `#3C2E65 → #29214B → #17152F` | `#F0B17C` / `#FFD09A` | `#A38CD6` |

- 深色带沿用深色底色的正文；浅色带正文仍为深梅色 `#2B1C33`。
- 为适应彩色背景，自动浅色带的次要文字略加深为 `#5B485F`（`faint` `#705C79`），深色带为 `#D3C5E5`（`faint` `#B6A4C8`）。
- 状态栏 / 导航栏图标和当前使用的手动主题一样，在凌晨与夜晚为浅色、其余时段为深色。

## 代码

- `ui/theme/TimeOfDayTheme.kt`
  - `TimeBand`：七个时段、各自的渐变色、光晕、强调色和深浅标记。
  - `TimeBand` 使用半开区间；`TimeOfDayTheme.bandAt(minuteOfDay)` 对任意分钟取模，负数和 `1440` 自动绕回。
  - `TimeOfDayTheme.minuteOfDay(LocalTime)` 用于测试和读取本地时间。
- `ui/theme/Theme.kt`
  - `LrcHudTheme` 在 `AUTO` 时读取当前分钟，选 `TimeBand` 并生成 `LrcHudPalette`（原固定调色板不动）。
  - `rememberMinuteOfDay()` 对齐到下个整分钟更新，因此跨时段无需重启 Activity。
  - `autoColorScheme()` 把次级页面的 `background` / `surface` 也换成当段中间色；主界面则由 `LrcBackdrop` 画完整渐变。
  - 传入 `darkThemeOverride` 时（预览用）不套用自动色带。
- `ui/preview/LrcPreviewScreen.kt`
  - 自动调色板的 `timeBackdrop` 非空时，`LrcBackdrop` 画「三色对角渐变 → 同色光晕 → 三条 1dp 细圆环」。手动白昼 / 夜间仍走各自原来的路径。
- `ui/overlay/OverlaySettingsScreen.kt`
  - 设置页「应用外观」的说明文字同步为按系统时间七段色带。

## 验证（2026-12-18）

- `testDebugUnitTest`：**78 个 JVM 单元测试通过**。新增 `TimeOfDayThemeTest` 5 个（七个边界、边界前一分钟、明暗标记、跨午夜取模、本地时间换算），更新 `ThemeModeTest` 3 个（自动按时段、手动白昼 / 夜间覆盖自动）。
- `lintDebug`：0 error，仍为 36 warning / 9 hint（与 0.15.0 相同的告警集合，本轮没有新增）。
- `assembleRelease`：成功；apksigner 验证通过，v2，RSA 4096，证书 SHA-256 `75c2eac6b13db063532a30132fc72363ed596d646a18438e12280e4ab8d26622`，与 0.15.0 相同。
- 0.16.0 正式包（versionCode 26，非 debuggable）已覆盖安装到 iQOO Neo10，数据保留。`D:\LrcHud-keys\lrchud-0.16.0-release.apk`，9,369,118 bytes，SHA-256 `41FE686F06DF128D815D41CDB87169895FFA90FCC39E908F7E910FEAF6381ADB`。
- 真机验证：从设置页将主题从「白昼」切到「自动」，立即显示当段的正午暖桃渐变；通过临时切换时区分别渲染并检查了凌晨 / 清晨 / 上午 / 正午 / 午后 / 傍晚 / 夜晚七段的配色与文字对比。未改系统绝对时间；每次临时时区切换后都已恢复 `Asia/Shanghai`，`auto_time_zone` 为 1。保持 Activity 运行并临时切到 `Pacific/Kiritimati`（18:40）后等待下一分钟，界面自动从正午切到傍晚，证明整分钟刷新不需要重启。测试结束时手机回到 `Asia/Shanghai`、主题为自动。
- 色值可读性检查：自动浅色带的正文对比度均高于 8.9:1；`muted` ≥ 4.67:1，`accent` ≥ 4.66:1（按 WCAG 相对亮度计算）。`faint`（禁用 / 极次要文字）仍遵循原应用的低强调设计。

## 已舍弃的方向

小猫角色与七幕场景图稿已经删除，不进入 0.16.0 的功能、资源或代码。现有「呼噜波 · 余晖」桌面图标与旧版 UI 中已有的品牌小图保持原样。
