# 项目状态与交接

> 更新于 2026-12-18。会话上下文被压缩或换人接手时，先读这份文档，再看 [README](../README.md) 和 [overlay.md](overlay.md)。
>
> 界面与体验更新已完成并构建为 0.10.0；0.10.1 已按用户提供的 UI 素材更换桌面图标；0.10.2 修复了锁屏歌词显示（通过独立通知）；0.10.4 在用户反馈 0.10.3 的图标设计后，撤回新设计并修正原橘猫图标的自适应安全区；0.10.5 去掉了左耳罩下的多余耳机线；0.11.0 加入了换行前预滚动与减速缓动的歌词自动跟随；0.12.0 加入作品字幕夹，支持作品文件夹扫描、章节标题自动匹配、手动绑定和作品改名/封面；0.13.0 支持 `.wav.vtt` / `.vtt` 和内容为 WebVTT 的 `.txt`；0.13.1 修复作品字幕夹页面无法拖动、缩放悬浮窗的问题；0.13.2 移除锁屏歌词与 25 分钟息屏自动退出；0.14.0 主界面采用用户选定的「唱片内页」，并加入自动 / 白昼 / 夜间三态应用主题；0.14.1 空状态主按钮改为「选择作品」，作品跟随后主界面也显示并自动跟播匹配字幕；0.14.2 将开始跟随与悬浮字幕解耦，主界面改为文件信息置顶和居中滚动歌词；0.14.3 波形跟随播放状态律动，关闭实时同步时停驻在当前句；0.15.0 换用用户选定的「呼噜波 · 余晖」图标并发布，正式包已安装到手机；0.16.0 自动外观改为按系统时间变化的七段 24 小时色带（纯颜色，无角色插画），正式包已安装到手机；0.17.0 把自动色带延伸到界面，主界面底部换成悬浮导航 dock，「作品字幕夹」重做为书架式作品库；0.17.1 根据反馈让导航在三个顶层页面常驻并缩小 dock，移除封面上的菜单，把界面文案恢复为「听 / 作品 / 字幕」语义；0.17.2 把三个顶层页面合成一个 Activity 的动画 pager，按导航方向平滑过渡，并增加需明确长拖才触发的横向滑动切换；0.17.3 修复横拖不跟手，把内容改为按手指位移直接平移的三页胶片，保留 88dp 阈值与禁速度快划；0.18.0 重做悬浮字幕为四款深色雾面玻璃，扩到 16 色与 7 种字体，加入真实预览和可读性优先的 88%–97% 背景浓度；0.18.1 让连接测试在确认无误后清空读数并停止轮询；0.18.2 恢复测试进行时的实时「距上次位置更新」毫秒读数，并让主入口 singleTask 以复用任务；0.18.3 因该读数仍反复异常而彻底移除这一诊断行和专用字段，测试页其余功能与确认重置保留。0.19.0 重做六页使用教程，替换旧猫图案并同步当前功能说明。1.20.0 已完成全面稳定性审查与修复、收口生成物并正式发布：加入本地兼容性检测、多品牌权限兜底与窄屏适配，最终将主界面猫的耳机改为 DLsite Sound 紫色。需求范围和取舍见 [ui-refresh.md](ui-refresh.md) 和 [editorial-main/README.md](editorial-main/README.md)。

## 基本信息

- 应用：幕读（LrcHud），包名 `io.github.orangecat624.lrchud`
- 仓库：<https://github.com/Orange-Cat624/LrcHud>
- 当前版本：1.20.0（versionCode 36，正式发布；GitHub Release <https://github.com/Orange-Cat624/LrcHud/releases/tag/v1.20.0>）
- 开发工程路径：`D:\projects\LrcHud`（不要在中文路径下作为主工程构建，JVM 单元测试会出问题）
- 测试设备：iQOO Neo10（V2425A）。2026-12-18 16:50 本机报告显示系统已为 Android 17（API 37，构建 PD2425E_A_17.2.13.2.W10，安全补丁 2026-11-01）；此前会话该机多为 Android 16 / OriginOS 6，以下历史记录保留当时环境
- 目标播放器：DLsite Sound（本次诊断读取为 2.26.2 / versionCode 668；更早验证为 2.26.1），包名 `jp.co.eisys.dlsitesound`
- 开源协议：GPL-3.0-only

## 已完成的功能

基础功能（0.9.0 及以前）：

- MediaSession 可行性验证，以及普通应用通过“通知使用权”读取 DLsite Sound 播放状态；
- 字幕导入：系统文件选择器支持 LRC 与 WebVTT；编码识别（UTF-8、UTF-16、GB18030、Shift_JIS 等）、解析与预览；
- 同步引擎：时间戳、`offset`、额外提前量、播放位置到当前字幕行；
- 应用内实时同步预览（当前每 100 ms 查询一次媒体会话）；
- 悬浮字幕前台服务：MediaSession 回调、活动会话监听、每秒刷新、50 ms 界面时钟、位置外推；
- 权限与后台运行页面：检查悬浮窗、通知使用权、通知权限和电池优化，并可跳转到对应系统设置；
- 通知使用权被撤销后隐藏悬浮窗，恢复后自动重建 MediaSession 会话监听；
- 屏幕旋转适配：每秒检查显示尺寸，按比例调整悬浮窗位置并限制在屏幕内；
- 更换字幕时自动通知运行中的悬浮服务重新加载字幕文件；
- 点击穿透、位置记忆、暂停与继续、倍速变化、拖动进度等基础行为；
- 发布签名配置与正式签名的 release APK 构建。

界面与体验更新（0.10.x）：

- 紫色主题、橘色点缀、橘猫气泡装饰和主界面重排；
- 0.14.0 主界面重做为「唱片内页」：当前句大字页 + 可滚动「接下来」+ 顶部权限 / 主题 / 更多 + 底部唯一悬浮字幕主按钮和字幕 / 作品 / 设置三个导航；空状态、错误状态与加载状态一并重排。白昼 / 夜间 / 自动主题由 `ThemeSettings` 持久化，默认自动跟随系统；
- 0.14.1：空状态唯一主按钮是「选择作品」（进入作品字幕夹），「只有一个字幕文件？手动选择」降为文字入口；激活作品时主界面用 `MediaSessionProbe` 的章节标题调用 `WorkSubtitleMatcher.match`，经 `SubtitleParser.parseForFile` 解析后自动以 liveSync 载入，跟随当前句、接下来列表和时间码。没有可显示字幕时显示作品等待 / 权限 / 绑定状态，而不是空状态。主界面启动悬浮字幕保留 active work；
- 0.14.2：作品卡「开始跟随」只设置 active work 并返回主界面，不再自动启动悬浮字幕或申请悬浮窗 / 通知权限；若悬浮字幕已经开启则重启服务加载新 active work。主界面重排为文件 / 作品信息置顶 → NOW PLAYING / 句数 → 居中滚动歌词 → 波形 / 时间码 → 实时同步 → 显示 / 停止悬浮字幕主按钮；当前句放大并自动居中；
- 0.14.3：波形 `EditorialWave` 在 `PLAYING` 时以 60 帧相位更新柱高，暂停 / 预览时冻结；关闭实时同步后保留最后同步索引，`NOW PREVIEWING` 停驻当前句，重新开启才恢复跟播；
- 桌面图标（0.15.0，2026-12-18）：采用用户从多轮概念中选定的「呼噜波 · 余晖」——无高光的灰紫耳机、圆润短猫耳与渐弱呼噜波；主母版见 [docs/icon/README.md](icon/README.md)。已生成自适应前背景层、旧系统圆角方形 / 圆形 WebP 和单色主题 PNG，并在两个 adaptive XML 里加入 `<monochrome>`。此前 0.10.1–0.14.3 使用用户提供的“橘猫听歌入睡”插画（0.10.5 为安全区修版）；
- 歌词式悬浮字幕：`RecyclerView` 垂直列表、当前句高亮居中、随机进度更新；
- 歌词平滑自动跟随（0.11.0）：换行前约 360 ms 开始预滚动，按距离以 220–340 ms 的减速缓动居中；首尾有留白，第一句和最后一句也能居中。换行时通常只更新前后两行，字号变化时才全量刷新；手指拖动会取消自动滚动，停止约 3 秒后用同一套动画回到当前句；
- 手指上下滑动查看前后句，停止滑动约 3 秒后平滑回到当前句；
- 当前句用真实 `TextView` 行高自动缩放字号，保证长句完整显示；
- 悬浮窗顶部橘色短条拖动位置、右下角斜纹调整大小；关闭点击穿透时可用；
- 悬浮字幕设置页：最大字号、四种字体、文字颜色与透明度、背景透明度、边框粗细、窗口宽度/高度、重置位置和大小、点击穿透；
- 半透明紫色渐变背景与可调边框；不使用系统级窗口模糊（原因见 [ui-refresh.md](ui-refresh.md)）；
- 通知栏“设置”和“停止”操作；打开设置页时悬浮窗暂时不可触摸，关闭后恢复；
- 0.19.0 起首次启动六页教程（欢迎 / 开始 / 页面 / 悬浮 / 外观 / 说明）；底部章节标签可点选，右上角“更多 → 使用教程”可重新查看；
- 前台服务只显示运行状态通知（“后台运行”通道），提供“设置”“停止”操作；0.13.2 起不再有锁屏歌词通知，也不再在连续息屏 25 分钟后自动退出。

作品字幕夹（0.12.0）：

- 首页底部「作品」或空状态里的「打开作品字幕夹」进入；每个作品通过系统文件夹选择器导入一个文件夹，递归扫描 `.lrc`、`.vtt`（含 `.wav.vtt`）和内容为 WebVTT 的 `.txt` 并存入应用私有库，可添加多个作品；
- 作品默认名称取自文件夹，可改名、换封面、重新扫描和删除；源文件夹不被修改；封面从系统图片选择器复制到应用私有目录（上限 8 MB）；
- 选中作品并“跟随播放”后，`DlsitePlaybackSnapshot` 中的当前章节标题会与作品内的字幕文件名匹配；标题变化时自动换字幕并重置悬浮列表；单文件模式仍保留；
- 匹配顺序：手动绑定 → 归一化文件名完全一致 → 唯一章节号 → 唯一包含关系；存在歧义时不猜，界面显示“未匹配”并可手动绑定字幕，绑定按归一化标题记住，也可恢复自动匹配。

## 最近真机验证

### 界面与体验更新（2026-12-16，debug 构建）

- 首次启动自动弹出四页教程；逐页检查了排版和文案；“开始使用”/“关闭”会记住已读；通过“更多 → 使用教程”能重新打开（测试后已清理教程已读标记，方便用户首次打开体验）；
- 悬浮字幕默认外观：紫色半透明渐变、细边框、橘色拖动条和缩放斜纹；当前句加粗提亮并居中；
- 中途截图验证：上下滑动后当前句偏移，松手约 3 秒后自动滚回当前句；
- 超长句（150 字）测试：自动缩放到更小字号后完整显示，包括最后一行；此前用 `StaticLayout` 估算导致最后一行被裁掉，已改成真实 `TextView` 测量；测试使用的调试日志已移除；
- 设置页字体从默认切到衬线、颜色切到橘色后悬浮字幕即时变化；
- 设置页修改窗口宽度、高度后，悬浮窗参数和保存的比例同步变化；拖动、缩放和“重置位置和大小”可用；
- 悬浮字幕运行时打开设置页或教程，窗口会加上 `NOT_TOUCHABLE`；关闭后已确认恢复可触摸（修复了教程关闭时未发出恢复广播的问题）；
- 展开通知后可见“设置”“停止”按钮，点击“设置”可打开设置页；
- 真机发现：开启系统窗口模糊后，悬浮字幕背后的**整个应用画面**都会模糊，而不仅是悬浮字幕框。已移除该开关和对应的 `FLAG_BLUR_BEHIND`，改用半透明紫色渐变。

### 锁屏歌词修复（2026-12-16，0.10.2；功能已于 0.13.2 移除）

- 在 iQOO Neo10 / Android 16 / OriginOS 6 上用临时测试 LRC 验证（DLsite Sound 停在测试位置）：
  - vivo 软件权限的“锁屏显示”原本关闭，已在权限管理中开启；
  - “幕读”系统通知设置中的“锁屏通知”原本关闭，已开启；“显示锁屏通知详情”保持开启；
  - 普通 `TYPE_APPLICATION_OVERLAY` 窗口即使带 `FLAG_SHOW_WHEN_LOCKED` 也被系统策略隐藏（全屏透明悬浮层同样失败）；`setShowWhenLocked(true)` 的 Activity 能显示，但会替换系统锁屏并隐藏解锁入口，用户无法解锁，已删除该实现；
  - 前台服务通知本身在锁屏上不可见。最终将锁屏歌词改为**独立普通通知**（通知 ID 1005、通道“锁屏歌词”），前台服务状态通知使用单独的“后台运行”低重要性通道；
  - 发现 OriginOS 不会展示锁定前已经存在的通知：先锁定再唤醒时歌词通知不出现；在锁屏状态下让内容更新后出现。服务现在在每次亮屏且仍处于锁屏时，取消并重新发布歌词通知；
  - 实测唤醒后锁屏保留系统时钟、日期、解锁入口和 DLsite 媒体通知，同时出现“幕读 · 锁屏歌词 / SEC=3282”；锁屏保持亮起时从 3282 更新到 3285，系统界面没有被替换，解锁正常；
- 测试后已停止测试服务和播放器，恢复用户原来的 `files/overlay.lrc`（9329 字节）及两个 SharedPreferences 备份，删除测试 LRC、测试备份和截图；没有把用户的 LRC 内容写入仓库；
- 验证用 52 个 JVM 单元测试保持通过；锁屏行为不在 JVM 测试覆盖范围内。

### 桌面图标（2026-12-16，0.10.1）

- 使用用户提供的“橘猫听歌入睡”素材重新生成桌面图标：Android 8+ 使用 84 dp 插画前景 + 奶油色渐变背景的自适应图标，旧系统使用圆角方形和圆形兼容 WebP 位图；
- 0.10.1 debug 安装后，在系统“应用信息”页确认显示了新的橘猫图标，版本为 0.10.1；
- 没有提供 `<monochrome>` 单色主题图层，因此系统主题图标不会为橘猫插画重新着色；
- 没有在桌面截屏，以免把用户其他应用信息带入测试文件。

### 桌面图标安全区修正（2026-12-16，0.10.4–0.10.5）

- 0.10.3 曾换成另一版几何橘猫图标，用户反馈后撤回；0.10.4 起继续使用用户提供的原插画。
- 0.10.4 把原图主体等比缩到 66 dp 并居中（108 dp 图层），保留奶油色渐变背景、暖色光晕、同心唱片纹、橘猫、青绿色耳机和耳机线；移除会自动落在安全圆外的 Zzz 和右上角音符。1080 px 前景实测最大 alpha 半径 32.65 dp，小于安全半径 33 dp；旧系统兼容位图也从同一修正版母版生成。
- 0.10.5 去掉左耳罩下多出来的螺旋耳机线；空出的空间让主体放大到 69 dp，1080 px 前景实测最大 alpha 半径 32.33 dp，小于安全半径 33 dp。
- 0.10.4 debug 通过 `adb install -r` 覆盖安装到 iQOO Neo10，系统“应用信息”页显示新图标和版本 0.10.4；没有在桌面截屏，以免带入其他应用信息。
- 0.10.5 debug 同样通过 `adb install -r` 覆盖安装，系统“应用信息”页确认版本 0.10.5；图标的螺旋耳机线已移除（圆形遮罩预览见 [图标说明](icon/README.md)）。
- 仍未提供 `<monochrome>` 单色主题图层。

### 歌词平滑滚动（2026-12-16，0.11.0）

- 用 debug-only `SmoothScrollPreviewActivity` 验证：它与正式悬浮窗共用 `LyricOverlayView`，并按正式服务相同的 50 ms 节拍传入 `setCurrentLine(index, isPlaying, nextLineInMs)`。
- 一次换行预滚动从请求到完成约 283 ms，`onScrolled` 约每 16.7 ms 回调一次，每帧位移逐渐减小；新句切换时中心误差计算为 0，说明到点时已经居中。
- 手动滑动列表后自动跟随即关闭；滚动停止约 3 秒后触发回中，平滑回中动画约 341 ms 完成。
- 0.11.0 已通过 52 个 JVM 单元测试；debug 覆盖安装到手机为 0.11.0。真实 DLsite Sound 播放会话下的整段观感还未重新验证。

### 作品字幕夹（2026-12-17，0.12.0）

- 查看手机 `/sdcard/ASMR` 的目录与文件名：6 部作品包含字幕，共 64 个 `.lrc`；命名包括数字前缀、`#` 序号、`trackNN`、`trkNN`、`_voice` / `_nonSE` 变体和不规则的 `20xx年…`。没有读取、复制音频或字幕正文到仓库。
- 在 debug 0.12.0 中通过“添加作品”导入其中一部作品文件夹，递归扫描得到 12 个字幕，名称正确；重新启动应用后作品仍保留。
- DLsite Sound 当时暂停在一首标题为 `07_…` 的章节；点“跟随播放”后，作品卡片显示该标题并匹配到对应 `.lrc`，悬浮窗显示出同步的当前句。
- 对当前标题手动选择另一条字幕后，界面显示“已手动匹配”，悬浮窗也切换到所选字幕；“恢复自动匹配”后重新匹配回原字幕。
- 悬浮窗出现在作品字幕夹上方时，“改名”仍可点击，说明 `WorksActivity` 的触摸抑制生效（0.13.1 已移除作品页的触摸抑制，见下）。
- 没有实际按 DLsite Sound 的“下一首”，以免改变用户的暂停位置和进度；切章使用同一标题变化路径，`WorkSubtitleMatcher` 的新旧标题、重复候选、配音变体等由新增 10 个 JVM 测试覆盖。真实切章后的自动切换仍建议下一次使用时体验确认。

### WebVTT / TXT 适配（2026-12-17，0.13.0）

- 手机 `/sdcard/ASMR` 中一共找到 106 个字幕/文本相关文件：50 个 `.lrc`、26 个 `.vtt`、30 个 `.txt`。`.txt` 里有 5 个实际上是 WebVTT；其余是 readme、说明和含时间点标注的文本，不能仅凭后缀当作字幕。
- 新增 `SubtitleParser` / `WebVttParser`，按内容识别 LRC 与 WebVTT；作品扫描接受 `.lrc`、`.vtt` 和 WebVTT 内容的 `.txt`，普通 TXT 直接忽略。`WorkSubtitleMatcher` 匹配前会去掉 `.wav.vtt` 和 `.txt` 等后缀；同章节多格式时按 LRC > VTT > TXT 优先，仍保留歧义不猜的规则。
- JVM：73 个单元测试通过，其中 7 个 `SubtitleParserTest`、4 个新增匹配测试。另用真机导出的 31 个真实 WebVTT 文档（26 个 `.vtt` + 5 个 `.txt`）做临时全量解析，全部成功；普通 TXT 未被当成字幕。临时测试和语料已从工程清理。
- 真机 debug 0.13.0：在“作品字幕夹”添加一部 VTT-only 作品，扫描到 7 个字幕；添加一部 TXT 内容是 WebVTT 的作品，扫描到 3 个字幕（该作品只有 3 个 TXT 字幕），readme 没有被收入。作品库现有 3 部作品（12 LRC + 7 VTT + 3 TXT）。
- 没有改动音频和作品文件夹；没有在 DLsite Sound 实际播放中验证新增格式的章节自动切换，匹配逻辑由单元测试和文件名核对覆盖。
- 0.13.0 `assembleDebug`、`assembleRelease` 成功，release APK 已通过 `apksigner verify`，保存在 `D:\LrcHud-keys\lrchud-0.13.0-release.apk`；手机仍安装 debug 0.13.0，尚未切换正式签名版本。

### 作品字幕夹悬浮窗触摸修复（2026-12-17，0.13.1）

- 用户反馈：悬浮字幕在“作品字幕夹”页面无法拖动、缩放，返回主界面后正常。
- 原因：`WorksActivity` 每 500 ms 广播 `setUiTouchSuppressed("works", true)`，导致 `OverlayService` 给悬浮窗添加 `FLAG_NOT_TOUCHABLE` 并隐藏拖动条和缩放区。
- 修复：移除 `WorksActivity` 的抑制泵和生命周期调用；设置页、教程的触摸抑制保持不变。作品字幕夹顶部新增提示：悬浮字幕可拖动、缩放，挡住按钮时先移开，或在悬浮设置中打开点击穿透。
- 真机 debug 0.13.1 验证：DLsite Sound 暂停在已匹配章节时，从作品字幕夹点“跟随播放”，悬浮窗正常显示；`dumpsys window` 的窗口 flags 无 `NOT_TOUCHABLE`；拖动后保存位置 `y` 从 876 变为 1219，缩放后宽/高比例从 0.915873 / 0.21642858 变为 0.85555553 / 0.19857143。测试后已恢复测试前的 `overlay_settings.xml`、`work_library.xml` 与 `app_preferences.xml`，重新打开主界面。73 个单元测试通过，0.13.1 的 debug/release 构建均成功。

### 移除锁屏歌词与息屏自动退出（2026-12-17，0.13.2）

- 用户反馈锁屏歌词在锁屏后只更新少数几句、25 分钟自动停止也不符合使用习惯，决定整项删除锁屏歌词和 25 分钟息屏自动退出。
- `OverlayService` 删除独立歌词通知（旧 ID 1005 / 通道 `lrchud_lyrics`）、前后句样式、`syncLyricNotification`、亮屏重新发布、`ACTION_SCREEN_OFF` / `ACTION_SCREEN_ON` 接收器和 `checkScreenOffTimeout`；删除 `ScreenOffAutoExitTimer` 与 6 个相关单元测试。服务启动时仍主动取消旧通知 1005 并删除旧通道 `lrchud_lyrics`，避免升级后残留。
- 删除锁屏相关的权限入口和提示：移除 `LockScreenDisplayPermission.kt`、权限页“锁屏显示”卡片、vivo 设置跳转、开始悬浮时的锁屏提示，以及教程里锁屏歌词和 25 分钟停止的文案。通知权限仍保留给前台服务通知；设置页、教程的触摸抑制不变。
- 真机 debug 0.13.2 验证：重新启动悬浮服务后旧 `lrchud_lyrics` 通道标记 `deleted=true`、id 1005 旧通知和标题 `幕读 · 锁屏歌词` 均不存在，包内通知记录只剩自动分组摘要（id 0）和前台服务通知（id 1001）。“保持屏幕常亮 + 锁屏”5 秒时没有歌词通知，前台服务仍在运行；恢复 `svc power stayon false` 并解锁，权限页已无锁屏显示/通知与锁屏歌词入口。67 个 JVM 单元测试通过；0.13.2 debug/release 构建通过并已 `apksigner verify`。

### 「唱片内页」主界面与三态主题（2026-12-18，0.14.0）

- 用户在两套 V2 样张中选定 **A · 唱片内页**。主界面现在是：顶部橘猫圆标、幕读 / LrcHud、权限、太阳 / 月亮主题按钮、`···` 更多；主区大字显示 `NOW PLAYING` / `NOW PREVIEWING` 的当前句、元数据、波形与真实时间码、字幕文件行和可滚动的「接下来」；底部是实时同步开关、唯一「显示 / 停止悬浮字幕」主按钮，以及字幕 / 作品 / 设置三个固定导航入口。
- 「更换」紧贴文件名；主按钮启动仍走原权限顺序（悬浮窗 → 通知使用权 → Android 13+ 通知权限 → `OverlayService`），服务运行时同一位置变为描边「停止悬浮字幕」。`serviceRunning` 每 500 ms 与服务真实状态同步。
- 新增 `ui/theme/ThemeSettings.kt`：`ThemeMode.AUTO`（默认，跟随系统）/ `LIGHT` / `DARK`，保存在应用私有 `appearance` SharedPreferences。主界面右上角太阳 / 月亮切换手动白昼 / 夜间；悬浮字幕设置页顶部新增「应用外观」分段 chip 可回到自动。`LrcHudTheme` 统一更新 Material 配色、`LrcHudPalette`、透明系统栏和明暗图标；主题按钮描述随状态变化。
- 重写 `ui/preview/LrcPreviewScreen.kt` 的载入 / 空 / 错误状态与主界面，移除旧的卡片式主界面；保留实时同步的 100 ms 采样、重选字幕、通知权限和悬浮服务逻辑。设置页、作品页、权限页、连接测试本轮只随新配色，不重排布局。新增 6 个矢量图标（太阳、月亮、波形、字幕 / 作品 / 设置）和一份现有圆猫图标的 `drawable-nodpi` 位图。
- 真机 debug 0.14.0（iQOO Neo10，1260×2800，560 dpi）验证：系统文件选择器导入合成 42 行 LRC；白昼 / 夜间一键切换及从设置选回自动；系统深浅色切换时自动跟随；关闭 / 开启实时同步并显示等待 DLsite Sound 状态；主按钮启动 / 停止悬浮字幕与原位描边状态；底部作品 / 设置导航和系统返回。合成测试字幕与 UIAutomator 文件已从手机清理，主题留在自动，系统深浅色恢复为测试前的否。截图与说明见 [editorial-main/README.md](editorial-main/README.md)。
- 新增 `ThemeModeTest` 3 个：自动跟随系统、白昼覆盖系统深色、夜间覆盖系统浅色；JVM 73 个测试通过，`lintDebug` 0 error（37 warning / 9 hint）。

### 作品优先入口与主界面跟播（2026-12-18，0.14.1）

- 用户反馈：有作品库后，「选择字幕文件」不应是空状态主按钮；并且在作品字幕夹点「跟随播放」后，主界面也应该显示字幕并自动跟随，而不只是悬浮窗。
- `LrcPreviewScreen` 现在每 400 ms 观察 `WorkLibraryStore.activeWorkId` 与 `activeWorkRevision`（works.json 修改时间）；有激活作品时优先于单文件 `uiState`。读取媒体会话标题后用 `WorkSubtitleMatcher.match` 匹配，经 `SubtitleParser.parseForFile` 解析成 `LoadedLrcFile` 并载入主界面；revision 或标题变化时重新匹配。解析结果按「文件名 + 原文」在相邻采样间缓存，不重复解析同一份字幕。
- 作品模式默认 `liveSyncEnabled = true`，沿用 100 ms 的 `readMediaSessionProbe` 与 `LrcSynchronizer.currentLine`；顶部显示 `NOW PLAYING`，文件信息显示作品名，文件操作变为「更换作品」并返回作品字幕夹。`sourceIsWork` 时主按钮启动 `OverlayService` 不再调用 `startOverlayService` 的 clearActiveWork/单文件保存路径，因此主界面和悬浮窗都跟随同一作品；停止悬浮字幕不会清掉 active work。
- 有 active work 但无媒体标题、无通知使用权、无匹配字幕或字幕不可解析时，显示 `LrcWorkWaitingContent`（作品名 + 具体提示 + 去权限 / 打开作品字幕夹），不会显示成「还没有字幕」。
- 空状态文案改为「从一部作品开始。」；主按钮「选择作品」打开作品字幕夹；单文件导入降为「只有一个字幕文件？手动选择」文字入口。
- 真机 debug 0.14.1 验证：使用手机已有的一个作品与暂停中的 DLsite Sound 会话，从作品字幕夹点「跟随播放」返回主界面后直接显示 `NOW PLAYING`、匹配字幕当前句、`更换作品`，实时同步自动开启；在主界面停止再启动悬浮字幕，active work 保持，主界面再次回到 `NOW PLAYING`。验证结束时保持该作品跟随和悬浮服务运行。未在真实播放中切到下一章验证跨章节刷新；该路径由 `WorkSubtitleMatcher` 既有测试和每次 400 ms 的标题变化重匹配覆盖。
- JVM 73 个测试仍通过；`lintDebug` 0 error；0.14.1 的 `assembleDebug` / `assembleRelease` 通过，release 已 `apksigner verify`。

### 跟随与悬浮字幕解耦，居中滚动歌词（2026-12-18，0.14.2）

- 用户反馈：作品字幕夹点「跟随播放」就自动弹出悬浮窗，而主界面现在也能看字幕，应该由用户自己决定是否开启悬浮字幕；同时文件 / 章节信息应在上方，当前句和后续句应像歌词播放器一样放在屏幕中部滚动，当前句要更大。
- `WorksScreen` 的 `followWork` 不再检查悬浮窗 / 通知使用权、不再请求 `POST_NOTIFICATIONS`、不再启动 `OverlayService`：只写入 active work 并 `onBack()` 回主界面让主界面自动跟播。若悬浮字幕本来就在运行，则重启已有服务以加载新 active work，保持用户「已开启悬浮字幕」的选择。作品卡片按钮改为：未激活「开始跟随」、激活后「停止跟随」；激活且悬浮字幕运行时额外显示「悬浮字幕已开启」。
- `LrcLoadedContent` 的布局改为：顶部文件 / 作品信息（格式徽标、文件名、作品名 / 行数 / 偏移、更换作品）→ NOW PLAYING 与句数 → 填满中部的歌词区 → 波形 / 时间码 → 实时同步 → 显示 / 停止悬浮字幕主按钮。移除旧的独立大字 hero、hero 元数据行和「接下来 / UP NEXT」列表。
- 新增 `LrcLyricsList` / `LrcLyricLine`：`LazyColumn` 展示所有非空字幕，当前句 38 sp（按句子长度可降到 23 sp）、SemiBold、headline 色；周围句子 16 sp 并更淡。当前索引变化时，用 `animateScrollBy` 将当前行移至 viewport 中心；相邻行平滑滚、远距离跳转先 `scrollToItem` 再居中；上下 30 dp 用 `BlendMode.DstIn` alpha mask 渐隐，消除半行硬切。Lazy item offset 本身不含 content padding，居中计算包含 `topInsetPx`。
- 真机 debug 0.14.2 验证：在作品字幕夹先点当前作品的「停止跟随」，按钮变为「开始跟随」；点同一卡片「开始跟随」后自动回到主界面，`NOW PLAYING` 与当前字幕恢复、实时同步默认开启，悬浮服务保持未运行、主按钮为「显示悬浮字幕」，证明用户可自行选择是否开悬浮。播放进行中实际观察到自动换到下一章：主界面文件行从上一份章节字幕切到新的匹配字幕，句数、当前句和时间码同步更新；歌词当前句保持居中，上下边缘渐隐。
- JVM 73 个测试仍通过；`lintDebug` 0 error；0.14.2 的 `assembleDebug` / `assembleRelease` 构建通过，release 签名验证通过。

### 波形律动与关闭同步后的停驻（2026-12-18，0.14.3）

- 用户反馈：波形部分不随音频变化；实时同步切到预览模式时会跳到文本最上方，而不是从当前句停住。
- `EditorialWave` 新增 `isPlaying`：`PLAYING` 时 `LaunchedEffect` 用 `withFrameNanos` 以 60 帧推进相位，34 根柱子的信号随时间起伏；`PAUSED`、没有媒体会话、实时同步关闭时相位不再更新，停在最后一帧。它由媒体播放状态驱动，不是录音或真实频谱；应用没有录音权限，本轮没有增加音频采集。
- `LrcLoadedContent` 增加 `pausedPreviewIndex`：每当 `syncedLine` 非空就记录当前行；关闭实时同步使 `syncedLine == null` 时，`heroIndex` 仍使用这个记录（若仍在当前文档行范围内）并切到 `NOW PREVIEWING`，所以歌词列表停驻在当前句，不再跳到第一行。重新开启后由新的媒体位置恢复跟随。切换文档或换作品时旧索引不会越界使用。
- 真机 debug 0.14.3 验证：播放中相隔 350 ms 的两帧波形裁切区域平均像素差 3.0（波形在动）；关闭实时同步后同一区域两帧差为 0.0，计数器保持 `66 — 291` 3.5 秒不变、标签变 `NOW PREVIEWING`，再开启后变回 `NOW PLAYING` 并追到 `68 — 291`。当前手机停留在作品跟随、实时同步开启、悬浮字幕关闭的主界面。
- JVM 73 个测试通过；`lintDebug` 0 error；0.14.3 的 `assembleDebug` / `assembleRelease` 通过，release 签名验证通过。

### 呼噜波 · 余晖图标与 0.15.0 正式版（2026-12-18）

- 用户从多轮图标概念中选定了「呼噜波 Purr Wave · 余晖 Afterglow」：紫色耳机、橙色猫耳、五段逐渐衰减的橙色呼噜波；随后经多轮只调整耳形，最终回到被用户认可的圆润短耳版，再在该轮廓上向内旋 4°、等比缩到 0.90。紫色=DLsite Sound 耳机，橘色=猫，渐弱波形=入睡。
- 图标不再有耳罩高光、描边、装饰圆环或环境光斑；保留很轻的冷紫 / 暖杏渐变。母版、生成说明和配色见 [docs/icon/README.md](icon/README.md)。
- 0.15.0（versionCode 25）只更新启动图标、相关文档和版本号，业务代码未改动。自适应前景已按安全区缩放（最大 alpha 半径 32.64 dp）；包含满版背景、单色主题层和旧系统圆角方形 / 圆形兼容 WebP。
- 正式包已构建并用发布密钥签名（v2，RSA 4096，证书与 0.14.3 相同），复制为 `D:\LrcHud-keys\lrchud-0.15.0-release.apk`。手机已安装正式 0.15.0，系统应用信息页显示新图标。
- 安装过程中按 [releasing.md](releasing.md) 的方式先备份 debug 数据，再通过同签名的临时可调试包恢复 `files` 与 `shared_prefs`，最后覆盖回非调试正式包。手机作品页恢复 3 个作品，主题、教程状态、悬浮窗设置和封面保留；悬浮窗、通知运行时权限已补授，通知使用权监听仍启用。

### 基础功能回归（0.9.0 及以前）

- 悬浮字幕显示、拖动、暂停/继续、拖动进度、倍速变化、横竖屏旋转、通知栏停止、点击穿透、位置记忆均已真机验证；
- 通过权限页撤销并重新授予悬浮窗、通知使用权、通知权限，界面状态和会话监听均能恢复；
- 通知使用权运行中撤销后窗口隐藏、重新授予后恢复显示；
- 悬浮字幕运行中更换 LRC 文件会自动更新；
- 手动结束进程后，这台 OriginOS 设备没有自动重新拉起悬浮服务；`OverlayService` 已返回 `START_STICKY`，实际是否重启取决于系统。

## 构建与测试

```powershell
$env:JAVA_HOME='D:\Android\Jdk17'
$env:ANDROID_HOME='D:\Android\Sdk'
$env:ANDROID_SDK_ROOT='D:\Android\Sdk'
.\gradlew.bat --console=plain --no-daemon testDebugUnitTest assembleDebug
```

- 当前 78 个 JVM 单元测试通过（0.13.2 删除了 6 个 `ScreenOffAutoExitTimerTest`；审计修复新增 3 个 `WorkLibraryFileTest`；0.14.0 新增 3 个 `ThemeModeTest`；0.15.0 后为 73 个；0.16.0 新增 5 个 `TimeOfDayThemeTest` 并更新 3 个 `ThemeModeTest`）；
- 2026-12-18 审计修复：`lintDebug` 通过（0 error）；`LyricOverlayView` 改用 API 29+ 的 `LineBreaker` 简单断行常量并保留 API 26 回退；`WorkLibraryStore` 改为同目录临时文件 + fsync + 原子重命名，并在成功写入后更新 `works.json.bak`，主文件损坏时回退读取备份；
- 0.14.3 的 `assembleDebug`、`assembleRelease` 构建成功；`apksigner verify` 通过，签名证书为 RSA 4096、Subject 为 `CN=Orange-Cat624, OU=LrcHud, O=Orange-Cat624, C=CN`，与 0.10.2 使用同一把发布密钥；
- 0.15.0 的 `assembleRelease` 构建成功；`apksigner verify` 通过（v2，RSA 4096，证书 SHA-256 `75c2eac6b13db063532a30132fc72363ed596d646a18438e12280e4ab8d26622`，与 0.14.3 相同）。正式包 `D:\LrcHud-keys\lrchud-0.15.0-release.apk` 与构建输出字节一致，SHA-256 `F715A1ADFF52A6F169594B61ED994FEE85B59A04ACBBCDC7AF8F3B20ED12021D`；
- 0.16.0 的 `assembleRelease` 构建成功；`apksigner verify` 通过（v2，RSA 4096，证书 SHA-256 与 0.15.0 相同）。正式包 `D:\LrcHud-keys\lrchud-0.16.0-release.apk` 与构建输出字节一致，SHA-256 `41FE686F06DF128D815D41CDB87169895FFA90FCC39E908F7E910FEAF6381ADB`；
- 0.17.0 的 `assembleRelease` 构建成功；`apksigner verify` 通过（v2，RSA 4096，证书 SHA-256 与 0.16.0 相同）。正式包 `D:\LrcHud-keys\lrchud-0.17.0-release.apk` 与构建输出字节一致，SHA-256 `0BA5D61BB7497CA714AAA7C54CCB184AFD34E5F016E020A7AEFBF658D377717E`；测试 78 个通过，lint 0 error（36 warning / 9 hint）。
- 0.17.1 的 `assembleRelease` 构建成功；`apksigner verify` 通过（v2，RSA 4096，证书 SHA-256 与 0.17.0 相同）。正式包 `D:\LrcHud-keys\lrchud-0.17.1-release.apk` 与构建输出字节一致，SHA-256 `44A8FD62BBA8A0E54F2E218E7459187A1DDF7A6FFC9BE3EA0EA8292919A9EE67`；测试 78 个通过，lint 0 error（36 warning / 9 hint）。
- 0.17.2 的 `assembleRelease` 构建成功；`apksigner verify` 通过（v2，RSA 4096，证书 SHA-256 与 0.17.1 相同）。正式包 `D:\LrcHud-keys\lrchud-0.17.2-release.apk` 与构建输出字节一致，SHA-256 `6F1E55467579D5EDB636AF0CDA14EF6DB8384E29E2888C7306C2BC99C8743FB9`；测试 78 个通过，lint 0 error（36 warning / 9 hint）。
- 0.17.3 的最终无诊断日志构建：`testDebugUnitTest` 78 个通过，`lintDebug` 0 error（36 warning / 9 hint），`assembleRelease` 成功；`apksigner verify` 通过，证书 SHA-256 仍为 `75c2eac6b13db063532a30132fc72363ed596d646a18438e12280e4ab8d26622`。正式包 `D:\LrcHud-keys\lrchud-0.17.3-release.apk`，9,385,502 bytes，SHA-256 `E97FA7D0583E6B8E9809A56F004264E1CAE5F2FDEC0BDE92D407192B708D050C`。
- 0.18.0 的最终构建（含 OFL 字体资源）：`testDebugUnitTest` **84 个通过**，`lintDebug` **0 error（38 warning / 9 hint）**，`assembleRelease` 成功，`apksigner verify` 通过，证书 SHA-256 仍为 `75c2eac6b13db063532a30132fc72363ed596d646a18438e12280e4ab8d26622`。正式包 `D:\LrcHud-keys\lrchud-0.18.0-release.apk`，**17,600,134 bytes**，SHA-256 `66368BC346EB59880495D416F4DF0D0D928CB0D608F9461F8773F36C3244C732`。
- 0.18.1 的最终构建：`testDebugUnitTest` **87 个通过**（新增3个连接测试状态/格式化测试），`lintDebug` **0 error（38 warning / 9 hint）**，`assembleRelease` 成功，`apksigner verify` 通过，证书 SHA-256 仍为 `75c2eac6b13db063532a30132fc72363ed596d646a18438e12280e4ab8d26622`。正式包 `D:\LrcHud-keys\lrchud-0.18.1-release.apk`，**17,616,518 bytes**，SHA-256 `7359F82E86A7B0F52D8907B073383A2D21DA0B9926A1FAB450FD47E0FB077E3D`。
- 0.18.2 的最终构建：`testDebugUnitTest` **86 个通过**，`lintDebug` **0 error（38 warning / 9 hint）**，`assembleRelease` 成功，`apksigner verify` 通过，证书 SHA-256 仍为 `75c2eac6b13db063532a30132fc72363ed596d646a18438e12280e4ab8d26622`。正式包 `D:\LrcHud-keys\lrchud-0.18.2-release.apk`，**17,616,542 bytes**，SHA-256 `7D2E483B6EADCDD755CD14C643DAD40F21DD83B99A1D67230858EDBEEBBBD883`。
- 0.18.3 的最终构建：`testDebugUnitTest` **86 个通过**，`lintDebug` **0 error（38 warning / 9 hint）**，`assembleRelease` 成功，`apksigner verify` 通过，证书 SHA-256 仍为 `75c2eac6b13db063532a30132fc72363ed596d646a18438e12280e4ab8d26622`。正式包 `D:\LrcHud-keys\lrchud-0.18.3-release.apk`，**17,600,158 bytes**，SHA-256 `B3A3ED623D866F52B06B6184B92500A29251703C68FBC7DD2F9456128AFD6CA6`。
- 0.19.0 的最终构建：`testDebugUnitTest` **86 个通过**，`lintDebug` **0 error（38 warning / 8 hint）**，`assembleRelease` 成功，`apksigner verify` 通过，证书 SHA-256 仍为 `75c2eac6b13db063532a30132fc72363ed596d646a18438e12280e4ab8d26622`。正式包 `D:\LrcHud-keys\lrchud-0.19.0-release.apk`，**17,632,926 bytes**，SHA-256 `626736B59D1B773A432AE8F9D0FAED2AB81C83BB5DA3219DB57F774C9729C021`。
- 1.20.0 的最终构建（含兼容性升级与最终紫色耳机配色，取代同日较早的本地候选）：`testDebugUnitTest` **97 个通过（11 个新增：预览接管3、工作库4、二进制原子写1、兼容报告3）**，`lintDebug` **0 error（37 warning / 9 hint）**，`assembleRelease` 与 `assembleDebug` 均成功，`apksigner verify` 通过，证书 SHA-256 仍为 `75c2eac6b13db063532a30132fc72363ed596d646a18438e12280e4ab8d26622`。正式候选 `D:\LrcHud-keys\lrchud-1.20.0-release.apk`，**17,661,498 bytes**，SHA-256 `AFD69CE7D22131F6F5EFC2CA6A1050ED7F45A2ACB9ACF5A2E3A55A204E51ED07`。旧正式 APK 归档到 `D:\LrcHud-keys\archive`，校验清单 `D:\LrcHud-keys\SHA256SUMS.txt`。
- 手机已从 debug 0.14.3 切换到正式签名的 0.15.0（versionCode 25，`pkgFlags` 无 `DEBUGGABLE`）。切换前用 `run-as` 把 `files` 与 `shared_prefs` 备份到 `D:\Android\icon-work\lrchud-0.14.3-phone-data-backup.tar`（SHA-256 `A5293F2077A2EF6370EAC467A60390F0768B8B3334B43FC6CE22704CACE2C7D4`）；因为 `uninstall -k` 后仍不能跨签名安装，使用同一把正式密钥签了一个临时可调试包，经 `run-as` 写回备份，再覆盖安装回官方非调试 APK。恢复后作品库仍有 3 个作品，主题、教程状态、悬浮窗设置和封面回来；已补授悬浮窗、`POST_NOTIFICATIONS`，并确认通知使用权监听仍在。系统应用信息页显示新图标和版本 0.15.0；
- 测试结束后已停止测试服务和测试播放，恢复用户原来的 `overlay.lrc` 与 SharedPreferences，并清理手机上的测试 LRC、测试截图和备份文件；
- AGP 9.0.1、Gradle 9.1.0、Kotlin 2.3.20、compileSdk/targetSdk 36、minSdk 26；
- 应用没有申请 `INTERNET` 权限。

### 24 小时自动色带主题（0.16.0，2026-12-18）

- 用户决定不再采用小猫角色与七幕场景插画，改为只做系统时间驱动的色带主题。上一轮未提交的小猫 / 场景概念目录已整体删除；0.16.0 不新增任何人物、角色或场景资源，已定稿的「呼噜波 · 余晖」桌面图标和旧版 UI 中已有的品牌小图保持原样。
- 0.16.0 新增 `ui/theme/TimeOfDayTheme.kt`：`TimeBand` 将本地时间分成凌晨 00–05、清晨 05–08、上午 08–12、正午 12–13、午后 13–18、傍晚 18–20、夜晚 20–24 七段（边界归入后一段），每段有三色渐变、光晕、强调色和深 / 浅标记。凌晨和夜晚用深色底，其余五段用浅色底；自动浅色带的 `muted` 加深为 `#5B485F`，深色带为 `#D3C5E5`，并逐段加深了 accent 以提高小字和图标在彩色背景上的对比度。
- `LrcHudTheme` 的 `AUTO` 分支从系统本地时间计算当前段；`rememberMinuteOfDay()` 在每个整分钟刷新，因此跨时段时不需要重启 Activity。`autoColorScheme` 也把设置 / 作品等次级页面的 `background` / `surface` 改成该段中间色；主界面由 `LrcBackdrop` 画三色对角渐变、同色光晕与三条 1dp 细圆环。手动白昼 / 夜间仍使用原来的调色板和原来的背景分支。
- 设置页「应用外观」说明改为七段色带；`ThemeMode.resolvesDark` 的入参由系统深浅改为本地分钟，手动 `LIGHT` / `DARK` 始终覆盖自动。`darkThemeOverride` 仍可绕过自动调色板（预览用）。精确色值和实现见 [auto-theme.md](auto-theme.md)。
- 单元测试：新增 `TimeOfDayThemeTest` 5 个，更新 `ThemeModeTest` 3 个；全量 **78 个 JVM 单元测试通过**。`lintDebug` 0 error（36 warning / 9 hint）。`assembleRelease` 成功，签名证书 SHA-256 仍为 `75c2eac6b13db063532a30132fc72363ed596d646a18438e12280e4ab8d26622`。
- 正式包复制到 `D:\LrcHud-keys\lrchud-0.16.0-release.apk`：9,369,118 bytes，SHA-256 `41FE686F06DF128D815D41CDB87169895FFA90FCC39E908F7E910FEAF6381ADB`；手机覆盖安装（versionCode 26，`pkgFlags=[ HAS_CODE ALLOW_CLEAR_USER_DATA ]`，非 debuggable），数据和主题偏好保留。
- 真机（iQOO Neo10）从设置将主题由「白昼」切到「自动」后，以系统时区临时平移分别检查了七段画面：`America/Noronha` 得到 02:43 的深靛蓝凌晨，`Europe/Paris` 得到 05:40 的淡紫杏色清晨，`Asia/Dhaka` 得到 10:40 的奶油黄绿上午，上海本地 12:39 的正午暖桃，`Pacific/Noumea` 得到 15:40 的杏色 / 丁香午后，`Pacific/Kiritimati` 得到 18:39 的晚霞粉紫，`America/New_York` 得到 23:40 的星夜紫。每次切换后均恢复 `Asia/Shanghai` 且 `auto_time_zone=1`，未改系统绝对时间；测试结束时手机停在主界面，主题为自动。另保持 Activity 运行从上海时区切到 Kiritimati 并等待下一整分钟，界面自动从正午切到傍晚，验证了无重启的整分钟刷新。
- 自动外观的实际着色只用到背景、调色板文字层级、主题强调色与状态栏图标；没有新增权限、网络访问、依赖或插画资源。

### 主题化导航与书架式作品库（0.17.0–0.17.1，2026-12-18）

- 用户反馈主界面底部的不透明导航条与色带渐变割裂，作品字幕夹页面过于简陋；0.17.0 将导航改成随主题取色的悬浮 dock，并做书架式陈列。随后用户又指出：封面上的大「···」妨碍欣赏封面、导航在作品 / 设置页消失且偏大、界面文案把「书架」的比喻写得太实（本 app 是听译字幕，不是读书）。0.17.1 全部按这些意见调整。
- 共用导航：新增 `ui/navigation/LrcNavigation.kt`（`LrcMainTab`、内部 `LrcBottomBar`、`Context.switchLrcTab`）。主界面、作品库、悬浮字幕设置三个顶层页面都挂同一个 dock；在作品 / 设置页点任一 tab 直接切换。切换用 `FLAG_ACTIVITY_CLEAR_TOP or FLAG_ACTIVITY_SINGLE_TOP`，从作品 / 设置切走时结束当前页，主界面作为根留在返回栈；真机点过 `字幕 → 作品 → 设置 → 作品 → 字幕`，并按系统返回从作品页回主界面，无重复 Activity 堆栈。设置页的 Scaffold / TopAppBar 也改用透明并复用 `LrcBackdrop`，三个页面同一张主题渐变。
- 0.17.1 的 dock 尺寸：左右边距 16→32dp、高 60→54dp、内容 50→48dp、圆角 30→27dp、投影 14→8dp、图标 20→18dp、标签 10→9.5sp；上下边距 2 / 4dp，`navigationBarsPadding()` 仍让开系统手势区，每项仍保留 48dp 可点高度。dock 面色为 `palette.surface` 90%→74% 渐变 + 1dp `themeBorder`；选中项为 `palette.accentStrong` 实心胶囊 + `palette.buttonContent`，未选中为 `palette.muted`，颜色用 `animateColorAsState` 过渡，随时间色带 / 手动明暗自动换色。
- 作品库：`WorksBookshelf.kt` 继续主题渐变背景，`works.chunked(3)` 三列一排、层板用 `accentStrong` 渐变，封面约 0.72 比例带纸页边 / 书脊暗部 / 顶部高光；无真实封面时用 `accentStrong → accent` 布面和衬线首字。`0.17.1` 去掉了封面右上角的圆点菜单：封面完整露出，无按钮、无渐变遮罩。每部作品从上到下为封面、最多两行标题、`N 个字幕`、主按钮，以及主按钮下方的小字 **「管理」** 文本按钮；点「管理」才展开 DropdownMenu：改名 / 换封面 / 重新扫描 / 删除。页尾提示改为「点作品下方的「管理」」。
- 文案恢复为「听 / 作品 / 字幕」语义（「书架」只是视觉风格）：页标题回到 **作品库**，标题句「把作品和字幕，收在一处。」，说明「选一部作品开始跟随后，回到主界面看匹配字幕；需要悬浮窗时，在主界面再打开。」；`N 部作品` / `尚无作品`，激活角标「跟随中」，计数「N 个字幕 · 当前作品」，按钮「开始跟随 / 停止跟随」。0.17.0 初版的「我的书架 / 在读 / 借书卡 / 藏书 / 每本书」等可见文案全部移除。当前作品上方的摘要卡（代码 `ActiveWorkBanner`，原 `ActiveReadingSlip`）改为「当前作品」/「当前作品 · 悬浮字幕已开启」，去掉「读」字圆徽；手动匹配 / 恢复自动匹配、当前曲目、匹配结果、等待播放文案与逻辑不变。
- 空状态：虚线书形占位 + 「还没有作品。」+「添加第一部作品」+ 文件夹说明；顶部「添加作品」仍是主操作，「支持 LRC · VTT · TXT」保留。所有 action 仍调用原来的 `WorkLibraryStore` / `WorkSubtitleMatcher` / `OverlayService`，数据模型、权限、网络均未变，也没有新增图片资源。
- 验证：78 个 JVM 单元测试通过；`lintDebug` 0 error（36 warning / 9 hint）；`assembleRelease` 成功；签名证书仍为 `75c2eac6b13db063532a30132fc72363ed596d646a18438e12280e4ab8d26622`。正式包 `D:\LrcHud-keys\lrchud-0.17.1-release.apk`，9,385,502 bytes，SHA-256 `44A8FD62BBA8A0E54F2E218E7459187A1DDF7A6FFC9BE3EA0EA8292919A9EE67`；手机同签名覆盖安装为 0.17.1（versionCode 28，`pkgFlags=[ HAS_CODE ALLOW_CLEAR_USER_DATA ]`）。0.17.0 的正式包保留在 `D:\LrcHud-keys\lrchud-0.17.0-release.apk`，没有发布 GitHub Release。
- 真机（iQOO Neo10）验证：紧凑 dock 在主界面 / 作品库 / 设置页均显示；`字幕 → 作品 → 设置 → 作品 → 字幕` 的四步切换与系统返回都落在正确页面；作品库封面无遮挡，「管理」菜单可展开；0.17.0 已检查的正午、夜间配色仍成立。用户作品与封面未改；时区保持 / 恢复 `Asia/Shanghai`，`auto_time_zone=1`，手机停在主界面、自动主题。截图含用户作品封面，只留在本机验证目录，不进入仓库。

### 单 Activity 动画分页与受控横滑（0.17.2，2026-12-18；其中拖动跟手说法已被 0.17.3 撤回）

- 用户反馈 0.17.1 的页面切换生硬、方向不对（从最右「设置」点左上「作品」仍从左往右），并希望可以横向滑动屏幕切换，但不能太灵敏以免看字幕时轻触/轻扫误切。0.17.1 的「多个 Activity + `switchLrcTab` + CLEAR_TOP」方案已删除；本版只改导航与动画，不改业务逻辑。
- 新增 `ui/navigation/LrcHudApp.kt`：`MainActivity`、`WorksActivity`、`OverlaySettingsActivity` 都只设置 `LrcHudApp(startTab=...)`（默认字幕、作品、设置）。`LrcHudApp` 用 `HorizontalPager(rememberPagerState, pageCount=3)` 在同一 Activity 内承载三个页面；`LrcPreviewScreen` 改为接收 `onOpenWorks`，不再自己用 Activity 启动作品页；Works / Settings 不再各自绘制背景或底栏。全屏 `LrcBackdrop` 和 `LrcBottomBar` 现在由 `LrcHudApp` 统一提供，跳过 Activity 过渡，所以滑动时底栏不动、渐变也不会在底部接缝处接不上。
- 点击底栏：`goToTab` 用 `pagerState.animateScrollToPage`，`tween(300ms + 额外跨页数 × 80ms, FastOutSlowInEasing)`。页面序号 SUBTITLES=0、WORKS=1、SETTINGS=2，方向自然正确：去序号更大的页面（向右）新页从右侧入、旧页向左退；去序号更小的页面（向左）新页从左侧入、旧页向右退。从设置点作品再也不会出现反方向的 Activity 入场。
- 横滑：`HorizontalPager(userScrollEnabled=false)`，由 `Modifier.pointerInput` 的 `detectHorizontalDragGestures` 接管。横向拖动时用 `pagerState.dispatchRawDelta` 试图让页面跟手（实际 `dispatchRawDelta` 返回 0，拖动期间不跟手；已由 0.17.3 修复）——最多拉 80% 一页，单手势最多去相邻一页；松手后**只有累计拖动达到 88dp（360dp 屏宽约 24%）才换到该方向的相邻页面**，不足则滑回起始页。**不根据速度加速换页**：短慢/快短的轻扫都无效（真机 110px/600ms 与 200px/80ms 的短划均留在字幕页）；明确长拖（400px/300ms）才能切换。到最左/最右边界再外拖不移动。纵向列表滚动与设置页滑块由子控件优先消费；真机在设置页拖动最大字号滑块 18→23 时页面未被误切，随后已点回原值 18 sp。
- 返回：`BackHandler` 在当前页不是 `startTab` 时用同一 `goToTab` 动画回 `startTab`；MainActivity 的 startTab 是字幕，因此作品/设置返回回字幕；从通知打开的 OverlaySettingsActivity 也是 `LrcHudApp(startTab=设置)`，其设置起点按系统 Back 结束 Activity。三个 Activity 入口都仍可用；`LrcNavigation.kt` 只剩共享枚举与 dock，`switchLrcTab` / Activity imports 已移除。
- 悬浮字幕保持原行为：原来的 `OverlaySettingsActivity.onResume/onPause` 全局 token 已去掉，改由 `LrcHudApp` 在 `activeTab == SETTINGS` 时用 `LifecycleEventObserver` 注册 `pager-settings` token，仅 Activity RESUMED 时 `OverlayService.setUiTouchSuppressed(..., true)`，切走或 ON_PAUSE 恢复。手动白昼/夜间主题、7 段自动色带、作品存储均未改动。
- 验证：`testDebugUnitTest` 78 个通过；`lintDebug` 0 error（36 warning / 9 hint）；`assembleRelease` 成功；签名证书仍为 `75c2eac6b13db063532a30132fc72363ed596d646a18438e12280e4ab8d26622`。正式包 `D:\LrcHud-keys\lrchud-0.17.2-release.apk`，9,385,502 bytes，SHA-256 `6F1E55467579D5EDB636AF0CDA14EF6DB8384E29E2888C7306C2BC99C8743FB9`；手机同签名覆盖安装为 0.17.2（versionCode 29，`pkgFlags=[ HAS_CODE ALLOW_CLEAR_USER_DATA ]`）。
- 真机（iQOO Neo10）：点底栏作品后仍为同一 `MainActivity`，页面平滑切换；当时把松手后动画中的截图误当成拖动中的跟手证据；录屏逐帧复核确认拖动中画面不变，跟手已由 0.17.3 修复；反向长拖/多点切换正确；短慢拖、短快划均不换页；设置页滑块操作正常。测试结束恢复 `Asia/Shanghai`、`auto_time_zone=1`，字号恢复，作品/封面未改，手机停在主界面、自动主题。

### 拖动真正跟手：三页胶片与 0.17.2 结论修正（0.17.3，2026-12-18）

- 用户反馈 0.17.2 的拖动「等松手才滑过去」。录屏逐帧确认：手指拖动约 1.5 秒期间画面不变；`LrcSwipe` 诊断显示 `pagerState.dispatchRawDelta` 返回 `0.0`，`currentPageOffsetFraction` 一直为 `0.0`，只有 `onDragEnd` 的 `animateScrollToPage` 才移动。0.17.2 记录里那张拖动中的截图实际在松手后的动画段，之前「pager 跟手」的结论撤回。
- 0.17.3 去掉 `HorizontalPager`，改为 `LrcHudApp` 里的三张全宽页面组成横向胶片。唯一状态 `pageOffset`（页单位，0/-1/-2），`detectHorizontalDragGestures` 的每个 `dragAmount` 直接累加到 `totalDrag → pageOffset = startOffset + totalDrag / pageWidth`，Row 的 `.offset { IntOffset(...) }` 在布局阶段平移。松手只从**当前偏移** `Animatable.animateTo` 剩余距离（300ms + 额外跨页 × 80ms，FastOutSlowInEasing），不再从起点重播。`selectedPage` 从 `-pageOffset.roundToInt()` 派生，底栏高亮、触摸抑制、返回共用同一状态，避免内容和选中项不同步。
- 阈值仍是 **88dp**（该机 308px，约 24% 屏宽），低于阈值回弹，达到且有邻页才切；单次最多离开起点 0.8 页，边界 clamp，不看速度。拖动中新的按下会取消正在进行的吸附动画并从当前偏移继续。
- 排查/修正：`BoxWithConstraints` 里的 `requiredWidth(3页)` 会被 SizeModifier 居中，首张落在 x=-1260px，表现为初始显示作品页却高亮字幕。外层加 `.wrapContentWidth(align = Alignment.Start, unbounded = true)` 并显式 `contentAlignment = Alignment.TopStart` 后，日志确认三页根坐标 `0 / 1260 / 2520 px`，无用户封面的初始截图正确显示「从一部作品开始」。
- 真机验证：在字幕页做 900→200px / 1500ms 的慢拖，`offset` 日志 `-5, -10, …, -413 …` 逐帧递增；拖动中截图可见字幕页被向左推开、作品页从右侧同步进入，松手后停在作品页且底栏高亮「作品」。在作品页做 250→450px / 80ms 的短快右划，偏移最终回到 -1260px，仍停作品页；做 250→750px / 300ms 的明确右拖，偏移最终回到 0px，回到字幕页。之后仅移除临时 `LrcFilm` 诊断日志，无行为改动。
- 最终 `0.17.3`：`testDebugUnitTest` 78 个通过，`lintDebug` 0 error（36 warning / 9 hint），`assembleRelease` 成功；`apksigner verify` 通过，证书仍为 `75c2eac6b13db063532a30132fc72363ed596d646a18438e12280e4ab8d26622`。正式包 `D:\LrcHud-keys\lrchud-0.17.3-release.apk`，9,385,502 bytes，SHA-256 `E97FA7D0583E6B8E9809A56F004264E1CAE5F2FDEC0BDE92D407192B708D050C`；本机构建产物同字节，覆盖安装为 0.17.3（versionCode 30，非 debuggable）。0.17.2 APK 保留未覆盖。

### 悬浮字幕雾面玻璃与扩展字色（0.18.0，2026-12-18）

- 需求：悬浮字幕可选颜色与字体太少，悬浮窗太简陋；希望重新设计但不花哨，因为他会在其他应用上方显示，同时考虑护眼、模糊透明渐变色背景。设计方向定为「安静的深色雾面玻璃字幕卡」：保持单块字幕为中心，不加插画、角色或循环动效，四款低饱和底调（暮紫默认 / 暖茶 / 松墨 / 夜蓝）只在设置里手动选。
- 新增 `overlay/OverlayAppearance.kt`（16 色、4 底调、7 字形目录）。保留旧 8 个 ARGB 与旧 4 个字体 id；新增稳重中黑、紧凑窄黑和内嵌的 LXGW WenKai Lite v1.522（OFL 1.1，资源 `app/src/main/res/font/lxgw_wenkai_lite_regular.ttf`，SHA-256 `140C99BA4E28E817CEC49BF82A0C5FCDC4FE633FB9DFDA16D0EE8D59A8545F15`，许可 `docs/licenses/LXGW-WenKai-Lite-OFL.txt`，`THIRD_PARTY_NOTICES.md` 已署名）。没有保存过颜色时默认暖白 `#FFF3DD`；旧用户已有颜色继续保留。
- 新增 `overlay/OverlayGlassDrawable.kt`：不再用旧的亮紫 GradientDrawable。每帧绘制三段深色半透明渐变、两处交叉柔光、顶部 sheen、固定种子细颗粒、亮边，以及中心更浓的径向 veil；全部局部绘制。**仍未启用真实系统窗口模糊**（本机验证它会模糊整个下层应用），所以这是亚光/雾面风格的透明渐变，不是实时模糊背后像素。
- `LyricOverlayView`：橘色短柄换成随底调染色的 36×3dp 柔光短柄（保留 22dp 拖动热区）；右下斜纹换成细线圆角折角（保留36dp热区）；当前/上下文文字加向下暗影，上下30dp渐隐。新的 `FadingRecyclerView` 用 saveLayer+DST_OUT；修复 lint 的 Path/渐变每帧分配（复用 Path，shader 只在尺寸变化生成）。滚动、自动字号、3秒回中、点击穿透、服务监听逻辑不变。
- 设置页 `OverlaySettingsScreen` 增加顶部真实 `LyricOverlayView` 预览、两行8色（带名称与选中环）、横向真实字形样例卡片（AndroidView TextView 使用同一 Typeface）和四张玻璃底调渐变卡。预览调用 `setInteractive(false)`；实测仅设 `RecyclerView.isEnabled=false` 时纵滑仍会滚动预览内部，随后在根视图 `dispatchTouchEvent` 直接返回 false，重测从预览内部起手的纵滑会滚动设置页且预览保持居中。
- 玻璃浓度：`MIN_BACKGROUND_ALPHA=0.88`、`DEFAULT=0.90`、`MAX=0.97`；旧的54%/42%等较低存值读取时提升到88%。这是有意的可读性取舍：在亮色且有密集深色文字的系统设置页上，低浓度会让底层字透出并与字幕竞争；0.18.0候选逐步调到0.88–0.90并把中心 veil 提高到56%，确认底层字仍隐约透出但不再抢读。
- 真机 iQOO Neo10：实际服务经主界面按钮启动，覆盖在系统设置包上时当前句/上下文清晰，暗影与渐隐可见；在设置页选薄荷 + 暖茶时真实悬浮窗即时变色变底调；恢复旧配色与字体后停止服务，回到字幕主界面。拖动新短柄窗口 `y=815→925→814`；拖动新折角 `1125×535→1085×505→1125×535` 恢复，原有窗口位置/大小基本保持（1px 取整差）。测试后用户原有备份里的暖白、等宽、暮紫设置已还原；服务已停（`isForeground` 0）。
- 最终验证：84 个 JVM 测试通过（新增6个外观目录/范围测试），lint 0 error / 38 warning / 9 hint，release 构建成功，证书哈希 `75c2eac6b13db063532a30132fc72363ed596d646a18438e12280e4ab8d26622`；正式包 `D:\LrcHud-keys\lrchud-0.18.0-release.apk` 17,600,134 bytes SHA-256 `66368BC346EB59880495D416F4DF0D0D928CB0D608F9461F8773F36C3244C732`；手机 versionCode31/0.18.0、pkgFlags HAS_CODE ALLOW_CLEAR_USER_DATA（非 debuggable），停在主界面。

### 连接测试：确认无误后清空读数并停止轮询（0.18.1，2026-12-18）

- 用户看到测试页「距上次位置更新」的毫秒数一直增加（截图约 2 小时 1 分 55 秒）。核对 `ProbeScreen` 每 250ms 读取一次 `MediaSessionProbe`，`距上次位置更新 = sampledElapsedMs - lastPositionUpdateElapsedMs`；暂停时 DLsite Sound 不刷新位置时间戳，所以这是读取时间与旧时间戳的差，不是播放计时，也不是错误。
- 0.18.1 在 `ui/probe/ProbeScreen.kt` 把暂停时的该行改为静态说明「已暂停，位置未变化」；只有播放中才用可读时长 `formatUpdateAge`（毫秒/秒/分秒/小时分）。新增 `ui/probe/ProbeStatus.kt` 的 `isProbeSuccessful`：通知使用权、无错误、找到 DLsite Sound 会话且 playbackState 非空且非 STATE_NONE 即测试通过（暂停也是通过，因为验证的是能读取状态和位置）。
- 通过后卡片显示「测试无误，确认并重置」；点击后先清空本次 `MediaSessionProbeState` 并停止 `LaunchedEffect` 轮询，再显示「测试通过」回执（说明读数已重置、轮询已停止、不会再继续计时）。回执提供「完成」返回主界面和「重新测试」；重新测试从空白状态重新采样。重置仅作用于本页临时数据，不停止、恢复或修改 DLsite Sound。
- 真机验证：从「更多 → 连接测试」打开，暂停的 DLsite Sound 显示测试通过按钮，计时行已为「已暂停，位置未变化」；点击确认后显示通过回执并停止采样；「重新测试」重新读到同一暂停状态和 00:15.575；再确认后点「完成」回到主界面。新增 3 个测试，覆盖播放/暂停通过条件、缺失权限/会话/状态不通过及可读时长格式；总 87 个通过。

### 连接测试实时读数恢复与主入口 singleTask（0.18.2，2026-12-18）

- 用户反馈 0.18.1「距上次位置更新」失效。确认原因：0.18.1 在暂停分支把它换成静态提示「已暂停，位置未变化」，丢掉了诊断数值。0.18.2 撤回该分支，测试进行时恢复原始实时读数 `sampledElapsedMs - lastPositionUpdateElapsedMs`，每 250ms 更新（暂停时也继续增长，因为它表示距 DLsite 上次推送位置的时间，不是播放计时）。确认并重置仍保留：点后清空 `MediaSessionProbeState`、`polling=false`、显示回执；`重新测试` 会从空状态恢复轮询。`ProbeStatusTest` 保留播放/暂停通过条件与缺权限/会话/状态失败共 2 个测试，计时格式辅助及测试已删，总 86 个通过。
- 用户反馈切到最近任务时 LrcHud 卡片不见。检查：主进程仍存活，`dumpsys activity recents` 中 LrcHud 是 Recent #0、`isForceExcludedFromRecents=false`，没有 crash/FATAL/ANR；但任务栈异常膨胀为 9 个交替的 MainActivity/ProbeActivity（多次由测试脚本 am start 重入造成），OEM Recents 不显示该卡片。清理测试产生的旧任务、清空一次最近任务列表（注意：这一步也关闭了用户此前暂停的 DLsite Sound 任务，之后已重新打开其应用，播放器回到首页；数据未清除）后，以真实 launcher 图标重新启动，最近任务中可见 LrcHud 卡片（图标、标题、主界面预览均正常）。
- 为防再次叠加：`AndroidManifest.xml` 的 `MainActivity` 增加 `android:launchMode="singleTask"`。验证从 ProbeActivity 在任务上方时执行 MainActivity 启动会复用已有任务并把 Probe 弹出，最终任务栈只剩 1 个 MainActivity；再次从桌面/通知进入不再新叠 Main。`ProbeActivity` 等其余入口保持 standard。
- 真机验证：安装 0.18.2 后连接测试页可打开；因排查时清掉了 DLsite Sound 的最近任务，其媒体会话暂时不再活跃，因此这次无法再次在页面上复看计时（待用户重新开始播放后可确认读数恢复）。代码已恢复为 0.18.0 同款实时表达式；主界面正常、LrcHud 在最近任务卡片可见。测试结束已停在主界面。

### 舍弃「距上次位置更新」诊断（0.18.3，2026-12-18）

- 用户再次反馈该项无效：播放中截图仍显示 `0 ms`，希望修不好就舍弃。确认 `lastPositionUpdateTime`/`sampledElapsedMs` 来自 DLsite Sound 的媒体会话，其刷新时机由播放器控制；把该值直接当测试页的可用性指标会得到暂停时一直增长、播放中常为0的误导结果。此前在暂停静态提示与实时毫秒数之间的改动也没有形成一个稳定有用的诊断，因此不再继续投入。
- 0.18.3 从 `ProbeScreen.kt` 彻底移除「距上次位置更新」InfoRow，从 `MediaSessionProbeState` 和 `readMediaSessionProbe` 移除只供该行使用的 `lastPositionUpdateElapsedMs`、`sampledElapsedMs` 字段/赋值，测试构造器不再传这些字段。`DlsiteSessionTracker` / `PlaybackPositionCalculator` 中用于实际字幕同步的高频位置时间戳是另一条独立路径，**未改动**。
- 其余测试内容保留：通知使用权、DLsite Sound 会话、播放状态、当前位置、按系统时钟估算、总时长、播放速度、可拖动/倍速、当前活动会话数量、通过后的确认并重置、停止轮询、通过回执、完成/重新测试；0.18.2 的 `singleTask` 也保留。
- 真机验证：安装 0.18.3 后打开会话连接测试，卡内只剩有效状态与进度字段，底部直接是「测试无误，确认并重置」，已无「距上次位置更新」和毫秒计时；截图为暂停状态下无该行。按返回回到主界面，overlay 服务未启动。86 个 JVM 测试通过，lint 0 error（38 warning / 9 hint），APK 17,600,158 bytes，SHA-256 `B3A3ED623D866F52B06B6184B92500A29251703C68FBC7DD2F9456128AFD6CA6`，versionCode 34/0.18.3。

### 使用教程 UI 重做与内容更新（0.19.0，2026-12-18）

- 用户确认只剩使用教程 UI 优化，随后指出教程页猫图案碍眼、首版重写文案过于抒情且不说明功能。最终版本不保留任何猫角色或模板化装饰插画：删除 `ui/components/CatMotif.kt`（原仅教程引用，无其他业务引用），封面改为同心声轨、虚线轨道与圆头波形组成的聆听圆盘；其他页用实际底栏图标、真实 `OverlayGlassDrawable` 暮紫玻璃预览、16 色调色板、四款玻璃底色和时间色带做示意。`docs/ui-refresh.md` 中的 CatMotif 条目属历史记录，已注明移除。
- 新教程为六章暖纸色小册（360×800dp 真机验证）：Surface 圆角 32dp、宽度最多 480dp、高度最多 720dp，在设备可用窗口内填满；顶部固定品牌抬头「幕读 LrcHud」、页码和关闭，正文独立纵向滚动，底部固定章节轨与主按钮。「欢迎 / 开始 / 页面 / 悬浮 / 外观 / 说明」用 `Role.Tab` 语义并可点选任意章节；主按钮首屏「开始了解」、中间「下一步」、末页「开始使用」；非首屏左侧有「上一步」。章节切换用 220ms Crossfade；正文与控制不互相滚动。正文溢出时仍可滚动，但本次六页在当前字体大小下均完整显示、没有文字裁切或孤立字。
- 可见文案全部为直白功能说明：封面「欢迎使用幕读」；后半部分为「三步开始使用」「三个页面分别做什么」「悬浮字幕怎么用」「外观设置」「隐私与使用说明」。悬浮窗示例的中心文案为「当前句 · 居中高亮」，上下为「上一句示例」「下一句示例」，不写与功能无关的抒情句。原先四页里过时的「悬浮设置」「橙色短条/斜纹」「首页悬浮设置」等均已换成当前控件的名称与作用：设置页；顶部短柄移动、右下折角缩放；点击穿透；7 种字体 / 16 色 / 4 种玻璃；应用自动 / 白昼 / 夜间七段色带；作品库添加文件夹、管理改名封面重扫删除、按章节匹配；长拖约四分之一屏宽翻页且快划轻扫不算；连接测试确认/重置只清测试。
- 真机（0.19.0 / versionCode 35）逐页截图检查全部六页；验证底部章节从第1页点「外观」会到第5页（读到「外观设置」），点「页面」到第3页；「上一步」从第3页回到第2页；点「说明」到第6页后「开始使用」关闭并回到主界面，主界面按钮与底部 dock 正常；再次从「更多 → 使用教程」打开从 01/06 封面开始；点「关闭」也能收起。测试结束停在主界面，overlay 服务未启动，用户数据与播放不变。
- 86 个 JVM 测试通过，lint 0 error（38 warning / 8 hint，比 0.18.3 少 1 hint），APK 17,632,926 bytes，SHA-256 见最终构建；提交与归档见 README / releasing。

### 全面稳定性检测、修复与发布整理（1.20.0，2026-12-18）

- 审计入口：3 个只读子审查（服务/媒体会话生命周期、持久化/文件输入、Compose 生命周期/状态）加主审；`git ls-files`/未跟踪/忽略目录/归档/设备历史日志核对。设备 Dropbox 历史仅一条 LrcHud 崩溃：2026-12-16 v0.9.0 `LyricOverlayView.measureItemHeight` NPE（TextView 无 LayoutParams）；当前视图在构造时显式设置 `ViewGroup.LayoutParams` 且后续多次重写测量路径，当前版本无对应崩溃，无 ANR 记录。
- 服务稳定性：`OverlayService` 增加单线程 worker，启动时从 `works.json` 读取 active work 与解析手动缓存移出主线程，切歌解析同样在 worker 上完成并用 `sourceGeneration`/`documentGeneration`/track key 防陈旧结果覆盖；播放中 50ms ticker，隐藏或非播放约 1s，并立即响应状态/文档完成；新增作品已不存在状态，不再回退旧 `overlay.lrc`；标题为空时隐藏旧章节字幕；`resizeInProgress` 保护手势尺寸不被几何刷新回滚，结束再持久化。
- 持久化和输入：`OverlayLrcStore.save` 与 `WorkLibraryStore.saveCover` 改为临时文件+fsync+原子替换，前者串行；手动开始悬浮改在 IO 协程保存并捕获失败，权限回调/后台启动失败不再崩。工作库校验 `version==1` 与 works 数组、加载失败回退备份；`normalizeWorks` 修复空/重复 ID、重复字幕路径、清理悬空手动绑定；新增 `rename`/`replaceCover` 在锁内合并元数据，避免 UI 快照覆盖并发变化。扫描加已访问目录集合、最多128目录/8层/500字幕/16M字符，处理重复 display name、注入斜杠并用可读的 `(2)` 后缀去重；`isCancelled` 让离开页面尽快停止；重新扫描有任何读不到的字幕就保留旧库和绑定。
- 生命周期与状态：`LocalLrcPageActive` 仅活动顶层页为 true；主预览(active work 400ms、媒体探测100ms、服务500ms)、Works(1s)、Permissions(1s)、Probe(250ms) 用 `repeatOnLifecycle(STARTED)` 且在非活动页停止；媒体探测/权限状态读取移入 IO（主线程不阻塞）；`Permission` 更新在恢复时重读偏好，服务拖拽过的宽高不会被旧滑杆值写回。导航页偏移用 rememberSaveable；教程和设置使用独立 UUID 触摸令牌，服务静态集合跨重建保留，教程 ON_PAUSE 还原触摸、ON_RESUME 抑制。
- 交互容错：Works 的改名/删除/手动绑定/清绑定/封面流程区分 CancellationException 并显示 I/O 失败消息，不崩进程；待选的改名/封面/删除/手动匹配 ID 与改名文本用 rememberSaveable。手动选文件加载带 `manualPickPending` 与加载开始时的 active work 快照，`PreviewSourceRules.shouldManualFileTakeOver` 只在当前 picker 结果且 active work 未在此期间变化时接管；恢复的旧 URI 不再清掉后来跟谁的作品。旧 overlay 文件的跨页重启更新失败改为 Toast。
- 隐私与备份：`AndroidManifest` 显式 `fullBackupContent=false`、`dataExtractionRules=@xml/data_extraction_rules`，规则对 cloud-backup 与 device-transfer 排除 root/file/database/sharedpref/external/device_* 域；删除未使用的模板 `backup_rules.xml`。字段内容仍全本地，未新增网络权限。
- 清理与归档：`docs/icon-concepts` 75项/约18.6MB 的未采纳图标探索稿打成 `D:\LrcHud-keys\archive\design-history\icon-concepts-2026-12-18.zip`（9,082,744 bytes）并从工作树移出；26个旧正式 APK 移入 `D:\LrcHud-keys\archive`，根目录只留1.20.0候选、签名材料与 `SHA256SUMS.txt`（27个APK哈希）。临时 QA 包/合成字幕、外部 inspect 临时目录清除。最终验证后停 Gradle daemon 并删 `.gradle`、`.kotlin`、`build`、`app/build`。
- 验证：`testDebugUnitTest` **97通过/0失败**（新增预览接管规则3例、工作库归一/路径去重4例、二进制原子写1例、兼容报告格式3例）；`lintDebug` **0 error、37 warning、9 hint**（无 error；新增两项为 KTX 风格建议）；`assembleRelease`/`assembleDebug` 成功，签名证书不变。1.20.0 候选安装到真机（覆盖0.19.0，数据保留），启动成功，原 active work/12字字幕等界面仍在，Works/Settings 页面可用，无 FATAL/ANR。另建独立 `.qa` debug 包（同签名仅debug后缀 `applicationIdSuffix = ".qa"`，不改 release），用合成字幕实际启动前台 OverlayService，验证 `app=ProcessRecord`、`isForeground=true`、窗口存在、同进程重复启动仍同PID且仅1个ServiceRecord、无 FATAL/ANR；QA包装完即卸载，真实数据未动。
- 本轮尚未完成/保留项：未在真实 DLsite Sound 上重新做长时间播放/切章/后台杀进程恢复回归（本轮服务实测是 QA 手动字幕路径，跟随作品路径的异步加载只经代码检查/编译/正常工作库界面恢复验证）；未引入 Android instrumentation 测试（现有/新增仍为 JVM 测试）；持久化 URI 授权在删除作品时释放、断链后的重新授权、孤立封面的启动清理、把字幕正文从 works.json 拆分以支持超大作品库仍未实现，列为后续候选，不阻塞本次发布。

### 兼容性升级（1.20.0，2026-12-18 晚）

- 新增 `ui/compat/CompatibilityReport.kt`、`CompatibilityScreen.kt`、`CompatibilityActivity.kt`，入口「更多 → 兼容性检测」。页面只在本地读取并每秒刷新：应用版本、Android版本/API/安全补丁、厂商/品牌/型号/设备代号/构建号/ABI、可用窗口dp/最小宽度/密度/字体缩放/方向、悬浮窗/通知使用权/通知权限/电池优化、DLsite Sound包版本及活动/DSLite会话数、播放状态、读取错误、前台服务静态状态。Button「复制诊断信息」写系统剪贴板并显示「已复制到剪贴板，可直接粘贴发送。」；另有应用信息兜底按钮。报告生成器不含作品名、歌词、字幕文件名、进度或账号字段。
- Manifest新增 `<queries><package android:name="jp.co.eisys.dlsitesound" /></queries>` 使 Android11+ 包可见性允许读取DLsite版本；新增未导出 CompatibilityActivity。权限页补充 OriginOS/HyperOS/One UI/ColorOS/MagicOS 名称差异提示，保留已有的 overlay/通知/电池 intent 兜底到应用信息；兼容性入口只从主页 More 打开，不增加主界面负担。
- 测试机在晚些时候实际报告 **Android 17 (API 37)**（构建 PD2425E_A_17.2.13.2.W10，安全补丁2026-11-01），DLsite Sound 2.26.2 (668)，屏幕360×800dp，密度560，字体1.00×，arm64-v8a。1.20.0修复版成功覆盖安装后启动、原活动作品/主题、Works/Settings、新诊断页正常；兼容页实际显示上述真实值、复制按钮成功出现确认消息，无 FATAL/ANR。此结果增强 Android17 兼容证据，但不能代表其它ROM。
- 单机压力测试：临时 `wm size 1120x2520` + 字体1.30，使窗口约320×720dp；主页仍可用但顶栏 More「···」被挤成竖排三个点。改为 `LocalWindowInfo.containerSize` + `LocalDensity` 判断宽度<380dp时隐藏装饰性 ""LrcHud"" 副品牌，More单行；重建安装后用同一模拟配置复测，顶栏恢复水平「···」，主导航/主内容/底部dock完整。随后 `wm size reset` 与字体1.0恢复，真实显示1260×2800/560dpi/1.0。诊断页在320dp/1.3×下仍可滚动且文字可读。未在第二台真机或独立模拟器验证其他Android版本/OEM。
- 文档：新增 `docs/compatibility.md`，列实测设备/分档（Android17实测、原生Android13–16较有希望、国产定制需专项、Android11–12有兼容路径、Android8–10不推荐、<8不支持、iOS/鸿蒙NEXT不支持）、风险及验证步骤。明确 iOS 需独立重写且系统不允许等价的后台歌词悬浮，不能安装此APK。
- 最终重建验证：97 JVM tests pass/0fail，lint0error37warn9hint；release/debug均成功，签名不变；最终APK 17,661,498 bytes，SHA-256 `AFD69CE7D22131F6F5EFC2CA6A1050ED7F45A2ACB9ACF5A2E3A55A204E51ED07`。最终APK与校验清单已随 GitHub Release v1.20.0 上传。

### 发布前最终视觉调整：耳机改为 DLsite Sound 紫（1.20.0）

- 用户确认发布日期前补充要求：把主界面品牌橘猫戴的青绿色耳机换成 DLsite Sound 的紫色，才算完成。该猫是 `drawable-nodpi/ic_brand_cat_large.png`（空/等待态中心，1024×1024）和 `ic_brand_cat.webp`（顶栏，192×192）；桌面/自适应图标本来是已选「呼噜波·余晖」紫色耳机，不改。
- 从真机已安装 DLsite Sound 2.26.2 (668) base.apk 提取 launcher 图标采样：深紫背景 y方向平均约 `#3F2161`→`#221843`，色相约268°。使用 Pillow 对两资源中 HSV 色相0.38–0.62、s≥0.10且G>R的像素重着色为目标色相268°、S按原×0.62/0.706（上限0.72）、V×0.78；不触碰橘色/棕色/米色与透明通道。大图44,724像素、小图1,758个映射；之后强青绿残留0，紫色像素44,664/1,740；小图alpha字节完全一致。保存为大图RGB PNG（111,717 bytes）与无损RGBA WebP（25,778 bytes）。
- 真机安装最终候选并重启，截图确认顶栏小图标与中心等待态橘猫均为明显DLsite紫，与暖橘猫脸/米色背景对比清楚，无青绿残留；同一资源在多个状态复用。图标证据见 `docs/icon/README.md` 最后新增节；旧图在git历史与archive备份zip中。
- 最终重建：`testDebugUnitTest` **97通过/0失败**，`lintDebug` **0 error / 37 warning / 9 hint**，`assembleRelease`成功，签名验证通过（证书SHA-256 `75c2eac6b13db063532a30132fc72363ed596d646a18438e12280e4ab8d26622`）。最终 APK **17,661,498 bytes**，SHA-256 `AFD69CE7D22131F6F5EFC2CA6A1050ED7F45A2ACB9ACF5A2E3A55A204E51ED07`。

## 已知限制与下一步

未完成/未验证：

- 长时间运行稳定性，尤其是进程被系统终止后的恢复；
- 分屏、自由窗口和复杂多窗口场景；
- GitHub Release 已发布 v1.20.0：<https://github.com/Orange-Cat624/LrcHud/releases/tag/v1.20.0>；正文 `docs/releases/1.20.0.md`，资产 `lrchud-1.20.0-release.apk` 与 `SHA256SUMS.txt`；
- 0.15.0 已提供 `<monochrome>` 图层；尚未在多个第三方桌面逐一验证 Android 13+ 系统主题图标的取色效果。
- 歌词平滑滚动的 debug 预览已验证；真实 DLsite Sound 播放会话下还需重新体验一次，尤其是连续短句、暂停/继续、拖动进度和倍速变化。
- 作品字幕夹的初始章节匹配、手动绑定/恢复已验证；0.13.1 已修复并真机验证该页的悬浮窗拖动、缩放。尚未在 DLsite Sound 中实际切到下一章看自动切换。作品库当前添加了 3 部真实作品（原有 1 部 12 个 LRC；测试时新增 1 部 VTT-only 7 个字幕、1 部 TXT-as-WebVTT 3 个字幕），其余含字幕作品需要从界面继续添加；尚未逐部验证特殊命名。

下一步建议：

1. 在真实 DLsite Sound 播放中回归一次 0.18.3 的主界面、实时同步和悬浮字幕，确认自动色带和紧凑 dock 不会遮挡歌词 / 控件，并确认真实字幕页面上的纵向滚动 / 横滑手势互不冲突；目前是在空状态页和作品库验证的新 UI，播放中的主界面、当前作品摘要卡的当前曲目 / 匹配态还需要真实播放回归；
2. 正式发布 v1.20.0 已完成：main 与 tag v1.20.0 已推送，GitHub Release 已创建并上传 APK / SHA256SUMS；后续仅需关注反馈与下一版本；
3. 在真实播放中用“下一首”确认作品切章后自动切换，并继续添加、校验其余作品；
4. 继续处理进程恢复、分屏等已知限制。

## PC 端 WhisperJAV 流水线

- 2026-12-17 在开发电脑安装了 WhisperJAV 1.10.4（`D:\projects\LrcPress\runtime\WhisperJAV`），GPU 为 RTX 4060 Laptop 8GB，PyTorch 2.11.0+cu130；`whisperjav --check` 通过。
- 官方安装器因下载 PyTorch 时的 TLS 网络问题失败，之后用校验过 SHA-256 的阿里云 PyTorch 镜像 wheel 手动补齐；因此 Windows“已安装应用”没有登记也没有官方卸载程序，桌面/开始菜单快捷方式已手动建立。
- Windows 桌面伴侣「LrcPress · 幕读字幕工坊」已于 2026-12-17 独立开源到 <https://github.com/Orange-Cat624/LrcPress>，本机源码在 `D:\projects\LrcPress`；LrcHud 仓库不再包含桌面伴侣源码。
- 批量流水线：递归找作品文件夹音频 → WhisperJAV 日语转写为 SRT → WhisperJAV 翻译 CLI 译成中文 → 转成同名 LRC。默认 `balanced`、`aggressive`、DeepSeek 翻译（需要 `DEEPSEEK_API_KEY`），可换 Ollama。
- 2026-12-17 用 90 秒作品样本和完整 453.7 秒音频跑通默认 `large-v2` + DeepSeek 的真实流程（完整音频生成 57 行 LRC；DeepSeek 需直连绕开系统代理；默认模型已下载并校验）。桌面图形界面「LrcPress · 幕读字幕工坊」（pywebview）已通过真实样本的选文件夹→开始→生成→完成页自动化冒烟。成功音频的 LRC 统一写入 `作品文件夹\字幕\`，并自动删除 SRT、`.subtrans`、`raw_subs`、运行清单等中间文件；旧位置 LRC 会自动迁移，完整作品文件夹已按新规则整理。用户反馈多章节作品整批处理也正常。界面已新增 Balanced / Fidelity 听写模式切换；Fidelity 用 30 秒样本实测通过，FireRedVAD（约 2.3MB）与 OpenAI Whisper `large-v2.pt`（约 3.1GB）已下载。详见 [whisperjav-pipeline.md](whisperjav-pipeline.md)。

## 注意

- 仓库中不包含任何私人音频或 LRC 字幕；
- 测试用字幕请放在被 Git 忽略的目录或手机临时目录，测试后清理；
- 用户手机上的 ASMR 文件位置和内容不应写入仓库或公开日志；
- 测试期间如果临时修改了系统权限或电池优化白名单，结束后要恢复；
- 测试机还留着以前为锁屏歌词开启的 vivo“锁屏显示”、系统“幕读”的“锁屏通知”和“显示锁屏通知详情”；0.13.2 已移除锁屏歌词，这些设置可以自行关闭，不影响正常悬浮字幕；测试期间临时开启的“后台弹出界面”已恢复关闭；
- 发布签名材料位于工程外的 `D:\LrcHud-keys`：
  - 密钥库：`lrchud-release.jks`
  - 密码备份：`CREDENTIALS.txt`
  - 一键备份压缩包：`lrchud-signing-backup.zip`
  - 0.12.0 正式包：`lrchud-0.12.0-release.apk`（同目录还保留 0.11.0、0.10.5、0.10.4、0.10.2、0.10.1、0.10.0 和 0.9.0 的正式包；0.10.3 的图标设计已撤回，没有保留待发布的正式包）
  - Gradle 本地签名配置：工程根目录的 `keystore.properties`（已被 Git 忽略）
  - 这些文件不能提交到仓库，也不能丢失；丢失后将无法给已发布的 APK 做同签名升级。
- 如果会话被自动压缩，代码、文档和 Git 提交仍然是可靠记录，不要依赖聊天记忆恢复细节。
