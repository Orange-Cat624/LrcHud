# 应用图标源文件

桌面图标使用用户提供的“橘猫听歌入睡”插画。0.10.4 起保留了原图，修正自适应图标的安全区和边角裁切；0.10.5 去掉了左耳罩下多出来的螺旋耳机线。

![原橘猫耳机图标 · 0.10.5 圆形遮罩预览](orange-cat-icon-safe-preview.png)

## 原始素材

- [`orange-cat-icon.svg`](orange-cat-icon.svg)：用户提供的圆角方形版本，1024 × 1024。
- [`orange-cat-icon-square.svg`](orange-cat-icon-square.svg)：用户提供的满版方形版本，1024 × 1024。

这两份文件未改动，作为原图存档。

## 安全区适配版

- [`orange-cat-icon-safe.svg`](orange-cat-icon-safe.svg)：108 dp 画布的母版，包含满版奶油色渐变背景和修正后的插画。
- [`orange-cat-icon-safe-foreground.svg`](orange-cat-icon-safe-foreground.svg)：透明背景的前景层，用作 Android 自适应图标前景。

修正内容：

- 原图前景按 84 dp 摆进 108 dp 图层，超出 Android 自适应图标中央直径 66 dp（半径 33 dp）的安全圆，圆形或超椭圆遮罩会裁掉边角。
- 0.10.4 把原图主体以 `(512, 512)` 为中心等比缩为 66 dp 并居中；0.10.5 去掉左耳罩下卷成螺旋的耳机线后，将主体放大到 69 dp，仍完整位于安全圆内。
- 原图左上角的 Zzz、右上角的音符和左耳罩下垂的螺旋线已移除：前两者完全位于安全圆之外，后者是看起来多余的悬浮线条。橘猫、青绿色耳机、暖色渐变背景、暖色光晕、同心唱片纹和五官保留。
- 前景中所有可识别元素都在安全圆内：1080 px 前景渲染逐像素检查，最大 alpha 半径为 32.33 dp，小于安全半径 33 dp。背景由 `drawable/ic_launcher_background.xml` 的奶油色渐变铺满整个 108 dp 图层，启动器可以正常裁成各种形状。
- 与原始 0.10.1 版相比，猫头等主体略小，这是让它完整落在 66 dp 安全圆内所必需的。

0.10.3 曾短暂换成另一版《月夜听眠》几何橘猫图标，用户反馈后已撤回；当前桌面图标仍基于用户原来的橘猫耳机插画（0.10.5 精简版）。

## 生成的 Android 资源

- `app/src/main/res/drawable-*/ic_launcher_foreground.png`：自适应前景，108 dp 画布，`mdpi` 108 px、`hdpi` 162 px、`xhdpi` 216 px、`xxhdpi` 324 px、`xxxhdpi` 432 px。
- `app/src/main/res/drawable/ic_launcher_background.xml`：奶油色线性渐变背景层（与 0.10.1 原版相同）。
- `app/src/main/res/mipmap-*/ic_launcher.webp`、`ic_launcher_round.webp`：旧系统的兼容位图，`mdpi` 48 px、`hdpi` 72 px、`xhdpi` 96 px、`xxhdpi` 144 px、`xxxhdpi` 192 px。从修正版母版取中央 `viewBox="18 18 72 72"` 的 72 dp 区域，分别加圆角方形（圆角约边长 23%）和圆形透明蒙版后导出。
- `app/src/main/res/mipmap-anydpi-v26/ic_launcher*.xml`：Android 8+ 的自适应图标定义。
- 没有 `<monochrome>` 单色主题图层；系统主题图标不会为这枚彩色插画自动换色。
