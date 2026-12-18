# 24 小时自动色带主题（0.16.0 起；0.17.0 延伸到导航与书架）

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

## 0.17.0–0.17.1：UI 也跟着主题走

> 0.17.2 已把下面的 Activity 切换方案替换为单 Activity 分页器与有阈值的手势；0.17.3 又修正了其中的跟手问题，当前导航以 0.17.3 一节为准。以下保留为 0.17.0–0.17.1 的历史。

### 底部导航：三个页面共用、常驻、缩紧

- `ui/navigation/LrcNavigation.kt` 现在是三个顶层页面的共用导航：`LrcMainTab`、`LrcBottomBar` 和 `Context.switchLrcTab`。主界面、作品页和设置页都使用同一个 dock；在作品或设置页点「字幕 / 作品 / 设置」都会直接切到对应页面，不会把底部导航留在上一页。**0.17.0 初版中，进入作品页或设置页后底栏会消失，这是 0.17.1 修正的重点。**
- 切换用 `FLAG_ACTIVITY_CLEAR_TOP or FLAG_ACTIVITY_SINGLE_TOP`；从作品 / 设置切走时结束当前页。主界面作为根仍留在返回栈里，所以系统返回和左上角「返回」都回到主界面，连续切换不会堆叠重复的 Activity。真机点过 `字幕 → 作品 → 设置 → 作品 → 字幕` 并确认每次页面正确、返回栈只剩一个 MainActivity。
- **0.17.1 把 dock 缩紧了：** 左右边距 16dp → 32dp，dock 高 60dp → 54dp，内容高 50dp → 48dp，圆角 30dp → 27dp，阴影 14dp → 8dp，图标 20dp → 18dp，字 10sp → 9.5sp。顶部 / 底部外边距收到 2dp / 4dp，`navigationBarsPadding()` 仍让开系统手势区；每一项保留 48dp 触控高度，每项宽度约 96dp。
- dock 的面色由主题的 `surface` 以 90% → 74% 的透明度渐变获得，1dp `themeBorder`。选中项仍是 `accentStrong` 实心胶囊 + `buttonContent` 字色，未选中项为 `muted`，颜色由 `animateColorAsState` 过渡。dock 像一块悬浮在色带上的半透明圆角玻璃，四周仍能透出渐变；浅色 / 深色与七个时段都会自动换色（正午砖红、午后莓紫、夜晚暖琥珀等）。

### 作品库：书架式陈列，但文案回到「听」和「作品」

- `ui/works/WorksBookshelf.kt`：作品页原来是米色卡片列表，现在是**作品库**——书架只是陈列风格，不再把作品称作「书」、不再说「读 / 借书 / 藏书」。用户可见文字统一为「作品库 / 部作品 / 当前作品 / 跟随中 / 管理 / 开始跟随 / 停止跟随」等应用自己的语言；标题为 `作品库`，引导句为「把作品和字幕，收在一处。」，说明为「选一部作品开始跟随后，回到主界面看匹配字幕；需要悬浮窗时，在主界面再打开。」。
- 页面背景复用主界面的 `LrcBackdrop`，Scaffold 与 TopAppBar 透明，自动色带会完整铺到屏幕边缘。每行最多 3 部，按 `works.chunked(3)` 自动换层；每层下有一条从 `accentStrong` 派生的层板（高光、同色渐变、细阴影）。封面保持约 0.72 的真实比例，`ContentScale.Crop`，后面露出 5dp 纸页边，左侧书脊暗部、顶部细高光；没有封面的作品自动生成同主题的布面封面：`accentStrong → accent` 渐变、内框和大号衬线首字。这里的「书脊 / 封面」是风格元素，不进入界面的功能术语。
- **封面不再被任何按钮遮挡（0.17.1 修正）：** 去掉了盖在封面右上角的圆点菜单。每部作品从上到下是封面、最多两行标题、`N 个字幕`（激活时为 `N 个字幕 · 当前作品`）、主操作按钮、下面一行小字「管理」。点「管理」才展开改名 / 换封面 / 重新扫描 / 删除的原生 DropdownMenu；主页脚的提示改为「点作品下方的「管理」」。封面完全没有浮层或遮罩。
- 未激活时主按钮是描边胶囊「开始跟随」，激活后变成实心「停止跟随」，并在封面左上角加一个小的「跟随中」角标。激活作品上方出现 `ActiveWorkBanner`（由原 `ActiveReadingSlip` 更名）：`accentStrong` 深色或暖色底，显示「当前作品」、作品名、等待 / 当前曲目、匹配结果、手动匹配 / 恢复自动匹配；悬浮字幕运行时显示「当前作品 · 悬浮字幕已开启」。它不再使用「读」字圆徽或「借书卡」文案。
- 空状态改成虚线书形占位 + 「还没有作品。」+「添加第一部作品」按钮；顶部「添加作品」仍是主操作。格式/数量一行是「支持 LRC · VTT · TXT」与 `${works.size} 部作品`（空时为「尚无作品」）。顶部与说明文字也去掉「故事 / 一册册 / 藏书」这类字眼；「书架」只保留为视觉风格，界面操作词不再借用阅读语义。
- 所有 action 仍调用原来的 `WorkLibraryStore` / `WorkSubtitleMatcher` / `OverlayService`，没有改数据模型、没有删除功能，也没有新增图片、网络或权限。设置页也复用同一个 `LrcBackdrop`，因此三个顶层页面背景和底栏一致。

### 0.17.1 验证

- `testDebugUnitTest` **78 个通过**；`lintDebug` 0 error（36 warning / 9 hint）；`assembleRelease` 成功，发布证书仍为原 SHA-256 `75c2eac6b13db063532a30132fc72363ed596d646a18438e12280e4ab8d26622`。
- 0.17.1（versionCode 28）已同签名覆盖安装到 iQOO Neo10；正式包在 `D:\LrcHud-keys\lrchud-0.17.1-release.apk`，9,385,502 bytes，SHA-256 `44A8FD62BBA8A0E54F2E218E7459187A1DDF7A6FFC9BE3EA0EA8292919A9EE67`。
- 真机逐项查看：缩小后的 dock 在主界面、作品库和悬浮字幕设置页都可见；按 `字幕 → 作品 → 设置 → 作品 → 字幕` 切换正确，作品页内按系统返回回到主界面；封面无任何 OVERLAY 按钮，「管理」菜单位于封面下方且能展开；0.17.0 的正午、夜间 dock 与书架视觉检查继续通过。测试时区仍为 `Asia/Shanghai`、`auto_time_zone=1`，手机停在主界面、自动主题；未触碰用户作品和封面。

## 0.17.2：有方向的分页过渡与克制的手势

- 三个顶层页面现在都住在**同一个 MainActivity**里：新的 `ui/navigation/LrcHudApp.kt` 用 `HorizontalPager + rememberPagerState` 承载 `字幕(0) / 作品(1) / 设置(2)`。`MainActivity`、`WorksActivity`、`OverlaySettingsActivity` 都只负责把 `startTab`（默认字幕）交给 `LrcHudApp`；不再用 `startActivity` 切换 tab，也不再调用已删除的 `switchLrcTab`。页面各自的 `LrcBackdrop` 和底栏全部移出，改为 `LrcHudApp` 统一绘制一份全屏背景与底栏，滑动时底栏保持不动，渐变也不会在底部接缝处突变。
- 点导航按钮时调用 `pagerState.animateScrollToPage`，用 `tween(300ms + 额外跨页数 × 80ms, FastOutSlowInEasing)` 平滑滑过去。页面顺序固定，方向自然正确：去序号更大的页面（向右）时新页从**右侧**进入、旧页向左退；去序号更小的页面（向左）时新页从**左侧**进入、旧页向右退。从最右「设置」点「作品」或「字幕」不会再出现反方向的 Activity 入场动画。
- 横滑改成受控手势：`HorizontalPager(userScrollEnabled = false)`，由同一层的 `pointerInput(detectHorizontalDragGestures)` 接管，松手时拖动距离达到 **88dp**（约 360dp 屏幕宽度的 24%）才进入相邻页面，不足则滑回起始页，**它不看速度**。⚠️ 但 `pagerState.dispatchRawDelta` 在这个自定义手势里返回 `0f`，没有真正消费拖动：手指移动时页面几乎不动，松手才由 `animateScrollToPage` 整段滑过去，所以 0.17.2 的「跟手」说法经录屏逐帧检查后撤回；修复见下方 0.17.3。
- 删除了 0.17.1 的 Activity 切换方式。主界面里的返回规则现在是 `BackHandler`：当前页不是起点时用同一分页动画回到 `startTab`（从主界面打开的主机 startTab=字幕，因此作品/设置返回都回到字幕）；在 `startTab` 时 Back 交回系统正常退出/关闭 Activity。从通知打开的 `OverlaySettingsActivity` 也使用 `LrcHudApp(startTab=设置)`，因此设置页仍有完整三 tab 导航，Back 在设置起点按系统行为结束该 Activity。
- 悬浮字幕的触摸抑制随单 Activity 迁移：`LrcHudApp` 在 `activeTab == SETTINGS` 时用 `LifecycleEventObserver` 注册 `pager-settings` token，只有 Activity 处于 RESUMED 才调用 `OverlayService.setUiTouchSuppressed(..., true)`；切走或 ON_PAUSE 即恢复，移除旧 `OverlaySettingsActivity.onResume/onPause` 的全局 token。这样设置页里仍能正常操作，「作品/字幕」页也不会被误抑制。
- 验证：78 个 JVM 单元测试通过；`lintDebug` 0 error（36 warning / 9 hint）；`assembleRelease` 成功，签名证书仍为原 SHA-256 `75c2eac6b13db063532a30132fc72363ed596d646a18438e12280e4ab8d26622`。正式包 `D:\LrcHud-keys\lrchud-0.17.2-release.apk`，9,385,502 bytes，SHA-256 `6F1E55467579D5EDB636AF0CDA14EF6DB8384E29E2888C7306C2BC99C8743FB9`；手机同签名覆盖安装为 0.17.2（versionCode 29，`pkgFlags=[ HAS_CODE ALLOW_CLEAR_USER_DATA ]`）。
- 真机（iQOO Neo10）实测：点底栏「作品」后仍为同一 `MainActivity`，页面侧滑切入；从字幕页慢拖 110px / 600ms 不换页，快速短划 200px / 80ms 也不换页，明确左拖 400px / 300ms 才进入作品，反向 400px / 300ms 回到字幕；在设置页拖动最大字号滑块可以把值从 18→23 且页面不会被误切，随后已点回 18 sp 原值。**注意：当时那张「拖动中」截图实际落在松手后的动画段；0.17.3 用录屏逐帧检查确认 0.17.2 拖动中页面不变，因此本段不能作为跟手证据。** 所有测试后作品、封面、时区保持原样。

## 0.17.3：直接平移三页胶片，拖动真正跟手

- 用户反馈 0.17.2「往左滑是先出现右边的界面，等松手了才会滑到左边」。录屏逐帧确认属实：拖动约 1.5 秒的后半段，字幕页一直保持静止；`LrcSwipe` 诊断显示 `PagerState.dispatchRawDelta` 的返回值是 `0.0`、`currentPageOffsetFraction` 一直是 `0.0`，只有 `onDragEnd` 调用 `animateScrollToPage` 后才一次滑到下一张。
- 修复不再依赖 `HorizontalPager` 的滚动协议。`LrcHudApp` 现在用 `detectHorizontalDragGestures` 自己维护唯一的 `pageOffset`（单位为页，字幕=0、作品=-1、设置=-2）：`onHorizontalDrag` 按 `startOffset + totalDrag / pageWidth` 更新它，`Row(...).offset { IntOffset((pageOffset * pageWidthPx).roundToInt(), 0) }` 在布局阶段直接平移三张全宽胶片。拖动第 1 帧起两页就一起移动：向左拖时当前页向左移、右邻页从右边同步进入；向右拖镜像。松手后 `Animatable.animateTo` 用 `tween(300ms + 额外跨页数 × 80ms, FastOutSlowInEasing)` 只补完从当前偏移到目标页的剩余距离，不再从起点重播。
- 阈值逻辑保持：用 `PointerInputScope` 实际像素累计 `totalDrag`，达到 **88dp**（此机 1260px 宽约 308px）且目标方向有邻页才提交切换；否则吸附回起始页。**完全不看速度/fling**；单次拖动最多离开起点 0.8 页，并在整条胶片两端 clamp，所以不会越过中间页或拉出空白。边界方向（字幕右拖、设置左拖）被 clamp 到原地。`onDragCancel` 回起始页；如果吸附动画播放到一半被新拖动打断，先取消动画并以当前真实偏移作为新起点。
- `selectedPage` 只从 `-pageOffset.roundToInt()` 派生，底栏高亮、触摸抑制和 `BackHandler` 共用同一个值；不再另外保存一个可能和内容不同步的 `currentPage`。底栏点按仍调用同一 `animateToPage`，顺序与方向不变；非当前页用 `clearAndSetSemantics {}` 从无障碍树隐藏。设置页的 `pager-settings` 生命周期 token、三个入口的 `startTab`、统一背景和底栏均保留。
- 实现中一度用 `BoxWithConstraints`（默认居中）里放 `Row.requiredWidth(3 页)`：超出父宽度的 Row 会被 `requiredWidth` 居中，首张实际落在 `x=-1260px`，表现为初始显示中间的作品页却高亮字幕。已用 **`.wrapContentWidth(Alignment.Start, unbounded = true)` 包住 Row** 并显式 `contentAlignment = Alignment.TopStart`。诊断日志确认三页的根坐标恢复为 `0 / 1260 / 2520 px`，初始截图也回到真正的「从一部作品开始」字幕页；这张图没有用户封面。
- 最终真机验证（iQOO Neo10）：拖动中截图 `drag-mid-new.png` 同时看到字幕页被推到左侧、作品页从右侧进入；`offset` 日志记录到 `-5, -10, …, -413 …` 的逐帧递增，证明是在手指尚未抬起时移动。完成字幕→作品的慢拖后停在作品页且底栏高亮「作品」；随后在作品页做 **250→450px / 80ms 的短快右划**，偏移最终回到 `-1260px` 仍停在作品，说明短促轻扫不换页；再做 **250→750px / 300ms 的明确右拖**，偏移最终回到 `0px` 并回到字幕，方向与阈值都成立。以上验证后只移除了临时 `LrcFilm` 日志，行为代码未改。
- 最终 `0.17.3` 构建：`testDebugUnitTest` **78 个通过**；`lintDebug` 0 error（36 warning / 9 hint）；`assembleRelease` 成功；`apksigner verify` 通过，签名证书 SHA-256 仍为 `75c2eac6b13db063532a30132fc72363ed596d646a18438e12280e4ab8d26622`。正式包 `D:\LrcHud-keys\lrchud-0.17.3-release.apk`，9,385,502 bytes，SHA-256 `E97FA7D0583E6B8E9809A56F004264E1CAE5F2FDEC0BDE92D407192B708D050C`；同签名覆盖安装为 0.17.3（versionCode 30，`pkgFlags=[ HAS_CODE ALLOW_CLEAR_USER_DATA ]`，非 debuggable）。0.17.2 及其之前的记录保留为历史；0.17.2 的 APK 未被覆盖。

## 已舍弃的方向

小猫角色与七幕场景图稿已经删除，不进入 0.16.0 的功能、资源或代码。现有「呼噜波 · 余晖」桌面图标与旧版 UI 中已有的品牌小图保持原样。
