# DLsite Sound 媒体会话可行性记录

日期：2026-12-15

测试设备：

- iQOO Neo10（V2425A）
- OriginOS 6
- Android 16
- DLsite Sound 2.26.1（包名 `jp.co.eisys.dlsitesound`，versionCode 664）

## 方法

通过 USB 连接手机并开启 USB 调试，在 DLsite Sound 播放音频时执行 `adb shell dumpsys media_session`。整个过程只读取系统状态，没有修改 DLsite Sound。

## 观察结果

系统中有两个属于 DLsite Sound 的媒体会话，其中主要会话的信息如下：

- 会话：`ExpoAudioServiceMediaSession_playlist`
- `active=true`
- 播放状态：`PLAYING`
- 播放位置：14.457 秒
- 播放速度：`1.0`

约 3 秒后再次读取：

- 播放位置：17.460 秒
- 系统时间差：3001 毫秒
- 播放位置差：约 3003 毫秒

通过媒体键暂停后：

- 播放状态变为 `PAUSED`
- 播放速度变为 `0.0`
- 播放位置停在原地

恢复播放后：

- 播放状态回到 `PLAYING`
- 播放位置从暂停处继续

会话声明的媒体操作中包含：

- `ACTION_SEEK_TO`（拖动进度）
- `ACTION_SET_PLAYBACK_SPEED`（调整倍速）

会话包含元数据，但当前验证不依赖标题等文本信息。

## 结论

DLsite Sound 会把播放状态、位置和速度公开给系统的 MediaSession。理论上，只要普通应用获得“通知使用权”，就可以通过 `MediaSessionManager` 读取这些数据，从而不必录音、不必 Root，也不必读取其他应用的私有数据。

上述结果是使用 adb 的系统调试通道读取的。

## 普通应用内验证（0.1.0）

在授予“通知使用权”后，0.1.0 的测试页面（包名 `io.github.orangecat624.lrchud`）通过 `MediaSessionManager.getActiveSessions()` 读取到了同样的 DLsite Sound 会话。

在应用内观察到：

- 页面能显示播放状态、当前位置、总时长、播放速度和系统声明的媒体操作。
- 应用内读取到的位置会随每次查询推进。
- 暂停后状态变为 `PAUSED`，位置停止，速度为 0；恢复后状态回到 `PLAYING`，位置继续推进。
- 系统活动会话总数为 2，均由 DLsite Sound 创建；应用会选择有播放状态的那个会话。

这说明不需要 Root、录音或读取 DLsite Sound 的私有数据，普通应用就能通过用户授权的通知使用权完成读取。

## 后续需要验证的部分

- 在真实 LRC 字幕上验证时间轴切换和拖动手感。
- 验证倍速播放、音频焦点中断、切后台和长时间运行时的行为。
- 观察 DLsite Sound 更新后媒体会话字段是否保持兼容。
