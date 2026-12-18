# 应用图标源文件

当前选定（2026-12-18）：**呼噜波 · 余晖（Purr Wave / Afterglow）**，由用户从多轮图标概念中选定。紫色耳机 + 橙色圆润短猫耳 + 由高到低、最后只剩一点的橙色呼噜波。耳罩不再有反光高光，只保留柔和的色调渐变。最终按用户反馈**回退掉硬直的等腰三角形重画**，恢复上一版约 36 px 高的圆润耳形作为底稿；再在该轮廓上只做两个轻微变换：以耳根中点为轴**向内旋 4°并等比缩至 0.90**，使耳朵更短、更收拢、不那么斜，同时保留原来的软曲线。

![当前图标母版预览](purr-wave-afterglow.png)

![实际前背景层合成的圆形与圆角方形预览](purr-wave-afterglow-adaptive-preview.png)

## 当前源文件

- [`purr-wave-afterglow.svg`](purr-wave-afterglow.svg)：512 × 512 母版。圆角方形底，橘紫分工，耳机/猫耳/呼噜波；猫耳是恢复后的上一版圆润轮廓，再向内旋 4°、等比缩放 0.90（绕耳根中点）。
- [`purr-wave-afterglow.png`](purr-wave-afterglow.png)：1024 × 1024 母版 PNG（透明圆角）。
- [`purr-wave-afterglow-adaptive-preview.png`](purr-wave-afterglow-adaptive-preview.png)：实际生成的自适应前背景层按圆形 / 圆角方形遮罩合成的预览（1000 × 520）。

颜色角色：灰紫渐变只属于耳机（从 `#D0BEF9` 到 `#7C6AC2`）；杏橘渐变只属于猫耳与呼噜波（从 `#FFD7AA` 到 `#CE8254`）；背景为 `#2D2144 → #11101D` 的暮色渐变，带极轻的冷紫 / 暖杏环境色。**没有镜面高光、描边或装饰光斑。**

## 生成的 Android 资源

- `app/src/main/res/drawable-*/ic_launcher_foreground.png`：透明自适应前景，108 dp 画布；`mdpi` 108 px、`hdpi` 162 px、`xhdpi` 216 px、`xxhdpi` 324 px、`xxxhdpi` 432 px。主体按 0.89 缩放后放入画布，1024 px 渲染逐像素检查最大 alpha 半径 **32.64 dp < 33 dp** 安全半径。
- `app/src/main/res/drawable-nodpi/ic_launcher_background.png`：1024 × 1024、满版不透明背景，保留暮色渐变与极轻的冷紫 / 暖杏色温。取代原来的奶油色 `drawable/ic_launcher_background.xml`。
- `app/src/main/res/drawable-*/ic_launcher_monochrome.png`：与前景同形的白色 alpha 单色层；五个密度分别为 108 / 162 / 216 / 324 / 432 px。
- `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`、`ic_launcher_round.xml`：Android 8+ 自适应图标，已加入 `<monochrome>` 主题图标层。
- `app/src/main/res/mipmap-*/ic_launcher.webp`、`ic_launcher_round.webp`：旧系统兼容位图；`mdpi` 48 px、`hdpi` 72 px、`xhdpi` 96 px、`xxhdpi` 144 px、`xxxhdpi` 192 px。方形版来自透明母版；圆形版叠加抗锯齿圆形蒙版。均带透明通道。

## 历史：用户提供的原橘猫耳机插画

以下文件保留为历史存档，**不再是当前桌面图标**：`orange-cat-icon.svg`（1024 圆角方形原图）、`orange-cat-icon-square.svg`（1024 满版原图）、`orange-cat-icon-safe.svg`、`orange-cat-icon-safe-foreground.svg`、`orange-cat-icon-safe-preview.png`。

该版本 0.10.1 采用用户提供的“橘猫听歌入睡”插画，0.10.4–0.10.5 修正安全区并移除耳罩下螺旋耳机线；0.10.3 曾短暂换成另一版几何橘猫后被撤回。现在这枚新的「呼噜波 · 余晖」是用户重新选定并完成圆耳调整的版本。


## 应用内品牌橘猫的耳机配色（2026-12-18，1.20.0 发布前）

桌面自适应图标和旧系统位图仍使用上面选定的「呼噜波 · 余晖」（紫色耳机），不变。主界面顶部和空/等待状态里沿用的橘猫插画 `app/src/main/res/drawable-nodpi/ic_brand_cat_large.png`（1024×1024）与 `ic_brand_cat.webp`（192×192）原先是青绿色耳机，按用户最后的发布前要求改为 **DLsite Sound 紫色**。

- 取色依据：从本机 DLsite Sound 2.26.2 的 launcher 图标（深紫底、白色 S 标）采样，底色约从 `#3F2161` 过渡到 `#221843`，色相约268°。猫耳机保留原画的明暗层次并适当提亮用于识别：仅替换耳机色相族，目标色相268°、饱和度按0.62/0.706缩放、亮度乘0.78（原青绿像素HSV色相集中在172°–176°）。
- 原始文件仍可从 git 历史与 `D:\LrcHud-keys\archive\design-history\brand-assets-before-purple-2026-12-18.zip` 找回。仅改耳机着色像素，橘猫脸、耳朵、背景圆盘、棕描边与 alpha 都不变。
- 校验：大图 44,724 个、小图 1,758 个青绿色族像素被映射；转换后两图强青绿像素为0，紫色像素分别为44,664/1,740。小图 alpha 字节逐个未变；文件分别为 RGB PNG（1024×1024）与无损 RGBA WebP（192×192）。
