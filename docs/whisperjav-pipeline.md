# WhisperJAV PC 转写流水线

更新：2026-12-17

这套工具不在 Android 应用内，用于把电脑上的作品音频批量做日语转写、日译中并生成幕读可用的 LRC。

> 2026-12-17 晚：桌面伴侣「LrcPress · 幕读字幕工坊」已拆分为独立开源项目
> <https://github.com/Orange-Cat624/LrcPress>。本机源码现在位于 `D:\projects\LrcPress`；
> 本仓库不再包含它的源码。下面是开发期间留在 LrcHud 仓库里的流水线记录。

## 安装

- WhisperJAV **1.10.4**：`D:\projects\LrcPress\runtime\WhisperJAV`
- 独立 Python 环境：`D:\projects\LrcPress\runtime\WhisperJAV\python.exe`
- PyTorch **2.11.0+cu130**、CuBLAS 12、CUDA 13.0，RTX 4060 Laptop GPU（8GB）
- 桌面快捷方式：`WhisperJAV v1.10.4.lnk`；开始菜单也有同名快捷方式
- `whisperjav --version`：`WhisperJAV 1.10.4`
- `whisperjav --check`：退出码 0，CUDA 运算、CTranslate2 GPU、FFmpeg、依赖检查均通过
- 安装体积约 8.3GB

### 安装过程备注

官方安装器 `WhisperJAV-1.10.4-Windows-x86_64.exe` 先用 conda-constructor 解压基础环境，再安装依赖。
下载 `torch==2.11.0+cu130`（1.8GiB）时，官方 `download.pytorch.org` 经当时本机代理多次 TLS 握手失败，
安装器的 3 次重试全部失败。随后：

1. 从阿里云 PyTorch wheel 镜像分段下载官方同版本 `torch` 与 `torchaudio` wheel；
2. 校验 SHA-256 与官方 PyTorch index 一致
   - torch: `339801f2163698a53c7fb3c91883e7f44331d22c34d45acfbce4eff71f2332fa`
   - torchaudio: `ce09a7b144b7982b46c8fe399cf5f91d43dda571e9d6ddba67e928567551f614`
3. 用 `D:\projects\LrcPress\runtime\WhisperJAV\uv.exe pip install --no-deps` 安装两个本地 wheel；
4. 从同目录的 `whisperjav-1.10.4-py3-none-any.whl` 安装 WhisperJAV 应用；
5. 手动完成 cuBLAS 12 放置、启动器复制和最终验证。

这不是官方安装器的正常收尾，所以 **Windows“已安装应用”中没有登记，也没有官方 Uninstall-WhisperJAV.exe**。
要移除时删除整个 `D:\projects\LrcPress`（其中 `runtime\WhisperJAV` 是运行环境）和快捷方式即可；模型缓存
（`%USERPROFILE%\.cache`）和设置（`%APPDATA%\WhisperJAV`）另行处理。
以后如网络允许，可用官方安装器重新安装一次来恢复正常卸载/登记。

FireRedVAD 语音检测模型（约 2.3MB，Fidelity 模式使用）在安装时因 Hugging Face 网络失败没有下载；
2026-12-17 晚首次运行 Fidelity 验证时已从 Hugging Face 缓存成功下载。Fidelity 还下载了 OpenAI Whisper
原始格式的 `large-v2.pt`（约 3.1GB，位于 `%USERPROFILE%\.cache\whisper\large-v2.pt`）。
默认 `balanced` 使用的 faster-whisper `large-v2` 模型保持已下载、已校验状态。
2026-12-17 晚已将 Hugging Face 与 Whisper 缓存整体迁到 `D:\projects\LrcPress\runtime\models\`
（`huggingface\` 与 `whisper\`）；C 盘原 `.cache\huggingface` 和 `.cache\whisper` 是指向新位置的 junction。

## 批处理流水线

位置：`D:\projects\LrcPress`

- `pipeline.py`：主程序
- `生成作品字幕.cmd`：把作品文件夹拖上去即可；会把额外参数传给 Python
- `README_CN.md`：详细参数与说明
- `logs/`：每次运行的日志和 JSON 报告
- `wheels/`：安装时下载并校验的两个 PyTorch wheel

给定一个作品文件夹后，流水线递归查找音频，按下面顺序做：

1. `whisperjav.exe <audio files> --mode balanced --sensitivity aggressive --language japanese --output-format srt --output-dir source --skip-existing`
   - 每个成功音频生成 `<音频名>.ja.whisperjav.srt`，位于音频旁；
2. 对每个原文 SRT 调用
   `whisperjav-translate.exe -i <srt> --provider <provider> --target chinese --source japanese --tone standard -o <音频名>.chinese.srt`
   - 默认 provider 为 `deepseek`，需要设置 `DEEPSEEK_API_KEY`；Ollama 本地模式用 `--provider ollama`；
   - 已有 `<音频名>.chinese.srt` 时跳过翻译，`--retranslate` 才重做；
3. 把中文 SRT 转成 `<音频名>.lrc`（`[mm:ss.xx]文本`），与音频同目录；
   - 已存在 `.lrc` 时默认跳过；`--overwrite-lrc` 才覆盖，覆盖前备份为 `.lrc.bak_<时间>`；
4. 把该作品文件夹通过 SAF 导入幕读“作品字幕夹”。

默认处理目录下所有支持的音频（`.mp3/.wav/.flac/.aac/.ogg/.wma/.m4a/.m4b/.opus`），
包括同名不同格式的副本。只处理一种格式可以加 `--only-ext mp3`；同名副本只选优先级最高的一份可加
`--dedupe-same-name`。其它选项见 `README_CN.md`。

## 已验证 / 未验证

已验证：

- `whisperjav.exe --version` 和 `--check` 均正常；CUDA 可见 RTX 4060，FFmpeg 可用。
- `whisperjav.exe --help` 支持流水线使用的参数：`--mode`（`fidelity/balanced/fast/faster/transformers/qwen`）、
  `--language japanese`、`--output-format srt`、`--output-dir source`、`--skip-existing`。
- `whisperjav-translate.exe --help` 支持 `-i`、`--provider`、`--target chinese`、`--source japanese`、
  `--tone`、`-o`。
- 用合成 SRT 验证了批处理的跳过翻译分支与 SRT → LRC 转换：输出
  `[00:01.20]你好` / `[01:02.50]晚安`，报告与汇总计数正确。
- 用临时文件夹验证了音频递归发现、排序和可选的同名去重；`--check-environment` 显示安装目录和 CLI 均 OK。
- 2026-12-17 用 `test\trial` 中一段 90 秒的作品 WAV（`#1.図書室での告白.wav`）跑通真实全流程：
  默认 `balanced` + `aggressive` + `large-v2` → 日文 SRT 9 条；DeepSeek 日译中并分段 → 中文 SRT 12 条；
  → 12 行同名 LRC。当时的验证产物在旧 `test\trial`（已清理）。
- 首次转写默认 `large-v2` 的下载经香港03节点（关闭 Hugging Face Xet 后）完成了约 2.67GB，剩余约 413MB 通过 HTTP Range 补齐；
  模型文件 SHA-256 校验为 `bf2a…0333a`。DeepSeek API 需要绕开系统代理直连，否则 TLS 握手失败。
- 发现 WhisperJAV 默认会在末尾加技术签名（`WhisperJAV 1.10.4 | ...`）；流水线后续加 `--no-signature`，并在 SRT→LRC 时过滤该行。
  本次试验的 SRT 也已清理签名，LRC 实际为 12 行。
- 2026-12-17 用户用桌面图形界面处理完整 453.7 秒音频成功，生成 57 行 LRC；旧位置的其他产物随后按新规则迁移/清理。

尚未验证：

- 已验证 90 秒片段、单个完整 453.7 秒音频；另据用户 2026-12-17 晚反馈，多章节作品的整批处理也已测试正常。
- FireRedVAD 和 OpenAI Whisper `large-v2.pt` 已下载；Fidelity 用 30 秒样本实际验证通过（3 行 LRC、清理正常）。
  尚未用 Fidelity 跑完整作品，耗时/显存占用会高于 Balanced。

## 桌面图形界面：LrcPress · 幕读字幕工坊

- 入口：桌面/开始菜单快捷方式「LrcPress」；快捷方式指向 `D:\projects\LrcPress\desktop_app.py`。
  本体是 `desktop_app.py`（pywebview + WebView2，`pythonw.exe` 启动无控制台窗口），本地界面在 `ui\`。
- 流程：选作品文件夹 → 点「开始生成字幕」→ 听写/翻译/写入 LRC 三阶段 → 完成页点「打开作品文件夹」。
  界面支持设置并记住 DeepSeek Key、取消任务、同名去重、只处理 MP3，以及完成后「再做一部」。
- 界面提供「听写模式」切换：均衡 Balanced（默认，faster-whisper large-v2）与高保真 Fidelity
  （OpenAI Whisper large-v2 + FireRedVAD；首次使用会提示并下载约 3.1GB 模型）。
- Key 写在 `D:\projects\LrcPress\config\deepseek.key`，不发送到页面、不写日志/LRC。
  子进程自动读取 Windows 系统代理；`NO_PROXY` 始终包含 `api.deepseek.com` 以直连翻译 API。
- 用 `test\gui-final` 的 90 秒样本做过清理布局的自动化真实冒烟（2026-12-17）：页面选文件夹 → 点击开始 → 默认 `large-v2` + DeepSeek 完成；
  完成后只剩 `原 WAV` 与 `字幕\#1.図書室での告白.lrc`，完成页显示 1 个音频、1 个字幕文件、12 行 LRC（约 50 秒）。
- 界面字体/窗口在 150% 缩放下实测：用 `webview.screens[0].width / scale` 算窗口尺寸，CSS 有高度 ≤760px 的紧凑断点。

## 输出目录与清理规则

- 成功音频的 LRC 一律写入 `作品文件夹\字幕\`；子目录音频保持相对路径（`作品\字幕\子目录\音频名.lrc`）。
  幕读 `WorkFolderScanner` 会递归读取 `.lrc`，匹配仍用文件名。
- LRC 写入成功后删除该音频的 `.ja.whisperjav.srt`、`.chinese.srt`、`.subtrans`、旧 `.lrc.bak_*`。
  整次运行无失败时再删除作品文件夹下的 `raw_subs\`、`whisperjav_run.json`。有失败项时保留中间文件便于排查。
- 旧版本放在音频旁的 `<音频>.lrc` 会自动迁移到 `字幕\`；迁移/清理测试在 `test\cleanup-legacy-sandbox`，并已对完整作品执行
  （57 行 LRC 哈希一致，原 WAV 和用户其他文件未动）。
- `--overwrite-lrc` 的旧 LRC 备份改放 `D:\projects\LrcPress\logs\lrc_backups\<timestamp>\`，不污染作品文件夹。
- 桌面伴侣源码和详细说明书已经独立到 `LrcPress`（README、CREDITS 与 THIRD_PARTY_NOTICES 都在那个仓库）；
  上述 `test\...` 是本地验证时的历史路径，测试副本和密钥不在仓库内。
