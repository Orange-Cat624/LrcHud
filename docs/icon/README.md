# 应用图标源文件 · 月夜听眠

LrcHud（幕读）0.10.3 起的桌面图标。0.10.1–0.10.2 使用用户提供的橘猫耳机插画；由于旧版前景按 84 dp 摆放，耳机、耳朵和音符在自适应图标遮罩下会被裁到。0.10.3 按同一只橘猫的设定重新设计，并把所有可识别元素收进安全区。

![新图标在不同遮罩与小尺寸下的预览](moonlit-cat-preview.png)

## 设计

- 一只戴着紫色包耳耳机的橘猫，闭着眼睛，身体蜷成圆，尾巴卷成螺旋；它睡在一块暖色月盘上。
- 月盘上的细同心圆像唱片纹，右上角是一枚几何化的八分音符；深紫夜色像夜晚，也衬出橘色。
- 主要颜色：深紫夜色 `#352152 → #231536 → #160D25`，暖色月盘 `#FFFDF8 → #FFF3E1 → #F8DDBE`，橘猫 `#FFB769 → #EB893D`，耳机 `#936FD6 → #6846AA`，音符是暖金色。
- 几何语汇：完整的圆（月盘、头、身体）、圆弧（耳机带、闭眼、尾巴）、三角形猫耳、圆角矩形耳罩，以及等距的三根额纹与背纹。轮廓使用 0.35–1.4 个 108 栅格单位的统一墨色。

## 源文件

- [`moonlit-cat-icon.svg`](moonlit-cat-icon.svg)：母版，`viewBox="0 0 108 108"`，包括深紫夜色底、月盘、猫和音符；用作预览与旧系统兼容位图的渲染源。
- [`moonlit-cat-foreground.svg`](moonlit-cat-foreground.svg)：自适应图标前景层，内容与母版一致，但去掉了夜色底矩形，画布透明。
- [`moonlit-cat-preview.png`](moonlit-cat-preview.png)：圆形、圆角方形、超椭圆遮罩和小尺寸预览。

## Android 资源

- `app/src/main/res/drawable-*/ic_launcher_foreground.png`：108 dp 画布的前景层，`mdpi` 108 px、`hdpi` 162 px、`xhdpi` 216 px、`xxhdpi` 324 px、`xxxhdpi` 432 px。
- `app/src/main/res/drawable/ic_launcher_background.xml`：深紫径向渐变背景层。
- `app/src/main/res/mipmap-*/ic_launcher.webp`、`ic_launcher_round.webp`：Android 8 以前的兼容位图；`mdpi` 48 px、`hdpi` 72 px、`xhdpi` 96 px、`xxhdpi` 144 px、`xxxhdpi` 192 px。前者是圆角方形，后者是圆形，角外透明。
- `app/src/main/res/mipmap-anydpi-v26/ic_launcher*.xml`：Android 8+ 的自适应图标定义。
- 没有提供 `<monochrome>` 单色主题图层；系统主题图标不会给这枚彩色图标自动换色。

## 安全区与裁切修复

Android 自适应图标的图层是 108 × 108 dp，启动器可能展示中央约 72 dp 的区域，而**必须保证完整可见的是中央直径 66 dp 的圆（半径 33 dp）**。旧版的 84 dp 插画前景比这个圆大，所以边角元素会被裁掉。

新版的前景只有月盘与角色等可识别图案，全部在安全圆内：

| 元素 | 尺寸（108 dp 坐标系） |
|---|---|
| 柔性月盘 | 圆心 (54, 54)，半径 31.15 dp |
| 月盘外缘金线 | 半径 31.45 dp，线宽 0.35 dp |
| 月盘唱片纹 | 半径 29.35 dp、27.7 dp 的细同心圆 |
| 角色组 | 以 (54, 54) 为中心等比缩小到 0.93 |
| 前景实际 alpha 范围 | 距中心最大 31.75 dp，在 33 dp 安全圆内留出至少 1.25 dp 边距 |

前景渲染为 1080 px 后逐像素检查：没有任何 alpha 像素超出半径 33 dp。深紫背景层铺满 108 dp 画布，由启动器正常裁成圆形、圆角方形或超椭圆；背景本身不含需要保留的图形。旧版兼容位图按母版中央 `viewBox="18 18 72 72"` 的 72 dp 区域生成，圆角方形蒙版圆角约为边长的 23%。

## 重新导出

1. 用任意 SVG 渲染器从 `moonlit-cat-foreground.svg` 导出上列五种前景 PNG。
2. 从 `moonlit-cat-icon.svg` 取中央 `18,18,72,72` 区域，渲染为高分辨率透明源；分别加圆角方形（23%）和圆形透明蒙版，再缩放为五种 `mipmap` WebP（保留 alpha）。
3. 背景色或月盘/角色几何改动时，重新运行安全区检查：前景任意像素距中心不得超过 33 dp。

本次导出使用 `resvg` 渲染 SVG、用 Pillow 处理蒙版和 WebP；这些是离线作图工具，不是应用运行依赖，也没有加入 Gradle 构建。
