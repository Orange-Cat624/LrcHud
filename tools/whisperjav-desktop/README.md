# 幕读 · 字幕工坊

把作品文件夹变成 LrcHud「作品字幕夹」可读的 `.lrc`。这是 **LrcHud 的可选 Windows 桌面伴侣**，不是 Android APK 的一部分，也不随仓库分发 WhisperJAV、模型权重或任何 API Key。

流程只有三步：**WhisperJAV 在本机听写日语 → DeepSeek 把文字译成中文 → 写成 LRC**。界面会在一个安静的工作台里显示所选作品、三个阶段和实时处理记录，完成后只留下一个干净的 `字幕\` 文件夹。

## 功能

- 点击选择作品文件夹，递归发现 MP3、WAV、FLAC 等音频；显示音频数、章节数与格式。
- 默认 `balanced` + `aggressive`、Whisper `large-v2`、DeepSeek、简体中文、`standard` 语气。
- 界面设置并记住 DeepSeek API Key；Key 只保存在本机 `config\deepseek.key`，不会显示在页面、写入日志或字幕。
- 三阶段进度：听写日文 → 翻译成中文 → 写入 LRC；显示实时日志、用时与取消按钮。
- 更多选项：同名副本去重、只处理 MP3。
- 完成后可以打开作品文件夹、继续处理另一部作品。
- 中间文件自动清理；处理失败的音频会保留中间文件方便排查。

## 产物与清理

成功的音频，其 LRC 写入：

```text
作品文件夹\
├─ 原音频.wav
└─ 字幕\
   └─ 原音频.lrc
```

- 子文件夹里的音频会保留相对目录：`作品\第2章\a.wav` → `作品\字幕\第2章\a.lrc`。
- 幕读的 `WorkFolderScanner` 会递归读取这个 `.lrc`，匹配仍按文件名，因此把**原作品文件夹**导入「作品字幕夹」即可。
- LRC 写入成功后删除该音频的 `.ja.whisperjav.srt`、`.chinese.srt`、`.subtrans` 以及旧 `.lrc.bak_*`。
- 整次运行没有失败项时，再删除作品文件夹下的 `raw_subs\` 和 `whisperjav_run.json`。
- 有失败项时，保留该次运行的中间文件，便于重试或排错。
- 旧版本放在音频旁的 `<音频>.lrc` 会自动迁移到 `字幕\`，不需要重新转写；旧位置若有 `.lrc.bak_*` 也会在整理时清理。
- `--overwrite-lrc` 覆盖旧 LRC 前，会把旧文件备份到 `logs\lrc_backups\<timestamp>\`，不会在作品文件夹里留备份文件。

## 环境要求

已在 Windows 11、中文界面、150% 显示缩放、RTX 4060 Laptop 8GB 上实测。核心要求：

- Windows 10/11 x64 和 WebView2 Runtime（通常随 Edge/Windows 已有）
- **WhisperJAV 1.10.4**：使用官方 Windows 独立安装包或等价的 Python 环境，并完成它自己的 `whisperjav --check`
- 该 WhisperJAV Python 环境里有 `pywebview` 6.x（本机实测 6.2.1）
- 用于翻译的 DeepSeek API Key
- 首次听写会下载 `Systran/faster-whisper-large-v2`（约 3.1 GB）。模型缓存在用户目录的 Hugging Face 缓存里，不属于本仓库

CUDA 显卡推荐；没有 CUDA 时 WhisperJAV 会走可用的备选路径，但本项目只在 RTX 4060 Laptop / CUDA 环境验证过。

## 启动

在 Windows PowerShell 中，用 **WhisperJAV 环境的 Python** 启动：

```powershell
$whisperjav = 'C:\path\to\WhisperJAV'
$repo = 'C:\path\to\LrcHud'

# 启动窗口（会短暂出现一个控制台）
& "$whisperjav\python.exe" "$repo\tools\whisperjav-desktop\desktop_app.py"

# 或者无控制台启动
& "$whisperjav\pythonw.exe" "$repo\tools\whisperjav-desktop\desktop_app.py"
```

也可以给 `pythonw.exe` 创建桌面快捷方式，参数填 `"…\LrcHud\tools\whisperjav-desktop\desktop_app.py"`，图标用 `ui\app.ico`。程序会根据正在运行的 Python 自动设置 `WHISPERJAV_HOME`，所以 `desktop_app.py` 不必放在 `D:\App\...`。

如果该环境没有 `pywebview`：

```powershell
& "$whisperjav\python.exe" -m pip install pywebview
```

首次打开后：

1. 点「选择一部作品」，选择作品文件夹；
2. 点「设置 Key」，填入自己的 DeepSeek API Key（以后会自动读取）；
3. 点「开始生成字幕」，等待完成；
4. 点「打开作品文件夹」，把它导入幕读的「作品字幕夹」。

## 命令行（可选）

`pipeline.py` 也可以单独使用，前面的图形界面会自动调用它：

```powershell
$env:DEEPSEEK_API_KEY = "自己的 DeepSeek Key"
$env:WHISPERJAV_HOME = "C:\path\to\WhisperJAV"
$repo = 'C:\path\to\LrcHud'

& "$env:WHISPERJAV_HOME\python.exe" `
  "$repo\tools\whisperjav-desktop\pipeline.py" "D:\ASMR\作品名" --yes
```

常用参数：`--mode balanced`、`--provider deepseek`、`--target chinese`、`--only-ext mp3`、`--dedupe-same-name`、`--overwrite-lrc`、`--list-only`。查看完整说明：`pipeline.py --help`。

## 隐私

- 音频只在本机的 WhisperJAV 进程里处理，不会上传音频。
- 翻译时只有 WhisperJAV 转写出的文字会发送给 DeepSeek API。是否使用云端翻译由你决定；不配置 Key 时不会调用 DeepSeek。
- API Key 保存在本机 `config\deepseek.key`；不要把它提交到 Git，也不要发给别人。
- `--overwrite-lrc` 的旧 LRC 备份保存在本机 `logs\lrc_backups\`。

## 已知限制

- 已验证：一条 90 秒样本，以及一条完整的 453.7 秒音频（生成 57 行 LRC）；一部多章节作品的整批处理尚未验证。
- `balanced` 模式下使用的 `large-v2` 是默认路径；Fidelity 模式需要的 FireRedVAD 没有随本工具下载，因此不要把这个界面描述成 Fidelity 已验证。
- 语音识别对耳语、喘息和音效可能漏掉或听错；自动翻译也可能有误，正式使用前需要抽听校对。
- 只保留了 Windows 图形界面和命令行，没有 Windows 安装包（Installer）或 exe 打包产物；按上面的方式用 WhisperJAV 的 Python 启动。
- 请只处理你合法拥有的音频；不要再分发受版权保护的音频或字幕。

## 致谢

感谢所有让这个工具成为可能的人，详见 [CREDITS.md](CREDITS.md) 和仓库根目录的 [THIRD_PARTY_NOTICES.md](../../THIRD_PARTY_NOTICES.md)。最重要的包括：

- **WhisperJAV** 的作者 **meizhong986** 及贡献者 — 本地日语听写、翻译 CLI 和大量工程细节都来自这个项目。谢谢！
- **Systran / faster-whisper** 社区与上游 **OpenAI Whisper** 的作者 — `faster-whisper-large-v2` 模型。
- **pywebview** 的作者 Roman Sirokov 及贡献者 — 让本地 HTML 界面能装进一个轻量 Windows 窗口。
- **DeepSeek** — 提供可选的翻译 API。

本项目与上述项目/公司没有官方关联，对方也未为本项目背书。

## 许可

本目录属于 LrcHud 项目，采用与仓库根目录一致的 **GNU General Public License v3.0（SPDX：GPL-3.0-only）**；完整文本见 [LICENSE](../../LICENSE)。第三方项目（如 WhisperJAV 的 MIT 许可、pywebview 的 BSD-3-Clause 许可）仍分别遵循各自许可证；本仓库不包含它们的源码或二进制。
